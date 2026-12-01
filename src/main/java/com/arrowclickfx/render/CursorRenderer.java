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

/**
 * High-performance, visually rich cursor/arrow renderer.
 * Uses object pooling, smooth animations, glow, ripples and multiple styles.
 */
public class CursorRenderer {

    private static final int POOL_SIZE = 256;
    private static final List<Arrow> active = new ArrayList<>(128);
    private static final List<Arrow> pool = new ArrayList<>(POOL_SIZE);
    private static final List<Ripple> ripples = new ArrayList<>(32);
    private static final Random random = new Random();

    private static long lastFpsCheck = 0;
    private static boolean lowFpsMode = false;

    static {
        for (int i = 0; i < POOL_SIZE; i++) {
            pool.add(new Arrow());
        }
    }

    public static void addClick(double x, double y, int color, boolean isLeft) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.showVisuals) return;

        updateFpsMode();

        int count = getArrowCountForPreset(cfg);
        if (lowFpsMode) count = Math.max(1, count / 2);

        for (int i = 0; i < count; i++) {
            Arrow a = obtain();
            if (a == null) break;

            float spread = "CHAOTIC".equals(cfg.preset) ? 22f : ("CYBER".equals(cfg.preset) ? 14f : 9f);
            a.x = (float) x + (random.nextFloat() - 0.5f) * spread;
            a.y = (float) y + (random.nextFloat() - 0.5f) * spread;
            a.color = applyPresetColor(color, cfg, i);
            a.size = cfg.arrowSize * (0.82f + random.nextFloat() * 0.35f);
            a.maxLife = cfg.arrowLifetime * (0.85f + random.nextFloat() * 0.3f);
            a.age = 0f;
            a.rotation = cfg.randomRotation ? (random.nextFloat() * 50f - 25f) : 0f;
            a.vx = (random.nextFloat() - 0.5f) * 0.6f;
            a.vy = (random.nextFloat() - 0.5f) * 0.6f;
            a.style = cfg.arrowStyle;
            active.add(a);
        }

        if (cfg.enableRipple && !lowFpsMode) {
            ripples.add(new Ripple((float) x, (float) y, color, 0.55f));
        }

        // Hard limit
        while (active.size() > cfg.maxArrows) {
            recycle(active.remove(0));
        }
    }

    public static void clearAll() {
        for (Arrow a : active) recycle(a);
        active.clear();
        ripples.clear();
    }

    public static void render(DrawContext context, float tickDelta) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.showVisuals) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        // Update + render arrows
        Iterator<Arrow> it = active.iterator();
        while (it.hasNext()) {
            Arrow a = it.next();
            a.age += tickDelta * 0.05f * cfg.fadeSpeed;

            // Light drift
            a.x += a.vx * tickDelta;
            a.y += a.vy * tickDelta;
            a.vx *= 0.92f;
            a.vy *= 0.92f;

            if (a.age >= a.maxLife) {
                it.remove();
                recycle(a);
                continue;
            }

            float progress = a.age / a.maxLife;
            float alpha = (1.0f - progress);
            alpha = alpha * alpha; // ease-out
            alpha = MathHelper.clamp(alpha, 0f, 1f);

            float scale = a.size * (1.0f - progress * 0.4f);
            int col = applyAlpha(a.color, alpha * cfg.trailOpacity);

            // Glow layer
            if (cfg.enableGlow && !lowFpsMode) {
                int glowCol = applyAlpha(a.color, alpha * cfg.glowStrength * 0.45f);
                drawArrow(context, a.x, a.y, scale * 1.45f, a.rotation, glowCol, a.style);
            }

            // Main arrow
            drawArrow(context, a.x, a.y, scale, a.rotation, col, a.style);
        }

        // Ripples
        Iterator<Ripple> rit = ripples.iterator();
        while (rit.hasNext()) {
            Ripple r = rit.next();
            r.age += tickDelta * 0.05f;
            if (r.age >= r.maxLife) {
                rit.remove();
                continue;
            }
            float p = r.age / r.maxLife;
            float radius = 6f + p * 28f;
            float a = (1f - p) * 0.55f;
            int col = applyAlpha(r.color, a);
            drawCircleOutline(context, r.x, r.y, radius, col, 2);
        }
    }

    // ========== Drawing ==========

    private static void drawArrow(DrawContext ctx, float x, float y, float scale, float rotation, int color, int style) {
        int s = Math.max(4, (int) (9 * scale));

        if (style == 2) { // Bold
            // Thick shaft
            ctx.fill((int) x - 2, (int) y - s / 2, (int) x + 2, (int) y + s / 2 + 3, color);
            // Large head
            for (int i = 0; i < s / 2 + 2; i++) {
                int w = (s / 2 + 2) - i;
                ctx.fill((int) x - w, (int) y - s / 2 + i - 1, (int) x + w, (int) y - s / 2 + i + 1, color);
            }
        } else if (style == 1) { // Classic pointer
            // Shaft
            ctx.fill((int) x - 1, (int) y - s / 2 + 2, (int) x + 1, (int) y + s / 2 + 2, color);
            // Head
            for (int i = 0; i < s / 2; i++) {
                int w = s / 2 - i;
                ctx.fill((int) x - w, (int) y - s / 2 + i, (int) x + w + 1, (int) y - s / 2 + i + 1, color);
            }
            // Small tip accent
            ctx.fill((int) x - 1, (int) y - s / 2 - 1, (int) x + 2, (int) y - s / 2 + 1, color);
        } else { // Simple
            ctx.fill((int) x - 1, (int) y - s / 2, (int) x + 1, (int) y + s / 2, color);
            ctx.fill((int) x - s / 3, (int) y - s / 2, (int) x + s / 3, (int) y - s / 2 + 3, color);
        }
    }

    private static void drawCircleOutline(DrawContext ctx, float cx, float cy, float radius, int color, int thickness) {
        int segments = 20;
        for (int i = 0; i < segments; i++) {
            double angle1 = 2 * Math.PI * i / segments;
            double angle2 = 2 * Math.PI * (i + 1) / segments;
            int x1 = (int) (cx + Math.cos(angle1) * radius);
            int y1 = (int) (cy + Math.sin(angle1) * radius);
            int x2 = (int) (cx + Math.cos(angle2) * radius);
            int y2 = (int) (cy + Math.sin(angle2) * radius);
            // Approximate with small rects
            ctx.fill(x1, y1, x1 + thickness, y1 + thickness, color);
        }
    }

    // ========== Helpers ==========

    private static int getArrowCountForPreset(ModConfig cfg) {
        return switch (cfg.preset) {
            case "CHAOTIC" -> 4 + random.nextInt(5);
            case "RAINBOW" -> 3;
            case "CYBER"   -> 3;
            case "NEON"    -> 2;
            case "CLEAN"   -> 1;
            default        -> 1; // MINIMAL
        };
    }

    private static int applyPresetColor(int base, ModConfig cfg, int index) {
        if ("RAINBOW".equals(cfg.preset)) {
            float hue = (System.currentTimeMillis() % 3000) / 3000f + index * 0.15f;
            return hsbToRgb(hue % 1f, 0.85f, 1f) | 0xFF000000;
        }
        if ("NEON".equals(cfg.preset)) {
            return base | 0xFF000000;
        }
        if ("CYBER".equals(cfg.preset)) {
            return (index % 2 == 0) ? 0xFF00F0FF : 0xFFFF00AA;
        }
        return base;
    }

    private static int hsbToRgb(float hue, float sat, float bri) {
        int r = 0, g = 0, b = 0;
        if (sat == 0) {
            r = g = b = (int) (bri * 255);
        } else {
            float h = (hue - (float) Math.floor(hue)) * 6f;
            float f = h - (float) Math.floor(h);
            float p = bri * (1f - sat);
            float q = bri * (1f - sat * f);
            float t = bri * (1f - sat * (1f - f));
            switch ((int) h) {
                case 0 -> { r = (int) (bri * 255); g = (int) (t * 255); b = (int) (p * 255); }
                case 1 -> { r = (int) (q * 255); g = (int) (bri * 255); b = (int) (p * 255); }
                case 2 -> { r = (int) (p * 255); g = (int) (bri * 255); b = (int) (t * 255); }
                case 3 -> { r = (int) (p * 255); g = (int) (q * 255); b = (int) (bri * 255); }
                case 4 -> { r = (int) (t * 255); g = (int) (p * 255); b = (int) (bri * 255); }
                case 5 -> { r = (int) (bri * 255); g = (int) (p * 255); b = (int) (q * 255); }
            }
        }
        return (r << 16) | (g << 8) | b;
    }

    private static int applyAlpha(int color, float alpha) {
        alpha = MathHelper.clamp(alpha, 0f, 1f);
        int a = (int) (((color >> 24) & 0xFF) * alpha);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private static void updateFpsMode() {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.reduceParticlesWhenLowFps) {
            lowFpsMode = false;
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastFpsCheck > 1000) {
            lastFpsCheck = now;
            MinecraftClient c = MinecraftClient.getInstance();
            // Simple heuristic
            lowFpsMode = c.getCurrentFps() < cfg.lowFpsThreshold;
        }
    }

    private static Arrow obtain() {
        if (pool.isEmpty()) return null;
        return pool.remove(pool.size() - 1);
    }

    private static void recycle(Arrow a) {
        if (pool.size() < POOL_SIZE) {
            pool.add(a);
        }
    }

    // ========== Data classes ==========

    public static class Arrow {
        public float x, y;
        public int color;
        public float size;
        public float maxLife;
        public float age;
        public float rotation;
        public float vx, vy;
        public int style;
    }

    public static class Ripple {
        public float x, y;
        public int color;
        public float maxLife;
        public float age = 0f;

        public Ripple(float x, float y, int color, float maxLife) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.maxLife = maxLife;
        }
    }
}
