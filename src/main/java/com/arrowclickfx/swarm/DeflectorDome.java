package com.arrowclickfx.swarm;

import com.arrowclickfx.audio.AudioReactiveEngine;
import com.arrowclickfx.ability.ServerDamageBridge;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Deflect nearby projectiles when bodyguard/sphere mode is active.
 * Singleplayer-oriented; still runs visuals everywhere.
 */
public final class DeflectorDome {

    private static int flashTicks;
    private static boolean shieldHeld;
    private static int shieldTicks;
    private static int protectionRefreshTicks;

    private DeflectorDome() {}

    public static void setShieldHeld(boolean held) { shieldHeld = held; }
    public static void activateForTicks(int ticks) {
        shieldTicks = Math.max(shieldTicks, ticks);
        protectionRefreshTicks = 0;
    }

    public static boolean isShieldActive() { return shieldHeld || shieldTicks > 0; }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (shieldTicks > 0) shieldTicks--;
        if ((!cfg.deflectorEnabled && !isShieldActive()) || client.player == null || client.world == null) return;

        if (isShieldActive() && client.isInSingleplayer()) {
            if (protectionRefreshTicks-- <= 0) {
                ServerDamageBridge.grantShieldResistance(client, 14);
                protectionRefreshTicks = 8;
            }
        } else {
            protectionRefreshTicks = 0;
        }

        if (isShieldActive() && client.isInSingleplayer() && !client.player.getAbilities().creativeMode) {
            // A held shield slows a dangerous fall; it is not server-side invulnerability.
            Vec3d motion = client.player.getVelocity();
            if (motion.y < -0.12 && !client.player.isOnGround()) {
                client.player.setVelocity(motion.x, Math.max(-0.12, motion.y * 0.72), motion.z);
            }
        }

        double radius = isShieldActive() ? 4.5 : 3.0;
        Box box = client.player.getBoundingBox().expand(radius);
        List<ProjectileEntity> list = client.world.getEntitiesByClass(ProjectileEntity.class, box,
                p -> p.isAlive() && p.squaredDistanceTo(client.player) < radius * radius);

        for (ProjectileEntity p : list) {
            // Ignore projectiles owned by player
            if (p.getOwner() == client.player) continue;
            Vec3d away = new Vec3d(p.getX() - client.player.getX(), 0.2, p.getZ() - client.player.getZ()).normalize();
            if (cfg.onlySingleplayer && client.isInSingleplayer()) {
                p.setVelocity(away.multiply(0.9).add(0, 0.15, 0));
                            }
            flashTicks = 8;
            AudioReactiveEngine.bump(0.5f);
            CustomParticleEngine.spawnBurst(p.getX(), p.getY(), p.getZ(), 10, 0xFF66FFFF);
        }
        if (flashTicks > 0) flashTicks--;
    }

    public static boolean isFlashing() { return flashTicks > 0 || isShieldActive(); }
    public static float flashAlpha() { return isShieldActive() ? 0.42f : flashTicks / 8f; }
}
