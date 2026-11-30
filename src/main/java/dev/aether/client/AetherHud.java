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

        int x = 8 + AetherConfig.getInt("hud.live.x", 0);
        int y = 8 + AetherConfig.getInt("hud.live.y", 0);
        if (ModuleManager.isEnabled("fps_counter")) {
            line(context, "FPS: " + client.getCurrentFps(), x, y, 0xFF9C8BFF);
            y += 12;
        }
        if (ModuleManager.isEnabled("coordinates")) {
            var pos = client.player.getBlockPos();
            line(context, "XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ(), x, y, 0xFFFFFFFF);
            y += 12;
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
            line(context, keys, x, y, 0xFF66D6CE);
            y += 14;
        }
        if (ModuleManager.isEnabled("armor_status")) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            String[] labels = {"Helmet", "Chest", "Legs", "Boots"};
            for (int index = 0; index < slots.length; index++) {
                ItemStack stack = client.player.getEquippedStack(slots[index]);
                if (stack.isEmpty()) {
                    line(context, labels[index] + ": empty", x, y, 0xFFB6C0D0);
                } else {
                    int remaining = stack.getMaxDamage() <= 0 ? 100
                            : Math.round(100.0f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    line(context, labels[index] + ": " + stack.getName().getString() + " (" + remaining + "%)",
                            x, y, remaining <= 20 ? 0xFFFF8585 : 0xFFFFFFFF);
                }
                y += 12;
            }
        }
    }

    private static void line(DrawContext context, String value, int x, int y, int color) {
        context.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, Text.literal(value), x, y, color);
    }
}
