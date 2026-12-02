package com.arrowclickfx.client;

import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;

/**
 * Read-only awareness helper. It never selects targets for actions or changes
 * entity state; it only reports nearby hostile mobs inside the player's view cone.
 */
public final class ThreatAwareness {
    private static HostileEntity nearest;
    private static double nearestDistance;
    private static int tickDivider;
    private static int visibleThreatCount;

    private ThreatAwareness() {}

    public static void tick(MinecraftClient client, ModConfig config) {
        if (client.player == null || client.world == null || config == null
                || !config.enabled || !config.threatWarningsEnabled) {
            nearest = null;
            visibleThreatCount = 0;
            return;
        }

        // Scan twice per second; this is a HUD hint, not a combat system.
        if (++tickDivider < 10) return;
        tickDivider = 0;

        double radius = Math.max(6.0, Math.min(100.0, config.threatWarningRadius));
        Box area = client.player.getBoundingBox().expand(radius);
        Vec3d eye = client.player.getEyePos();
        Vec3d look = client.player.getRotationVec(1.0F).normalize();
        double minDot = Math.cos(Math.toRadians(55.0));
        nearest = null;
        nearestDistance = radius;
        visibleThreatCount = 0;

        for (HostileEntity hostile : client.world.getEntitiesByClass(
                HostileEntity.class, area, entity -> entity.isAlive())) {
            Vec3d toward = hostile.getBoundingBox().getCenter().subtract(eye);
            double distance = toward.length();
            if (distance < 0.001 || distance > radius) continue;
            double facing = look.dotProduct(toward.multiply(1.0 / distance));
            if (facing < minDot || distance >= nearestDistance) continue;

            // Require an unobstructed view: blocks hide the warning candidate.
            HitResult sight = client.world.raycast(new RaycastContext(
                    eye, hostile.getBoundingBox().getCenter(),
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    client.player));
            if (sight.getType() != HitResult.Type.MISS) continue;

            visibleThreatCount++;
            if (distance < nearestDistance) {
                nearest = hostile;
                nearestDistance = distance;
            }
        }
    }

    public static boolean hasThreat() {
        return nearest != null;
    }

    public static String threatName() {
        return nearest == null ? "" : nearest.getDisplayName().getString();
    }

    public static double threatDistance() {
        return nearestDistance;
    }

    public static int visibleThreatCount() {
        return visibleThreatCount;
    }
}
