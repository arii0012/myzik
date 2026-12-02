package com.arrowclickfx.ability;

import java.util.List;

/** Compatibility facade for older GUI integrations; mirrors the canonical five-by-eight registry. */
@Deprecated
public enum AbilityCategory {
    COMBAT("Бой", "⚔", AbilityBranch.COMBAT.abilities()),
    TELEKINESIS("Телекинез", "✥", AbilityBranch.TELEKINESIS.abilities()),
    ARTIFICIAL("Искусственные", "✧", AbilityBranch.ARTIFICIAL.abilities()),
    NATURE("Природные", "❋", AbilityBranch.NATURE.abilities()),
    SAFE("Сейф", "◈", AbilityBranch.SAFE.abilities());

    public final String title;
    public final String icon;
    private final List<SwarmAbility> abilities;

    AbilityCategory(String title, String icon, List<SwarmAbility> abilities) {
        this.title = title;
        this.icon = icon;
        this.abilities = List.copyOf(abilities);
    }

    public List<SwarmAbility> abilities() { return abilities; }
}