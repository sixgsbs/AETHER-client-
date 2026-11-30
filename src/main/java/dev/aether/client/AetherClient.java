package dev.aether.client;

import dev.aether.client.config.AetherConfig;
import dev.aether.client.data.AetherDataStore;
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

    @Override
    public void onInitializeClient() {
        AetherConfig.load();
        AetherDataStore.load();

        KeyBinding.Category category =
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aether.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen instanceof AetherScreen) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new AetherScreen());
                }
            }
        });
    }
}
