package com.arrowclickfx.swarm;

/** Visual-only arrangements for the cursor companion swarm. */
public enum SwarmFormation {
    ORBIT("Спокойно рядом"),
    HELIX("Спираль"),
    LINE("Стенка"),
    V_FORM("V-строй"),
    WAVE("Волна"),
    FOLLOW("Следовать за мной"),
    ADAPTIVE("Адаптивный");

    public final String label;
    SwarmFormation(String label) { this.label = label; }

    public SwarmFormation next() {
        SwarmFormation[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
