package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Singleplayer building assists: clutch placement and optional forward path.
 * Only uses hotbar items and restores the selected slot after the interaction tick.
 */
public final class BlueprintAssist {
    private static int cooldown;
    private static int clutchRetryCooldown;
    private static int pendingRestoreTicks;
    private static int pendingRestoreSlot = -1;
    private static int pendingSelectedSlot = -1;
    private static boolean scaffoldHeld;

    private BlueprintAssist() {}

    public static void setScaffoldHeld(boolean held) { scaffoldHeld = held; }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (cfg == null || client.player == null || client.world == null
                || client.interactionManager == null || !client.isInSingleplayer()) return;

        restoreSelectedSlot(client);
        if (clutchRetryCooldown > 0) clutchRetryCooldown--;
        if (cooldown > 0) cooldown--;

        var player = client.player;
        // Emergency clutch is independent from the optional bridge/scaffold master switch.
        // It is also checked before the building cooldown so a recent placement cannot
        // suppress a time-critical water-bucket or cobweb attempt.
        double fallSpeed = -player.getVelocity().y;
        if (fallSpeed >= cfg.clutchTriggerFallSpeed && !player.isOnGround()
                && !player.getAbilities().flying && clutchRetryCooldown == 0
                && (cfg.clutchWaterBucket || cfg.clutchCobweb)) {
            if (tryClutch(client, cfg)) {
                cooldown = 8;
                clutchRetryCooldown = 12;
                return;
            }
            clutchRetryCooldown = 6;
        }

        // Water is already a safe landing surface: do not waste blocks on scaffolding.
        if (player.isTouchingWater()) return;
        // Ordinary underfoot placement is strictly opt-in: hold Z while moving.
        if (!scaffoldHeld || cooldown > 0 || !cfg.blueprintAssistEnabled) return;
        if (cfg.blueprintForwardBridge && tryForwardBridge(client, cfg)) return;

        // While Z is held, bridge the block directly under a moving player at an edge.
        // Standing still never consumes blocks.
        Vec3d horizontalMotion = player.getVelocity();
        if (player.isOnGround() && !player.isSneaking()
                && horizontalMotion.x * horizontalMotion.x + horizontalMotion.z * horizontalMotion.z > 0.0025) {
            BlockPos underfoot = BlockPos.ofFloored(player.getX(), player.getY() - 1.0, player.getZ());
            if (client.world.getBlockState(underfoot).isAir()) {
                int slot = findBlockSlot(client);
                if (slot >= 0) {
                    for (Direction direction : Direction.values()) {
                        BlockPos anchor = underfoot.offset(direction);
                        if (!client.world.getBlockState(anchor).isAir()
                                && placeFromHotbar(client, slot, anchor, direction.getOpposite())) {
                            cooldown = 1;
                            return;
                        }
                    }
                }
            }
        }

        if (player.getVelocity().y > -0.08 || player.isOnGround() || player.getAbilities().flying) return;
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
        if (anchor != null && placeFromHotbar(client, slot, anchor, face)) cooldown = 1;
    }

    private static boolean tryClutch(MinecraftClient client, ModConfig cfg) {
        var player = client.player;
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(0, -4.5, 0);
        BlockHitResult hit = client.world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return false;

        if (cfg.clutchWaterBucket) {
            int waterSlot = findHotbarItem(client, Items.WATER_BUCKET);
            if (waterSlot >= 0 && interactWithSlot(client, waterSlot, hit)) return true;
        }
        if (cfg.clutchCobweb) {
            int webSlot = findHotbarItem(client, Items.COBWEB);
            if (webSlot >= 0 && interactWithSlot(client, webSlot, hit)) return true;
        }
        return false;
    }

    private static boolean interactWithSlot(MinecraftClient client, int slot, BlockHitResult hit) {
        var player = client.player;
        int previous = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(slot);
        try {
            ActionResult result = client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            if (result.isAccepted()) {
                scheduleRestore(previous, slot);
                return true;
            }
        } catch (Throwable ignored) {
        }
        player.getInventory().setSelectedSlot(previous);
        return false;
    }

    private static void scheduleRestore(int previous, int selected) {
        pendingRestoreSlot = previous;
        pendingSelectedSlot = selected;
        pendingRestoreTicks = 2;
    }

    private static void restoreSelectedSlot(MinecraftClient client) {
        if (pendingRestoreTicks <= 0 || client.player == null) return;
        if (--pendingRestoreTicks == 0) {
            if (client.player.getInventory().getSelectedSlot() == pendingSelectedSlot
                    && pendingRestoreSlot >= 0) {
                client.player.getInventory().setSelectedSlot(pendingRestoreSlot);
            }
            pendingRestoreSlot = -1;
            pendingSelectedSlot = -1;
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
            if (placeFromHotbar(client, slot, anchor, face)) {
                cooldown = Math.max(1, Math.min(10, cfg.blueprintBridgeIntervalTicks));
                return true;
            }
            return false;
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

    private static boolean placeFromHotbar(MinecraftClient client, int slot,
                                           BlockPos anchor, Direction face) {
        var player = client.player;
        int previous = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(slot);
        try {
            BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(anchor), face, anchor, false);
            ActionResult result = client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            if (result.isAccepted()) {
                scheduleRestore(previous, slot);
                return true;
            }
        } catch (Throwable ignored) {
        }
        player.getInventory().setSelectedSlot(previous);
        return false;
    }

    public static void reset() {
        cooldown = 0;
        clutchRetryCooldown = 0;
        pendingRestoreTicks = 0;
        pendingRestoreSlot = -1;
        pendingSelectedSlot = -1;
        scaffoldHeld = false;
    }
}
