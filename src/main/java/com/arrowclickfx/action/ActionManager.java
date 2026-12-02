package com.arrowclickfx.action;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.render.CursorRenderer;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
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

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Manages Action Points with persistence, smart targeting and safety.
 */
public class ActionManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File POINTS_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "arrowclickfx_points.json");

    private static final List<ActionPoint> points = new ArrayList<>();
    private static long lastActionTime = 0;
    private static boolean loaded = false;

    public static List<ActionPoint> getPoints() {
        return points;
    }

    public static void reloadPoints() {
        points.clear();
        loaded = false;
        loadPoints();
    }

    public static void loadPoints() {
        if (loaded) return;
        loaded = true;
        if (!ArrowClickFXClient.CONFIG.persistPoints || !POINTS_FILE.exists()) return;

        try (FileReader reader = new FileReader(POINTS_FILE)) {
            Type listType = new TypeToken<List<ActionPointData>>(){}.getType();
            List<ActionPointData> data = GSON.fromJson(reader, listType);
            if (data != null) {
                points.clear();
                for (ActionPointData d : data) {
                    ActionPoint p = new ActionPoint();
                    p.pos = new Vec3d(d.x, d.y, d.z);
                    try {
                        p.type = ActionType.valueOf(d.type);
                    } catch (RuntimeException invalidType) {
                        continue;
                    }
                    p.color = d.color;
                    p.createdAt = System.currentTimeMillis(); // reset lifetime
                    p.ownerId = d.ownerId;
                    if (d.blockX != Integer.MIN_VALUE) {
                        p.blockPos = new BlockPos(d.blockX, d.blockY, d.blockZ);
                        p.side = Direction.values()[Math.floorMod(d.sideId, Direction.values().length)];
                    }
                    points.add(p);
                }
                System.out.println("[ArrowClickFX] Loaded " + points.size() + " points");
            }
        } catch (Exception e) {
            System.err.println("[ArrowClickFX] Failed to load points: " + e.getMessage());
        }
    }

    public static void savePoints() {
        if (!ArrowClickFXClient.CONFIG.persistPoints) return;

        try {
            List<ActionPointData> data = new ArrayList<>();
            for (ActionPoint p : points) {
                ActionPointData d = new ActionPointData();
                d.x = p.pos.x;
                d.y = p.pos.y;
                d.z = p.pos.z;
                d.type = p.type.name();
                d.color = p.color;
                d.ownerId = p.ownerId;
                if (p.blockPos != null) {
                    d.blockX = p.blockPos.getX();
                    d.blockY = p.blockPos.getY();
                    d.blockZ = p.blockPos.getZ();
                    d.sideId = p.side != null ? p.side.ordinal() : 1;
                } else {
                    d.blockX = Integer.MIN_VALUE;
                }
                data.add(d);
            }
            Files.createDirectories(POINTS_FILE.toPath().getParent());
            File tempFile = new File(POINTS_FILE.getParentFile(), POINTS_FILE.getName() + ".tmp");
            try (FileWriter writer = new FileWriter(tempFile)) {
                GSON.toJson(data, writer);
            }
            try {
                Files.move(tempFile.toPath(), POINTS_FILE.toPath(),
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tempFile.toPath(), POINTS_FILE.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            System.err.println("[ArrowClickFX] Failed to save points: " + e.getMessage());
        }
    }

    public static void addPointFromCrosshair(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (points.size() >= cfg.maxActivePoints) {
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
            point.pos = new net.minecraft.util.math.Vec3d(ehr.getEntity().getX(), ehr.getEntity().getY(), ehr.getEntity().getZ()).add(0, ehr.getEntity().getHeight() * 0.5, 0);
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
            Vec3d look = client.player.getRotationVec(1.0f);
            point.pos = client.player.getEyePos().add(look.multiply(cfg.actionRange * 0.85));
            point.type = ActionType.ATTACK;
            point.color = cfg.attackColor;
        }

        points.add(point);
        savePoints();

        // Visual feedback
        double sx = client.getWindow().getScaledWidth() / 2.0;
        double sy = client.getWindow().getScaledHeight() / 2.0;
        CursorRenderer.addClick(sx, sy, point.color, true);
        CursorRenderer.addClick(sx + 8, sy - 6, point.color, false);
    }

    public static void clearPoints() {
        points.clear();
        savePoints();
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;

        if (!loaded) loadPoints();

        if (!cfg.enableAutomation) return;
        if (cfg.onlySingleplayer && !client.isInSingleplayer()) return;
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        long now = System.currentTimeMillis();
        if (now - lastActionTime < cfg.actionDelayMs) return;

        // Cleanup
        Iterator<ActionPoint> it = points.iterator();
        boolean changed = false;
        while (it.hasNext()) {
            ActionPoint p = it.next();
            if (cfg.pointLifetimeSec > 0 && (now - p.createdAt) / 1000.0 > cfg.pointLifetimeSec) {
                it.remove();
                changed = true;
                continue;
            }
            if (p.type == ActionType.ATTACK && p.targetEntity != null) {
                if (!p.targetEntity.isAlive() || p.targetEntity.isRemoved()) {
                    it.remove();
                    changed = true;
                }
            }
        }
        if (changed) savePoints();

        if (points.isEmpty()) return;

        // Sort by distance
        points.sort(Comparator.comparingDouble(p -> client.player.squaredDistanceTo(p.pos)));

        for (ActionPoint p : points) {
            double dist = new net.minecraft.util.math.Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()).distanceTo(p.pos);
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
                // Small visual feedback on action
                double sx = client.getWindow().getScaledWidth() / 2.0;
                double sy = client.getWindow().getScaledHeight() / 2.0;
                CursorRenderer.addClick(sx, sy - 20, p.color, false);
                break; // one action per tick cycle
            }
        }
    }

    private static boolean tryAttack(MinecraftClient client, ActionPoint p, ModConfig cfg) {
        Entity target = p.targetEntity;

        // Smart retargeting
        if (cfg.smartTargeting || target == null || !target.isAlive()) {
            target = findBestTarget(client, p.pos, cfg);
            p.targetEntity = target;
        }

        if (target == null || !(target instanceof LivingEntity living) || !living.isAlive()) {
            return false;
        }

        if (target instanceof PlayerEntity && !cfg.attackPlayers) return false;
        if (cfg.prioritizeMobs && !(target instanceof HostileEntity) && !(target instanceof PlayerEntity)) {
            // Prefer hostiles if available
            Entity better = findBestTarget(client, p.pos, cfg);
            if (better instanceof HostileEntity) {
                target = better;
                p.targetEntity = better;
            }
        }

        double dist = client.player.distanceTo(target);
        if (dist > cfg.actionRange) return false;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private static Entity findBestTarget(MinecraftClient client, Vec3d center, ModConfig cfg) {
        Box box = new Box(center, center).expand(cfg.actionRange);
        List<Entity> candidates = client.world.getOtherEntities(client.player, box,
                e -> e instanceof LivingEntity living && living.isAlive() && !living.isRemoved());

        Entity best = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity e : candidates) {
            if (e instanceof PlayerEntity && !cfg.attackPlayers) continue;

            double dist = e.squaredDistanceTo(center);
            double score = dist;

            // Prioritize hostiles heavily
            if (cfg.prioritizeMobs && e instanceof HostileEntity) {
                score *= 0.35;
            }
            // Slight preference for lower health
            if (e instanceof LivingEntity living) {
                score *= (0.6 + 0.4 * (living.getHealth() / living.getMaxHealth()));
            }

            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static boolean tryBreak(MinecraftClient client, ActionPoint p, ModConfig cfg) {
        if (p.blockPos == null) return false;
        if (client.player.squaredDistanceTo(Vec3d.ofCenter(p.blockPos)) > cfg.actionRange * cfg.actionRange) return false;

        // Simple break attempt
        client.interactionManager.updateBlockBreakingProgress(p.blockPos, p.side != null ? p.side : Direction.UP);
        client.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private static boolean tryPlace(MinecraftClient client, ActionPoint p, ModConfig cfg) {
        if (p.blockPos == null || p.side == null) return false;
        if (client.player.getMainHandStack().isEmpty()) return false;

        BlockHitResult bhr = new BlockHitResult(p.pos, p.side, p.blockPos, false);
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, bhr);
        client.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    // ========== Data classes ==========

    public enum ActionType {
        ATTACK, BREAK_OR_PLACE
    }

    public static class ActionPoint {
        public Vec3d pos;
        public ActionType type = ActionType.ATTACK;
        public int color = 0xFFFF5C5C;
        public long createdAt;
        public String ownerId;
        public Entity targetEntity;
        public BlockPos blockPos;
        public Direction side;
    }

    // For JSON serialization (no Entity references)
    private static class ActionPointData {
        double x, y, z;
        String type;
        int color;
        String ownerId;
        int blockX = Integer.MIN_VALUE, blockY, blockZ;
        int sideId = 1;
    }
}
