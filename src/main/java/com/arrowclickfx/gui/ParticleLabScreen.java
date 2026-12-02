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

    private static <T extends Enum<T>> T step(T value, int direction) {\n        T[] all = value.getDeclaringClass().getEnumConstants();\n        return all[(value.ordinal() + (direction > 0 ? 1 : all.length - 1)) % all.length];\n    }\n\n    private void cycle(int direction) {
        ModConfig c = cfg();
        c.particleShape = step(c.particleShape == null ? CustomParticleEngine.Shape.NEON_SPARKS : c.particleShape, direction);
        if (selected == 1) c.particlePhysics = step(c.particlePhysics == null ? CustomParticleEngine.Physics.BURST : c.particlePhysics, direction);
        if (selected == 2) c.particleAmount = step(c.particleAmount == null ? CustomParticleEngine.Amount.MED : c.particleAmount, direction);
        if (selected == 3) c.particleColorMode = step(c.particleColorMode == null ? CustomParticleEngine.ColorMode.PRESET : c.particleColorMode, direction);
        if (selected == 0) c.particlePhysics = c.particlePhysics;
        c.save();
    }

