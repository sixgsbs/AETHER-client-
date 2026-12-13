package dev.aether.mixin;

import dev.aether.AetherConfig;
import net.minecraft.client.render.block.BlockModelRenderer;
import net.minecraft.client.render.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * No shade: Minecraft darkens block faces by direction (top 1.0, sides 0.8 and 0.6, bottom 0.5).
 * Every quad asks BakedQuad.shade() before that factor is applied, so answering "false" gives all
 * faces the same brightness. Light levels still apply, so caves stay dark. Visual only.
 *
 * Two paths draw block quads: flat (no smooth lighting) and smooth (with ambient occlusion).
 * Each path needs its own redirect, and each redirect needs its method name.
 *
 * Chunk meshes keep the old shading until they rebuild, so AetherClient asks for a terrain update
 * when this setting changes.
 */
@Mixin(BlockModelRenderer.class)
public abstract class NoShadeMixin {
    @Redirect(
            method = "renderQuadsFlat",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/model/BakedQuad;shade()Z"
            )
    )
    private boolean aether$noShadeFlat(BakedQuad quad) {
        return aether$shade(quad);
    }

    @Redirect(
            method = "renderQuadsSmooth",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/model/BakedQuad;shade()Z"
            )
    )
    private boolean aether$noShadeSmooth(BakedQuad quad) {
        return aether$shade(quad);
    }

    private static boolean aether$shade(BakedQuad quad) {
        if (AetherConfig.get().noShade) {
            return false;
        }
        return quad.shade();
    }
}
