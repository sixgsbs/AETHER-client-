package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hurt tilt: the camera rolls when the player takes damage. This hook skips that roll.
 * The camera position is not touched. Visual only.
 */
@Mixin(GameRenderer.class)
public abstract class NoHurtTiltMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void aether$noHurtTilt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (AetherConfig.get().noHurtTilt) {
            ci.cancel();
        }
    }
}
