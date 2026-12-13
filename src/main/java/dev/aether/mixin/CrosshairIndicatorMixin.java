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
 * Crosshair indicator in the Redy Crosshair style: the vanilla crosshair turns red while you aim
 * at an entity you can attack, and four small corner brackets frame it. A critical hit can use a
 * separate blue color. Every part is drawn with DrawContext, so the mod needs no texture.
 *
 * Each switch works on its own:
 * - crosshairTint paints the crosshair.
 * - crosshairBrackets draws the corner brackets (white when no target).
 * - crosshairScale changes the size of both.
 */
@Mixin(InGameHud.class)
public abstract class CrosshairIndicatorMixin {
    private static final int AETHER_TARGET_COLOR = 0xFFFF0000;
    private static final int AETHER_CRIT_COLOR = 0xFF0080FF;
    private static final int AETHER_PLAIN_COLOR = 0xFFFFFFFF;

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
        float factor = MathHelper.clamp(config.crosshairScale, 0.5F, 2.5F);
        int size = Math.max(3, Math.round(width * factor));
        int drawX = x + (width - size) / 2;
        int drawY = y + (height - size) / 2;

        int color = aether$indicatorColor(config);
        if (color == 0 || !config.crosshairTint) {
            context.drawGuiTexture(pipeline, texture, drawX, drawY, size, size);
            return;
        }
        // The CROSSHAIR pipeline inverts colors, so a solid tint needs the normal GUI pipeline.
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, texture, drawX, drawY, size, size, color);
    }

    @Inject(method = "renderCrosshair", at = @At("TAIL"))
    private void aether$cornerBrackets(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter,
                                       CallbackInfo ci) {
        AetherConfig config = AetherConfig.get();
        if (!config.crosshairBrackets) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden
                || !client.options.getPerspective().isFirstPerson()
                || client.player.isSpectator()) {
            return;
        }

        int color = aether$indicatorColor(config);
        if (color == 0) {
            // Brackets are a switch of their own, so show them white without a target.
            color = AETHER_PLAIN_COLOR;
        }

        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;

        float factor = MathHelper.clamp(config.crosshairScale, 0.5F, 2.5F);
        int half = Math.max(3, Math.round(7.0F * factor));
        int arm = Math.max(2, Math.round(3.0F * factor));
        int thick = Math.max(1, Math.round(factor));

        int left = centerX - half - arm;
        int right = centerX + half + arm;
        int top = centerY - half - arm;
        int bottom = centerY + half + arm;

        // Top-left
        context.fill(left, top, left + arm, top + thick, color);
        context.fill(left, top, left + thick, top + arm, color);
        // Top-right
        context.fill(right - arm, top, right, top + thick, color);
        context.fill(right - thick, top, right, top + arm, color);
        // Bottom-left
        context.fill(left, bottom - thick, left + arm, bottom, color);
        context.fill(left, bottom - arm, left + thick, bottom, color);
        // Bottom-right
        context.fill(right - arm, bottom - thick, right, bottom, color);
        context.fill(right - thick, bottom - arm, right, bottom, color);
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
