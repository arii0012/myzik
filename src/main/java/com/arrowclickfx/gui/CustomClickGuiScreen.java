package com.arrowclickfx.gui;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import com.arrowclickfx.render.CursorRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Lightweight custom ClickGUI.
 * Opened by Right Shift. No external UI libraries.
 * Uses only DrawContext + standard widgets for maximum compatibility.
 */
public class CustomClickGuiScreen extends Screen {

    private enum Tab { VISUALS, AUTOMATION, PERFORMANCE, THEME }
    private Tab currentTab = Tab.VISUALS;

    private float openAnim = 0f;
    private long openTime;

    // Simple draggable panel position
    private int panelX = -1;
    private int panelY = -1;
    private final int panelW = 320;
    private final int panelH = 280;

    public CustomClickGuiScreen() {
        super(Text.literal("ArrowClickFX"));
        openTime = System.currentTimeMillis();
    }

    @Override
    protected void init() {
        if (panelX < 0) {
            panelX = (width - panelW) / 2;
            panelY = (height - panelH) / 2;
        }

        int bx = panelX + 12;
        int by = panelY + panelH - 36;

        // Bottom action buttons
        addDrawableChild(ButtonWidget.builder(Text.literal("Save & Close"), b -> {
            ArrowClickFXClient.CONFIG.save();
            close();
        }).dimensions(bx, by, 90, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Next Preset"), b -> {
            ArrowClickFXClient.CONFIG.nextPreset();
        }).dimensions(bx + 96, by, 90, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Clear FX"), b -> {
            CursorRenderer.clearAll();
        }).dimensions(bx + 192, by, 90, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Soft dark backdrop
        ctx.fill(0, 0, width, height, 0x88000000);

        // Open animation
        long elapsed = System.currentTimeMillis() - openTime;
        openAnim = Math.min(1f, elapsed / 180f);
        float ease = 1f - (1f - openAnim) * (1f - openAnim);

        int x = panelX;
        int y = panelY + (int) ((1f - ease) * 30);
        int alpha = (int) (ease * 255);

        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int accent = cfg.accentColor;

        // Main panel background (glass-like dark)
        drawRoundedRect(ctx, x, y, panelW, panelH, 0xDD12121A);

        // Accent top bar
        ctx.fill(x, y, x + panelW, y + 3, accent);

        // Title
        ctx.drawText(textRenderer, "§lArrowClickFX", x + 12, y + 12, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "v1.3 • " + cfg.getPresetDisplayName(), x + 12, y + 24, 0xFFAAAAAA, false);

        // Tabs
        int tabY = y + 42;
        drawTab(ctx, x + 12, tabY, "Visuals", currentTab == Tab.VISUALS, mouseX, mouseY);
        drawTab(ctx, x + 80, tabY, "Auto", currentTab == Tab.AUTOMATION, mouseX, mouseY);
        drawTab(ctx, x + 140, tabY, "Perf", currentTab == Tab.PERFORMANCE, mouseX, mouseY);
        drawTab(ctx, x + 200, tabY, "Theme", currentTab == Tab.THEME, mouseX, mouseY);

        // Content
        int contentY = tabY + 22;
        switch (currentTab) {
            case VISUALS -> renderVisualsTab(ctx, x, contentY, cfg);
            case AUTOMATION -> renderAutoTab(ctx, x, contentY, cfg);
            case PERFORMANCE -> renderPerfTab(ctx, x, contentY, cfg);
            case THEME -> renderThemeTab(ctx, x, contentY, cfg);
        }

        // Live preview zone (right side)
        int px = x + panelW - 110;
        int py = y + 70;
        ctx.fill(px, py, px + 90, py + 90, 0xFF0A0A12);
        ctx.drawBorder(px, py, 90, 90, accent & 0x00FFFFFF | 0xAA000000);
        ctx.drawText(textRenderer, "Preview", px + 22, py + 38, 0xFF666666, false);
        ctx.drawText(textRenderer, "Click me", px + 20, py + 50, 0xFF444444, false);

        // Status line
        String status = String.format("CPS: %.1f  Combo: %d  Points: %d",
                ComboSystem.getCps(), ComboSystem.getCombo(),
                com.arrowclickfx.action.ActionManager.getPoints().size());
        ctx.drawText(textRenderer, status, x + 12, y + panelH - 52, 0xFF88CCFF, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderVisualsTab(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = toggleLine(ctx, x + 12, ly, "Enabled", cfg.enabled);
        ly = toggleLine(ctx, x + 12, ly, "Show Visuals", cfg.showVisuals);
        ly = toggleLine(ctx, x + 12, ly, "Glow", cfg.enableGlow);
        ly = toggleLine(ctx, x + 12, ly, "Ripple", cfg.enableRipple);
        ly = toggleLine(ctx, x + 12, ly, "Trail", cfg.enableTrail);
        ly = toggleLine(ctx, x + 12, ly, "Ghost Echo", cfg.enableGhostEcho);
        ly = toggleLine(ctx, x + 12, ly, "Combo System", cfg.enableCombo);
        ly = toggleLine(ctx, x + 12, ly, "Cinematic Mode", cfg.cinematicMode);
    }

    private void renderAutoTab(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = toggleLine(ctx, x + 12, ly, "Automation", cfg.enableAutomation);
        ly = toggleLine(ctx, x + 12, ly, "Only Singleplayer", cfg.onlySingleplayer);
        ly = toggleLine(ctx, x + 12, ly, "Attack Mobs", cfg.canAttack);
        ly = toggleLine(ctx, x + 12, ly, "Break Blocks", cfg.canBreakBlocks);
        ly = toggleLine(ctx, x + 12, ly, "Place Blocks", cfg.canPlaceBlocks);
        ly = toggleLine(ctx, x + 12, ly, "Prefer Hostile", cfg.preferHostile);
        ctx.drawText(textRenderer, "Radius: " + String.format("%.1f", cfg.actionRadius), x + 12, ly, 0xFFCCCCCC, false);
        ly += 14;
        ctx.drawText(textRenderer, "Delay: " + cfg.actionDelayMs + "ms", x + 12, ly, 0xFFCCCCCC, false);
    }

    private void renderPerfTab(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = toggleLine(ctx, x + 12, ly, "Low-FPS Reduce", cfg.reduceParticlesWhenLowFps);
        ly = toggleLine(ctx, x + 12, ly, "Frustum Culling", cfg.enableFrustumCulling);
        ctx.drawText(textRenderer, "Max Arrows: " + cfg.maxArrows, x + 12, ly, 0xFFCCCCCC, false);
        ly += 14;
        ctx.drawText(textRenderer, "Low FPS Threshold: " + cfg.lowFpsThreshold, x + 12, ly, 0xFFCCCCCC, false);
        ly += 14;
        ctx.drawText(textRenderer, "Arrow Lifetime: " + String.format("%.2f", cfg.arrowLifetime) + "s", x + 12, ly, 0xFFCCCCCC, false);
    }

    private void renderThemeTab(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ctx.drawText(textRenderer, "Accent Color", x + 12, ly, 0xFFCCCCCC, false);
        ly += 14;
        // Simple color presets
        int[] colors = {0xFF00E5FF, 0xFFFF3366, 0xFF66FF99, 0xFFFFCC00, 0xFFCC66FF, 0xFFFFFFFF};
        for (int i = 0; i < colors.length; i++) {
            int cx = x + 12 + i * 28;
            ctx.fill(cx, ly, cx + 22, ly + 14, colors[i]);
            if (cfg.accentColor == colors[i]) {
                ctx.drawBorder(cx - 1, ly - 1, 24, 16, 0xFFFFFFFF);
            }
        }
        ly += 24;
        ly = toggleLine(ctx, x + 12, ly, "Show HUD", cfg.showHud);
        ly = toggleLine(ctx, x + 12, ly, "Show CPS", cfg.showCps);
        ly = toggleLine(ctx, x + 12, ly, "Sounds", cfg.enableSounds);
    }

    private int toggleLine(DrawContext ctx, int x, int y, String label, boolean value) {
        String mark = value ? "§a[ON] " : "§c[OFF]";
        ctx.drawText(textRenderer, mark + "§f" + label, x, y, 0xFFFFFFFF, false);
        return y + 14;
    }

    private void drawTab(DrawContext ctx, int x, int y, String name, boolean active, int mx, int my) {
        int color = active ? ArrowClickFXClient.CONFIG.accentColor : 0xFF666666;
        ctx.drawText(textRenderer, name, x, y, color, active);
        if (active) {
            ctx.fill(x, y + 10, x + textRenderer.getWidth(name), y + 12, color);
        }
    }

    private void drawRoundedRect(DrawContext ctx, int x, int y, int w, int h, int color) {
        // Simple approximation (Minecraft DrawContext has no native rounded rect)
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int x = panelX;
        int y = panelY;

        // Tab clicks
        int tabY = y + 42;
        if (mouseY >= tabY && mouseY <= tabY + 12) {
            if (mouseX >= x + 12 && mouseX < x + 75) currentTab = Tab.VISUALS;
            else if (mouseX >= x + 80 && mouseX < x + 135) currentTab = Tab.AUTOMATION;
            else if (mouseX >= x + 140 && mouseX < x + 195) currentTab = Tab.PERFORMANCE;
            else if (mouseX >= x + 200 && mouseX < x + 260) currentTab = Tab.THEME;
            return true;
        }

        // Toggle clicks (simple hit detection)
        int contentY = tabY + 22;
        int ly = contentY;
        if (currentTab == Tab.VISUALS) {
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enabled = !cfg.enabled; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.showVisuals = !cfg.showVisuals; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableGlow = !cfg.enableGlow; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableRipple = !cfg.enableRipple; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableTrail = !cfg.enableTrail; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableGhostEcho = !cfg.enableGhostEcho; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableCombo = !cfg.enableCombo; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.cinematicMode = !cfg.cinematicMode; return true; }
        } else if (currentTab == Tab.AUTOMATION) {
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableAutomation = !cfg.enableAutomation; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.onlySingleplayer = !cfg.onlySingleplayer; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.canAttack = !cfg.canAttack; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.canBreakBlocks = !cfg.canBreakBlocks; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.canPlaceBlocks = !cfg.canPlaceBlocks; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.preferHostile = !cfg.preferHostile; return true; }
        } else if (currentTab == Tab.PERFORMANCE) {
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.reduceParticlesWhenLowFps = !cfg.reduceParticlesWhenLowFps; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableFrustumCulling = !cfg.enableFrustumCulling; return true; }
        } else if (currentTab == Tab.THEME) {
            // Color preset clicks
            int[] colors = {0xFF00E5FF, 0xFFFF3366, 0xFF66FF99, 0xFFFFCC00, 0xFFCC66FF, 0xFFFFFFFF};
            int cy = contentY + 14;
            for (int i = 0; i < colors.length; i++) {
                int cx = x + 12 + i * 28;
                if (mouseX >= cx && mouseX <= cx + 22 && mouseY >= cy && mouseY <= cy + 14) {
                    cfg.accentColor = colors[i];
                    return true;
                }
            }
            ly = contentY + 38;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.showHud = !cfg.showHud; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.showCps = !cfg.showCps; return true; } ly += 14;
            if (hitToggle(mouseX, mouseY, x + 12, ly)) { cfg.enableSounds = !cfg.enableSounds; return true; }
        }

        // Preview zone click → spawn test arrows
        int px = x + panelW - 110;
        int py = y + 70;
        if (mouseX >= px && mouseX <= px + 90 && mouseY >= py && mouseY <= py + 90) {
            CursorRenderer.addClick(mouseX, mouseY, cfg.leftClickColor, true);
            ComboSystem.onClick();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean hitToggle(double mx, double my, int x, int y) {
        return mx >= x && mx <= x + 160 && my >= y && my <= y + 12;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
