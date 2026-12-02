package com.arrowclickfx.ability;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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

    public static void applyPlayerVelocity(MinecraftClient client, Vec3d desired) {
        if (client == null || client.player == null || desired == null
                || !Double.isFinite(desired.x) || !Double.isFinite(desired.y)
                || !Double.isFinite(desired.z)) return;
        MinecraftServer server = client.getServer();
        if (server == null) return;
        UUID playerId = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player == null) return;
            Vec3d current = player.getVelocity();
            // addVelocity marks the entity velocity dirty so the integrated
            // server synchronizes the lift/glide impulse to the client.
            player.addVelocity(desired.x - current.x, desired.y - current.y, desired.z - current.z);
        });
    }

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
                }
            if (target.isAlive() && fireTicks > 0) target.setOnFireFor(Math.max(1, (fireTicks + 19) / 20));
        });
        return true;
    }
    public static boolean executeIfBelowQuarter(MinecraftClient client, UUID targetId, float normalDamage) {
        if (client == null || client.player == null || client.world == null || targetId == null) return false;
        MinecraftServer server = client.getServer();
        if (server == null) return false;
        var worldKey = client.world.getRegistryKey();
        UUID attackerId = client.player.getUuid();
        server.execute(() -> {
            ServerWorld world = server.getWorld(worldKey);
            if (world == null) return;
            Entity raw = world.getEntity(targetId);
            ServerPlayerEntity attacker = server.getPlayerManager().getPlayer(attackerId);
            if (!(raw instanceof LivingEntity target) || attacker == null || !target.isAlive()) return;
            float fraction = target.getHealth() / Math.max(1.0f, target.getMaxHealth());
            float amount = fraction < 0.25f && target.getMaxHealth() < 150.0f
                    ? target.getHealth() + 1.0f : normalDamage;
            target.damage(world, world.getDamageSources().playerAttack(attacker), amount);
        });
        return true;
    }

    public static void applySlowness(MinecraftClient client, UUID targetId, int durationTicks, int amplifier) {
        if (client == null || client.player == null || client.world == null || targetId == null) return;
        MinecraftServer server = client.getServer();
        if (server == null) return;
        var worldKey = client.world.getRegistryKey();
        UUID attackerId = client.player.getUuid();
        server.execute(() -> {
            ServerWorld world = server.getWorld(worldKey);
            Entity raw = world == null ? null : world.getEntity(targetId);
            ServerPlayerEntity attacker = server.getPlayerManager().getPlayer(attackerId);
            if (raw instanceof LivingEntity target && target.isAlive() && attacker != null) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,
                        Math.max(1, durationTicks), Math.max(0, amplifier)), attacker);
            }
        });
    }

    public static void grantShieldResistance(MinecraftClient client, int durationTicks) {
        if (client == null || client.player == null) return;
        MinecraftServer server = client.getServer();
        if (server == null) return;
        UUID playerId = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player != null) player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.RESISTANCE, Math.max(1, durationTicks), 1));
        });
    }

    public static void grantDashResistance(MinecraftClient client, int durationTicks) {
        if (client == null || client.player == null) return;
        MinecraftServer server = client.getServer();
        if (server == null) return;
        UUID playerId = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player != null) player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.RESISTANCE, Math.max(1, durationTicks), 4));
        });
    }

    public static void healPlayer(MinecraftClient client, float amount) {
        if (client == null || client.player == null || amount <= 0.0f) return;
        MinecraftServer server = client.getServer();
        if (server == null) return;
        UUID playerId = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player != null) player.heal(amount);
        });
    }

}