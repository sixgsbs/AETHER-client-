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
    public float fullbrightStrength = 1.0F;

    public boolean shieldFixesEnabled = true;
    public boolean shieldDisableSound = true;
    public boolean shieldHitSound = true;
    public boolean shieldRespectDelay = true;

    public boolean totemTweaksEnabled = true;
    public float totemHeldSize = 1.0F;
    public float totemPopSize = 1.0F;
    public float totemPopDuration = 1.0F;
    public boolean totemDisableEquipAnimation = false;
    public boolean totemDisableRotations = false;
    public boolean totemLockRotation = false;

    public boolean hurtCamEnabled = true;
    public float hurtCamScreenStrength = 0.0F;
    public float hurtCamHandStrength = 0.0F;
    public boolean hurtCamDirectionalTilt = false;

    // Red crosshair customization only. No crosshair indicator/brackets are included.
    public boolean redCrosshairEnabled = false;
    public int redCrosshairColor = 0xFFFF3333;
    public int redCrosshairCritColor = 0xFF55FF55;
    public boolean redCrosshairCornerIndicators = true;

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

        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            p.load(input);
            config.noGlowEnabled = bool(p, "noGlowEnabled", config.noGlowEnabled);
            config.fullbrightEnabled = bool(p, "fullbrightEnabled", config.fullbrightEnabled);
            config.fullbrightStrength = number(p, "fullbrightStrength", config.fullbrightStrength, 0.0F, 1.0F);
            config.shieldFixesEnabled = bool(p, "shieldFixesEnabled", config.shieldFixesEnabled);
            config.shieldDisableSound = bool(p, "shieldDisableSound", config.shieldDisableSound);
            config.shieldHitSound = bool(p, "shieldHitSound", config.shieldHitSound);
            config.shieldRespectDelay = bool(p, "shieldRespectDelay", config.shieldRespectDelay);
            config.totemTweaksEnabled = bool(p, "totemTweaksEnabled", config.totemTweaksEnabled);
            config.totemHeldSize = number(p, "totemHeldSize", config.totemHeldSize, 0.25F, 2.0F);
            config.totemPopSize = number(p, "totemPopSize", config.totemPopSize, 0.25F, 2.0F);
            config.totemPopDuration = number(p, "totemPopDuration", config.totemPopDuration, 0.25F, 3.0F);
            config.totemDisableEquipAnimation = bool(p, "totemDisableEquipAnimation", config.totemDisableEquipAnimation);
            config.totemDisableRotations = bool(p, "totemDisableRotations", config.totemDisableRotations);
            config.totemLockRotation = bool(p, "totemLockRotation", config.totemLockRotation);
            config.hurtCamEnabled = bool(p, "hurtCamEnabled", config.hurtCamEnabled);
            config.hurtCamScreenStrength = number(p, "hurtCamScreenStrength", config.hurtCamScreenStrength, 0.0F, 1.0F);
            config.hurtCamHandStrength = number(p, "hurtCamHandStrength", config.hurtCamHandStrength, 0.0F, 1.0F);
            config.hurtCamDirectionalTilt = bool(p, "hurtCamDirectionalTilt", config.hurtCamDirectionalTilt);
            config.redCrosshairEnabled = bool(p, "redCrosshairEnabled", config.redCrosshairEnabled);
            config.redCrosshairColor = integer(p, "redCrosshairColor", config.redCrosshairColor);
            config.redCrosshairCritColor = integer(p, "redCrosshairCritColor", config.redCrosshairCritColor);
            config.redCrosshairCornerIndicators = bool(p, "redCrosshairCornerIndicators", config.redCrosshairCornerIndicators);
        } catch (IOException exception) {
            System.err.println("[Aether Utility] Could not read config: " + exception.getMessage());
        }
        return config;
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("noGlowEnabled", Boolean.toString(noGlowEnabled));
        p.setProperty("fullbrightEnabled", Boolean.toString(fullbrightEnabled));
        p.setProperty("fullbrightStrength", Float.toString(clamp(fullbrightStrength, 0.0F, 1.0F)));
        p.setProperty("shieldFixesEnabled", Boolean.toString(shieldFixesEnabled));
        p.setProperty("shieldDisableSound", Boolean.toString(shieldDisableSound));
        p.setProperty("shieldHitSound", Boolean.toString(shieldHitSound));
        p.setProperty("shieldRespectDelay", Boolean.toString(shieldRespectDelay));
        p.setProperty("totemTweaksEnabled", Boolean.toString(totemTweaksEnabled));
        p.setProperty("totemHeldSize", Float.toString(clamp(totemHeldSize, 0.25F, 2.0F)));
        p.setProperty("totemPopSize", Float.toString(clamp(totemPopSize, 0.25F, 2.0F)));
        p.setProperty("totemPopDuration", Float.toString(clamp(totemPopDuration, 0.25F, 3.0F)));
        p.setProperty("totemDisableEquipAnimation", Boolean.toString(totemDisableEquipAnimation));
        p.setProperty("totemDisableRotations", Boolean.toString(totemDisableRotations));
        p.setProperty("totemLockRotation", Boolean.toString(totemLockRotation));
        p.setProperty("hurtCamEnabled", Boolean.toString(hurtCamEnabled));
        p.setProperty("hurtCamScreenStrength", Float.toString(clamp(hurtCamScreenStrength, 0.0F, 1.0F)));
        p.setProperty("hurtCamHandStrength", Float.toString(clamp(hurtCamHandStrength, 0.0F, 1.0F)));
        p.setProperty("hurtCamDirectionalTilt", Boolean.toString(hurtCamDirectionalTilt));
        p.setProperty("redCrosshairEnabled", Boolean.toString(redCrosshairEnabled));
        p.setProperty("redCrosshairColor", Integer.toString(redCrosshairColor));
        p.setProperty("redCrosshairCritColor", Integer.toString(redCrosshairCritColor));
        p.setProperty("redCrosshairCornerIndicators", Boolean.toString(redCrosshairCornerIndicators));

        try {
            Files.createDirectories(configPath().getParent());
            try (OutputStream output = Files.newOutputStream(configPath())) {
                p.store(output, "Aether Utility settings");
            }
        } catch (IOException exception) {
            System.err.println("[Aether Utility] Could not save config: " + exception.getMessage());
        }
    }

    private static boolean bool(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback)));
    }

    private static float number(Properties p, String key, float fallback, float min, float max) {
        try {
            return clamp(Float.parseFloat(p.getProperty(key, Float.toString(fallback))), min, max);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int integer(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
