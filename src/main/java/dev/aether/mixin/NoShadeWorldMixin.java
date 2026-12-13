package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No shade, applied one level lower than the block renderer.
 *
 * The client world is the object every block face asks for its brightness factor. That factor is
 * where the directional darkening comes from: top 1.0, sides 0.8 and 0.6, bottom 0.5, and 0.9 in
 * a dim dimension. Answering 1.0 here removes the darkening for every renderer that asks the
 * client world, so a hook that only sits in the block renderer cannot be the only one.
 *
 * Light levels still apply, so caves stay dark. Nothing is sent to the server.
 */
@Mixin(ClientWorld.class)
public abstract class NoShadeWorldMixin {
    @Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
    private void aether$noShade(Direction direction, boolean shaded, CallbackInfoReturnable<Float> cir) {
        if (AetherConfig.get().noShade) {
            cir.setReturnValue(1.0F);
        }
    }
}
