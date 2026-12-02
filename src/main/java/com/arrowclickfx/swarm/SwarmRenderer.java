package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.anim.RibbonTrailRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Renders swarm agents as small glowing cubes / points in the world.
 */
public final class SwarmRenderer {

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(SwarmRenderer::render);
    }

    
    private static void render(WorldRenderContext context) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || cfg.cinematicMode) return;

        int count = CursorSwarmManager.getAgentCount();
        if (count == 0) return;

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        float time = (System.currentTimeMillis() % 100000) / 1000f;

        RibbonTrailRenderer.capture();
        RibbonTrailRenderer.render(matrices, consumers, cam, time);

        VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());

        for (int i = 0; i < count; i++) {
            double ax = CursorSwarmManager.getX(i) - cam.x;
            double ay = CursorSwarmManager.getY(i) - cam.y;
            double az = CursorSwarmManager.getZ(i) - cam.z;

            double distSq = ax * ax + ay * ay + az * az;
            if (distSq > 48 * 48) continue;

            float s = CursorSwarmManager.getSize(i);
            int col = CursorSwarmManager.getColor(i);
            float r = ((col >> 16) & 0xFF) / 255f;
            float g = ((col >> 8) & 0xFF) / 255f;
            float b = (col & 0xFF) / 255f;
            float a = ((col >> 24) & 0xFF) / 255f;
            if (a < 0.05f) a = 0.8f;

            // Velocity stretch / banking approximation via phase
            float pulse = 1f + 0.15f * (float) Math.sin(CursorSwarmManager.getPhase(i) * 2);
            float stretch = cfg.swarmBanking ? 1f + 0.25f * pulse : 1f;

            matrices.push();
            matrices.translate(ax, ay, az);
            matrices.scale(s * pulse * stretch, s * pulse, s * pulse);
            Matrix4f mat = matrices.peek().getPositionMatrix();

            line(buffer, mat, -1, -1, -1, 1, -1, -1, r, g, b, a);
            line(buffer, mat, 1, -1, -1, 1, -1, 1, r, g, b, a);
            line(buffer, mat, 1, -1, 1, -1, -1, 1, r, g, b, a);
            line(buffer, mat, -1, -1, 1, -1, -1, -1, r, g, b, a);
            line(buffer, mat, -1, 1, -1, 1, 1, -1, r, g, b, a);
            line(buffer, mat, 1, 1, -1, 1, 1, 1, r, g, b, a);
            line(buffer, mat, 1, 1, 1, -1, 1, 1, r, g, b, a);
            line(buffer, mat, -1, 1, 1, -1, 1, -1, r, g, b, a);
            line(buffer, mat, -1, -1, -1, -1, 1, -1, r, g, b, a);
            line(buffer, mat, 1, -1, -1, 1, 1, -1, r, g, b, a);
            line(buffer, mat, 1, -1, 1, 1, 1, 1, r, g, b, a);
            line(buffer, mat, -1, -1, 1, -1, 1, 1, r, g, b, a);

            matrices.pop();
        }

        if (KillDeathFxRenderer.isMemorialActive() && KillDeathFxRenderer.getDeathPos() != null) {
            Vec3d dp = KillDeathFxRenderer.getDeathPos();
            double hx = dp.x - cam.x;
            double hy = dp.y + 1.5 - cam.y;
            double hz = dp.z - cam.z;
            matrices.push();
            matrices.translate(hx, hy, hz);
            Matrix4f mat = matrices.peek().getPositionMatrix();
            int segments = 24;
            float radius = 1.8f;
            for (int i = 0; i < segments; i++) {
                float a0 = (float) (i * Math.PI * 2 / segments + time);
                float a1 = (float) ((i + 1) * Math.PI * 2 / segments + time);
                float x0 = (float) Math.cos(a0) * radius;
                float z0 = (float) Math.sin(a0) * radius;
                float x1 = (float) Math.cos(a1) * radius;
                float z1 = (float) Math.sin(a1) * radius;
                line(buffer, mat, x0, 0, z0, x1, 0, z1, 0.6f, 0.7f, 1f, 0.7f);
            }
            matrices.pop();
        }
    }

    private static void line(VertexConsumer buf, Matrix4f mat,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0);
    }
}
