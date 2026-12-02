package com.arrowclickfx.render;

import com.arrowclickfx.util.RenderSafety;

import com.arrowclickfx.action.ActionManager;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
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
 * 3D markers for Action Points. Uses AFTER_ENTITIES + lines.
 */
public final class WorldMarkers {

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldMarkers::render);
    }

    private static void render(WorldRenderContext context) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.enabled || cfg.cinematicMode) return;
        if (ActionManager.getPoints().isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        Vec3d cam = RenderSafety.cameraPosOrNull();
        if (cam == null) return;
        float time = (System.currentTimeMillis() % 100000) / 1000f;

        for (ActionManager.ActionPoint point : ActionManager.getPoints()) {
            if (point.pos == null) continue;

            double x = point.pos.x - cam.x;
            double y = point.pos.y - cam.y;
            double z = point.pos.z - cam.z;

            double distSq = x * x + y * y + z * z;
            if (distSq > 64 * 64) continue;

            matrices.push();
            matrices.translate(x, y + Math.sin(time * 2.5 + point.pos.x) * 0.12, z);
            matrices.scale(0.32f, 0.32f, 0.32f);

            Matrix4f matrix = matrices.peek().getPositionMatrix();
            VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());

            int color = point.color != 0 ? point.color : cfg.accentColor;
            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >> 8) & 0xFF) / 255f;
            float b = (color & 0xFF) / 255f;
            float a = 0.9f;

            // Wire cube
            line(buffer, matrix, -1, -1, -1,  1, -1, -1, r, g, b, a);
            line(buffer, matrix,  1, -1, -1,  1, -1,  1, r, g, b, a);
            line(buffer, matrix,  1, -1,  1, -1, -1,  1, r, g, b, a);
            line(buffer, matrix, -1, -1,  1, -1, -1, -1, r, g, b, a);

            line(buffer, matrix, -1,  1, -1,  1,  1, -1, r, g, b, a);
            line(buffer, matrix,  1,  1, -1,  1,  1,  1, r, g, b, a);
            line(buffer, matrix,  1,  1,  1, -1,  1,  1, r, g, b, a);
            line(buffer, matrix, -1,  1,  1, -1,  1, -1, r, g, b, a);

            line(buffer, matrix, -1, -1, -1, -1,  1, -1, r, g, b, a);
            line(buffer, matrix,  1, -1, -1,  1,  1, -1, r, g, b, a);
            line(buffer, matrix,  1, -1,  1,  1,  1,  1, r, g, b, a);
            line(buffer, matrix, -1, -1,  1, -1,  1,  1, r, g, b, a);

            matrices.pop();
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
