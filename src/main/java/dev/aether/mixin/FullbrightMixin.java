package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fullbright: the lightmap reads gamma every frame. Here we hand it 1.0.
 * The value in options.txt is never touched, and nothing outside [0.0, 1.0] is used.
 */
@Mixin(LightmapTextureManager.class)
public abstract class FullbrightMixin {
    private static final Double AETHER_BRIGHTEST = 1.0D;

    @Redirect(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"
            )
    )
    private Object aether$fullbrightGamma(SimpleOption<?> option) {
        Object value = option.getValue();
        if (AetherConfig.get().fullbright && option == MinecraftClient.getInstance().options.getGamma()) {
            return AETHER_BRIGHTEST;
        }
        return value;
    }
}
