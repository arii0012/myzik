package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

/**
 * Soft branded overlay on the Minecraft title screen.
 * Does not replace vanilla buttons — only adds visual polish.
 */
public final class MainMenuStyle {

    private static float pulse;
    private static long lastNs;

    private MainMenuStyle() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof TitleScreen)) return;
            ScreenEvents.afterRender(screen).register(MainMenuStyle::afterTitleRender);
        });
    }

    private static void afterTitleRender(Screen screen, DrawContext ctx, int mouseX, int mouseY, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : (now - lastNs) / 1_000_000_000f;
        lastNs = now;
        dt = AnimationEngine.clampDt(dt);
        pulse = AnimationEngine.lerp(pulse, 1f, Math.min(1f, dt * 3f));

        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int accent = (cfg != null ? cfg.accentColor : 0xFF00E5FF) & 0x00FFFFFF;

        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();

        // subtle top vignette / brand bar
        int aTop = (int) (pulse * 90);
        ctx.fill(0, 0, w, 28, (aTop << 24) | 0x00060A10);
        ctx.fill(0, 0, w, 2, 0xFF000000 | accent);

        // corner badge
        String badge = "ArrowClickFX";
        int bw = client.textRenderer.getWidth(badge) + 16;
        int bx = w - bw - 12;
        int by = 8;
        ctx.fill(bx, by, bx + bw, by + 14, 0xAA0A0C14);
        ctx.fill(bx, by, bx + 2, by + 14, 0xFF000000 | accent);
        ctx.drawText(client.textRenderer, badge, bx + 8, by + 3, 0xFFE8EEF8, false);

        // soft bottom hint
        String hint = "Right Shift · settings in-game";
        int hw = client.textRenderer.getWidth(hint);
        int alpha = (int) (pulse * 140);
        ctx.drawText(client.textRenderer, hint, (w - hw) / 2, h - 18, (alpha << 24) | 0x00AABBCC, false);

        // very light side accent glow (non-intrusive)
        int edge = (int) (pulse * 28);
        ctx.fill(0, 0, 2, h, (edge << 24) | accent);
        ctx.fill(w - 2, 0, w, h, (edge << 24) | accent);
    }
}
