package dev.aether.client;

import dev.aether.client.module.ModuleManager;
import dev.aether.client.config.AetherConfig;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class AetherHud {
    private AetherHud() {}

    public static void register() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        int hudX = 8 + AetherConfig.getInt("hud.preview.x", 24);
        int hudY = 8 + AetherConfig.getInt("hud.preview.y", 24);
        int coordsX = 8 + AetherConfig.getInt("hud.coordinates.x", 360);
        int coordsY = 8 + AetherConfig.getInt("hud.coordinates.y", 24);

        if (ModuleManager.isEnabled("fps_counter")) {
            line(context, "FPS: " + client.getCurrentFps(), hudX, hudY, 0xFF9C8BFF);
            hudY += 12;
        }
        if (ModuleManager.isEnabled("keystrokes")) {
            boolean forward = client.options.forwardKey.isPressed();
            boolean left = client.options.leftKey.isPressed();
            boolean back = client.options.backKey.isPressed();
            boolean right = client.options.rightKey.isPressed();
            boolean jump = client.options.jumpKey.isPressed();
            String keys = (forward ? "[W]" : " W ") + " "
                    + (left ? "[A]" : " A ") + " "
                    + (back ? "[S]" : " S ") + " "
                    + (right ? "[D]" : " D ") + " "
                    + (jump ? "[SPACE]" : " SPACE ");
            line(context, keys, hudX, hudY, 0xFF66D6CE);
            hudY += 14;
        }
        if (ModuleManager.isEnabled("armor_status")) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            String[] labels = {"Helmet", "Chest", "Legs", "Boots"};
            for (int index = 0; index < slots.length; index++) {
                ItemStack stack = client.player.getEquippedStack(slots[index]);
                if (stack.isEmpty()) {
                    line(context, labels[index] + ": empty", hudX, hudY, 0xFFB6C0D0);
                } else {
                    int remaining = stack.getMaxDamage() <= 0 ? 100
                            : Math.round(100.0f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    line(context, labels[index] + ": " + stack.getName().getString() + " (" + remaining + "%)",
                            hudX, hudY, remaining <= 20 ? 0xFFFF8585 : 0xFFFFFFFF);
                }
                hudY += 12;
            }
        }
        if (ModuleManager.isEnabled("coordinates")) {
            var pos = client.player.getBlockPos();
            line(context, "XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ(),
                    coordsX, coordsY, 0xFFFFFFFF);
        }
    }

    private static void line(DrawContext context, String value, int x, int y, int color) {
        context.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, Text.literal(value), x, y, color);
    }
}
