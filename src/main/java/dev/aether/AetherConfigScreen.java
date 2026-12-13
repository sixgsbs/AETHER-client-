package dev.aether;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Vanilla-widget settings screen. No images, no external UI library.
 * Every feature has a row here. The list fits small phone screens: it scrolls with the mouse
 * wheel or with the Up/Down buttons, so touch screens can reach the last row too.
 */
public final class AetherConfigScreen extends Screen {
    private static final int WIDTH = 210;
    private static final int ROW = 22;
    private static final int ROW_COUNT = 23;
    private static final int LIST_TOP = 28;
    private static final int LIST_BOTTOM = 32;

    private final Screen parent;
    private final List<ClickableWidget> rows = new ArrayList<>();
    private final List<ClickableWidget> bottomRows = new ArrayList<>();
    private ButtonWidget doneButton;
    private int scroll;

    public AetherConfigScreen(Screen parent) {
        super(Text.translatable("aether.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.rows.clear();
        this.bottomRows.clear();
        AetherConfig config = AetherConfig.get();
        int viewHeight = Math.max(1, this.height - LIST_TOP - LIST_BOTTOM);
        int maxScroll = Math.max(0, contentHeight() - viewHeight);
        this.scroll = MathHelper.clamp(this.scroll, 0, maxScroll);

        int x = this.width / 2 - WIDTH / 2;
        int y = LIST_TOP - this.scroll;

        addToggle(x, y, "noGlow", config.noGlow, v -> config.noGlow = v);
        y += ROW;
        addToggle(x, y, "fullbright", config.fullbright, v -> config.fullbright = v);
        y += ROW;
        addToggle(x, y, "noFog", config.noFog, v -> config.noFog = v);
        y += ROW;
        addToggle(x, y, "noShade", config.noShade, v -> config.noShade = v);
        y += ROW;
        addToggle(x, y, "noFire", config.noFire, v -> config.noFire = v);
        y += ROW;
        addToggle(x, y, "noWaterOverlay", config.noWaterOverlay, v -> config.noWaterOverlay = v);
        y += ROW;
        addToggle(x, y, "noVignette", config.noVignette, v -> config.noVignette = v);
        y += ROW;
        addToggle(x, y, "noHurtTilt", config.noHurtTilt, v -> config.noHurtTilt = v);
        y += ROW;
        addToggle(x, y, "noNausea", config.noNausea, v -> config.noNausea = v);
        y += ROW;
        addToggle(x, y, "noBlockParticles", config.noBlockParticles, v -> config.noBlockParticles = v);
        y += ROW;
        addToggle(x, y, "noSleepOverlay", config.noSleepOverlay, v -> config.noSleepOverlay = v);
        y += ROW;
        addToggle(x, y, "noSpyglassOverlay", config.noSpyglassOverlay, v -> config.noSpyglassOverlay = v);
        y += ROW;
        addToggle(x, y, "crosshairIndicator", config.crosshairIndicator, v -> config.crosshairIndicator = v);
        y += ROW;
        addToggle(x, y, "crosshairTint", config.crosshairTint, v -> config.crosshairTint = v);
        y += ROW;
        addToggle(x, y, "crosshairBrackets", config.crosshairBrackets, v -> config.crosshairBrackets = v);
        y += ROW;
        addToggle(x, y, "crosshairCritColor", config.crosshairCritColor, v -> config.crosshairCritColor = v);
        y += ROW;
        addSlider(x, y, "crosshairScale", 0.5F, 2.5F, config.crosshairScale, v -> config.crosshairScale = v);
        y += ROW;
        addToggle(x, y, "shieldFixes", config.shieldFixes, v -> config.shieldFixes = v);
        y += ROW;
        addSlider(x, y, "shieldOffsetY", -3.0F, 3.0F, config.shieldOffsetY, v -> config.shieldOffsetY = v);
        y += ROW;
        addSlider(x, y, "shieldOffsetZ", -3.0F, 3.0F, config.shieldOffsetZ, v -> config.shieldOffsetZ = v);
        y += ROW;
        addToggle(x, y, "totemsTweaks", config.totemsTweaks, v -> config.totemsTweaks = v);
        y += ROW;
        addSlider(x, y, "totemScale", 0.25F, 2.5F, config.totemScale, v -> config.totemScale = v);
        y += ROW;
        addToggle(x, y, "hideTotemParticles", config.hideTotemParticles, v -> config.hideTotemParticles = v);

        // Bottom bar: Done, plus Up/Down so a touch screen can scroll the list.
        int buttonY = this.height - 26;
        int doneWidth = WIDTH - 52;
        this.doneButton = ButtonWidget.builder(Text.translatable("gui.done"), b -> this.close())
                .dimensions(x, buttonY, doneWidth, 20).build();
        ButtonWidget up = ButtonWidget.builder(Text.literal("Up"), b -> scrollBy(-3 * ROW))
                .dimensions(x + doneWidth + 2, buttonY, 24, 20).build();
        ButtonWidget down = ButtonWidget.builder(Text.literal("Dn"), b -> scrollBy(3 * ROW))
                .dimensions(x + doneWidth + 28, buttonY, 24, 20).build();
        up.active = this.scroll > 0;
        down.active = this.scroll < maxScroll;

        this.addDrawableChild(this.doneButton);
        this.addDrawableChild(up);
        this.addDrawableChild(down);
        this.bottomRows.add(this.doneButton);
        this.bottomRows.add(up);
        this.bottomRows.add(down);
    }

    private static int contentHeight() {
        return ROW_COUNT * ROW + 4;
    }

    private void scrollBy(int delta) {
        int viewHeight = Math.max(1, this.height - LIST_TOP - LIST_BOTTOM);
        int maxScroll = Math.max(0, contentHeight() - viewHeight);
        int next = MathHelper.clamp(this.scroll + delta, 0, maxScroll);
        if (next != this.scroll) {
            this.scroll = next;
            this.clearAndInit();
        }
    }

    private void addToggle(int x, int y, String key, boolean initial, Consumer<Boolean> setter) {
        boolean[] state = {initial};
        ButtonWidget button = ButtonWidget.builder(label(key, state[0]), b -> {
            state[0] = !state[0];
            setter.accept(state[0]);
            AetherConfig.get().save();
            b.setMessage(label(key, state[0]));
        }).dimensions(x, y, WIDTH, 20).build();
        this.rows.add(button);
        this.addDrawableChild(button);
    }

    private void addSlider(int x, int y, String key, float min, float max, float value, Consumer<Float> setter) {
        FloatSlider slider = new FloatSlider(x, y, WIDTH, 20, Text.translatable("aether.option." + key),
                min, max, value, v -> setter.accept(Math.round(v * 100.0F) / 100.0F));
        this.rows.add(slider);
        this.addDrawableChild(slider);
    }

    private static Text label(String key, boolean on) {
        return Text.translatable("aether.option." + key)
                .append(": ")
                .append(Text.translatable(on ? "aether.on" : "aether.off"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x99000000);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFFFF);

        int viewTop = LIST_TOP - 4;
        int viewBottom = this.height - LIST_BOTTOM + 4;

        context.enableScissor(0, viewTop, this.width, viewBottom);
        for (ClickableWidget row : this.rows) {
            row.render(context, mouseX, mouseY, delta);
        }
        context.disableScissor();

        for (ClickableWidget row : this.bottomRows) {
            row.render(context, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int viewHeight = Math.max(1, this.height - LIST_TOP - LIST_BOTTOM);
        int maxScroll = Math.max(0, contentHeight() - viewHeight);
        int next = MathHelper.clamp(this.scroll - (int) (verticalAmount * ROW), 0, maxScroll);
        if (next != this.scroll) {
            this.scroll = next;
            this.clearAndInit();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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

        private long lastSave;

        @Override
        protected void applyValue() {
            this.setter.accept(current());
            // Write at most every 400 ms while the slider moves, not once per pixel.
            long now = System.currentTimeMillis();
            if (now - this.lastSave > 400L) {
                this.lastSave = now;
                AetherConfig.get().save();
            }
        }
    }
}
