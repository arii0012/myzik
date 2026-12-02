package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Singleplayer building assists: emergency safety block and optional forward path.
 * Only uses block items already present in the hotbar.
 */
public final class BlueprintAssist {
    private static int cooldown;

    private BlueprintAssist() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.blueprintAssistEnabled) return;
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        if (!client.isInSingleplayer()) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        var player = client.player;
        if (player.getVelocity().y < -cfg.clutchTriggerFallSpeed && !player.isOnGround()
                && !player.getAbilities().flying && tryClutch(client, cfg)) return;

        if (cfg.blueprintForwardBridge && tryForwardBridge(client, cfg)) return;

        if (player.getVelocity().y > -0.35 || player.isOnGround() || player.getAbilities().flying) return;

        BlockPos target = BlockPos.ofFloored(player.getX(), player.getY() - 1.0, player.getZ());
        if (!client.world.getBlockState(target).isAir()) return;

        int slot = findBlockSlot(client);
        if (slot < 0) return;

        BlockPos anchor = null;
        Direction face = Direction.UP;
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = target.offset(direction);
            if (!client.world.getBlockState(neighbour).isAir()) {
                anchor = neighbour;
                face = direction.getOpposite();
                break;
            }
        }
        if (anchor == null) return;

        placeFromHotbar(client, slot, anchor, face);
        cooldown = 5;
    }

    private static boolean tryClutch(MinecraftClient client, ModConfig cfg) {
        var player = client.player;
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(0, -4.5, 0);
        BlockHitResult hit = client.world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return false;

        int slot = -1;
        if (cfg.clutchWaterBucket) slot = findHotbarItem(client, Items.WATER_BUCKET);
        if (slot < 0 && cfg.clutchCobweb) slot = findHotbarItem(client, Items.COBWEB);
        if (slot < 0) return false;

        int previous = player.getInventory().getSelectedSlot();
        try {
            player.getInventory().setSelectedSlot(slot);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            cooldown = 12;
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            player.getInventory().setSelectedSlot(previous);
        }
    }

    private static int findHotbarItem(MinecraftClient client, Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    private static boolean tryForwardBridge(MinecraftClient client, ModConfig cfg) {
        var player = client.player;
        double vx = player.getVelocity().x;
        double vz = player.getVelocity().z;
        if (!player.isOnGround() || player.isSneaking() || player.getAbilities().flying
                || vx * vx + vz * vz < 0.0064) return false;

        Vec3d look = player.getRotationVec(1f);
        double length = Math.sqrt(look.x * look.x + look.z * look.z);
        if (length < 1.0e-4) return false;
        double fx = look.x / length;
        double fz = look.z / length;
        int y = BlockPos.ofFloored(player.getX(), player.getY() - 1.0, player.getZ()).getY();

        int slot = findBlockSlot(client);
        if (slot < 0) return false;

        int distance = Math.max(1, Math.min(5, cfg.blueprintBridgeDistance));
        for (int step = 1; step <= distance; step++) {
            BlockPos target = BlockPos.ofFloored(player.getX() + fx * step, y,
                    player.getZ() + fz * step);
            if (!client.world.getBlockState(target).isAir()) continue;

            Direction face = Math.abs(fx) >= Math.abs(fz)
                    ? (fx >= 0 ? Direction.EAST : Direction.WEST)
                    : (fz >= 0 ? Direction.SOUTH : Direction.NORTH);
            BlockPos anchor = target.offset(face.getOpposite());
            if (client.world.getBlockState(anchor).isAir()) return false;

            placeFromHotbar(client, slot, anchor, face);
            cooldown = Math.max(0, Math.min(10, cfg.blueprintBridgeIntervalTicks));
            return true;
        }
        return false;
    }

    private static int findBlockSlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) return i;
        }
        return -1;
    }

    private static void placeFromHotbar(MinecraftClient client, int slot,
                                        BlockPos anchor, Direction face) {
        var player = client.player;
        int previous = player.getInventory().getSelectedSlot();
        try {
            player.getInventory().setSelectedSlot(slot);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(anchor), face, anchor, false));
        } finally {
            player.getInventory().setSelectedSlot(previous);
        }
    }
}
