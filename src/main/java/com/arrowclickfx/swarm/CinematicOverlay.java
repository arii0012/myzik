package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import net.minecraft.client.gui.DrawContext;

/** Minimal cinematic letterbox overlay, drawn only in HUD space. */
public final class CinematicOverlay {
    private CinematicOverlay() {}

    public static void render(DrawContext context) {
        if (ArrowClickFXClient.CONFIG == null
                || !ArrowClickFXClient.CONFIG.cinematicMode
                || !ArrowClickFXClient.CONFIG.cinematicLetterbox) return;

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        float scale = Math.max(0.5f, Math.min(1.8f, ArrowClickFXClient.CONFIG.cinematicBarScale));
        int bar = Math.max(8, Math.min(height / 4, Math.round(Math.max(12, Math.min(42, height / 12)) * scale)));
        int accent = ArrowClickFXClient.CONFIG.accentColor & 0x00FFFFFF;

        context.fill(0, 0, width, bar, 0xE9000000);
        context.fill(0, height - bar, width, height, 0xE9000000);
        context.fill(0, bar - 1, width, bar, 0x55303030);
        context.fill(0, height - bar, width, height - bar + 1, 0x55303030);
        context.fill(width / 2 - 22, bar - 1, width / 2 + 22, bar, 0xAA000000 | accent);
        context.fill(width / 2 - 22, height - bar, width / 2 + 22, height - bar + 1, 0xAA000000 | accent);
    }
}
