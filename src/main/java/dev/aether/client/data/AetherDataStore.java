package dev.aether.client.data;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;

/** Local profile data. Network-backed social features are intentionally not simulated. */
public final class AetherDataStore {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("aether-data.properties");
    private static final Properties DATA = new Properties();
    private static final List<String> FRIENDS = new ArrayList<>();
    private static final List<String> WAYPOINTS = new ArrayList<>();
    private static final int MAX_ENTRIES = 256;

    private AetherDataStore() {}

    public static void load() {
        DATA.clear();
        FRIENDS.clear();
        WAYPOINTS.clear();
        if (Files.isRegularFile(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
                DATA.load(reader);
            } catch (IOException | IllegalArgumentException exception) {
                System.err.println("[Aether] Could not read social data: " + exception.getMessage());
            }
        }
        readList("friends", FRIENDS);
        readList("waypoints", WAYPOINTS);
    }

    public static List<String> friends() { return List.copyOf(FRIENDS); }
    public static List<String> waypoints() { return List.copyOf(WAYPOINTS); }

    public static boolean addFriend(String name) {
        String clean = name == null ? null : name.trim();
        if (clean == null || !clean.matches("[A-Za-z0-9_]{1,16}") || FRIENDS.size() >= MAX_ENTRIES
                || FRIENDS.stream().anyMatch(value -> value.equalsIgnoreCase(clean))) return false;
        FRIENDS.add(clean);
        if (!writeList("friends", FRIENDS)) {
            FRIENDS.remove(FRIENDS.size() - 1);
            return false;
        }
        return true;
    }

    public static boolean removeFriend(String name) {
        if (name == null) return false;
        List<String> previous = new ArrayList<>(FRIENDS);
        boolean removed = FRIENDS.removeIf(value -> value.equalsIgnoreCase(name));
        if (removed && !writeList("friends", FRIENDS)) {
            FRIENDS.clear();
            FRIENDS.addAll(previous);
            return false;
        }
        return removed;
    }

    public static boolean addWaypoint(String name, String coordinates) {
        String clean = cleanName(name);
        if (clean == null || coordinates == null || coordinates.isBlank()
                || coordinates.length() > 96 || WAYPOINTS.size() >= MAX_ENTRIES
                || WAYPOINTS.stream().anyMatch(value -> {
                    int separator = value.indexOf(" | ");
                    return separator > 0 && value.substring(0, separator).equalsIgnoreCase(clean);
                })) return false;
        WAYPOINTS.add(clean + " | " + coordinates);
        if (!writeList("waypoints", WAYPOINTS)) {
            WAYPOINTS.remove(WAYPOINTS.size() - 1);
            return false;
        }
        return true;
    }

    public static boolean removeWaypoint(int index) {
        if (index < 0 || index >= WAYPOINTS.size()) return false;
        String removed = WAYPOINTS.remove(index);
        if (!writeList("waypoints", WAYPOINTS)) {
            WAYPOINTS.add(index, removed);
            return false;
        }
        return true;
    }

    private static String cleanName(String value) {
        if (value == null) return null;
        String clean = value.trim();
        if (clean.isEmpty() || clean.length() > 48
                || clean.chars().anyMatch(Character::isISOControl)
                || clean.contains(" | ")) return null;
        return clean;
    }

    private static void readList(String key, List<String> target) {
        String encoded = DATA.getProperty(key, "");
        if (encoded.isBlank()) return;
        try {
            String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            for (String line : decoded.split("\\n")) {
                if (target.size() >= MAX_ENTRIES) break;
                if (!line.isBlank() && line.length() <= 160) target.add(line);
            }
        } catch (IllegalArgumentException ignored) {
            System.err.println("[Aether] Ignored invalid local " + key + " data.");
        }
    }

    private static boolean writeList(String key, List<String> source) {
        DATA.setProperty(key, Base64.getEncoder().encodeToString(
                String.join("\n", source).getBytes(StandardCharsets.UTF_8)));
        Path temporary = PATH.resolveSibling(PATH.getFileName() + ".tmp");
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                DATA.store(writer, "Aether local data");
            }
            try {
                Files.move(temporary, PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException unsupportedAtomicMove) {
                Files.move(temporary, PATH, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException exception) {
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
            System.err.println("[Aether] Could not save local data: " + exception.getMessage());
            return false;
        }
    }
}
