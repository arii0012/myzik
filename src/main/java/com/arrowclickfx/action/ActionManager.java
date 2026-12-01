package com.arrowclickfx.action;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.render.CursorRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ActionManager {

    private static final List<ActionPoint> points = new ArrayList<>();
    private static long lastActionTime = 0;

    public static void addPointFromCrosshair(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (points.size() >= cfg.maxActivePoints) {
            points.remove(0);
        }

        HitResult hit = client.crosshairTarget;
        if (hit == null) return;

        ActionPoint point = new ActionPoint();
        point.createdAt = System.currentTimeMillis();

        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockHitResult bhr = (BlockHitResult) hit;
            point.pos = Vec3d.ofCenter(bhr.getBlockPos());
            point.type = ActionType.BREAK_OR_PLACE;
        } else if (hit.getType() == HitResult.Type.ENTITY) {
            EntityHitResult ehr = (EntityHitResult) hit;
            point.targetEntity = ehr.getEntity();
            point.pos = ehr.getEntity().getPos();
            point.type = ActionType.ATTACK;
        } else {
            // Miss - use look direction at range
            Vec3d look = client.player.getRotationVec(1.0f);
            point.pos = client.player.getEyePos().add(look.multiply(cfg.actionRange));
            point.type = ActionType.ATTACK;
        }

        points.add(point);

        // Visual feedback
        double screenX = client.getWindow().getScaledWidth() / 2.0;
        double screenY = client.getWindow().getScaledHeight() / 2.0;
        CursorRenderer.addClick(screenX, screenY, cfg.attackColor, true);
    }

    public static void clearPoints() {
        points.clear();
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;

        if (!cfg.enableAutomation) return;
        if (cfg.onlySingleplayer && !client.isInSingleplayer()) return;
        if (client.player == null || client.world == null) return;

        long now = System.currentTimeMillis();
        if (now - lastActionTime < cfg.actionDelayMs) return;

        // Clean dead points
        Iterator<ActionPoint> it = points.iterator();
        while (it.hasNext()) {
            ActionPoint p = it.next();
            if (now - p.createdAt > 30000) { // 30 sec lifetime
                it.remove();
                continue;
            }

            if (p.type == ActionType.ATTACK && p.targetEntity != null) {
                if (!p.targetEntity.isAlive() || p.targetEntity.isRemoved()) {
                    it.remove();
                    continue;
                }
            }
        }

        // Perform actions
        for (ActionPoint p : points) {
            double dist = client.player.getPos().distanceTo(p.pos);
            if (dist > cfg.actionRange + 1.5) continue;

            boolean acted = false;

            if (p.type == ActionType.ATTACK && cfg.autoAttack) {
                Entity target = p.targetEntity;
                if (target == null) {
                    // Find nearest living entity near the point
                    target = findNearestTarget(client, p.pos, 2.5);
                }

                if (target instanceof LivingEntity living && living.isAlive()) {
                    // Simulate attack
                    client.interactionManager.attackEntity(client.player, living);
                    client.player.swingHand(Hand.MAIN_HAND);
                    acted = true;

                    // Visual
                    CursorRenderer.addClick(
                            client.getWindow().getScaledWidth() / 2.0 + (Math.random() - 0.5) * 40,
                            client.getWindow().getScaledHeight() / 2.0 + (Math.random() - 0.5) * 40,
                            cfg.attackColor, true
                    );
                }
            }

            if (p.type == ActionType.BREAK_OR_PLACE) {
                BlockPos bp = BlockPos.ofFloored(p.pos);

                if (cfg.autoBreak && client.world.getBlockState(bp).isSolidBlock(client.world, bp)) {
                    client.interactionManager.attackBlock(bp, client.player.getHorizontalFacing());
                    client.player.swingHand(Hand.MAIN_HAND);
                    acted = true;
                } else if (cfg.autoPlace && client.world.getBlockState(bp).isAir()) {
                    // Simple place attempt (uses current held block)
                    // Note: full reliable placing requires more code (raycast + side)
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND,
                            new BlockHitResult(p.pos, client.player.getHorizontalFacing().getOpposite(), bp, false));
                    client.player.swingHand(Hand.MAIN_HAND);
                    acted = true;
                }
            }

            if (acted) {
                lastActionTime = now;
                break; // one action per tick cycle for safety
            }
        }
    }

    private static Entity findNearestTarget(MinecraftClient client, Vec3d center, double radius) {
        Box box = new Box(center.add(-radius, -radius, -radius), center.add(radius, radius, radius));
        List<Entity> list = client.world.getOtherEntities(client.player, box,
                e -> e instanceof LivingEntity && e.isAlive() && !(e instanceof PlayerEntity));

        Entity nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (Entity e : list) {
            double d = e.getPos().squaredDistanceTo(center);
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
        public Entity targetEntity;
        public ActionType type;
        public long createdAt;
    }
}
