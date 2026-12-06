package dev.aether.utility;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public final class AetherConfigScreen extends Screen {
    private static final String[] PAGES = {"NoGlow", "Fullbright", "Shield", "Totem", "Hurt Cam", "Redy Crosshair"};
    private final Screen parent;
    private final int page;

    public AetherConfigScreen(Screen parent) {
        this(parent, 0);
    }

    private AetherConfigScreen(Screen parent, int page) {
        super(Text.literal("Aether Utility"));
        this.parent = parent;
        this.page = page;
    }

    @Override
    protected void init() {
        int left = (this.width - 440) / 2;
        int top = Math.max(12, (this.height - 300) / 2);

        for (int i = 0; i < PAGES.length; i++) {
            final int selected = i;
            addDrawableChild(ButtonWidget.builder(
                    Text.literal((i == page ? "» " : "") + PAGES[i]),
                    button -> client.setScreen(new AetherConfigScreen(parent, selected)))
                .dimensions(left + i * 73, top + 30, 70, 20).build());
        }

        int y = top + 76;
        switch (page) {
            case 0 -> {
                addToggle("NoGlow enabled", () -> cfg().noGlowEnabled, v -> cfg().noGlowEnabled = v, left, y);
                y += 28;
                addNote(left, y, "Hides entity glow outlines; glow particles remain visible.");
            }
            case 1 -> {
                addToggle("Optimized Fullbright enabled", () -> cfg().fullbrightEnabled, v -> cfg().fullbrightEnabled = v, left, y);
                addSlider("Brightness strength", cfg().fullbrightStrength, 0.0, 1.0, "%", left, y + 30,
                    v -> cfg().fullbrightStrength = (float) v, true);
            }
            case 2 -> {
                addToggle("Shield fixes enabled", () -> cfg().shieldFixesEnabled, v -> cfg().shieldFixesEnabled = v, left, y);
                addToggle("Play shield-disable sound", () -> cfg().shieldDisableSound, v -> cfg().shieldDisableSound = v, left, y + 28);
                addToggle("Play shield-hit sound", () -> cfg().shieldHitSound, v -> cfg().shieldHitSound = v, left, y + 56);
                addToggle("Respect vanilla 5-tick block delay", () -> cfg().shieldRespectDelay, v -> cfg().shieldRespectDelay = v, left, y + 84);
            }
            case 3 -> {
                addToggle("Totem Tweaks enabled", () -> cfg().totemTweaksEnabled, v -> cfg().totemTweaksEnabled = v, left, y);
                addSlider("Held totem size", cfg().totemHeldSize, 0.25, 2.0, "x", left, y + 28,
                    v -> cfg().totemHeldSize = (float) v, false);
                addSlider("Totem pop size", cfg().totemPopSize, 0.25, 2.0, "x", left, y + 56,
                    v -> cfg().totemPopSize = (float) v, false);
                addSlider("Pop duration", cfg().totemPopDuration, 0.25, 3.0, "x", left, y + 84,
                    v -> cfg().totemPopDuration = (float) v, false);
                addToggle("Disable equip animation", () -> cfg().totemDisableEquipAnimation, v -> cfg().totemDisableEquipAnimation = v, left, y + 112);
                addToggle("Disable pop rotations", () -> cfg().totemDisableRotations, v -> cfg().totemDisableRotations = v, left, y + 140);
                addToggle("Lock pop rotation position", () -> cfg().totemLockRotation, v -> cfg().totemLockRotation = v, left, y + 168);
            }
            case 4 -> {
                addToggle("Hurt-Cam control enabled", () -> cfg().hurtCamEnabled, v -> cfg().hurtCamEnabled = v, left, y);
                addSlider("Screen shake", cfg().hurtCamScreenStrength, 0.0, 1.0, "%", left, y + 30,
                    v -> cfg().hurtCamScreenStrength = (float) v, true);
                addSlider("Hand shake", cfg().hurtCamHandStrength, 0.0, 1.0, "%", left, y + 58,
                    v -> cfg().hurtCamHandStrength = (float) v, true);
                addToggle("Directional damage tilt", () -> cfg().hurtCamDirectionalTilt, v -> cfg().hurtCamDirectionalTilt = v, left, y + 86);
            }
            case 5 -> {
                addToggle("Redy Crosshair enabled", () -> cfg().redCrosshairEnabled, v -> cfg().redCrosshairEnabled = v, left, y);
                addDrawableChild(ButtonWidget.builder(
                    Text.literal("Attackable target color: " + colorName(cfg().redCrosshairColor)),
                    button -> {
                        cfg().redCrosshairColor = nextColor(cfg().redCrosshairColor);
                        cfg().save();
                        button.setMessage(Text.literal("Attackable target color: " + colorName(cfg().redCrosshairColor)));
                    }).dimensions(left, y + 30, 420, 20).build());
                addDrawableChild(ButtonWidget.builder(
                    Text.literal("Critical-ready color: " + colorName(cfg().redCrosshairCritColor)),
                    button -> {
                        cfg().redCrosshairCritColor = nextColor(cfg().redCrosshairCritColor);
                        cfg().save();
                        button.setMessage(Text.literal("Critical-ready color: " + colorName(cfg().redCrosshairCritColor)));
                    }).dimensions(left, y + 58, 420, 20).build());
                addToggle("Four-corner indicators", () -> cfg().redCrosshairCornerIndicators,
                    v -> cfg().redCrosshairCornerIndicators = v, left, y + 86);
                addNote(left, y + 114, "Changes color when your crosshair is on an attackable entity.");
            }
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
            .dimensions(left + 320, top + 264, 100, 20).build());
    }

    private void addToggle(String label, BooleanSupplier getter, Consumer<Boolean> setter, int x, int y) {
        ButtonWidget button = ButtonWidget.builder(toggleText(label, getter.getAsBoolean()), b -> {
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            cfg().save();
            b.setMessage(toggleText(label, next));
        }).dimensions(x, y, 420, 20).build();
        addDrawableChild(button);
    }

    private void addSlider(String label, double initial, double min, double max, String suffix,
                           int x, int y, DoubleConsumer setter, boolean percent) {
        addDrawableChild(new AetherSlider(x, y, 420, 20, label, initial, min, max, suffix, percent, value -> {
            setter.accept(value);
            cfg().save();
        }));
    }

    private void addNote(int x, int y, String message) {
        addDrawableChild(ButtonWidget.builder(Text.literal(message), button -> {})
            .dimensions(x, y, 420, 20).build());
    }

    private static Text toggleText(String label, boolean enabled) {
        return Text.literal(label + ": " + (enabled ? "ON" : "OFF"));
    }

    private static AetherConfig cfg() {
        return AetherUtilityClient.config();
    }

    private static String colorName(int color) {
        if (color == 0xFFFF3333) return "Red";
        if (color == 0xFFFFAA00) return "Orange";
        if (color == 0xFF55FF55) return "Green";
        return "White";
    }

    private static int nextColor(int color) {
        if (color == 0xFFFF3333) return 0xFFFFAA00;
        if (color == 0xFFFFAA00) return 0xFFFFFFFF;
        return 0xFFFF3333;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int left = (this.width - 440) / 2;
        int top = Math.max(12, (this.height - 300) / 2);
        context.drawCenteredTextWithShadow(textRenderer, "AETHER UTILITY  /  " + PAGES[page].toUpperCase(Locale.ROOT),
            this.width / 2, top + 8, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        cfg().save();
        if (client != null) client.setScreen(parent);
    }

    private static final class AetherSlider extends SliderWidget {
        private final String label;
        private final double min;
        private final double max;
        private final String suffix;
        private final boolean percent;
        private final DoubleConsumer setter;

        private AetherSlider(int x, int y, int width, int height, String label, double initial,
                             double min, double max, String suffix, boolean percent, DoubleConsumer setter) {
            super(x, y, width, height, Text.literal(label), (initial - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.suffix = suffix;
            this.percent = percent;
            this.setter = setter;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            double actual = min + value * (max - min);
            String shown = percent
                ? String.format(Locale.ROOT, "%.0f%%", actual * 100.0)
                : String.format(Locale.ROOT, "%.2f%s", actual, suffix);
            setMessage(Text.literal(label + ": " + shown));
        }

        @Override
        protected void applyValue() {
            setter.accept(min + value * (max - min));
        }
    }
}
