package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NoGlow: the client asks hasOutline() before it draws a glow outline. We say no.
 * Visual only, nothing is sent to the server.
 */
@Mixin(MinecraftClient.class)
public abstract class NoGlowMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void aether$noGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (AetherConfig.get().noGlow) {
            cir.setReturnValue(false);
        }
    }
}
