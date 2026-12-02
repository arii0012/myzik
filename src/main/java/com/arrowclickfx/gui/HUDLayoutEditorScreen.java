package com.arrowclickfx.gui;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Drag-and-drop placement preview for the in-game HUD. */
public final class HUDLayoutEditorScreen extends Screen {
    private final Screen parent;
    private boolean dragging;
    private double dragX;
    private double dragY;

    public HUDLayoutEditorScreen(Screen parent) {
        super(Text.literal("ArrowClickFX — HUD Layout"));
        this.parent = parent;
    }

    private ModConfig config() {
        return ArrowClickFXClient.CONFIG;
    }

    private int previewWidth() {
        ModConfig c = config();
        int result = Math.max(150, textRenderer.getWidth("FPS 144 | Рой 12 | Задачи 4") + 28);
        if (c.hudWidgetRadar && c.threatWarningsEnabled) {
            result = Math.max(result, textRenderer.getWidth("РАДАР: ближайшая угроза 18.0 м") + 24);
        }
        if (c.showPreset) result = Math.max(result, textRenderer.getWidth("Тема: " + c.getPresetDisplayName()) + 24);
        return Math.min(Math.max(150, width - 32), result);
    }

    private int previewHeight() {
        int lines = 1;
        ModConfig c = config();
        if (c.showPreset) lines++;
        if (c.showCps && c.hudWidgetCps) lines++;
        if (c.showPointsCount) lines++;
        if (c.showPerformanceStats && c.hudWidgetFps) lines++;
        if (c.hudWidgetCombo) lines++;
        if (c.hudWidgetSwarm && c.swarmEnabled) lines++;
        if (c.hudWidgetRadar && c.threatWarningsEnabled) lines++;
        return 16 + lines * 12;
    }

    private void clampPosition() {
        ModConfig c = config();
        c.hudX = MathHelper.clamp(c.hudX, 0, Math.max(0, (int) (width / c.hudScale) - previewWidth()));
        c.hudY = MathHelper.clamp(c.hudY, 0, Math.max(0, (int) (height / c.hudScale) - previewHeight()));
    }

    @Override
    protected void init() {
        clampPosition();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xB9000000);
        ctx.fill(20, 20, width - 20, 66, 0xEE101722);
        ctx.drawText(textRenderer, "Редактор HUD", 34, 31, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Перетаскивай · +/- или колесо — размер · R — центр · Enter — сохранить", 34, 48, 0xFF9EADBF, false);

        ModConfig c = config();
        clampPosition();
        int x = c.hudX;
        int y = c.hudY;
        int w = previewWidth();
        int h = previewHeight();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(c.hudScale, c.hudScale);
        if (c.hudCardBackground) {
            int alpha = Math.round(c.hudCardOpacity * 255.0f) << 24;
            ctx.fill(x - 6, y - 6, x + w + 6, y + h + 6, 0x553AA9FF);
            ctx.fill(x - 3, y - 3, x + w + 3, y + h + 3, alpha | 0x00101828);
            if (c.hudCardAccentRail) ctx.fill(x - 3, y - 3, x, y + h + 3, c.accentColor);
        } else {
            ctx.fill(x - 5, y - 5, x + w + 5, y + h + 5, 0x553AA9FF);
            ctx.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xDD0D1724);
            ctx.fill(x - 2, y - 2, x + w + 2, y, c.accentColor);
        }
        int lineY = y + 7;
        if (c.showPreset) {
            ctx.drawText(textRenderer, "Тема: " + c.getPresetDisplayName(), x + 7, lineY, 0xFFEAF1FF, true);
            lineY += 12;
        }
        if (c.showCps && c.hudWidgetCps) {
            ctx.drawText(textRenderer, "КЛИК/С: 4.2", x + 7, lineY, 0xFFEAF1FF, true);
            lineY += 12;
        }
        if (c.showPointsCount) {
            ctx.drawText(textRenderer, "Точки: 4 | Авто: ВКЛ", x + 7, lineY, 0xFFEAF1FF, true);
            lineY += 12;
        }
        if (c.showPerformanceStats && c.hudWidgetFps) {
            ctx.drawText(textRenderer, "FPS 144", x + 7, lineY, 0xFF75D9FF, true);
            lineY += 12;
        }
        if (c.hudWidgetCombo) {
            ctx.drawText(textRenderer, "КОМБО x12", x + 7, lineY, 0xFFFFC46B, true);
            lineY += 12;
        }
        if (c.hudWidgetSwarm && c.swarmEnabled) {
            ctx.drawText(textRenderer, "РОЙ: 12 активных", x + 7, lineY, 0xFF8CFFB0, true);
            lineY += 12;
        }
        if (c.hudWidgetRadar && c.threatWarningsEnabled) {
            ctx.drawText(textRenderer, "РАДАР: готов к сканированию", x + 7, lineY, 0xFFFF879A, true);
        }
        ctx.getMatrices().popMatrix();
        String footer = "X: " + c.hudX + "   Y: " + c.hudY + "   •   Масштаб: " + Math.round(c.hudScale * 100) + "%   •   " +
                (dragging ? "Перемещение..." : "Зажми ЛКМ на карточке и перетащи");
        int fw = textRenderer.getWidth(footer);
        ctx.drawText(textRenderer, footer, Math.max(20, (width - fw) / 2), height - 34, 0xFFD4DCE8, false);
        ctx.drawText(textRenderer, "ESC — назад", 24, height - 18, 0xFF8F9BAD, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int x = config().hudX;
            int y = config().hudY;
            double scale = config().hudScale;
            double logicalX = click.x() / scale;
            double logicalY = click.y() / scale;
            if (logicalX >= x - 6 && logicalX <= x + previewWidth() + 6
                    && logicalY >= y - 6 && logicalY <= y + previewHeight() + 6) {
                dragging = true;
                dragX = logicalX - x;
                dragY = logicalY - y;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (dragging && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            config().hudX = (int) (click.x() / config().hudScale - dragX);
            config().hudY = (int) (click.y() / config().hudScale - dragY);
            clampPosition();
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = false;
            config().save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= config().hudX * config().hudScale - 12
                && mouseX <= (config().hudX + previewWidth()) * config().hudScale + 12
                && mouseY >= config().hudY * config().hudScale - 12
                && mouseY <= (config().hudY + previewHeight()) * config().hudScale + 12) {
            config().hudScale = Math.max(0.65f, Math.min(1.60f, config().hudScale + (verticalAmount > 0 ? 0.05f : -0.05f)));
            clampPosition();
            config().save();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) {
            config().hudScale = Math.max(0.65f, config().hudScale - 0.05f);
            clampPosition();
            config().save();
            return true;
        }
        if (key == GLFW.GLFW_KEY_EQUAL || key == GLFW.GLFW_KEY_KP_ADD) {
            config().hudScale = Math.min(1.60f, config().hudScale + 0.05f);
            clampPosition();
            config().save();
            return true;
        }
        if (key == GLFW.GLFW_KEY_R) {
            config().hudX = Math.max(8, (width - previewWidth()) / 2);
            config().hudY = Math.max(8, (height - previewHeight()) / 2);
            config().save();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            config().save();
            client.setScreen(parent);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            config().save();
            client.setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
