package com.arrowclickfx.swarm;

/** Selects the visual body used by every swarm agent. */
public enum SwarmVisualForm {
    TRUE_3D("Объёмные курсоры"),
    PARASITE("Паразиты / симбиоты"),
    GHOUL_KAGUNE("Гуль — Кагуне");

    public final String label;
    SwarmVisualForm(String label) { this.label = label; }

    public SwarmVisualForm next() {
        SwarmVisualForm[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
