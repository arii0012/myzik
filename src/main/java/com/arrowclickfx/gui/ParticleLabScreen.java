package com.arrowclickfx.gui;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Polished editor for the client's bounded decorative particle system. */
public final class ParticleLabScreen extends Screen {
    private static final int PANEL_W = 452;
    private static final int PANEL_H = 326;
    private final Screen parent;
    private int selected;
    private long openedAt;

    public ParticleLabScreen(Screen parent) {
        super(Text.literal("ArrowClickFX — Particle Laboratory"));
        this.parent = parent;
    }

    private ModConfig cfg() { return ArrowClickFXClient.CONFIG; }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xC908101A);
        int w = Math.min(PANEL_W, width - 24);
        int h = Math.min(PANEL_H, height - 24);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        int accent = cfg().accentColor | 0xFF000000;

        ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF40536A);
        ctx.fill(x, y, x + w, y + h, 0xF0121D2B);
        ctx.fill(x, y, x + w, y + 3, accent);
        ctx.fill(x + 1, y + 4, x + w - 1, y + 57, 0xFF172638);

        ctx.drawText(textRenderer, "PARTICLE LAB", x + 20, y + 15, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Визуальная мастерская эффектов", x + 20, y + 31, 0xFF9FB2C8, false);
        ctx.drawText(textRenderer, "MYZIK  /  VISUAL ENGINE", x + w - 154, y + 19, accent, true);

        String[] names = {"Форма частиц", "Физика движения", "Плотность эффекта", "Цветовая палитра"};
        String[] values = {
            cfg().particleShape == null ? "NEON_SPARKS" : cfg().particleShape.label,
            cfg().particlePhysics == null ? "BURST" : cfg().particlePhysics.label,
            cfg().particleAmount == null ? "MED" : cfg().particleAmount.label,
            cfg().particleColorMode == null ? "PRESET" : cfg().particleColorMode.label
        };
        String[] hints = {"Геометрия и силуэт", "Характер траектории", "Количество одновременно активных частиц", "Источник оттенков"};
        for (int i = 0; i < 4; i++) {
            int rowY = y + 72 + i * 48;
            boolean active = selected == i;
            boolean hover = mouseX >= x + 14 && mouseX <= x + w - 14 && mouseY >= rowY && mouseY <= rowY + 40;
            int fill = active ? 0xFF263F57 : (hover ? 0xFF202F42 : 0xFF1A2939);
            ctx.fill(x + 14, rowY, x + w - 14, rowY + 40, fill);
            ctx.fill(x + 14, rowY, x + 17, rowY + 40, active ? accent : 0xFF34465A);
            ctx.drawText(textRenderer, names[i], x + 27, rowY + 6, 0xFFEAF2FA, true);
            ctx.drawText(textRenderer, hints[i], x + 27, rowY + 22, 0xFF8FA5BC, false);
            ctx.drawText(textRenderer, values[i], x + w - 126, rowY + 13, active ? 0xFFFFFFFF : 0xFFB8CBE0, true);
            ctx.drawText(textRenderer, "‹  ›", x + w - 53, rowY + 13, accent, true);
        }

        int toggleY = y + h - 67;
        ctx.fill(x + 14, toggleY, x + w - 14, toggleY + 30, cfg().particlesEnabled ? 0xFF17483F : 0xFF482832);
        ctx.drawCenteredTextWithShadow(textRenderer,
            cfg().particlesEnabled ? "ЭФФЕКТЫ АКТИВНЫ  ·  ENTER — ТЕСТ" : "ЭФФЕКТЫ ОТКЛЮЧЕНЫ  ·  НАЖМИ ДЛЯ ВКЛЮЧЕНИЯ",
            width / 2, toggleY + 10, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "↑↓ выбор     ←→ настройка     ESC назад",
            width / 2, y + h - 25, 0xFF9FB2C8);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private static <T extends Enum<T>> T step(T value, int direction) {
        T[] all = value.getDeclaringClass().getEnumConstants();
        int next = (value.ordinal() + (direction >= 0 ? 1 : all.length - 1)) % all.length;
        return all[next];
    }

    private void cycle(int direction) {
        ModConfig c = cfg();
        switch (selected) {
            case 0 -> c.particleShape = step(c.particleShape == null ? CustomParticleEngine.Shape.NEON_SPARKS : c.particleShape, direction);
            case 1 -> c.particlePhysics = step(c.particlePhysics == null ? CustomParticleEngine.Physics.BURST : c.particlePhysics, direction);
            case 2 -> c.particleAmount = step(c.particleAmount == null ? CustomParticleEngine.Amount.MED : c.particleAmount, direction);
            case 3 -> c.particleColorMode = step(c.particleColorMode == null ? CustomParticleEngine.ColorMode.PRESET : c.particleColorMode, direction);
        }
        c.save();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int w = Math.min(PANEL_W, width - 24);
        int h = Math.min(PANEL_H, height - 24);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        int row = (int) ((click.y() - (y + 72)) / 48);
        if (click.button() == 0 && row >= 0 && row < 4
                && click.x() >= x + 14 && click.x() <= x + w - 14
                && click.y() <= y + 72 + 4 * 48) {
            selected = row;
            cycle(click.x() < x + w * 0.62 ? -1 : 1);
            return true;
        }
        int toggleY = y + h - 67;
        if (click.button() == 0 && click.y() >= toggleY && click.y() <= toggleY + 30) {
            cfg().particlesEnabled = !cfg().particlesEnabled;
            cfg().save();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_UP) { selected = (selected + 3) % 4; return true; }
        if (key == GLFW.GLFW_KEY_DOWN) { selected = (selected + 1) % 4; return true; }
        if (key == GLFW.GLFW_KEY_LEFT) { cycle(-1); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT) { cycle(1); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && client.world != null && cfg().particlesEnabled) {
                CustomParticleEngine.spawnBurst(client.player.getX(), client.player.getY() + 1.0,
                    client.player.getZ(), 28, cfg().accentColor);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            cfg().save();
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        cfg().save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
