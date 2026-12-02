package com.arrowclickfx.ability;

/** Client-side energy reservoir for the cursor swarm. */
public final class SwarmEnergyManager {
    public static final float MAX = 48.0f;
    private static float energy = MAX;
    private static float displayed = MAX;

    private SwarmEnergyManager() {}

    public static void tick() {
        energy = Math.min(MAX, energy + 0.075f);
        displayed += (energy - displayed) * 0.18f;
    }

    public static boolean spend(float amount) {
        if (amount <= 0.0f || energy + 0.0001f < amount) return false;
        energy = Math.max(0.0f, energy - amount);
        return true;
    }

    public static float getEnergy() { return energy; }
    public static float getDisplayedEnergy() { return displayed; }
    public static float getProgress() { return Math.max(0.0f, Math.min(1.0f, displayed / MAX)); }
    public static void reset() { energy = MAX; displayed = MAX; }
}
