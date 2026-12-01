package com.arrowclickfx.swarm;

/**
 * How aggressively the swarm reacts to threats and player actions.
 */
public enum SwarmAggressionLevel {
    PASSIVE("Passive", 0.0f),
    NEUTRAL("Neutral", 0.35f),
    DEFENSIVE("Defensive", 0.65f),
    BERSERK("Berserk", 1.0f),
    PVP_HUNTER("PvP Hunter", 1.0f);

    public final String displayName;
    /** 0..1 multiplier used by targeting logic */
    public final float factor;

    SwarmAggressionLevel(String displayName, float factor) {
        this.displayName = displayName;
        this.factor = factor;
    }

    public SwarmAggressionLevel next() {
        SwarmAggressionLevel[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
