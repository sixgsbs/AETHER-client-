package dev.aether.utility;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

public final class AetherConfig {
    private static final String FILE_NAME = "aether-utility.properties";

    public boolean noGlowEnabled = true;
    public boolean fullbrightEnabled = false;
    public boolean shieldFixesEnabled = true;
    public boolean totemTweaksEnabled = true;
    public boolean hurtCamEnabled = true;
    public float hurtCamStrength = 0.0F;

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static AetherConfig load() {
        AetherConfig config = new AetherConfig();
        Path path = configPath();
        if (!Files.isRegularFile(path)) {
            config.save();
            return config;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
            config.noGlowEnabled = Boolean.parseBoolean(properties.getProperty("noGlowEnabled", "true"));
            config.fullbrightEnabled = Boolean.parseBoolean(properties.getProperty("fullbrightEnabled", "false"));
            config.shieldFixesEnabled = Boolean.parseBoolean(properties.getProperty("shieldFixesEnabled", "true"));
            config.totemTweaksEnabled = Boolean.parseBoolean(properties.getProperty("totemTweaksEnabled", "true"));
            config.hurtCamEnabled = Boolean.parseBoolean(properties.getProperty("hurtCamEnabled", "true"));
            config.hurtCamStrength = clamp(parseFloat(properties.getProperty("hurtCamStrength"), 0.0F), 0.0F, 1.0F);
        } catch (IOException exception) {
            System.err.println("[Aether Utility] Could not read config: " + exception.getMessage());
        }
        return config;
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("noGlowEnabled", Boolean.toString(noGlowEnabled));
        properties.setProperty("fullbrightEnabled", Boolean.toString(fullbrightEnabled));
        properties.setProperty("shieldFixesEnabled", Boolean.toString(shieldFixesEnabled));
        properties.setProperty("totemTweaksEnabled", Boolean.toString(totemTweaksEnabled));
        properties.setProperty("hurtCamEnabled", Boolean.toString(hurtCamEnabled));
        properties.setProperty("hurtCamStrength", Float.toString(clamp(hurtCamStrength, 0.0F, 1.0F)));

        try (OutputStream output = Files.newOutputStream(configPath())) {
            properties.store(output, "Aether Utility client settings");
        } catch (IOException exception) {
            System.err.println("[Aether Utility] Could not save config: " + exception.getMessage());
        }
    }

    private static float parseFloat(String value, float fallback) {
        try {
            return value == null ? fallback : Float.parseFloat(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
