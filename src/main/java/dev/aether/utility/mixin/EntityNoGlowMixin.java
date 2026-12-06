package dev.aether.utility.mixin;

import dev.aether.utility.AetherUtilityClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityNoGlowMixin {
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void aether$disableGlowOutline(CallbackInfoReturnable<Boolean> cir) {
        if (AetherUtilityClient.config().noGlowEnabled) {
            cir.setReturnValue(false);
        }
    }
}
