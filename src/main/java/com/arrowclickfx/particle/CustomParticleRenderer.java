package com.arrowclickfx.particle;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.util.RenderSafety;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class CustomParticleRenderer {

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(CustomParticleRenderer::afterEntities);
    }

    private static void afterEntities(WorldRenderContext context) {
        try {
            ModConfig cfg = ArrowClickFXClient.CONFIG;
            if (cfg == null || !cfg.particlesEnabled || cfg.cinematicMode) return;
            if (!RenderSafety.worldReady()) return;

            MatrixStack matrices = context.matrices();
            VertexConsumerProvider consumers = context.consumers();
            if (matrices == null || consumers == null) return;

            Vec3d cam = RenderSafety.cameraPosOrNull();
            if (cam == null) return;

            VertexConsumer buf = consumers.getBuffer(RenderLayers.lines());
            CustomParticleEngine.Shape shape = cfg.particleShape != null
                    ? cfg.particleShape : CustomParticleEngine.Shape.NEON_SPARKS;

            int[] idx = new int[96];
            int nIdx = 0;

            for (int i = 0; i < CustomParticleEngine.MAX; i++) {
                if (!CustomParticleEngine.isAlive(i)) continue;

                float px = CustomParticleEngine.getX(i);
                float py = CustomParticleEngine.getY(i);
                float pz = CustomParticleEngine.getZ(i);
                double dx = px - cam.x;
                double dy = py - cam.y;
                double dz = pz - cam.z;
                if (dx * dx + dy * dy + dz * dz > 48 * 48) continue;

                if (nIdx < idx.length) idx[nIdx++] = i;

                float life = CustomParticleEngine.getLifeRatio(i);
                float s = CustomParticleEngine.getSize(i) * (0.5f + life);
                int col = CustomParticleEngine.getColor(i);
                float r = ((col >> 16) & 0xFF) / 255f;
                float g = ((col >> 8) & 0xFF) / 255f;
                float b = (col & 0xFF) / 255f;
                float a = life * 0.9f;

                matrices.push();
                matrices.translate(dx, dy, dz);
                Matrix4f mat = matrices.peek().getPositionMatrix();

                switch (shape) {
                    case NEON_SPARKS -> {
                        float vx = CustomParticleEngine.getVx(i);
                        float vy = CustomParticleEngine.getVy(i);
                        float vz = CustomParticleEngine.getVz(i);
                        float len = 0.15f + s;
                        line(buf, mat, 0, 0, 0, vx * len * 8, vy * len * 8, vz * len * 8, r, g, b, a);
                    }
                    case TESLA_ARCS -> {
                        float w = s * 0.5f;
                        line(buf, mat, -w, 0, 0, w, 0, 0, r, g, b, a);
                    }
                    case SAKURA -> {
                        float w = s * 1.5f;
                        line(buf, mat, -w, 0, 0, w, 0, 0, r, g, b, a * 0.8f);
                        line(buf, mat, 0, -w * 0.4f, 0, 0, w * 0.4f, 0, r, g, b, a * 0.6f);
                    }
                    case VOID_RUNES -> {
                        float ph = CustomParticleEngine.getPhase(i);
                        float cs = (float) Math.cos(ph) * s;
                        float sn = (float) Math.sin(ph) * s;
                        line(buf, mat, -cs, -sn, 0, cs, sn, 0, r, g, b, a);
                        line(buf, mat, -sn, cs, 0, sn, -cs, 0, r * 0.7f, g, b, a * 0.7f);
                    }
                    case PLASMA_ORBS -> {
                        float w = s;
                        line(buf, mat, -w, 0, 0, w, 0, 0, r, g, b, a);
                        line(buf, mat, 0, -w, 0, 0, w, 0, r, g, b, a);
                        line(buf, mat, 0, 0, -w, 0, 0, w, r, g, b, a * 0.7f);
                    }
                    case GLITCH_PIXELS -> {
                        float w = s;
                        line(buf, mat, -w, -w, 0, w, -w, 0, r, g, b, a);
                        line(buf, mat, w, -w, 0, w, w, 0, r, g, b, a);
                        line(buf, mat, w, w, 0, -w, w, 0, r, g, b, a);
                        line(buf, mat, -w, w, 0, -w, -w, 0, r, g, b, a);
                    }
                }
                matrices.pop();
            }

            if (shape == CustomParticleEngine.Shape.TESLA_ARCS && nIdx > 1) {
                for (int a = 0; a < nIdx; a++) {
                    int ia = idx[a];
                    float ax = CustomParticleEngine.getX(ia);
                    float ay = CustomParticleEngine.getY(ia);
                    float az = CustomParticleEngine.getZ(ia);
                    for (int b = a + 1; b < nIdx; b++) {
                        int ib = idx[b];
                        float bx = CustomParticleEngine.getX(ib);
                        float by = CustomParticleEngine.getY(ib);
                        float bz = CustomParticleEngine.getZ(ib);
                        float ddx = ax - bx, ddy = ay - by, ddz = az - bz;
                        float d2 = ddx * ddx + ddy * ddy + ddz * ddz;
                        if (d2 < 2.5f * 2.5f && d2 > 0.01f) {
                            int col = CustomParticleEngine.getColor(ia);
                            float r = ((col >> 16) & 0xFF) / 255f;
                            float g = ((col >> 8) & 0xFF) / 255f;
                            float bl = (col & 0xFF) / 255f;
                            float alpha = 0.35f * CustomParticleEngine.getLifeRatio(ia);
                            Matrix4f mat = matrices.peek().getPositionMatrix();
                            buf.vertex(mat, (float) (ax - cam.x), (float) (ay - cam.y), (float) (az - cam.z))
                                    .color(r, g, bl, alpha).normal(0, 1, 0).lineWidth(2.0f);
                            buf.vertex(mat, (float) (bx - cam.x), (float) (by - cam.y), (float) (bz - cam.z))
                                    .color(r, g, bl, alpha * 0.5f).normal(0, 1, 0).lineWidth(2.0f);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void line(VertexConsumer buf, Matrix4f mat,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0).lineWidth(2.0f);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0).lineWidth(2.0f);
    }
}
