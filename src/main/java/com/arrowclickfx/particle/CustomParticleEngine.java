package com.arrowclickfx.particle;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Zero-GC SoA particle engine. Up to 2500 particles.
 */
public final class CustomParticleEngine {

    public enum Shape {
        NEON_SPARKS("Neon Sparks"),
        TESLA_ARCS("Tesla Arcs"),
        SAKURA("Sakura"),
        VOID_RUNES("Void Runes"),
        PLASMA_ORBS("Plasma Orbs"),
        GLITCH_PIXELS("Glitch Pixels");

        public final String label;
        Shape(String label) { this.label = label; }
        public Shape next() {
            Shape[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    public enum Physics {
        BURST("Burst"),
        GRAVITY("Gravity Bounce"),
        MAGNET("Magnet"),
        VORTEX("Vortex"),
        ZERO_G("Zero-G");

        public final String label;
        Physics(String label) { this.label = label; }
        public Physics next() {
            Physics[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    public enum Amount {
        LOW(250, "Low"),
        MED(750, "Med"),
        HIGH(1500, "High"),
        ULTRA(2500, "Ultra");

        public final int max;
        public final String label;
        Amount(int max, String label) { this.max = max; this.label = label; }
        public Amount next() {
            Amount[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    public enum ColorMode {
        PRESET("Preset"),
        RAINBOW("Rainbow"),
        FIRE("Fire"),
        CYBER("Cyber"),
        GOLD("Gold");

        public final String label;
        ColorMode(String label) { this.label = label; }
        public ColorMode next() {
            ColorMode[] v = values();
            return v[(ordinal() + 1) % v.length];
        }
    }

    public static final int MAX = 2560;

    private static final float[] x = new float[MAX];
    private static final float[] y = new float[MAX];
    private static final float[] z = new float[MAX];
    private static final float[] vx = new float[MAX];
    private static final float[] vy = new float[MAX];
    private static final float[] vz = new float[MAX];
    private static final float[] life = new float[MAX];
    private static final float[] maxLife = new float[MAX];
    private static final float[] size = new float[MAX];
    private static final float[] phase = new float[MAX];
    private static final int[] color = new int[MAX];
    private static final byte[] alive = new byte[MAX];

    private static final Random RND = new Random();
    private static long lastNs = 0;
    private static int aliveCount = 0;
    private static int adaptiveCap = MAX;
    private static float budgetScale = 1.0f;
    private static long lastBudgetCheckNs = 0L;

    private CustomParticleEngine() {}

    public static int getAliveCount() { return aliveCount; }

    public static void clear() {
        for (int i = 0; i < MAX; i++) alive[i] = 0;
        aliveCount = 0;
    }

    public static void spawnBurst(double cx, double cy, double cz, int n, int baseColor) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.particlesEnabled) return;
        int configuredCap = cfg.particleAmount != null ? cfg.particleAmount.max : Amount.MED.max;
        int cap = Math.min(configuredCap, adaptiveCap);
        int spawned = 0;
        for (int i = 0; i < MAX && spawned < n; i++) {
            if (alive[i] != 0) continue;
            if (aliveCount >= cap) break;
            alive[i] = 1;
            aliveCount++;
            x[i] = (float) cx;
            y[i] = (float) cy;
            z[i] = (float) cz;
            float speed = 0.08f + RND.nextFloat() * 0.28f;
            double ang = RND.nextDouble() * Math.PI * 2;
            double pitch = (RND.nextDouble() - 0.5) * Math.PI;
            vx[i] = (float) (Math.cos(ang) * Math.cos(pitch) * speed);
            vy[i] = (float) (Math.sin(pitch) * speed + 0.04);
            vz[i] = (float) (Math.sin(ang) * Math.cos(pitch) * speed);
            maxLife[i] = 0.35f + RND.nextFloat() * 1.0f;
            life[i] = maxLife[i];
            size[i] = 0.05f + RND.nextFloat() * 0.12f;
            phase[i] = RND.nextFloat() * 6.28f;
            color[i] = tint(baseColor, cfg);
            spawned++;
        }
    }

    public static void spawnTrail(double cx, double cy, double cz, int baseColor) {
        spawnBurst(cx, cy, cz, 2, baseColor);
    }

    private static int tint(int base, ModConfig cfg) {
        ColorMode mode = cfg.particleColorMode != null ? cfg.particleColorMode : ColorMode.PRESET;
        return switch (mode) {
            case RAINBOW -> AnimationEngine.hsb(RND.nextFloat() * 360f, 0.9f, 1f, 255);
            case FIRE -> AnimationEngine.lerpColor(0xFFFF2200, 0xFFFFCC00, RND.nextFloat());
            case CYBER -> RND.nextBoolean() ? 0xFF00E5FF : 0xFFFF00AA;
            case GOLD -> AnimationEngine.lerpColor(0xFFFFD700, 0xFFFFF6D0, RND.nextFloat());
            default -> base;
        };
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.particlesEnabled || client.player == null) return;

        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.05f : (now - lastNs) / 1_000_000_000f;
        lastNs = now;
        dt = AnimationEngine.clampDt(dt);
        dt = Math.min(dt * 3f, 0.08f);

        int configuredCap = cfg.particleAmount != null ? cfg.particleAmount.max : Amount.MED.max;
        if (!cfg.reduceParticlesWhenLowFps) {
            budgetScale = 1.0f;
            adaptiveCap = configuredCap;
        } else if (now - lastBudgetCheckNs >= 500_000_000L) {
            int fps = client.getCurrentFps();
            float targetScale = budgetScale;
            int threshold = Math.max(20, Math.min(120, cfg.lowFpsThreshold));
            if (fps < threshold) targetScale = fps < threshold * 0.72f ? 0.35f : 0.65f;
            else if (fps > threshold + 15) targetScale = 1.0f;
            budgetScale += (targetScale - budgetScale) * 0.35f;
            adaptiveCap = Math.max(64, Math.min(configuredCap, (int) (configuredCap * budgetScale)));
            lastBudgetCheckNs = now;
        }
        if (aliveCount > adaptiveCap) {
            int excess = aliveCount - adaptiveCap;
            for (int i = MAX - 1; i >= 0 && excess > 0; i--) {
                if (alive[i] != 0) {
                    alive[i] = 0;
                    excess--;
                }
            }
        }

        Physics phys = cfg.particlePhysics != null ? cfg.particlePhysics : Physics.BURST;
        double px = client.player.getX();
        double py = client.player.getY() + 1.0;
        double pz = client.player.getZ();
        World world = client.world;

        int count = 0;
        for (int i = 0; i < MAX; i++) {
            if (alive[i] == 0) continue;
            life[i] -= dt;
            if (life[i] <= 0) { alive[i] = 0; continue; }
            count++;
            phase[i] += dt * 4f;

            switch (phys) {
                case GRAVITY -> {
                    vy[i] -= 0.35f * dt;
                    if (world != null) {
                        BlockPos bp = BlockPos.ofFloored(x[i], y[i] - 0.05, z[i]);
                        if (!world.getBlockState(bp).isAir() && vy[i] < 0) {
                            vy[i] *= -0.45f;
                            y[i] = bp.getY() + 1.05f;
                        }
                    }
                }
                case MAGNET -> {
                    float dx = (float) (px - x[i]);
                    float dy = (float) (py - y[i]);
                    float dz = (float) (pz - z[i]);
                    float dist = MathHelper.sqrt(dx * dx + dy * dy + dz * dz) + 0.001f;
                    float pull = 0.55f * dt;
                    vx[i] += dx / dist * pull;
                    vy[i] += dy / dist * pull;
                    vz[i] += dz / dist * pull;
                }
                case VORTEX -> {
                    float dx = x[i] - (float) px;
                    float dz = z[i] - (float) pz;
                    vx[i] += -dz * 0.8f * dt;
                    vz[i] += dx * 0.8f * dt;
                    vy[i] += 0.04f * dt;
                }
                case ZERO_G -> {
                    vx[i] *= 0.99f;
                    vy[i] *= 0.99f;
                    vz[i] *= 0.99f;
                }
                default -> {
                    vx[i] *= 0.98f;
                    vy[i] *= 0.98f;
                    vz[i] *= 0.98f;
                }
            }

            if (cfg.particleShape == Shape.SAKURA) {
                vx[i] += MathHelper.sin(phase[i]) * 0.02f;
                vz[i] += MathHelper.cos(phase[i] * 0.7f) * 0.02f;
                vy[i] -= 0.015f * dt;
            }

            if (cfg.particleShape == Shape.GLITCH_PIXELS && RND.nextInt(20) == 0) {
                x[i] += (RND.nextFloat() - 0.5f) * 0.3f;
                z[i] += (RND.nextFloat() - 0.5f) * 0.3f;
            }

            x[i] += vx[i];
            y[i] += vy[i];
            z[i] += vz[i];
        }
        aliveCount = count;

        if (cfg.particleAura && (client.player.isSprinting() || !client.player.isOnGround())) {
            if (RND.nextInt(3) == 0) {
                spawnTrail(px + (RND.nextFloat() - 0.5) * 0.6,
                        py - 0.8 + RND.nextFloat() * 0.3,
                        pz + (RND.nextFloat() - 0.5) * 0.6,
                        cfg.accentColor);
            }
        }
    }

    public static boolean isAlive(int i) { return alive[i] != 0; }
    public static float getX(int i) { return x[i]; }
    public static float getY(int i) { return y[i]; }
    public static float getZ(int i) { return z[i]; }
    public static float getLifeRatio(int i) { return life[i] / Math.max(0.01f, maxLife[i]); }
    public static float getSize(int i) { return size[i]; }
    public static float getPhase(int i) { return phase[i]; }
    public static int getColor(int i) { return color[i]; }
    public static float getVx(int i) { return vx[i]; }
    public static float getVy(int i) { return vy[i]; }
    public static float getVz(int i) { return vz[i]; }
}
