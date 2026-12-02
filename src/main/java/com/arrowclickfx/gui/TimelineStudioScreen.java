package com.arrowclickfx.gui;

import com.arrowclickfx.timeline.EffectTimeline;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Compact visual timeline editor for cosmetic particle cues. */
public final class TimelineStudioScreen extends Screen {
    private final Screen parent;
    private int selected = 0;
    private int dragging = -1;
    private int dropIndex = -1;

    public TimelineStudioScreen(Screen parent) {
        super(Text.literal("ArrowClickFX — Timeline Studio"));
        this.parent = parent;
    }

    private int cardWidth() {
        return Math.max(28, Math.min(104, (width - 96) / 8 - 8));
    }

    private int actionWidth() {
        return Math.max(54, Math.min(110, (width - 98) / 6));
    }

    private int actionX(int index) {
        int gap = 8;
        int total = actionWidth() * 6 + gap * 5;
        return (width - total) / 2 + index * (actionWidth() + gap);
    }

    private int cardX(int index) {
        return 32 + index * (cardWidth() + 8);
    }

    private int cardY() {
        return Math.max(150, height / 2 - 25);
    }

    private int indexAt(double x, double y) {
        if (y < cardY() - 8 || y > cardY() + 80) return -1;
        for (int i = 0; i < EffectTimeline.cueCount(); i++) {
            int left = cardX(i);
            if (x >= left && x <= left + cardWidth()) return i;
        }
        return -1;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xE909101A);
        ctx.fill(18, 18, width - 18, 70, 0xFF121D2B);
        ctx.drawText(textRenderer, "TIMELINE STUDIO", 34, 30, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Собирай последовательности визуальных всплесков", 34, 47, 0xFF91A4BA, false);

        drawAction(ctx, actionX(0), 88, actionWidth(), "＋", 0xFF173C35);
        drawAction(ctx, actionX(1), 88, actionWidth(), EffectTimeline.isPlaying() ? "Ⅱ" : "▶", 0xFF19334B);
        drawAction(ctx, actionX(2), 88, actionWidth(), "Очистить", 0xFF49232A);
        drawAction(ctx, actionX(3), 88, actionWidth(), "Удалить", 0xFF3A293B);\n        drawAction(ctx, actionX(4), 88, actionWidth(), "Экспорт", 0xFF263B4D);\n        drawAction(ctx, actionX(5), 88, actionWidth(), "Импорт", 0xFF263B4D);

        int count = EffectTimeline.cueCount();
        int y = cardY();
        ctx.fill(30, y + 34, width - 30, y + 37, 0xFF27384A);
        for (int i = 0; i < count; i++) {
            int x = cardX(i);
            int w = cardWidth();
            boolean active = i == selected;
            boolean isDragged = i == dragging;
            int color = EffectTimeline.cueColorAt(i);
            ctx.fill(x - 2, y - 2, x + w + 2, y + 78, active ? 0xFF527FA8 : 0xFF263447);
            ctx.fill(x, y, x + w, y + 74, isDragged ? 0xFF33465A : 0xFF111C29);
            ctx.fill(x, y, x + w, y + 5, color);
            ctx.drawText(textRenderer, "CUE " + (i + 1), x + 7, y + 13, 0xFFEAF2FF, true);
            ctx.drawText(textRenderer, "Задержка", x + 7, y + 31, 0xFF9AABC0, false);
            ctx.drawText(textRenderer, EffectTimeline.cueDelayAt(i) + " тиков", x + 7, y + 43, 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, "Сила " + EffectTimeline.cueAmountAt(i), x + 7, y + 58, 0xFF79D8FF, false);
            ctx.drawText(textRenderer, "Цвет: C", x + 7, y + 68, 0xFF9BAAC0, false);
        }
        if (dragging >= 0) {
            String hint = "Перемести событие на новую позицию";
            ctx.drawText(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, y + 98, 0xFF9BC8FF, false);
        } else if (count == 0) {
            ctx.drawText(textRenderer, "Шкала пустая — нажми «Добавить», чтобы создать первое событие",
                    32, y + 12, 0xFFB4C0D0, false);
        }
        if (count > 0) {
            String selectedInfo = "Выбрано: " + (selected + 1) + "/" + count
                    + "   •   задержка: " + EffectTimeline.cueDelayAt(selected)
                    + "   •   интенсивность: " + EffectTimeline.cueAmountAt(selected);
            ctx.drawText(textRenderer, selectedInfo, 32, height - 52, 0xFFDCE7F5, false);
        }
        ctx.drawText(textRenderer, "←/→ порядок   ↑/↓ задержка   +/- интенсивность   C цвет   A добавить   SPACE запуск   DEL удалить   ESC назад",
                32, height - 30, 0xFF8293A8, false);
    }

    private void drawAction(DrawContext ctx, int x, int y, int w, String label, int color) {
        ctx.fill(x, y, x + w, y + 28, color);
        int tw = textRenderer.getWidth(label);
        ctx.drawText(textRenderer, label, x + (w - tw) / 2, y + 10, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (my >= 88 && my <= 116) {
                if (mx >= actionX(0) && mx <= actionX(0) + actionWidth()) {
                    EffectTimeline.addCue();
                    selected = Math.max(0, EffectTimeline.cueCount() - 1);
                    return true;
                }
                if (mx >= actionX(1) && mx <= actionX(1) + actionWidth()) {
                    EffectTimeline.play();
                    return true;
                }
                if (mx >= actionX(2) && mx <= actionX(2) + actionWidth()) {
                    EffectTimeline.clear();
                    selected = 0;
                    return true;
                }
                if (mx >= actionX(3) && mx <= actionX(3) + actionWidth() && EffectTimeline.cueCount() > 0) {
                    EffectTimeline.removeCue(selected);
                    selected = Math.max(0, Math.min(selected, EffectTimeline.cueCount() - 1));
                    return true;
                }
                if (mx >= actionX(4) && mx <= actionX(4) + actionWidth()) {
                    EffectTimeline.exportShareable();
                    return true;
                }
                if (mx >= actionX(5) && mx <= actionX(5) + actionWidth()) {
                    EffectTimeline.importShareable();
                    selected = Math.max(0, Math.min(selected, EffectTimeline.cueCount() - 1));
                    return true;
                }
            }
            int hit = indexAt(mx, my);
            if (hit >= 0) {
                selected = hit;
                dragging = hit;
                dropIndex = hit;
                return true;
            }
        }
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            int hit = indexAt(mx, my);
            if (hit >= 0) {
                selected = hit;
                EffectTimeline.adjustCueAmount(selected, 2);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (dragging >= 0 && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int hit = indexAt(click.x(), click.y());
            if (hit >= 0) dropIndex = hit;
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging >= 0 && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (dropIndex >= 0) {
                EffectTimeline.moveCue(dragging, dropIndex);
                selected = dropIndex;
            }
            dragging = -1;
            dropIndex = -1;
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (EffectTimeline.cueCount() > 0 && indexAt(mouseX, mouseY) >= 0) {
            selected = indexAt(mouseX, mouseY);
            EffectTimeline.adjustCueDelay(selected, verticalAmount > 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        int count = EffectTimeline.cueCount();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            client.setScreen(parent);
            return true;
        }
        if (key == GLFW.GLFW_KEY_A) {
            EffectTimeline.addCue();
            selected = Math.max(0, EffectTimeline.cueCount() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE) {
            EffectTimeline.play();
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE && count > 0) {
            EffectTimeline.removeCue(selected);
            selected = Math.max(0, Math.min(selected, EffectTimeline.cueCount() - 1));
            return true;
        }
        if (count > 0) {
            if (key == GLFW.GLFW_KEY_LEFT) selected = Math.max(0, selected - 1);
            else if (key == GLFW.GLFW_KEY_RIGHT) selected = Math.min(count - 1, selected + 1);
            else if (key == GLFW.GLFW_KEY_UP) EffectTimeline.adjustCueDelay(selected, 1);
            else if (key == GLFW.GLFW_KEY_DOWN) EffectTimeline.adjustCueDelay(selected, -1);
            else if (key == GLFW.GLFW_KEY_EQUAL || key == GLFW.GLFW_KEY_KP_ADD) EffectTimeline.adjustCueAmount(selected, 2);
            else if (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) EffectTimeline.adjustCueAmount(selected, -2);
            else if (key == GLFW.GLFW_KEY_C) EffectTimeline.cycleCueColor(selected);
            else return super.keyPressed(input);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
