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
 * Touch first: a whole row is the button, the switch is large, and a slider can be dragged from
 * anywhere on its track. The page scrolls with the wheel, the bar or the two arrows, so a phone
 * can reach every row.
 *
 * Scrolling costs nothing: rows are drawn at an offset and never rebuilt.
 */
public final class AetherConfigScreen extends Screen {
    private static final int MAX_PANEL_W = 344;
    private static final int MAX_PANEL_H = 242;
    private static final int MAX_SIDEBAR_W = 110;
    private static final int MIN_SIDEBAR_W = 84;
    private static final int PAD = 10;
    private static final int HEADER_H = 32;
    private static final int FOOTER_H = 38;
    private static final int ROW_GAP = 4;
    private static final int SWITCH_W = 26;
    private static final int SWITCH_H = 14;
    private static final int MODULE_H = 26;
    private static final int MODULE_GAP = 2;

    private static final int SHADOW_COLOR = 0x66000000;
    private static final int PANEL_COLOR = 0xF0131518;
    private static final int SIDEBAR_COLOR = 0xFF0F1113;
    private static final int BORDER_COLOR = 0xFF2C3238;
    private static final int SLOT_COLOR = 0xFF1B1F24;
    private static final int SLOT_HOVER = 0x1AFFFFFF;
    private static final int LINE_COLOR = 0x24FFFFFF;
    private static final int TEXT_COLOR = 0xFFF2F4F6;
    private static final int MUTED_COLOR = 0xFF8D949C;
    private static final int TRACK_OFF = 0xFF2B3138;
    private static final int KNOB_COLOR = 0xFFF7F9FB;
    private static final int BAR_TRACK = 0x24FFFFFF;

    private final Screen parent;
    private final List<Module> modules = new ArrayList<>();
    private int selected;
    private int scroll;
    private Row draggedRow;
    private boolean draggingBar;
    private int contentBarLeft;
    private ButtonWidget doneButton;
    private String version = "";

    public AetherConfigScreen(Screen parent) {
        super(Text.translatable("aether.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.modules.clear();
        AetherConfig config = AetherConfig.get();

        this.modules.add(new Module(Text.translatable("aether.module.world"), 0xFF5FCB77, List.of(
                toggle("noGlow", () -> config.noGlow, v -> config.noGlow = v),
                toggle("fullbright", () -> config.fullbright, v -> config.fullbright = v),
                toggle("noFog", () -> config.noFog, v -> config.noFog = v),
                toggle("noShade", () -> config.noShade, v -> config.noShade = v),
                toggle("noBlockParticles", () -> config.noBlockParticles, v -> config.noBlockParticles = v)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.screen"), 0xFF63A9F5, List.of(
                toggle("motionBlur", () -> config.motionBlur, v -> config.motionBlur = v),
                slider("motionBlurStrength", 0.1F, 0.9F, () -> config.motionBlurStrength,
                        v -> config.motionBlurStrength = v, () -> config.motionBlur = true),
                toggle("noFire", () -> config.noFire, v -> config.noFire = v),
                toggle("noWaterOverlay", () -> config.noWaterOverlay, v -> config.noWaterOverlay = v),
                toggle("noVignette", () -> config.noVignette, v -> config.noVignette = v),
                toggle("noHurtTilt", () -> config.noHurtTilt, v -> config.noHurtTilt = v),
                toggle("noNausea", () -> config.noNausea, v -> config.noNausea = v),
                toggle("noSleepOverlay", () -> config.noSleepOverlay, v -> config.noSleepOverlay = v),
                toggle("noSpyglassOverlay", () -> config.noSpyglassOverlay, v -> config.noSpyglassOverlay = v)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.crosshair"), 0xFFF5737B, List.of(
                toggle("crosshairIndicator", () -> config.crosshairIndicator, v -> config.crosshairIndicator = v),
                toggle("crosshairTint", () -> config.crosshairTint, v -> config.crosshairTint = v),
                toggle("crosshairBrackets", () -> config.crosshairBrackets, v -> config.crosshairBrackets = v),
                toggle("crosshairCritColor", () -> config.crosshairCritColor, v -> config.crosshairCritColor = v),
                slider("crosshairScale", 0.5F, 2.5F, () -> config.crosshairScale,
                        v -> config.crosshairScale = v, null)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.hands"), 0xFFF0B65E, List.of(
                toggle("shieldFixes", () -> config.shieldFixes, v -> config.shieldFixes = v),
                slider("shieldOffsetY", -3.0F, 3.0F, () -> config.shieldOffsetY,
                        v -> config.shieldOffsetY = v, () -> config.shieldFixes = true),
                slider("shieldOffsetZ", -3.0F, 3.0F, () -> config.shieldOffsetZ,
                        v -> config.shieldOffsetZ = v, () -> config.shieldFixes = true)
        )));

        this.modules.add(new Module(Text.translatable("aether.module.totems"), 0xFFB07CF7, List.of(
                slider("totemScale", 0.25F, 2.5F, () -> config.totemScale, v -> config.totemScale = v, null),
                toggle("hideTotemParticles", () -> config.hideTotemParticles, v -> config.hideTotemParticles = v),
                toggle("hideTotemPop", () -> config.hideTotemPop, v -> config.hideTotemPop = v)
        )));

        this.selected = MathHelper.clamp(this.selected, 0, this.modules.size() - 1);
        this.scroll = MathHelper.clamp(this.scroll, 0, maxScroll());
        this.draggedRow = null;
        this.draggingBar = false;

        this.contentBarLeft = contentX() + contentW() + 3;
        this.version = fabricVersion();
        this.doneButton = ButtonWidget
                .builder(Text.translatable("gui.done"), b -> this.close())
                .dimensions(panelLeft() + panelW() - PAD - 74, panelTop() + panelH() - 25, 74, 20)
                .build();
        this.addDrawableChild(this.doneButton);
    }

    private static String fabricVersion() {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getModContainer("aether")
                    .map(container -> "v" + container.getMetadata().getVersion().getFriendlyString())
                    .orElse("");
        } catch (Throwable ignored) {
            return "";
        }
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
        return MathHelper.clamp(Math.round(panelW() * 0.31F), MIN_SIDEBAR_W, MAX_SIDEBAR_W);
    }

    private int contentX() {
        return panelLeft() + sidebarWidth() + PAD + 4;
    }

    private int contentW() {
        return panelLeft() + panelW() - PAD - contentX() - 8;
    }

    private int contentTop() {
        return panelTop() + HEADER_H + 10;
    }

    private int contentBottom() {
        return panelTop() + panelH() - FOOTER_H;
    }

    private int footerTop() {
        return panelTop() + panelH() - FOOTER_H;
    }

    private int viewHeight() {
        return Math.max(1, contentBottom() - contentTop());
    }

    private int moduleY(int index) {
        return panelTop() + HEADER_H + 10 + index * (MODULE_H + MODULE_GAP);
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
        this.scroll = MathHelper.clamp(this.scroll + delta, 0, maxScroll());
    }

    private int arrowX() {
        return contentX() + contentW() - 38;
    }

    private int arrowY() {
        return panelTop() + 8;
    }

    private int thumbHeight() {
        int view = viewHeight();
        int page = pageHeight();
        if (page <= 0) {
            return view;
        }
        return MathHelper.clamp(Math.round(view * (view / (float) page)), 18, view);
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

        abstract void draw(DrawContext context, int x, int y, int width, boolean hovered, boolean odd);

        abstract void click(double mouseX, int x, int y, int width);

        void drag(double mouseX, int x, int width) {
        }

        void release() {
        }

        int rowBackground(boolean hovered, boolean odd) {
            if (hovered) {
                return SLOT_HOVER;
            }
            return odd ? 0x0EFFFFFF : 0x18FFFFFF;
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
            return 24;
        }

        @Override
        void draw(DrawContext context, int x, int y, int width, boolean hovered, boolean odd) {
            boolean on = this.getter.getAsBoolean();
            int accent = module().accent();
            context.fill(x, y, x + width, y + 24, rowBackground(hovered, odd));
            context.fill(x, y, x + 2, y + 24, on ? accent : 0x00000000);

            int switchX = x + width - SWITCH_W - 9;
            int switchY = y + (24 - SWITCH_H) / 2;
            context.fill(switchX - 1, switchY - 1, switchX + SWITCH_W + 1, switchY + SWITCH_H + 1, 0x33FFFFFF);
            context.fill(switchX, switchY, switchX + SWITCH_W, switchY + SWITCH_H,
                    on ? accent : TRACK_OFF);
            int knobX = on ? switchX + SWITCH_W - 12 : switchX + 2;
            context.fill(knobX, switchY + 2, knobX + 10, switchY + SWITCH_H - 2, KNOB_COLOR);

            int textX = x + 10;
            int color = on ? TEXT_COLOR : MUTED_COLOR;
            int room = switchX - textX - 6;
            context.drawTextWithShadow(AetherConfigScreen.this.textRenderer,
                    fit(this.label, room), textX, y + 8, color);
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
            return 30;
        }

        @Override
        void draw(DrawContext context, int x, int y, int width, boolean hovered, boolean odd) {
            float value = value();
            float ratio = this.max > this.min ? (value - this.min) / (this.max - this.min) : 0.0F;
            int accent = module().accent();

            context.fill(x, y, x + width, y + 30, rowBackground(hovered || this.dragging, odd));
            context.fill(x, y, x + 2, y + 30, accent);
            context.drawTextWithShadow(AetherConfigScreen.this.textRenderer, this.label, x + 10, y + 5, TEXT_COLOR);

            Text shown = Text.literal(String.format(Locale.ROOT, "%.2f", value));
            int shownW = AetherConfigScreen.this.textRenderer.getWidth(shown);
            context.fill(x + width - shownW - 16, y + 3, x + width - 8, y + 15, 0x2BFFFFFF);
            context.drawTextWithShadow(AetherConfigScreen.this.textRenderer, shown,
                    x + width - shownW - 12, y + 5, accent);

            int trackLeft = x + 10;
            int trackRight = x + width - 10;
            int trackY = y + 21;
            context.fill(trackLeft, trackY, trackRight, trackY + 3, 0x33FFFFFF);
            int span = trackRight - trackLeft;
            int knobX = trackLeft + Math.round(span * ratio);
            if (knobX > trackLeft) {
                context.fill(trackLeft, trackY, knobX, trackY + 3, accent);
            }
            context.fill(knobX - 2, trackY - 4, knobX + 2, trackY + 7, KNOB_COLOR);
            context.fill(knobX - 1, trackY - 2, knobX + 1, trackY + 5, accent);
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
            int trackLeft = x + 10;
            int trackRight = x + width - 10;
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
        int sidebar = sidebarWidth();

        // Soft drop shadow, then the panel.
        context.fill(left + 3, top + 4, right + 3, bottom + 4, SHADOW_COLOR);
        context.fill(left + 1, top + 1, right + 2, bottom + 2, SHADOW_COLOR);
        context.fill(left, top, right, bottom, PANEL_COLOR);
        context.fill(left, top, right, top + 1, BORDER_COLOR);
        context.fill(left, bottom - 1, right, bottom, BORDER_COLOR);
        context.fill(left, top, left + 1, bottom, BORDER_COLOR);
        context.fill(right - 1, top, right, bottom, BORDER_COLOR);
        context.fill(left + 1, top + 1, right - 1, top + 2, 0x14FFFFFF);

        // Sidebar.
        context.fill(left + 1, top + 1, left + sidebar, bottom - 1, SIDEBAR_COLOR);
        context.fill(left + sidebar, top + 1, left + sidebar + 1, bottom - 1, BORDER_COLOR);
        context.fill(left + 1, top + HEADER_H, right - 1, top + HEADER_H + 1, LINE_COLOR);

        // Header: name and version.
        context.drawTextWithShadow(this.textRenderer, this.title, left + 12, top + 10, TEXT_COLOR);
        if (!this.version.isEmpty()) {
            Text tag = Text.literal(this.version);
            context.drawTextWithShadow(this.textRenderer, tag,
                    left + sidebar - 10 - this.textRenderer.getWidth(tag), top + 11, MUTED_COLOR);
        }

        // Module list.
        for (int i = 0; i < this.modules.size(); i++) {
            Module module = this.modules.get(i);
            int x = left + 6;
            int y = moduleY(i);
            boolean active = i == this.selected;
            boolean hovered = mouseX >= x && mouseX < x + moduleW() && mouseY >= y && mouseY < y + MODULE_H;
            if (active) {
                context.fill(x, y, x + moduleW(), y + MODULE_H, SLOT_COLOR);
                context.fill(x, y, x + 3, y + MODULE_H, module.accent());
            } else if (hovered) {
                context.fill(x, y, x + moduleW(), y + MODULE_H, SLOT_HOVER);
            }
            context.fill(x + 13, y + 10, x + 19, y + 16, module.accent());
            context.drawTextWithShadow(this.textRenderer, fit(module.name(), moduleW() - 30), x + 25,
                    y + 9, active ? TEXT_COLOR : MUTED_COLOR);
        }

        // Content header: module name, arrows.
        context.drawTextWithShadow(this.textRenderer, module().name(), contentX(), top + 10, module().accent());
        context.fill(contentX(), top + 24, contentX() + contentW() - 44, top + 26, module().accent());
        drawArrow(context, arrowX(), arrowY(), true, this.scroll > 0, mouseX, mouseY);
        drawArrow(context, arrowX() + 20, arrowY(), false, this.scroll < maxScroll(), mouseX, mouseY);

        // Rows, clipped to the page area.
        int top0 = contentTop();
        int bottom0 = contentBottom();
        int x0 = contentX();
        int w0 = contentW();
        context.enableScissor(x0 - 2, top0 - 2, x0 + w0 + 2, bottom0 + 2);
        int y = top0 - this.scroll;
        boolean odd = false;
        for (Row row : module().rows()) {
            boolean hovered = mouseX >= x0 && mouseX < x0 + w0 && mouseY >= y && mouseY < y + row.height();
            row.draw(context, x0, y, w0, hovered, odd);
            y += row.height() + ROW_GAP;
            odd = !odd;
        }
        context.disableScissor();

        if (maxScroll() > 0) {
            context.fill(this.contentBarLeft, top0, this.contentBarLeft + 4, bottom0, BAR_TRACK);
            int thumb = thumbTop();
            context.fill(this.contentBarLeft, thumb, this.contentBarLeft + 4, thumb + thumbHeight(),
                    module().accent());
        }

        // Footer: a hint on the left, the Done button on the right.
        int footer = footerTop();
        context.fill(left + 1, footer, right - 1, footer + 1, LINE_COLOR);
        Text hint = Text.literal("Tap a row to change it. Drag a slider.");
        context.drawTextWithShadow(this.textRenderer, fit(hint, contentW() - 4), contentX(), footer + 7,
                MUTED_COLOR);

        this.doneButton.render(context, mouseX, mouseY, delta);
    }

    /** Shortens a label that is wider than the room it has. */
    private Text fit(Text text, int maxWidth) {
        if (maxWidth <= 6 || this.textRenderer.getWidth(text) <= maxWidth) {
            return maxWidth <= 6 ? Text.empty() : text;
        }
        String cut = text.getString();
        while (!cut.isEmpty() && this.textRenderer.getWidth(cut + "..") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return Text.literal(cut + "..");
    }

    /** A triangle arrow, drawn from three rectangles. No image is needed. */
    private void drawArrow(DrawContext context, int x, int y, boolean up, boolean active, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
        context.fill(x, y, x + 18, y + 18, hovered && active ? 0x2EFFFFFF : 0x14FFFFFF);
        int color = active ? TEXT_COLOR : 0xFF4A5058;
        for (int i = 0; i < 5; i++) {
            int half = 5 - i;
            int lineY = up ? y + 5 + i : y + 12 - i;
            context.fill(x + 9 - half, lineY, x + 9 + half, lineY + 1, color);
        }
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
            if (mouseX >= x && mouseX < x + moduleW() && mouseY >= y && mouseY < y + MODULE_H) {
                if (i != this.selected) {
                    this.selected = i;
                    this.scroll = 0;
                }
                return true;
            }
        }

        if (mouseY >= arrowY() && mouseY < arrowY() + 18) {
            if (mouseX >= arrowX() && mouseX < arrowX() + 18) {
                scrollBy(-24);
                return true;
            }
            if (mouseX >= arrowX() + 20 && mouseX < arrowX() + 38) {
                scrollBy(24);
                return true;
            }
        }

        if (maxScroll() > 0 && mouseX >= this.contentBarLeft - 4 && mouseX <= this.contentBarLeft + 6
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
            this.draggedRow.drag(click.x(), contentX(), contentW());
            return true;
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
