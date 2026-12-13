package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Totem pop tweaks. 1.21.11 draws the totem that floats over the screen in renderFloatingItem,
 * at a fixed scale of 0.8. The size slider multiplies that 0.8, so 1.0 is the normal look and
 * 0.5 is half size. The size always applies; it no longer waits for a second switch.
 * Hide Totem Pop stops the draw call, so the totem still saves you but nothing floats up.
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
        float scale = MathHelper.clamp(AetherConfig.get().totemScale, 0.25F, 2.5F);
        matrices.scale(x * scale, y * scale, z * scale);
    }

    @Inject(method = "renderFloatingItem", at = @At("HEAD"), cancellable = true)
    private void aether$hideTotemPop(MatrixStack matrices, float tickProgress, OrderedRenderCommandQueue queue,
                                     CallbackInfo ci) {
        if (AetherConfig.get().hideTotemPop) {
            ci.cancel();
        }
    }
}
