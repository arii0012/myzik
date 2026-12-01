package com.arrowclickfx.fx;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;

/**
 * Tracks click combo and CPS. Zero allocation in hot path.
 */
public final class ComboSystem {

    private static final int HISTORY = 32;
    private static final long[] clickTimes = new long[HISTORY];
    private static int head = 0;
    private static int count = 0;

    private static int combo = 0;
    private static long lastClickMs = 0;
    private static float currentCps = 0f;
    private static float overdrive = 0f; // 0..1

    private ComboSystem() {}

    public static void onClick() {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.enableCombo) return;

        long now = System.currentTimeMillis();

        // Ring buffer for CPS
        clickTimes[head] = now;
        head = (head + 1) % HISTORY;
        if (count < HISTORY) count++;

        // Combo
        if (now - lastClickMs <= cfg.comboTimeoutMs) {
            combo++;
        } else {
            combo = 1;
        }
        lastClickMs = now;

        // CPS calculation (last 1000ms)
        int valid = 0;
        for (int i = 0; i < count; i++) {
            if (now - clickTimes[i] <= 1000L) valid++;
        }
        currentCps = valid;

        // Overdrive factor
        if (cfg.overdriveEnabled && currentCps >= cfg.overdriveThreshold) {
            overdrive = Math.min(1f, (currentCps - cfg.overdriveThreshold) / 12f);
        } else {
            overdrive = Math.max(0f, overdrive - 0.04f);
        }
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        if (now - lastClickMs > ArrowClickFXClient.CONFIG.comboTimeoutMs) {
            combo = 0;
        }
        // Decay overdrive slowly
        if (overdrive > 0f && currentCps < ArrowClickFXClient.CONFIG.overdriveThreshold) {
            overdrive = Math.max(0f, overdrive - 0.02f);
        }
    }

    public static int getCombo() { return combo; }
    public static float getCps() { return currentCps; }
    public static float getOverdrive() { return overdrive; }

    public static boolean isOverdrive() {
        return overdrive > 0.15f;
    }

    /** Returns color multiplier based on combo/overdrive (ARGB) */
    public static int modulateColor(int baseColor) {
        if (overdrive < 0.05f && combo < 4) return baseColor;

        int a = (baseColor >> 24) & 0xFF;
        int r = (baseColor >> 16) & 0xFF;
        int g = (baseColor >> 8) & 0xFF;
        int b = baseColor & 0xFF;

        // Shift toward aggressive red/orange
        float t = Math.min(1f, overdrive + combo * 0.03f);
        r = (int) (r + (255 - r) * t * 0.7f);
        g = (int) (g * (1f - t * 0.45f));
        b = (int) (b * (1f - t * 0.55f));

        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
