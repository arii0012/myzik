package com.arrowclickfx.ability;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/**
 * Authoritative damage bridge for integrated single-player worlds.
 * Dedicated-server/multiplayer custom damage requires a matching server-side packet receiver;
 * this client-only build deliberately does not pretend a local health edit is authoritative.
 */
public final class ServerDamageBridge {
    private ServerDamageBridge() {}

    public static boolean damage(MinecraftClient client, UUID targetId, float amount,
                                 Vec3d knockback, int fireTicks) {
        if (client == null || client.player == null || client.world == null
                || targetId == null || !Float.isFinite(amount) || amount <= 0.0f) return false;
        MinecraftServer server = client.getServer();
        if (server == null) return false;
        var worldKey = client.world.getRegistryKey();
        UUID attackerId = client.player.getUuid();
        Vec3d impulse = knockback == null ? Vec3d.ZERO : knockback;
        server.execute(() -> {
            ServerWorld world = server.getWorld(worldKey);
            if (world == null) return;
            Entity rawTarget = world.getEntity(targetId);
            ServerPlayerEntity attacker = server.getPlayerManager().getPlayer(attackerId);
            if (!(rawTarget instanceof LivingEntity target) || attacker == null || !target.isAlive()) return;
            target.damage(world, world.getDamageSources().playerAttack(attacker), amount);
            if (target.isAlive() && impulse.lengthSquared() > 1.0e-8) {
                target.addVelocity(impulse.x, impulse.y, impulse.z);
                target.velocityModified = true;
            }
            if (target.isAlive() && fireTicks > 0) target.setOnFireFor(Math.max(1, (fireTicks + 19) / 20));
        });
        return true;
    }
}