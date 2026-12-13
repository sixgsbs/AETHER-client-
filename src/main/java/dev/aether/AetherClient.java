package dev.aether;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint: config load, two keybinds, one tick hook, one pause-menu button.
 *
 * The pause-menu button opens the settings screen with one tap. A phone has no Right Shift key,
 * so the button is the normal way in on Android. Nothing else is needed.
 */
public final class AetherClient implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("aether", "main"));

    private static KeyBinding menuKey;
    private static KeyBinding fullbrightKey;
    private static boolean lastNoShade;

    @Override
    public void onInitializeClient() {
        AetherConfig.load();
        lastNoShade = AetherConfig.get().noShade;

        menuKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.aether.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
        fullbrightKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.aether.fullbright", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY));

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof GameMenuScreen) {
                ButtonWidget button = ButtonWidget
                        .builder(Text.translatable("aether.menu.button"), b -> client.setScreen(new AetherConfigScreen(screen)))
                        .dimensions(4, scaledHeight - 24, 100, 20)
                        .build();
                Screens.getButtons(screen).add(button);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(AetherClient::onTick);
    }

    /**
     * Vanilla rebuilds its own chunk meshes here. Sodium keeps a separate chunk renderer,
     * so ask it as well. The call is reflective: Sodium may be absent.
     */
    private static void rebuildChunks(MinecraftClient client) {
        if (client.worldRenderer != null) {
            client.worldRenderer.scheduleTerrainUpdate();
        }
        try {
            Class<?> sodiumRenderer =
                    Class.forName("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer");
            Object instance = sodiumRenderer.getMethod("instanceNullable").invoke(null);
            if (instance != null) {
                sodiumRenderer.getMethod("scheduleTerrainUpdate").invoke(instance);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Sodium is not installed, or its class names changed. The vanilla update is enough.
        }
    }

    private static void onTick(MinecraftClient client) {
        AetherConfig config = AetherConfig.get();
        if (config.noShade != lastNoShade) {
            lastNoShade = config.noShade;
            // Block shading is baked into chunk meshes, so ask for a rebuild.
            if (client.world != null) {
                rebuildChunks(client);
            }
        }

        while (menuKey.wasPressed()) {
            // Screen safety: only open a screen while a world and a connection exist.
            if (client.world != null && client.getNetworkHandler() != null && client.currentScreen == null) {
                client.setScreen(new AetherConfigScreen(null));
            }
        }

        while (fullbrightKey.wasPressed()) {
            config.fullbright = !config.fullbright;
            config.save();
            if (client.player != null) {
                client.player.sendMessage(Text.translatable(config.fullbright ? "aether.on" : "aether.off"), true);
            }
        }
    }
}
