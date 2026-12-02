package com.arrowclickfx.swarm;

/** Visual-only arrangements for the cursor companion swarm. */
public enum SwarmFormation {
    ORBIT("Орбита"),
    HELIX("Спираль"),
    LINE("Линия"),
    V_FORM("V-строй"),
    WAVE("Волна"),
    FOLLOW("Сопровождение"),
    ADAPTIVE("Адаптивный");

    public final String label;
    SwarmFormation(String label) { this.label = label; }

    public SwarmFormation next() {
        SwarmFormation[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
