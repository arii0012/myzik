package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.ability.ServerDamageBridge;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.hud.ToastManager;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Temporary singleplayer lift supplied by the cursor swarm.
 * It is deliberately time-limited and ends with a controlled, slow descent.
 * It never changes player abilities or enables creative flight.
 */
public final class SwarmLiftAssist {
    private static final int IDLE = 0;
    private static final int LIFT = 1;
    private static final int GLIDE = 2;

    private static int phase = IDLE;
    private static int remainingTicks;
    private static int cooldownTicks;

    private SwarmLiftAssist() {}

    public static void activate(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg == null || !cfg.swarmLiftEnabled || !cfg.swarmEnabled
                || client.player == null || client.world == null
                || !client.isInSingleplayer()) {
            ToastManager.push("Swarm Lift", "Недоступно: нужен одиночный мир и включённый рой");
            return;
        }

        PlayerEntity player = client.player;
        if (player.getAbilities().flying
                || player.isTouchingWater() || player.isClimbing() || player.hasVehicle()) {
            ToastManager.push("Swarm Lift", "Недоступно в текущем состоянии");
            return;
        }
        if (phase != IDLE) {
            beginGlide(cfg);
            ToastManager.push("Swarm Lift", "Плавное снижение");
            return;
        }
        if (cooldownTicks > 0) {
            ToastManager.push("Swarm Lift", "Перезарядка: " + (cooldownTicks / 20) + "с");
            return;
        }

        phase = LIFT;
        remainingTicks = cfg.swarmLiftDurationTicks;
        CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.15,
                player.getZ(), 18, 0xFF75DFFF);
        ToastManager.push("Swarm Lift", "Подъём активирован");
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cooldownTicks > 0) cooldownTicks--;
        if (cfg == null || !cfg.swarmLiftEnabled || !cfg.swarmEnabled
                || client.player == null || client.world == null
                || !client.isInSingleplayer()) {
            phase = IDLE;
            remainingTicks = 0;
            return;
        }
        if (phase == IDLE) return;

        PlayerEntity player = client.player;
        if (player.getAbilities().flying
                || player.isTouchingWater() || player.isClimbing() || player.hasVehicle()) {
            finish(cfg);
            return;
        }

        Vec3d velocity = player.getVelocity();
        if (phase == LIFT) {
            double lift = Math.max(velocity.y, cfg.swarmLiftPower);
            Vec3d desired = new Vec3d(velocity.x, Math.min(0.28, lift), velocity.z);
            player.setVelocity(desired);
            ServerDamageBridge.applyPlayerVelocity(client, desired);
            if (--remainingTicks <= 0) beginGlide(cfg);
            return;
        }

        if (player.isOnGround()) {
            finish(cfg);
            return;
        }
        // Elytra-like glide: steer forward from the look vector, preserve momentum,
        // and let pitch trade forward speed for a little lift or a faster dive.
        Vec3d look = player.getRotationVec(1.0f);
        double flat = Math.sqrt(look.x * look.x + look.z * look.z);
        double forwardSpeed = 0.58 + Math.max(0.0, -look.y) * 0.28;
        double targetX = flat > 1.0e-4 ? look.x / flat * forwardSpeed : velocity.x;
        double targetZ = flat > 1.0e-4 ? look.z / flat * forwardSpeed : velocity.z;
        double easedX = velocity.x + (targetX - velocity.x) * 0.10;
        double easedZ = velocity.z + (targetZ - velocity.z) * 0.10;
        double targetFall = -cfg.swarmGlideFallSpeed + Math.max(0.0, look.y) * 0.10;
        double easedY = velocity.y + (targetFall - velocity.y) * 0.12;
        Vec3d desired = new Vec3d(easedX, Math.max(-0.12, easedY), easedZ);
        player.setVelocity(desired);
        ServerDamageBridge.applyPlayerVelocity(client, desired);
        if (--remainingTicks <= 0) finish(cfg);
    }

    private static void beginGlide(ModConfig cfg) {
        phase = GLIDE;
        remainingTicks = cfg.swarmGlideDurationTicks;
    }

    private static void finish(ModConfig cfg) {
        phase = IDLE;
        remainingTicks = 0;
        cooldownTicks = cfg.swarmLiftCooldownTicks;
    }

    public static void reset() {
        phase = IDLE;
        remainingTicks = 0;
        cooldownTicks = 0;
    }

    public static boolean isActive() {
        return phase != IDLE;
    }

    public static String getPhaseLabel() {
        return phase == LIFT ? "Подъём" : phase == GLIDE ? "Снижение" : "Готов";
    }
}
