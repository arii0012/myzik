package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.input.KeybindRegistry;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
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

    private static Text uiText(String value) {
        return Text.literal(value).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("minecraft", "uniform"))));
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void update(float dt, boolean hovered) {
        float target = hovered ? 1f : 0f;
        hover = AnimationEngine.lerp(hover, target, Math.min(1f, dt * 9f));
        if (pulse > 0f) pulse = Math.max(0f, pulse - dt * 3.8f);
        if (press > 0f) press = Math.max(0f, press - dt * 6f);
    }

    public void render(DrawContext ctx, TextRenderer tr, int accentRgb, double mouseX, double mouseY, float time) {
        // Quiet surfaces and restrained state transitions.
        int bodyAlpha = (int) (0x38 + hover * 18 + pulse * 10);
        fillSoft(ctx, x, y, w, h, (bodyAlpha << 24) | 0x00151B25);
        ctx.fill(x + 4, y + 1, x + w - 4, y + 2, 0x0EFFFFFF);

        float rail = Math.max(hover * 0.65f, pulse * 0.45f);
        if (rail > 0.04f) {
            int alpha = Math.min(150, (int) (rail * 150));
            ctx.fill(x, y + 5, x + 2, y + h - 5, (alpha << 24) | accentRgb);
        }
        if (hover > 0.05f) {
            int alpha = (int) (hover * 72);
            ctx.fill(x, y, x + w, y + 1, (alpha << 24) | accentRgb);
        }
        if (press > 0.05f) {
            ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, ((int) (press * 24) << 24));
        }

        int infoX = x + w - 19;
        int infoY = y + (h - 14) / 2;
        ctx.fill(infoX, infoY, infoX + 14, infoY + 14, 0x55202A3A);
        ctx.drawText(tr, uiText("i"), infoX + 5, infoY + 3, 0xFF9EADBF, false);

        String text = RussianLocalization.translate(label.get());
        int textY = y + (h - 8) / 2;
        if (ArrowClickFXClient.CONFIG != null && ArrowClickFXClient.CONFIG.uiBoldLabels) {
            ctx.drawText(tr, Text.literal(text).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("minecraft", "uniform"))).withBold(true)),
                    x + 12, textY, 0xFFE7ECF3, false);
        } else {
            ctx.drawText(tr, uiText(text), x + 12, textY, 0xFFD4DCE7, false);
        }

        String chip = RussianLocalization.translate(switch (kind) {
            case TOGGLE -> "toggle";
            case CYCLE -> "cycle";
            case WHEEL -> "scroll";
            case ACTION -> "run";
        });
        int chipW = tr.getWidth(uiText(chip)) + 8;
        int chipX = x + w - chipW - (keybindId != null ? 58 : 32);
        ctx.fill(chipX, y + 6, chipX + chipW, y + h - 6, 0x33202838);
        ctx.drawText(tr, uiText("§8" + chip), chipX + 4, textY, 0xFF8490A0, false);

        if (keybindId != null) {
            boolean listening = KeybindRegistry.isListening() && keybindId.equals(KeybindRegistry.listeningId);
            String badge = listening ? "···" : KeybindRegistry.label(keybindId);
            int bw = Math.max(22, tr.getWidth(uiText(badge)) + 10);
            int bx = x + w - bw - 28;
            int by = y + 4;
            int background = listening ? 0xCC9A762C : 0x66151D2A;
            ctx.fill(bx, by, bx + bw, y + h - 4, background);
            ctx.drawText(tr, uiText(badge), bx + (bw - tr.getWidth(uiText(badge))) / 2,
                    textY, listening ? 0xFFFFE3A0 : 0xFFB8C5D5, false);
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
