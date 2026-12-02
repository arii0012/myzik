package com.arrowclickfx.gui;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Focused visual laboratory for particle shape, motion, density and palette. */
public final class ParticleLabScreen extends Screen {
    private final Screen parent;
    private int selected = 0;

    public ParticleLabScreen(Screen parent) {
        super(Text.literal("ArrowClickFX — Particle Laboratory"));
        this.parent = parent;
    }

    private ModConfig cfg() { return ArrowClickFXClient.CONFIG; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xD908101A);
        int panelW = Math.min(430, width - 28);
        int left = (width - panelW) / 2;
        int top = Math.max(24, (height - 300) / 2);
        ctx.fill(left, top, left + panelW, top + 300, 0xF0142030);
        ctx.fill(left, top, left + panelW, top + 2, cfg().accentColor);
        ctx.drawText(textRenderer, "PARTICLE LABORATORY", left + 18, top + 16, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Настрой собственный визуальный характер эффектов", left + 18, top + 32, 0xFF9FB2C8, false);
        String[] names = {"Форма", "Физика", "Плотность", "Палитра"};
        String[] values = {
                cfg().particleShape == null ? "NEON_SPARKS" : cfg().particleShape.label,
                cfg().particlePhysics == null ? "BURST" : cfg().particlePhysics.label,
                cfg().particleAmount == null ? "MED" : cfg().particleAmount.label,
                cfg().particleColorMode == null ? "PRESET" : cfg().particleColorMode.label
        };
        for (int i = 0; i < names.length; i++) {
            int y = top + 66 + i * 43;
            int color = selected == i ? 0xFF24445D : 0xFF1B2A3B;
            ctx.fill(left + 14, y, left + panelW - 14, y + 34, color);
            ctx.drawText(textRenderer, names[i], left + 26, y + 5, 0xFFB8C9DC, false);
            ctx.drawText(textRenderer, values[i], left + 26, y + 18, 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, "‹   ›", left + panelW - 52, y + 11, 0xFF66D9FF, true);
        }
        ctx.fill(left + 14, top + 246, left + panelW - 14, top + 276, cfg().particlesEnabled ? 0xFF174A42 : 0xFF4A2630);
        ctx.drawCenteredTextWithShadow(textRenderer,
                cfg().particlesEnabled ? "ЭФФЕКТЫ ВКЛЮЧЕНЫ  ·  ENTER — ТЕСТ" : "ЭФФЕКТЫ ВЫКЛЮЧЕНЫ",
                width / 2, top + 256, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Клик по строке или ↑↓ выбор · ←→ изменить · ESC назад",
                width / 2, top + 286, 0xFF9FB2C8);
    }

    private void cycle(int direction) {
        ModConfig c = cfg();
        switch (selected) {
            case 0 -> c.particleShape = (c.particleShape == null ? CustomParticleEngine.Shape.NEON_SPARKS : c.particleShape).cycle(direction);
            case 1 -> c.particlePhysics = (c.particlePhysics == null ? CustomParticleEngine.Physics.BURST : c.particlePhysics).cycle(direction);
            case 2 -> c.particleAmount = (c.particleAmount == null ? CustomParticleEngine.Amount.MED : c.particleAmount).cycle(direction);
            case 3 -> c.particleColorMode = (c.particleColorMode == null ? CustomParticleEngine.ColorMode.PRESET : c.particleColorMode).cycle(direction);
        }
        c.save();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int panelW = Math.min(430, width - 28);
        int left = (width - panelW) / 2;
        int top = Math.max(24, (height - 300) / 2);
        int row = (int) ((click.y() - (top + 66)) / 43);
        if (click.button() == 0 && row >= 0 && row < 4 && click.x() >= left + 14 && click.x() <= left + panelW - 14) {
            selected = row;
            cycle(click.x() < width / 2.0 ? -1 : 1);
            return true;
        }
        if (click.button() == 0 && click.y() >= top + 246 && click.y() <= top + 276) {
            cfg().particlesEnabled = !cfg().particlesEnabled;
            cfg().save();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_UP) { selected = (selected + 3) % 4; return true; }
        if (key == GLFW.GLFW_KEY_DOWN) { selected = (selected + 1) % 4; return true; }
        if (key == GLFW.GLFW_KEY_LEFT) { cycle(-1); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT) { cycle(1); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            if (client.player != null && client.world != null && cfg().particlesEnabled) {
                CustomParticleEngine.spawnBurst(client.player.getX(), client.player.getY() + 1.0,
                        client.player.getZ(), 28, cfg().accentColor);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            cfg().save();
            net.minecraft.client.MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean shouldPause() { return false; }
}
