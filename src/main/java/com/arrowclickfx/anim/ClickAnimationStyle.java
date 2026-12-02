package com.arrowclickfx.anim;

public enum ClickAnimationStyle {
    SHOCKWAVE("Shockwave Ripple"),
    STARBURST("Starburst"),
    VORTEX("Vortex Spiral"),
    CYBER_LOCK("Cyber Lock"),
    SAKURA("Sakura Petals"),
    LIGHTNING("Lightning"),
    LIQUID("Liquid Splash"),
    SACRED("Sacred Geometry"),
    CLASSIC("Classic Arrow");

    public final String label;
    ClickAnimationStyle(String label) { this.label = label; }

    public ClickAnimationStyle next() {
        ClickAnimationStyle[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
