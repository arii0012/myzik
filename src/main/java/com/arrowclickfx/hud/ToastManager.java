package com.arrowclickfx.hud;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Compact glass toasts bottom-right. Zero alloc after warm-up.
 */
public final class ToastManager {

    private static final class Toast {
        String title;
        String value;
        float life;
        float maxLife;
        float yOff;
    }

    private static final int POOL = 12;
    private static final List<Toast> active = new ArrayList<>(POOL);
    private static final List<Toast> pool = new ArrayList<>(POOL);
    private static long lastNs = 0;

    static {
        for (int i = 0; i < POOL; i++) pool.add(new Toast());
    }

    private ToastManager() {}

    public static void push(String title, String value) {
        if (ArrowClickFXClient.CONFIG != null && !ArrowClickFXClient.CONFIG.toastNotificationsEnabled) return;
        Toast t = pool.isEmpty() ? new Toast() : pool.remove(pool.size() - 1);
        t.title = title;
        t.value = value;
        t.maxLife = 1.5f;
        t.life = t.maxLife;
        t.yOff = 0f;
        active.add(t);
        if (active.size() > 6) {
            Toast old = active.remove(0);
            pool.add(old);
        }
    }

    public static void render(DrawContext ctx, int screenW, int screenH) {
        if (active.isEmpty()) return;
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : (now - lastNs) / 1_000_000_000f;
        lastNs = now;
        dt = AnimationEngine.clampDt(dt);

        MinecraftClient client = MinecraftClient.getInstance();
        int accent = ArrowClickFXClient.CONFIG.accentColor;
        int baseY = screenH - 28;
        int i = 0;

        Iterator<Toast> it = active.iterator();
        while (it.hasNext()) {
            Toast t = it.next();
            t.life -= dt;
            if (t.life <= 0) {
                it.remove();
                pool.add(t);
                continue;
            }
            float appear = AnimationEngine.saturate((t.maxLife - t.life) * 4f);
            float fade = AnimationEngine.saturate(t.life * 3f);
            float alpha = Math.min(appear, fade);
            int a = (int) (alpha * 220);

            int w = 140;
            int h = 22;
            int x = screenW - w - 10;
            int y = baseY - i * 26;

            // glass panel
            ctx.fill(x, y, x + w, y + h, (a * 2 / 3 << 24) | 0x00101018);
            ctx.fill(x, y, x + 2, y + h, (a << 24) | (accent & 0x00FFFFFF));
            ctx.drawText(client.textRenderer, "§e" + t.title, x + 8, y + 3, (a << 24) | 0x00FFFFFF, false);
            ctx.drawText(client.textRenderer, t.value, x + 8, y + 12, (a << 24) | 0x00CCCCCC, false);
            i++;
        }
    }
}
