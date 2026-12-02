package com.arrowclickfx.input;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Inline keybind system: each logical action id -> GLFW key code.
 * Listening mode for rebinding from the button GUI.
 */
public final class KeybindManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("arrowclickfx_keybinds.json");

    private static final Map<String, Integer> binds = new HashMap<>();
    private static final Map<String, Boolean> wasDown = new HashMap<>();

    /** When non-null, next key press assigns to this action id */
    public static String listeningId = null;
    public static long listeningSince = 0;

    private KeybindManager() {}

    public static void load() {
        binds.clear();
        if (!Files.exists(PATH)) return;
        try {
            String json = Files.readString(PATH);
            Map<String, Double> raw = GSON.fromJson(json, new TypeToken<Map<String, Double>>(){}.getType());
            if (raw != null) {
                for (Map.Entry<String, Double> e : raw.entrySet()) {
                    binds.put(e.getKey(), e.getValue().intValue());
                }
            }
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(binds));
        } catch (Exception e) {
            System.err.println("[ArrowClickFX] keybind save failed: " + e.getMessage());
        }
    }

    public static int get(String id) {
        return binds.getOrDefault(id, GLFW.GLFW_KEY_UNKNOWN);
    }

    public static void set(String id, int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            binds.remove(id);
        } else {
            binds.put(id, keyCode);
        }
        save();
    }

    public static void clear(String id) {
        binds.remove(id);
        save();
    }

    public static String label(String id) {
        int k = get(id);
        if (k == GLFW.GLFW_KEY_UNKNOWN) return "NONE";
        String name = GLFW.glfwGetKeyName(k, 0);
        if (name != null && !name.isEmpty()) return name.toUpperCase();
        return switch (k) {
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> "SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL -> "CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT -> "ALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "M1";
            case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "M2";
            case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "M3";
            default -> "K" + k;
        };
    }

    public static void startListening(String id) {
        listeningId = id;
        listeningSince = System.currentTimeMillis();
    }

    public static boolean isListening() {
        return listeningId != null;
    }

    /** Call from screen keyPressed */
    public static boolean onKeyPressed(int keyCode) {
        if (listeningId == null) return false;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
            clear(listeningId);
        } else {
            set(listeningId, keyCode);
        }
        listeningId = null;
        return true;
    }

    /**
     * Poll bound keys each client tick. Invokes actions by id.
     */
    public static void tick(MinecraftClient client) {
        if (client.player == null) return;
        if (client.currentScreen != null) return; // don't fire while in any GUI
        long window = client.getWindow().getHandle();

        for (Map.Entry<String, Integer> e : binds.entrySet()) {
            String id = e.getKey();
            int key = e.getValue();
            if (key == GLFW.GLFW_KEY_UNKNOWN) continue;

            boolean down;
            if (key >= GLFW.GLFW_MOUSE_BUTTON_1 && key <= GLFW.GLFW_MOUSE_BUTTON_8) {
                down = GLFW.glfwGetMouseButton(window, key) == GLFW.GLFW_PRESS;
            } else {
                down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
            }

            boolean was = wasDown.getOrDefault(id, false);
            if (down && !was) {
                fire(id, client);
            }
            wasDown.put(id, down);
        }
    }

    private static void fire(String id, MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        switch (id) {
            case "toggle_mod" -> { cfg.enabled = !cfg.enabled; notify(client, "Mod", cfg.enabled); }
            case "toggle_visuals" -> { cfg.showVisuals = !cfg.showVisuals; notify(client, "Visuals", cfg.showVisuals); }
            case "toggle_swarm" -> { cfg.swarmEnabled = !cfg.swarmEnabled; notify(client, "Swarm", cfg.swarmEnabled); }
            case "toggle_combat" -> { cfg.combatEnabled = !cfg.combatEnabled; notify(client, "Combat", cfg.combatEnabled); }
            case "toggle_particles" -> { cfg.particlesEnabled = !cfg.particlesEnabled; notify(client, "Particles", cfg.particlesEnabled); }
            case "next_click_style" -> {
                if (cfg.clickAnimStyle != null) cfg.clickAnimStyle = cfg.clickAnimStyle.next();
                notify(client, "Click FX", cfg.clickAnimStyle != null ? cfg.clickAnimStyle.label : "?");
            }
            case "next_theme" -> {
                if (cfg.masterTheme != null) {
                    cfg.masterTheme = cfg.masterTheme.next();
                    cfg.applyMasterTheme();
                }
                notify(client, "Theme", cfg.masterTheme != null ? cfg.masterTheme.label : "?");
            }
            case "radar_pulse" -> com.arrowclickfx.combat.HostileMobScanner.triggerPulse();
            case "swarm_remote" -> {
                if (cfg.swarmEnabled) com.arrowclickfx.swarm.CursorSwarmManager.toggleRemote(client);
            }
            case "cinematic" -> { cfg.cinematicMode = !cfg.cinematicMode; notify(client, "Cinematic", cfg.cinematicMode); }
            default -> {}
        }
        cfg.save();
    }

    private static void notify(MinecraftClient client, String name, boolean on) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§e[ACFX] §f" + name + ": " + (on ? "§aON" : "§cOFF")), true);
        }
    }

    private static void notify(MinecraftClient client, String name, String value) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal("§e[ACFX] §f" + name + ": §b" + value), true);
        }
    }
}
