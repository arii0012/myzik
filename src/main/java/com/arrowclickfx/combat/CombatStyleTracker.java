package com.arrowclickfx.combat;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

/**
 * DMC-style rank tracker: D C B A S SS SSS
 */
public final class CombatStyleTracker {

    public enum Rank {
        D(0, "D", 0xFF888888),
        C(1, "C", 0xFF66CCFF),
        B(2, "B", 0xFF55FF99),
        A(3, "A", 0xFFFFFF55),
        S(4, "S", 0xFFFFAA00),
        SS(5, "SS", 0xFFFF4466),
        SSS(6, "SSS", 0xFFFFFFFF);

        public final int level;
        public final String label;
        public final int color;
        Rank(int level, String label, int color) {
            this.level = level;
            this.label = label;
            this.color = color;
        }
    }

    private static float stylePoints = 0f;
    private static Rank rank = Rank.D;
    private static long lastGainMs = 0;
    private static long lastDamageTakenMs = 0;
    private static int killStreak = 0;
    private static long streakAuraUntil = 0;
    private static String streakBanner = null;
    private static long bannerUntil = 0;

    // Hitstop
    private static long hitstopUntil = 0;

    private CombatStyleTracker() {}

    public static Rank getRank() { return rank; }
    public static float getStylePoints() { return stylePoints; }
    public static int getKillStreak() { return killStreak; }
    public static boolean isStreakAuraActive() { return System.currentTimeMillis() < streakAuraUntil; }
    public static String getBanner() {
        return System.currentTimeMillis() < bannerUntil ? streakBanner : null;
    }
    public static boolean isHitstopActive() { return System.currentTimeMillis() < hitstopUntil; }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatEnabled || !cfg.combatStyleRank) return;

        long now = System.currentTimeMillis();
        // Decay
        if (now - lastGainMs > 1800) {
            stylePoints = Math.max(0f, stylePoints - 0.08f);
            recalcRank();
        }

        // Player took damage → penalize
        if (client.player != null && client.player.hurtTime == 9) {
            stylePoints = Math.max(0f, stylePoints * 0.5f);
            killStreak = 0;
            lastDamageTakenMs = now;
            recalcRank();
        }
    }

    public static void onHit(LivingEntity target, boolean crit) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatStyleRank) return;
        float gain = 1.2f + (crit ? 1.5f : 0f);
        if (SmartKillEngine.isExecuteActive()) gain += 1.0f;
        stylePoints += gain;
        lastGainMs = System.currentTimeMillis();
        recalcRank();
        WorldComboRenderer.onHit(target, crit ? 12f : 6f, crit);
    }

    public static void onKill(LivingEntity dead) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        stylePoints += 4.5f;
        lastGainMs = System.currentTimeMillis();
        killStreak++;
        recalcRank();

        // Streak banners
        if (killStreak == 2) showBanner("DOUBLE KILL");
        else if (killStreak == 3) showBanner("TRIPLE KILL");
        else if (killStreak == 5) showBanner("RAMPAGE");
        else if (killStreak == 10) showBanner("UNSTOPPABLE");
        else if (killStreak >= 15) showBanner("LEGENDARY");

        if (killStreak >= 3) {
            streakAuraUntil = System.currentTimeMillis() + 4000;
        }

        // Hitstop on big moments
        if (cfg.combatHitstop && (killStreak >= 5 || rank.level >= Rank.S.level || dead.getMaxHealth() >= 80f)) {
            hitstopUntil = System.currentTimeMillis() + cfg.combatHitstopMs;
        }
    }

    private static void showBanner(String text) {
        streakBanner = text;
        bannerUntil = System.currentTimeMillis() + 1800;
    }

    private static void recalcRank() {
        if (stylePoints >= 80) rank = Rank.SSS;
        else if (stylePoints >= 55) rank = Rank.SS;
        else if (stylePoints >= 35) rank = Rank.S;
        else if (stylePoints >= 22) rank = Rank.A;
        else if (stylePoints >= 12) rank = Rank.B;
        else if (stylePoints >= 5) rank = Rank.C;
        else rank = Rank.D;
    }

    public static void reset() {
        stylePoints = 0;
        rank = Rank.D;
        killStreak = 0;
        streakBanner = null;
    }
}
