package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No shade on Sodium. Sodium builds its own chunk meshes, so the vanilla hook in
 * NoShadeMixin never runs there. Sodium's light code asks its world slice for the
 * face brightness factor. That is the vanilla method getBrightness(Direction, boolean),
 * named method_24852 at runtime. Returning 1.0 for every face removes the directional
 * darkening, and light levels still apply.
 *
 * The target class belongs to Sodium, so this mixin is not remapped and the method
 * name is the runtime name. It lives in its own config with required=false, so a game
 * without Sodium starts normally.
 */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class SodiumShadeMixin {
    @Inject(method = "method_24852", at = @At("HEAD"), cancellable = true, remap = false)
    private void aether$noShade(Direction direction, boolean shaded, CallbackInfoReturnable<Float> cir) {
        if (AetherConfig.get().noShade) {
            cir.setReturnValue(1.0F);
        }
    }
}
