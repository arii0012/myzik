package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Pull nearby item entities / XP toward the player (singleplayer-safe assist).
 * Visual trail handled by particle engine.
 */
public final class SwarmMagnet {

    private static int cooldown;

    private SwarmMagnet() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.swarmMagnetEnabled || client.player == null || client.world == null) return;
        if (cfg.onlySingleplayer && !client.isInSingleplayer()) return;
        if (cooldown > 0) { cooldown--; return; }
        cooldown = 2;

        double r = Math.max(3.0, Math.min(32.0, cfg.magnetRadius));
        double strength = Math.max(0.05, Math.min(0.8, cfg.magnetStrength));
        Vec3d pp = new Vec3d(client.player.getX(), client.player.getY() + 0.5, client.player.getZ());
        Box box = client.player.getBoundingBox().expand(r);

        if (cfg.magnetItems) {
        List<ItemEntity> items = client.world.getEntitiesByClass(ItemEntity.class, box, e -> e.isAlive());
        for (ItemEntity item : items) {
            Vec3d ip = new Vec3d(item.getX(), item.getY(), item.getZ());
            Vec3d delta = pp.subtract(ip);
            double dist = delta.length();
            if (dist < 0.4 || dist > r) continue;
            if (cfg.magnetOnlyNearby && (Math.abs(delta.y) > 2.5 || Math.sqrt(delta.x * delta.x + delta.z * delta.z) > 6.0)) continue;
            double falloff = 0.35 + 0.65 * (1.0 - dist / r);
            Vec3d pull = delta.normalize().multiply(strength * falloff);
            item.setVelocity(item.getVelocity().multiply(0.62).add(pull));
        }
        }

        if (cfg.magnetExperience) {
        List<ExperienceOrbEntity> orbs = client.world.getEntitiesByClass(ExperienceOrbEntity.class, box, e -> e.isAlive());
        for (ExperienceOrbEntity orb : orbs) {
            Vec3d op = new Vec3d(orb.getX(), orb.getY(), orb.getZ());
            Vec3d delta = pp.subtract(op);
            double dist = delta.length();
            if (dist < 0.3 || dist > r) continue;
            if (cfg.magnetOnlyNearby && (Math.abs(delta.y) > 2.5 || Math.sqrt(delta.x * delta.x + delta.z * delta.z) > 6.0)) continue;
            double falloff = 0.35 + 0.65 * (1.0 - dist / r);
            orb.setVelocity(orb.getVelocity().multiply(0.55).add(delta.normalize().multiply(strength * 1.2 * falloff)));
        }
        }
    }
}
