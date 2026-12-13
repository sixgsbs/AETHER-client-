package dev.aether;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Motion blur, without a shader pack.
 *
 * The game draws the world into its main framebuffer. At the moment the head-up display is
 * about to draw, the world frame is finished. We keep a copy of it in a texture of our own.
 * On the next frame we draw that copy over the new frame with a low alpha, then save the new
 * frame again. The eye sees the last frame on top of this one, so fast turns and movement
 * leave a soft trail. Standing still changes nothing, because the two frames are the same.
 *
 * The copy is a GPU to GPU copy, so it costs very little. No image is sent to the server.
 *
 * If a phone driver refuses the copy or the draw, the feature turns itself off for the session
 * and writes one line to the log. It does not throw again on every frame.
 */
public final class MotionBlur {
    private static final Logger LOG = LoggerFactory.getLogger("aether");
    private static final Identifier FRAME_ID = Identifier.of("aether", "motion_blur_frame");
    private static NativeImageBackedTexture frame;
    private static int frameWidth;
    private static int frameHeight;
    private static boolean hasFrame;
    private static boolean disabled;

    private MotionBlur() {
    }

    /**
     * Call once per frame, right before the head-up display draws.
     */
    public static void beforeHud(DrawContext context, MinecraftClient client) {
        AetherConfig config = AetherConfig.get();
        if (disabled || !config.motionBlur || client.world == null || client.currentScreen != null
                || client.getFramebuffer() == null) {
            hasFrame = false;
            return;
        }

        int width = client.getFramebuffer().textureWidth;
        int height = client.getFramebuffer().textureHeight;
        if (width <= 0 || height <= 0) {
            hasFrame = false;
            return;
        }
        if (frame == null || frameWidth != width || frameHeight != height) {
            create(client, width, height);
        }
        if (frame == null) {
            return;
        }

        GpuTexture source = client.getFramebuffer().getColorAttachment();
        GpuTexture target = frame.getGlTexture();
        if (source == null || target == null || target.isClosed() || source.getWidth(0) < width
                || source.getHeight(0) < height) {
            hasFrame = false;
            return;
        }

        try {
            // Draw last frame on top of this one. Alpha is the strength.
            if (hasFrame) {
                int alpha = MathHelper.clamp(Math.round(config.motionBlurStrength * 255.0F), 0, 255);
                int color = (alpha << 24) | 0xFFFFFF;
                RenderPipeline pipeline = RenderPipelines.GUI_TEXTURED;
                context.drawTexture(pipeline, FRAME_ID, 0, 0, 0.0F, 0.0F,
                        client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(),
                        width, height, color);
            }

            // Save this frame for the next one. The head-up display is not in it yet.
            RenderSystem.getDevice().createCommandEncoder()
                    .copyTextureToTexture(source, target, 0, 0, 0, 0, 0, width, height);
            hasFrame = true;
        } catch (Throwable failed) {
            disabled = true;
            hasFrame = false;
            frame = null;
            LOG.warn("[AETHER] Motion blur is off: this device refused the frame copy ({}).",
                    failed.toString());
        }
    }

    private static void create(MinecraftClient client, int width, int height) {
        hasFrame = false;
        try {
            if (frame != null) {
                frame.close();
                frame = null;
            }
            NativeImageBackedTexture texture =
                    new NativeImageBackedTexture("aether motion blur", width, height, false);
            client.getTextureManager().registerTexture(FRAME_ID, texture);
            frame = texture;
            frameWidth = width;
            frameHeight = height;
        } catch (Throwable failed) {
            frame = null;
            disabled = true;
            LOG.warn("[AETHER] Motion blur is off: this device could not make the frame texture ({}).",
                    failed.toString());
        }
    }
}
