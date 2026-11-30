package dev.aether.client;

import dev.aether.client.config.AetherConfig;
import dev.aether.client.data.AetherDataStore;
import dev.aether.client.module.ClientModule;
import dev.aether.client.module.ModuleManager;
import dev.aether.client.social.AetherSocialClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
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
    private static final int BACKDROP = 0xE9090D15;
    private static final int PANEL = 0xFF111722;
    private static final int SIDEBAR = 0xFF0D131D;
    private static final int SURFACE = 0xFF171F2C;
    private static final int SURFACE_HOVER = 0xFF202C3C;
    private static final int BORDER = 0xFF293548;
    private static final int WHITE = 0xFFF2F5FC;
    private static final int MUTED = 0xFF91A0B5;
    private static final int DIM = 0xFF66758A;
    private static final int VIOLET = 0xFF927BFF;
    private static final int AQUA = 0xFF45C7CF;
    private static final int GREEN = 0xFF55D6A1;
    private static final int RED = 0xFFFF8294;

    private static final String[] PAGES = {"Overview", "Modules", "HUD Editor", "Account", "Friends", "Chat", "Waypoints", "Settings"};
    private static final String[] PAGE_MARKS = {"O", "M", "H", "A", "F", "C", "W", "S"};
    private static final String[] CATEGORIES = {"All", "Visual", "Utility", "Interface"};

    private String page = "Overview";
    private String category = "All";
    private String input = "";
    private String notice = "";
    private String accountFocus = "";
    private String socialEndpoint = "http://127.0.0.1:8765";
    private String socialUsername = "";
    private String socialPassword = "";
    private String socialNotice = "";
    private String shareTarget = "";
    private boolean shareFocus;
    private List<JsonObject> onlineWaypointRows = new ArrayList<>();
    private String chatTarget = "";
    private String chatMessage = "";
    private String chatFocus = "";
    private List<String> chatLines = new ArrayList<>();
    private List<String> onlineFriends = new ArrayList<>();
    private int hudX = 24, hudY = 24, coordsX = 360, coordsY = 24;
    private boolean dragging;
    private int dragWidget, dragStartX, dragStartY;
    private double dragMouseX, dragMouseY;

    private int panelLeft, panelTop, panelWidth, panelHeight, sidebarWidth;
    private int contentLeft, contentRight, contentTop, contentBottom;

    public AetherScreen() {
        super(Text.literal("Aether Client"));
        hudX = AetherConfig.getInt("hud.preview.x", 24);
        hudY = AetherConfig.getInt("hud.preview.y", 24);
        coordsX = AetherConfig.getInt("hud.coordinates.x", 360);
        coordsY = AetherConfig.getInt("hud.coordinates.y", 24);
        socialEndpoint = AetherConfig.getString("social.endpoint", "http://127.0.0.1:8765");
        AetherSocialClient.setBaseUrl(socialEndpoint);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, BACKDROP);

        panelWidth = Math.min(900, width - 28);
        panelHeight = Math.min(590, height - 28);
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;
        sidebarWidth = Math.max(142, Math.min(190, panelWidth / 5));
        contentLeft = panelLeft + sidebarWidth + 28;
        contentRight = panelLeft + panelWidth - 26;
        contentTop = panelTop + 82;
        contentBottom = panelTop + panelHeight - 24;

        // Panel shadow, shell, sidebar and top bar.
        context.fill(panelLeft - 3, panelTop - 3, panelLeft + panelWidth + 3, panelTop + panelHeight + 3, 0x55000000);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, PANEL);
        context.fill(panelLeft, panelTop, panelLeft + sidebarWidth, panelTop + panelHeight, SIDEBAR);
        context.fill(panelLeft + sidebarWidth, panelTop, panelLeft + sidebarWidth + 1, panelTop + panelHeight, BORDER);
        context.fill(panelLeft + sidebarWidth + 1, panelTop + 62, panelLeft + panelWidth, panelTop + 63, BORDER);

        drawBrand(context);
        drawNavigation(context, mouseX, mouseY);
        drawProfileFooter(context);
        drawTopBar(context);
        drawPage(context, mouseX, mouseY);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawBrand(DrawContext c) {
        int x = panelLeft + 20, y = panelTop + 20;
        c.fill(x, y, x + 34, y + 34, accent());
        c.fill(x + 5, y + 5, x + 29, y + 29, 0xFF151B29);
        text(c, "A", x + 13, y + 10, WHITE);
        text(c, "AETHER", x + 44, y + 3, WHITE);
        text(c, "CLIENT", x + 45, y + 19, MUTED);
        text(c, "MINECRAFT  /  FABRIC", panelLeft + 20, panelTop + 70, DIM);
    }

    private void drawNavigation(DrawContext c, int mx, int my) {
        text(c, "WORKSPACE", panelLeft + 20, panelTop + 105, DIM);
        int y = panelTop + 128;
        for (int i = 0; i < PAGES.length; i++) {
            String item = PAGES[i];
            boolean active = page.equals(item);
            boolean hovered = inside(mx, my, panelLeft + 12, y, panelLeft + sidebarWidth - 12, y + 39);
            if (active) {
                c.fill(panelLeft + 12, y, panelLeft + sidebarWidth - 12, y + 39, 0xFF292544);
                c.fill(panelLeft + 12, y + 7, panelLeft + 15, y + 32, accent());
            } else if (hovered) {
                c.fill(panelLeft + 12, y, panelLeft + sidebarWidth - 12, y + 39, SURFACE);
            }
            c.fill(panelLeft + 25, y + 9, panelLeft + 47, y + 30, active ? accent() : 0xFF29364A);
            text(c, PAGE_MARKS[i], panelLeft + 31, y + 13, active ? 0xFF151B29 : MUTED);
            text(c, item, panelLeft + 57, y + 14, active ? WHITE : MUTED);
            y += 45;
        }
        int lineY = panelTop + panelHeight - 68;
        c.fill(panelLeft + 18, lineY, panelLeft + sidebarWidth - 18, lineY + 1, BORDER);
        text(c, "BUILD  0.1.4", panelLeft + 20, lineY + 14, MUTED);
        text(c, "LOCAL CLIENT", panelLeft + 20, lineY + 31, DIM);
    }

    private void drawProfileFooter(DrawContext c) {
        int y = panelTop + panelHeight - 31;
        c.fill(panelLeft + 21, y - 4, panelLeft + 29, y + 4, GREEN);
        text(c, "Client loaded", panelLeft + 38, y - 3, MUTED);
    }

    private void drawTopBar(DrawContext c) {
        text(c, "AETHER  /  " + page.toUpperCase(), contentLeft, panelTop + 25, MUTED);
        int pillX = panelLeft + panelWidth - 145;
        c.fill(pillX, panelTop + 19, pillX + 112, panelTop + 43, 0xFF172B2A);
        c.fill(pillX + 9, panelTop + 27, pillX + 15, panelTop + 33, GREEN);
        text(c, "CLIENT READY", pillX + 22, panelTop + 27, GREEN);
        text(c, "×", panelLeft + panelWidth - 23, panelTop + 24, MUTED);
    }

    private void drawPage(DrawContext c, int mx, int my) {
        switch (page) {
            case "Modules" -> drawModules(c, mx, my);
            case "HUD Editor" -> drawHud(c);
            case "Account" -> drawAccount(c);
            case "Friends" -> drawFriends(c);
            case "Chat" -> drawChat(c);
            case "Waypoints" -> drawWaypoints(c);
            case "Settings" -> drawSettings(c, mx, my);
            default -> drawOverview(c);
        }
    }

    private void drawOverview(DrawContext c) {
        heading(c, "Welcome back.", "A focused control panel for your Minecraft setup.");
        int gap = 12;
        int total = contentRight - contentLeft;
        int cardW = (total - gap * 2) / 3;
        int y = contentTop + 61;
        statCard(c, contentLeft, y, cardW, "MODULES", String.valueOf(ModuleManager.getModules().size()), "Available controls", accent());
        statCard(c, contentLeft + cardW + gap, y, cardW, "ENABLED", String.valueOf(ModuleManager.enabledCount()), "Saved preferences", GREEN);
        statCard(c, contentLeft + (cardW + gap) * 2, y, cardW, "WAYPOINTS", String.valueOf(AetherDataStore.waypoints().size()), "Saved on this device", AQUA);

        int heroY = y + 91;
        int heroH = Math.max(110, contentBottom - heroY - 100);
        card(c, contentLeft, heroY, contentRight, heroY + heroH);
        c.fill(contentLeft, heroY, contentLeft + 4, heroY + heroH, accent());
        text(c, "MAKE THE CLIENT YOURS", contentLeft + 20, heroY + 19, accent());
        text(c, "A cleaner space to tune your experience.", contentLeft + 20, heroY + 45, WHITE);
        text(c, "Choose a section from the sidebar to get started.", contentLeft + 20, heroY + 67, MUTED);
        int chipY = heroY + heroH - 37;
        chip(c, contentLeft + 20, chipY, "RIGHT SHIFT", "Open menu");
        chip(c, contentLeft + 137, chipY, "ESC", "Close menu");

        int noteY = contentBottom - 72;
        text(c, "PROJECT STATUS", contentLeft, noteY, MUTED);
        text(c, "Several modules now have live client-side behavior; see each module description for its status.", contentLeft, noteY + 20, DIM);
        text(c, "Online accounts, friend presence, private chat and shared waypoints work after connecting a hosted Aether Social Server.", contentLeft, noteY + 37, DIM);
    }

    private void drawModules(DrawContext c, int mx, int my) {
        heading(c, "Modules", "Toggle implemented client features. Each card describes what its switch currently does.");
        int y = contentTop + 55;
        int x = contentLeft;
        for (String cat : CATEGORIES) {
            int w = categoryWidth(cat);
            boolean active = category.equals(cat);
            c.fill(x, y, x + w, y + 27, active ? 0xFF30294E : SURFACE);
            if (active) c.fill(x, y + 25, x + w, y + 27, accent());
            text(c, cat, x + 10, y + 9, active ? WHITE : MUTED);
            x += w + 8;
        }
        int gridY = y + 42;
        int gap = 12;
        int available = contentRight - contentLeft;
        int columns = available >= 520 ? 2 : 1;
        int cardW = (available - gap * (columns - 1)) / columns;
        int cardH = 78;
        int shown = 0;
        for (ClientModule module : ModuleManager.getModules()) {
            if (!category.equals("All") && !category.equals(module.category())) continue;
            int col = shown % columns;
            int row = shown / columns;
            int cx = contentLeft + col * (cardW + gap);
            int cy = gridY + row * (cardH + 10);
            if (cy + cardH > contentBottom - 24) break;
            boolean enabled = ModuleManager.isEnabled(module);
            boolean hover = inside(mx, my, cx, cy, cx + cardW, cy + cardH);
            card(c, cx, cy, cx + cardW, cy + cardH, hover);
            c.fill(cx + 13, cy + 14, cx + 37, cy + 38, enabled ? accent() : 0xFF2B394B);
            text(c, module.name().substring(0, 1), cx + 21, cy + 22, enabled ? 0xFF151B29 : MUTED);
            text(c, module.name(), cx + 48, cy + 13, WHITE);
            text(c, module.description(), cx + 48, cy + 32, MUTED);
            text(c, module.category().toUpperCase(), cx + 48, cy + 55, DIM);
            int sx = cx + cardW - 48;
            c.fill(sx, cy + 17, sx + 34, cy + 35, enabled ? accent() : 0xFF354257);
            c.fill(enabled ? sx + 19 : sx + 3, cy + 20, enabled ? sx + 31 : sx + 15, cy + 32, WHITE);
            shown++;
        }
        text(c, "Only enable features whose descriptions match what you want to use.", contentLeft, contentBottom - 8, DIM);
    }

    private void drawHud(DrawContext c) {
        heading(c, "HUD Editor", "Arrange preview widgets. This editor is not a live in-game overlay.");
        int x = contentLeft, y = contentTop + 54, r = contentRight, b = contentBottom - 12;
        card(c, x, y, r, b);
        int px = x + 12, py = y + 12, pr = r - 12, pb = b - 12;
        c.fill(px, py, pr, pb, 0xFF0A1019);
        c.fill(px, py, pr, py + 1, BORDER);
        c.fill(px, pb - 1, pr, pb, BORDER);
        int wx = Math.max(px, Math.min(pr - 154, px + hudX));
        int wy = Math.max(py, Math.min(pb - 42, py + hudY));
        c.fill(wx, wy, wx + 146, wy + 34, 0xFF202D3E);
        c.fill(wx, wy, wx + 3, wy + 34, accent());
        text(c, "AETHER  •  " + MinecraftClient.getInstance().getCurrentFps() + " FPS", wx + 10, wy + 12, WHITE);
        int cx = Math.max(px, Math.min(pr - 118, px + coordsX));
        int cy = Math.max(py, Math.min(pb - 54, py + coordsY));
        c.fill(cx, cy, cx + 110, cy + 48, 0xFF202D3E);
        text(c, "COORDINATES", cx + 9, cy + 8, accent());
        var player = MinecraftClient.getInstance().player;
        if (player != null) {
            var pos = player.getBlockPos();
            text(c, pos.getX() + "  " + pos.getY() + "  " + pos.getZ(), cx + 9, cy + 27, WHITE);
        } else {
            text(c, "X   Y   Z", cx + 9, cy + 27, WHITE);
        }
        text(c, "DRAG THE WIDGETS TO REPOSITION", x + 14, b - 20, DIM);
    }


    private void drawAccount(DrawContext c) {
        heading(c, "Aether Account", "Connect to your own Aether Social Server. No public server is hosted yet.");
        int x = contentLeft, y = contentTop + 55, r = contentRight;
        card(c, x, y, r, y + 260);
        text(c, "SERVER ADDRESS", x + 16, y + 17, MUTED);
        drawInput(c, x + 16, y + 37, r - 16, socialEndpoint, "https://your-domain.example");
        text(c, "USERNAME", x + 16, y + 81, MUTED);
        drawInput(c, x + 16, y + 101, r - 16, socialUsername, "3-16 characters");
        text(c, "PASSWORD", x + 16, y + 145, MUTED);
        drawInput(c, x + 16, y + 165, r - 16, "•".repeat(socialPassword.length()), "10-128 characters");
        actionButton(c, x + 16, y + 207, x + 112, y + 237, "LOG IN", true);
        actionButton(c, x + 122, y + 207, x + 218, y + 237, "REGISTER", false);
        actionButton(c, x + 228, y + 207, x + 324, y + 237, "LOG OUT", false);
        text(c, AetherSocialClient.isLoggedIn()
                ? "CONNECTED AS " + AetherSocialClient.getUsername().toUpperCase()
                : "NOT SIGNED IN", x + 16, y + 246, AetherSocialClient.isLoggedIn() ? GREEN : DIM);
        text(c, socialNotice.isEmpty()
                ? "Credentials go only to this server. Use HTTPS on public networks."
                : socialNotice, x, y + 283, DIM);
    }

    private void drawChat(DrawContext c) {
        heading(c, "Private Chat", "Messages are available only with accepted friends on your configured server.");
        int x = contentLeft, y = contentTop + 55, r = contentRight, b = contentBottom - 8;
        card(c, x, y, r, b);
        text(c, "FRIEND USERNAME", x + 16, y + 16, MUTED);
        drawInput(c, x + 16, y + 36, r - 112, chatTarget, "Friend username");
        actionButton(c, r - 96, y + 36, r - 16, y + 65, "LOAD", true);
        int messageTop = y + 82;
        c.fill(x + 12, messageTop, r - 12, b - 68, 0xFF0C121C);
        int lineY = messageTop + 12;
        for (String line : chatLines) {
            if (lineY > b - 84) break;
            text(c, line, x + 22, lineY, WHITE);
            lineY += 17;
        }
        text(c, "MESSAGE", x + 16, b - 58, MUTED);
        drawInput(c, x + 16, b - 38, r - 112, chatMessage, "Write a private message");
        actionButton(c, r - 96, b - 38, r - 16, b - 9, "SEND", true);
        if (!AetherSocialClient.isLoggedIn()) text(c, "Sign in from Account before loading or sending messages.", x + 16, b - 3, RED);
    }

    private void authenticate(boolean register) {
        try {
            AetherSocialClient.setBaseUrl(socialEndpoint);
            AetherConfig.setString("social.endpoint", socialEndpoint);
        } catch (RuntimeException error) {
            socialNotice = error.getMessage();
            return;
        }
        socialNotice = register ? "Creating account..." : "Signing in...";
        var future = register
                ? AetherSocialClient.register(socialUsername, socialPassword)
                : AetherSocialClient.login(socialUsername, socialPassword);
        future.whenComplete((response, error) -> MinecraftClient.getInstance().execute(() -> {
            socialPassword = "";
            socialNotice = error == null ? "Signed in as " + AetherSocialClient.getUsername()
                    : "Connection failed: " + rootMessage(error);
            if (error == null) {
                AetherSocialClient.updatePresence("", false);
                refreshOnlineFriends();
                refreshOnlineWaypoints();
            }
        }));
    }

    private void refreshOnlineFriends() {
        if (!AetherSocialClient.isLoggedIn()) return;
        AetherSocialClient.friends().whenComplete((response, error) -> MinecraftClient.getInstance().execute(() -> {
            onlineFriends.clear();
            if (error != null) { socialNotice = "Friends sync failed: " + rootMessage(error); return; }
            JsonArray friends = response.getAsJsonArray("friends");
            if (friends != null) for (var element : friends) {
                JsonObject friend = element.getAsJsonObject();
                String status = friend.get("status").getAsString();
                String name = friend.get("username").getAsString();
                boolean online = friend.has("online") && friend.get("online").getAsBoolean();
                String server = friend.has("server") ? friend.get("server").getAsString() : "";
                String direction = friend.has("direction") ? friend.get("direction").getAsString() : "FRIEND";
                onlineFriends.add(name + "||" + status + "||" + direction + "||"
                        + (online ? "ONLINE" : "OFFLINE") + (server.isBlank() ? "" : " · " + server));
            }
        }));
    }

    private void loadChat() {
        if (chatTarget.isBlank()) { notice = "Enter a friend's username first."; return; }
        AetherSocialClient.messages(chatTarget).whenComplete((messages, error) -> MinecraftClient.getInstance().execute(() -> {
            chatLines.clear();
            if (error != null) { notice = rootMessage(error); return; }
            for (int i = messages.size() - 1; i >= 0; i--) {
                JsonObject message = messages.get(i).getAsJsonObject();
                chatLines.add(message.get("from").getAsString() + ": " + message.get("message").getAsString());
            }
            notice = "Loaded " + chatLines.size() + " messages.";
        }));
    }

    private void sendChat() {
        if (chatTarget.isBlank() || chatMessage.isBlank()) { notice = "Enter a friend and a message."; return; }
        String message = chatMessage;
        AetherSocialClient.sendMessage(chatTarget, message).whenComplete((response, error) -> MinecraftClient.getInstance().execute(() -> {
            if (error != null) notice = "Message failed: " + rootMessage(error);
            else { chatMessage = ""; loadChat(); }
        }));
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? "Unknown error" : current.getMessage();
    }

    private void drawFriends(DrawContext c) {
        heading(c, "Friends", AetherSocialClient.isLoggedIn() ? "Online friend requests and presence from your configured Aether server." : "Local list only. Sign in on Account to use online friends.");
        int x = contentLeft, y = contentTop + 57, r = contentRight, b = contentBottom - 8;
        card(c, x, y, r, b);
        text(c, "ADD A FRIEND", x + 16, y + 17, MUTED);
        drawInput(c, x + 16, y + 39, r - 116, input, "Minecraft username");
        actionButton(c, r - 88, y + 39, r - 16, y + 67, "ADD", true);
        text(c, "SAVED LOCALLY  ·  " + AetherDataStore.friends().size(), x + 16, y + 88, accent());
        int ry = y + 111;
        for (String friend : AetherDataStore.friends()) {
            if (ry + 36 > b - 40) break;
            c.fill(x + 12, ry, r - 12, ry + 31, SURFACE);
            c.fill(x + 22, ry + 7, x + 39, ry + 24, 0xFF2B394B);
            text(c, friend.substring(0, 1).toUpperCase(), x + 28, ry + 12, WHITE);
            text(c, friend, x + 50, ry + 11, WHITE);
            text(c, "LOCAL ENTRY", x + 50, ry + 22, DIM);
            text(c, "REMOVE", r - 65, ry + 12, RED);
            ry += 38;
        }
        int onlineY = Math.min(b - 52, ry + 4);
        if (AetherSocialClient.isLoggedIn()) {
            text(c, "ONLINE FRIENDS  ·  " + onlineFriends.size(), x + 16, onlineY, accent());
            onlineY += 18;
            for (String friend : onlineFriends) {
                if (onlineY > b - 24) break;
                String[] parts = friend.split("\\|\\|", 4);
                String label = parts.length >= 4 ? parts[0] + " · " + parts[3] : friend;
                if (parts.length >= 3 && parts[2].equals("INCOMING")) label += " · CLICK TO ACCEPT";
                text(c, label, x + 20, onlineY, parts.length >= 3 && parts[2].equals("INCOMING") ? GREEN : MUTED);
                onlineY += 14;
            }
        }
        text(c, notice.isEmpty() ? "Add a local name or send an online request when signed in." : notice, x + 16, b - 22, DIM);
    }

    private void drawWaypoints(DrawContext c) {
        heading(c, "Waypoints", "Local locations plus account-synced locations shared with your friends.");
        int x = contentLeft, y = contentTop + 57, r = contentRight, b = contentBottom - 8;
        card(c, x, y, r, b);
        text(c, "NEW WAYPOINT", x + 16, y + 17, MUTED);
        drawInput(c, x + 16, y + 39, r - 116, input, "Location name");
        actionButton(c, r - 88, y + 39, r - 16, y + 67, "SAVE", true);
        text(c, "SHARE WITH FRIEND", x + 16, y + 77, MUTED);
        drawInput(c, x + 16, y + 96, r - 116, shareTarget, "Accepted friend username");
        actionButton(c, r - 88, y + 96, r - 16, y + 124, "REFRESH", false);
        List<String> points = AetherDataStore.waypoints();
        text(c, "SAVED LOCALLY  ·  " + points.size(), x + 16, y + 143, accent());
        int ry = y + 160;
        int shownLocal = Math.min(points.size(), 3);
        for (int i = 0; i < shownLocal; i++) {
            c.fill(x + 12, ry, r - 12, ry + 31, SURFACE);
            text(c, "•", x + 27, ry + 10, accent());
            text(c, points.get(i), x + 47, ry + 11, WHITE);
            text(c, "LOCAL COORDINATES", x + 47, ry + 22, DIM);
            text(c, "DELETE", r - 65, ry + 12, RED);
            ry += 38;
        }
        text(c, "CLOUD / SHARED  ·  " + onlineWaypointRows.size(), x + 16, ry + 2, accent());
        ry += 20;
        for (JsonObject waypoint : onlineWaypointRows) {
            if (ry + 34 > b - 30) break;
            c.fill(x + 12, ry, r - 12, ry + 31, SURFACE);
            String label = waypoint.get("label").getAsString();
            String owner = waypoint.get("owner").getAsString();
            String coords = waypoint.get("x").getAsString() + ", " + waypoint.get("y").getAsString()
                    + ", " + waypoint.get("z").getAsString();
            text(c, label + "  ·  " + coords, x + 22, ry + 11, WHITE);
            text(c, "BY " + owner, x + 22, ry + 22, DIM);
            boolean mine = owner.equalsIgnoreCase(AetherSocialClient.getUsername());
            text(c, mine ? "SHARE" : "SHARED", r - 65, ry + 12, mine ? GREEN : DIM);
            ry += 38;
        }
        text(c, notice.isEmpty() ? "Save while in a world. Cloud sharing requires sign-in and an accepted friend." : notice,
                x + 16, b - 22, DIM);
    }

    private void refreshOnlineWaypoints() {
        if (!AetherSocialClient.isLoggedIn()) return;
        AetherSocialClient.waypoints().whenComplete((rows, error) -> MinecraftClient.getInstance().execute(() -> {
            onlineWaypointRows.clear();
            if (error != null) { notice = "Cloud waypoint sync failed: " + rootMessage(error); return; }
            for (var row : rows) onlineWaypointRows.add(row.getAsJsonObject());
        }));
    }

    private void drawSettings(DrawContext c, int mx, int my) {
        heading(c, "Settings", "Personalize the look of your Aether interface.");
        int x = contentLeft, y = contentTop + 56, r = contentRight;
        card(c, x, y, r, y + 164);
        text(c, "ACCENT COLOR", x + 17, y + 18, WHITE);
        text(c, "Choose the highlight used throughout the client.", x + 17, y + 39, MUTED);
        int swatchY = y + 69;
        c.fill(x + 17, swatchY, x + 65, swatchY + 42, VIOLET);
        c.fill(x + 73, swatchY, x + 121, swatchY + 42, AQUA);
        if (!AetherConfig.isAquaAccent()) outline(c, x + 15, swatchY - 2, x + 67, swatchY + 44, WHITE);
        else outline(c, x + 71, swatchY - 2, x + 123, swatchY + 44, WHITE);
        text(c, AetherConfig.isAquaAccent() ? "Aqua selected" : "Violet selected", x + 17, y + 126, accent());
        card(c, x, y + 178, r, y + 274);
        text(c, "ABOUT THIS BUILD", x + 17, y + 196, WHITE);
        text(c, "Aether Client 0.1.4  ·  Fabric  ·  Minecraft 1.21.11", x + 17, y + 220, MUTED);
        text(c, "Online social features require your own hosted Aether server.", x + 17, y + 242, DIM);
        card(c, x, y + 286, r, y + 370);
        text(c, "SOCIAL PRIVACY", x + 17, y + 302, WHITE);
        boolean shareServer = AetherConfig.getBoolean("social.shareServer", false);
        c.fill(x + 17, y + 327, x + 49, y + 345, shareServer ? accent() : 0xFF354257);
        c.fill(shareServer ? x + 34 : x + 19, y + 330, shareServer ? x + 46 : x + 31, y + 342, WHITE);
        text(c, "Share the server name you are playing on with accepted friends", x + 60, y + 333, MUTED);
        text(c, shareServer ? "Server visibility is ON" : "Server visibility is OFF", x + 17, y + 354, shareServer ? GREEN : DIM);
    }

    private void heading(DrawContext c, String title, String subtitle) {
        text(c, title, contentLeft, contentTop, WHITE);
        text(c, subtitle, contentLeft, contentTop + 22, MUTED);
    }

    private void statCard(DrawContext c, int x, int y, int w, String label, String value, String caption, int color) {
        card(c, x, y, x + w, y + 78);
        c.fill(x + 13, y + 13, x + 16, y + 36, color);
        text(c, label, x + 25, y + 13, MUTED);
        text(c, value, x + 25, y + 30, WHITE);
        text(c, caption, x + 25, y + 59, DIM);
    }

    private void chip(DrawContext c, int x, int y, String key, String description) {
        c.fill(x, y, x + 108, y + 22, SURFACE);
        text(c, key, x + 7, y + 7, WHITE);
        text(c, description, x + 7, y + 34, DIM);
    }

    private void drawInput(DrawContext c, int x, int y, int right, String value, String hint) {
        c.fill(x, y, right, y + 29, 0xFF0C121C);
        outline(c, x, y, right, y + 29, BORDER);
        text(c, value.isEmpty() ? hint : value, x + 10, y + 10, value.isEmpty() ? DIM : WHITE);
        if (!value.isEmpty()) c.fill(right - 12, y + 9, right - 10, y + 20, accent());
    }

    private void actionButton(DrawContext c, int x, int y, int r, int b, String label, boolean primary) {
        c.fill(x, y, r, b, primary ? accent() : SURFACE);
        text(c, label, x + (r - x - textRenderer.getWidth(label)) / 2, y + 10, primary ? 0xFF111722 : WHITE);
    }

    private void card(DrawContext c, int x, int y, int r, int b) {
        card(c, x, y, r, b, false);
    }

    private void card(DrawContext c, int x, int y, int r, int b, boolean hover) {
        c.fill(x, y, r, b, hover ? SURFACE_HOVER : SURFACE);
        outline(c, x, y, r, b, BORDER);
    }

    private void outline(DrawContext c, int x, int y, int r, int b, int color) {
        c.fill(x, y, r, y + 1, color);
        c.fill(x, b - 1, r, b, color);
        c.fill(x, y, x + 1, b, color);
        c.fill(r - 1, y, r, b, color);
    }

    private void text(DrawContext c, String value, int x, int y, int color) {
        c.drawTextWithShadow(textRenderer, Text.literal(value), x, y, color);
    }

    private int accent() {
        return AetherConfig.isAquaAccent() ? AQUA : VIOLET;
    }

    private int categoryWidth(String value) {
        return switch (value) {
            case "Interface" -> 83;
            case "Utility" -> 70;
            default -> 57;
        };
    }

    private boolean inside(double mx, double my, int x, int y, int r, int b) {
        return mx >= x && mx <= r && my >= y && my <= b;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        if (inside(mx, my, panelLeft + panelWidth - 35, panelTop + 12, panelLeft + panelWidth, panelTop + 54)) {
            close();
            return true;
        }

        int navY = panelTop + 128;
        for (String item : PAGES) {
            if (inside(mx, my, panelLeft + 12, navY, panelLeft + sidebarWidth - 12, navY + 39)) {
                page = item;
                input = "";
                notice = "";
                if (item.equals("Friends")) refreshOnlineFriends();
                if (item.equals("Chat")) chatLines.clear();
                if (item.equals("Waypoints")) refreshOnlineWaypoints();
                return true;
            }
            navY += 45;
        }

        int y = contentTop + 55;
        if (page.equals("Modules")) {
            int x = contentLeft;
            for (String cat : CATEGORIES) {
                int w = categoryWidth(cat);
                if (inside(mx, my, x, y, x + w, y + 27)) {
                    category = cat;
                    return true;
                }
                x += w + 8;
            }
            int gap = 12, available = contentRight - contentLeft;
            int columns = available >= 520 ? 2 : 1;
            int cardW = (available - gap * (columns - 1)) / columns;
            int gridY = y + 42, shown = 0;
            for (ClientModule module : ModuleManager.getModules()) {
                if (!category.equals("All") && !category.equals(module.category())) continue;
                int col = shown % columns, row = shown / columns;
                int cx = contentLeft + col * (cardW + gap), cy = gridY + row * 88;
                if (cy + 78 > contentBottom - 24) break;
                if (inside(mx, my, cx, cy, cx + cardW, cy + 78)) {
                    ModuleManager.setEnabled(module, !ModuleManager.isEnabled(module));
                    return true;
                }
                shown++;
            }
        }

        if (page.equals("Account")) {
            int x = contentLeft, y0 = contentTop + 55;
            if (inside(mx, my, x + 16, y0 + 37, contentRight - 16, y0 + 66)) { accountFocus = "endpoint"; return true; }
            if (inside(mx, my, x + 16, y0 + 101, contentRight - 16, y0 + 130)) { accountFocus = "username"; return true; }
            if (inside(mx, my, x + 16, y0 + 165, contentRight - 16, y0 + 194)) { accountFocus = "password"; return true; }
            if (inside(mx, my, x + 16, y0 + 207, x + 112, y0 + 237)) { authenticate(false); return true; }
            if (inside(mx, my, x + 122, y0 + 207, x + 218, y0 + 237)) { authenticate(true); return true; }
            if (inside(mx, my, x + 228, y0 + 207, x + 324, y0 + 237)) { AetherSocialClient.logout(); socialNotice = "Signed out."; return true; }
        }

        if (page.equals("Chat")) {
            int y0 = contentTop + 55, b = contentBottom - 8;
            if (inside(mx, my, contentLeft + 16, y0 + 36, contentRight - 112, y0 + 65)) { chatFocus = "target"; return true; }
            if (inside(mx, my, contentRight - 96, y0 + 36, contentRight - 16, y0 + 65)) { loadChat(); return true; }
            if (inside(mx, my, contentLeft + 16, b - 38, contentRight - 112, b - 9)) { chatFocus = "message"; return true; }
            if (inside(mx, my, contentRight - 96, b - 38, contentRight - 16, b - 9)) { sendChat(); return true; }
        }

        if (page.equals("Friends") || page.equals("Waypoints")) {
            int right = contentRight;
            if (page.equals("Waypoints")) {
                int formY = contentTop + 153;
                if (inside(mx, my, contentLeft + 16, formY, right - 112, formY + 28)) { shareFocus = true; return true; }
                if (inside(mx, my, right - 88, formY, right - 16, formY + 28)) { refreshOnlineWaypoints(); return true; }
                shareFocus = false;
            }
            int actionY = contentTop + 96;
            if (inside(mx, my, right - 88, actionY, right - 16, actionY + 28)) {
                performPrimaryAction();
                return true;
            }
            int rowY = page.equals("Waypoints") ? contentTop + 217 : contentTop + 168;
            if (page.equals("Friends")) {
                for (String friend : AetherDataStore.friends()) {
                    if (inside(mx, my, right - 78, rowY, right - 12, rowY + 31)) {
                        boolean removed = AetherDataStore.removeFriend(friend);
                        notice = removed ? "Friend removed from this device." : "Could not remove friend.";
                        if (AetherSocialClient.isLoggedIn()) {
                            AetherSocialClient.removeFriend(friend).whenComplete((response, error) ->
                                    MinecraftClient.getInstance().execute(() -> {
                                        if (error != null) notice = "Local entry removed; online removal failed: " + rootMessage(error);
                                        refreshOnlineFriends();
                                        refreshOnlineWaypoints();
                                    }));
                        }
                        return true;
                    }
                    rowY += 38;
                }
            }
            if (page.equals("Friends") && AetherSocialClient.isLoggedIn()) {
                int onlineY = Math.min(contentBottom - 8 - 52, rowY + 4);
                for (String entry : onlineFriends) {
                    String[] parts = entry.split("\\|\\|", 4);
                    if (parts.length >= 3 && parts[2].equals("INCOMING")
                            && inside(mx, my, right - 170, onlineY - 2, right - 12, onlineY + 13)) {
                        String requester = parts[0];
                        AetherSocialClient.acceptFriend(requester).whenComplete((response, error) ->
                                MinecraftClient.getInstance().execute(() -> {
                                    notice = error == null ? "Accepted " + requester + "'s friend request."
                                            : "Could not accept request: " + rootMessage(error);
                                    refreshOnlineFriends();
                                }));
                        return true;
                    }
                    onlineY += 14;
                }
            } else if (page.equals("Waypoints")) {
                List<String> points = AetherDataStore.waypoints();
                for (int i = 0; i < Math.min(points.size(), 3); i++) {
                    if (inside(mx, my, right - 78, rowY, right - 12, rowY + 31)) {
                        notice = AetherDataStore.removeWaypoint(i) ? "Waypoint deleted." : "Could not delete waypoint.";
                        return true;
                    }
                    rowY += 38;
                }
                int cloudY = contentTop + 237 + Math.min(points.size(), 3) * 38;
                for (JsonObject waypoint : onlineWaypointRows) {
                    String owner = waypoint.get("owner").getAsString();
                    if (owner.equalsIgnoreCase(AetherSocialClient.getUsername())
                            && inside(mx, my, right - 78, cloudY, right - 12, cloudY + 31)) {
                        if (shareTarget.isBlank()) { notice = "Enter a friend username in SHARE WITH FRIEND first."; return true; }
                        String id = waypoint.get("id").getAsString();
                        AetherSocialClient.shareWaypoint(id, shareTarget).whenComplete((response, error) ->
                                MinecraftClient.getInstance().execute(() -> notice = error == null
                                        ? "Waypoint shared with " + shareTarget + "."
                                        : "Share failed: " + rootMessage(error)));
                        return true;
                    }
                    cloudY += 38;
                }
            }
        }

        if (page.equals("Settings")) {
            int x = contentLeft, y0 = contentTop + 125;
            if (inside(mx, my, x + 15, y0 - 2, x + 68, y0 + 44)) {
                AetherConfig.setAquaAccent(false);
                return true;
            }
            if (inside(mx, my, x + 71, y0 - 2, x + 124, y0 + 44)) {
                AetherConfig.setAquaAccent(true);
                return true;
            }
            int privacyY = contentTop + 56 + 286 + 41;
            if (inside(mx, my, x + 17, privacyY - 15, contentRight - 16, privacyY + 14)) {
                AetherConfig.setBoolean("social.shareServer",
                        !AetherConfig.getBoolean("social.shareServer", false));
                return true;
            }
        }

        if (page.equals("HUD Editor")) {
            int x = contentLeft, y0 = contentTop + 54, r = contentRight, b = contentBottom - 12;
            int px = x + 12, py = y0 + 12, pr = r - 12, pb = b - 12;
            int wx = Math.max(px, Math.min(pr - 154, px + hudX));
            int wy = Math.max(py, Math.min(pb - 42, py + hudY));
            int cx = Math.max(px, Math.min(pr - 118, px + coordsX));
            int cy = Math.max(py, Math.min(pb - 54, py + coordsY));
            if (inside(mx, my, wx, wy, wx + 146, wy + 34)) {
                startDrag(1, hudX, hudY, mx, my);
                return true;
            }
            if (inside(mx, my, cx, cy, cx + 110, cy + 48)) {
                startDrag(2, coordsX, coordsY, mx, my);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void startDrag(int widget, int sx, int sy, double mx, double my) {
        dragging = true;
        dragWidget = widget;
        dragStartX = sx;
        dragStartY = sy;
        dragMouseX = mx;
        dragMouseY = my;
    }

    @Override
    public boolean charTyped(CharInput inputEvent) {
        int cp = inputEvent.codepoint();
        if (!inputEvent.isValidChar() || Character.isISOControl(cp)) return super.charTyped(inputEvent);
        String value = new String(Character.toChars(cp));
        if (page.equals("Account")) {
            if (accountFocus.equals("endpoint") && socialEndpoint.length() < 256) socialEndpoint += value;
            else if (accountFocus.equals("username") && socialUsername.length() < 16) socialUsername += value;
            else if (accountFocus.equals("password") && socialPassword.length() < 128) socialPassword += value;
            else return super.charTyped(inputEvent);
            return true;
        }
        if (page.equals("Chat")) {
            if (chatFocus.equals("target") && chatTarget.length() < 16) chatTarget += value;
            else if (chatFocus.equals("message") && chatMessage.length() < 2000) chatMessage += value;
            else return super.charTyped(inputEvent);
            return true;
        }
        if (page.equals("Waypoints") && shareFocus && shareTarget.length() < 16) {
            shareTarget += value;
            return true;
        }
        if ((page.equals("Friends") || page.equals("Waypoints")) && input.codePointCount(0, input.length()) < 32) {
            input += value;
            return true;
        }
        return super.charTyped(inputEvent);
    }

    @Override
    public boolean keyPressed(KeyInput inputEvent) {
        if (inputEvent.key() == GLFW.GLFW_KEY_BACKSPACE && page.equals("Account")) {
            if (accountFocus.equals("endpoint") && !socialEndpoint.isEmpty()) socialEndpoint = removeLastCodePoint(socialEndpoint);
            else if (accountFocus.equals("username") && !socialUsername.isEmpty()) socialUsername = removeLastCodePoint(socialUsername);
            else if (accountFocus.equals("password") && !socialPassword.isEmpty()) socialPassword = removeLastCodePoint(socialPassword);
            else return super.keyPressed(inputEvent);
            return true;
        }
        if (inputEvent.key() == GLFW.GLFW_KEY_BACKSPACE && page.equals("Chat")) {
            if (chatFocus.equals("target") && !chatTarget.isEmpty()) chatTarget = removeLastCodePoint(chatTarget);
            else if (chatFocus.equals("message") && !chatMessage.isEmpty()) chatMessage = removeLastCodePoint(chatMessage);
            else return super.keyPressed(inputEvent);
            return true;
        }
        if (page.equals("Account") && inputEvent.key() == GLFW.GLFW_KEY_ENTER) { authenticate(false); return true; }
        if (page.equals("Chat") && inputEvent.key() == GLFW.GLFW_KEY_ENTER) {
            if (chatFocus.equals("target")) loadChat(); else sendChat();
            return true;
        }
        if (page.equals("Waypoints") && shareFocus && inputEvent.key() == GLFW.GLFW_KEY_BACKSPACE && !shareTarget.isEmpty()) {
            shareTarget = removeLastCodePoint(shareTarget);
            return true;
        }
        if ((page.equals("Friends") || page.equals("Waypoints"))
                && inputEvent.key() == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) {
            input = removeLastCodePoint(input);
            return true;
        }
        if ((page.equals("Friends") || page.equals("Waypoints"))
                && inputEvent.key() == GLFW.GLFW_KEY_ENTER) {
            performPrimaryAction();
            return true;
        }
        return super.keyPressed(inputEvent);
    }

    private static String removeLastCodePoint(String value) {
        return value.substring(0, value.offsetByCodePoints(value.length(), -1));
    }

    private void performPrimaryAction() {
        if (page.equals("Friends")) {
            String friendName = input.trim();
            notice = AetherDataStore.addFriend(friendName)
                    ? "Added to your local friends list."
                    : "Already saved or invalid local name.";
            if (AetherSocialClient.isLoggedIn() && !friendName.isEmpty()) {
                AetherSocialClient.requestFriend(friendName).whenComplete((response, error) ->
                        MinecraftClient.getInstance().execute(() -> {
                            notice = error == null ? "Online friend request sent to " + friendName + "."
                                    : "Online request failed: " + rootMessage(error);
                            refreshOnlineFriends();
                        }));
            }
        } else if (page.equals("Waypoints")) {
            var player = MinecraftClient.getInstance().player;
            if (player == null) {
                notice = "Join a world before saving a waypoint.";
                return;
            }
            var pos = player.getBlockPos();
            boolean saved = AetherDataStore.addWaypoint(input, pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
            notice = saved ? "Waypoint saved on this device." : "Invalid name, duplicate, full list, or save error.";
            if (saved && AetherSocialClient.isLoggedIn()) {
                String dimension = MinecraftClient.getInstance().world.getRegistryKey().getValue().toString();
                AetherSocialClient.addWaypoint(input, dimension, pos.getX(), pos.getY(), pos.getZ())
                        .whenComplete((response, error) -> MinecraftClient.getInstance().execute(() -> {
                            notice = error == null ? "Waypoint saved locally and to your Aether account."
                                    : "Saved locally; cloud sync failed: " + rootMessage(error);
                            if (error == null) refreshOnlineWaypoints();
                        }));
            }
        }
        input = "";
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging && click.button() == 0) {
            int maxX = Math.max(0, Math.min(520, width - 360));
            int nx = Math.max(0, Math.min(maxX, dragStartX + (int) Math.round(click.x() - dragMouseX)));
            int ny = Math.max(0, Math.min(240, dragStartY + (int) Math.round(click.y() - dragMouseY)));
            if (dragWidget == 1) {
                hudX = nx;
                hudY = ny;
            } else {
                coordsX = nx;
                coordsY = ny;
            }
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging) {
            AetherConfig.setInt("hud.preview.x", hudX);
            AetherConfig.setInt("hud.preview.y", hudY);
            AetherConfig.setInt("hud.coordinates.x", coordsX);
            AetherConfig.setInt("hud.coordinates.y", coordsY);
        }
        dragging = false;
        dragWidget = 0;
        return super.mouseReleased(click);
    }
}