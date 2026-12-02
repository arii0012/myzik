package com.arrowclickfx.ability;

import java.util.List;

/** First level of the two-tier ability wheel. */
public enum AbilityCategory {
    ARTIFICIAL("Искусственные", "✧", List.of(CursorAbility.DOMINION, CursorAbility.SKY_BRIDGE)),
    NATURE("Природные", "❋", List.of(CursorAbility.METEOR, CursorAbility.TORNADO)),
    TELEKINESIS("Телекинез", "✥", List.of(CursorAbility.GOD_HAND, CursorAbility.LONG_REACH, CursorAbility.HAND_FLIGHT)),
    COMBAT("Бой", "⚔", List.of(CursorAbility.SPATIAL_DASH, CursorAbility.NOVA)),
    SAFE("Сейф", "◈", List.of(CursorAbility.DOME, CursorAbility.GUARDIAN));

    public final String title;
    public final String icon;
    private final List<CursorAbility> abilities;

    AbilityCategory(String title, String icon, List<CursorAbility> abilities) {
        this.title = title;
        this.icon = icon;
        this.abilities = abilities;
    }

    public List<CursorAbility> abilities() {
        return abilities;
    }
}
