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

    // ========== GENERAL ==========
    public boolean enabled = true;
    public boolean onlySingleplayer = true;
    public boolean showVisuals = true;
    public boolean enableAutomation = false;
    public boolean showHudInfo = true;

    // ========== VISUAL ==========
    public String preset = "CHAOTIC"; // CHAOTIC, CLEAN, NEON, RAINBOW, MINIMAL, CYBER
    public float arrowSize = 1.15f;
    public float arrowLifetime = 1.8f;
    public float fadeSpeed = 1.1f;
    public int maxArrows = 180;
    public boolean randomRotation = true;
    public boolean enableGlow = true;
    public boolean enableRipple = true;
    public boolean enableTrail = true;
    public float trailOpacity = 0.75f;
    public float glowStrength = 0.55f;
    public int arrowStyle = 1; // 0 = simple, 1 = classic pointer, 2 = bold

    // Colors (ARGB)
    public int leftClickColor  = 0xFFFFF06E;
    public int rightClickColor = 0xFF6EFF9A;
    public int attackColor     = 0xFFFF5C5C;
    public int placeColor      = 0xFF5CB8FF;
    public int breakColor      = 0xFFFF9A5C;

    // ========== AUTOMATION ==========
    public float actionRange = 4.5f;
    public int actionDelayMs = 140;
    public boolean autoAttack = true;
    public boolean autoBreak = false;
    public boolean autoPlace = false;
    public boolean prioritizeMobs = true;
    public boolean attackPlayers = false;
    public int maxActivePoints = 10;
    public float pointLifetimeSec = 45.0f;
    public boolean showPointMarkers = true;
    public boolean smartTargeting = true;

    // ========== PERFORMANCE ==========
    public boolean reduceParticlesWhenLowFps = true;
    public int lowFpsThreshold = 45;
    public boolean useObjectPooling = true;

    public static ModConfig load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                ModConfig cfg = GSON.fromJson(reader, ModConfig.class);
                if (cfg != null) return cfg;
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
            case "CLEAN"   -> preset = "NEON";
            case "NEON"    -> preset = "RAINBOW";
            case "RAINBOW" -> preset = "MINIMAL";
            case "MINIMAL" -> preset = "CYBER";
            default        -> preset = "CHAOTIC";
        }
    }

    public String getPresetDisplayName() {
        return switch (preset) {
            case "CHAOTIC" -> "Chaotic";
            case "CLEAN"   -> "Clean";
            case "NEON"    -> "Neon";
            case "RAINBOW" -> "Rainbow";
            case "MINIMAL" -> "Minimal";
            case "CYBER"   -> "Cyber";
            default        -> preset;
        };
    }
}
