package dev.aether.client;

import dev.aether.client.config.AetherConfig;
import dev.aether.client.data.AetherDataStore;
import dev.aether.client.module.ClientModule;
import dev.aether.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class AetherScreen extends Screen {
    private static final int BG = 0xF0181D29, SIDE = 0xFF121824, CARD = 0xFF202838;
    private static final int TEXT = 0xFFF1F5FB, MUTED = 0xFF9AA8BC;
    private static final int VIOLET = 0xFF8B7CFF, AQUA = 0xFF43B9C8;
    private static final String[] PAGES = {"Overview", "Modules", "HUD Editor", "Friends", "Waypoints", "Settings"};
    private static final String[] CATEGORIES = {"All", "Visual", "Utility", "Interface"};
    private String page = "Overview", category = "All", input = "", notice = "";
    private int hudX = 24, hudY = 24, coordsX = 360, coordsY = 24;
    private boolean dragging;
    private int dragWidget, dragStartX, dragStartY;
    private double dragMouseX, dragMouseY;

    public AetherScreen() {
        super(Text.literal("Aether Client"));
        hudX = AetherConfig.getInt("hud.preview.x", 24);
        hudY = AetherConfig.getInt("hud.preview.y", 24);
        coordsX = AetherConfig.getInt("hud.coordinates.x", 360);
        coordsY = AetherConfig.getInt("hud.coordinates.y", 24);
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        int pw = Math.min(760, width - 24), ph = Math.min(470, height - 24);
        int l = (width - pw) / 2, t = (height - ph) / 2, r = l + pw, b = t + ph;
        int sw = Math.min(184, Math.max(130, pw / 4));
        c.fill(l, t, r, b, BG); c.fill(l, t, l + sw, b, SIDE);
        c.fill(l + sw, t, l + sw + 1, b, 0xFF30394A);
        c.fill(l + 18, t + 18, l + 48, t + 48, accent());
        txt(c, "A", l + 28, t + 25, 0xFFFFFFFF);
        txt(c, "AETHER", l + 58, t + 19, TEXT); txt(c, "CLIENT", l + 59, t + 33, MUTED);
        txt(c, "YOUR GAME. YOUR STYLE.", l + 20, t + 67, MUTED);
        int ny = t + 104;
        for (String p : PAGES) {
            boolean active = page.equals(p);
            if (active) { c.fill(l + 12, ny - 4, l + sw - 12, ny + 25, 0xFF2B2B49); c.fill(l + 12, ny - 4, l + 15, ny + 25, accent()); }
            txt(c, p, l + 26, ny + 4, active ? TEXT : MUTED); ny += 36;
        }
        c.fill(l + 16, b - 42, l + sw - 16, b - 41, 0xFF30394A);
        txt(c, "Aether 0.1.4", l + 20, b - 30, MUTED);
        int x = l + sw + 24, y = t + 24, rr = r - 24, bot = b - 20;
        switch (page) {
            case "Modules" -> drawModules(c, x, y, rr, bot, mouseX, mouseY);
            case "HUD Editor" -> drawHud(c, x, y, rr, bot);
            case "Friends" -> drawFriends(c, x, y, rr, bot);
            case "Waypoints" -> drawWaypoints(c, x, y, rr, bot);
            case "Settings" -> drawSettings(c, x, y, rr, bot);
            default -> drawOverview(c, x, y, rr, bot);
        }
        super.render(c, mouseX, mouseY, delta);
    }

    private void drawOverview(DrawContext c, int x, int y, int r, int b) {
        txt(c, "Welcome to Aether", x, y, TEXT); txt(c, "A cleaner way to make Minecraft yours.", x, y + 18, MUTED);
        card(c, x, y + 48, r, y + 145); txt(c, "YOUR CLIENT. YOUR COMMUNITY.", x + 16, y + 65, accent());
        txt(c, "Customize your interface and organize your HUD.", x + 16, y + 90, TEXT);
        txt(c, "Friends and waypoints are stored locally on this device.", x + 16, y + 110, MUTED);
        card(c, x, y + 158, r, b - 8); txt(c, "QUICK START", x + 16, y + 176, accent());
        txt(c, "Right Shift opens this menu. Use the sidebar to explore.", x + 16, y + 202, TEXT);
        txt(c, ModuleManager.enabledCount() + " module preferences enabled", x + 16, y + 226, MUTED);
        txt(c, "Note: module toggles are preferences; gameplay effects are not implemented yet.", x + 16, y + 250, MUTED);
    }

    private void drawModules(DrawContext c, int x, int y, int r, int b, int mx, int my) {
        txt(c, "Modules", x, y, TEXT); txt(c, "Saved module preferences", x, y + 18, MUTED);
        int tx = x, ty = y + 44;
        for (String cat : CATEGORIES) {
            int w = cat.equals("Interface") ? 76 : cat.equals("Utility") ? 66 : 56;
            c.fill(tx, ty, tx + w, ty + 24, category.equals(cat) ? 0xFF343052 : CARD);
            txt(c, cat, tx + 5, ty + 7, category.equals(cat) ? accent() : MUTED); tx += w + 7;
        }
        int cw = (r - x - 12) / 2, rowY = ty + 34, shown = 0;
        for (ClientModule m : ModuleManager.getModules()) {
            if (!category.equals("All") && !category.equals(m.category())) continue;
            int col = shown % 2, row = shown / 2, cx = x + col * (cw + 12), cy = rowY + row * 62;
            if (cy + 54 > b - 24) break;
            boolean on = ModuleManager.isEnabled(m);
            c.fill(cx, cy, cx + cw, cy + 54, inside(mx, my, cx, cy, cx + cw, cy + 54) ? 0xFF29364A : CARD);
            txt(c, m.name(), cx + 10, cy + 9, TEXT); txt(c, m.category(), cx + 10, cy + 28, MUTED);
            c.fill(cx + cw - 38, cy + 12, cx + cw - 10, cy + 28, on ? accent() : 0xFF465064);
            c.fill(cx + cw - (on ? 22 : 36), cy + 14, cx + cw - (on ? 12 : 24), cy + 26, 0xFFFFFFFF);
            shown++;
        }
        txt(c, "These toggles currently save preferences only; they do not change gameplay.", x, b - 8, MUTED);
    }

    private void drawHud(DrawContext c, int x, int y, int r, int b) {
        txt(c, "HUD Editor", x, y, TEXT); txt(c, "Drag the preview cards to arrange them.", x, y + 18, MUTED);
        card(c, x, y + 48, r, b - 8); int px = x + 12, py = y + 62, pr = r - 12, pb = b - 20;
        c.fill(px, py, pr, pb, 0xFF111722);
        int wx = Math.max(px, Math.min(pr - 154, px + hudX)), wy = Math.max(py, Math.min(pb - 42, py + hudY));
        c.fill(wx, wy, wx + 146, wy + 34, 0xDD202B3B); txt(c, "AETHER  •  " + MinecraftClient.getInstance().getCurrentFps() + " FPS", wx + 8, wy + 12, TEXT);
        int cx = Math.max(px, Math.min(pr - 118, px + coordsX)), cy = Math.max(py, Math.min(pb - 54, py + coordsY));
        c.fill(cx, cy, cx + 110, cy + 48, 0xAA202B3B); txt(c, "XYZ", cx + 10, cy + 8, accent());
        var player = MinecraftClient.getInstance().player;
        if (player != null) { var p = player.getBlockPos(); txt(c, p.getX() + " " + p.getY() + " " + p.getZ(), cx + 10, cy + 27, TEXT); }
        else txt(c, "World coordinates", cx + 10, cy + 27, TEXT);
        txt(c, "Preview only — not yet a live HUD overlay.", x, b - 8, MUTED);
    }

    private void drawFriends(DrawContext c, int x, int y, int r, int b) {
        txt(c, "Friends", x, y, TEXT); txt(c, "Local list only — online presence and private chat need a server.", x, y + 18, MUTED);
        card(c, x, y + 48, r, b - 8); txt(c, "Minecraft username:", x + 14, y + 68, TEXT);
        c.fill(x + 140, y + 62, r - 82, y + 88, 0xFF111722); txt(c, input.isEmpty() ? "Type username" : input, x + 147, y + 70, input.isEmpty() ? MUTED : TEXT);
        c.fill(r - 72, y + 62, r - 12, y + 88, accent()); txt(c, "ADD", r - 56, y + 70, 0xFFFFFFFF);
        txt(c, "FRIENDS  " + AetherDataStore.friends().size(), x + 14, y + 108, accent());
        int ry = y + 132;
        for (String friend : AetherDataStore.friends()) {
            if (ry + 24 > b - 34) break;
            c.fill(x + 10, ry, r - 10, ry + 22, CARD); txt(c, friend + "  •  local", x + 20, ry + 7, TEXT);
            txt(c, "REMOVE", r - 62, ry + 7, 0xFFFF9BA8); ry += 27;
        }
        txt(c, notice.isEmpty() ? "Press Enter or ADD to save a name." : notice, x + 14, b - 24, MUTED);
    }

    private void drawWaypoints(DrawContext c, int x, int y, int r, int b) {
        txt(c, "Waypoints", x, y, TEXT); txt(c, "Save your current block coordinates locally.", x, y + 18, MUTED);
        card(c, x, y + 48, r, b - 8); txt(c, "Waypoint name:", x + 14, y + 68, TEXT);
        c.fill(x + 120, y + 62, r - 82, y + 88, 0xFF111722); txt(c, input.isEmpty() ? "Name this place" : input, x + 127, y + 70, input.isEmpty() ? MUTED : TEXT);
        c.fill(r - 72, y + 62, r - 12, y + 88, accent()); txt(c, "SAVE", r - 56, y + 70, 0xFFFFFFFF);
        txt(c, "SAVED LOCATIONS", x + 14, y + 108, accent()); int ry = y + 132;
        List<String> points = AetherDataStore.waypoints();
        for (int i = 0; i < points.size(); i++) {
            if (ry + 24 > b - 34) break;
            c.fill(x + 10, ry, r - 10, ry + 22, CARD); txt(c, points.get(i), x + 18, ry + 7, TEXT);
            txt(c, "DELETE", r - 62, ry + 7, 0xFFFF9BA8); ry += 27;
        }
        txt(c, notice.isEmpty() ? "Press Enter or SAVE while in a world." : notice, x + 14, b - 24, MUTED);
    }

    private void drawSettings(DrawContext c, int x, int y, int r, int b) {
        txt(c, "Settings", x, y, TEXT); txt(c, "Customize the Aether interface.", x, y + 18, MUTED);
        card(c, x, y + 48, r, b - 8); txt(c, "ACCENT COLOR", x + 16, y + 68, accent());
        c.fill(x + 16, y + 98, x + 60, y + 130, VIOLET); c.fill(x + 72, y + 98, x + 116, y + 130, AQUA);
        txt(c, AetherConfig.isAquaAccent() ? "Aqua selected" : "Violet selected", x + 16, y + 148, TEXT);
        txt(c, "Click a swatch to change the accent color.", x + 16, y + 174, MUTED);
    }

    private void card(DrawContext c, int x1, int y1, int x2, int y2) { c.fill(x1, y1, x2, y2, CARD); }
    private void txt(DrawContext c, String s, int x, int y, int color) { c.drawTextWithShadow(textRenderer, Text.literal(s), x, y, color); }
    private int accent() { return AetherConfig.isAquaAccent() ? AQUA : VIOLET; }
    private boolean inside(double mx, double my, int x1, int y1, int x2, int y2) { return mx >= x1 && mx <= x2 && my >= y1 && my <= y2; }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y(); if (click.button() != 0) return super.mouseClicked(click, doubled);
        int pw = Math.min(760, width - 24), ph = Math.min(470, height - 24), l = (width - pw) / 2, t = (height - ph) / 2;
        int sw = Math.min(184, Math.max(130, pw / 4)), ny = t + 104;
        for (String p : PAGES) { if (inside(mx, my, l + 12, ny - 4, l + sw - 12, ny + 25)) { page = p; input = ""; notice = ""; return true; } ny += 36; }
        int x = l + sw + 24, y = t + 24, r = l + pw - 24;
        if (page.equals("Modules")) {
            int tx = x, ty = y + 44;
            for (String cat : CATEGORIES) { int w = cat.equals("Interface") ? 76 : cat.equals("Utility") ? 66 : 56; if (inside(mx, my, tx, ty, tx + w, ty + 24)) { category = cat; return true; } tx += w + 7; }
            int cw = (r - x - 12) / 2, rowY = ty + 34, shown = 0;
            for (ClientModule m : ModuleManager.getModules()) { if (!category.equals("All") && !category.equals(m.category())) continue; int col = shown % 2, row = shown / 2, cx = x + col * (cw + 12), cy = rowY + row * 62; if (cy + 54 > t + ph - 20) break; if (inside(mx, my, cx, cy, cx + cw, cy + 54)) { ModuleManager.setEnabled(m, !ModuleManager.isEnabled(m)); return true; } shown++; }
        }
        if (page.equals("Friends") || page.equals("Waypoints")) {
            if (inside(mx, my, x + 132, y + 58, r - 76, y + 94)) { performPrimaryAction(); return true; }
            int ry = y + 132;
            if (page.equals("Friends")) { for (String f : AetherDataStore.friends()) { if (inside(mx, my, r - 68, ry - 4, r, ry + 24)) { notice = AetherDataStore.removeFriend(f) ? "Friend removed." : "Could not remove friend."; return true; } ry += 27; } }
            else { List<String> pts = AetherDataStore.waypoints(); for (int i = 0; i < pts.size(); i++) { if (inside(mx, my, r - 68, ry - 4, r, ry + 24)) { notice = AetherDataStore.removeWaypoint(i) ? "Waypoint deleted." : "Could not delete waypoint."; return true; } ry += 27; } }
        }
        if (page.equals("Settings")) { if (inside(mx, my, x + 12, y + 94, x + 130, y + 134)) { AetherConfig.setAquaAccent(!AetherConfig.isAquaAccent()); return true; } }
        if (page.equals("HUD Editor")) {
            int px = x + 12, py = y + 62, pr = r - 12, pb = t + ph - 20;
            int wx = Math.max(px, Math.min(pr - 154, px + hudX)), wy = Math.max(py, Math.min(pb - 42, py + hudY));
            int cx = Math.max(px, Math.min(pr - 118, px + coordsX)), cy = Math.max(py, Math.min(pb - 54, py + coordsY));
            if (inside(mx, my, wx, wy, wx + 146, wy + 34)) { startDrag(1, hudX, hudY, mx, my); return true; }
            if (inside(mx, my, cx, cy, cx + 110, cy + 48)) { startDrag(2, coordsX, coordsY, mx, my); return true; }
        }
        return super.mouseClicked(click, doubled);
    }

    private void startDrag(int widget, int sx, int sy, double mx, double my) { dragging = true; dragWidget = widget; dragStartX = sx; dragStartY = sy; dragMouseX = mx; dragMouseY = my; }

    @Override public boolean charTyped(CharInput in) {
        int cp = in.codepoint();
        if ((page.equals("Friends") || page.equals("Waypoints")) && in.isValidChar() && !Character.isISOControl(cp) && input.codePointCount(0, input.length()) < 32) { input += new String(Character.toChars(cp)); return true; }
        return super.charTyped(in);
    }

    @Override public boolean keyPressed(KeyInput in) {
        if ((page.equals("Friends") || page.equals("Waypoints")) && in.key() == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) { input = input.substring(0, input.offsetByCodePoints(input.length(), -1)); return true; }
        if ((page.equals("Friends") || page.equals("Waypoints")) && in.key() == GLFW.GLFW_KEY_ENTER) { performPrimaryAction(); return true; }
        return super.keyPressed(in);
    }

    private void performPrimaryAction() {
        if (page.equals("Friends")) notice = AetherDataStore.addFriend(input) ? "Added to local friends." : "Invalid, duplicate, full list, or save error.";
        else if (page.equals("Waypoints")) {
            var player = MinecraftClient.getInstance().player;
            if (player == null) { notice = "Join a world before saving a waypoint."; return; }
            var p = player.getBlockPos();
            notice = AetherDataStore.addWaypoint(input, p.getX() + ", " + p.getY() + ", " + p.getZ()) ? "Waypoint saved locally." : "Invalid, duplicate, full list, or save error.";
        }
        input = "";
    }

    @Override public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging && click.button() == 0) {
            int maxX = Math.max(0, Math.min(520, width - 360));
            int nx = Math.max(0, Math.min(maxX, dragStartX + (int) Math.round(click.x() - dragMouseX)));
            int ny = Math.max(0, Math.min(240, dragStartY + (int) Math.round(click.y() - dragMouseY)));
            if (dragWidget == 1) { hudX = nx; hudY = ny; } else { coordsX = nx; coordsY = ny; }
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override public boolean mouseReleased(Click click) {
        if (dragging) { AetherConfig.setInt("hud.preview.x", hudX); AetherConfig.setInt("hud.preview.y", hudY); AetherConfig.setInt("hud.coordinates.x", coordsX); AetherConfig.setInt("hud.coordinates.y", coordsY); }
        dragging = false; dragWidget = 0; return super.mouseReleased(click);
    }
}
