package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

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
        pulse = AnimationEngine.lerp(pulse, 1f, Math.min(1f, dt * 2.5f));

        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int accent = (cfg != null ? cfg.accentColor : 0xFF00E5FF) & 0x00FFFFFF;

        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();

        // top glass strip
        int aTop = (int) (pulse * 100);
        ctx.fill(0, 0, w, 32, (aTop << 24) | 0x00060A12);
        ctx.fill(0, 0, w, 2, 0xFF000000 | accent);
        ctx.fill(0, 2, w, 3, 0x55000000 | accent);

        // brand chip
        String badge = "ArrowClickFX";
        int bw = client.textRenderer.getWidth(badge) + 20;
        int bx = w - bw - 14;
        int by = 9;
        ctx.fill(bx + 1, by + 2, bx + bw + 1, by + 16, 0x33000000);
        ctx.fill(bx, by, bx + bw, by + 14, 0xCC0A0C14);
        ctx.fill(bx, by, bx + 3, by + 14, 0xFF000000 | accent);
        ctx.drawText(client.textRenderer, badge, bx + 10, by + 3, 0xFFF0F4FA, false);

        // bottom hint
        String hint = "Right Shift  ·  open settings in world";
        int hw = client.textRenderer.getWidth(hint);
        int alpha = (int) (pulse * 150);
        ctx.drawText(client.textRenderer, hint, (w - hw) / 2, h - 20, (alpha << 24) | 0x00B8C0CC, false);

        // side rails
        int edge = (int) (pulse * 35);
        ctx.fill(0, 0, 2, h, (edge << 24) | accent);
        ctx.fill(w - 2, 0, w, h, (edge << 24) | accent);
    }
}
