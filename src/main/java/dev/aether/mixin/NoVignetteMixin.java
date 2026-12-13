package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vignette: the dark corners that grow in low light. Stopping this draw call also stops the
 * world-border tint that uses the same layer. Visual only.
 */
@Mixin(InGameHud.class)
public abstract class NoVignetteMixin {
    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
    private void aether$noVignette(DrawContext context, Entity entity, CallbackInfo ci) {
        if (AetherConfig.get().noVignette) {
            ci.cancel();
        }
    }
}
