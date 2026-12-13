package dev.aether.mixin;

import dev.aether.AetherConfig;
import dev.aether.MotionBlur;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Two small HUD overlays. Each hook skips one draw call; nothing is sent to the server.
 * The sleep timer and the spyglass zoom still work.
 *
 * The third hook runs the motion blur: it blends the last world frame over this one before
 * the head-up display draws. Motion blur is its own class.
 */
@Mixin(InGameHud.class)
public abstract class HudTweaksMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void aether$motionBlur(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        MotionBlur.beforeHud(context, MinecraftClient.getInstance());
    }

    @Inject(method = "renderSleepOverlay", at = @At("HEAD"), cancellable = true)
    private void aether$noSleepOverlay(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (AetherConfig.get().noSleepOverlay) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSpyglassOverlay", at = @At("HEAD"), cancellable = true)
    private void aether$noSpyglassOverlay(DrawContext context, float scale, CallbackInfo ci) {
        if (AetherConfig.get().noSpyglassOverlay) {
            ci.cancel();
        }
    }
}
