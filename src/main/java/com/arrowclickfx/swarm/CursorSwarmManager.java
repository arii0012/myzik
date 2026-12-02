package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

/**
 * Core swarm simulation.
 * Fixed-size agent pool + primitive arrays → minimal GC pressure.
 * All logic is client-side. Real world interaction is gated by singleplayer / config.
 */
public final class CursorSwarmManager {

    public static final int MAX_AGENTS = 48;

    // Primitive SoA (Structure of Arrays) for cache friendliness
    private static final double[] x = new double[MAX_AGENTS];
    private static final double[] y = new double[MAX_AGENTS];
    private static final double[] z = new double[MAX_AGENTS];
    private static final double[] vx = new double[MAX_AGENTS];
    private static final double[] vy = new double[MAX_AGENTS];
    private static final double[] vz = new double[MAX_AGENTS];
    private static final float[] phase = new float[MAX_AGENTS];   // animation phase
    private static final float[] size = new float[MAX_AGENTS];
    private static final int[] color = new int[MAX_AGENTS];
    private static final byte[] state = new byte[MAX_AGENTS];     // 0=idle,1=move,2=attack,3=rest,4=dead

    private static int alive = 0;
    private static final Random RND = new Random();

    // Resources
    private static float stamina = 1.0f;   // 0..1
    private static float hunger = 1.0f;    // 0..1
    private static float mood = 1.0f;      // 0..1

    // Targeting
    private static Entity focusTarget = null;
    private static long focusUntil = 0;
    private static Entity lastAttackedEntity = null;

    // Remote work
    private static boolean remoteActive = false;
    private static Vec3d remoteAnchor = null;
    private static long remoteStartedAt = 0;

    // Player state cache
    private static boolean playerSneaking = false;
    private static boolean playerSprinting = false;
    private static boolean playerLowHp = false;
    private static boolean playerFlying = false;

    private static boolean initialized = false;

    private CursorSwarmManager() {}

    public static void initIfNeeded(MinecraftClient client) {
        if (initialized || client.player == null) return;
        spawnAroundPlayer(client, Math.min(MAX_AGENTS, ArrowClickFXClient.CONFIG.swarmCount));
        initialized = true;
    }

    public static void reset() {
        alive = 0;
        stamina = 1f;
        hunger = 1f;
        mood = 1f;
        focusTarget = null;
        lastAttackedEntity = null;
        remoteActive = false;
        remoteAnchor = null;
        initialized = false;
    }

    // ===== Public getters for HUD / GUI =====
    public static float getStamina() { return stamina; }
    public static float getHunger() { return hunger; }
    public static float getMood() { return mood; }
    public static int getAlive() { return alive; }
    public static boolean isRemoteActive() { return remoteActive; }
    public static Entity getFocusTarget() { return focusTarget; }

    public static void setFocusTarget(Entity e, long durationMs) {
        focusTarget = e;
        focusUntil = System.currentTimeMillis() + durationMs;
        if (e != null) lastAttackedEntity = e;
    }

    public static void onPlayerAttackedEntity(Entity target) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled) return;
        lastAttackedEntity = target;
        if (cfg.swarmPvpAssist || cfg.swarmAggression == SwarmAggressionLevel.PVP_HUNTER) {
            setFocusTarget(target, 8000);
        } else if (cfg.swarmAggression.factor >= SwarmAggressionLevel.DEFENSIVE.factor) {
            setFocusTarget(target, 4000);
        }
    }

    public static void toggleRemote(MinecraftClient client) {
        if (remoteActive) {
            recall(client);
        } else {
            startRemote(client);
        }
    }

    public static void startRemote(MinecraftClient client) {
        if (client.player == null) return;
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        remoteActive = true;
        remoteStartedAt = System.currentTimeMillis();
        Vec3d look = client.player.getRotationVec(1f);
        remoteAnchor = new net.minecraft.util.math.Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()).add(look.multiply(cfg.swarmRemoteRadius * 0.6));
    }

    public static void recall(MinecraftClient client) {
        remoteActive = false;
        remoteAnchor = null;
        // Snap agents back toward player next tick
    }

    // ===== Main tick =====
    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || client.player == null || client.world == null) return;

        initIfNeeded(client);

        PlayerEntity player = client.player;
        World world = client.world;

        // Cache player state
        playerSneaking = player.isSneaking();
        playerSprinting = player.isSprinting();
        playerFlying = player.getAbilities().flying || player.isGliding();
        playerLowHp = player.getHealth() < 6.0f; // < 3 hearts

        // Expire focus
        if (focusTarget != null && (focusTarget.isRemoved() || System.currentTimeMillis() > focusUntil)) {
            focusTarget = null;
        }

        // Resource drain / regen
        tickResources(cfg);

        // Hardcore feed: pick up nearby ItemEntity
        if (cfg.swarmDifficulty == SwarmDifficultyMode.HARDCORE && hunger < 0.95f) {
            tryFeed(client, world, player);
        }

        // Desired formation center
        Vec3d center = computeFormationCenter(player, cfg);

        // Per-agent update
        float speedMul = computeSpeedMultiplier(cfg);
        float dt = 0.05f; // ~tick

        for (int i = 0; i < alive; i++) {
            if (state[i] == 4) continue; // dead

            // Target position based on behavior
            Vec3d target = behaviorTarget(i, player, center, world, cfg);

            // Steering
            double dx = target.x - x[i];
            double dy = target.y - y[i];
            double dz = target.z - z[i];
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            float maxSpeed = 0.55f * speedMul;
            if (cfg.swarmBehavior == SwarmBehaviorType.HYPERACTIVE) maxSpeed *= 1.8f;
            if (cfg.swarmBehavior == SwarmBehaviorType.LAZY) maxSpeed *= 0.45f;
            if (playerSneaking) maxSpeed *= 0.35f;

            if (dist > 0.001) {
                double inv = maxSpeed / dist;
                vx[i] = vx[i] * 0.7 + dx * inv * 0.3;
                vy[i] = vy[i] * 0.7 + dy * inv * 0.3;
                vz[i] = vz[i] * 0.7 + dz * inv * 0.3;
            }

            // Hyperactive jitter
            if (cfg.swarmBehavior == SwarmBehaviorType.HYPERACTIVE) {
                vx[i] += (RND.nextFloat() - 0.5f) * 0.18f;
                vy[i] += (RND.nextFloat() - 0.5f) * 0.12f;
                vz[i] += (RND.nextFloat() - 0.5f) * 0.18f;
            }

            // Integrate
            x[i] += vx[i];
            y[i] += vy[i];
            z[i] += vz[i];

            // Phase for animation
            phase[i] += 0.15f + speedMul * 0.1f;

            // Color modulation
            color[i] = computeAgentColor(i, cfg);

            // Size
            size[i] = 0.12f + (playerLowHp ? 0.06f : 0f);
            if (playerSneaking) size[i] *= 0.45f;
        }

        // Remote work logic (lightweight)
        if (remoteActive) {
            tickRemote(client, cfg);
        }
    }

    private static void tickResources(ModConfig cfg) {
        switch (cfg.swarmDifficulty) {
            case ARCADE -> {
                stamina = 1f;
                hunger = 1f;
                mood = 1f;
            }
            case STAMINA -> {
                // Drain when remote or focused attack
                if (remoteActive || focusTarget != null) {
                    stamina = Math.max(0f, stamina - 0.0035f);
                } else {
                    stamina = Math.min(1f, stamina + 0.008f);
                }
                if (stamina < 0.15f) {
                    // Forced rest near player
                    remoteActive = false;
                }
            }
            case HARDCORE -> {
                hunger = Math.max(0f, hunger - 0.0012f);
                if (hunger < 0.25f) mood = Math.max(0f, mood - 0.004f);
                else mood = Math.min(1f, mood + 0.002f);
                stamina = (hunger + mood) * 0.5f;
            }
        }
    }

    private static void tryFeed(MinecraftClient client, World world, PlayerEntity player) {
        Box box = player.getBoundingBox().expand(5.0);
        List<ItemEntity> items = world.getEntitiesByClass(ItemEntity.class, box, e -> !e.getStack().isEmpty());
        if (items.isEmpty()) return;

        ItemEntity best = items.get(0);
        // "Eat" it (client-side visual only + hunger restore; real pickup still vanilla)
        hunger = Math.min(1f, hunger + 0.18f);
        mood = Math.min(1f, mood + 0.1f);
        // Pull nearest agents toward the item briefly
        for (int i = 0; i < Math.min(6, alive); i++) {
            vx[i] += (best.getX() - x[i]) * 0.05;
            vy[i] += (best.getY() - y[i]) * 0.05;
            vz[i] += (best.getZ() - z[i]) * 0.05;
        }
    }

    private static Vec3d computeFormationCenter(PlayerEntity player, ModConfig cfg) {
        if (remoteActive && remoteAnchor != null) {
            return remoteAnchor;
        }
        Vec3d base = new net.minecraft.util.math.Vec3d(player.getX(), player.getY(), player.getZ()).add(0, player.getStandingEyeHeight() * 0.6, 0);
        if (playerSneaking) {
            // Collapse behind player
            Vec3d back = player.getRotationVec(1f).multiply(-0.8);
            return base.add(back.x, -0.3, back.z);
        }
        if (playerSprinting || playerFlying) {
            // Trail behind
            Vec3d back = player.getRotationVec(1f).multiply(-1.4);
            return base.add(back);
        }
        return base;
    }

    private static Vec3d behaviorTarget(int i, PlayerEntity player, Vec3d center, World world, ModConfig cfg) {
        double ox, oy, oz;
        float t = phase[i];

        switch (cfg.swarmBehavior) {
            case CURIOUS -> {
                // Orbit + occasional interest toward nearby interesting blocks
                double angle = t * 0.7 + i * 0.9;
                ox = Math.cos(angle) * (1.1 + (i % 5) * 0.15);
                oy = Math.sin(t * 0.5 + i) * 0.4;
                oz = Math.sin(angle) * (1.1 + (i % 5) * 0.15);
                // Bias toward focus if any
                if (focusTarget != null) {
                    return new net.minecraft.util.math.Vec3d(focusTarget.getX(), focusTarget.getY(), focusTarget.getZ()).add(ox * 0.3, 0.5 + oy, oz * 0.3);
                }
            }
            case LOYAL -> {
                // Tight front arc
                double angle = -0.9 + (i / (float) Math.max(1, alive - 1)) * 1.8;
                Vec3d look = player.getRotationVec(1f);
                Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
                ox = right.x * Math.sin(angle) * 1.3 + look.x * 0.9;
                oy = 0.2 + Math.cos(angle) * 0.3;
                oz = right.z * Math.sin(angle) * 1.3 + look.z * 0.9;
                if (focusTarget != null && cfg.swarmAggression.factor >= 0.5f) {
                    return new net.minecraft.util.math.Vec3d(focusTarget.getX(), focusTarget.getY(), focusTarget.getZ()).add(0, 0.5, 0);
                }
            }
            case LAZY -> {
                double angle = t * 0.25 + i * 1.1;
                ox = Math.cos(angle) * 0.7;
                oy = 0.6 + Math.sin(t * 0.2) * 0.15; // prefer higher (shoulders/head)
                oz = Math.sin(angle) * 0.7;
            }
            case HYPERACTIVE -> {
                double angle = t * 2.2 + i * 1.7;
                ox = Math.cos(angle) * (1.5 + RND.nextFloat());
                oy = Math.sin(t * 3 + i) * 0.9;
                oz = Math.sin(angle * 1.3) * (1.5 + RND.nextFloat());
                if (focusTarget != null) {
                    return new net.minecraft.util.math.Vec3d(focusTarget.getX(), focusTarget.getY(), focusTarget.getZ()).add(ox * 0.2, 0.3, oz * 0.2);
                }
            }
            case TACTICAL -> {
                // Grid / phalanx in front
                int cols = 6;
                int row = i / cols;
                int col = i % cols;
                Vec3d look = player.getRotationVec(1f);
                Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
                ox = right.x * (col - cols / 2.0) * 0.45 + look.x * (1.2 + row * 0.5);
                oy = 0.15 + row * 0.25;
                oz = right.z * (col - cols / 2.0) * 0.45 + look.z * (1.2 + row * 0.5);
                // Sequential attack: only some agents dive
                if (focusTarget != null && (i % 4) == ((int) (System.currentTimeMillis() / 400) % 4)) {
                    return new net.minecraft.util.math.Vec3d(focusTarget.getX(), focusTarget.getY(), focusTarget.getZ()).add(0, 0.4, 0);
                }
            }
            default -> {
                ox = Math.cos(t + i) * 1.0;
                oy = Math.sin(t * 0.5) * 0.3;
                oz = Math.sin(t + i) * 1.0;
            }
        }

        return center.add(ox, oy, oz);
    }

    private static float computeSpeedMultiplier(ModConfig cfg) {
        float m = 1f;
        if (cfg.swarmDifficulty == SwarmDifficultyMode.STAMINA) m *= 0.4f + stamina * 0.6f;
        if (cfg.swarmDifficulty == SwarmDifficultyMode.HARDCORE) {
            m *= 0.3f + hunger * 0.5f + mood * 0.2f;
        }
        if (playerLowHp) m *= 1.25f;
        return m * cfg.swarmSpeed;
    }

    private static int computeAgentColor(int i, ModConfig cfg) {
        int base = cfg.accentColor;
        if (playerLowHp) {
            // Red pulse
            float pulse = 0.5f + 0.5f * MathHelper.sin(phase[i] * 3f);
            int r = 255;
            int g = (int) (80 * (1f - pulse));
            int b = (int) (80 * (1f - pulse));
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        if (playerSneaking) {
            // Transparent-ish blue
            return 0x6600AAff;
        }
        if (cfg.swarmDifficulty == SwarmDifficultyMode.HARDCORE && hunger < 0.25f) {
            // Dim / sad
            return 0xFF555555;
        }
        if (focusTarget != null) {
            return 0xFFFF4444;
        }
        // Slight per-agent variation
        int r = (base >> 16) & 0xFF;
        int g = (base >> 8) & 0xFF;
        int b = base & 0xFF;
        r = Math.min(255, r + (i * 17) % 40 - 20);
        g = Math.min(255, g + (i * 13) % 40 - 20);
        b = Math.min(255, b + (i * 11) % 40 - 20);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void tickRemote(MinecraftClient client, ModConfig cfg) {
        // Timeout safety
        if (System.currentTimeMillis() - remoteStartedAt > 60000) {
            remoteActive = false;
            return;
        }
        // If player walked too far from anchor — auto recall
        if (remoteAnchor != null && client.player.squaredDistanceTo(remoteAnchor) > (cfg.swarmRemoteRadius + 16) * (cfg.swarmRemoteRadius + 16)) {
            remoteActive = false;
            remoteAnchor = null;
        }
        // Stamina empty
        if (stamina < 0.08f) {
            remoteActive = false;
        }
    }

    private static void spawnAroundPlayer(MinecraftClient client, int count) {
        PlayerEntity p = client.player;
        alive = Math.min(count, MAX_AGENTS);
        for (int i = 0; i < alive; i++) {
            double angle = i * Math.PI * 2.0 / alive;
            x[i] = p.getX() + Math.cos(angle) * 1.2;
            y[i] = p.getY() + 1.0 + Math.sin(angle * 2) * 0.3;
            z[i] = p.getZ() + Math.sin(angle) * 1.2;
            vx[i] = vy[i] = vz[i] = 0;
            phase[i] = RND.nextFloat() * 6.28f;
            size[i] = 0.12f;
            color[i] = ArrowClickFXClient.CONFIG.accentColor;
            state[i] = 0;
        }
    }

    // ===== Render data access (called from renderer) =====
    public static int getAgentCount() { return alive; }
    public static double getX(int i) { return x[i]; }
    public static double getY(int i) { return y[i]; }
    public static double getZ(int i) { return z[i]; }
    public static float getSize(int i) { return size[i]; }
    public static int getColor(int i) { return color[i]; }
    public static float getPhase(int i) { return phase[i]; }

    // ===== Death / Kill hooks =====
    public static void onPlayerDeath(MinecraftClient client) {
        // Shatter: give agents outward velocity + gravity flag
        for (int i = 0; i < alive; i++) {
            vx[i] = (RND.nextFloat() - 0.5f) * 1.4f;
            vy[i] = RND.nextFloat() * 0.9f + 0.2f;
            vz[i] = (RND.nextFloat() - 0.5f) * 1.4f;
            state[i] = 4; // dead visual
        }
        KillDeathFxRenderer.triggerDeath(client);
    }

    public static void onEntityKilled(Entity dead) {
        KillDeathFxRenderer.triggerKill(dead);
        // Restore a bit of resources
        stamina = Math.min(1f, stamina + 0.12f);
        hunger = Math.min(1f, hunger + 0.08f);
        mood = Math.min(1f, mood + 0.15f);
    }
}
