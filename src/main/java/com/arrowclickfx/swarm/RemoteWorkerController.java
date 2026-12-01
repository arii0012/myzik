package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * High-level remote expedition control.
 * Actual block breaking stays limited / singleplayer-gated.
 * Visual + targeting logic is always available.
 */
public final class RemoteWorkerController {

    public enum TaskFilter {
        ORE("Ore"),
        WOOD("Wood"),
        MOBS("Mobs"),
        LOOT("Loot"),
        ANY("Any");

        public final String label;
        TaskFilter(String label) { this.label = label; }

        public TaskFilter next() {
            TaskFilter[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    private RemoteWorkerController() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !CursorSwarmManager.isRemoteActive()) return;
        if (client.player == null || client.world == null) return;

        // Find something interesting near remote anchor / swarm center
        Vec3d center = new Vec3d(
                CursorSwarmManager.getX(0),
                CursorSwarmManager.getY(0),
                CursorSwarmManager.getZ(0)
        );

        switch (cfg.swarmRemoteTask) {
            case MOBS -> focusNearestHostile(client, center, cfg.swarmRemoteRadius);
            case LOOT -> focusNearestLoot(client, center, cfg.swarmRemoteRadius);
            case ORE, WOOD, ANY -> {
                // Visual interest only for blocks in this version
                // (real auto-mine would require deeper interaction hooks)
            }
        }
    }

    private static void focusNearestHostile(MinecraftClient client, Vec3d center, float radius) {
        World world = client.world;
        Box box = new Box(center, center).expand(radius);
        List<HostileEntity> list = world.getEntitiesByClass(HostileEntity.class, box, Living -> Living.isAlive());
        if (list.isEmpty()) return;

        HostileEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (HostileEntity e : list) {
            double d = e.squaredDistanceTo(center);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        if (best != null) {
            CursorSwarmManager.setFocusTarget(best, 3000);
        }
    }

    private static void focusNearestLoot(MinecraftClient client, Vec3d center, float radius) {
        World world = client.world;
        Box box = new Box(center, center).expand(radius);
        List<ItemEntity> list = world.getEntitiesByClass(ItemEntity.class, box, e -> !e.getStack().isEmpty());
        if (list.isEmpty()) return;

        ItemEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (ItemEntity e : list) {
            double d = e.squaredDistanceTo(center);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        if (best != null) {
            CursorSwarmManager.setFocusTarget(best, 2500);
        }
    }
}
