package com.arrowclickfx.ability;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.SwarmEvolutionSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Tick-driven combat branch. Visual phases are client-side; health and knockback are server-authoritative in integrated SP. */
public final class CombatAbilityEngine {
    private static final int MAX_AGENTS = 250;
    private static SwarmAbility active;
    private static int elapsed;
    private static int cooldown;
    private static boolean wasPressed;
    private static Vec3d origin = Vec3d.ZERO;
    private static Vec3d direction = Vec3d.ZERO;
    private static final Set<UUID> hitTargets = new HashSet<>();
    private static final List<UUID> chainTargets = new ArrayList<>();
    private static boolean multiplayerWarningShown;
    private static boolean executionBonus;

    private CombatAbilityEngine() {}

    public static float baseDamage(MinecraftClient client) {
        return SwarmEvolutionSystem.getDisplayedDamage(client);
    }

    public static int activeCursorCount() {
        return Math.max(1, Math.min(MAX_AGENTS, CursorSwarmManager.getAgentCount()));
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null
                || ArrowClickFXClient.CONFIG == null || !ArrowClickFXClient.CONFIG.swarmEnabled) {
            reset();
            return;
        }
        if (cooldown > 0) cooldown--;
        SwarmAbility selected = com.arrowclickfx.gui.RadialAbilityWheelScreen.getSelectedSwarmAbility();
        if (AbilityBranch.of(selected) != AbilityBranch.COMBAT) {
            wasPressed = ArrowClickFXClient.abilityUseKey != null && ArrowClickFXClient.abilityUseKey.isPressed();
            if (active != null) finish();
            return;
        }
        boolean pressed = client.currentScreen == null && ArrowClickFXClient.abilityUseKey != null
                && ArrowClickFXClient.abilityUseKey.isPressed();
        if (active == null && pressed && !wasPressed && cooldown == 0) begin(client, selected);
        if (active != null) update(client);
        wasPressed = pressed;
    }

    private static void begin(MinecraftClient client, SwarmAbility ability) {
        if (client.player == null) return;
        active = ability;
        elapsed = 0;
        hitTargets.clear();
        chainTargets.clear();
        origin = client.player.getEyePos();
        direction = client.player.getRotationVec(1.0f).normalize();
        multiplayerWarningShown = false;
        executionBonus = false;
        switch (ability) {
            case HEAVENLY_BLADE_JUDGMENT -> {
                origin = pointAhead(client, 14.0);
                pulse(client, origin, 0xFFFFD66E, 30);
            }
            case CRIMSON_WALTZ -> {
                chainTargets.addAll(findTargets(client, entityPos(client.player), 16.0, 8).stream().map(Entity::getUuid).toList());
                ServerDamageBridge.grantDashResistance(client, 44);
                pulse(client, entityPos(client.player), 0xFFB91D48, 36);
            }
            case HYPER_RAILGUN_LANCE -> pulse(client, origin.add(direction.multiply(4)), 0xFF8FEAFF, 24);
            case BLADE_TORNADO_BARRAGE -> {
                LivingEntity target = findLookTarget(client, 24.0);
                if (target != null) origin = entityPos(target).add(0, target.getHeight() * 0.5, 0);
                else origin = pointAhead(client, 5.0);
                pulse(client, origin, 0xFF6CEBFF, 24);
            }
            case EXECUTIONERS_GUILLOTINE -> {
                LivingEntity target = findLookTarget(client, 32.0);
                if (target == null || target.getHealth() / Math.max(1.0f, target.getMaxHealth()) >= 0.35f) {
                    active = null; cooldown = 12; return;
                }
                origin = entityPos(target);
                hitTargets.add(target.getUuid());
                pulse(client, origin.add(0, 3.0, 0), 0xFFFFA23B, 42);
            }
            case ARC_CHAIN_LIGHTNING -> {
                chainTargets.addAll(findTargets(client, entityPos(client.player), 10.0, 12).stream().map(Entity::getUuid).toList());
                pulse(client, origin, 0xFF9BEFFF, 24);
            }
            case ORBITING_PHANTOM_BLADES -> {
                origin = entityPos(client.player);
                pulse(client, origin, 0xFFB7A7FF, 30);
            }
            case SWARM_SUPERNOVA -> {
                origin = entityPos(client.player).add(0, 0.9, 0);
                pulse(client, origin, 0xFFFFFFFF, 48);
            }
            default -> { active = null; return; }
        }
        if (client.getServer() == null && !multiplayerWarningShown) {
            multiplayerWarningShown = true;
            client.player.sendMessage(net.minecraft.text.Text.literal(
                    "§e[ArrowClickFX] §fУсиленный урон этой ветки пока доступен в одиночном мире."), true);
        }
    }

    private static void update(MinecraftClient client) {
        elapsed++;
        int N = activeCursorCount();
        float baseDamage = baseDamage(client);
        switch (active) {
            case HEAVENLY_BLADE_JUDGMENT -> {
                renderRing(client, origin, 6.0, elapsed * 0.18, 0xFFFFD66E);
                if (elapsed == 10) damageArea(client, origin, 1.5, baseDamage * 0.45f * N, new Vec3d(0, -0.75, 0), 0);
                if (elapsed >= 24) finishWithCooldown(90);
            }
            case CRIMSON_WALTZ -> {
                int dash = elapsed / 5;
                if (elapsed % 5 == 0 && dash > 0 && dash - 1 < chainTargets.size()) {
                    LivingEntity target = livingById(client, chainTargets.get(dash - 1));
                    if (target != null) {
                        origin = entityPos(target).add(0, target.getHeight() * 0.5, 0);
                        float hitDamage = baseDamage * (chainTargets.size() == 1 ? 4.0f : 2.0f);
                        boolean likelyKill = target.getHealth() <= hitDamage;
                        damageOne(client, target, hitDamage, Vec3d.ZERO, 0);
                        if (likelyKill) {
                            ServerDamageBridge.healPlayer(client, 1.0f);
                            LivingEntity extra = findNearestTarget(client, entityPos(client.player), 16.0);
                            if (extra != null && !chainTargets.contains(extra.getUuid()) && chainTargets.size() < 9)
                                chainTargets.add(extra.getUuid());
                        }
                        pulse(client, origin, 0xFFCE1748, 18);
                    }
                }
                if (elapsed >= 50) finishWithCooldown(110);
            }
            case HYPER_RAILGUN_LANCE -> {
                renderRail(client, origin, direction, 45.0, elapsed);
                if (elapsed == 14) {
                    for (LivingEntity target : lineTargets(client, origin, direction, 45.0, 1.8)) {
                        Vec3d push = direction.multiply(2.5);
                        damageOne(client, target, baseDamage * 6.0f, push, 0);
                    }
                    pulse(client, origin.add(direction.multiply(45)), 0xFFBDEFFF, 64);
                }
                if (elapsed >= 24) finishWithCooldown(100);
            }
            case BLADE_TORNADO_BARRAGE -> {
                renderTornado(client, origin, elapsed);
                if (elapsed % 2 == 0 && elapsed <= 40) {
                    damageArea(client, origin, 2.5, baseDamage * 0.35f, new Vec3d(0, 0.20, 0), 0);
                }
                if (elapsed >= 50) finishWithCooldown(90);
            }
            case EXECUTIONERS_GUILLOTINE -> {
                renderBlade(client, origin, elapsed);
                if (elapsed == 8) {
                    LivingEntity target = livingById(client, hitTargets.stream().findFirst().orElse(null));
                    if (target != null) ServerDamageBridge.executeIfBelowQuarter(client, target.getUuid(), baseDamage * 8.0f);
                    pulse(client, origin, 0xFFFFC45B, 50);
                }
                if (elapsed >= 26) finishWithCooldown(executionBonus ? 0 : 120);
            }
            case ARC_CHAIN_LIGHTNING -> {
                renderChain(client, elapsed);
                if (elapsed % 2 == 0 && elapsed <= 24) {
                    int index = elapsed / 2 - 1;
                    if (index >= 0 && index < chainTargets.size()) {
                        LivingEntity target = livingById(client, chainTargets.get(index));
                        if (target != null) {
                            damageOne(client, target, baseDamage * 2.5f, Vec3d.ZERO, 0);
                            ServerDamageBridge.applySlowness(client, target.getUuid(), 30, 4);
                        }
                    }
                }
                if (elapsed >= 32) finishWithCooldown(100);
            }
            case ORBITING_PHANTOM_BLADES -> {
                renderOrbit(client, elapsed);
                if (elapsed % 10 == 0 && elapsed <= 150) {
                    LivingEntity target = findLookTarget(client, 12.0);
                    if (target == null) target = findNearestTarget(client, entityPos(client.player), 4.0);
                    if (target != null) damageOne(client, target, baseDamage * 1.5f, direction.multiply(0.35), 0);
                    List<LivingEntity> pair = findTargets(client, entityPos(client.player), 12.0, 2);
                    if (pair.size() > 1) damageOne(client, pair.get(1), baseDamage * 1.5f, direction.multiply(0.35), 0);
                }
                if (elapsed >= 160) finishWithCooldown(100);
            }
            case SWARM_SUPERNOVA -> {
                renderNova(client, elapsed);
                if (elapsed == 16) {
                    damageAreaRadial(client, entityPos(client.player), 16.0, baseDamage * 5.0f, 10.0, 100);
                    pulse(client, entityPos(client.player), 0xFFFFFFFF, 100);
                }
                if (elapsed >= 36) finishWithCooldown(160);
            }
            default -> finish();
        }
    }

    private static void damageOne(MinecraftClient client, LivingEntity target, float amount, Vec3d knockback, int fireTicks) {
        if (target == null || !target.isAlive() || target instanceof net.minecraft.entity.player.PlayerEntity) return;
        if (!ServerDamageBridge.damage(client, target.getUuid(), amount, knockback, fireTicks)) {
            if (client.getServer() == null && client.interactionManager != null) {
                // In multiplayer, only vanilla's normal server-validated attack is available without a server companion.
                client.interactionManager.attackEntity(client.player, target);
            }
        }
    }

    private static void damageArea(MinecraftClient client, Vec3d center, double radius, float amount, Vec3d knockback, int fireTicks) {
        for (LivingEntity target : findTargets(client, center, radius, 250)) damageOne(client, target, amount, knockback, fireTicks);
    }

    private static void damageAreaRadial(MinecraftClient client, Vec3d center, double radius, float amount,
                                         double impulse, int fireTicks) {
        for (LivingEntity target : findTargets(client, center, radius, 250)) {
            Vec3d away = entityPos(target).subtract(center);
            if (away.lengthSquared() < 1.0e-5) away = new Vec3d(0, 0.1, 0);
            Vec3d push = away.normalize().multiply(impulse).add(0, 0.35, 0);
            damageOne(client, target, amount, push, fireTicks);
        }
    }

    private static List<LivingEntity> findTargets(MinecraftClient client, Vec3d center, double radius, int limit) {
        if (client.world == null || client.player == null) return List.of();
        Box box = new Box(center, center).expand(radius);
        return client.world.getEntitiesByClass(LivingEntity.class, box,
                entity -> entity.isAlive() && entity != client.player
                        && !(entity instanceof net.minecraft.entity.player.PlayerEntity)
                        && entity instanceof HostileEntity)
                .stream().sorted(Comparator.comparingDouble(e -> e.squaredDistanceTo(center)))
                .limit(limit).toList();
    }

    private static List<LivingEntity> lineTargets(MinecraftClient client, Vec3d start, Vec3d look, double reach, double radius) {
        List<LivingEntity> result = new ArrayList<>();
        Vec3d end = start.add(look.multiply(reach));
        Box bounds = new Box(start, end).expand(radius);
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class, bounds,
                e -> e.isAlive() && e != client.player && !(e instanceof net.minecraft.entity.player.PlayerEntity))) {
            Vec3d delta = entity.getBoundingBox().getCenter().subtract(start);
            double along = delta.dotProduct(look);
            if (along < 0 || along > reach) continue;
            if (delta.subtract(look.multiply(along)).lengthSquared() <= radius * radius) result.add(entity);
        }
        return result;
    }

    private static LivingEntity findLookTarget(MinecraftClient client, double reach) {
        Vec3d eye = client.player.getEyePos(), look = client.player.getRotationVec(1.0f).normalize();
        return findTargets(client, eye.add(look.multiply(reach * 0.5)), reach * 0.5, 64).stream()
                .filter(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dotProduct(look) > 0.94)
                .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(eye))).orElse(null);
    }

    private static LivingEntity findNearestTarget(MinecraftClient client, Vec3d center, double radius) {
        return findTargets(client, center, radius, 32).stream().findFirst().orElse(null);
    }

    private static LivingEntity livingById(MinecraftClient client, UUID id) {
        if (id == null || client.world == null) return null;
        Entity entity = client.world.getEntity(id);
        return entity instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private static Vec3d entityPos(Entity entity) {
        return new Vec3d(entity.getX(), entity.getY(), entity.getZ());
    }

    private static Vec3d pointAhead(MinecraftClient client, double distance) {
        return client.player.getEyePos().add(client.player.getRotationVec(1.0f).normalize().multiply(distance));
    }

    private static Vec3d outward(Vec3d center, double strength) {
        Vec3d delta = center.subtract(origin);
        if (delta.lengthSquared() < 1.0e-5) return new Vec3d(0, 0.65, 0);
        return delta.normalize().multiply(strength).add(0, 0.35, 0);
    }

    private static void pulse(MinecraftClient client, Vec3d at, int color, int count) {
        CustomParticleEngine.spawnBurst(at.x, at.y, at.z, Math.min(100, count), color);
    }

    private static void renderRing(MinecraftClient client, Vec3d center, double radius, double phase, int color) {
        if (elapsed % 3 == 0) {
            for (int i = 0; i < 8; i++) {
                double a = phase + i * Math.PI / 4.0;
                pulse(client, center.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius), color, 2);
            }
        }
    }

    private static void renderRail(MinecraftClient client, Vec3d start, Vec3d look, double length, int phase) {
        if (phase % 2 != 0) return;
        for (int i = 1; i <= 12; i++) pulse(client, start.add(look.multiply(length * i / 12.0)), 0xFF8FEAFF, 1);
    }

    private static void renderTornado(MinecraftClient client, Vec3d center, int phase) {
        for (int i = 0; i < 5; i++) {
            double a = phase * 0.42 + i * Math.PI * 2 / 5;
            pulse(client, center.add(Math.cos(a) * 2.2, (i * 0.72 + phase * 0.08) % 4.5, Math.sin(a) * 2.2), 0xFF67E7FF, 2);
        }
    }

    private static void renderBlade(MinecraftClient client, Vec3d center, int phase) {
        pulse(client, center.add(0, 4.0 - phase * 0.13, 0), 0xFFFFA93C, 8);
    }

    private static void renderChain(MinecraftClient client, int phase) {
        if (phase % 2 == 0 && phase / 2 < chainTargets.size()) {
            LivingEntity target = livingById(client, chainTargets.get(phase / 2));
            if (target != null) pulse(client, target.getBoundingBox().getCenter(), 0xFF9BEFFF, 10);
        }
    }

    private static void renderOrbit(MinecraftClient client, int phase) {
        for (int i = 0; i < 12; i++) {
            double a = phase * 0.12 + i * Math.PI * 2 / 12;
            pulse(client, entityPos(client.player).add(Math.cos(a) * 2.2, 1.0 + Math.sin(a * 2) * 0.35, Math.sin(a) * 2.2), 0xFFB7A7FF, 1);
        }
    }

    private static void renderNova(MinecraftClient client, int phase) {
        double radius = phase < 16 ? 0.15 + phase * 0.10 : 1.75 + (phase - 16) * 0.85;
        if (phase % 2 == 0) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16;
            pulse(client, entityPos(client.player).add(Math.cos(a) * radius, 0.8, Math.sin(a) * radius), 0xFFFFFFFF, 1);
        }
    }

    private static void finishWithCooldown(int ticks) {
        finish();
        cooldown = ticks;
    }

    private static void finish() {
        active = null;
        elapsed = 0;
        hitTargets.clear();
        chainTargets.clear();
    }

    public static void reset() {
        finish();
        cooldown = 0;
        wasPressed = false;
    }

    public static SwarmAbility activeAbility() { return active; }
    public static int phaseTicks() { return elapsed; }
    public static Vec3d activeOrigin() { return origin; }
    public static Vec3d activeDirection() { return direction; }
}