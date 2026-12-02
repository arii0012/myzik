package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.Vec3d;

/**
 * Lightweight, non-interactive ambience for the cursor swarm.
 * Effects are cosmetic only: they never pull entities, change blocks or deal damage.
 * Particle allocation is delegated to the existing fixed-array particle pool.
 */
public final class SwarmAmbientEffects {
    private static int tick;
    private static int singularityCooldown;
    private static int stepCooldown;
    private static int environmentCooldown;
    private static int riftCooldown;

    private SwarmAmbientEffects() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg == null || client.player == null || client.world == null) return;
        tick++;
        if (singularityCooldown > 0) singularityCooldown--;
        if (stepCooldown > 0) stepCooldown--;
        if (environmentCooldown > 0) environmentCooldown--;
        if (riftCooldown > 0) riftCooldown--;

        if (!cfg.particlesEnabled || !cfg.swarmEnabled) return;
        var player = client.player;
        Vec3d pos = new Vec3d(player.getX(), player.getY(), player.getZ());
        Vec3d look = player.getRotationVec(1f);

        // A decorative gravity-well illusion. It does not affect entities or items.
        if (cfg.singularityVisualEnabled && singularityCooldown == 0) {
            Vec3d center = pos.add(look.multiply(4.0)).add(0, 1.15, 0);
            CustomParticleEngine.spawnBurst(center.x, center.y, center.z,
                    5, 0xFF9B63FF);
            singularityCooldown = 4;
        }

        // Soft neon footprints while running across the ground.
        Vec3d velocity = player.getVelocity();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        if (cfg.stepAuraEnabled && player.isOnGround() && horizontalSpeed > 0.075
                && stepCooldown == 0) {
            Vec3d back = new Vec3d(-look.x, 0, -look.z).normalize().multiply(0.34);
            CustomParticleEngine.spawnBurst(pos.x + back.x, pos.y + 0.06,
                    pos.z + back.z, 3, cfg.accentColor);
            stepCooldown = 5;
        }

        // Environmental resonance: ripples near water and tiny leaf motes.
        if (cfg.environmentalResonance && environmentCooldown == 0) {
            if (player.isTouchingWater()) {
                CustomParticleEngine.spawnBurst(pos.x, pos.y + 0.15, pos.z,
                        3, 0xFF63DFFF);
                environmentCooldown = 8;
            } else if (client.world.getBlockState(player.getBlockPos().down()).isIn(BlockTags.LEAVES)) {
                CustomParticleEngine.spawnBurst(pos.x, pos.y + 0.75, pos.z,
                        2, 0xFF9BE7A0);
                environmentCooldown = 12;
            } else if (client.world.isRaining() && tick % 8 == 0) {
                CustomParticleEngine.spawnBurst(pos.x, pos.y + 1.6, pos.z,
                        2, 0xFF83CFFF);
                environmentCooldown = 8;
            }
        }

        // A short spatial-rift afterimage when sprinting quickly; visual feedback only.
        if (cfg.dimensionalRiftEnabled && player.isSprinting()
                && horizontalSpeed > 0.16 && riftCooldown == 0) {
            Vec3d trail = pos.add(-look.x * 0.8, 0.85, -look.z * 0.8);
            CustomParticleEngine.spawnBurst(trail.x, trail.y, trail.z,
                    7, 0xFF65DFFF);
            riftCooldown = 16;
        }
    }

    public static void reset() {
        tick = 0;
        singularityCooldown = 0;
        stepCooldown = 0;
        environmentCooldown = 0;
        riftCooldown = 0;
    }
}
