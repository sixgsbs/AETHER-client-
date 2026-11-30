package dev.aether.client;

import dev.aether.client.config.AetherConfig;
import dev.aether.client.data.AetherDataStore;
import dev.aether.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AetherClient implements ClientModInitializer {
    public static final String MOD_ID = "aether";
    private static KeyBinding openGuiKey;
    private static KeyBinding zoomKey;
    private static boolean zooming;
    private static int previousFov = 70;
    private static Double previousGamma;


    @Override
    public void onInitializeClient() {
        AetherConfig.load();
        AetherDataStore.load();

        KeyBinding.Category category =
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aether.open_gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aether.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        AetherHud.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen instanceof AetherScreen) client.setScreen(null);
                else if (client.currentScreen == null) client.setScreen(new AetherScreen());
            }

            if (client.player == null || client.options == null) {
                restoreZoom(client);
                return;
            }

            boolean sprintEnabled = ModuleManager.isEnabled("toggle_sprint");
            boolean movingForward = client.options.forwardKey.isPressed();
            if (sprintEnabled && movingForward && !client.player.isSneaking()
                    && !client.player.isUsingItem() && client.player.getHungerManager().getFoodLevel() > 6) {
                client.player.setSprinting(true);
            }

            boolean fullbrightEnabled = ModuleManager.isEnabled("fullbright");
            if (fullbrightEnabled) {
                if (previousGamma == null) previousGamma = client.options.getGamma().getValue();
                client.options.getGamma().setValue(16.0);
            } else {
                restoreGamma(client);
            }

            boolean zoomActive = ModuleManager.isEnabled("zoom") && zoomKey.isPressed()
                    && client.currentScreen == null;
            if (zoomActive) {
                if (!zooming) {
                    previousFov = client.options.getFov().getValue();
                    zooming = true;
                }
                client.options.getFov().setValue(Math.min(previousFov, 30));
            } else {
                restoreZoom(client);
            }
        });
    }

    private static void restoreZoom(net.minecraft.client.MinecraftClient client) {
        if (zooming && client.options != null) {
            client.options.getFov().setValue(previousFov);
            zooming = false;
        }
        restoreGamma(client);
    }

    private static void restoreGamma(net.minecraft.client.MinecraftClient client) {
        if (previousGamma != null && client.options != null) {
            client.options.getGamma().setValue(previousGamma);
            previousGamma = null;
        }
    }
}
