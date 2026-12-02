package com.arrowclickfx.anim;

public enum UiAnimationPreset {
    APPLE_SPRING("Apple Spring"),
    CYBER_GLITCH("Cyber Glitch"),
    LIQUID_MORPH("Liquid Morph"),
    ORIGAMI_FOLD("Origami Fold"),
    ZEN_SILK("Zen Silk");

    public final String label;
    UiAnimationPreset(String label) { this.label = label; }

    public UiAnimationPreset next() {
        UiAnimationPreset[] v = values();
        return v[(ordinal() + 1) % v.length];
    }

    /** Evaluate open progress 0..1 with preset-specific curve */
    public float evaluate(float rawT) {
        float t = AnimationEngine.saturate(rawT);
        return switch (this) {
            case APPLE_SPRING -> {
                float s = AnimationEngine.easeOutBack(Math.min(1f, t * 1.05f));
                yield Math.min(s, 1.12f);
            }
            case CYBER_GLITCH -> t < 0.12f ? AnimationEngine.smoothstep(t / 0.12f) : 1f;
            case LIQUID_MORPH -> AnimationEngine.easeInOutCubic(t);
            case ORIGAMI_FOLD -> AnimationEngine.easeOutExpo(t);
            case ZEN_SILK -> AnimationEngine.easeOutExpo(AnimationEngine.smootherstep(t));
        };
    }

    public float scaleFrom(float progress) {
        float p = AnimationEngine.saturate(progress);
        return switch (this) {
            case ZEN_SILK -> AnimationEngine.lerp(0.92f, 1.0f, p);
            case APPLE_SPRING -> AnimationEngine.lerp(0.88f, 1.0f, Math.min(1f, p));
            case ORIGAMI_FOLD -> AnimationEngine.lerp(0.85f, 1.0f, p);
            case LIQUID_MORPH -> AnimationEngine.lerp(0.94f, 1.0f, p);
            case CYBER_GLITCH -> p < 0.12f ? AnimationEngine.lerp(0.97f, 1.02f, p / 0.12f) : 1f;
        };
    }
}
