package dev.aether;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/**
 * Vanilla-widget settings screen. No images, no external UI library.
 */
public final class AetherConfigScreen extends Screen {
    private static final int WIDTH = 210;
    private static final int ROW = 22;

    private final Screen parent;

    public AetherConfigScreen(Screen parent) {
        super(Text.translatable("aether.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AetherConfig config = AetherConfig.get();
        int x = this.width / 2 - WIDTH / 2;
        int y = Math.max(26, this.height / 2 - 5 * ROW - 10);

        this.addDrawableChild(toggle(x, y, "noGlow", config.noGlow, v -> config.noGlow = v));
        y += ROW;
        this.addDrawableChild(toggle(x, y, "fullbright", config.fullbright, v -> config.fullbright = v));
        y += ROW;
        this.addDrawableChild(toggle(x, y, "crosshairIndicator", config.crosshairIndicator,
                v -> config.crosshairIndicator = v));
        y += ROW;
        this.addDrawableChild(toggle(x, y, "shieldFixes", config.shieldFixes, v -> config.shieldFixes = v));
        y += ROW;
        this.addDrawableChild(new FloatSlider(x, y, WIDTH, 20,
                Text.translatable("aether.option.shieldOffsetY"), -2.0F, 4.0F, config.shieldOffsetY,
                v -> config.shieldOffsetY = Math.round(v * 100.0F) / 100.0F));
        y += ROW;
        this.addDrawableChild(toggle(x, y, "totemsTweaks", config.totemsTweaks, v -> config.totemsTweaks = v));
        y += ROW;
        this.addDrawableChild(new FloatSlider(x, y, WIDTH, 20,
                Text.translatable("aether.option.totemScale"), 0.25F, 2.5F, config.totemScale,
                v -> config.totemScale = Math.round(v * 100.0F) / 100.0F));
        y += ROW;
        this.addDrawableChild(toggle(x, y, "hideTotemParticles", config.hideTotemParticles,
                v -> config.hideTotemParticles = v));
        y += ROW + 6;

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> this.close())
                .dimensions(x, Math.min(y, this.height - 28), WIDTH, 20).build());
    }

    private ButtonWidget toggle(int x, int y, String key, boolean initial, Consumer<Boolean> setter) {
        boolean[] state = {initial};
        Text label = label(key, state[0]);
        return ButtonWidget.builder(label, button -> {
            state[0] = !state[0];
            setter.accept(state[0]);
            AetherConfig.get().save();
            button.setMessage(label(key, state[0]));
        }).dimensions(x, y, WIDTH, 20).build();
    }

    private static Text label(String key, boolean on) {
        return Text.translatable("aether.option." + key)
                .append(": ")
                .append(Text.translatable(on ? "aether.on" : "aether.off"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        // Save on the way out, and go back to the parent screen.
        AetherConfig.get().save();
        this.client.setScreen(this.parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static final class FloatSlider extends SliderWidget {
        private final Text name;
        private final float min;
        private final float max;
        private final Consumer<Float> setter;

        FloatSlider(int x, int y, int width, int height, Text name, float min, float max, float value,
                    Consumer<Float> setter) {
            super(x, y, width, height, Text.empty(), (value - min) / (max - min));
            this.name = name;
            this.min = min;
            this.max = max;
            this.setter = setter;
            this.updateMessage();
        }

        private float current() {
            return this.min + (this.max - this.min) * (float) this.value;
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Text.empty().append(this.name).append(": " + String.format("%.2f", current())));
        }

        @Override
        protected void applyValue() {
            this.setter.accept(current());
        }
    }
}
