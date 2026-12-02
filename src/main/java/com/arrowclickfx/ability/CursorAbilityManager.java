package com.arrowclickfx.ability;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.swarm.CursorSwarmManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** Drives the first four cursor-based abilities using the existing swarm renderer. */
public final class CursorAbilityManager {
    private static final int CAPACITY = 250;
    private static final float[] progress = new float[CAPACITY];
    private static final float[] velocityX = new float[CAPACITY];
    private static final float[] velocityY = new float[CAPACITY];
    private static final float[] velocityZ = new float[CAPACITY];

    private static boolean useWasDown;
    private static boolean channeling;
    private static CursorAbility active = CursorAbility.DOMINION;
    private static Vec3d target = Vec3d.ZERO;
    private static int flightTicks;
    private static int cooldown;

    private CursorAbilityManager() {}

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null || !ArrowClickFXClient.CONFIG.swarmEnabled) {
            channeling = false;
            useWasDown = false;
            return;
        }

        SwarmEnergyManager.tick();
        if (cooldown > 0) cooldown--;

        boolean down = ArrowClickFXClient.abilityUseKey != null && ArrowClickFXClient.abilityUseKey.isPressed();
        if (down && !useWasDown && cooldown == 0) begin(client);
        if (down && channeling) updateChannel(client);
        if (!down && useWasDown && channeling) end(client);
        useWasDown = down;

        if (flightTicks > 0) updateFlight(client);
    }

    private static void begin(MinecraftClient client) {
        active = RadialSelection.selected();
        if (active == CursorAbility.DOMINION || active == CursorAbility.SKY_BRIDGE) {
            if (!SwarmEnergyManager.spend(0.35f)) return;
            channeling = true;
            return;
        }
        if (!SwarmEnergyManager.spend(active.cost)) return;

        PlayerEntity player = client.player;
        Vec3d look = player.getRotationVec(1.0f).normalize();
        if (active == CursorAbility.METEOR) {
            target = client.crosshairTarget instanceof BlockHitResult hit
                    ? Vec3d.ofCenter(hit.getBlockPos()) : player.getEyePos().add(look.multiply(24.0));
            flightTicks = 48;
            for (int i = 0; i < CAPACITY; i++) progress[i] = 0.0f;
        } else if (active == CursorAbility.SPATIAL_DASH) {
            player.setVelocity(look.multiply(1.45).add(0.0, 0.18, 0.0));
            flightTicks = 18;
            for (int i = 0; i < CAPACITY; i++) progress[i] = 0.0f;
            CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.9, player.getZ(), 28, 0xFFBDEEFF);
        } else {
            // Abilities 5–7 are wired in the follow-up phase.
            cooldown = 8;
        }
    }

    private static void updateChannel(MinecraftClient client) {
        PlayerEntity player = client.player;
        int count = Math.min(CAPACITY, CursorSwarmManager.getAgentCount());
        if (active == CursorAbility.DOMINION) {
            if (!SwarmEnergyManager.spend(0.035f)) { channeling = false; return; }
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d right = new Vec3d(-look.z, 0.0, look.x).normalize();
            double t = (client.world.getTime() % 24000L) * 0.055;
            for (int i = 0; i < count; i++) {
                double a = t + i * Math.PI * 2.0 / Math.max(1, count);
                double radius = 2.15 + 0.12 * Math.sin(a * 3.0);
                Vec3d p = new Vec3d(player.getX(), player.getY(), player.getZ()).add(0, 1.05, 0)
                        .add(right.multiply(Math.cos(a) * radius))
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
                Vec3d p = new Vec3d(player.getX(), player.getY(), player.getZ()).add(0, -0.65 + (i % 7) * 0.13, 0)
                        .add(Math.cos(a) * radius, 0, Math.sin(a) * radius)
                        .add(look.multiply((i % 9) * 0.05));
                CursorSwarmManager.setAgentPosition(i, p);
            }
            Vec3d v = player.getVelocity();
            player.setVelocity(v.x * 0.88, Math.max(0.48, v.y), v.z * 0.88);
            if (client.world.getTime() % 5 == 0) {
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() - 0.2, player.getZ(), 3, 0xFF72DFFF);
            }
        }
    }

    private static void end(MinecraftClient client) {
        channeling = false;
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
        }
        cooldown = 8;
    }

    private static void updateFlight(MinecraftClient client) {
        int count = Math.min(CAPACITY, CursorSwarmManager.getAgentCount());
        if (active == CursorAbility.DOMINION) {
            for (int i = 0; i < count; i++) {
                progress[i] += 1.0f;
                double x = CursorSwarmManager.getX(i) + velocityX[i];
                double y = CursorSwarmManager.getY(i) + velocityY[i];
                double z = CursorSwarmManager.getZ(i) + velocityZ[i];
                CursorSwarmManager.setAgentPosition(i, new Vec3d(x, y, z));
            }
        } else if (active == CursorAbility.METEOR) {
            float t = 1.0f - flightTicks / 48.0f;
            Vec3d start = target.add(0, 30, 0);
            for (int i = 0; i < count; i++) {
                double angle = i * Math.PI * 2.0 / Math.max(1, count);
                double spread = 1.8 * (1.0 - t);
                Vec3d p = start.add(Math.cos(angle) * spread, -t * 30.0, Math.sin(angle) * spread);
                CursorSwarmManager.setAgentPosition(i, p);
            }
            if (flightTicks == 1) {
                CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 64, 0xFF83DFFF);
                CustomParticleEngine.spawnBurst(target.x, target.y + 0.4, target.z, 36, 0xFFFFFFFF);
                if (client.interactionManager != null && client.player != null) {
                    Box impact = new Box(target.x - 4.0, target.y - 2.0, target.z - 4.0,
                            target.x + 4.0, target.y + 3.0, target.z + 4.0);
                    for (HostileEntity hostile : client.world.getEntitiesByClass(HostileEntity.class, impact,
                            entity -> entity.isAlive())) {
                        client.interactionManager.attackEntity(client.player, hostile);
                    }
                }
            }
        } else if (active == CursorAbility.SPATIAL_DASH) {
            PlayerEntity player = client.player;
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d right = new Vec3d(-look.z, 0, look.x).normalize();
            for (int i = 0; i < count; i++) {
                double a = client.world.getTime() * 0.35 + i * Math.PI * 2.0 / Math.max(1, count);
                double back = (i % 12) * 0.22 + 0.8;
                Vec3d p = new Vec3d(player.getX(), player.getY(), player.getZ()).add(0, 0.8 + Math.sin(a) * 0.4, 0)
                        .subtract(look.multiply(back)).add(right.multiply(Math.cos(a) * 0.8));
                CursorSwarmManager.setAgentPosition(i, p);
            }
        }
        flightTicks--;
        if (flightTicks <= 0) {
            if (active == CursorAbility.METEOR) {
                CustomParticleEngine.spawnBurst(target.x, target.y, target.z, 48, 0xFF58CFFF);
            }
            active = RadialSelection.selected();
        }
    }

    public static void reset() {
        channeling = false;
        useWasDown = false;
        flightTicks = 0;
        cooldown = 0;
        SwarmEnergyManager.reset();
    }

    /** Avoid a GUI dependency in the simulation layer. */
    private static final class RadialSelection {
        private static CursorAbility selected() {
            return com.arrowclickfx.gui.RadialAbilityWheelScreen.getSelected();
        }
    }
}
