package com.arrowclickfx.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "arrowclickfx.json");

    // === General ===
    public boolean enabled = true;
    public boolean onlySingleplayer = true;
    public boolean showVisuals = true;
    public boolean enableAutomation = false;

    // === Visual ===
    public String preset = "CHAOTIC"; // CHAOTIC, CLEAN, NEON, RAINBOW, MINIMAL
    public float arrowSize = 1.0f;
    public float arrowLifetime = 1.5f; // seconds
    public float fadeSpeed = 1.0f;
    public int maxArrows = 120;
    public boolean randomRotation = true;
    public boolean leftClickYellow = true;
    public boolean rightClickGreen = true;
    public float trailOpacity = 0.7f;

    // === Automation ===
    public float actionRange = 4.5f;
    public int actionDelayMs = 150;
    public boolean autoAttack = true;
    public boolean autoBreak = false;
    public boolean autoPlace = false;
    public boolean prioritizeMobs = true;
    public int maxActivePoints = 8;

    // === Colors (ARGB) ===
    public int leftClickColor = 0xFFFFFF55;   // Yellow-ish
    public int rightClickColor = 0xFF55FF55;  // Green
    public int attackColor = 0xFFFF5555;      // Red
    public int placeColor = 0xFF55AAFF;       // Blue

    public static ModConfig load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                return GSON.fromJson(reader, ModConfig.class);
            } catch (Exception e) {
                System.err.println("[ArrowClickFX] Failed to load config: " + e.getMessage());
            }
        }
        ModConfig config = new ModConfig();
        config.save();
        return config;
    }

    public void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            System.err.println("[ArrowClickFX] Failed to save config: " + e.getMessage());
        }
    }

    public void nextPreset() {
        switch (preset) {
            case "CHAOTIC" -> preset = "CLEAN";
            case "CLEAN" -> preset = "NEON";
            case "NEON" -> preset = "RAINBOW";
            case "RAINBOW" -> preset = "MINIMAL";
            default -> preset = "CHAOTIC";
        }
    }
}
