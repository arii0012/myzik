package com.arrowclickfx.render;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class CursorRenderer {

    private static final List<Arrow> arrows = new ArrayList<>();
    private static final Random random = new Random();

    public static void addClick(double x, double y, int color, boolean isLeft) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.showVisuals) return;

        float size = cfg.arrowSize;
        float life = cfg.arrowLifetime;

        // Chaotic mode adds extra arrows
        int count = 1;
        if ("CHAOTIC".equals(cfg.preset)) {
            count = 3 + random.nextInt(4);
        } else if ("RAINBOW".equals(cfg.preset)) {
            count = 2;
        }

        for (int i = 0; i < count; i++) {
            float offsetX = (random.nextFloat() - 0.5f) * 18f;
            float offsetY = (random.nextFloat() - 0.5f) * 18f;
            float rot = cfg.randomRotation ? (random.nextFloat() * 40f - 20f) : 0f;

            arrows.add(new Arrow(
                    (float) x + offsetX,
                    (float) y + offsetY,
                    color,
                    size * (0.85f + random.nextFloat() * 0.3f),
                    life,
                    rot
            ));
        }

        // Limit
        while (arrows.size() > cfg.maxArrows) {
            arrows.remove(0);
        }
    }

    public static void clearAll() {
        arrows.clear();
    }

    public static void render(DrawContext context, float tickDelta) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.showVisuals || arrows.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        Iterator<Arrow> it = arrows.iterator();
        while (it.hasNext()) {
            Arrow a = it.next();
            a.age += tickDelta * 0.05f * cfg.fadeSpeed;

            if (a.age >= a.maxLife) {
                it.remove();
                continue;
            }

            float progress = a.age / a.maxLife;
            float alpha = 1.0f - progress;
            alpha = MathHelper.clamp(alpha, 0f, 1f);

            // Slight scale down as it fades
            float scale = a.size * (1.0f - progress * 0.35f);

            int color = applyAlpha(a.color, alpha * cfg.trailOpacity);

            // Draw a simple arrow shape using filled rectangles (clean & fast)
            drawArrow(context, a.x, a.y, scale, a.rotation, color);
        }
    }

    private static void drawArrow(DrawContext ctx, float x, float y, float scale, float rotation, int color) {
        // Simple but recognizable arrow (pointer style)
        // We use multiple small filled rects to approximate an arrow

        int s = (int) (8 * scale);
        int half = s / 2;

        // Shaft
        ctx.fill((int) x - 1, (int) y - half, (int) x + 1, (int) y + half + 2, color);

        // Head (triangle approximation)
        for (int i = 0; i < half; i++) {
            int w = half - i;
            ctx.fill((int) x - w, (int) y - half + i, (int) x + w, (int) y - half + i + 1, color);
        }
    }

    private static int applyAlpha(int color, float alpha) {
        int a = (int) (((color >> 24) & 0xFF) * alpha);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static class Arrow {
        public float x, y;
        public int color;
        public float size;
        public float maxLife;
        public float age = 0f;
        public float rotation;

        public Arrow(float x, float y, int color, float size, float maxLife, float rotation) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.size = size;
            this.maxLife = maxLife;
            this.rotation = rotation;
        }
    }
}
