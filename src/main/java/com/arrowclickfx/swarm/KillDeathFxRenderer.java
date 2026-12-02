package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.render.CursorRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/**
 * Cinematic kill & death effects for the swarm.
 * Uses existing CursorRenderer pool for 2D bursts + simple timed state for 3D.
 */
public final class KillDeathFxRenderer {

    private static long killFxUntil = 0;
    private static Vec3d killPos = null;
    private static int killStage = 0;

    private static long deathFxUntil = 0;
    private static Vec3d deathPos = null;
    private static boolean memorial = false;

    private KillDeathFxRenderer() {}

    public static void triggerKill(Entity dead) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.swarmKillFx) return;

        killPos = new net.minecraft.util.math.Vec3d(dead.getX(), dead.getY(), dead.getZ());
        killFxUntil = System.currentTimeMillis() + 1600;
        killStage = 0;

        // 2D burst at crosshair-ish / center as feedback
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getWindow() != null) {
            double cx = client.getWindow().getScaledWidth() / 2.0;
            double cy = client.getWindow().getScaledHeight() / 2.0;
            for (int i = 0; i < 10; i++) {
                CursorRenderer.addClick(
                        cx + (Math.random() - 0.5) * 40,
                        cy + (Math.random() - 0.5) * 40,
                        0xFFFFEE55,
                        true
                );
            }
        }
    }

    public static void triggerDeath(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.swarmDeathFx) return;

        if (client.player != null) {
            deathPos = new net.minecraft.util.math.Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        }
        deathFxUntil = System.currentTimeMillis() + 12000; // memorial lasts
        memorial = true;
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        if (now > killFxUntil) {
            killPos = null;
            killStage = 0;
        } else {
            killStage = (int) ((killFxUntil - now) / 400);
        }
        if (now > deathFxUntil) {
            memorial = false;
            deathPos = null;
        }
    }

    /** Called from HUD / world render if needed */
    public static void renderOverlay(DrawContext ctx) {
        // Lightweight: flash text on kill
        long now = System.currentTimeMillis();
        if (killPos != null && now < killFxUntil) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.textRenderer != null) {
                float t = (killFxUntil - now) / 1600f;
                int alpha = (int) (t * 220);
                int col = (alpha << 24) | 0x00FFEE55;
                String msg = "§6SWARM KILL";
                int w = client.textRenderer.getWidth(msg);
                ctx.drawText(client.textRenderer, msg,
                        ctx.getScaledWindowWidth() / 2 - w / 2,
                        40, col, true);
            }
        }
    }

    public static boolean isMemorialActive() { return memorial; }
    public static Vec3d getDeathPos() { return deathPos; }
    public static Vec3d getKillPos() { return killPos; }
    public static int getKillStage() { return killStage; }
}
