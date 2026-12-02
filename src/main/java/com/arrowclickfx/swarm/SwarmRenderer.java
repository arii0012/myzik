package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.util.RenderSafety;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * Procedural, mod-owned 3D cursor meshes.
 * No vanilla block states, item models, line buffers or LineWidth vertex attributes.
 */
public final class SwarmRenderer {
    private SwarmRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(SwarmRenderer::afterEntities);
    }

    private static void afterEntities(WorldRenderContext context) {
        try {
            ModConfig cfg = ArrowClickFXClient.CONFIG;
            MinecraftClient client = MinecraftClient.getInstance();
            if (cfg == null || !cfg.enabled || !cfg.swarmEnabled
                    || client.player == null || client.world == null
                    || !RenderSafety.worldReady()) return;

            MatrixStack matrices = context.matrices();
            if (matrices == null || context.consumers() == null) return;
            Vec3d camera = RenderSafety.cameraPosOrNull();
            if (camera == null) return;

            int count = Math.min(250, CursorSwarmManager.getAgentCount());
            if (count <= 0) return;

            boolean firstPerson = client.options.getPerspective().isFirstPerson();
            Vec3d look = client.player.getRotationVec(1.0f);
            float tick = client.getRenderTickCounter().getTickProgress(false);
            float time = (client.world.getTime() + tick) * 0.075f;
            float evolutionScale = SwarmEvolutionSystem.getScale(client);
            float densityScale = count > 100 ? 0.86f : 1.0f;
            SwarmVisualForm form = cfg.swarmVisualForm == null ? SwarmVisualForm.TRUE_3D : cfg.swarmVisualForm;
            SwarmVisualStyle style = cfg.swarmVisualStyle == null ? SwarmVisualStyle.CRYSTAL : cfg.swarmVisualStyle;
            VertexConsumer vertices = context.consumers().getBuffer(RenderLayers.debugQuads());

            for (int i = 0; i < count; i++) {
                double x = CursorSwarmManager.getX(i) - camera.x;
                double y = CursorSwarmManager.getY(i) - camera.y;
                double z = CursorSwarmManager.getZ(i) - camera.z;
                double distanceSq = x * x + y * y + z * z;
                if (distanceSq > 34.0 * 34.0) continue;

                if (firstPerson && distanceSq < 49.0) {
                    double inv = 1.0 / Math.sqrt(Math.max(1.0e-5, distanceSq));
                    double facing = (x * look.x + y * look.y + z * look.z) * inv;
                    if (facing > 0.30) continue;
                }

                boolean worker = CursorSwarmManager.isMiningAgent(i);
                float phase = CursorSwarmManager.getPhase(i);
                float pulse = 1.0f + 0.10f * (float) Math.sin(time * 2.0f + phase);
                float size = Math.max(0.10f, Math.min(0.30f,
                        CursorSwarmManager.getSize(i) * 2.6f * evolutionScale * densityScale));
                if (worker) size *= 1.32f;
                int color = worker ? 0xFFFFC45C : CursorSwarmManager.getColor(i);

                matrices.push();
                matrices.translate(x, y + Math.sin(time * 1.7f + phase) * 0.035, z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation(time * 0.9f + phase));
                matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) Math.sin(time + phase) * 0.20f));
                matrices.scale(size * pulse, size * pulse, size * pulse);
                drawCursor(vertices, matrices, form, style, color, phase);
                matrices.pop();
            }

            if (DeflectorDome.isShieldActive()) {
                drawShieldDome(vertices, matrices, new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()).subtract(camera),
                        client.world.getTime() * 0.006);
            }
        } catch (RuntimeException ignored) {
            // A visual failure must never take down the render thread.
        }
    }

    private static void drawCursor(VertexConsumer out, MatrixStack matrices,
                                   SwarmVisualForm form, SwarmVisualStyle style,
                                   int base, float phase) {
        float width = switch (style) {
            case MINIMAL -> 0.20f;
            case RETRO -> 0.34f;
            case AURORA, ANIME -> 0.42f;
            default -> 0.30f;
        };
        float height = style == SwarmVisualStyle.RETRO ? 0.36f : 0.48f;
        float depth = style == SwarmVisualStyle.MINIMAL ? 0.19f : 0.29f;
        int bright = shade(base, 1.35f);
        int dark = shade(base, 0.52f);

        // A custom faceted diamond body built from colored triangles.
        float[] top = {0, height, 0};
        float[] bottom = {0, -height * 0.72f, 0};
        float[] east = {width, 0, 0};
        float[] north = {0, 0, -depth};
        float[] west = {-width, 0, 0};
        float[] south = {0, 0, depth};
        triangle(out, matrices, top, east, north, bright);
        triangle(out, matrices, top, north, west, base);
        triangle(out, matrices, top, west, south, bright);
        triangle(out, matrices, top, south, east, base);
        triangle(out, matrices, bottom, north, east, dark);
        triangle(out, matrices, bottom, west, north, base);
        triangle(out, matrices, bottom, south, west, dark);
        triangle(out, matrices, bottom, east, south, base);

        if (style == SwarmVisualStyle.MINIMAL) return;

        if (style == SwarmVisualStyle.RETRO) {
            float[] left = {-0.42f, -0.04f, 0};
            float[] right = {0.42f, -0.04f, 0};
            float[] rear = {0, -0.18f, 0.30f};
            triangle(out, matrices, top, left, rear, bright);
            triangle(out, matrices, top, rear, right, base);
        } else if (style == SwarmVisualStyle.ANIME || style == SwarmVisualStyle.AURORA) {
            wing(out, matrices, -1, bright, phase);
            wing(out, matrices, 1, shade(base, 1.12f), phase);
        } else if (style == SwarmVisualStyle.SPIRIT || style == SwarmVisualStyle.ORBITAL) {
            tail(out, matrices, -1, bright, phase);
            tail(out, matrices, 1, shade(base, 1.18f), phase + 1.2f);
        } else if (style == SwarmVisualStyle.GOD_WAND) {
            float[] crown = {0, 0.68f, 0};
            triangle(out, matrices, crown, east, north, bright);
            triangle(out, matrices, crown, north, west, base);
            triangle(out, matrices, crown, west, south, bright);
            triangle(out, matrices, crown, south, east, base);
        }

        if (form == SwarmVisualForm.PARASITE) {
            for (int n = 0; n < 3; n++) {
                float side = n - 1;
                float sway = (float) Math.sin(phase * 1.8f + n) * 0.12f;
                float[] root = {side * 0.12f, -0.12f, 0.18f};
                float[] tip = {side * 0.28f + sway, -0.42f - n * 0.035f, 0.50f};
                float[] edge = {side * 0.18f + sway, -0.18f, 0.34f};
                triangle(out, matrices, root, edge, tip, dark);
            }
        } else if (form == SwarmVisualForm.GHOUL_KAGUNE) {
            for (int n = 0; n < 4; n++) {
                float side = (n - 1.5f) * 0.16f;
                float wave = (float) Math.sin(phase + n * 0.8f) * 0.10f;
                float[] root = {side * 0.35f, -0.08f, 0.12f};
                float[] mid = {side + wave, -0.30f, 0.42f};
                float[] tip = {side * 1.8f - wave, -0.12f - n * 0.04f, 0.76f};
                triangle(out, matrices, root, mid, tip, n % 2 == 0 ? bright : base);
            }
        }
    }

    private static void wing(VertexConsumer out, MatrixStack matrices, int side, int color, float phase) {
        float flutter = (float) Math.sin(phase * 2.0f) * 0.08f;
        float[] root = {side * 0.12f, 0.04f, 0};
        float[] tip = {side * 0.76f, 0.10f + flutter, 0.10f};
        float[] back = {side * 0.40f, -0.16f, 0.22f};
        triangle(out, matrices, root, tip, back, color);
        triangle(out, matrices, root, back, new float[]{side * 0.55f, -0.25f, -0.08f}, shade(color, 0.72f));
    }

    private static void tail(VertexConsumer out, MatrixStack matrices, int side, int color, float phase) {
        float bend = (float) Math.sin(phase) * 0.12f;
        float[] root = {side * 0.08f, -0.10f, 0.10f};
        float[] mid = {side * 0.28f + bend, -0.28f, 0.42f};
        float[] tip = {side * 0.18f - bend, 0.02f, 0.78f};
        triangle(out, matrices, root, mid, tip, color);
    }

    private static void drawShieldDome(VertexConsumer out, MatrixStack matrices, Vec3d center, double rotation) {
        int color = 0xA94FD8FF;
        int highlight = 0xC98CEBFF;
        int rings = 5, segments = 20;
        for (int ring = 0; ring < rings; ring++) {
            double p0 = (Math.PI * 0.5) * ring / rings;
            double p1 = (Math.PI * 0.5) * (ring + 1) / rings;
            for (int segment = 0; segment < segments; segment++) {
                double a0 = segment * Math.PI * 2.0 / segments + rotation;
                double a1 = (segment + 1) * Math.PI * 2.0 / segments + rotation;
                float[] a = domePoint(center, p0, a0);
                float[] b = domePoint(center, p0, a1);
                float[] c = domePoint(center, p1, a1);
                float[] d = domePoint(center, p1, a0);
                triangle(out, matrices, a, b, c, segment % 4 == 0 ? highlight : color);
                triangle(out, matrices, a, c, d, color);
            }
        }
    }

    private static float[] domePoint(Vec3d center, double phi, double angle) {
        double radius = 2.25 * Math.sin(phi);
        double y = 2.25 * Math.cos(phi) + 0.12;
        return new float[]{(float) (center.x + Math.cos(angle) * radius),
                (float) (center.y + y), (float) (center.z + Math.sin(angle) * radius)};
    }

    private static void triangle(VertexConsumer out, MatrixStack matrices,
                                 float[] a, float[] b, float[] c, int color) {
        var entry = matrices.peek();
        vertex(out, entry, a, color);
        vertex(out, entry, b, color);
        vertex(out, entry, c, color);
        vertex(out, entry, c, color);
    }

    private static void vertex(VertexConsumer out, MatrixStack.Entry entry, float[] p, int color) {
        out.vertex(entry, p[0], p[1], p[2]).color(color);
    }

    private static int shade(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, Math.max(0, Math.round(((argb >>> 16) & 0xFF) * factor)));
        int g = Math.min(255, Math.max(0, Math.round(((argb >>> 8) & 0xFF) * factor)));
        int b = Math.min(255, Math.max(0, Math.round((argb & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
