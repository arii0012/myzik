package com.arrowclickfx.swarm;

public enum SwarmVisualStyle {
    CRYSTAL("3D Crystal"),
    ANIME("Anime Cel"),
    WIREFRAME("Cyber Wire"),
    RETRO("Retro 8-Bit"),
    SPIRIT("Spirit Blades"),
    MINIMAL("Minimal Dot"),
    AURORA("Aurora Wings"),
    ORBITAL("Orbital Rings"),
    GOD_WAND("God Wand");

    public final String label;
    SwarmVisualStyle(String label) { this.label = label; }

    public SwarmVisualStyle next() {
        SwarmVisualStyle[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
