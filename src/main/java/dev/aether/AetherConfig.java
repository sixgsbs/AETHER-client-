package dev.aether;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * One flat JSON file. Gson is already inside Minecraft, so no config library is needed.
 */
public final class AetherConfig {
    private static final Logger LOG = LoggerFactory.getLogger("aether");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("aether.json");

    private static AetherConfig instance = new AetherConfig();

    public boolean noGlow = true;
    public boolean fullbright = true;
    public boolean crosshairIndicator = true;
    public boolean shieldFixes = true;
    public float shieldOffsetY = 0.0F;
    public boolean totemsTweaks = true;
    public float totemScale = 1.0F;
    public boolean hideTotemParticles = false;

    private AetherConfig() {
    }

    public static AetherConfig get() {
        return instance;
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            return;
        }
        try {
            AetherConfig read = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), AetherConfig.class);
            if (read != null) {
                instance = read;
            }
        } catch (Exception e) {
            LOG.warn("[AETHER] Could not read {}", PATH, e);
        }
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
