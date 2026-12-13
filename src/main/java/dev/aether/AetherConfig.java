package dev.aether;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * One flat JSON file. Gson is already inside Minecraft, so no config library is needed.
 * Every value is clamped on load, so a hand-edited file cannot break a mixin.
 */
public final class AetherConfig {
    private static final Logger LOG = LoggerFactory.getLogger("aether");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("aether.json");

    private static AetherConfig instance = new AetherConfig();

    /** Bumped when a default changes, so old config files get the new useful values. */
    public int version = 3;

    public boolean noGlow = true;
    public boolean fullbright = true;
    public boolean noFire = false;
    public boolean noWaterOverlay = false;
    public boolean noVignette = false;
    public boolean noHurtTilt = false;
    public boolean noNausea = false;
    public boolean noBlockParticles = false;
    public boolean noSleepOverlay = false;
    public boolean noSpyglassOverlay = false;
    public boolean noFog = false;
    public boolean noShade = false;
    public boolean motionBlur = false;
    public float motionBlurStrength = 0.5F;
    public boolean crosshairIndicator = true;
    public boolean crosshairTint = true;
    public boolean crosshairBrackets = true;
    public boolean crosshairCritColor = false;
    public float crosshairScale = 1.0F;
    public boolean shieldFixes = true;
    public float shieldOffsetY = -1.0F;
    public float shieldOffsetZ = 0.0F;
    /** Kept so old files still load. The totem size no longer depends on a master switch. */
    public boolean totemsTweaks = true;
    public float totemScale = 0.6F;
    public boolean hideTotemParticles = false;
    public boolean hideTotemPop = false;

    private AetherConfig() {
    }

    public static AetherConfig get() {
        return instance;
    }

    public static void load() {
        if (Files.exists(PATH)) {
            try {
                AetherConfig read = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), AetherConfig.class);
                if (read != null) {
                    if (read.version < 2) {
                        // 1.0.0 defaults had no visible effect; give old files the new ones.
                        read.shieldOffsetY = -1.0F;
                        read.totemScale = 0.6F;
                        read.version = 2;
                    }
                    if (read.version < 3) {
                        // An old file could hold "totemsTweaks": false, which quietly turned off
                        // the totem size. Give those files a working totem size.
                        read.totemsTweaks = true;
                        read.version = 3;
                    }
                    instance = read;
                }
            } catch (Exception e) {
                LOG.warn("[AETHER] Could not read {}", PATH, e);
            }
        }
        instance.sanitize();
    }

    private void sanitize() {
        this.crosshairScale = clamp(this.crosshairScale, 0.5F, 2.5F, 1.0F);
        this.shieldOffsetY = clamp(this.shieldOffsetY, -3.0F, 3.0F, -1.0F);
        this.shieldOffsetZ = clamp(this.shieldOffsetZ, -3.0F, 3.0F, 0.0F);
        this.totemScale = clamp(this.totemScale, 0.25F, 2.5F, 0.6F);
        this.motionBlurStrength = clamp(this.motionBlurStrength, 0.1F, 0.9F, 0.5F);
    }

    private static float clamp(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        return MathHelper.clamp(value, min, max);
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("[AETHER] Could not write {}", PATH, e);
        }
    }
}
