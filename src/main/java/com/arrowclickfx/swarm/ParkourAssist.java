package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Optional singleplayer auto-jump for simple one-block obstacles. */
public final class ParkourAssist {
    private static int cooldown;

    private ParkourAssist() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg == null || !cfg.parkourAutoJump || client.player == null || client.world == null) return;
        if (!client.isInSingleplayer()) return;

        var player = client.player;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!player.isOnGround() || player.isSneaking() || player.getAbilities().flying
                || (cfg.parkourSprintOnly && !player.isSprinting())) return;

        Vec3d velocity = player.getVelocity();
        if (velocity.x * velocity.x + velocity.z * velocity.z < 0.012) return;

        Vec3d look = player.getRotationVec(1f);
        double length = Math.sqrt(look.x * look.x + look.z * look.z);
        if (length < 1.0e-4) return;
        double fx = look.x / length;
        double fz = look.z / length;

        BlockPos obstacle = BlockPos.ofFloored(
                player.getX() + fx * 0.85,
                player.getY(),
                player.getZ() + fz * 0.85);
        var obstacleState = client.world.getBlockState(obstacle);
        if (obstacleState.isAir() || obstacleState.getCollisionShape(client.world, obstacle).isEmpty()) return;
        BlockPos headSpace = obstacle.up();
        if (!client.world.getBlockState(headSpace).getCollisionShape(client.world, headSpace).isEmpty()) return;

        player.jump();
        cooldown = Math.max(3, Math.min(20, cfg.parkourJumpCooldownTicks));
    }
}
