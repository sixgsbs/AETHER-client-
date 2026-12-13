package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crosshair indicator: four small ticks around the crosshair when a living entity is targeted.
 * Green means the attack is charged, white means it is not. No objects are made per frame.
 */
@Mixin(InGameHud.class)
public abstract class CrosshairIndicatorMixin {
    @Inject(method = "renderCrosshair", at = @At("TAIL"))
    private void aether$crosshairIndicator(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter,
                                           CallbackInfo ci) {
        if (!AetherConfig.get().crosshairIndicator) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || player.isSpectator() || client.options.hudHidden) {
            return;
        }

        boolean onLiving = client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target
                && target != player
                && target.isAlive();
        if (!onLiving) {
            return;
        }

        float progress = player.getAttackCooldownProgress(0.5F);
        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;

        int alpha = 0x90 + (int) (0x60 * Math.min(progress, 1.0F));
        int color = (alpha << 24) | (progress >= 1.0F ? 0x66FF66 : 0xFFFFFF);

        int gap = 6;
        int length = 4;
        context.fill(centerX - 1, centerY - gap - length, centerX + 1, centerY - gap, color);
        context.fill(centerX - 1, centerY + gap, centerX + 1, centerY + gap + length, color);
        context.fill(centerX - gap - length, centerY - 1, centerX - gap, centerY + 1, color);
        context.fill(centerX + gap, centerY - 1, centerX + gap + length, centerY + 1, color);
    }
}
