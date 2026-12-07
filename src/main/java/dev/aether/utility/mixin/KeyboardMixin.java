package dev.aether.utility.mixin;

import dev.aether.utility.AetherConfigScreen;
import dev.aether.utility.AetherUtilityClient;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public abstract class KeyboardMixin {
    @Inject(method = "onKey", at = @At("TAIL"))
    private void aether$handleHotkeys(long window, int action, KeyInput input, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (window != client.getWindow().getHandle() || client.currentScreen != null || action != 1) {
            return;
        }

        int key = input.key();

        // Right Shift opens the settings screen.
        if (key == 344) {
            client.setScreen(new AetherConfigScreen(null));
            return;
        }

        // N toggles NoGlow.
        if (key == 78) {
            AetherUtilityClient.toggleNoGlow();
            if (client.player != null) {
                String state = AetherUtilityClient.config().noGlowEnabled ? "ON" : "OFF";
                client.player.sendMessage(Text.literal("Aether Utility - NoGlow: " + state), true);
            }
        }
    }
}
