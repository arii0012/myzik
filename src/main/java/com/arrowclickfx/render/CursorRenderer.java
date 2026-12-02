package com.arrowclickfx.render;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.anim.ClickAnimationStyle;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * High-performance click visualizer with multiple animation styles + pooling.
 */
public final class CursorRenderer {

    private static final int POOL_SIZE = 128;
    private static final List<Arrow> active = new ArrayList<>(128);
    private static final List<Arrow> pool = new ArrayList<>(POOL_SIZE);
    private static final Random RANDOM = new Random();

    private static final int TRAIL_LEN = 20;
    private static final double[] trailX = new double[TRAIL_LEN];
    private static final double[] trailY = new double[TRAIL_LEN];
    private static int trailIndex = 0;
    private static boolean trailInited = false;

    private static final int GHOST_POOL = 24;
    private static final List<Ghost> ghosts = new ArrayList<>(GHOST_POOL);
    private static final List<Ghost> ghostPool = new ArrayList<>(GHOST_POOL);

    private static long lastFrameNs = 0;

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
        if (active.size() >= cfg.maxArrows) recycle(active.remove(0));

        Arrow a = obtain();
        a.x = x; a.y = y;
        a.baseColor = color;
        a.life = 1.0f;
        a.maxLife = cfg.arrowLifetime;
        a.size = cfg.arrowSize * (0.85f + RANDOM.nextFloat() * 0.35f);
        a.rotation = cfg.randomRotation ? RANDOM.nextFloat() * 360f : -45f;
        a.rotSpeed = (RANDOM.nextFloat() - 0.5f) * 180f;
        a.isLeft = isLeft;
        a.ripple = 0f;
        a.glowPhase = RANDOM.nextFloat() * 6.28f;
        a.style = cfg.clickAnimStyle != null ? cfg.clickAnimStyle : ClickAnimationStyle.CLASSIC;
        a.seed = RANDOM.nextInt(10000);

        if (ComboSystem.isOverdrive()) {
            a.size *= 1.0f + ComboSystem.getOverdrive() * 0.6f;
            a.rotSpeed *= 1.4f;
        }
        applyPreset(a, cfg.preset);
        active.add(a);

        if (cfg.enableGhostEcho) spawnGhost(x, y, color, a.size);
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
            case "MINIMAL" -> { a.size *= 0.7f; a.rotSpeed = 0; }
            case "CYBER" -> { a.size *= 1.05f; a.rotSpeed *= 1.4f; }
            default -> {}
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

        long now = System.nanoTime();
        float dt = lastFrameNs == 0 ? 0.016f : (now - lastFrameNs) / 1_000_000_000f;
        lastFrameNs = now;
        dt = AnimationEngine.clampDt(dt);

        float time = (System.currentTimeMillis() % 100000) / 1000f;

        if (cfg.enableTrail && trailInited) renderTrail(ctx, cfg, time);

        if (cfg.enableGhostEcho) {
            for (int i = ghosts.size() - 1; i >= 0; i--) {
                Ghost g = ghosts.get(i);
                g.life -= dt * 2.2f;
                if (g.life <= 0) { ghosts.remove(i); ghostPool.add(g); continue; }
                int alpha = (int) (g.life * 90);
                float s = g.size * (1.4f - g.life * 0.4f);
                fillCentered(ctx, g.x + 1.2, g.y, s * 0.7f, (alpha / 2 << 24) | 0x00FF3333);
                fillCentered(ctx, g.x - 1.2, g.y, s * 0.7f, (alpha / 2 << 24) | 0x003333FF);
                fillCentered(ctx, g.x, g.y, s * 0.6f, (alpha << 24) | (g.color & 0x00FFFFFF));
            }
        }

        for (int i = active.size() - 1; i >= 0; i--) {
            Arrow a = active.get(i);
            a.life -= dt / Math.max(0.05f, a.maxLife);
            a.rotation += a.rotSpeed * dt;
            a.ripple += dt * 3.5f;
            a.glowPhase += dt * 4f;
            if (a.life <= 0) { active.remove(i); recycle(a); continue; }

            int color = a.baseColor;
            if ("RAINBOW".equals(cfg.preset)) {
                color = AnimationEngine.hsb((a.glowPhase * 40) % 360, 0.9f, 1f, 255);
            }
            float alphaMul = a.life;
            int alpha = (int) (alphaMul * 255);
            int col = (alpha << 24) | (color & 0x00FFFFFF);
            float s = a.size * (0.7f + a.life * 0.3f);

            if (cfg.enableGlow) {
                int glowA = (int) (alpha * 0.28f);
                fillCentered(ctx, a.x, a.y, s * 2.2f, (glowA << 24) | (color & 0x00FFFFFF));
            }

            renderStyle(ctx, a, s, col, alpha, color, time);
        }
    }

    private static void renderStyle(DrawContext ctx, Arrow a, float s, int col, int alpha, int color, float time) {
        ClickAnimationStyle style = a.style != null ? a.style : ClickAnimationStyle.CLASSIC;
        switch (style) {
            case SHOCKWAVE -> {
                drawArrow(ctx, a.x, a.y, s, a.rotation, col);
                if (a.ripple < 1.8f) {
                    float r1 = s * (1.2f + a.ripple * 2.8f);
                    float r2 = s * (0.8f + a.ripple * 2.0f);
                    int ra = (int) ((1f - a.ripple / 1.8f) * alpha * 0.5f);
                    drawCircle(ctx, a.x, a.y, r1, (ra << 24) | (color & 0x00FFFFFF));
                    drawCircle(ctx, a.x, a.y, r2, ((ra / 2) << 24) | (color & 0x00FFFFFF));
                }
            }
            case STARBURST -> {
                int rays = 8;
                for (int r = 0; r < rays; r++) {
                    double ang = a.rotation * Math.PI / 180 + r * Math.PI * 2 / rays;
                    float len = s * (1.5f + a.ripple);
                    double ex = a.x + Math.cos(ang) * len;
                    double ey = a.y + Math.sin(ang) * len;
                    fillCentered(ctx, ex, ey, s * 0.25f * a.life, col);
                }
                fillCentered(ctx, a.x, a.y, s * 0.8f, col);
            }
            case VORTEX -> {
                for (int k = 0; k < 6; k++) {
                    float t = k / 6f + a.ripple * 0.3f;
                    double ang = a.glowPhase + t * 4.5;
                    float rad = s * (0.4f + t * 1.8f) * a.life;
                    fillCentered(ctx, a.x + Math.cos(ang) * rad, a.y + Math.sin(ang) * rad, s * 0.3f, col);
                }
            }
            case CYBER_LOCK -> {
                float gap = s * (2.2f - a.ripple * 1.2f);
                float arm = s * 0.7f;
                // four corner brackets
                ctx.fill((int) (a.x - gap), (int) (a.y - gap), (int) (a.x - gap + arm), (int) (a.y - gap + 2), col);
                ctx.fill((int) (a.x - gap), (int) (a.y - gap), (int) (a.x - gap + 2), (int) (a.y - gap + arm), col);
                ctx.fill((int) (a.x + gap - arm), (int) (a.y - gap), (int) (a.x + gap), (int) (a.y - gap + 2), col);
                ctx.fill((int) (a.x + gap - 2), (int) (a.y - gap), (int) (a.x + gap), (int) (a.y - gap + arm), col);
                ctx.fill((int) (a.x - gap), (int) (a.y + gap - 2), (int) (a.x - gap + arm), (int) (a.y + gap), col);
                ctx.fill((int) (a.x - gap), (int) (a.y + gap - arm), (int) (a.x - gap + 2), (int) (a.y + gap), col);
                ctx.fill((int) (a.x + gap - arm), (int) (a.y + gap - 2), (int) (a.x + gap), (int) (a.y + gap), col);
                ctx.fill((int) (a.x + gap - 2), (int) (a.y + gap - arm), (int) (a.x + gap), (int) (a.y + gap), col);
            }
            case SAKURA -> {
                for (int k = 0; k < 5; k++) {
                    double ang = a.seed * 0.01 + k * 1.25 + a.ripple * 0.8;
                    float rad = s * (0.8f + a.ripple * 1.5f + k * 0.15f);
                    double px = a.x + Math.cos(ang) * rad;
                    double py = a.y + Math.sin(ang) * rad * 0.7 - a.ripple * 6;
                    int pc = AnimationEngine.lerpColor(0xFFFF8FB8, 0xFFFFFFFF, k / 5f);
                    int pa = (int) (alpha * (1f - k / 6f));
                    fillCentered(ctx, px, py, s * 0.35f, (pa << 24) | (pc & 0x00FFFFFF));
                }
            }
            case LIGHTNING -> {
                double x0 = a.x, y0 = a.y;
                Random rng = new Random(a.seed);
                for (int k = 0; k < 5; k++) {
                    double x1 = a.x + (rng.nextDouble() - 0.5) * s * 3 * (1 + a.ripple);
                    double y1 = a.y + (rng.nextDouble() - 0.5) * s * 3 * (1 + a.ripple);
                    // segment as small fills
                    for (int m = 0; m < 4; m++) {
                        float tt = m / 4f;
                        fillCentered(ctx, x0 + (x1 - x0) * tt, y0 + (y1 - y0) * tt, s * 0.2f, col);
                    }
                    x0 = x1; y0 = y1;
                }
                fillCentered(ctx, a.x, a.y, s * 0.5f, col);
            }
            case LIQUID -> {
                for (int k = 0; k < 3; k++) {
                    float r = s * (1.0f + a.ripple * (1.5f + k * 0.8f));
                    int ra = (int) ((1f - a.ripple / 2f) * alpha * (0.4f - k * 0.1f));
                    if (ra > 0) drawCircle(ctx, a.x, a.y, r, (ra << 24) | (color & 0x00FFFFFF));
                }
                fillCentered(ctx, a.x, a.y, s * 0.4f, col);
            }
            case SACRED -> {
                float r = s * (1.3f + 0.3f * (float) Math.sin(a.glowPhase));
                drawCircle(ctx, a.x, a.y, r, col);
                drawCircle(ctx, a.x, a.y, r * 0.65f, col);
                for (int k = 0; k < 6; k++) {
                    double ang = a.rotation * Math.PI / 180 + k * Math.PI / 3;
                    fillCentered(ctx, a.x + Math.cos(ang) * r, a.y + Math.sin(ang) * r, s * 0.25f, col);
                }
            }
            default -> {
                drawArrow(ctx, a.x, a.y, s, a.rotation, col);
                if (a.ripple < 1.6f) {
                    float r = s * (1.2f + a.ripple * 2.5f);
                    int ra = (int) ((1f - a.ripple / 1.6f) * alpha * 0.45f);
                    drawCircle(ctx, a.x, a.y, r, (ra << 24) | (color & 0x00FFFFFF));
                }
            }
        }
    }

    private static void renderTrail(DrawContext ctx, ModConfig cfg, float time) {
        int len = (int) (TRAIL_LEN * cfg.trailLength);
        int[] grad = cfg.masterTheme != null ? cfg.masterTheme.gradient : new int[]{cfg.accentColor};
        for (int i = 1; i < len; i++) {
            int idx = (trailIndex - i + TRAIL_LEN) % TRAIL_LEN;
            float t = 1f - (float) i / len;
            int base = AnimationEngine.gradientWave(t, time, grad);
            int alpha = (int) (t * t * 80);
            int col = (alpha << 24) | (base & 0x00FFFFFF);
            ctx.fill((int) trailX[idx], (int) trailY[idx], (int) trailX[idx] + 2, (int) trailY[idx] + 2, col);
        }
    }

    private static void drawArrow(DrawContext ctx, double x, double y, float size, float rotDeg, int color) {
        double[][] shape = {
                {0.00, -1.18}, {0.78, 0.10}, {0.32, 0.02}, {0.58, 0.92},
                {0.30, 1.04}, {0.04, 0.28}, {-0.28, 0.66}, {-0.34, -0.08}
        };
        drawCursorPolygon(ctx, x, y, size * 1.16f, rotDeg, shape, 0xD9080D16);
        drawCursorPolygon(ctx, x, y, size, rotDeg, shape, color);
        double rad = Math.toRadians(rotDeg);
        double hx = x - Math.sin(rad) * size * 0.08;
        double hy = y - Math.cos(rad) * size * 0.28;
        fillCentered(ctx, hx, hy, Math.max(1.0f, size * 0.12f),
                (Math.min(190, (color >>> 24)) << 24) | 0x00FFFFFF);
    }

    private static void drawCursorPolygon(DrawContext ctx, double cx, double cy, float scale,
                                          float rotation, double[][] points, int color) {
        double rad = Math.toRadians(rotation);
        double cos = Math.cos(rad), sin = Math.sin(rad);
        double[] px = new double[points.length];
        double[] py = new double[points.length];
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (int i = 0; i < points.length; i++) {
            double lx = points[i][0] * scale;
            double ly = points[i][1] * scale;
            px[i] = cx + lx * cos - ly * sin;
            py[i] = cy + lx * sin + ly * cos;
            minY = Math.min(minY, py[i]);
            maxY = Math.max(maxY, py[i]);
        }
        int top = (int) Math.floor(minY), bottom = (int) Math.ceil(maxY);
        for (int yy = top; yy <= bottom; yy++) {
            double scanY = yy + 0.5;
            double[] intersections = new double[points.length];
            int count = 0;
            for (int i = 0, j = points.length - 1; i < points.length; j = i++) {
                if ((py[i] > scanY) != (py[j] > scanY)) {
                    intersections[count++] = px[i] + (scanY - py[i]) * (px[j] - px[i]) / (py[j] - py[i]);
                }
            }
            java.util.Arrays.sort(intersections, 0, count);
            for (int i = 0; i + 1 < count; i += 2) {
                int left = (int) Math.ceil(intersections[i]);
                int right = (int) Math.floor(intersections[i + 1]);
                if (right >= left) ctx.fill(left, yy, right + 1, yy + 1, color);
            }
        }
    }

    private static void drawCircle(DrawContext ctx, double cx, double cy, float r, int color) {
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            fillCentered(ctx, cx + Math.cos(a) * r, cy + Math.sin(a) * r, 1.5f, color);
        }
    }

    private static void fillCentered(DrawContext ctx, double x, double y, float size, int color) {
        int s = Math.max(1, (int) size);
        ctx.fill((int) x - s / 2, (int) y - s / 2, (int) x + s / 2 + 1, (int) y + s / 2 + 1, color);
    }

    private static Arrow obtain() {
        return pool.isEmpty() ? new Arrow() : pool.remove(pool.size() - 1);
    }

    private static void recycle(Arrow a) {
        if (pool.size() < POOL_SIZE) pool.add(a);
    }

    private static final class Arrow {
        double x, y;
        int baseColor, seed;
        float life, maxLife, size, rotation, rotSpeed, ripple, glowPhase;
        boolean isLeft;
        ClickAnimationStyle style;
    }

    private static final class Ghost {
        double x, y;
        int color;
        float size, life;
    }
}
