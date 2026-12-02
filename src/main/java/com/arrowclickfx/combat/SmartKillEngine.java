package com.arrowclickfx.combat;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.audio.AudioReactiveEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Execute mode, crit sync hints, chain-kill focus switching.
 * Client-side logic only; does not send packets beyond what player already does.
 */
public final class SmartKillEngine {

    private static LivingEntity executeTarget = null;
    private static long lastKillMs = 0;
    private static int multiKill = 0;
    private static boolean executeActive = false;

    private SmartKillEngine() {}

    public static boolean isExecuteActive() { return executeActive; }
    public static LivingEntity getExecuteTarget() { return executeTarget; }
    public static int getMultiKill() { return multiKill; }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatEnabled || client.player == null) {
            executeActive = false;
            executeTarget = null;
            return;
        }

        PlayerEntity player = client.player;
        LivingEntity primary = HostileMobScanner.getPrimaryTarget();

        // Execute detection
        executeActive = false;
        executeTarget = null;
        if (primary != null && cfg.combatExecuteEnabled) {
            float pct = primary.getHealth() / primary.getMaxHealth();
            if (pct <= cfg.combatExecuteThreshold) {
                executeActive = true;
                executeTarget = primary;
                // Push swarm focus
                if (cfg.swarmEnabled) {
                    CursorSwarmManager.setFocusTarget(primary, 2500);
                }
            }
        }

        // Chain: if previous focus died, jump to next nearby
        if (cfg.combatChainKill && primary != null) {
            // multi-kill decay
            if (System.currentTimeMillis() - lastKillMs > 2500) {
                multiKill = 0;
            }
        }

        // Crit sync hint: when player can crit (falling + cooldown ready)
        // We only expose state; actual swing is still player's
    }

    /** Call when client observes an entity death nearby */
    public static void onEntityKilled(LivingEntity dead) {
        long now = System.currentTimeMillis();
        if (now - lastKillMs < 2200) {
            multiKill++;
        } else {
            multiKill = 1;
        }
        lastKillMs = now;

        CombatStyleTracker.onKill(dead);
        AudioReactiveEngine.bump(0.7f);
        if (ArrowClickFXClient.CONFIG.particleOnKill) {
            CustomParticleEngine.spawnBurst(dead.getX(), dead.getY() + dead.getHeight() * 0.5, dead.getZ(), 24, 0xFFFFAA00);
        }

        // Chain: retarget nearest from scanner
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg.combatChainKill && cfg.swarmEnabled) {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : HostileMobScanner.getLastResults()) {
                if (e == dead || !e.isAlive()) continue;
                double d = e.squaredDistanceTo(dead);
                if (d < 25.0 && d < best) { // 5 blocks
                    best = d;
                    next = e;
                }
            }
            if (next != null) {
                CursorSwarmManager.setFocusTarget(next, 2000);
                executeTarget = next;
            }
        }

        CursorSwarmManager.onEntityKilled(dead);
    }

    /** Whether player attack cooldown is ready enough for a committed hit */
    public static boolean isPlayerCooldownReady(PlayerEntity player) {
        return player.getAttackCooldownProgress(0.5f) > 0.85f;
    }

    public static boolean canCrit(PlayerEntity player) {
        return player.fallDistance > 0.0f
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasVehicle()
                && isPlayerCooldownReady(player);
    }
}
