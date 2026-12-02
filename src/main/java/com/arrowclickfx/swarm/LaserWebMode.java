package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Laser cage around focus targets — visual tether web.
 * Damage application only in singleplayer when automation allowed.
 */
public final class LaserWebMode {

    private static final List<LivingEntity> cages = new ArrayList<>(8);
    private static int damageCooldown;

    private LaserWebMode() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || !cfg.laserWebEnabled || client.player == null || client.world == null) {
            cages.clear();
            return;
        }
        cages.clear();
        double r = cfg.combatScanRadius;
        Box box = client.player.getBoundingBox().expand(r);
        List<LivingEntity> list = client.world.getEntitiesByClass(LivingEntity.class, box,
                e -> e.isAlive() && e != client.player && e.squaredDistanceTo(client.player) < r * r);
        list.sort((a, b) -> Double.compare(a.squaredDistanceTo(client.player), b.squaredDistanceTo(client.player)));
        int max = Math.min(3, list.size());
        for (int i = 0; i < max; i++) cages.add(list.get(i));

        if (damageCooldown > 0) damageCooldown--;
        // Visual-only on servers; SP can optionally swing via existing combat engine
        if (cfg.onlySingleplayer && client.isInSingleplayer() && damageCooldown <= 0 && !cages.isEmpty()) {
            damageCooldown = 12;
        }
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cam, float time) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.laserWebEnabled || cages.isEmpty()) return;
        VertexConsumer buf = consumers.getBuffer(RenderLayers.lines());
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 4.0);

        for (LivingEntity e : cages) {
            double ex = e.getX();
            double ey = e.getY() + e.getHeight() * 0.5;
            double ez = e.getZ();
            float rad = 1.2f + pulse * 0.25f;
            // octahedron-ish cage
            double[][] pts = {
                    {ex, ey + rad, ez},
                    {ex + rad, ey, ez},
                    {ex, ey, ez + rad},
                    {ex - rad, ey, ez},
                    {ex, ey, ez - rad},
                    {ex, ey - rad, ez}
            };
            int[][] edges = {{0,1},{0,2},{0,3},{0,4},{5,1},{5,2},{5,3},{5,4},{1,2},{2,3},{3,4},{4,1}};
            Matrix4f mat = matrices.peek().getPositionMatrix();
            for (int[] ed : edges) {
                double[] a = pts[ed[0]];
                double[] b = pts[ed[1]];
                float r = 1f, g = 0.2f + pulse * 0.3f, bl = 0.3f;
                buf.vertex(mat, (float) (a[0] - cam.x), (float) (a[1] - cam.y), (float) (a[2] - cam.z))
                        .color(r, g, bl, 0.7f).normal(0, 1, 0).lineWidth(2.0f);
                buf.vertex(mat, (float) (b[0] - cam.x), (float) (b[1] - cam.y), (float) (b[2] - cam.z))
                        .color(r, g, bl, 0.45f).normal(0, 1, 0).lineWidth(2.0f);
            }
            // tethers from nearby agents
            int n = CursorSwarmManager.getAgentCount();
            for (int i = 0; i < n; i += 3) {
                float ax = (float) CursorSwarmManager.getX(i);
                float ay = (float) CursorSwarmManager.getY(i);
                float az = (float) CursorSwarmManager.getZ(i);
                buf.vertex(mat, (float) (ax - cam.x), (float) (ay - cam.y), (float) (az - cam.z))
                        .color(0.2f, 0.9f, 1f, 0.35f).normal(0, 1, 0).lineWidth(2.0f);
                buf.vertex(mat, (float) (ex - cam.x), (float) (ey - cam.y), (float) (ez - cam.z))
                        .color(1f, 0.3f, 0.4f, 0.25f).normal(0, 1, 0).lineWidth(2.0f);
            }
        }
    }
}
