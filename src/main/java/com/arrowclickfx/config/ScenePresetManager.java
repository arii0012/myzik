package com.arrowclickfx.config;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.hud.ToastManager;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.swarm.SwarmVisualStyle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

/** Portable snapshots for the visual scene: palette, swarm look and particle mood. */
public final class ScenePresetManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir()
            .resolve("arrowclickfx").resolve("scenes");

    private ScenePresetManager() {}

    private static final class Scene {
        int accentColor;
        boolean showVisuals, particlesEnabled, enableGlow, enableTrail, enableRipple, enableGhostEcho, enableCombo;
        boolean environmentalResonance, cinematicMode;
        float glowStrength, trailLength, arrowSize, cinematicBarScale;
        int maxArrows, swarmAscensionTier;
        CustomParticleEngine.Shape particleShape;
        CustomParticleEngine.Physics particlePhysics;
        CustomParticleEngine.Amount particleAmount;
        CustomParticleEngine.ColorMode particleColorMode;
        SwarmVisualStyle swarmVisualStyle;
    }

    private static Path file(int slot) {
        return DIR.resolve("scene_" + (Math.floorMod(slot, 3) + 1) + ".json");
    }

    public static boolean exists(int slot) {
        return Files.isRegularFile(file(slot));
    }

    public static boolean save(int slot) {
        ModConfig c = ArrowClickFXClient.CONFIG;
        Scene s = new Scene();
        s.accentColor = c.accentColor;
        s.showVisuals = c.showVisuals;
        s.particlesEnabled = c.particlesEnabled;
        s.enableGlow = c.enableGlow;
        s.enableTrail = c.enableTrail;
        s.enableRipple = c.enableRipple;
        s.enableGhostEcho = c.enableGhostEcho;
        s.enableCombo = c.enableCombo;
        s.environmentalResonance = c.environmentalResonance;
        s.cinematicMode = c.cinematicMode;
        s.glowStrength = c.glowStrength;
        s.trailLength = c.trailLength;
        s.arrowSize = c.arrowSize;
        s.cinematicBarScale = c.cinematicBarScale;
        s.maxArrows = c.maxArrows;
        s.swarmAscensionTier = c.swarmAscensionTier;
        s.particleShape = c.particleShape;
        s.particlePhysics = c.particlePhysics;
        s.particleAmount = c.particleAmount;
        s.particleColorMode = c.particleColorMode;
        s.swarmVisualStyle = c.swarmVisualStyle;
        Path target = file(slot);
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(DIR);
            Files.writeString(temp, GSON.toJson(s));
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            ToastManager.push("Сцена", "Пресет " + (Math.floorMod(slot, 3) + 1) + " сохранён");
            return true;
        } catch (IOException error) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
            ToastManager.push("Сцена", "Не удалось сохранить пресет");
            return false;
        }
    }

    public static boolean load(int slot) {
        Path source = file(slot);
        if (!Files.isRegularFile(source)) {
            ToastManager.push("Сцена", "Этот слот пока пуст");
            return false;
        }
        try {
            Scene s = GSON.fromJson(Files.readString(source), Scene.class);
            if (s == null) throw new IOException("Empty scene");
            ModConfig c = ArrowClickFXClient.CONFIG;
            c.accentColor = s.accentColor;
            c.showVisuals = s.showVisuals;
            c.particlesEnabled = s.particlesEnabled;
            c.enableGlow = s.enableGlow;
            c.enableTrail = s.enableTrail;
            c.enableRipple = s.enableRipple;
            c.enableGhostEcho = s.enableGhostEcho;
            c.enableCombo = s.enableCombo;
            c.environmentalResonance = s.environmentalResonance;
            c.cinematicMode = s.cinematicMode;
            c.glowStrength = clamp(s.glowStrength, 0.1f, 2.5f, 1f);
            c.trailLength = clamp(s.trailLength, 0.1f, 2f, 0.7f);
            c.arrowSize = clamp(s.arrowSize, 0.3f, 2.5f, 1f);
            c.cinematicBarScale = clamp(s.cinematicBarScale, 0.5f, 1.8f, 1f);
            c.maxArrows = Math.max(20, Math.min(200, s.maxArrows));
            c.swarmAscensionTier = Math.max(1, Math.min(5, s.swarmAscensionTier));
            if (s.particleShape != null) c.particleShape = s.particleShape;
            if (s.particlePhysics != null) c.particlePhysics = s.particlePhysics;
            if (s.particleAmount != null) c.particleAmount = s.particleAmount;
            if (s.particleColorMode != null) c.particleColorMode = s.particleColorMode;
            if (s.swarmVisualStyle != null) c.swarmVisualStyle = s.swarmVisualStyle;
            c.save();
            ToastManager.push("Сцена", "Пресет " + (Math.floorMod(slot, 3) + 1) + " загружен");
            return true;
        } catch (Exception error) {
            ToastManager.push("Сцена", "Файл пресета повреждён");
            return false;
        }
    }

    private static float clamp(float value, float min, float max, float fallback) {
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
    }
}
