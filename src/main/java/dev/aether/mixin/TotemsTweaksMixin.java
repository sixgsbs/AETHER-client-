package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Totems tweaks: scale the floating totem pop animation. Vanilla uses 0.8, so a scale of 1.0 gives
 * the normal look.
 */
@Mixin(InGameOverlayRenderer.class)
public abstract class TotemsTweaksMixin {
    @Redirect(
            method = "renderFloatingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;scale(FFF)V"
            )
    )
    private void aether$totemScale(MatrixStack matrices, float x, float y, float z) {
        AetherConfig config = AetherConfig.get();
        float scale = config.totemsTweaks ? Math.max(0.05F, config.totemScale) : 1.0F;
        matrices.scale(x * scale, y * scale, z * scale);
    }
}
