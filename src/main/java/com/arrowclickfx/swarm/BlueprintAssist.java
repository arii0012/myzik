package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Emergency bridge under feet when falling (singleplayer / creative-friendly).
 * Places from hotbar BlockItems via interaction manager when allowed.
 */
public final class BlueprintAssist {

    private static int cooldown;

    private BlueprintAssist() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.blueprintAssistEnabled) return;
        if (client.player == null || client.world == null) return;
        if (cfg.onlySingleplayer && !client.isInSingleplayer()) return;
        if (cooldown > 0) { cooldown--; return; }

        if (cfg.blueprintForwardBridge && tryForwardBridge(client, cfg)) return;

        // activate when falling fast
        if (client.player.getVelocity().y > -0.35) return;
        if (client.player.isOnGround() || client.player.getAbilities().flying) return;

        BlockPos under = BlockPos.ofFloored(client.player.getX(), client.player.getY() - 1.0, client.player.getZ());
        if (!client.world.getBlockState(under).isAir()) return;

        // find a block in hotbar
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return;

        // Only attempt place in singleplayer to avoid anti-cheat
        if (!client.isInSingleplayer()) return;

        int prev = client.player.getInventory().getSelectedSlot();
        client.player.getInventory().setSelectedSlot(slot);
        // client-side interaction: use attack/place pipeline carefully
        if (client.interactionManager != null) {
            // try place below by right-clicking against face
            client.interactionManager.interactBlock(
                    client.player,
                    net.minecraft.util.Hand.MAIN_HAND,
                    new net.minecraft.util.hit.BlockHitResult(
                            net.minecraft.util.math.Vec3d.ofCenter(under),
                            Direction.UP,
                            under.down(),
                            false
                    )
            );
        }
        client.player.getInventory().setSelectedSlot(prev);
        cooldown = 5;

    /**
     * Places a short, supported path in front of a moving player.
     * Client-side automation is intentionally restricted to singleplayer.
     */
    private static boolean tryForwardBridge(MinecraftClient client, ModConfig cfg) {
        if (client.interactionManager == null || client.player == null || client.world == null) return false;
        var player = client.player;
        if (!player.isOnGround() || player.isSneaking() || player.getAbilities().flying) return false;
        double vx = player.getVelocity().x;
        double vz = player.getVelocity().z;
        if (vx * vx + vz * vz < 0.0064) return false;

        var look = player.getRotationVec(1f);
        double length = Math.sqrt(look.x * look.x + look.z * look.z);
        if (length < 1.0e-4) return false;
        double fx = look.x / length;
        double fz = look.z / length;
        BlockPos feet = BlockPos.ofFloored(player.getX(), player.getY() - 1.0, player.getZ());

        int slot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return false;

        int distance = Math.max(1, Math.min(5, cfg.blueprintBridgeDistance));
        for (int step = 1; step <= distance; step++) {
            BlockPos target = BlockPos.ofFloored(
                    player.getX() + fx * step,
                    feet.getY(),
                    player.getZ() + fz * step
            );
            if (!client.world.getBlockState(target).isAir()) continue;

            BlockPos anchor = target.offset(Math.abs(fx) >= Math.abs(fz)
                    ? (fx >= 0 ? Direction.WEST : Direction.EAST)
                    : (fz >= 0 ? Direction.NORTH : Direction.SOUTH));
            if (client.world.getBlockState(anchor).isAir()) return false;

            int previous = player.getInventory().getSelectedSlot();
            try {
                player.getInventory().setSelectedSlot(slot);
                Direction face = Direction.fromVector(target.getX() - anchor.getX(),
                        target.getY() - anchor.getY(), target.getZ() - anchor.getZ());
                client.interactionManager.interactBlock(player, net.minecraft.util.Hand.MAIN_HAND,
                        new net.minecraft.util.hit.BlockHitResult(
                                net.minecraft.util.math.Vec3d.ofCenter(anchor), face, anchor, false));
                cooldown = Math.max(0, Math.min(10, cfg.blueprintBridgeIntervalTicks));
                return true;
            } catch (Throwable ignored) {
                return false;
            } finally {
                player.getInventory().setSelectedSlot(previous);
            }
        }
        return false;
    }
    }
}
