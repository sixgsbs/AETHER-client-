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
 * Block break particles: the small block bits that fly out while a block breaks. This hook drops
 * only the BLOCK particle type on the client, which helps low-end phones. addParticle is @Nullable
 * in 1.21.11 and already returns null when no factory exists, so returning null is safe.
 */
@Mixin(ParticleManager.class)
public abstract class NoBlockParticlesMixin {
    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void aether$noBlockParticles(ParticleEffect parameters, double x, double y, double z,
                                         double velocityX, double velocityY, double velocityZ,
                                         CallbackInfoReturnable<Particle> cir) {
        if (AetherConfig.get().noBlockParticles && parameters.getType() == ParticleTypes.BLOCK) {
            cir.setReturnValue(null);
        }
    }
}
