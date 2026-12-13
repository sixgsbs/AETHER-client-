package dev.aether;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint: config load, two keybinds, one tick hook. Nothing else.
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

        ClientTickEvents.END_CLIENT_TICK.register(AetherClient::onTick);
    }

    private static void onTick(MinecraftClient client) {
        AetherConfig config = AetherConfig.get();
        if (config.noShade != lastNoShade) {
            lastNoShade = config.noShade;
            // Block shading is baked into chunk meshes, so ask for a rebuild.
            if (client.world != null && client.worldRenderer != null) {
                client.worldRenderer.scheduleTerrainUpdate();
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
