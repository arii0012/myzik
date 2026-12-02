package com.arrowclickfx.anim;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.swarm.CursorSwarmManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Smooth ribbon trails behind swarm agents using recent position history.
 * Fixed ring buffers — no per-frame allocation.
 */
public final class RibbonTrailRenderer {

    private static final int AGENTS = CursorSwarmManager.MAX_AGENTS;
    private static final int HIST = 12;

    private static final double[][] hx = new double[AGENTS][HIST];
    private static final double[][] hy = new double[AGENTS][HIST];
    private static final double[][] hz = new double[AGENTS][HIST];
    private static final int[] head = new int[AGENTS];
    private static final boolean[] filled = new boolean[AGENTS];

    private RibbonTrailRenderer() {}

    public static void capture() {
        int n = CursorSwarmManager.getAgentCount();
        for (int i = 0; i < n; i++) {
            int h = head[i];
            hx[i][h] = CursorSwarmManager.getX(i);
            hy[i][h] = CursorSwarmManager.getY(i);
            hz[i][h] = CursorSwarmManager.getZ(i);
            head[i] = (h + 1) % HIST;
            filled[i] = true;
        }
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cam, float time) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.swarmRibbonTrails) return;

        VertexConsumer buf = consumers.getBuffer(RenderLayers.lines());
        int n = CursorSwarmManager.getAgentCount();
        int[] gradient = cfg.masterTheme != null ? cfg.masterTheme.gradient : new int[]{cfg.accentColor};

        for (int i = 0; i < n; i++) {
            if (!filled[i]) continue;
            int h = head[i];
            double px = hx[i][(h - 1 + HIST) % HIST];
            double py = hy[i][(h - 1 + HIST) % HIST];
            double pz = hz[i][(h - 1 + HIST) % HIST];

            for (int s = 1; s < HIST; s++) {
                int idx = (h - 1 - s + HIST * 2) % HIST;
                double cx = hx[i][idx];
                double cy = hy[i][idx];
                double cz = hz[i][idx];

                float t = 1f - (float) s / HIST;
                int col = AnimationEngine.gradientWave((float) i / n + t * 0.2f, time, gradient);
                int a = (int) (t * t * 180);
                float r = ((col >> 16) & 0xFF) / 255f;
                float g = ((col >> 8) & 0xFF) / 255f;
                float b = (col & 0xFF) / 255f;
                float af = a / 255f;

                matrices.push();
                Matrix4f mat = matrices.peek().getPositionMatrix();
                float x1 = (float) (px - cam.x);
                float y1 = (float) (py - cam.y);
                float z1 = (float) (pz - cam.z);
                float x2 = (float) (cx - cam.x);
                float y2 = (float) (cy - cam.y);
                float z2 = (float) (cz - cam.z);
                buf.vertex(mat, x1, y1, z1).color(r, g, b, af).normal(0, 1, 0);
                buf.vertex(mat, x2, y2, z2).color(r, g, b, af * 0.7f).normal(0, 1, 0);
                matrices.pop();

                px = cx; py = cy; pz = cz;
            }
        }
    }

    public static void reset() {
        for (int i = 0; i < AGENTS; i++) {
            head[i] = 0;
            filled[i] = false;
        }
    }
}
