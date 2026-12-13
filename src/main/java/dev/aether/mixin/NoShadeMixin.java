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
 * Chunk meshes keep the old shading until they rebuild, so AetherClient asks for a terrain update
 * when this setting changes.
 */
@Mixin(BlockModelRenderer.class)
public abstract class NoShadeMixin {
    @Redirect(
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/model/BakedQuad;shade()Z"
            )
    )
    private boolean aether$noShade(BakedQuad quad) {
        if (AetherConfig.get().noShade) {
            return false;
        }
        return quad.shade();
    }
}
