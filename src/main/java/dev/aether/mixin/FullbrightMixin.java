package dev.aether.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.aether.AetherConfig;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fullbright: 1.21.11 builds the lightmap on the GPU and a gamma of 1.0 is only the top of the
 * normal brightness slider, so a gamma redirect does not make the world fully lit. Here the
 * finished lightmap texture is cleared to white while the option is on. The world render samples
 * it later in the same frame, so every block and sky light level reads as full bright.
 * options.txt is not touched.
 */
@Mixin(LightmapTextureManager.class)
public abstract class FullbrightMixin {
    private static final int AETHER_WHITE = 0xFFFFFFFF;

    @Shadow
    @Final
    private GpuTexture glTexture;

    @Inject(method = "update", at = @At("TAIL"))
    private void aether$fullbright(float tickProgress, CallbackInfo ci) {
        if (!AetherConfig.get().fullbright) {
            return;
        }
        // Same call the constructor uses to make the texture white.
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.glTexture, AETHER_WHITE);
    }
}
