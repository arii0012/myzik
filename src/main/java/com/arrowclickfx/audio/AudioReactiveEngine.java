package com.arrowclickfx.audio;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import net.minecraft.client.MinecraftClient;

/**
 * Lightweight audio-reactive driver without heavy mixins.
 * Combines synthetic bass phase with spikes from combat/actions.
 */
public final class AudioReactiveEngine {

    private static float bass;
    private static float pulse;
    private static float energy;
    private static long lastNs;
    private static float phase;

    private AudioReactiveEngine() {}

    public static void tick(MinecraftClient client) {
        if (!ArrowClickFXClient.CONFIG.audioReactive) return;
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.05f : (now - lastNs) / 1_000_000_000f;
        lastNs = now;
        dt = AnimationEngine.clampDt(dt);

        phase += dt * (1.8f + energy * 2.5f);
        float wave = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2.0);
        // soft decay of transient energy
        energy = Math.max(0f, energy - dt * 1.8f);
        bass = AnimationEngine.lerp(bass, wave * 0.6f + energy * 0.8f, Math.min(1f, dt * 10f));
        pulse = AnimationEngine.lerp(pulse, energy > 0.4f ? 1f : bass, Math.min(1f, dt * 12f));
    }

    /** Call on hit / kill / explosion-like events */
    public static void bump(float amount) {
        energy = Math.min(1.5f, energy + amount);
    }

    public static float getBass() { return bass; }
    public static float getPulse() { return pulse; }
    public static float getEnergy() { return energy; }
    public static float orbitScale() { return 1f + bass * 0.25f; }
    public static float glowBoost() { return 1f + pulse * 0.5f; }
}
