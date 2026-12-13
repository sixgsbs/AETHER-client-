package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nausea and portal overlays: the screen warp from the Nausea effect and from standing in a portal.
 * Both hooks skip one draw call. Nothing is sent to the server.
 */
@Mixin(InGameHud.class)
public abstract class NoNauseaMixin {
    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void aether$noPortalOverlay(DrawContext context, float strength, CallbackInfo ci) {
        if (AetherConfig.get().noNausea) {
            ci.cancel();
        }
    }

    @Inject(method = "renderNauseaOverlay", at = @At("HEAD"), cancellable = true)
    private void aether$noNauseaOverlay(DrawContext context, float strength, CallbackInfo ci) {
        if (AetherConfig.get().noNausea) {
            ci.cancel();
        }
    }
}
