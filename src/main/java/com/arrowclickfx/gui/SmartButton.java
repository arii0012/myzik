package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.input.KeybindRegistry;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SmartButton {

    public enum Kind { TOGGLE, CYCLE, WHEEL, ACTION }

    public final String id;
    public final Kind kind;
    public final Supplier<String> label;
    public final Runnable onLeft;
    public final Runnable onRight;
    public final Consumer<Double> onWheel;
    public final String keybindId;

    public int x, y, w, h;
    public float hover;
    public float pulse;
    public float press;

    public SmartButton(String id, Kind kind, Supplier<String> label,
                       Runnable onLeft, Runnable onRight,
                       Consumer<Double> onWheel, String keybindId) {
        this.id = id;
        this.kind = kind;
        this.label = label;
        this.onLeft = onLeft;
        this.onRight = onRight;
        this.onWheel = onWheel;
        this.keybindId = keybindId;
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void update(float dt, boolean hovered) {
        float target = hovered ? 1f : 0f;
        hover = AnimationEngine.lerp(hover, target, Math.min(1f, dt * 16f));
        if (pulse > 0f) pulse = Math.max(0f, pulse - dt * 5f);
        if (press > 0f) press = Math.max(0f, press - dt * 7f);
    }

    public void render(DrawContext ctx, TextRenderer tr, int accent, double mouseX, double mouseY, float time) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float dist = (float) Math.hypot(mouseX - cx, mouseY - cy);
        float spot = Math.max(0f, 1f - dist / 90f);

        int baseA = (int) (0x38 + hover * 55 + spot * 40);
        int bg = (Math.min(255, baseA) << 24) | 0x00141A24;
        ctx.fill(x, y, x + w, y + h, bg);

        // left accent bar when hovered / pulsed
        float bar = Math.max(hover, pulse);
        if (bar > 0.05f) {
            int ba = (int) (bar * 230);
            ctx.fill(x, y, x + 2, y + h, (ba << 24) | (accent & 0x00FFFFFF));
        }

        // border
        float borderStr = Math.max(hover * 0.7f, pulse * 0.9f) + spot * 0.25f;
        if (borderStr > 0.05f) {
            int ba = (int) (borderStr * 180);
            int bc = (ba << 24) | (accent & 0x00FFFFFF);
            ctx.fill(x, y, x + w, y + 1, bc);
            ctx.fill(x, y + h - 1, x + w, y + h, bc);
            ctx.fill(x + w - 1, y, x + w, y + h, bc);
        }

        if (press > 0.05f) {
            ctx.fill(x + 2, y + 1, x + w - 1, y + h - 1, ((int) (press * 50) << 24));
        }

        String text = label.get();
        ctx.drawText(tr, text, x + 10, y + (h - 8) / 2, 0xFFECECF0, false);

        // keybind badge
        if (keybindId != null) {
            boolean listening = KeybindRegistry.isListening() && keybindId.equals(KeybindRegistry.listeningId);
            String badge = listening ? "···" : KeybindRegistry.label(keybindId);
            int bw = tr.getWidth(badge) + 8;
            int bx = x + w - bw - 5;
            int by = y + 4;
            int badgeBg = listening
                    ? ((int) ((0.55f + 0.45f * (float) Math.sin(time * 9f)) * 220) << 24) | 0x00FFCC44
                    : 0xAA1A1F2A;
            ctx.fill(bx, by, bx + bw, y + h - 4, badgeBg);
            ctx.drawText(tr, badge, bx + 4, y + (h - 8) / 2, listening ? 0xFF1A1000 : 0xFFB8B8C8, false);
        }
    }

    public void clickLeft() {
        if (onLeft != null) onLeft.run();
        pulse = 1f;
        press = 1f;
    }

    public void clickRight() {
        if (onRight != null) onRight.run();
        pulse = 1f;
        press = 1f;
    }

    public void scroll(double amount) {
        if (onWheel != null) {
            onWheel.accept(amount);
            pulse = 0.55f;
        }
    }
}
