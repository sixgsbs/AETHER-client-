package dev.aether.client.module;

import dev.aether.client.config.AetherConfig;

import java.util.List;

public final class ModuleManager {
    private static final List<ClientModule> MODULES = List.of(
            new ClientModule("toggle_sprint", "Toggle Sprint", "Utility", "Sprint quality-of-life toggle."),
            new ClientModule("fullbright", "Fullbright", "Visual", "Client-side brightness setting."),
            new ClientModule("coordinates", "Coordinates", "Interface", "Show your current coordinates."),
            new ClientModule("fps_counter", "FPS Counter", "Interface", "Display your current frame rate."),
            new ClientModule("keystrokes", "Keystrokes", "Interface", "Show movement key states."),
            new ClientModule("armor_status", "Armor Status", "Interface", "Display equipped armor status."),
            new ClientModule("zoom", "Zoom", "Visual", "A client-side zoom control."),
            new ClientModule("item_physics", "Item Physics", "Visual", "Cosmetic dropped-item presentation.")
    );

    private ModuleManager() {}

    public static List<ClientModule> getModules() {
        return MODULES;
    }

    public static boolean isEnabled(ClientModule module) {
        return AetherConfig.getModuleEnabled(module.id());
    }

    public static void setEnabled(ClientModule module, boolean enabled) {
        AetherConfig.setModuleEnabled(module.id(), enabled);
    }

    public static int enabledCount() {
        return (int) MODULES.stream().filter(ModuleManager::isEnabled).count();
    }
}
