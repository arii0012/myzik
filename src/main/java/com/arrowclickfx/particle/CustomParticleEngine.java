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
 * High-performance SoA particle engine. Up to MAX particles, zero alloc in tick.
 */
public final class CustomParticleEngine {

    public enum Shape {
        NEON_SPARKS("Neon Sparks"),
        STARS_RUNES("Stars & Runes"),
        SAKURA_SNOW("Sakura / Snow"),
        PLASMA_ORBS("Plasma Orbs"),
        CYBER_PIXELS("Cyber Pixels"),
        ELECTRIC_ARCS("Electric Arcs");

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
        LOW(200, "Low"),
        MED(500, "Med"),
        HIGH(1000, "High"),
        ULTRA(2000, "Ultra");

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

    public static final int MAX = 2048;

    // SoA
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

    private static int count = 0;
    private static final Random RND = new Random();
    private static long lastFrameNs = 0;

    private CustomParticleEngine() {}

    public static int getCount() {
        int c = 0;
        for (int i = 0; i < MAX; i++) if (alive[i] != 0) c++;
        return c;
    }

    public static void clear() {
        for (int i = 0; i < MAX; i++) alive[i] = 0;
        count = 0;
    }

    public static void spawnBurst(double cx, double cy, double cz, int n, int baseColor) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.particlesEnabled) return;
        int cap = cfg.particleAmount != null ? cfg.particleAmount.max : Amount.MED.max;
        int spawned = 0;
        for (int i = 0; i < MAX && spawned < n; i++) {
            if (alive[i] != 0) continue;
            if (getCount() >= cap) break;
            alive[i] = 1;
            x[i] = (float) cx;
            y[i] = (float) cy;
            z[i] = (float) cz;
            float speed = 0.08f + RND.nextFloat() * 0.25f;
            double ang = RND.nextDouble() * Math.PI * 2;
            double pitch = (RND.nextDouble() - 0.5) * Math.PI;
            vx[i] = (float) (Math.cos(ang) * Math.cos(pitch) * speed);
            vy[i] = (float) (Math.sin(pitch) * speed + 0.05);
            vz[i] = (float) (Math.sin(ang) * Math.cos(pitch) * speed);
            maxLife[i] = 0.4f + RND.nextFloat() * 0.9f;
            life[i] = maxLife[i];
            size[i] = 0.06f + RND.nextFloat() * 0.12f;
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
        float dt = lastFrameNs == 0 ? 0.05f : (now - lastFrameNs) / 1_000_000_000f;
        lastFrameNs = now;
        dt = AnimationEngine.clampDt(dt);
        // particles tick roughly every client tick; scale
        dt = Math.min(dt * 3f, 0.08f);

        Physics phys = cfg.particlePhysics != null ? cfg.particlePhysics : Physics.BURST;
        double px = client.player.getX();
        double py = client.player.getY() + 1.0;
        double pz = client.player.getZ();
        World world = client.world;

        for (int i = 0; i < MAX; i++) {
            if (alive[i] == 0) continue;
            life[i] -= dt;
            if (life[i] <= 0) { alive[i] = 0; continue; }

            phase[i] += dt * 4f;

            switch (phys) {
                case GRAVITY -> {
                    vy[i] -= 0.35f * dt;
                    // ground bounce (simple)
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
                    float pull = 0.6f * dt;
                    vx[i] += dx / dist * pull;
                    vy[i] += dy / dist * pull;
                    vz[i] += dz / dist * pull;
                }
                case VORTEX -> {
                    float dx = x[i] - (float) px;
                    float dz = z[i] - (float) pz;
                    vx[i] += -dz * 0.8f * dt;
                    vz[i] += dx * 0.8f * dt;
                    vy[i] += 0.05f * dt;
                }
                case ZERO_G -> {
                    vx[i] *= 0.99f;
                    vy[i] *= 0.99f;
                    vz[i] *= 0.99f;
                }
                default -> {
                    // BURST: just damp
                    vx[i] *= 0.98f;
                    vy[i] *= 0.98f;
                    vz[i] *= 0.98f;
                }
            }

            // Sakura wind
            if (cfg.particleShape == Shape.SAKURA_SNOW) {
                vx[i] += MathHelper.sin(phase[i]) * 0.02f;
                vz[i] += MathHelper.cos(phase[i] * 0.7f) * 0.02f;
                vy[i] -= 0.02f * dt;
            }

            x[i] += vx[i];
            y[i] += vy[i];
            z[i] += vz[i];
        }

        // Ambient triggers
        if (cfg.particleAura && (client.player.isSprinting() || !client.player.isOnGround())) {
            if (RND.nextInt(3) == 0) {
                spawnTrail(px + (RND.nextFloat() - 0.5) * 0.6,
                        py - 0.8 + RND.nextFloat() * 0.3,
                        pz + (RND.nextFloat() - 0.5) * 0.6,
                        cfg.accentColor);
            }
        }
    }

    // Render accessors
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
