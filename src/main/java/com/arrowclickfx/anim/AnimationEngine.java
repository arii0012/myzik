package com.arrowclickfx.anim;

/**
 * Frame-rate independent animation utilities.
 * Spring, bezier, lerp, color waves — zero allocation in hot paths.
 */
public final class AnimationEngine {

    private AnimationEngine() {}

    /** Seconds since last call site should pass real frame dt */
    public static float clampDt(float dt) {
        if (dt < 0.001f) return 0.001f;
        if (dt > 0.1f) return 0.1f;
        return dt;
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float invLerp(float a, float b, float v) {
        return (v - a) / (b - a);
    }

    public static float smoothstep(float t) {
        t = saturate(t);
        return t * t * (3f - 2f * t);
    }

    public static float smootherstep(float t) {
        t = saturate(t);
        return t * t * t * (t * (t * 6f - 15f) + 10f);
    }

    public static float saturate(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    /** cubic-bezier approximation for common easing (Zen Silk style) */
    public static float easeOutExpo(float t) {
        t = saturate(t);
        return t >= 1f ? 1f : 1f - (float) Math.pow(2.0, -10.0 * t);
    }

    public static float easeOutBack(float t) {
        t = saturate(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(t - 1f, 3.0) + c1 * (float) Math.pow(t - 1f, 2.0);
    }

    public static float easeInOutCubic(float t) {
        t = saturate(t);
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2.0 * t + 2.0, 3.0) / 2f;
    }

    /**
     * Damped harmonic oscillator (Apple Spring style).
     * state[0]=position, state[1]=velocity. target is rest position.
     */
    public static void spring(float[] state, float target, float dt, float stiffness, float damping) {
        float x = state[0] - target;
        float v = state[1];
        float a = -stiffness * x - damping * v;
        v += a * dt;
        x += v * dt;
        state[0] = x + target;
        state[1] = v;
    }

    /** Simple critically-damped-ish spring toward target */
    public static float springScalar(float current, float target, float velocity, float dt,
                                     float stiffness, float damping, float[] outVelocity) {
        float x = current - target;
        float a = -stiffness * x - damping * velocity;
        float nv = velocity + a * dt;
        float nx = current + nv * dt;
        if (outVelocity != null && outVelocity.length > 0) outVelocity[0] = nv;
        return nx;
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = saturate(t);
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Animated gradient wave along index 0..1 */
    public static int gradientWave(float t, float timeSec, int[] stops) {
        if (stops == null || stops.length == 0) return 0xFFFFFFFF;
        if (stops.length == 1) return stops[0];
        float wave = t + timeSec * 0.15f;
        wave = wave - (float) Math.floor(wave);
        float scaled = wave * (stops.length - 1);
        int i = (int) scaled;
        if (i >= stops.length - 1) return stops[stops.length - 1];
        float f = scaled - i;
        return lerpColor(stops[i], stops[i + 1], f);
    }

    public static int hsb(float hue, float sat, float bri, int alpha) {
        hue = hue % 360f;
        if (hue < 0) hue += 360f;
        float c = bri * sat;
        float x = c * (1f - Math.abs((hue / 60f) % 2f - 1f));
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
        return (alpha << 24) | (ri << 16) | (gi << 8) | bi;
    }
}
