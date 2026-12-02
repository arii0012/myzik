package com.arrowclickfx.swarm;

import com.arrowclickfx.audio.AudioReactiveEngine;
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

    private DeflectorDome() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.deflectorEnabled || client.player == null || client.world == null) return;

        double radius = 3.0;
        Box box = client.player.getBoundingBox().expand(radius);
        List<ProjectileEntity> list = client.world.getEntitiesByClass(ProjectileEntity.class, box,
                p -> p.isAlive() && p.squaredDistanceTo(client.player) < radius * radius);

        for (ProjectileEntity p : list) {
            // Ignore projectiles owned by player
            if (p.getOwner() == client.player) continue;
            Vec3d away = new Vec3d(p.getX() - client.player.getX(), 0.2, p.getZ() - client.player.getZ()).normalize();
            if (cfg.onlySingleplayer && client.isInSingleplayer()) {
                p.setVelocity(away.multiply(0.9).add(0, 0.15, 0));
                p.velocityModified = true;
            }
            flashTicks = 8;
            AudioReactiveEngine.bump(0.5f);
            CustomParticleEngine.spawnBurst(p.getX(), p.getY(), p.getZ(), 10, 0xFF66FFFF);
        }
        if (flashTicks > 0) flashTicks--;
    }

    public static boolean isFlashing() { return flashTicks > 0; }
    public static float flashAlpha() { return flashTicks / 8f; }
}
