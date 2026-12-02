package com.arrowclickfx.config;

import com.arrowclickfx.anim.ClickAnimationStyle;
import com.arrowclickfx.anim.MasterThemePreset;
import com.arrowclickfx.anim.UiAnimationPreset;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.hud.ToastManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

/** Portable, user-owned theme snapshot stored as a shareable JSON file. */
public final class ThemePresetManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("arrowclickfx").resolve("themes").resolve("shared-theme.json");

    private ThemePresetManager() {}

    private static final class Snapshot {
        int accentColor;
        float uiOpacity;
        float uiRoundness;
        float uiAnimSpeed;
        boolean uiBoldLabels;
        MasterThemePreset masterTheme;
        ClickAnimationStyle clickAnimStyle;
        UiAnimationPreset uiAnimPreset;
    }

    public static void exportCurrent() {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        Snapshot snapshot = new Snapshot();
        snapshot.accentColor = cfg.accentColor;
        snapshot.uiOpacity = cfg.uiOpacity;
        snapshot.uiRoundness = cfg.uiRoundness;
        snapshot.uiAnimSpeed = cfg.uiAnimSpeed;
        snapshot.uiBoldLabels = cfg.uiBoldLabels;
        snapshot.masterTheme = cfg.masterTheme;
        snapshot.clickAnimStyle = cfg.clickAnimStyle;
        snapshot.uiAnimPreset = cfg.uiAnimPreset;

        Path temp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(temp, GSON.toJson(snapshot));
            try {
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            ToastManager.push("Тема", "Экспортирована в themes/shared-theme.json");
        } catch (IOException error) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
            ToastManager.push("Тема", "Не удалось экспортировать");
        }
    }

    public static void importSaved() {
        if (!Files.isRegularFile(FILE)) {
            ToastManager.push("Тема", "Файл shared-theme.json не найден");
            return;
        }
        try {
            Snapshot snapshot = GSON.fromJson(Files.readString(FILE), Snapshot.class);
            if (snapshot == null) throw new IOException("Empty theme file");
            ModConfig cfg = ArrowClickFXClient.CONFIG;
            cfg.accentColor = snapshot.accentColor;
            cfg.uiOpacity = Math.max(0.25f, Math.min(1f, snapshot.uiOpacity));
            cfg.uiRoundness = Math.max(0f, Math.min(20f, snapshot.uiRoundness));
            cfg.uiAnimSpeed = Math.max(0.25f, Math.min(3f, snapshot.uiAnimSpeed));
            cfg.uiBoldLabels = snapshot.uiBoldLabels;
            if (snapshot.masterTheme != null) cfg.masterTheme = snapshot.masterTheme;
            if (snapshot.clickAnimStyle != null) cfg.clickAnimStyle = snapshot.clickAnimStyle;
            if (snapshot.uiAnimPreset != null) cfg.uiAnimPreset = snapshot.uiAnimPreset;
            cfg.save();
            ToastManager.push("Тема", "Импортирована");
        } catch (Exception error) {
            ToastManager.push("Тема", "Файл темы повреждён");
        }
    }

    public static String filePath() {
        return FILE.toString();
    }
}
