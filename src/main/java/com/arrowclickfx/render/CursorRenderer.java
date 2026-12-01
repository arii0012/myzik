package com.arrowclickfx.render;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * High-performance click visualizer with object pooling.
 * Supports glow, ripple, trail, ghost echo and overdrive modulation.
 */
public final class CursorRenderer {

    private static final int POOL_SIZE = 128;
    private static final List<Arrow> active = new ArrayList<>(128);
    private static final List<Arrow> pool = new ArrayList<>(POOL_SIZE);
    private static final Random RANDOM = new Random();

    // Trail ring buffer (zero alloc)
    private static final int TRAIL_LEN = 20;
    private static final double[] trailX = new double[TRAIL_LEN];
    private static final double[] trailY = new double[TRAIL_LEN];
    private static int trailIndex = 0;
    private static boolean trailInited = false;

    // Ghost echoes
    private static final int GHOST_POOL = 24;
    private static final List<Ghost> ghosts = new ArrayList<>(GHOST_POOL);
    private static final List<Ghost> ghostPool = new ArrayList<>(GHOST_POOL);

    static {
        for (int i = 0; i < POOL_SIZE; i++) pool.add(new Arrow());
        for (int i = 0; i < GHOST_POOL; i++) ghostPool.add(new Ghost());
    }

    public static void addClick(double x, double y, int color, boolean isLeft) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.enabled || !cfg.showVisuals) return;

        if (cfg.reduceParticlesWhenLowFps) {
            int fps = MinecraftClient.getInstance().getCurrentFps();
            if (fps > 0 && fps < cfg.lowFpsThreshold && active.size() > 36) return;
        }

        if (active.size() >= cfg.maxArrows) {
            recycle(active.remove(0));
        }

        Arrow a = obtain();
        a.x = x;
        a.y = y;
        a.baseColor = color;
        a.life = 1.0f;
        a.maxLife = cfg.arrowLifetime;
        a.size = cfg.arrowSize * (0.85f + RANDOM.nextFloat() * 0.35f);
        a.rotation = cfg.randomRotation ? RANDOM.nextFloat() * 360f : -45f;
        a.rotSpeed = (RANDOM.nextFloat() - 0.5f) * 180f;
        a.isLeft = isLeft;
        a.ripple = 0f;
        a.glowPhase = RANDOM.nextFloat() * 6.28f;

        // Overdrive boost
        if (ComboSystem.isOverdrive()) {
            a.size *= 1.0f + ComboSystem.getOverdrive() * 0.6f;
            a.rotSpeed *= 1.4f;
        }

        applyPreset(a, cfg.preset);
        active.add(a);

        // Ghost echo
        if (cfg.enableGhostEcho) {
            spawnGhost(x, y, color, a.size);
        }

        // Update trail head
        if (cfg.enableTrail) {
            trailX[trailIndex] = x;
            trailY[trailIndex] = y;
            trailIndex = (trailIndex + 1) % TRAIL_LEN;
            trailInited = true;
        }
    }

    private static void applyPreset(Arrow a, String preset) {
        switch (preset) {
            case "CLEAN" -> { a.size *= 0.9f; a.rotSpeed *= 0.3f; }
            case "NEON" -> { a.size *= 1.15f; a.glowPhase += 1.5f; }
            case "RAINBOW" -> { /* color overridden in render */ }
            case "MINIMAL" -> { a.size *= 0.7f; a.rotSpeed = 0; }
            case "CYBER" -> { a.size *= 1.05f; a.rotSpeed *= 1.4f; }
            default -> { /* CHAOTIC */ }
        }
    }

    private static void spawnGhost(double x, double y, int color, float size) {
        if (ghosts.size() >= GHOST_POOL) return;
        Ghost g = ghostPool.isEmpty() ? new Ghost() : ghostPool.remove(ghostPool.size() - 1);
        g.x = x; g.y = y; g.color = color; g.size = size; g.life = 1f;
        ghosts.add(g);
    }

    public static void clearAll() {
        for (Arrow a : active) recycle(a);
        active.clear();
        for (Ghost g : ghosts) ghostPool.add(g);
        ghosts.clear();
    }

    public static void render(DrawContext ctx, float tickProgress) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.enabled || !cfg.showVisuals) return;

        float dt = 0.016f; // approx frame

        // Trail
        if (cfg.enableTrail && trailInited) {
            renderTrail(ctx, cfg);
        }

        // Ghosts
        if (cfg.enableGhostEcho) {
            for (int i = ghosts.size() - 1; i >= 0; i--) {
                Ghost g = ghosts.get(i);
                g.life -= dt * 2.2f;
                if (g.life <= 0) {
                    ghosts.remove(i);
                    ghostPool.add(g);
                    continue;
                }
                int alpha = (int) (g.life * 90);
                int col = (alpha << 24) | (g.color & 0x00FFFFFF);
                float s = g.size * (1.4f - g.life * 0.4f);
                // Chromatic-ish: slight offset
                fillCentered(ctx, g.x + 1.2, g.y, s * 0.7f, (alpha / 2 << 24) | 0x00FF3333);
                fillCentered(ctx, g.x - 1.2, g.y, s * 0.7f, (alpha / 2 << 24) | 0x003333FF);
                fillCentered(ctx, g.x, g.y, s * 0.6f, col);
            }
        }

        // Arrows
        for (int i = active.size() - 1; i >= 0; i--) {
            Arrow a = active.get(i);
            a.life -= dt / a.maxLife;
            a.rotation += a.rotSpeed * dt;
            a.ripple += dt * 3.5f;
            a.glowPhase += dt * 4f;

            if (a.life <= 0) {
                active.remove(i);
                recycle(a);
                continue;
            }

            int color = a.baseColor;
            if ("RAINBOW".equals(cfg.preset)) {
                float hue = (a.glowPhase * 40) % 360;
                color = hsbToRgb(hue, 0.9f, 1f) | 0xFF000000;
            }

            float alphaMul = a.life;
            int alpha = (int) (alphaMul * 255);
            int col = (alpha << 24) | (color & 0x00FFFFFF);

            float s = a.size * (0.7f + a.life * 0.3f);

            // Glow
            if (cfg.enableGlow) {
                int glowA = (int) (alpha * 0.25f);
                int glowCol = (glowA << 24) | (color & 0x00FFFFFF);
                fillCentered(ctx, a.x, a.y, s * 2.1f, glowCol);
            }

            // Core arrow (simple diamond / cross)
            drawArrow(ctx, a.x, a.y, s, a.rotation, col);

            // Ripple
            if (cfg.enableRipple && a.ripple < 1.6f) {
                float r = s * (1.2f + a.ripple * 2.5f);
                int rAlpha = (int) ((1f - a.ripple / 1.6f) * alpha * 0.45f);
                int rCol = (rAlpha << 24) | (color & 0x00FFFFFF);
                drawCircleApprox(ctx, a.x, a.y, r, rCol);
            }
        }
    }

    private static void renderTrail(DrawContext ctx, ModConfig cfg) {
        int len = (int) (TRAIL_LEN * cfg.trailLength);
        for (int i = 1; i < len; i++) {
            int idx = (trailIndex - i + TRAIL_LEN) % TRAIL_LEN;
            int prev = (trailIndex - i + 1 + TRAIL_LEN) % TRAIL_LEN;
            float t = 1f - (float) i / len;
            int alpha = (int) (t * t * 70);
            int col = (alpha << 24) | (cfg.accentColor & 0x00FFFFFF);
            double x1 = trailX[prev], y1 = trailY[prev];
            double x2 = trailX[idx], y2 = trailY[idx];
            // Simple thick line via rects
            ctx.fill((int) x2, (int) y2, (int) x2 + 2, (int) y2 + 2, col);
        }
    }

    private static void drawArrow(DrawContext ctx, double x, double y, float size, float rotDeg, int color) {
        // Lightweight: rotated diamond + tip
        double rad = Math.toRadians(rotDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);

        // Four points of diamond
        double[] dx = {0, size, 0, -size * 0.5};
        double[] dy = {-size * 1.2, 0, size * 0.5, 0};

        for (int i = 0; i < 4; i++) {
            double px = dx[i] * cos - dy[i] * sin;
            double py = dx[i] * sin + dy[i] * cos;
            fillCentered(ctx, x + px, y + py, size * 0.35f, color);
        }
        // Center core
        fillCentered(ctx, x, y, size * 0.45f, color);
    }

    private static void drawCircleApprox(DrawContext ctx, double cx, double cy, float r, int color) {
        // 8-point approximation, cheap
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double px = cx + Math.cos(a) * r;
            double py = cy + Math.sin(a) * r;
            fillCentered(ctx, px, py, 1.6f, color);
        }
    }

    private static void fillCentered(DrawContext ctx, double x, double y, float size, int color) {
        int s = Math.max(1, (int) size);
        ctx.fill((int) x - s / 2, (int) y - s / 2, (int) x + s / 2 + 1, (int) y + s / 2 + 1, color);
    }

    private static int hsbToRgb(float hue, float sat, float bri) {
        float c = bri * sat;
        float x = c * (1 - Math.abs((hue / 60) % 2 - 1));
        float m = bri - c;
        float r = 0, g = 0, b = 0;
        if (hue < 60) { r = c; g = x; }
        else if (hue < 120) { r = x; g = c; }
        else if (hue < 180) { g = c; b = x; }
        else if (hue < 240) { g = x; b = c; }
        else if (hue < 300) { r = x; b = c; }
        else { r = c; b = x; }
        int ri = (int) ((r + m) * 255);
        int gi = (int) ((g + m) * 255);
        int bi = (int) ((b + m) * 255);
        return (ri << 16) | (gi << 8) | bi;
    }

    private static Arrow obtain() {
        return pool.isEmpty() ? new Arrow() : pool.remove(pool.size() - 1);
    }

    private static void recycle(Arrow a) {
        if (pool.size() < POOL_SIZE) pool.add(a);
    }

    private static final class Arrow {
        double x, y;
        int baseColor;
        float life, maxLife, size, rotation, rotSpeed, ripple, glowPhase;
        boolean isLeft;
    }

    private static final class Ghost {
        double x, y;
        int color;
        float size, life;
    }
}
