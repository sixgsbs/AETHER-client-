package dev.aether.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.aether.AetherConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crosshair indicator, drawn in the Redy Crosshair style: the vanilla crosshair turns red while you
 * aim at an entity you can attack, and four small corner brackets frame it. A critical hit can use a
 * separate blue color. The brackets follow the 15x15 sprite used by Redy Crosshair (two-pixel arms),
 * drawn here with DrawContext.fill so the mod needs no texture.
 */
@Mixin(InGameHud.class)
public abstract class CrosshairIndicatorMixin {
    private static final int AETHER_TARGET_COLOR = 0xFFFF0000;
    private static final int AETHER_CRIT_COLOR = 0xFF0080FF;

    @Redirect(
            method = "renderCrosshair",
            at = @At(
                    value = "INVOKE",
                    ordinal = 0,
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"
            )
    )
    private void aether$tintCrosshair(DrawContext context, RenderPipeline pipeline, Identifier texture,
                                      int x, int y, int width, int height) {
        AetherConfig config = AetherConfig.get();
        int color = aether$indicatorColor(config);
        if (color == 0 || !config.crosshairTint) {
            context.drawGuiTexture(pipeline, texture, x, y, width, height);
            return;
        }
        // The CROSSHAIR pipeline inverts colors, so a solid tint needs the normal GUI pipeline.
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, width, height, color);
    }

    @Inject(method = "renderCrosshair", at = @At("TAIL"))
    private void aether$cornerBrackets(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter,
                                       CallbackInfo ci) {
        AetherConfig config = AetherConfig.get();
        if (!config.crosshairBrackets) {
            return;
        }
        int color = aether$indicatorColor(config);
        if (color == 0) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;

        // Same 15x15 layout as Redy Crosshair's sprite: arms reach 3 px out, 2 px wide, 1 px thick.
        int unit = Math.max(1, Math.round(MathHelper.clamp(config.crosshairScale, 0.5F, 2.5F)));
        int left = centerX - 3 * unit;
        int right = centerX + 3 * unit;
        int top = centerY - 3 * unit;
        int bottom = centerY + 3 * unit;
        int two = 2 * unit;
        int one = unit;

        // Top-left
        context.fill(left, top, left + two, top + one, color);
        context.fill(left, top + one, left + one, top + two, color);
        // Top-right
        context.fill(right - two, top, right, top + one, color);
        context.fill(right - one, top + one, right, top + two, color);
        // Bottom-left
        context.fill(left, bottom - two, left + one, bottom - one, color);
        context.fill(left, bottom - one, left + two, bottom, color);
        // Bottom-right
        context.fill(right - one, bottom - two, right, bottom - one, color);
        context.fill(right - two, bottom - one, right, bottom, color);
    }

    /**
     * @return the target color, or 0 when the crosshair is not on an attackable entity.
     */
    private static int aether$indicatorColor(AetherConfig config) {
        if (!config.crosshairIndicator) {
            return 0;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || player.isSpectator() || client.options.hudHidden) {
            return 0;
        }
        if (!(client.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || target == player
                || !target.isAlive()
                || !target.isAttackable()) {
            return 0;
        }
        if (config.crosshairCritColor && aether$canCrit(player)) {
            return AETHER_CRIT_COLOR;
        }
        return AETHER_TARGET_COLOR;
    }

    private static boolean aether$canCrit(ClientPlayerEntity player) {
        return player.fallDistance > 0.0F
                && !player.isOnGround()
                && !player.isSprinting()
                && !player.isTouchingWater()
                && !player.hasVehicle()
                && !player.hasStatusEffect(StatusEffects.BLINDNESS);
    }
}
