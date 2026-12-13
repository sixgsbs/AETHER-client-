package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Drops the totem pop particle burst on the client only. The totem still works.
 * 1.21.11 plays the burst through an emitter (one per entity), not through single
 * particles, so the emitter method is the one that must stop. Single totem particles
 * are filtered as well, in case another code path makes them one by one.
 */
@Mixin(ParticleManager.class)
public abstract class TotemParticlesMixin {
    @Inject(
            method = "addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void aether$hideTotemEmitter(Entity entity, ParticleEffect effect, int maxAge, CallbackInfo ci) {
        if (AetherConfig.get().hideTotemParticles && effect.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
            ci.cancel();
        }
    }

    @Inject(
            method = "addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void aether$hideTotemEmitter(Entity entity, ParticleEffect effect, CallbackInfo ci) {
        if (AetherConfig.get().hideTotemParticles && effect.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
            ci.cancel();
        }
    }

    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void aether$hideTotemParticles(ParticleEffect parameters, double x, double y, double z,
                                           double velocityX, double velocityY, double velocityZ,
                                           CallbackInfoReturnable<Particle> cir) {
        if (AetherConfig.get().hideTotemParticles && parameters.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
            cir.setReturnValue(null);
        }
    }
}
