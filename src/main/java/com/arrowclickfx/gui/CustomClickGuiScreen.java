package com.arrowclickfx.gui;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.RemoteWorkerController;
import com.arrowclickfx.swarm.SwarmAggressionLevel;
import com.arrowclickfx.swarm.SwarmBehaviorType;
import com.arrowclickfx.swarm.SwarmDifficultyMode;
import com.arrowclickfx.combat.HostileMobScanner;
import com.arrowclickfx.combat.CombatStyleTracker;
import com.arrowclickfx.combat.SmartKillEngine;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CustomClickGuiScreen extends Screen {

    private enum Tab { VISUALS, AUTOMATION, SWARM, COMBAT, PERFORMANCE, THEME }
    private Tab currentTab = Tab.VISUALS;

    private float openAnim = 0f;
    private long openTime;
    private int panelX = -1, panelY = -1;
    private final int panelW = 360;
    private final int panelH = 310;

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
        int by = panelY + panelH - 34;

        addDrawableChild(ButtonWidget.builder(Text.literal("Save & Close"), b -> {
            ArrowClickFXClient.CONFIG.save();
            close();
        }).dimensions(bx, by, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Next Preset"), b -> {
            ArrowClickFXClient.CONFIG.nextPreset();
        }).dimensions(bx + 108, by, 90, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Clear FX"), b -> {
            CursorRenderer.clearAll();
        }).dimensions(bx + 206, by, 90, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x88000000);

        long elapsed = System.currentTimeMillis() - openTime;
        openAnim = Math.min(1f, elapsed / 180f);
        float ease = 1f - (1f - openAnim) * (1f - openAnim);

        int x = panelX;
        int y = panelY + (int) ((1f - ease) * 24);
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int accent = cfg.accentColor;

        // Panel
        ctx.fill(x + 2, y, x + panelW - 2, y + panelH, 0xDD12121A);
        ctx.fill(x, y + 2, x + panelW, y + panelH - 2, 0xDD12121A);
        ctx.fill(x, y, x + panelW, y + 3, accent);

        ctx.drawText(textRenderer, "§lArrowClickFX", x + 12, y + 10, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "v1.5 Combat", x + 12, y + 22, 0xFF888888, false);

        // Tabs
        int tabY = y + 38;
        drawTab(ctx, x + 8, tabY, "Visuals", currentTab == Tab.VISUALS);
        drawTab(ctx, x + 60, tabY, "Auto", currentTab == Tab.AUTOMATION);
        drawTab(ctx, x + 100, tabY, "Swarm", currentTab == Tab.SWARM);
        drawTab(ctx, x + 148, tabY, "Combat", currentTab == Tab.COMBAT);
        drawTab(ctx, x + 205, tabY, "Perf", currentTab == Tab.PERFORMANCE);
        drawTab(ctx, x + 245, tabY, "Theme", currentTab == Tab.THEME);

        int contentY = tabY + 20;
        switch (currentTab) {
            case VISUALS -> renderVisuals(ctx, x, contentY, cfg);
            case AUTOMATION -> renderAuto(ctx, x, contentY, cfg);
            case SWARM -> renderSwarm(ctx, x, contentY, cfg);
            case COMBAT -> renderCombat(ctx, x, contentY, cfg);
            case PERFORMANCE -> renderPerf(ctx, x, contentY, cfg);
            case THEME -> renderTheme(ctx, x, contentY, cfg);
        }

        // Status
        String status = String.format("CPS:%.1f  Combo:%d  Swarm:%d  STA:%.0f%%",
                ComboSystem.getCps(), ComboSystem.getCombo(),
                CursorSwarmManager.getAlive(), CursorSwarmManager.getStamina() * 100);
        ctx.drawText(textRenderer, status, x + 12, y + panelH - 50, 0xFF88CCFF, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderVisuals(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = line(ctx, x, ly, "Enabled", cfg.enabled);
        ly = line(ctx, x, ly, "Show Visuals", cfg.showVisuals);
        ly = line(ctx, x, ly, "Glow", cfg.enableGlow);
        ly = line(ctx, x, ly, "Ripple", cfg.enableRipple);
        ly = line(ctx, x, ly, "Trail", cfg.enableTrail);
        ly = line(ctx, x, ly, "Ghost Echo", cfg.enableGhostEcho);
        ly = line(ctx, x, ly, "Combo", cfg.enableCombo);
        ly = line(ctx, x, ly, "Cinematic", cfg.cinematicMode);
    }

    private void renderAuto(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = line(ctx, x, ly, "Automation", cfg.enableAutomation);
        ly = line(ctx, x, ly, "Only Singleplayer", cfg.onlySingleplayer);
        ly = line(ctx, x, ly, "Attack", cfg.canAttack);
        ly = line(ctx, x, ly, "Break Blocks", cfg.canBreakBlocks);
        ly = line(ctx, x, ly, "Place Blocks", cfg.canPlaceBlocks);
        ly = line(ctx, x, ly, "Prefer Hostile", cfg.preferHostile);
        ctx.drawText(textRenderer, "Radius: " + String.format("%.1f", cfg.actionRadius), x + 12, ly, 0xFFCCCCCC, false);
    }

    private void renderSwarm(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = line(ctx, x, ly, "Swarm Enabled", cfg.swarmEnabled);
        ly = line(ctx, x, ly, "PvP Assist", cfg.swarmPvpAssist);
        ly = line(ctx, x, ly, "Kill FX", cfg.swarmKillFx);
        ly = line(ctx, x, ly, "Death FX", cfg.swarmDeathFx);
        ly = line(ctx, x, ly, "Remote Work", cfg.swarmRemoteEnabled);

        ctx.drawText(textRenderer, "§eBehavior: §f" + cfg.swarmBehavior.displayName + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eAggression: §f" + cfg.swarmAggression.displayName + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eDifficulty: §f" + cfg.swarmDifficulty.displayName + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eRemote Task: §f" + cfg.swarmRemoteTask.label + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "Count: " + cfg.swarmCount + "  Speed: " + String.format("%.1f", cfg.swarmSpeed) +
                "  Radius: " + (int) cfg.swarmRemoteRadius, x + 12, ly, 0xFFAAAAAA, false);
        ly += 13;

        // Live bars
        ctx.drawText(textRenderer, "Stamina", x + 12, ly, 0xFF88FFAA, false);
        ctx.fill(x + 60, ly + 1, x + 140, ly + 8, 0xFF333333);
        ctx.fill(x + 60, ly + 1, x + 60 + (int) (CursorSwarmManager.getStamina() * 80), ly + 8, 0xFF44FF88);
        ly += 12;
        if (cfg.swarmDifficulty == SwarmDifficultyMode.HARDCORE) {
            ctx.drawText(textRenderer, "Hunger", x + 12, ly, 0xFFFFCC88, false);
            ctx.fill(x + 60, ly + 1, x + 140, ly + 8, 0xFF333333);
            ctx.fill(x + 60, ly + 1, x + 60 + (int) (CursorSwarmManager.getHunger() * 80), ly + 8, 0xFFFFAA44);
        }
    }

    private void renderPerf(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ly = line(ctx, x, ly, "Low-FPS Reduce", cfg.reduceParticlesWhenLowFps);
        ly = line(ctx, x, ly, "Frustum Culling", cfg.enableFrustumCulling);
        ctx.drawText(textRenderer, "Max Arrows: " + cfg.maxArrows, x + 12, ly, 0xFFCCCCCC, false);
        ly += 13;
        ctx.drawText(textRenderer, "Low FPS: " + cfg.lowFpsThreshold, x + 12, ly, 0xFFCCCCCC, false);
    }

    private void renderTheme(DrawContext ctx, int x, int y, ModConfig cfg) {
        int ly = y;
        ctx.drawText(textRenderer, "Accent Color", x + 12, ly, 0xFFCCCCCC, false);
        ly += 13;
        int[] colors = {0xFF00E5FF, 0xFFFF3366, 0xFF66FF99, 0xFFFFCC00, 0xFFCC66FF, 0xFFFFFFFF};
        for (int i = 0; i < colors.length; i++) {
            int cx = x + 12 + i * 28;
            ctx.fill(cx, ly, cx + 22, ly + 12, colors[i]);
            if (cfg.accentColor == colors[i]) ctx.drawBorder(cx - 1, ly - 1, 24, 14, 0xFFFFFFFF);
        }
        ly += 20;
        ly = line(ctx, x, ly, "Show HUD", cfg.showHud);
        ly = line(ctx, x, ly, "Show CPS", cfg.showCps);
        ly = line(ctx, x, ly, "Sounds", cfg.enableSounds);
    }

    private int line(DrawContext ctx, int x, int y, String label, boolean value) {
        String m = value ? "§a[ON] " : "§c[OFF]";
        ctx.drawText(textRenderer, m + "§f" + label, x + 12, y, 0xFFFFFFFF, false);
        return y + 13;
    }

    private void drawTab(DrawContext ctx, int x, int y, String name, boolean active) {
        int color = active ? ArrowClickFXClient.CONFIG.accentColor : 0xFF666666;
        ctx.drawText(textRenderer, name, x, y, color, active);
        if (active) ctx.fill(x, y + 10, x + textRenderer.getWidth(name), y + 12, color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int x = panelX;
        int y = panelY;
        int tabY = y + 38;

        // Tabs
        if (mouseY >= tabY && mouseY <= tabY + 12) {
            if (mouseX >= x + 8 && mouseX < x + 55) currentTab = Tab.VISUALS;
            else if (mouseX >= x + 60 && mouseX < x + 95) currentTab = Tab.AUTOMATION;
            else if (mouseX >= x + 100 && mouseX < x + 145) currentTab = Tab.SWARM;
            else if (mouseX >= x + 148 && mouseX < x + 200) currentTab = Tab.COMBAT;
            else if (mouseX >= x + 205 && mouseX < x + 240) currentTab = Tab.PERFORMANCE;
            else if (mouseX >= x + 245 && mouseX < x + 295) currentTab = Tab.THEME;
            return true;
        }

        int contentY = tabY + 20;
        int ly = contentY;

        if (currentTab == Tab.VISUALS) {
            if (hit(mouseX, mouseY, x, ly)) { cfg.enabled = !cfg.enabled; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.showVisuals = !cfg.showVisuals; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableGlow = !cfg.enableGlow; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableRipple = !cfg.enableRipple; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableTrail = !cfg.enableTrail; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableGhostEcho = !cfg.enableGhostEcho; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableCombo = !cfg.enableCombo; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.cinematicMode = !cfg.cinematicMode; return true; }
        } else if (currentTab == Tab.AUTOMATION) {
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableAutomation = !cfg.enableAutomation; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.onlySingleplayer = !cfg.onlySingleplayer; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.canAttack = !cfg.canAttack; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.canBreakBlocks = !cfg.canBreakBlocks; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.canPlaceBlocks = !cfg.canPlaceBlocks; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.preferHostile = !cfg.preferHostile; return true; }
        } else if (currentTab == Tab.SWARM) {
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmEnabled = !cfg.swarmEnabled; if (!cfg.swarmEnabled) CursorSwarmManager.reset(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmPvpAssist = !cfg.swarmPvpAssist; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmKillFx = !cfg.swarmKillFx; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmDeathFx = !cfg.swarmDeathFx; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmRemoteEnabled = !cfg.swarmRemoteEnabled; return true; } ly += 13;
            // Cycle enums
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmBehavior = cfg.swarmBehavior.next(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmAggression = cfg.swarmAggression.next(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmDifficulty = cfg.swarmDifficulty.next(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmRemoteTask = cfg.swarmRemoteTask.next(); return true; }
        } else if (currentTab == Tab.PERFORMANCE) {
            if (hit(mouseX, mouseY, x, ly)) { cfg.reduceParticlesWhenLowFps = !cfg.reduceParticlesWhenLowFps; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableFrustumCulling = !cfg.enableFrustumCulling; return true; }
        } else if (currentTab == Tab.THEME) {
            int[] colors = {0xFF00E5FF, 0xFFFF3366, 0xFF66FF99, 0xFFFFCC00, 0xFFCC66FF, 0xFFFFFFFF};
            int cy = contentY + 13;
            for (int i = 0; i < colors.length; i++) {
                int cx = x + 12 + i * 28;
                if (mouseX >= cx && mouseX <= cx + 22 && mouseY >= cy && mouseY <= cy + 12) {
                    cfg.accentColor = colors[i];
                    return true;
                }
            }
            ly = contentY + 33;
            if (hit(mouseX, mouseY, x, ly)) { cfg.showHud = !cfg.showHud; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.showCps = !cfg.showCps; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableSounds = !cfg.enableSounds; return true; }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean hit(double mx, double my, int x, int y) {
        return mx >= x + 12 && mx <= x + 220 && my >= y && my <= y + 12;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
