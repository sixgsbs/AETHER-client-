package dev.aether;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * AETHER settings, sidebar style. A narrow list on the left holds the modules; one module is
 * selected at a time and its switches fill the right side. Everything is drawn by hand with
 * rectangles and text, so the mod needs no images and no UI library.
 *
 * Scrolling costs nothing: rows are drawn at an offset and never rebuilt, so a weak phone
 * stays smooth. The list scrolls with the wheel, the thin bar, or the two arrows, so a touch
 * screen can reach every row.
 */
public final class AetherConfigScreen extends Screen {
    private static final int MAX_PANEL_W = 330;
    private static final int MAX_PANEL_H = 224;
    private static final int MAX_SIDEBAR_W = 100;
    private static final int MIN_SIDEBAR_W = 68;
    private static final int PAD = 8;
    private static final int TITLE_H = 24;
    private static final int FOOTER_H = 30;
    private static final int ROW_GAP = 3;
    private static final int SWITCH_W = 22;
    private static final int SWITCH_H = 12;

    private static final int PANEL_COLOR = 0xF0121212;
    private static final int SIDEBAR_COLOR = 0xFF181818;
    private static final int BORDER_COLOR = 0xFF303030;
    private static final int LINE_COLOR = 0x30FFFFFF;
    private static final int TEXT_COLOR = 0xFFEDEDED;
    private static final int MUTED_COLOR = 0xFF9C9C9C;
    private static final int ON_COLOR = 0xFF4CC26A;
    private static final int SWITCH_OFF = 0xFF3A3A3A;
    private static final int BAR_TRACK = 0x30FFFFFF;
    private static final int BAR_THUMB = 0xFFB0B0B0;

    private final Screen parent;
    private final List<Module> modules = new ArrayList<>();
    private int selected;
    private int scroll;
    private Row draggedRow;
    private boolean draggingBar;
    private int contentBarLeft;
    private ButtonWidget doneButton;

    public AetherConfigScreen(Screen parent) {
        super(Text.translatable("aether.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.modules.clear();
        AetherConfig config = AetherConfig.get();

        this.modules.add(new Module(Text.translatable("aether.module.world"), 0xFF6FCF7C, List.of(
                toggle("noGlow", () -> config.noGlow, v -> config.noGlow = v),
                toggle("fullbright", () -> config.fullbright, v -> config.fullbright = v),
                toggle("noFog", () -> config.noFog, v -> config.noFog = v),
                toggle("noShade", () -> config.noShade, v -> config.noShade = v),
                toggle("noBlockParticles", () -> config.noBlockParticles, v -> config.noBlockParticles = v)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.screen"), 0xFF6FB7FF, List.of(
                toggle("noFire", () -> config.noFire, v -> config.noFire = v),
                toggle("noWaterOverlay", () -> config.noWaterOverlay, v -> config.noWaterOverlay = v),
                toggle("noVignette", () -> config.noVignette, v -> config.noVignette = v),
                toggle("noHurtTilt", () -> config.noHurtTilt, v -> config.noHurtTilt = v),
                toggle("noNausea", () -> config.noNausea, v -> config.noNausea = v),
                toggle("noSleepOverlay", () -> config.noSleepOverlay, v -> config.noSleepOverlay = v),
                toggle("noSpyglassOverlay", () -> config.noSpyglassOverlay, v -> config.noSpyglassOverlay = v),
                toggle("motionBlur", () -> config.motionBlur, v -> config.motionBlur = v),
                slider("motionBlurStrength", 0.1F, 0.9F, () -> config.motionBlurStrength,
                        v -> config.motionBlurStrength = v, null)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.crosshair"), 0xFFFF7A7A, List.of(
                toggle("crosshairIndicator", () -> config.crosshairIndicator, v -> config.crosshairIndicator = v),
                toggle("crosshairTint", () -> config.crosshairTint, v -> config.crosshairTint = v),
                toggle("crosshairBrackets", () -> config.crosshairBrackets, v -> config.crosshairBrackets = v),
                toggle("crosshairCritColor", () -> config.crosshairCritColor, v -> config.crosshairCritColor = v),
                slider("crosshairScale", 0.5F, 2.5F, () -> config.crosshairScale,
                        v -> config.crosshairScale = v, null)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.hands"), 0xFFFFC46F, List.of(
                toggle("shieldFixes", () -> config.shieldFixes, v -> config.shieldFixes = v),
                slider("shieldOffsetY", -3.0F, 3.0F, () -> config.shieldOffsetY,
                        v -> config.shieldOffsetY = v, () -> config.shieldFixes = true),
                slider("shieldOffsetZ", -3.0F, 3.0F, () -> config.shieldOffsetZ,
                        v -> config.shieldOffsetZ = v, () -> config.shieldFixes = true)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.totems"), 0xFFB48CFF, List.of(
                slider("totemScale", 0.25F, 2.5F, () -> config.totemScale, v -> config.totemScale = v, null),
                toggle("hideTotemParticles", () -> config.hideTotemParticles, v -> config.hideTotemParticles = v),
                toggle("hideTotemPop", () -> config.hideTotemPop, v -> config.hideTotemPop = v)
        )));

        this.selected = MathHelper.clamp(this.selected, 0, this.modules.size() - 1);
        this.scroll = MathHelper.clamp(this.scroll, 0, maxScroll());
        this.draggedRow = null;
        this.draggingBar = false;

        this.contentBarLeft = contentX() + contentW() + 2;
        this.doneButton = ButtonWidget
                .builder(Text.translatable("gui.done"), b -> this.close())
                .dimensions(contentX() + (contentW() - 90) / 2, panelTop() + panelH() - 25, 90, 20)
                .build();
        this.addDrawableChild(this.doneButton);
    }

    // ---- layout -----------------------------------------------------------

    private int panelW() {
        return Math.min(MAX_PANEL_W, this.width - 8);
    }

    private int panelH() {
        return Math.min(this.height - 8, MAX_PANEL_H);
    }

    private int panelLeft() {
        return (this.width - panelW()) / 2;
    }

    private int panelTop() {
        return (this.height - panelH()) / 2;
    }

    private int sidebarWidth() {
        return MathHelper.clamp(Math.round(panelW() * 0.30F), MIN_SIDEBAR_W, MAX_SIDEBAR_W);
    }

    private int contentX() {
        return panelLeft() + sidebarWidth() + PAD;
    }

    private int contentW() {
        return panelLeft() + panelW() - PAD - contentX() - 5;
    }

    private int contentTop() {
        return panelTop() + TITLE_H + 2;
    }

    private int contentBottom() {
        return panelTop() + panelH() - FOOTER_H;
    }

    private int viewHeight() {
        return Math.max(1, contentBottom() - contentTop());
    }

    private int moduleY(int index) {
        return panelTop() + TITLE_H + 4 + index * 24;
    }

    private int moduleW() {
        return sidebarWidth() - 12;
    }

    private Module module() {
        return this.modules.get(this.selected);
    }

    private int pageHeight() {
        int height = 0;
        for (Row row : module().rows()) {
            height += row.height() + ROW_GAP;
        }
        return Math.max(0, height - ROW_GAP);
    }

    private int maxScroll() {
        return Math.max(0, pageHeight() - viewHeight());
    }

    private void scrollBy(int delta) {
        int next = MathHelper.clamp(this.scroll + delta, 0, maxScroll());
        if (next != this.scroll) {
            this.scroll = next;
        }
    }

    private int arrowUpX() {
        return contentX() + contentW() - 36;
    }

    private int arrowY() {
        return panelTop() + 5;
    }

    private int thumbHeight() {
        int view = viewHeight();
        int page = pageHeight();
        if (page <= 0) {
            return view;
        }
        return MathHelper.clamp(Math.round(view * (view / (float) page)), 16, view);
    }

    private int thumbTop() {
        int max = maxScroll();
        if (max == 0) {
            return contentTop();
        }
        int room = viewHeight() - thumbHeight();
        return contentTop() + Math.round(room * (this.scroll / (float) max));
    }

    // ---- rows -------------------------------------------------------------

    private Row toggle(String key, BooleanSupplier getter, Consumer<Boolean> setter) {
        return new ToggleRow(Text.translatable("aether.option." + key), getter, setter);
    }

    private Row slider(String key, float min, float max, Supplier<Float> getter, Consumer<Float> setter,
                       Runnable onStart) {
        return new SliderRow(Text.translatable("aether.option." + key), min, max, getter, setter, onStart);
    }

    private abstract class Row {
        final Text label;

        Row(Text label) {
            this.label = label;
        }

        abstract int height();

        abstract void draw(DrawContext context, int x, int y, int width, boolean hovered);

        abstract void click(double mouseX, int x, int y, int width);

        void drag(double mouseX, int x, int width) {
        }

        void release() {
        }
    }

    private final class ToggleRow extends Row {
        private final BooleanSupplier getter;
        private final Consumer<Boolean> setter;

        ToggleRow(Text label, BooleanSupplier getter, Consumer<Boolean> setter) {
            super(label);
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        int height() {
            return 20;
        }

        @Override
        void draw(DrawContext context, int x, int y, int width, boolean hovered) {
            boolean on = this.getter.getAsBoolean();
            int background = hovered ? 0x33FFFFFF : 0x14FFFFFF;
            context.fill(x, y, x + width, y + 20, background);
            if (on) {
                context.fill(x, y, x + 2, y + 20, module().accent());
            }

            int switchX = x + width - SWITCH_W - 6;
            int switchY = y + (20 - SWITCH_H) / 2;
            context.fill(switchX, switchY, switchX + SWITCH_W, switchY + SWITCH_H,
                    on ? ON_COLOR : SWITCH_OFF);
            int knobX = on ? switchX + SWITCH_W - 10 : switchX + 2;
            context.fill(knobX, switchY + 2, knobX + 8, switchY + SWITCH_H - 2, 0xFFFFFFFF);

            int textX = x + 8;
            int textY = y + 6;
            int color = on ? TEXT_COLOR : MUTED_COLOR;
            int room = switchX - textX - 4;
            context.drawTextWithShadow(AetherConfigScreen.this.textRenderer,
                    fit(this.label, room), textX, textY, color);
        }

        @Override
        void click(double mouseX, int x, int y, int width) {
            this.setter.accept(!this.getter.getAsBoolean());
            AetherConfig.get().save();
        }
    }

    private final class SliderRow extends Row {
        private final float min;
        private final float max;
        private final Supplier<Float> getter;
        private final Consumer<Float> setter;
        private final Runnable onStart;
        private boolean dragging;

        SliderRow(Text label, float min, float max, Supplier<Float> getter, Consumer<Float> setter,
                  Runnable onStart) {
            super(label);
            this.min = min;
            this.max = max;
            this.getter = getter;
            this.setter = setter;
            this.onStart = onStart;
        }

        private float value() {
            Float read = this.getter.get();
            return MathHelper.clamp(read == null ? this.min : read, this.min, this.max);
        }

        @Override
        int height() {
            return 26;
        }

        @Override
        void draw(DrawContext context, int x, int y, int width, boolean hovered) {
            float value = value();
            float ratio = this.max > this.min ? (value - this.min) / (this.max - this.min) : 0.0F;
            int accent = module().accent();

            context.fill(x, y, x + width, y + 26, (hovered || this.dragging) ? 0x33FFFFFF : 0x14FFFFFF);
            context.drawTextWithShadow(AetherConfigScreen.this.textRenderer, this.label, x + 8, y + 4, TEXT_COLOR);

            Text shown = Text.literal(String.format(Locale.ROOT, "%.2f", value));
            context.drawTextWithShadow(AetherConfigScreen.this.textRenderer, shown,
                    x + width - 8 - AetherConfigScreen.this.textRenderer.getWidth(shown), y + 4, accent);

            int trackLeft = x + 8;
            int trackRight = x + width - 8;
            int trackY = y + 19;
            context.fill(trackLeft, trackY, trackRight, trackY + 2, 0x40FFFFFF);
            int knobX = trackLeft + Math.round((trackRight - trackLeft) * ratio);
            if (knobX > trackLeft) {
                context.fill(trackLeft, trackY, knobX, trackY + 2, accent);
            }
            context.fill(knobX - 2, trackY - 3, knobX + 2, trackY + 5, 0xFFEDEDED);
        }

        @Override
        void click(double mouseX, int x, int y, int width) {
            this.dragging = true;
            if (this.onStart != null) {
                this.onStart.run();
            }
            this.drag(mouseX, x, width);
        }

        @Override
        void drag(double mouseX, int x, int width) {
            int trackLeft = x + 8;
            int trackRight = x + width - 8;
            int span = trackRight - trackLeft;
            if (span <= 0) {
                return;
            }
            float ratio = (float) MathHelper.clamp((mouseX - trackLeft) / (double) span, 0.0, 1.0);
            float value = this.min + (this.max - this.min) * ratio;
            this.setter.accept(Math.round(value * 100.0F) / 100.0F);
        }

        @Override
        void release() {
            if (this.dragging) {
                this.dragging = false;
                AetherConfig.get().save();
            }
        }
    }

    private record Module(Text name, int accent, List<Row> rows) {
    }

    // ---- drawing ----------------------------------------------------------

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x99000000);

        int left = panelLeft();
        int top = panelTop();
        int right = left + panelW();
        int bottom = top + panelH();

        context.fill(left, top, right, bottom, PANEL_COLOR);
        context.fill(left, top, right, top + 1, BORDER_COLOR);
        context.fill(left, bottom - 1, right, bottom, BORDER_COLOR);
        context.fill(left, top, left + 1, bottom, BORDER_COLOR);
        context.fill(right - 1, top, right, bottom, BORDER_COLOR);

        int sidebar = sidebarWidth();
        context.fill(left + 1, top + 1, left + sidebar, bottom - 1, SIDEBAR_COLOR);
        context.fill(left + sidebar, top + 1, left + sidebar + 1, bottom - 1, BORDER_COLOR);
        context.fill(left + 1, top + TITLE_H, right - 1, top + TITLE_H + 1, LINE_COLOR);

        // Sidebar: title, module list.
        context.drawTextWithShadow(this.textRenderer, this.title, left + 9, top + 8, TEXT_COLOR);
        for (int i = 0; i < this.modules.size(); i++) {
            Module module = this.modules.get(i);
            int x = left + 6;
            int y = moduleY(i);
            boolean active = i == this.selected;
            boolean hovered = mouseX >= x && mouseX < x + moduleW() && mouseY >= y && mouseY < y + 20;
            if (active) {
                context.fill(x, y, x + moduleW(), y + 20, 0xFF2A2A2A);
                context.fill(x, y, x + 2, y + 20, module.accent());
            } else if (hovered) {
                context.fill(x, y, x + moduleW(), y + 20, 0x22FFFFFF);
            }
            context.fill(x + 9, y + 7, x + 15, y + 13, module.accent());
            context.drawTextWithShadow(this.textRenderer, fit(module.name(), moduleW() - 24), x + 20, y + 6,
                    active ? TEXT_COLOR : MUTED_COLOR);
        }

        // Content header: module name and the two scroll arrows.
        context.drawTextWithShadow(this.textRenderer, module().name(), contentX() + 2, top + 8, module().accent());
        drawArrow(context, arrowUpX(), arrowY(), "^", this.scroll > 0, mouseX, mouseY);
        drawArrow(context, arrowUpX() + 18, arrowY(), "v", this.scroll < maxScroll(), mouseX, mouseY);

        // Content rows, clipped to the page area.
        int top0 = contentTop();
        int bottom0 = contentBottom();
        int x0 = contentX();
        int w0 = contentW();
        context.enableScissor(x0 - 2, top0 - 2, x0 + w0 + 2, bottom0 + 2);
        int y = top0 - this.scroll;
        for (Row row : module().rows()) {
            boolean hovered = mouseX >= x0 && mouseX < x0 + w0 && mouseY >= y && mouseY < y + row.height();
            row.draw(context, x0, y, w0, hovered);
            y += row.height() + ROW_GAP;
        }
        context.disableScissor();

        if (maxScroll() > 0) {
            context.fill(this.contentBarLeft, top0, this.contentBarLeft + 3, bottom0, BAR_TRACK);
            int thumbTop = thumbTop();
            context.fill(this.contentBarLeft - 1, thumbTop, this.contentBarLeft + 4,
                    thumbTop + thumbHeight(), BAR_THUMB);
        }

        this.doneButton.render(context, mouseX, mouseY, delta);
    }

    /** Shortens a label that is wider than the room it has. */
    private Text fit(Text text, int maxWidth) {
        if (this.textRenderer.getWidth(text) <= maxWidth) {
            return text;
        }
        String cut = text.getString();
        while (!cut.isEmpty() && this.textRenderer.getWidth(cut + "..") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return Text.literal(cut + "..");
    }

    private void drawArrow(DrawContext context, int x, int y, String glyph, boolean active, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
        context.fill(x, y, x + 16, y + 16, hovered && active ? 0x44FFFFFF : 0x24FFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(glyph), x + 8, y + 4,
                active ? TEXT_COLOR : 0xFF606060);
    }

    // ---- input ------------------------------------------------------------

    private boolean inContent(double mouseX, double mouseY) {
        return mouseX >= contentX() && mouseX < contentX() + contentW()
                && mouseY >= contentTop() && mouseY < contentBottom();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }
        double mouseX = click.x();
        double mouseY = click.y();

        int left = panelLeft();
        for (int i = 0; i < this.modules.size(); i++) {
            int x = left + 6;
            int y = moduleY(i);
            if (mouseX >= x && mouseX < x + moduleW() && mouseY >= y && mouseY < y + 20) {
                if (i != this.selected) {
                    this.selected = i;
                    this.scroll = 0;
                }
                return true;
            }
        }

        if (mouseY >= arrowY() && mouseY < arrowY() + 16) {
            if (mouseX >= arrowUpX() && mouseX < arrowUpX() + 16) {
                scrollBy(-24);
                return true;
            }
            if (mouseX >= arrowUpX() + 18 && mouseX < arrowUpX() + 34) {
                scrollBy(24);
                return true;
            }
        }

        if (maxScroll() > 0 && mouseX >= this.contentBarLeft - 3 && mouseX <= this.contentBarLeft + 5
                && mouseY >= contentTop() && mouseY <= contentBottom()) {
            this.draggingBar = true;
            dragBarTo(mouseY);
            return true;
        }

        if (inContent(mouseX, mouseY)) {
            int y = contentTop() - this.scroll;
            for (Row row : module().rows()) {
                if (mouseY >= y && mouseY < y + row.height()) {
                    row.click(mouseX, contentX(), y, contentW());
                    this.draggedRow = row;
                    return true;
                }
                y += row.height() + ROW_GAP;
            }
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.draggedRow != null && click.button() == 0) {
            int y = contentTop() - this.scroll;
            for (Row row : module().rows()) {
                if (row == this.draggedRow) {
                    row.drag(click.x(), contentX(), contentW());
                    return true;
                }
                y += row.height() + ROW_GAP;
            }
        }
        if (this.draggingBar && click.button() == 0) {
            dragBarTo(click.y());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (this.draggedRow != null) {
            this.draggedRow.release();
            this.draggedRow = null;
            return true;
        }
        if (this.draggingBar) {
            this.draggingBar = false;
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (inContent(mouseX, mouseY) || maxScroll() > 0) {
            int next = MathHelper.clamp(this.scroll - (int) (verticalAmount * 24), 0, maxScroll());
            if (next != this.scroll) {
                this.scroll = next;
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void dragBarTo(double mouseY) {
        int max = maxScroll();
        int room = viewHeight() - thumbHeight();
        if (max <= 0 || room <= 0) {
            return;
        }
        double ratio = (mouseY - contentTop() - thumbHeight() / 2.0) / room;
        this.scroll = MathHelper.clamp((int) Math.round(ratio * max), 0, max);
    }

    @Override
    public void close() {
        AetherConfig.get().save();
        this.client.setScreen(this.parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
