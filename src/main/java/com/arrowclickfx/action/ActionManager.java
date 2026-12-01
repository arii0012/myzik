package com.arrowclickfx.action;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.render.CursorRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Manages virtual action points that can attack, break or place.
 * Improved targeting, lifetime, safety checks and visual feedback.
 */
public class ActionManager {

    private static final List<ActionPoint> points = new ArrayList<>();
    private static long lastActionTime = 0;

    public static List<ActionPoint> getPoints() {
        return points;
    }

    public static void addPointFromCrosshair(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (points.size() >= cfg.maxActivePoints) {
            // Remove oldest
            points.remove(0);
        }

        HitResult hit = client.crosshairTarget;
        if (hit == null || client.player == null) return;

        ActionPoint point = new ActionPoint();
        point.createdAt = System.currentTimeMillis();
        point.ownerId = client.player.getUuid().toString();

        if (hit.getType() == HitResult.Type.ENTITY) {
            EntityHitResult ehr = (EntityHitResult) hit;
            point.targetEntity = ehr.getEntity();
            point.pos = ehr.getEntity().getPos().add(0, ehr.getEntity().getHeight() * 0.5, 0);
            point.type = ActionType.ATTACK;
            point.color = cfg.attackColor;
        } else if (hit.getType() == HitResult.Type.BLOCK) {
            BlockHitResult bhr = (BlockHitResult) hit;
            point.blockPos = bhr.getBlockPos();
            point.pos = Vec3d.ofCenter(bhr.getBlockPos());
            point.side = bhr.getSide();
            point.type = ActionType.BREAK_OR_PLACE;
            point.color = cfg.breakColor;
        } else {
            // Air / miss — place point in look direction
            Vec3d look = client.player.getRotationVec(1.0f);
            point.pos = client.player.getEyePos().add(look.multiply(cfg.actionRange * 0.85));
            point.type = ActionType.ATTACK;
            point.color = cfg.attackColor;
        }

        points.add(point);

        // Strong visual feedback
        double sx = client.getWindow().getScaledWidth() / 2.0;
        double sy = client.getWindow().getScaledHeight() / 2.0;
        CursorRenderer.addClick(sx, sy, point.color, true);
        CursorRenderer.addClick(sx + 8, sy - 6, point.color, false);
    }

    public static void clearPoints() {
        points.clear();
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;

        if (!cfg.enableAutomation) return;
        if (cfg.onlySingleplayer && !client.isInSingleplayer()) return;
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        long now = System.currentTimeMillis();
        if (now - lastActionTime < cfg.actionDelayMs) return;

        // Cleanup expired / dead points
        Iterator<ActionPoint> it = points.iterator();
        while (it.hasNext()) {
            ActionPoint p = it.next();
            if ((now - p.createdAt) / 1000.0 > cfg.pointLifetimeSec) {
                it.remove();
                continue;
            }
            if (p.type == ActionType.ATTACK && p.targetEntity != null) {
                if (!p.targetEntity.isAlive() || p.targetEntity.isRemoved()) {
                    it.remove();
                }
            }
        }

        if (points.isEmpty()) return;

        // Sort by priority / distance
        points.sort(Comparator.comparingDouble(p -> client.player.squaredDistanceTo(p.pos)));

        for (ActionPoint p : points) {
            double dist = client.player.getPos().distanceTo(p.pos);
            if (dist > cfg.actionRange + 1.8) continue;

            boolean acted = false;

            if (p.type == ActionType.ATTACK && cfg.autoAttack) {
                acted = tryAttack(client, p, cfg);
            } else if (p.type == ActionType.BREAK_OR_PLACE) {
                if (cfg.autoBreak) {
                    acted = tryBreak(client, p, cfg);
                }
                if (!acted && cfg.autoPlace) {
                    acted = tryPlace(client, p, cfg);
                }
            }

            if (acted) {
                lastActionTime = now;
                // Visual feedback at crosshair
                double sx = client.getWindow().getScaledWidth() / 2.0 + (Math.random() - 0.5) * 30;
                double sy = client.getWindow().getScaledHeight() / 2.0 + (Math.random() - 0.5) * 30;
                CursorRenderer.addClick(sx, sy, p.color, true);
                break; // one action per cycle for stability
            }
        }
    }

    private static boolean tryAttack(MinecraftClient client, ActionPoint p, ModConfig cfg) {
        Entity target = p.targetEntity;

        if (target == null || !target.isAlive()) {
            target = findBestTarget(client, p.pos, 2.8, cfg);
            p.targetEntity = target;
        }

        if (target instanceof LivingEntity living && living.isAlive()) {
            if (target instanceof PlayerEntity && !cfg.attackPlayers) return false;

            // Distance check from player
            if (client.player.squaredDistanceTo(target) > (cfg.actionRange + 1.0) * (cfg.actionRange + 1.0)) {
                return false;
            }

            client.interactionManager.attackEntity(client.player, living);
            client.player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private static boolean tryBreak(MinecraftClient client, ActionPoint p, ModConfig cfg) {
        if (p.blockPos == null) return false;
        if (client.world.getBlockState(p.blockPos).isAir()) return false;

        if (client.player.squaredDistanceTo(Vec3d.ofCenter(p.blockPos)) > (cfg.actionRange + 1.2) * (cfg.actionRange + 1.2)) {
            return false;
        }

        Direction dir = p.side != null ? p.side : client.player.getHorizontalFacing();
        client.interactionManager.attackBlock(p.blockPos, dir);
        client.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private static boolean tryPlace(MinecraftClient client, ActionPoint p, ModConfig cfg) {
        if (p.blockPos == null) return false;

        BlockPos placePos = p.blockPos;
        if (!client.world.getBlockState(placePos).isAir()) {
            // Try adjacent
            if (p.side != null) {
                placePos = p.blockPos.offset(p.side);
            } else {
                return false;
            }
        }

        if (client.player.squaredDistanceTo(Vec3d.ofCenter(placePos)) > (cfg.actionRange + 1.2) * (cfg.actionRange + 1.2)) {
            return false;
        }

        BlockHitResult bhr = new BlockHitResult(
                Vec3d.ofCenter(placePos),
                p.side != null ? p.side.getOpposite() : Direction.UP,
                placePos,
                false
        );

        var result = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, bhr);
        if (result.isAccepted()) {
            client.player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private static Entity findBestTarget(MinecraftClient client, Vec3d center, double radius, ModConfig cfg) {
        Box box = new Box(center.add(-radius, -radius, -radius), center.add(radius, radius, radius));
        List<Entity> list = client.world.getOtherEntities(client.player, box, e -> {
            if (!(e instanceof LivingEntity) || !e.isAlive()) return false;
            if (e instanceof PlayerEntity && !cfg.attackPlayers) return false;
            return true;
        });

        if (list.isEmpty()) return null;

        // Prefer hostiles if smart targeting is on
        if (cfg.smartTargeting && cfg.prioritizeMobs) {
            Entity bestHostile = null;
            double bestDist = Double.MAX_VALUE;
            for (Entity e : list) {
                if (e instanceof HostileEntity) {
                    double d = e.squaredDistanceTo(center);
                    if (d < bestDist) {
                        bestDist = d;
                        bestHostile = e;
                    }
                }
            }
            if (bestHostile != null) return bestHostile;
        }

        // Fallback: nearest living
        Entity nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Entity e : list) {
            double d = e.squaredDistanceTo(center);
            if (d < nearestDist) {
                nearestDist = d;
                nearest = e;
            }
        }
        return nearest;
    }

    public enum ActionType {
        ATTACK,
        BREAK_OR_PLACE
    }

    public static class ActionPoint {
        public Vec3d pos;
        public BlockPos blockPos;
        public Direction side;
        public Entity targetEntity;
        public ActionType type;
        public long createdAt;
        public int color;
        public String ownerId;
    }
}
