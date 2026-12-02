package com.arrowclickfx.anim;

/**
 * One-click visual themes bundling colors + animation defaults.
 */
public enum MasterThemePreset {
    CELESTIAL("Celestial Angel", 0xFFFFF6D0, 0xFFB8D4FF, new int[]{0xFFFFF6D0, 0xFFB8D4FF, 0xFFFFFFFF}),
    NEON_CYBER("Neon Cyberpunk", 0xFF00E5FF, 0xFFFF00AA, new int[]{0xFF00E5FF, 0xFF7B2DFF, 0xFFFF00AA}),
    ABYSSAL("Abyssal Void", 0xFF6B5CFF, 0xFF1A1030, new int[]{0xFF2A1A50, 0xFF6B5CFF, 0xFF00FFCC}),
    SAKURA("Sakura Anime", 0xFFFF8FB8, 0xFFFFD6E8, new int[]{0xFFFF8FB8, 0xFFFFC0D9, 0xFFFFFFFF}),
    RETRO("Retro Arcade", 0xFF39FF14, 0xFFFF10F0, new int[]{0xFF39FF14, 0xFFFF10F0, 0xFF00FFFF});

    public final String label;
    public final int accent;
    public final int secondary;
    public final int[] gradient;

    MasterThemePreset(String label, int accent, int secondary, int[] gradient) {
        this.label = label;
        this.accent = accent;
        this.secondary = secondary;
        this.gradient = gradient;
    }

    public MasterThemePreset next() {
        MasterThemePreset[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
