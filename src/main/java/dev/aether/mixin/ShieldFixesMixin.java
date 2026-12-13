package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield fixes: move the first-person shield a little so it covers less of the screen.
 * Only the local view is changed. Nothing is sent to the server.
 */
@Mixin(HeldItemRenderer.class)
public abstract class ShieldFixesMixin {
    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
                    ordinal = 0,
                    shift = At.Shift.AFTER
            )
    )
    private void aether$offsetShield(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                     float swingProgress, ItemStack stack, float equipProgress, MatrixStack matrices,
                                     OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        AetherConfig config = AetherConfig.get();
        if (!config.shieldFixes || config.shieldOffsetY == 0.0F) {
            return;
        }
        if (!stack.isOf(Items.SHIELD)) {
            return;
        }
        // The offset is applied to the item frame only; vanilla pops it at the end of the call.
        matrices.translate(0.0F, config.shieldOffsetY * 0.1F, 0.0F);
    }
}
