package dev.aether.utility.mixin;

import dev.aether.utility.AetherUtilityClient;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public abstract class KeyboardMixin {
    @Inject(method = "onKey", at = @At("TAIL"))
    private void aether$handleHotkeys(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        // GLFW_KEY_N = 78, GLFW_PRESS = 1. No GLFW/Fabric API dependency is needed.
        if (key == 78 && action == 1) {
            AetherUtilityClient.toggleNoGlow();
        }
    }
}
