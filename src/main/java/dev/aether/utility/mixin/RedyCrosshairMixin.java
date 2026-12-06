package dev.aether.utility.mixin;

import dev.aether.utility.AetherConfig;
import dev.aether.utility.AetherUtilityClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class RedyCrosshairMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void aether$renderTargetCrosshair(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter,
                                               CallbackInfo ci) {
        AetherConfig config = AetherUtilityClient.config();
        if (!config.redCrosshairEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.player.isSpectator()) return;
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;

        Entity target = hit.getEntity();
        if (target == client.player || !target.isAlive() || !target.isAttackable()) return;
        if (!client.player.canAttackEntityIn(target.getBoundingBox(), 0.0)) return;

        boolean criticalReady = client.player.fallDistance > 0.0F
                && !client.player.isOnGround()
                && !client.player.isClimbing()
                && !client.player.isTouchingWater()
                && !client.player.hasBlindnessEffect()
                && !client.player.isGliding()
                && !client.player.isSprinting()
                && client.player.getAttackCooldownProgress(0.5F) >= 0.9F;
        int color = criticalReady ? config.redCrosshairCritColor : config.redCrosshairColor;

        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;

        // Replace the vanilla crosshair only while an attackable entity is targeted.
        ci.cancel();
        drawCrosshair(context, centerX, centerY, color);
        if (config.redCrosshairCornerIndicators) {
            drawCornerIndicators(context, centerX, centerY, color);
        }
    }

    private static void drawCrosshair(DrawContext context, int x, int y, int color) {
        int outline = 0xCC000000;
        fillOutlined(context, x - 1, y - 7, x + 2, y - 1, color, outline);
        fillOutlined(context, x - 1, y + 1, x + 2, y + 7, color, outline);
        fillOutlined(context, x - 7, y - 1, x - 1, y + 2, color, outline);
        fillOutlined(context, x + 1, y - 1, x + 7, y + 2, color, outline);
    }

    private static void drawCornerIndicators(DrawContext context, int x, int y, int color) {
        int gap = 10;
        int length = 4;
        int thickness = 2;
        // Top-left
        context.fill(x - gap - length, y - gap, x - gap, y - gap + thickness, color);
        context.fill(x - gap, y - gap - length, x - gap + thickness, y - gap, color);
        // Top-right
        context.fill(x + gap, y - gap, x + gap + length, y - gap + thickness, color);
        context.fill(x + gap - thickness, y - gap - length, x + gap, y - gap, color);
        // Bottom-left
        context.fill(x - gap - length, y + gap - thickness, x - gap, y + gap, color);
        context.fill(x - gap, y + gap, x - gap + thickness, y + gap + length, color);
        // Bottom-right
        context.fill(x + gap, y + gap - thickness, x + gap + length, y + gap, color);
        context.fill(x + gap - thickness, y + gap, x + gap, y + gap + length, color);
    }

    private static void fillOutlined(DrawContext context, int x1, int y1, int x2, int y2, int color, int outline) {
        context.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, outline);
        context.fill(x1, y1, x2, y2, color);
    }
}
