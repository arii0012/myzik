package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

/**
 * Singleplayer item/XP magnet.
 * Entity velocity is changed on the integrated-server thread, not on the render client,
 * so normal server synchronization cannot immediately overwrite the attraction force.
 */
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
        cooldown = 2;

        MinecraftServer server = client.getServer();
        if (server == null) return;
        UUID playerId = client.player.getUuid();
        RegistryKey<World> dimension = client.world.getRegistryKey();
        double radius = Math.max(3.0, Math.min(32.0, cfg.magnetRadius));
        double strength = Math.max(0.05, Math.min(0.8, cfg.magnetStrength));
        boolean pullItems = cfg.magnetItems;
        boolean pullExperience = cfg.magnetExperience;
        boolean nearbyOnly = cfg.magnetOnlyNearby;

        server.execute(() -> {
            ServerWorld world = server.getWorld(dimension);
            if (world == null) return;
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player == null || !player.isAlive()) return;

            Vec3d target = new Vec3d(player.getX(),
                    player.getY() + player.getHeight() * 0.55,
                    player.getZ());
            Box search = player.getBoundingBox().expand(radius);

            if (pullItems) {
                List<ItemEntity> items = world.getEntitiesByClass(
                        ItemEntity.class, search, ItemEntity::isAlive);
                for (ItemEntity item : items) {
                    Vec3d delta = target.subtract(new Vec3d(item.getX(), item.getY(), item.getZ()));
                    double distance = delta.length();
                    if (distance > radius) continue;
                    // Close drops are inserted on the integrated-server thread. The
                    // remaining stack stays in the entity when the inventory is full,
                    // so this cannot duplicate or silently delete items.
                    if (distance <= 1.15 && item.getPickupDelay() <= 0) {
                        ItemStack moving = item.getStack().copy();
                        int before = moving.getCount();
                        player.getInventory().insertStack(moving);
                        int picked = before - moving.getCount();
                        if (picked > 0) {
                            if (moving.isEmpty()) item.discard();
                            else item.setStack(moving);
                            player.sendPickup(item, picked);
                            continue;
                        }
                    }
                    if (distance < 0.65) continue;
                    if (nearbyOnly && (Math.abs(delta.y) > 3.5
                            || Math.sqrt(delta.x * delta.x + delta.z * delta.z) > 8.0)) continue;
                    applyPull(item.getVelocity(), delta, distance, radius, strength, item::setVelocity);
                }
            }

            if (pullExperience) {
                List<ExperienceOrbEntity> orbs = world.getEntitiesByClass(
                        ExperienceOrbEntity.class, search, ExperienceOrbEntity::isAlive);
                for (ExperienceOrbEntity orb : orbs) {
                    Vec3d delta = target.subtract(new Vec3d(orb.getX(), orb.getY(), orb.getZ()));
                    double distance = delta.length();
                    if (distance < 0.45 || distance > radius) continue;
                    if (nearbyOnly && (Math.abs(delta.y) > 3.5
                            || Math.sqrt(delta.x * delta.x + delta.z * delta.z) > 8.0)) continue;
                    applyPull(orb.getVelocity(), delta, distance, radius, strength * 1.15, orb::setVelocity);
                }
            }
        });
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
