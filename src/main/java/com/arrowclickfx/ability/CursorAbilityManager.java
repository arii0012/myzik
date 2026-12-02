package com.arrowclickfx.ability;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.ability.AbilityBranch;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.DeflectorDome;
import com.arrowclickfx.swarm.SwarmLiftAssist;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Drives abilities 1–4 using the existing cursor swarm and world renderer. */
public final class CursorAbilityManager {
    private static final int CAPACITY = 250;
    private static final float[] progress = new float[CAPACITY];
    private static final float[] velocityX = new float[CAPACITY];
    private static final float[] velocityY = new float[CAPACITY];
    private static final float[] velocityZ = new float[CAPACITY];
    private static final double[] startX = new double[CAPACITY];
    private static final double[] startY = new double[CAPACITY];
    private static final double[] startZ = new double[CAPACITY];
    private static boolean useWasDown;
    private static boolean channeling;
    private static CursorAbility active = CursorAbility.DOMINION;
    private static Vec3d target = Vec3d.ZERO;
    private static int flightTicks;
    private static int cooldown;
    private static Entity telekineticTarget;
    private static int handFlightVisualTicks;

    private CursorAbilityManager() {}

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null || ArrowClickFXClient.CONFIG == null
                || !ArrowClickFXClient.CONFIG.swarmEnabled) {
            channeling = false;
            useWasDown = false;
            telekineticTarget = null;
            handFlightVisualTicks = 0;
            return;
        }
        if (AbilityBranch.of(com.arrowclickfx.gui.RadialAbilityWheelScreen.getSelectedSwarmAbility()) == AbilityBranch.COMBAT) {
            channeling = false;
            useWasDown = ArrowClickFXClient.abilityUseKey != null && ArrowClickFXClient.abilityUseKey.isPressed();
            return;
        }
        SwarmEnergyManager.tick(client);
        if (cooldown > 0) cooldown--;
        if (handFlightVisualTicks > 0 && !SwarmLiftAssist.isActive()) handFlightVisualTicks = 0;
        else if (handFlightVisualTicks > 0) handFlightVisualTicks--;
        boolean down = client.currentScreen == null && ArrowClickFXClient.abilityUseKey != null && ArrowClickFXClient.abilityUseKey.isPressed();
        if (down && !useWasDown && cooldown == 0) begin(client);
        if (down && channeling) updateChannel(client);
        if (!down && useWasDown && channeling) end(client);
        useWasDown = down;
        if (flightTicks > 0) updateFlight(client);
    }

    private static void captureStartPositions() {
        int count = Math.min(CAPACITY, CursorSwarmManager.getAgentCount());
        for (int i = 0; i < count; i++) {
            startX[i] = CursorSwarmManager.getX(i);
            startY[i] = CursorSwarmManager.getY(i);
            startZ[i] = CursorSwarmManager.getZ(i);
        }
    }

    private static void begin(MinecraftClient client) {
        active = RadialSelection.selected();
        if (active == CursorAbility.DOMINION) {
            if (SwarmEnergyManager.spend(0.35f)) channeling = true;
            return;
        }
        if (active == CursorAbility.SKY_BRIDGE) {
            if (SwarmEnergyManager.spend(active.cost)) {
                SwarmLiftAssist.activate(client);
                CustomParticleEngine.spawnBurst(client.player.getX(), client.player.getY(), client.player.getZ(),
                        32, 0xFF75DFFF);
            }
            cooldown = 24;
            return;
        }
        if (!SwarmEnergyManager.spend(active.cost)) return;
        PlayerEntity player = client.player;
        Vec3d look = player.getRotationVec(1.0f).normalize();
        if (active == CursorAbility.METEOR) {
            target = client.crosshairTarget instanceof BlockHitResult hit
                    ? Vec3d.ofCenter(hit.getBlockPos()) : player.getEyePos().add(look.multiply(24.0));
            flightTicks = 72;
            captureStartPositions();
            CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.8, player.getZ(), 26, 0xFF79DFFF);
        } else if (active == CursorAbility.SPATIAL_DASH) {
            player.setVelocity(look.multiply(1.45).add(0.0, 0.18, 0.0));
            flightTicks = 18;
            captureStartPositions();
            CursorSwarmManager.commandAttackVisibleTargets(client);
            CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.9, player.getZ(), 28, 0xFFBDEEFF);
        } else if (active == CursorAbility.TORNADO) {
            target = player.getEyePos().add(look.multiply(5.0));
            flightTicks = 54;
            captureStartPositions();
            CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 22, 0xFF66DFFF);
        } else if (active == CursorAbility.DOME) {
            DeflectorDome.activateForTicks(100);
            CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 1.0, player.getZ(), 42, 0xFF65DFFF);
            cooldown = 24;
        } else if (active == CursorAbility.GOD_HAND) {
            telekineticTarget = client.crosshairTarget instanceof EntityHitResult hit
                    && hit.getEntity() instanceof LivingEntity living && living.isAlive()
                    ? living : findReachTarget(client, 8.0);
            if (telekineticTarget == player || telekineticTarget instanceof PlayerEntity) {
                telekineticTarget = null;
            }
            if (telekineticTarget != null) {
                channeling = true;
                CustomParticleEngine.spawnBurst(telekineticTarget.getX(),
                        telekineticTarget.getY() + telekineticTarget.getHeight() * 0.5,
                        telekineticTarget.getZ(), 28, 0xFFFFC56B);
            } else {
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 1.0, player.getZ(),
                        18, 0xFFFFC56B);
                cooldown = 12;
            }
        } else if (active == CursorAbility.LONG_REACH) {
            LivingEntity found = findReachTarget(client, 8.0);
            if (found != null) {
                CursorSwarmManager.assignTarget(found);
                CustomParticleEngine.spawnBurst(found.getX(), found.getY() + found.getHeight() * 0.5,
                        found.getZ(), 22, 0xFF75DFFF);
            } else {
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 1.0, player.getZ(),
                        12, 0xFF75DFFF);
            }
            cooldown = 18;
        } else if (active == CursorAbility.HAND_FLIGHT) {
            SwarmLiftAssist.activate(client);
            handFlightVisualTicks = SwarmLiftAssist.isActive() ? 260 : 0;
            cooldown = 40;
        } else if (active == CursorAbility.NOVA) {
            target = new Vec3d(player.getX(), player.getY() + 0.9, player.getZ());
            flightTicks = 36;
            captureStartPositions();
            CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 24, 0xFFFFD27A);
        } else if (active == CursorAbility.GUARDIAN) {
            DeflectorDome.activateForTicks(160);
            CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 1.0, player.getZ(), 64, 0xFF9A8BFF);
            cooldown = 36;
        } else cooldown = 8;
    }

    private static void updateChannel(MinecraftClient client) {
        PlayerEntity player = client.player;
        int count = Math.min(CAPACITY, CursorSwarmManager.getAgentCount());
        Vec3d playerPos = new Vec3d(player.getX(), player.getY(), player.getZ());
        if (active == CursorAbility.DOMINION) {
            if (!SwarmEnergyManager.spend(0.035f)) { channeling = false; return; }
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d right = new Vec3d(-look.z, 0.0, look.x).normalize();
            double t = (client.world.getTime() % 24000L) * 0.055;
            for (int i = 0; i < count; i++) {
                double a = t + i * Math.PI * 2.0 / Math.max(1, count);
                double radius = 2.15 + 0.12 * Math.sin(a * 3.0);
                Vec3d p = playerPos.add(0, 1.05, 0).add(right.multiply(Math.cos(a) * radius))
                        .add(0, Math.sin(a) * radius, 0);
                CursorSwarmManager.setAgentPosition(i, p);
            }
        } else if (active == CursorAbility.SKY_BRIDGE) {
            if (!SwarmEnergyManager.spend(0.09f)) { channeling = false; return; }
            Vec3d look = player.getRotationVec(1.0f).normalize();
            double time = client.world.getTime() * 0.22;
            for (int i = 0; i < count; i++) {
                double a = time + i * Math.PI * 2.0 / Math.max(1, count);
                double radius = 0.8 + (i % 5) * 0.07;
                Vec3d p = playerPos.add(0, -0.65 + (i % 7) * 0.13, 0)
                        .add(Math.cos(a) * radius, 0, Math.sin(a) * radius)
                        .add(look.multiply((i % 9) * 0.05));
                CursorSwarmManager.setAgentPosition(i, p);
            }
            Vec3d v = player.getVelocity();
            player.setVelocity(v.x * 0.88, Math.max(0.48, v.y), v.z * 0.88);
            if (client.world.getTime() % 5 == 0)
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() - 0.2, player.getZ(), 3, 0xFF72DFFF);
        } else if (active == CursorAbility.GOD_HAND) {
            if (telekineticTarget == null || telekineticTarget.isRemoved()
                    || (telekineticTarget instanceof LivingEntity living && !living.isAlive())
                    || !SwarmEnergyManager.spend(0.035f)) {
                channeling = false;
                telekineticTarget = null;
                return;
            }
            Vec3d center = new Vec3d(telekineticTarget.getX(),
                    telekineticTarget.getY() + telekineticTarget.getHeight() * 0.55,
                    telekineticTarget.getZ());
            double time = client.world.getTime() * 0.12;
            for (int i = 0; i < count; i++) {
                double angle = time + i * Math.PI * 2.0 / Math.max(1, count);
                double radius = 0.75 + (i % 4) * 0.10;
                CursorSwarmManager.setAgentPosition(i, center.add(Math.cos(angle) * radius,
                        Math.sin(angle * 2.0) * 0.42, Math.sin(angle) * radius));
            }
            if (client.world.getTime() % 6 == 0)
                CustomParticleEngine.spawnBurst(center.x, center.y, center.z, 3, 0xFFFFC56B);
        }
    }

    private static void end(MinecraftClient client) {
        channeling = false;
        if (active == CursorAbility.GOD_HAND) {
            if (telekineticTarget != null && !telekineticTarget.isRemoved())
                CustomParticleEngine.spawnBurst(telekineticTarget.getX(),
                        telekineticTarget.getY() + telekineticTarget.getHeight() * 0.5,
                        telekineticTarget.getZ(), 18, 0xFFFFD27A);
            telekineticTarget = null;
        }
        if (active == CursorAbility.DOMINION) {
            PlayerEntity player = client.player;
            Vec3d direction = player.getRotationVec(1.0f).normalize().multiply(0.85);
            int count = Math.min(CAPACITY, CursorSwarmManager.getAgentCount());
            for (int i = 0; i < count; i++) {
                Vec3d origin = new Vec3d(CursorSwarmManager.getX(i), CursorSwarmManager.getY(i), CursorSwarmManager.getZ(i));
                Vec3d spread = new Vec3d((i % 7 - 3) * 0.025, (i % 5 - 2) * 0.025, (i % 9 - 4) * 0.025);
                velocityX[i] = (float) (direction.x + spread.x);
                velocityY[i] = (float) (direction.y + spread.y);
                velocityZ[i] = (float) (direction.z + spread.z);
                progress[i] = 0.0f;
                CursorSwarmManager.setAgentPosition(i, origin);
            }
            flightTicks = 32;
            CursorSwarmManager.commandAttackVisibleTargets(client);
        }
        cooldown = 8;
    }

    private static void updateFlight(MinecraftClient client) {
        int count = Math.min(CAPACITY, CursorSwarmManager.getAgentCount());
        if (active == CursorAbility.DOMINION) {
            for (int i = 0; i < count; i++) {
                progress[i] += 1.0f;
                CursorSwarmManager.setAgentPosition(i, new Vec3d(
                        CursorSwarmManager.getX(i) + velocityX[i],
                        CursorSwarmManager.getY(i) + velocityY[i],
                        CursorSwarmManager.getZ(i) + velocityZ[i]));
            }
        } else if (active == CursorAbility.METEOR) {
            int elapsed = 72 - flightTicks;
            Vec3d meteorTop = target.add(0.0, 22.0, 0.0);
            if (elapsed < 18) {
                double gather = elapsed / 18.0;
                for (int i = 0; i < count; i++) {
                    Vec3d origin = new Vec3d(startX[i], startY[i], startZ[i]);
                    double angle = i * 2.399963;
                    double radius = 0.18 + (i % 7) * 0.045;
                    Vec3d formation = meteorTop.add(Math.cos(angle) * radius, (i % 5) * 0.055,
                            Math.sin(angle) * radius);
                    CursorSwarmManager.setAgentPosition(i, origin.lerp(formation, gather));
                }
            } else if (elapsed < 50) {
                double fall = (elapsed - 18) / 32.0;
                for (int i = 0; i < count; i++) {
                    double angle = i * 2.399963;
                    double spread = 0.18 + (i % 9) * 0.075;
                    Vec3d position = new Vec3d(target.x + Math.cos(angle) * spread * (1.0 - fall * 0.55),
                            target.y + 22.0 * (1.0 - fall) + (i % 5) * 0.06,
                            target.z + Math.sin(angle) * spread * (1.0 - fall * 0.55));
                    CursorSwarmManager.setAgentPosition(i, position);
                }
                if (elapsed % 4 == 0) {
                    CustomParticleEngine.spawnBurst(target.x, target.y + 22.0 * (1.0 - fall),
                            target.z, 4, 0xFF8BE8FF);
                }
            } else if (elapsed == 50) {
                CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 64, 0xFF83DFFF);
                CustomParticleEngine.spawnBurst(target.x, target.y + 0.4, target.z, 36, 0xFFFFFFFF);
                CursorSwarmManager.commandAttackVisibleTargets(client);
            } else if (elapsed <= 58) {
                double scatter = (elapsed - 50) * 0.55;
                for (int i = 0; i < count; i++) {
                    double angle = i * 2.399963;
                    CursorSwarmManager.setAgentPosition(i, target.add(Math.cos(angle) * scatter,
                            0.35 + (i % 5) * 0.12 + scatter * 0.10, Math.sin(angle) * scatter));
                }
            } else {
                double returning = (elapsed - 59) / 13.0;
                for (int i = 0; i < count; i++) {
                    double angle = i * 2.399963;
                    Vec3d scattered = target.add(Math.cos(angle) * 4.4, 0.7 + (i % 5) * 0.12,
                            Math.sin(angle) * 4.4);
                    Vec3d home = new Vec3d(CursorSwarmManager.getX(i), CursorSwarmManager.getY(i),
                            CursorSwarmManager.getZ(i));
                    CursorSwarmManager.setAgentPosition(i, scattered.lerp(home, returning));
                }
            }
        } else if (active == CursorAbility.NOVA) {
            int elapsed = 36 - flightTicks;
            if (elapsed < 28) {
                double radius = 0.25 + elapsed * 0.17;
                for (int i = 0; i < count; i++) {
                    double angle = i * Math.PI * 2.0 / Math.max(1, count) + elapsed * 0.035;
                    CursorSwarmManager.setAgentPosition(i, target.add(Math.cos(angle) * radius,
                            Math.sin(angle * 2.0) * 0.16, Math.sin(angle) * radius));
                }
                if (elapsed % 4 == 0) CustomParticleEngine.spawnBurst(target.x, target.y, target.z,
                        3, 0xFFFFD27A);
            } else if (elapsed == 28) {
                CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 72, 0xFFFFD27A);
                CursorSwarmManager.commandAttackVisibleTargets(client);
            } else {
                double returning = (elapsed - 29) / 6.0;
                for (int i = 0; i < count; i++) {
                    double angle = i * Math.PI * 2.0 / Math.max(1, count);
                    Vec3d ring = target.add(Math.cos(angle) * 5.0, Math.sin(angle * 2.0) * 0.16,
                            Math.sin(angle) * 5.0);
                    Vec3d home = new Vec3d(CursorSwarmManager.getX(i), CursorSwarmManager.getY(i),
                            CursorSwarmManager.getZ(i));
                    CursorSwarmManager.setAgentPosition(i, ring.lerp(home, returning));
                }
            }
        } else if (active == CursorAbility.TORNADO) {
            int elapsed = 54 - flightTicks;
            if (elapsed < 38) {
                for (int i = 0; i < count; i++) {
                    double angle = elapsed * 0.24 + i * Math.PI * 2.0 / Math.max(1, count);
                    double radius = 0.45 + (i % 6) * 0.12;
                    double height = (elapsed * 0.10 + i * 0.025) % 3.8;
                    CursorSwarmManager.setAgentPosition(i, target.add(Math.cos(angle) * radius,
                            height - 1.8, Math.sin(angle) * radius));
                }
                if (elapsed % 5 == 0) CustomParticleEngine.spawnBurst(target.x, target.y, target.z,
                        4, 0xFF6CEBFF);
            } else if (elapsed == 38) {
                CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 58, 0xFF6CEBFF);
                CursorSwarmManager.commandAttackVisibleTargets(client);
            } else {
                double returning = (elapsed - 39) / 14.0;
                for (int i = 0; i < count; i++) {
                    double angle = 38 * 0.24 + i * Math.PI * 2.0 / Math.max(1, count);
                    Vec3d vortex = target.add(Math.cos(angle) * 2.6, (i % 7) * 0.32 - 1.0,
                            Math.sin(angle) * 2.6);
                    Vec3d home = new Vec3d(CursorSwarmManager.getX(i), CursorSwarmManager.getY(i),
                            CursorSwarmManager.getZ(i));
                    CursorSwarmManager.setAgentPosition(i, vortex.lerp(home, returning));
                }
            }
        } else if (active == CursorAbility.SPATIAL_DASH) {
            PlayerEntity player = client.player;
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d right = new Vec3d(-look.z, 0, look.x).normalize();
            Vec3d playerPos = new Vec3d(player.getX(), player.getY(), player.getZ());
            for (int i = 0; i < count; i++) {
                double a = client.world.getTime() * 0.35 + i * Math.PI * 2.0 / Math.max(1, count);
                double back = (i % 12) * 0.22 + 0.8;
                Vec3d p = playerPos.add(0, 0.8 + Math.sin(a) * 0.4, 0)
                        .subtract(look.multiply(back)).add(right.multiply(Math.cos(a) * 0.8));
                CursorSwarmManager.setAgentPosition(i, p);
            }
        }
        flightTicks--;
        if (flightTicks <= 0) {
            if (active == CursorAbility.METEOR)
                CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 48, 0xFF58CFFF);
            active = RadialSelection.selected();
        }
    }

    private static LivingEntity findReachTarget(MinecraftClient client, double reach) {
        if (client.player == null || client.world == null) return null;
        PlayerEntity player = client.player;
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d eye = player.getEyePos();
        Box search = player.getBoundingBox().stretch(look.multiply(reach)).expand(1.0);
        LivingEntity best = null;
        double bestDistance = reach * reach;
        for (Entity entity : client.world.getOtherEntities(player, search,
                e -> e instanceof LivingEntity living && living.isAlive())) {
            if (!(entity instanceof LivingEntity living) || !player.canSee(living)) continue;
            Vec3d delta = living.getBoundingBox().getCenter().subtract(eye);
            double distance = delta.lengthSquared();
            if (distance > bestDistance || distance < 1.0e-5) continue;
            if (delta.normalize().dotProduct(look) < 0.94) continue;
            best = living;
            bestDistance = distance;
        }
        return best;
    }

    public static Entity getTelekineticTarget() {
        return channeling && active == CursorAbility.GOD_HAND ? telekineticTarget : null;
    }

    public static boolean isHandFlightVisualActive() {
        return active == CursorAbility.HAND_FLIGHT && handFlightVisualTicks > 0 && SwarmLiftAssist.isActive();
    }

    public static void reset() {
        channeling = false;
        useWasDown = false;
        flightTicks = 0;
        cooldown = 0;
        telekineticTarget = null;
        handFlightVisualTicks = 0;
        SwarmLiftAssist.reset();
        SwarmEnergyManager.reset();
    }

    private static final class RadialSelection {
        private static CursorAbility selected() { return com.arrowclickfx.gui.RadialAbilityWheelScreen.getSelected(); }
    }
}
