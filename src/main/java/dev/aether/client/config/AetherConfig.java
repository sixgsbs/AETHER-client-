package dev.aether.client.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AetherConfig {
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("aether-client.properties");

    private static final Properties VALUES = new Properties();
    private static boolean aquaAccent;

    private AetherConfig() {}

    public static void load() {
        VALUES.clear();
        if (Files.isRegularFile(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, java.nio.charset.StandardCharsets.UTF_8)) {
                VALUES.load(reader);
            } catch (IOException exception) {
                System.err.println("[Aether] Could not read config: " + exception.getMessage());
            }
        }
        aquaAccent = Boolean.parseBoolean(VALUES.getProperty("appearance.aquaAccent", "false"));
    }

    public static boolean isAquaAccent() {
        return aquaAccent;
    }

    public static void setAquaAccent(boolean value) {
        aquaAccent = value;
        VALUES.setProperty("appearance.aquaAccent", Boolean.toString(value));
        save();
    }

    public static String getString(String key, String fallback) {
        return VALUES.getProperty(key, fallback);
    }

    public static void setString(String key, String value) {
        VALUES.setProperty(key, value);
        save();
    }

    public static int getInt(String key, int fallback) {
        try { return Integer.parseInt(VALUES.getProperty(key, Integer.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    public static void setInt(String key, int value) {
        VALUES.setProperty(key, Integer.toString(value));
        save();
    }

    public static double getDouble(String key, double fallback) {
        try { return Double.parseDouble(VALUES.getProperty(key, Double.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }

    public static void setDouble(String key, double value) {
        VALUES.setProperty(key, Double.toString(value));
        save();
    }

    public static boolean getBoolean(String key, boolean fallback) {
        return Boolean.parseBoolean(VALUES.getProperty(key, Boolean.toString(fallback)));
    }

    public static void setBoolean(String key, boolean value) {
        VALUES.setProperty(key, Boolean.toString(value));
        save();
    }

    public static boolean getModuleEnabled(String moduleId) {
        return Boolean.parseBoolean(VALUES.getProperty("module." + moduleId, "false"));
    }

    public static void setModuleEnabled(String moduleId, boolean enabled) {
        VALUES.setProperty("module." + moduleId, Boolean.toString(enabled));
        save();
    }

    private static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, java.nio.charset.StandardCharsets.UTF_8)) {
                VALUES.store(writer, "Aether Client settings");
            }
        } catch (IOException exception) {
            System.err.println("[Aether] Could not save config: " + exception.getMessage());
        }
    }
}
