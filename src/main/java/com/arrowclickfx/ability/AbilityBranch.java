package com.arrowclickfx.ability;

import java.util.List;

/** Exactly five branches, each exposing exactly eight abilities. */
public enum AbilityBranch {
    COMBAT("Бой","⚔", List.of(
            SwarmAbility.HEAVENLY_BLADE_JUDGMENT, SwarmAbility.CRIMSON_WALTZ,
            SwarmAbility.HYPER_RAILGUN_LANCE, SwarmAbility.BLADE_TORNADO_BARRAGE,
            SwarmAbility.EXECUTIONERS_GUILLOTINE, SwarmAbility.ARC_CHAIN_LIGHTNING,
            SwarmAbility.ORBITING_PHANTOM_BLADES, SwarmAbility.SWARM_SUPERNOVA)),
    TELEKINESIS("Телекинез","✥", List.of(
            SwarmAbility.TELEKINETIC_GIANT_HANDS, SwarmAbility.TELEKINETIC_PALM_FLIGHT,
            SwarmAbility.HYPER_CUBE_COMPRESSION, SwarmAbility.BLOCK_RIP_AND_THROW,
            SwarmAbility.GRAVITY_SLAM, SwarmAbility.ZERO_G_FIELD,
            SwarmAbility.GRAVITY_SINGULARITY, SwarmAbility.FORCE_PUSH_WAVE)),
    ARTIFICIAL("Искусственные","✧", List.of(
            SwarmAbility.LONG_REACH_LINK, SwarmAbility.ORBITAL_ANNIHILATOR_BEAM,
            SwarmAbility.SWARM_DOPPELGANGER, SwarmAbility.LASER_GRID_CAGE,
            SwarmAbility.CYBER_SKY_BRIDGE, SwarmAbility.VEIN_DRILL_SWARM,
            SwarmAbility.LASER_TRIPWIRE_MINES, SwarmAbility.ECHO_GHOST_REPLAY)),
    NATURE("Природные","❋", List.of(
            SwarmAbility.ABSOLUTE_ZERO_STASIS, SwarmAbility.CURSOR_METEOR_STRIKE,
            SwarmAbility.THUNDERSTORM_SMITE, SwarmAbility.SAKURA_PETAL_STORM,
            SwarmAbility.EARTH_SHATTER_SPIKES, SwarmAbility.HORNET_SWARM,
            SwarmAbility.SOLAR_FLARE_PILLAR, SwarmAbility.THORNY_VINE_SNARE)),
    SAFE("Сейф","◈", List.of(
            SwarmAbility.DEFLECTOR_AEGIS_DOME, SwarmAbility.QUANTUM_MIRAGE_SWAP,
            SwarmAbility.FEATHER_CUSHION, SwarmAbility.SHADOW_VEIL_STEALTH,
            SwarmAbility.REPULSION_PULSE, SwarmAbility.VITALITY_COCOON,
            SwarmAbility.EMERGENCY_BLINK, SwarmAbility.MIRROR_COUNTER_STRIKE));

    public final String title;
    public final String icon;
    private final List<SwarmAbility> abilities;

    AbilityBranch(String title, String icon, List<SwarmAbility> abilities) {
        this.title = title;
        this.icon = icon;
        this.abilities = List.copyOf(abilities);
        if (this.abilities.size() != 8) throw new IllegalStateException(name() + " must contain exactly 8 abilities");
    }

    public List<SwarmAbility> abilities() { return abilities; }

    public static AbilityBranch of(SwarmAbility ability) {
        for (AbilityBranch branch : values()) if (branch.abilities.contains(ability)) return branch;
        throw new IllegalArgumentException("Unassigned ability: " + ability);
    }

    public static void validateRegistry() {
        if (SwarmAbility.values().length != 40 || values().length != 5)
            throw new IllegalStateException("ArrowClickFX ability registry must be exactly 5 x 8");
        for (AbilityBranch branch : values()) if (branch.abilities.size() != 8)
            throw new IllegalStateException(branch.name() + " has invalid ability count");
    }
}