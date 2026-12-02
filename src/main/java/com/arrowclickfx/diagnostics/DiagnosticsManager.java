package com.arrowclickfx.diagnostics;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.hud.ToastManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Local, opt-in diagnostics. Does not upload or transmit any data. */
public final class DiagnosticsManager {
    private static final Path LOG = FabricLoader.getInstance().getConfigDir()
            .resolve("arrowclickfx").resolve("diagnostics.log");

    private DiagnosticsManager() {}

    public static void record(String level, String message) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg != null && !cfg.diagnosticsEnabled) return;
        try {
            Files.createDirectories(LOG.getParent());
            String line = Instant.now() + " [" + sanitize(level) + "] " + sanitize(message)
                    + System.lineSeparator();
            Files.writeString(LOG, line, java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException error) {
            System.err.println("[ArrowClickFX] Diagnostics write failed: " + error.getMessage());
        }
    }

    public static void runConfigCheck() {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg == null) {
            ToastManager.push("Диагностика", "Конфигурация не загружена");
            return;
        }
        List<String> issues = new ArrayList<>();
        if (cfg.swarmCount < 1 || cfg.swarmCount > 48) issues.add("swarmCount вне диапазона");
        if (cfg.autoSaveIntervalSeconds < 5 || cfg.autoSaveIntervalSeconds > 600) issues.add("интервал сохранения");
        if (cfg.swarmFormation == null) issues.add("не задана форма роя");
        if (cfg.profileSlot < 0 || cfg.profileSlot > 2) issues.add("неверный слот профиля");

        record(issues.isEmpty() ? "INFO" : "WARN",
                "Config check: " + (issues.isEmpty() ? "OK" : String.join(", ", issues)));
        ToastManager.push("Диагностика", issues.isEmpty()
                ? "Проверка настроек: OK" : "Найдено проблем: " + issues.size());
    }

    public static String logPath() {
        return LOG.toString();
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
    }
}
