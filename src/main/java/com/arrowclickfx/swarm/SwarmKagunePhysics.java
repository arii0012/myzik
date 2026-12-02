package com.arrowclickfx.swarm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Four light Verlet-style Rinkaku chains. Simulation is fixed-size and allocation-light. */
public final class SwarmKagunePhysics {
    private static final int CHAINS = 4;
    private static final int POINTS = 13;
    private static final Vec3d[][] points = new Vec3d[CHAINS][POINTS];
    private static final Vec3d[][] previous = new Vec3d[CHAINS][POINTS];
    private static boolean initialized;

    private SwarmKagunePhysics() {}

    public static void reset() { initialized = false; }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        Vec3d back = client.player.getRotationVec(1.0f);
        back = new Vec3d(-back.x, 0, -back.z);
        if (back.lengthSquared() < 1.0e-5) back = new Vec3d(0, 0, 1);
        back = back.normalize();
        Vec3d side = new Vec3d(-back.z, 0, back.x);
        Vec3d root = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()).add(0, 1.15, 0);
        LivingEntity target = CursorSwarmManager.getFocusTarget() instanceof LivingEntity living && living.isAlive()
                ? living : null;
        Vec3d aim = target == null ? client.player.getEyePos().add(client.player.getRotationVec(1.0f).multiply(5.0))
                : new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getHeight() * 0.55, 0);

        for (int c = 0; c < CHAINS; c++) {
            double sideSign = (c % 2 == 0 ? -1 : 1);
            double heightSign = c < 2 ? 1 : -1;
            Vec3d anchor = root.add(side.multiply(sideSign * 0.34)).add(0, heightSign * 0.18, 0);
            if (!initialized) {
                for (int j = 0; j < POINTS; j++) {
                    Vec3d p = anchor.add(back.multiply(j * 0.34)).add(0, Math.sin(j * 0.35 + c) * 0.08, 0);
                    points[c][j] = p;
                    previous[c][j] = p;
                }
                continue;
            }
            Vec3d tipTarget = target == null
                    ? anchor.add(back.multiply(3.2 + c * 0.25)).add(side.multiply(sideSign * 0.85))
                    : aim;
            for (int j = 1; j < POINTS; j++) {
                Vec3d current = points[c][j];
                Vec3d old = previous[c][j];
                Vec3d velocity = current.subtract(old).multiply(0.88);
                previous[c][j] = current;
                double wave = Math.sin(client.world.getTime() * 0.22 + j * 0.52 + c) * 0.018;
                Vec3d desired = anchor.add(back.multiply(j * 0.30))
                        .add(side.multiply(sideSign * (0.12 + j * 0.045)))
                        .add(0, Math.sin(j * 0.42 + c) * 0.12 + wave, 0);
                if (target != null) desired = desired.lerp(tipTarget, (double) j / (POINTS - 1));
                Vec3d next = current.add(velocity).lerp(desired, target == null ? 0.12 : 0.28);
                points[c][j] = next;
            }
            points[c][0] = anchor;
            double segmentLength = target == null ? 0.31 : 0.38;
            for (int pass = 0; pass < 3; pass++) {
                points[c][0] = anchor;
                for (int j = 1; j < POINTS; j++) {
                    Vec3d delta = points[c][j].subtract(points[c][j - 1]);
                    double len = Math.max(1.0e-5, delta.length());
                    Vec3d corrected = points[c][j - 1].add(delta.multiply(segmentLength / len));
                    points[c][j] = corrected.lerp(points[c][j], 0.16);
                }
            }
        }
        initialized = true;
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camera, float time) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!initialized || client.player == null) return;
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        matrices.push();
        Matrix4f mat = matrices.peek().getPositionMatrix();
        for (int c = 0; c < CHAINS; c++) {
            for (int j = 1; j < POINTS; j++) {
                Vec3d a = points[c][j - 1], b = points[c][j];
                float taper = 1.0f - j / (float) POINTS;
                float red = 0.28f + taper * 0.55f;
                float green = 0.015f + 0.025f * (float) Math.sin(time * 4 + j);
                float blue = 0.035f;
                Vec3d segment = b.subtract(a);
                Vec3d lateral = new Vec3d(-segment.z, 0.0, segment.x);
                if (lateral.lengthSquared() < 1.0e-5) lateral = new Vec3d(1.0, 0.0, 0.0);
                lateral = lateral.normalize().multiply(0.035 + taper * 0.045);
                Vec3d aL = a.add(lateral), bL = b.add(lateral);
                Vec3d aR = a.subtract(lateral), bR = b.subtract(lateral);
                // Paired rails plus cross braces turn each chain into a tapered ribbon-like 3D tendril.
                line(lines, mat, aL.subtract(camera), bL.subtract(camera), red, green, blue, 0.90f);
                line(lines, mat, aR.subtract(camera), bR.subtract(camera), red, green, blue, 0.90f);
                line(lines, mat, aL.subtract(camera), aR.subtract(camera), 1.0f, 0.10f, 0.14f, 0.64f);
                line(lines, mat, bL.subtract(camera), bR.subtract(camera), 1.0f, 0.10f, 0.14f, 0.64f);
                if (j % 2 == 0) {
                    Vec3d pulse = b.add(0, 0.035 * Math.sin(time * 5 + j + c), 0);
                    line(lines, mat, b.subtract(camera), pulse.subtract(camera), 1.0f, 0.08f, 0.12f, 0.85f);
                }
                if (j == POINTS - 1) {
                    double radius = 0.075;
                    for (int k = 0; k < 8; k++) {
                        double t0 = k * Math.PI / 4.0 + time * 0.8;
                        double t1 = (k + 1) * Math.PI / 4.0 + time * 0.8;
                        Vec3d p0 = b.add(Math.cos(t0) * radius, Math.sin(t0) * radius, 0);
                        Vec3d p1 = b.add(Math.cos(t1) * radius, Math.sin(t1) * radius, 0);
                        line(lines, mat, p0.subtract(camera), p1.subtract(camera), 1.0f, 0.18f, 0.24f, 0.90f);
                    }
                }
            }
        }
        matrices.pop();
    }

    private static void line(VertexConsumer out, Matrix4f mat, Vec3d a, Vec3d b,
                             float r, float g, float blue, float alpha) {
        out.vertex(mat, (float) a.x, (float) a.y, (float) a.z).color(r, g, blue, alpha).normal(0, 1, 0);
        out.vertex(mat, (float) b.x, (float) b.y, (float) b.z).color(r, g, blue, alpha).normal(0, 1, 0);
    }
}
