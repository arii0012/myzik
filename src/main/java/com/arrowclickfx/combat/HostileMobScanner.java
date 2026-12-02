package com.arrowclickfx.combat;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Scans for hostiles / players in radius and ranks them by priority mode.
 * Zero allocation in steady state via reused list.
 */
public final class HostileMobScanner {

    public enum PriorityMode {
        NEAREST("Nearest"),
        LOWEST_HP("Lowest HP"),
        MOST_DANGEROUS("Most Dangerous"),
        IN_CROSSHAIR("In Crosshair");

        public final String label;
        PriorityMode(String label) { this.label = label; }
        public PriorityMode next() {
            PriorityMode[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    private static final List<LivingEntity> buffer = new ArrayList<>(32);
    private static final List<LivingEntity> results = new ArrayList<>(32);

    private static long lastPulseMs = 0;
    private static float pulseRadius = 0f;
    private static boolean pulseActive = false;

    private HostileMobScanner() {}

    public static List<LivingEntity> getLastResults() {
        return results;
    }

    public static boolean isPulseActive() { return pulseActive; }
    public static float getPulseRadius() { return pulseRadius; }

    public static void triggerPulse() {
        pulseActive = true;
        pulseRadius = 0.5f;
        lastPulseMs = System.currentTimeMillis();
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatEnabled || client.player == null || client.world == null) {
            results.clear();
            return;
        }

        // Auto pulse
        long now = System.currentTimeMillis();
        if (cfg.combatAutoPulse && now - lastPulseMs > cfg.combatPulseIntervalMs) {
            triggerPulse();
        }

        if (pulseActive) {
            pulseRadius += 0.85f;
            if (pulseRadius > cfg.combatScanRadius) {
                pulseActive = false;
            }
        }

        scan(client);
    }

    private static void scan(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        PlayerEntity player = client.player;
        float radius = cfg.combatScanRadius;

        buffer.clear();
        results.clear();

        Box box = player.getBoundingBox().expand(radius);
        List<LivingEntity> found = client.world.getEntitiesByClass(
                LivingEntity.class, box,
                e -> e != player && e.isAlive() && isValidTarget(e, cfg)
        );

        buffer.addAll(found);

        // Sort by priority
        Comparator<LivingEntity> cmp = switch (cfg.combatPriority) {
            case NEAREST -> Comparator.comparingDouble(e -> e.squaredDistanceTo(player));
            case LOWEST_HP -> Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth());
            case MOST_DANGEROUS -> Comparator.comparingInt(HostileMobScanner::dangerScore).reversed();
            case IN_CROSSHAIR -> Comparator.comparingDouble(e -> crosshairScore(client, e));
        };
        buffer.sort(cmp);

        int limit = Math.min(buffer.size(), 16);
        for (int i = 0; i < limit; i++) {
            results.add(buffer.get(i));
        }
    }

    private static boolean isValidTarget(LivingEntity e, ModConfig cfg) {
        if (e instanceof PlayerEntity) {
            if (!cfg.combatScanPlayers) return false;
            // basic teammate skip: same team name if present
            PlayerEntity p = (PlayerEntity) e;
            MinecraftClient c = MinecraftClient.getInstance();
            if (c.player != null && c.player.isTeammate(p) && cfg.combatIgnoreTeammates) return false;
            return true;
        }
        if (e instanceof HostileEntity) {
            return cfg.combatScanHostiles;
        }
        // Boss-like: high max HP
        if (cfg.combatScanBosses && e.getMaxHealth() >= 80f) return true;
        return false;
    }

    private static int dangerScore(LivingEntity e) {
        int score = 0;
        if (e instanceof PlayerEntity) score += 100;
        String name = e.getType().getTranslationKey();
        if (name.contains("creeper")) score += 80;
        if (name.contains("ender")) score += 70;
        if (name.contains("wither")) score += 90;
        if (name.contains("phantom")) score += 40;
        score += (int) (e.getMaxHealth() / 2);
        return score;
    }

    private static double crosshairScore(MinecraftClient client, LivingEntity e) {
        HitResult hr = client.crosshairTarget;
        if (hr instanceof EntityHitResult ehr && ehr.getEntity() == e) return -1.0;
        // angle-based fallback
        Vec3d look = client.player.getRotationVec(1f);
        Vec3d to = new net.minecraft.util.math.Vec3d(e.getX(), e.getY(), e.getZ()).add(0, e.getHeight() * 0.5, 0).subtract(client.player.getEyePos()).normalize();
        return -look.dotProduct(to); // higher dot = better = lower sort key
    }

    public static LivingEntity getPrimaryTarget() {
        return results.isEmpty() ? null : results.get(0);
    }
}
