package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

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

        // Rounded MYZIK identity card: compact enough not to cover vanilla menu controls.
        String brand = "MYZIK";
        String sub = "ARROWCLICKFX  /  CURSOR SWARM";
        int bw = Math.max(client.textRenderer.getWidth(brand) + 24,
                client.textRenderer.getWidth(sub) + 24);
        int bx = w - bw - 14;
        int by = 7;
        roundedPanel(ctx, bx, by, bw, 30, 0xE90A101B, 0xFF000000 | accent);
        boolean uniformFont = cfg != null && cfg.uiUniformFont;
        ctx.drawText(client.textRenderer,
                Text.literal(brand).styled(style -> style.withBold(true)
                        .withFont(Identifier.of("minecraft", uniformFont ? "uniform" : "default"))),
                bx + 10, by + 4, 0xFFF5FAFF, false);
        ctx.drawText(client.textRenderer, sub, bx + 10, by + 17, 0xFF9CAFC2, false);

        // bottom hint
        String hint = "MYZIK MOD  ·  Right Shift: settings  ·  F9: swarm";
        int hw = client.textRenderer.getWidth(hint);
        int alpha = (int) (pulse * 150);
        ctx.drawText(client.textRenderer, hint, (w - hw) / 2, h - 20, (alpha << 24) | 0x00B8C0CC, false);

        // side rails
        int edge = (int) (pulse * 35);
        ctx.fill(0, 0, 2, h, (edge << 24) | accent);
        ctx.fill(w - 2, 0, w, h, (edge << 24) | accent);
    }

    private static void roundedPanel(DrawContext ctx, int x, int y, int width, int height,
                                     int fill, int edge) {
        ctx.fill(x + 3, y, x + width - 3, y + height, fill);
        ctx.fill(x + 1, y + 2, x + width - 1, y + height - 2, fill);
        ctx.fill(x, y + 4, x + width, y + height - 4, fill);
        ctx.fill(x + 5, y, x + width - 5, y + 1, edge);
        ctx.fill(x + 5, y + height - 1, x + width - 5, y + height, edge);
        ctx.fill(x, y + 5, x + 1, y + height - 5, edge);
        ctx.fill(x + width - 1, y + 5, x + width, y + height - 5, edge);
    }
}
