package dev.aether;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Motion blur, without a shader pack.
 *
 * Two textures of the window size are kept. Just before the head-up display draws, the finished
 * world frame is copied into one of them, and the frame from the last frame is drawn over the
 * screen with a low alpha. Then the two textures swap. The next frame therefore never contains
 * its own blur, so a trail lasts exactly one frame and cannot build up.
 *
 * Standing still changes nothing, because both frames are the same. The copy is GPU to GPU, so
 * it costs very little, and no image is sent to the server.
 *
 * If a phone driver refuses the copy or the draw, the feature turns itself off for the session
 * and writes one line to the log.
 */
public final class MotionBlur {
    private static final Logger LOG = LoggerFactory.getLogger("aether");
    private static final Identifier ID_A = Identifier.of("aether", "motion_blur_a");
    private static final Identifier ID_B = Identifier.of("aether", "motion_blur_b");

    /** Last frame, drawn over the new one. */
    private static FrameTexture last;
    private static Identifier lastId;
    /** Frame that receives the new copy. */
    private static FrameTexture next;
    private static Identifier nextId;

    private static int frameWidth;
    private static int frameHeight;
    private static boolean hasLast;
    private static boolean disabled;

    private MotionBlur() {
    }

    /** Call once per frame, right before the head-up display draws. */
    public static void beforeHud(DrawContext context, MinecraftClient client) {
        AetherConfig config = AetherConfig.get();
        if (disabled || !config.motionBlur || client.world == null || client.currentScreen != null
                || client.getFramebuffer() == null) {
            hasLast = false;
            return;
        }

        GpuTexture source = client.getFramebuffer().getColorAttachment();
        if (source == null) {
            hasLast = false;
            return;
        }
        int width = source.getWidth(0);
        int height = source.getHeight(0);
        if (width <= 0 || height <= 0) {
            hasLast = false;
            return;
        }

        if (last == null || next == null || frameWidth != width || frameHeight != height) {
            if (!create(client, width, height)) {
                return;
            }
        }

        try {
            // 1. Save the clean frame first. The blur is not in it yet.
            RenderSystem.getDevice().createCommandEncoder()
                    .copyTextureToTexture(source, next.getGlTexture(), 0, 0, 0, 0, 0, width, height);

            // 2. Draw the frame before it over the screen. Alpha is the strength.
            if (hasLast) {
                int alpha = MathHelper.clamp(Math.round(config.motionBlurStrength * 0.55F * 255.0F), 0, 200);
                RenderPipeline pipeline = RenderPipelines.GUI_TEXTURED;
                context.drawTexture(pipeline, lastId, 0, 0, 0.0F, 0.0F,
                        client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(),
                        width, height, (alpha << 24) | 0xFFFFFF);
            }

            // 3. Swap, so the next frame draws this frame and copies into the other texture.
            FrameTexture spare = last;
            last = next;
            next = spare;
            Identifier spareId = lastId;
            lastId = nextId;
            nextId = spareId;
            hasLast = true;
        } catch (Throwable failed) {
            disable(failed);
        }
    }

    private static boolean create(MinecraftClient client, int width, int height) {
        hasLast = false;
        try {
            dispose();
            FrameTexture a = new FrameTexture("aether motion blur A", width, height);
            FrameTexture b = new FrameTexture("aether motion blur B", width, height);
            client.getTextureManager().registerTexture(ID_A, a);
            client.getTextureManager().registerTexture(ID_B, b);
            last = a;
            lastId = ID_A;
            next = b;
            nextId = ID_B;
            frameWidth = width;
            frameHeight = height;
            return true;
        } catch (Throwable failed) {
            disable(failed);
            return false;
        }
    }

    private static void dispose() {
        last = null;
        next = null;
        lastId = null;
        nextId = null;
    }

    private static void disable(Throwable failed) {
        disabled = true;
        hasLast = false;
        dispose();
        LOG.warn("[AETHER] Motion blur is off: this device refused the frame copy ({}).",
                failed.toString());
    }

    /**
     * A texture that lives only on the GPU. It has no CPU image, so it uses no phone memory
     * for pixels, and it is made writable so the frame copy can land in it.
     */
    private static final class FrameTexture extends AbstractTexture {
        FrameTexture(String label, int width, int height) {
            this.glTexture = RenderSystem.getDevice().createTexture(label, 15, TextureFormat.RGBA8,
                    width, height, 1, 1);
            this.glTextureView = RenderSystem.getDevice().createTextureView(this.glTexture);
            this.sampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        }
    }
}
