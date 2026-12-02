package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.input.KeybindRegistry;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Toggle / Cycle / Wheel / Action button with hover spring, border glow, keybind badge.
 */
public final class SmartButton {

    public enum Kind { TOGGLE, CYCLE, WHEEL, ACTION }

    public final String id;
    public final Kind kind;
    public final Supplier<String> label;
    public final Runnable onLeft;
    public final Runnable onRight;
    public final Consumer<Double> onWheel; // nullable
    public final String keybindId; // nullable

    public int x, y, w, h;
    public float hover;   // 0..1
    public float pulse;   // click flash
    public float press;   // spring press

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
        hover = AnimationEngine.lerp(hover, target, Math.min(1f, dt * 14f));
        if (pulse > 0f) pulse = Math.max(0f, pulse - dt * 4f);
        if (press > 0f) press = Math.max(0f, press - dt * 6f);
    }

    public void render(DrawContext ctx, TextRenderer tr, int accent, double mouseX, double mouseY, float time) {
        // Spotlight distance
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float dist = (float) Math.hypot(mouseX - cx, mouseY - cy);
        float spot = Math.max(0f, 1f - dist / 80f) * 0.18f;

        int bgA = (int) (0x50 + hover * 50 + spot * 90);
        int bg = (Math.min(255, bgA) << 24) | 0x00141822;
        ctx.fill(x, y, x + w, y + h, bg);

        // border glow
        float borderStr = Math.max(hover, pulse) * 0.85f + spot;
        if (borderStr > 0.04f) {
            int ba = (int) (borderStr * 210);
            int bc = (ba << 24) | (accent & 0x00FFFFFF);
            ctx.fill(x, y, x + w, y + 1, bc);
            ctx.fill(x, y + h - 1, x + w, y + h, bc);
            ctx.fill(x, y, x + 1, y + h, bc);
            ctx.fill(x + w - 1, y, x + w, y + h, bc);
        }

        // press squash visual via darker fill
        if (press > 0.05f) {
            int pa = (int) (press * 40);
            ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, (pa << 24));
        }

        String text = label.get();
        ctx.drawText(tr, text, x + 8, y + (h - 8) / 2, 0xFFFFFFFF, false);

        // kind hint
        String hint = switch (kind) {
            case TOGGLE -> "LMB";
            case CYCLE -> "L/R";
            case WHEEL -> "Wheel";
            case ACTION -> "LMB";
        };
        int hw = tr.getWidth(hint);
        ctx.drawText(tr, "§8" + hint, x + w - hw - 34, y + (h - 8) / 2, 0xFF555555, false);

        // keybind badge
        if (keybindId != null) {
            boolean listening = KeybindRegistry.isListening() && keybindId.equals(KeybindRegistry.listeningId);
            String badge = listening ? "..." : KeybindRegistry.label(keybindId);
            int bw = tr.getWidth(badge) + 6;
            int bx = x + w - bw - 4;
            int by = y + 3;
            int badgeBg = listening
                    ? ((int) ((0.5f + 0.5f * (float) Math.sin(time * 8f)) * 200) << 24) | 0x00FFAA00
                    : 0xFF2A2A38;
            ctx.fill(bx, by, bx + bw, y + h - 3, badgeBg);
            ctx.drawText(tr, badge, bx + 3, y + (h - 8) / 2, listening ? 0xFF000000 : 0xFFCCCCCC, false);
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
            pulse = 0.5f;
        }
    }
}
