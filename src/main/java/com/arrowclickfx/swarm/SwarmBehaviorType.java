package com.arrowclickfx.swarm;

/**
 * Personality / movement style of the cursor swarm.
 */
public enum SwarmBehaviorType {
    CURIOUS("Curious", "Explore chests, ores, mobs"),
    LOYAL("Loyal", "Bodyguard formation"),
    LAZY("Lazy", "Slow drift, rest on player"),
    HYPERACTIVE("Hyperactive", "Zigzag, sparks, instant rush"),
    TACTICAL("Tactical", "Phalanx, sequential attacks");

    public final String displayName;
    public final String description;

    SwarmBehaviorType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public SwarmBehaviorType next() {
        SwarmBehaviorType[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
