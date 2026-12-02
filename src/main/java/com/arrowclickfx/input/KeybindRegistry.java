package com.arrowclickfx.input;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.hud.ToastManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Inline keybind registry: actionId -> GLFW key/mouse code.
 * Persist to config/arrowclickfx/binds.json
 */
public final class KeybindRegistry {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("arrowclickfx").resolve("binds.json");

    private static final Map<String, Integer> binds = new HashMap<>();
    private static final Map<String, Boolean> wasDown = new HashMap<>();

    public static String listeningId = null;

    private KeybindRegistry() {}

    public static void load() {
        binds.clear();
        try {
            if (!Files.exists(PATH)) return;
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
            System.err.println("[ArrowClickFX] binds save failed: " + e.getMessage());
        }
    }

    public static int get(String id) {
        return binds.getOrDefault(id, GLFW.GLFW_KEY_UNKNOWN);
    }

    public static void set(String id, int code) {
        if (code == GLFW.GLFW_KEY_UNKNOWN || code == GLFW.GLFW_KEY_ESCAPE) {
            binds.remove(id);
        } else {
            binds.put(id, code);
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
        if (k >= GLFW.GLFW_MOUSE_BUTTON_1 && k <= GLFW.GLFW_MOUSE_BUTTON_8) {
            return "M" + (k - GLFW.GLFW_MOUSE_BUTTON_1 + 1);
        }
        String name = GLFW.glfwGetKeyName(k, 0);
        if (name != null && !name.isEmpty()) return name.toUpperCase();
        return switch (k) {
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> "SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL -> "CTRL";
            case GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT -> "ALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_DELETE -> "DEL";
            default -> "K" + k;
        };
    }

    public static String conflictFor(String id) {
        int key = get(id);
        if (key == GLFW.GLFW_KEY_UNKNOWN) return null;
        for (Map.Entry<String, Integer> entry : binds.entrySet()) {
            if (!entry.getKey().equals(id) && entry.getValue() == key) return entry.getKey();
        }
        return null;
    }

    public static void startListening(String id) {
        listeningId = id;
    }

    public static boolean isListening() {
        return listeningId != null;
    }

    public static boolean onKeyPressed(int keyCode) {
        if (listeningId == null) return false;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
            clear(listeningId);
            ToastManager.push("Bind", "cleared");
        } else {
            String assignedId = listeningId;
            set(assignedId, keyCode);
            String conflict = conflictFor(assignedId);
            if (conflict == null) ToastManager.push("Bind", label(assignedId));
            else ToastManager.push("Конфликт клавиш", assignedId + " / " + conflict);
        }
        listeningId = null;
        return true;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) return;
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
            if (down && !was) fire(id, client);
            wasDown.put(id, down);
        }
    }

    private static void fire(String id, MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        switch (id) {
            case "toggle_mod" -> { cfg.enabled = !cfg.enabled; ToastManager.push("Mod", cfg.enabled ? "ON" : "OFF"); }
            case "toggle_visuals" -> { cfg.showVisuals = !cfg.showVisuals; ToastManager.push("Visuals", cfg.showVisuals ? "ON" : "OFF"); }
            case "toggle_swarm" -> { cfg.swarmEnabled = !cfg.swarmEnabled; ToastManager.push("Swarm", cfg.swarmEnabled ? "ON" : "OFF"); }
            case "toggle_combat" -> { cfg.combatEnabled = !cfg.combatEnabled; ToastManager.push("Combat", cfg.combatEnabled ? "ON" : "OFF"); }
            case "toggle_particles" -> { cfg.particlesEnabled = !cfg.particlesEnabled; ToastManager.push("Particles", cfg.particlesEnabled ? "ON" : "OFF"); }
            case "next_theme" -> {
                if (cfg.masterTheme != null) {
                    cfg.masterTheme = cfg.masterTheme.next();
                    cfg.applyMasterTheme();
                    ToastManager.push("Theme", cfg.masterTheme.label);
                }
            }
            case "next_click_style" -> {
                if (cfg.clickAnimStyle != null) {
                    cfg.clickAnimStyle = cfg.clickAnimStyle.next();
                    ToastManager.push("Click FX", cfg.clickAnimStyle.label);
                }
            }
            case "cinematic" -> { cfg.cinematicMode = !cfg.cinematicMode; ToastManager.push("Cinematic", cfg.cinematicMode ? "ON" : "OFF"); }
            case "radar_pulse" -> com.arrowclickfx.combat.HostileMobScanner.triggerPulse();
            case "echo_replay" -> com.arrowclickfx.swarm.EchoGhostReplay.triggerReplay(client);
            case "singularity_visual" -> {
                cfg.singularityVisualEnabled = !cfg.singularityVisualEnabled;
                ToastManager.push("Gravity FX", cfg.singularityVisualEnabled ? "ON" : "OFF");
            }
            case "swarm_lift" -> com.arrowclickfx.swarm.SwarmLiftAssist.activate(client);
            default -> {}
        }
        cfg.save();
    }
}
