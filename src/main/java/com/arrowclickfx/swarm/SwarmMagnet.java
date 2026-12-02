package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Singleplayer-only item and XP attraction with acceleration, damping and a speed cap. */
public final class SwarmMagnet {
    private static int cooldown;

    private SwarmMagnet() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg == null || !cfg.swarmEnabled || !cfg.swarmMagnetEnabled
                || client.player == null || client.world == null || !client.isInSingleplayer()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        cooldown = 1;

        double radius = Math.max(3.0, Math.min(32.0, cfg.magnetRadius));
        double strength = Math.max(0.05, Math.min(0.8, cfg.magnetStrength));
        Vec3d target = new Vec3d(client.player.getX(),
                client.player.getY() + client.player.getHeight() * 0.55,
                client.player.getZ());
        Box search = client.player.getBoundingBox().expand(radius);

        if (cfg.magnetItems) {
            List<ItemEntity> items = client.world.getEntitiesByClass(
                    ItemEntity.class, search, ItemEntity::isAlive);
            for (ItemEntity item : items) {
                Vec3d delta = target.subtract(item.getPos());
                double distance = delta.length();
                if (distance < 0.65 || distance > radius) continue;
                if (cfg.magnetOnlyNearby
                        && (Math.abs(delta.y) > 3.5
                        || Math.sqrt(delta.x * delta.x + delta.z * delta.z) > 8.0)) continue;
                applyPull(item.getVelocity(), delta, distance, radius, strength, item::setVelocity);
            }
        }

        if (cfg.magnetExperience) {
            List<ExperienceOrbEntity> orbs = client.world.getEntitiesByClass(
                    ExperienceOrbEntity.class, search, ExperienceOrbEntity::isAlive);
            for (ExperienceOrbEntity orb : orbs) {
                Vec3d delta = target.subtract(orb.getPos());
                double distance = delta.length();
                if (distance < 0.45 || distance > radius) continue;
                if (cfg.magnetOnlyNearby
                        && (Math.abs(delta.y) > 3.5
                        || Math.sqrt(delta.x * delta.x + delta.z * delta.z) > 8.0)) continue;
                applyPull(orb.getVelocity(), delta, distance, radius, strength * 1.15, orb::setVelocity);
            }
        }
    }

    private static void applyPull(Vec3d current, Vec3d delta, double distance,
                                  double radius, double strength,
                                  java.util.function.Consumer<Vec3d> setter) {
        double falloff = 0.45 + 0.55 * (1.0 - distance / radius);
        double acceleration = strength * falloff * (distance < 2.0 ? 1.25 : 1.0);
        Vec3d velocity = current.multiply(0.84).add(delta.normalize().multiply(acceleration));
        double speed = velocity.length();
        double maxSpeed = distance < 1.6 ? 1.05 : 0.82;
        if (speed > maxSpeed) velocity = velocity.multiply(maxSpeed / speed);
        setter.accept(velocity);
    }

    public static void reset() {
        cooldown = 0;
    }
}
