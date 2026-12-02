package com.arrowclickfx.util;

import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/**
 * 1.21.11 lines require LineWidth on every vertex.
 */
public final class LineDrawer {

    public static final float WIDTH = 2.0f;

    private LineDrawer() {}

    public static void line(VertexConsumer buf, Matrix4f mat,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float r, float g, float b, float a) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0).lineWidth(WIDTH);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0).lineWidth(WIDTH);
    }

    public static void line(VertexConsumer buf, Matrix4f mat,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float r, float g, float b, float a, float width) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0).lineWidth(width);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0).lineWidth(width);
    }
}
