package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Records player path for ~5 seconds and replays as ghost trail cursors.
 */
public final class EchoGhostReplay {

    private static final int CAP = 100; // ~5s at 20tps
    private static final double[] rx = new double[CAP];
    private static final double[] ry = new double[CAP];
    private static final double[] rz = new double[CAP];
    private static int head = 0;
    private static int size = 0;

    private static boolean replaying;
    private static int playIndex;
    private static double offsetX = 2.0;
    private static double offsetZ = 0.0;

    private EchoGhostReplay() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.echoGhostEnabled || client.player == null) return;

        // always record
        rx[head] = client.player.getX();
        ry[head] = client.player.getY();
        rz[head] = client.player.getZ();
        head = (head + 1) % CAP;
        if (size < CAP) size++;

        if (replaying) {
            playIndex++;
            if (playIndex >= size) {
                replaying = false;
                playIndex = 0;
            }
        }
    }

    public static void triggerReplay(MinecraftClient client) {
        if (size < 10) return;
        replaying = true;
        playIndex = 0;
        // offset to the right of look
        if (client.player != null) {
            Vec3d look = client.player.getRotationVec(1f);
            offsetX = -look.z * 2.0;
            offsetZ = look.x * 2.0;
        }
    }

    public static boolean isReplaying() { return replaying; }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cam) {
        if (!replaying || size < 2) return;
        VertexConsumer buf = consumers.getBuffer(RenderLayers.lines());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        int start = (head - size + CAP) % CAP;
        for (int i = 1; i < size; i++) {
            int a = (start + i - 1) % CAP;
            int b = (start + i) % CAP;
            float t = (float) i / size;
            // only draw "playback head" window
            if (i > playIndex) break;
            float alpha = 0.25f + 0.5f * t;
            buf.vertex(mat, (float) (rx[a] + offsetX - cam.x), (float) (ry[a] - cam.y), (float) (rz[a] + offsetZ - cam.z))
                    .color(0.6f, 0.9f, 1f, alpha).normal(0, 1, 0).lineWidth(2.0f);
            buf.vertex(mat, (float) (rx[b] + offsetX - cam.x), (float) (ry[b] - cam.y), (float) (rz[b] + offsetZ - cam.z))
                    .color(0.6f, 0.9f, 1f, alpha * 0.8f).normal(0, 1, 0).lineWidth(2.0f);
        }
    }
}
