package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Drops the totem pop particle burst on the client only. The totem still works.
 * addParticle is @Nullable in 1.21.11 and already returns null when no factory exists,
 * so returning null here is safe for callers.
 */
@Mixin(ParticleManager.class)
public abstract class TotemParticlesMixin {
    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void aether$hideTotemParticles(ParticleEffect parameters, double x, double y, double z,
                                           double velocityX, double velocityY, double velocityZ,
                                           CallbackInfoReturnable<Particle> cir) {
        AetherConfig config = AetherConfig.get();
        if (!config.totemsTweaks || !config.hideTotemParticles) {
            return;
        }
        if (parameters.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
            cir.setReturnValue(null);
        }
    }
}
