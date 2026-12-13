package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield fixes: move the first-person shield so it covers less of the screen.
 * The hook runs right after the first MatrixStack.push() of renderFirstPersonItem, so the offset
 * lands on that item only. One config unit is 0.1 of a block.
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
        if (!config.shieldFixes) {
            return;
        }
        if (!stack.isOf(Items.SHIELD)) {
            return;
        }

        float offsetY = MathHelper.clamp(config.shieldOffsetY, -3.0F, 3.0F);
        float offsetZ = MathHelper.clamp(config.shieldOffsetZ, -3.0F, 3.0F);
        if (offsetY == 0.0F && offsetZ == 0.0F) {
            return;
        }
        // Vanilla pops this frame at the end of the call.
        matrices.translate(0.0F, offsetY * 0.1F, offsetZ * 0.1F);
    }
}
