package dev.aether.utility;

import net.fabricmc.api.ClientModInitializer;

public final class AetherUtilityClient implements ClientModInitializer {
    public static final String MOD_ID = "aether_utility";
    private static AetherConfig config;

    @Override
    public void onInitializeClient() {
        config = AetherConfig.load();
    }

    public static AetherConfig config() {
        if (config == null) {
            config = AetherConfig.load();
        }
        return config;
    }

    public static void toggleNoGlow() {
        AetherConfig current = config();
        current.noGlowEnabled = !current.noGlowEnabled;
        current.save();
    }
}
