package com.arrowclickfx.swarm;

/**
 * Resource model for the swarm.
 */
public enum SwarmDifficultyMode {
    ARCADE("Arcade", "Infinite energy"),
    STAMINA("Stamina", "Fatigue after long work"),
    HARDCORE("Hardcore", "Hunger + mood (Tamagotchi)");

    public final String displayName;
    public final String description;

    SwarmDifficultyMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public SwarmDifficultyMode next() {
        SwarmDifficultyMode[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
