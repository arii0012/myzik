package com.arrowclickfx.ability;

import net.minecraft.client.MinecraftClient;

/** Client-side energy reservoir for the cursor swarm. */
public final class SwarmEnergyManager {
    public static final float MAX = 48.0f;
    private static float energy = MAX;
    private static float displayed = MAX;
    private static boolean creativeMode;

    private SwarmEnergyManager() {}

    public static void tick(MinecraftClient client) {
        creativeMode = client != null && client.player != null && client.player.isCreative();
        if (!creativeMode) energy = Math.min(MAX, energy + 0.075f);
        else energy = MAX;
        displayed += (energy - displayed) * 0.18f;
    }

    public static boolean spend(float amount) {
        if (amount <= 0.0f) return false;
        if (creativeMode) return true;
        if (energy + 0.0001f < amount) return false;
        energy = Math.max(0.0f, energy - amount);
        return true;
    }

    public static float getEnergy() { return energy; }
    public static float getDisplayedEnergy() { return displayed; }
    public static float getProgress() { return Math.max(0.0f, Math.min(1.0f, displayed / MAX)); }
    public static void reset() { energy = MAX; displayed = MAX; creativeMode = false; }
}
