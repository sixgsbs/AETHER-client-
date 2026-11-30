package dev.aether.client;

import dev.aether.client.config.AetherConfig;
import dev.aether.client.data.AetherDataStore;
import dev.aether.client.module.ModuleManager;
import dev.aether.client.social.AetherSocialClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AetherClient implements ClientModInitializer {
    public static final String MOD_ID = "aether";
    private static KeyBinding openGuiKey;
    private static KeyBinding zoomKey;
    private static boolean zooming;
    private static int previousFov = 70;
    private static boolean restoredTemporaryOptions;
    private static Double previousGamma;
    private static final Set<UUID> BOUNCING_ITEMS = new HashSet<>();
    private static int presenceTicks;


    @Override
    public void onInitializeClient() {
        AetherConfig.load();
        AetherDataStore.load();

        KeyBinding.Category category =
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aether.open_gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aether.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        AetherHud.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen instanceof AetherScreen) client.setScreen(null);
                else if (client.currentScreen == null) client.setScreen(new AetherScreen());
            }

            if (client.options == null) return;
            if (!restoredTemporaryOptions) {
                if (AetherConfig.getBoolean("fullbright.restoreOnStart", false)) {
                    client.options.getGamma().setValue(AetherConfig.getDouble("fullbright.previousGamma", 1.0));
                    AetherConfig.setBoolean("fullbright.restoreOnStart", false);
                }
                if (AetherConfig.getBoolean("zoom.restoreOnStart", false)) {
                    client.options.getFov().setValue(AetherConfig.getInt("zoom.previousFov", 70));
                    AetherConfig.setBoolean("zoom.restoreOnStart", false);
                }
                restoredTemporaryOptions = true;
            }
            if (client.player == null) {
                restoreZoom(client);
                BOUNCING_ITEMS.clear();
                return;
            }

            if (AetherSocialClient.isLoggedIn() && ++presenceTicks >= 600) {
                presenceTicks = 0;
                boolean shareServer = AetherConfig.getBoolean("social.shareServer", false);
                String serverLabel = "";
                if (shareServer && client.getCurrentServerEntry() != null) {
                    serverLabel = client.getCurrentServerEntry().name;
                }
                AetherSocialClient.updatePresence(serverLabel, shareServer);
            }

            boolean sprintEnabled = ModuleManager.isEnabled("toggle_sprint");
            boolean movingForward = client.options.forwardKey.isPressed();
            if (sprintEnabled && movingForward && !client.player.isSneaking()
                    && !client.player.isUsingItem() && client.player.getHungerManager().getFoodLevel() > 6) {
                client.player.setSprinting(true);
            }

            boolean fullbrightEnabled = ModuleManager.isEnabled("fullbright");
            if (fullbrightEnabled) {
                if (previousGamma == null) {
                    previousGamma = client.options.getGamma().getValue();
                    AetherConfig.setDouble("fullbright.previousGamma", previousGamma);
                    AetherConfig.setBoolean("fullbright.restoreOnStart", true);
                }
                if (Double.compare(client.options.getGamma().getValue(), 16.0) != 0) {
                    client.options.getGamma().setValue(16.0);
                }
            } else {
                restoreGamma(client);
            }

            if (ModuleManager.isEnabled("item_physics")) {
                applyItemPhysics(client);
            } else {
                BOUNCING_ITEMS.clear();
            }

            boolean zoomActive = ModuleManager.isEnabled("zoom") && zoomKey.isPressed()
                    && client.currentScreen == null;
            if (zoomActive) {
                if (!zooming) {
                    previousFov = client.options.getFov().getValue();
                    AetherConfig.setInt("zoom.previousFov", previousFov);
                    AetherConfig.setBoolean("zoom.restoreOnStart", true);
                    zooming = true;
                }
                if (client.options.getFov().getValue() != Math.min(previousFov, 30)) {
                    client.options.getFov().setValue(Math.min(previousFov, 30));
                }
            } else {
                restoreZoom(client);
            }
        });
    }

    private static void restoreZoom(net.minecraft.client.MinecraftClient client) {
        if (zooming && client.options != null) {
            client.options.getFov().setValue(previousFov);
            AetherConfig.setBoolean("zoom.restoreOnStart", false);
            zooming = false;
        }
        restoreGamma(client);
    }

    private static void restoreGamma(net.minecraft.client.MinecraftClient client) {
        if (previousGamma != null && client.options != null) {
            client.options.getGamma().setValue(previousGamma);
            AetherConfig.setBoolean("fullbright.restoreOnStart", false);
            previousGamma = null;
        }
    }

    private static void applyItemPhysics(net.minecraft.client.MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        Box area = client.player.getBoundingBox().expand(32.0);
        Set<UUID> activeItems = new HashSet<>();
        for (ItemEntity item : client.world.getEntitiesByClass(ItemEntity.class, area, entity -> true)) {
            UUID id = item.getUuid();
            activeItems.add(id);
            Vec3d velocity = item.getVelocity();
            if (item.isOnGround()) {
                if (!BOUNCING_ITEMS.contains(id) && velocity.y <= 0.02) {
                    item.setVelocity(velocity.x * 0.82, 0.16, velocity.z * 0.82);
                    BOUNCING_ITEMS.add(id);
                } else {
                    item.setVelocity(velocity.x * 0.82, velocity.y, velocity.z * 0.82);
                }
            } else {
                BOUNCING_ITEMS.remove(id);
            }
        }
        BOUNCING_ITEMS.retainAll(activeItems);
    }
}
