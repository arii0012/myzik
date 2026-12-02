package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.input.KeybindRegistry;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Premium interactive button with spring hover, glow border, status pill.
 */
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
        hover = AnimationEngine.lerp(hover, target, Math.min(1f, dt * 18f));
        if (pulse > 0f) pulse = Math.max(0f, pulse - dt * 5.5f);
        if (press > 0f) press = Math.max(0f, press - dt * 8f);
    }

    public void render(DrawContext ctx, TextRenderer tr, int accentRgb, double mouseX, double mouseY, float time) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float dist = (float) Math.hypot(mouseX - cx, mouseY - cy);
        float spot = Math.max(0f, 1f - dist / 100f);

        // soft shadow under button
        int shA = (int) (18 + hover * 22);
        ctx.fill(x + 2, y + 3, x + w + 2, y + h + 3, (shA << 24));

        // body — glass gradient feel (two layers)
        int bodyA = (int) (0x55 + hover * 40 + spot * 25);
        int body = (Math.min(255, bodyA) << 24) | 0x00121822;
        fillSoft(ctx, x, y, w, h, body);

        // top sheen and a moving glass highlight
        int sheen = (int) (18 + hover * 30);
        ctx.fill(x + 3, y + 1, x + w - 3, y + 2, (sheen << 24) | 0x00FFFFFF);
        float glintPhase = (float) ((Math.sin(time * 1.7f + id.hashCode() * 0.013f) + 1f) * 0.5f);
        int glintX = x + 5 + (int) (glintPhase * Math.max(1, w - 18));
        int glintAlpha = (int) (24 + hover * 72);
        ctx.fill(glintX, y + 2, Math.min(x + w - 4, glintX + 10), y + 3,
                (glintAlpha << 24) | 0x00FFFFFF);
        ctx.fill(x + 5, y + h - 2, x + w - 5, y + h - 1, 0x0CFFFFFF);

        // left accent rail
        float rail = Math.max(hover, pulse * 0.9f);
        if (rail > 0.04f) {
            int ra = (int) (rail * 240);
            ctx.fill(x, y + 2, x + 3, y + h - 2, (ra << 24) | accentRgb);
            // soft bloom next to rail
            ctx.fill(x + 3, y + 3, x + 8, y + h - 3, ((ra / 4) << 24) | accentRgb);
        }

        // border glow with a subtle active scan accent
        float border = Math.max(hover * 0.75f, pulse) + spot * 0.2f;
        if (border > 0.05f) {
            int ba = (int) (border * 160);
            int bc = (ba << 24) | accentRgb;
            ctx.fill(x, y, x + w, y + 1, bc);
            ctx.fill(x, y + h - 1, x + w, y + h, bc);
            ctx.fill(x, y, x + 1, y + h, bc);
            ctx.fill(x + w - 1, y, x + w, y + h, bc);
        }

        // press dim
        if (press > 0.05f) {
            ctx.fill(x + 3, y + 2, x + w - 2, y + h - 2, ((int) (press * 55) << 24));
        }

        // compact information control; clicked independently from the setting
        int infoX = x + w - 19;
        int infoY = y + (h - 14) / 2;
        ctx.fill(infoX, infoY, infoX + 14, infoY + 14, 0xAA202A3A);
        ctx.drawText(tr, "i", infoX + 5, infoY + 3, 0xFFB9D7FF, true);

        // label
        String text = RussianLocalization.translate(label.get());
        int textY = y + (h - 8) / 2;
        if (ArrowClickFXClient.CONFIG != null && ArrowClickFXClient.CONFIG.uiUniformFont) {
            ctx.drawText(tr, Text.literal(text).styled(style ->
                    style.withFont(Identifier.of("minecraft", "uniform"))),
                    x + 12, textY, 0xFFF2F4FA, false);
        } else {
            ctx.drawText(tr, text, x + 12, textY, 0xFFF2F4FA, false);
        }

        // kind chip (right side, before bind)
        String chip = RussianLocalization.translate(switch (kind) {
            case TOGGLE -> "toggle";
            case CYCLE -> "cycle";
            case WHEEL -> "scroll";
            case ACTION -> "run";
        });
        int chipW = tr.getWidth(chip) + 8;
        int chipX = x + w - chipW - (keybindId != null ? 58 : 32);
        int chipA = (int) (0x40 + hover * 30);
        ctx.fill(chipX, y + 5, chipX + chipW, y + h - 5, (chipA << 24) | 0x00202838);
        ctx.drawText(tr, "§8" + chip, chipX + 4, textY, 0xFF8890A0, false);

        // keybind badge
        if (keybindId != null) {
            boolean listening = KeybindRegistry.isListening() && keybindId.equals(KeybindRegistry.listeningId);
            String badge = listening ? "···" : KeybindRegistry.label(keybindId);
            int bw = Math.max(22, tr.getWidth(badge) + 10);
            int bx = x + w - bw - 28;
            int by = y + 4;
            if (listening) {
                float blink = 0.55f + 0.45f * (float) Math.sin(time * 10f);
                int ba = (int) (blink * 230);
                ctx.fill(bx, by, bx + bw, y + h - 4, (ba << 24) | 0x00FFC94A);
                ctx.drawText(tr, badge, bx + (bw - tr.getWidth(badge)) / 2, textY, 0xFF1A1200, false);
            } else {
                ctx.fill(bx, by, bx + bw, y + h - 4, 0xBB151A26);
                // tiny accent top
                ctx.fill(bx, by, bx + bw, by + 1, 0x66000000 | accentRgb);
                ctx.drawText(tr, badge, bx + (bw - tr.getWidth(badge)) / 2, textY, 0xFFC8CDD8, false);
            }
        }
    }

    private static void fillSoft(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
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
            pulse = 0.6f;
        }
    }
}
