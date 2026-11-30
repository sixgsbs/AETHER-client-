package dev.aether.client.module;

import dev.aether.client.config.AetherConfig;

import java.util.List;

public final class ModuleManager {
    private static final List<ClientModule> MODULES = List.of(
            new ClientModule("toggle_sprint", "Toggle Sprint", "Utility", "Automatically sprint while moving forward."),
            new ClientModule("fullbright", "Fullbright", "Visual", "Temporarily raises gamma while enabled; restores your previous setting when disabled."),
            new ClientModule("coordinates", "Coordinates", "Interface", "Show your current XYZ coordinates."),
            new ClientModule("fps_counter", "FPS Counter", "Interface", "Display your current frame rate."),
            new ClientModule("keystrokes", "Keystrokes", "Interface", "Show live movement and jump key states."),
            new ClientModule("armor_status", "Armor Status", "Interface", "Display equipped armor and remaining durability."),
            new ClientModule("zoom", "Zoom", "Visual", "Hold C for a temporary 30-degree field of view."),
            new ClientModule("item_physics", "Item Physics", "Visual", "Adds a client-side bounce and horizontal friction effect to nearby dropped items.")
    );

    private ModuleManager() {}

    public static List<ClientModule> getModules() { return MODULES; }

    public static boolean isEnabled(ClientModule module) {
        return AetherConfig.getModuleEnabled(module.id());
    }

    public static boolean isEnabled(String id) {
        return AetherConfig.getModuleEnabled(id);
    }

    public static void setEnabled(ClientModule module, boolean enabled) {
        AetherConfig.setModuleEnabled(module.id(), enabled);
    }

    public static int enabledCount() {
        return (int) MODULES.stream().filter(ModuleManager::isEnabled).count();
    }
}
