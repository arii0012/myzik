package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.anim.ClickAnimationStyle;
import com.arrowclickfx.anim.MasterThemePreset;
import com.arrowclickfx.anim.UiAnimationPreset;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.combat.CombatStyleTracker;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.SwarmDifficultyMode;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Polished ClickGUI with spring/glitch/silk open animations,
 * animated starfield background, hover glow and master themes.
 */
public class CustomClickGuiScreen extends Screen {

    private enum Tab { VISUALS, AUTOMATION, SWARM, COMBAT, PERFORMANCE, THEME }
    private Tab currentTab = Tab.VISUALS;

    private float openAnim = 0f;
    private long openTime;
    private int panelX = -1, panelY = -1;
    private final int panelW = 360;
    private final int panelH = 318;

    // Background particles (fixed arrays)
    private static final int BG_N = 48;
    private final float[] bgX = new float[BG_N];
    private final float[] bgY = new float[BG_N];
    private final float[] bgS = new float[BG_N];
    private final float[] bgP = new float[BG_N];
    private boolean bgInit = false;

    // Hover / click micro animation
    private float clickBounce = 0f;
    private int hoverLine = -1;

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
        if (!bgInit) {
            for (int i = 0; i < BG_N; i++) {
                bgX[i] = (float) Math.random() * width;
                bgY[i] = (float) Math.random() * height;
                bgS[i] = 0.3f + (float) Math.random() * 1.4f;
                bgP[i] = (float) Math.random() * 6.28f;
            }
            bgInit = true;
        }
        int bx = panelX + 12;
        int by = panelY + panelH - 34;
        addDrawableChild(ButtonWidget.builder(Text.literal("Save & Close"), b -> {
            ArrowClickFXClient.CONFIG.save();
            close();
        }).dimensions(bx, by, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Next Preset"), b -> {
            ArrowClickFXClient.CONFIG.nextPreset();
            clickBounce = 1f;
        }).dimensions(bx + 108, by, 90, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Clear FX"), b -> {
            CursorRenderer.clearAll();
            clickBounce = 1f;
        }).dimensions(bx + 206, by, 90, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int accent = cfg.accentColor;
        float time = (System.currentTimeMillis() % 100000) / 1000f;

        // Backdrop
        ctx.fill(0, 0, width, height, 0x99000000);
        renderStarfield(ctx, time, accent);

        // Open animation
        long elapsed = System.currentTimeMillis() - openTime;
        openAnim = Math.min(1f, elapsed / 280f);
        UiAnimationPreset uip = cfg.uiAnimPreset != null ? cfg.uiAnimPreset : UiAnimationPreset.APPLE_SPRING;
        float ease = uip.evaluate(openAnim);
        float scale = uip.scaleFrom(openAnim);

        // Click bounce decay
        if (clickBounce > 0f) clickBounce = Math.max(0f, clickBounce - delta * 0.15f);

        int x = panelX;
        int y = panelY + (int) ((1f - Math.min(1f, ease)) * 30);
        // Cyber glitch RGB offset
        if (uip == UiAnimationPreset.CYBER_GLITCH && openAnim < 0.2f) {
            int glitch = (int) ((0.2f - openAnim) * 20);
            ctx.fill(x - glitch, y, x + panelW - glitch, y + panelH, 0x33FF0044);
            ctx.fill(x + glitch, y, x + panelW + glitch, y + panelH, 0x3300FFFF);
        }

        // Multi-layer shadow
        ctx.fill(x + 6, y + 8, x + panelW + 4, y + panelH + 6, 0x44000000);
        ctx.fill(x + 3, y + 4, x + panelW + 2, y + panelH + 3, 0x66000000);

        // Panel body
        int bodyAlpha = (int) (Math.min(1f, ease) * 0xDD);
        int bodyColor = (bodyAlpha << 24) | 0x0012121A;
        ctx.fill(x + 2, y, x + panelW - 2, y + panelH, bodyColor);
        ctx.fill(x, y + 2, x + panelW, y + panelH - 2, bodyColor);

        // Accent top bar + animated gradient strip
        ctx.fill(x, y, x + panelW, y + 3, accent);
        int[] grad = cfg.masterTheme != null ? cfg.masterTheme.gradient : new int[]{accent};
        for (int i = 0; i < panelW; i += 4) {
            float t = (float) i / panelW;
            int gc = AnimationEngine.gradientWave(t, time, grad);
            int ga = 0x55;
            ctx.fill(x + i, y + 3, x + i + 4, y + 5, (ga << 24) | (gc & 0x00FFFFFF));
        }

        // Title
        float titleAlpha = Math.min(1f, ease * 1.4f);
        int tc = ((int) (titleAlpha * 255) << 24) | 0x00FFFFFF;
        ctx.drawText(textRenderer, "§lArrowClickFX", x + 12, y + 10, tc, true);
        ctx.drawText(textRenderer, "v1.6 Visual Engine", x + 12, y + 22, 0xFF888888, false);

        // Tabs with liquid indicator
        int tabY = y + 38;
        String[] tabNames = {"Visuals", "Auto", "Swarm", "Combat", "Perf", "Theme"};
        Tab[] tabs = Tab.values();
        int[] tabXs = {8, 60, 100, 148, 205, 245};
        for (int i = 0; i < tabs.length; i++) {
            boolean active = currentTab == tabs[i];
            int color = active ? accent : 0xFF666666;
            ctx.drawText(textRenderer, tabNames[i], x + tabXs[i], tabY, color, active);
            if (active) {
                int tw = textRenderer.getWidth(tabNames[i]);
                // liquid morph underline wider when active
                int extra = uip == UiAnimationPreset.LIQUID_MORPH ? 4 : 0;
                ctx.fill(x + tabXs[i] - extra, tabY + 10, x + tabXs[i] + tw + extra, tabY + 12, accent);
            }
        }

        int contentY = tabY + 20;
        hoverLine = -1;
        switch (currentTab) {
            case VISUALS -> renderVisuals(ctx, x, contentY, cfg, mouseX, mouseY);
            case AUTOMATION -> renderAuto(ctx, x, contentY, cfg, mouseX, mouseY);
            case SWARM -> renderSwarm(ctx, x, contentY, cfg, mouseX, mouseY);
            case COMBAT -> renderCombat(ctx, x, contentY, cfg, mouseX, mouseY);
            case PERFORMANCE -> renderPerf(ctx, x, contentY, cfg, mouseX, mouseY);
            case THEME -> renderTheme(ctx, x, contentY, cfg, mouseX, mouseY);
        }

        // Status footer
        String status = String.format("CPS:%.1f  Combo:%d  Swarm:%d  STA:%.0f%%",
                ComboSystem.getCps(), ComboSystem.getCombo(),
                CursorSwarmManager.getAlive(), CursorSwarmManager.getStamina() * 100);
        ctx.drawText(textRenderer, status, x + 12, y + panelH - 50, 0xFF88CCFF, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderStarfield(DrawContext ctx, float time, int accent) {
        for (int i = 0; i < BG_N; i++) {
            float px = bgX[i] + (float) Math.sin(time * 0.2 + bgP[i]) * 8f;
            float py = bgY[i] + (float) Math.cos(time * 0.15 + bgP[i]) * 6f;
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 2f + bgP[i]);
            int a = (int) (40 + pulse * 90);
            int col = (a << 24) | (accent & 0x00FFFFFF);
            int s = Math.max(1, (int) bgS[i]);
            ctx.fill((int) px, (int) py, (int) px + s, (int) py + s, col);
        }
    }

    private int line(DrawContext ctx, int x, int y, String label, boolean value, int mouseX, int mouseY, int index) {
        boolean hover = mouseX >= x + 12 && mouseX <= x + 230 && mouseY >= y && mouseY <= y + 12;
        if (hover) hoverLine = index;
        String m = value ? "§a[ON] " : "§c[OFF]";
        int color = hover ? 0xFFFFFFAA : 0xFFFFFFFF;
        if (hover) {
            // hover glow bar
            ctx.fill(x + 10, y - 1, x + 230, y + 13, 0x22FFFFFF);
        }
        ctx.drawText(textRenderer, m + "§f" + label, x + 12, y, color, false);
        return y + 13;
    }

    private void renderVisuals(DrawContext ctx, int x, int y, ModConfig cfg, int mx, int my) {
        int ly = y; int i = 0;
        ly = line(ctx, x, ly, "Enabled", cfg.enabled, mx, my, i++);
        ly = line(ctx, x, ly, "Show Visuals", cfg.showVisuals, mx, my, i++);
        ly = line(ctx, x, ly, "Glow", cfg.enableGlow, mx, my, i++);
        ly = line(ctx, x, ly, "Ripple", cfg.enableRipple, mx, my, i++);
        ly = line(ctx, x, ly, "Trail", cfg.enableTrail, mx, my, i++);
        ly = line(ctx, x, ly, "Ghost Echo", cfg.enableGhostEcho, mx, my, i++);
        ly = line(ctx, x, ly, "Combo", cfg.enableCombo, mx, my, i++);
        ly = line(ctx, x, ly, "Cinematic", cfg.cinematicMode, mx, my, i++);
    }

    private void renderAuto(DrawContext ctx, int x, int y, ModConfig cfg, int mx, int my) {
        int ly = y; int i = 0;
        ly = line(ctx, x, ly, "Automation", cfg.enableAutomation, mx, my, i++);
        ly = line(ctx, x, ly, "Only Singleplayer", cfg.onlySingleplayer, mx, my, i++);
        ly = line(ctx, x, ly, "Attack", cfg.canAttack, mx, my, i++);
        ly = line(ctx, x, ly, "Break Blocks", cfg.canBreakBlocks, mx, my, i++);
        ly = line(ctx, x, ly, "Place Blocks", cfg.canPlaceBlocks, mx, my, i++);
        ly = line(ctx, x, ly, "Prefer Hostile", cfg.preferHostile, mx, my, i++);
        ctx.drawText(textRenderer, "Radius: " + String.format("%.1f", cfg.actionRadius), x + 12, ly, 0xFFCCCCCC, false);
    }

    private void renderSwarm(DrawContext ctx, int x, int y, ModConfig cfg, int mx, int my) {
        int ly = y; int i = 0;
        ly = line(ctx, x, ly, "Swarm Enabled", cfg.swarmEnabled, mx, my, i++);
        ly = line(ctx, x, ly, "PvP Assist", cfg.swarmPvpAssist, mx, my, i++);
        ly = line(ctx, x, ly, "Kill FX", cfg.swarmKillFx, mx, my, i++);
        ly = line(ctx, x, ly, "Death FX", cfg.swarmDeathFx, mx, my, i++);
        ly = line(ctx, x, ly, "Remote Work", cfg.swarmRemoteEnabled, mx, my, i++);
        ctx.drawText(textRenderer, "§eBehavior: §f" + cfg.swarmBehavior.displayName + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eAggression: §f" + cfg.swarmAggression.displayName + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eDifficulty: §f" + cfg.swarmDifficulty.displayName + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eRemote Task: §f" + cfg.swarmRemoteTask.label + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        // bars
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

    private void renderCombat(DrawContext ctx, int x, int y, ModConfig cfg, int mx, int my) {
        int ly = y; int i = 0;
        ly = line(ctx, x, ly, "Combat Enabled", cfg.combatEnabled, mx, my, i++);
        ly = line(ctx, x, ly, "Scan Hostiles", cfg.combatScanHostiles, mx, my, i++);
        ly = line(ctx, x, ly, "Scan Players", cfg.combatScanPlayers, mx, my, i++);
        ly = line(ctx, x, ly, "Scan Bosses", cfg.combatScanBosses, mx, my, i++);
        ly = line(ctx, x, ly, "Ignore Teammates", cfg.combatIgnoreTeammates, mx, my, i++);
        ly = line(ctx, x, ly, "Auto Radar Pulse", cfg.combatAutoPulse, mx, my, i++);
        ly = line(ctx, x, ly, "Execute Mode", cfg.combatExecuteEnabled, mx, my, i++);
        ly = line(ctx, x, ly, "Chain Kill", cfg.combatChainKill, mx, my, i++);
        ly = line(ctx, x, ly, "3D Combo", cfg.combatCombo3D, mx, my, i++);
        ly = line(ctx, x, ly, "Damage Numbers", cfg.combatDamageNumbers, mx, my, i++);
        ly = line(ctx, x, ly, "Style Rank", cfg.combatStyleRank, mx, my, i++);
        ly = line(ctx, x, ly, "Hitstop", cfg.combatHitstop, mx, my, i++);
        ctx.drawText(textRenderer, "§ePriority: §f" + cfg.combatPriority.label + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "Radius: " + (int) cfg.combatScanRadius +
                "  Exec%: " + (int) (cfg.combatExecuteThreshold * 100) +
                "  Rank: " + CombatStyleTracker.getRank().label, x + 12, ly, 0xFFAAAAAA, false);
    }

    private void renderPerf(DrawContext ctx, int x, int y, ModConfig cfg, int mx, int my) {
        int ly = y; int i = 0;
        ly = line(ctx, x, ly, "Low-FPS Reduce", cfg.reduceParticlesWhenLowFps, mx, my, i++);
        ly = line(ctx, x, ly, "Frustum Culling", cfg.enableFrustumCulling, mx, my, i++);
        ctx.drawText(textRenderer, "Max Arrows: " + cfg.maxArrows, x + 12, ly, 0xFFCCCCCC, false);
        ly += 13;
        ctx.drawText(textRenderer, "Low FPS: " + cfg.lowFpsThreshold, x + 12, ly, 0xFFCCCCCC, false);
    }

    private void renderTheme(DrawContext ctx, int x, int y, ModConfig cfg, int mx, int my) {
        int ly = y; int i = 0;
        ctx.drawText(textRenderer, "§eMaster Theme: §f" + (cfg.masterTheme != null ? cfg.masterTheme.label : "?") + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eUI Anim: §f" + (cfg.uiAnimPreset != null ? cfg.uiAnimPreset.label : "?") + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ctx.drawText(textRenderer, "§eClick FX: §f" + (cfg.clickAnimStyle != null ? cfg.clickAnimStyle.label : "?") + " §7(click)", x + 12, ly, 0xFFFFFFFF, false);
        ly += 13;
        ly = line(ctx, x, ly, "Ribbon Trails", cfg.swarmRibbonTrails, mx, my, i++);
        ly = line(ctx, x, ly, "Swarm Banking", cfg.swarmBanking, mx, my, i++);
        ly = line(ctx, x, ly, "Show HUD", cfg.showHud, mx, my, i++);
        ly = line(ctx, x, ly, "Show CPS", cfg.showCps, mx, my, i++);
        ly = line(ctx, x, ly, "Sounds", cfg.enableSounds, mx, my, i++);
        ly += 4;
        ctx.drawText(textRenderer, "Accent", x + 12, ly, 0xFFCCCCCC, false);
        ly += 12;
        int[] colors = {0xFF00E5FF, 0xFFFF3366, 0xFF66FF99, 0xFFFFCC00, 0xFFCC66FF, 0xFFFFFFFF};
        for (int c = 0; c < colors.length; c++) {
            int cx = x + 12 + c * 28;
            ctx.fill(cx, ly, cx + 22, ly + 12, colors[c]);
            if (cfg.accentColor == colors[c]) ctx.fill(cx - 1, ly - 1, cx + 23, ly, 0xFFFFFFFF); ctx.fill(cx - 1, ly + 12, cx + 23, ly + 13, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        ModConfig cfg = ArrowClickFXClient.CONFIG;
        int x = panelX;
        int y = panelY;
        int tabY = y + 38;
        clickBounce = 1f;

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
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmBehavior = cfg.swarmBehavior.next(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmAggression = cfg.swarmAggression.next(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmDifficulty = cfg.swarmDifficulty.next(); return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmRemoteTask = cfg.swarmRemoteTask.next(); return true; }
        } else if (currentTab == Tab.COMBAT) {
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatEnabled = !cfg.combatEnabled; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatScanHostiles = !cfg.combatScanHostiles; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatScanPlayers = !cfg.combatScanPlayers; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatScanBosses = !cfg.combatScanBosses; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatIgnoreTeammates = !cfg.combatIgnoreTeammates; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatAutoPulse = !cfg.combatAutoPulse; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatExecuteEnabled = !cfg.combatExecuteEnabled; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatChainKill = !cfg.combatChainKill; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatCombo3D = !cfg.combatCombo3D; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatDamageNumbers = !cfg.combatDamageNumbers; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatStyleRank = !cfg.combatStyleRank; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatHitstop = !cfg.combatHitstop; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.combatPriority = cfg.combatPriority.next(); return true; }
        } else if (currentTab == Tab.PERFORMANCE) {
            if (hit(mouseX, mouseY, x, ly)) { cfg.reduceParticlesWhenLowFps = !cfg.reduceParticlesWhenLowFps; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableFrustumCulling = !cfg.enableFrustumCulling; return true; }
        } else if (currentTab == Tab.THEME) {
            if (hit(mouseX, mouseY, x, ly)) {
                cfg.masterTheme = cfg.masterTheme != null ? cfg.masterTheme.next() : MasterThemePreset.NEON_CYBER;
                cfg.applyMasterTheme();
                return true;
            } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.uiAnimPreset = cfg.uiAnimPreset != null ? cfg.uiAnimPreset.next() : UiAnimationPreset.APPLE_SPRING; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.clickAnimStyle = cfg.clickAnimStyle != null ? cfg.clickAnimStyle.next() : ClickAnimationStyle.SHOCKWAVE; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmRibbonTrails = !cfg.swarmRibbonTrails; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.swarmBanking = !cfg.swarmBanking; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.showHud = !cfg.showHud; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.showCps = !cfg.showCps; return true; } ly += 13;
            if (hit(mouseX, mouseY, x, ly)) { cfg.enableSounds = !cfg.enableSounds; return true; } ly += 17;
            int[] colors = {0xFF00E5FF, 0xFFFF3366, 0xFF66FF99, 0xFFFFCC00, 0xFFCC66FF, 0xFFFFFFFF};
            for (int i = 0; i < colors.length; i++) {
                int cx = x + 12 + i * 28;
                if (mouseX >= cx && mouseX <= cx + 22 && mouseY >= ly && mouseY <= ly + 12) {
                    cfg.accentColor = colors[i];
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hit(double mx, double my, int x, int y) {
        return mx >= x + 12 && mx <= x + 230 && my >= y && my <= y + 12;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
