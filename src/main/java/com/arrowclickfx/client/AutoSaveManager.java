package com.arrowclickfx.client;

import com.arrowclickfx.action.ActionManager;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.config.WorldProfileManager;
import net.minecraft.client.MinecraftClient;

/**
 * Periodic client-side persistence for mod settings and saved action points.
 * Runs on the client thread and never writes files every tick.
 */
public final class AutoSaveManager {
    private static final int TICKS_PER_SECOND = 20;
    private static int ticksSinceSave;
    private static boolean wasInWorld;
    private static boolean pointsLoaded;

    private AutoSaveManager() {}

    public static void tick(MinecraftClient client) {
        boolean inWorld = client.player != null && client.world != null;
        WorldProfileManager.tick(client, ArrowClickFXClient.CONFIG);

        if (wasInWorld && !inWorld) {
            ModConfig config = ArrowClickFXClient.CONFIG;
            if (config == null || config.autoSaveOnWorldExit) saveNow();
            pointsLoaded = false;
            ticksSinceSave = 0;
        }
        wasInWorld = inWorld;

        if (!inWorld) return;

        if (!pointsLoaded) {
            ActionManager.reloadPoints();
            pointsLoaded = true;
        }

        ModConfig config = ArrowClickFXClient.CONFIG;
        if (config == null || !Boolean.TRUE.equals(config.autoSaveEnabled)) return;

        int seconds = Math.max(5, Math.min(600, config.autoSaveIntervalSeconds));
        int intervalTicks = seconds * TICKS_PER_SECOND;
        if (++ticksSinceSave >= intervalTicks) {
            saveNow();
            ticksSinceSave = 0;
        }
    }

    /** Manual save: persist all user data regardless of periodic auto-save toggles. */
    public static void saveEverythingNow() {
        ModConfig config = ArrowClickFXClient.CONFIG;
        if (config == null) return;
        config.save();
        WorldProfileManager.saveCurrent(config);
        if (config.persistPoints) ActionManager.savePoints();
        ticksSinceSave = 0;
    }

    public static void saveNow() {
        ModConfig config = ArrowClickFXClient.CONFIG;
        if (config == null) return;

        if (config.autoSaveSettings) config.save();
        WorldProfileManager.saveCurrent(config);
        if (config.autoSaveActionPoints) ActionManager.savePoints();
    }
}
