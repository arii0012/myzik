package com.arrowclickfx.ability;

public enum CursorAbility {
    DOMINION("Cursor Dominion", "Orbiting ring", "✦", 0.0f),
    SKY_BRIDGE("Sky Bridge", "Ascension pillar", "↑", 0.25f),
    METEOR("Meteor Strike", "Cursor meteor rain", "✧", 16.0f),
    SPATIAL_DASH("Spatial Path", "Supersonic dash", "➤", 10.0f),
    TORNADO("Cursor Tornado", "Spiral barrage", "≋", 8.0f),
    DOME("Dominion Dome", "Containment sphere", "◉", 18.0f),
    GOD_HAND("God Hand", "Swarm telekinesis", "✥", 5.0f);

    public final String title;
    public final String subtitle;
    public final String icon;
    public final float cost;

    CursorAbility(String title, String subtitle, String icon, float cost) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.cost = cost;
    }
}
