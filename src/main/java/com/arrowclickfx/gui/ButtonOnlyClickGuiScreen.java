package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.anim.UiAnimationPreset;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.input.KeybindRegistry;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.EchoGhostReplay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Premium button-grid GUI — glass panels, theme accent, spring open, spotlight.
 */
public class ButtonOnlyClickGuiScreen extends Screen {

    private final List<SmartButton> buttons = new ArrayList<>();
    private int page = 0;
    private long openTime;
    private float openAnim;
    private int panelX, panelY;
    private final int panelW = 340;
    private final int panelH = 380;
    private final int btnH = 24;
    private final int btnGap = 4;
    private long lastNs;
    private float pageSlide;

    public ButtonOnlyClickGuiScreen() {
        super(Text.literal("ArrowClickFX"));
        openTime = System.currentTimeMillis();
        lastNs = System.nanoTime();
        buildPage(0);
    }

    private ModConfig cfg() {
        return ArrowClickFXClient.CONFIG;
    }

    private static String onOff(boolean v) {
        return v ? "§a● ON" : "§c○ OFF";
    }

    private static String safe(String s) {
        return s == null ? "?" : s;
    }

    private static boolean isShiftHeld() {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c == null) return false;
        long win = c.getWindow().getHandle();
        return GLFW.glfwGetKey(win, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private void buildPage(int p) {
        page = p;
        pageSlide = 0f;
        buttons.clear();
        ModConfig c = cfg();
        switch (p) {
            case 0 -> { // CORE
                addToggle("enabled", () -> "Mod  " + onOff(c.enabled),
                        () -> c.enabled = !c.enabled, "toggle_mod");
                addToggle("visuals", () -> "Visuals  " + onOff(c.showVisuals),
                        () -> c.showVisuals = !c.showVisuals, "toggle_visuals");
                addToggle("cinematic", () -> "Cinematic  " + onOff(c.cinematicMode),
                        () -> c.cinematicMode = !c.cinematicMode, "cinematic");
                addCycle("theme", () -> "Theme  §b" + safe(c.masterTheme != null ? c.masterTheme.label : "?"),
                        () -> { if (c.masterTheme != null) { c.masterTheme = c.masterTheme.next(); c.applyMasterTheme(); } },
                        "next_theme");
                addCycle("clickfx", () -> "Click FX  §d" + safe(c.clickAnimStyle != null ? c.clickAnimStyle.label : "?"),
                        () -> { if (c.clickAnimStyle != null) c.clickAnimStyle = c.clickAnimStyle.next(); },
                        "next_click_style");
                addCycle("uianim", () -> "UI Motion  §e" + safe(c.uiAnimPreset != null ? c.uiAnimPreset.label : "?"),
                        () -> { if (c.uiAnimPreset != null) c.uiAnimPreset = c.uiAnimPreset.next(); }, null);
                addToggle("glow", () -> "Glow  " + onOff(c.enableGlow),
                        () -> c.enableGlow = !c.enableGlow, null);
                addToggle("trail", () -> "Trail  " + onOff(c.enableTrail),
                        () -> c.enableTrail = !c.enableTrail, null);
                addAction("clear", () -> "§cClear All FX", () -> {
                    CursorRenderer.clearAll();
                    CustomParticleEngine.clear();
                    CursorSwarmManager.reset();
                }, null);
            }
            case 1 -> { // SWARM
                addToggle("swarm", () -> "Swarm  " + onOff(c.swarmEnabled),
                        () -> { c.swarmEnabled = !c.swarmEnabled; if (!c.swarmEnabled) CursorSwarmManager.reset(); },
                        "toggle_swarm");
                addCycle("behavior", () -> "Behavior  §b" + c.swarmBehavior.displayName,
                        () -> c.swarmBehavior = c.swarmBehavior.next(), null);
                addCycle("aggr", () -> "Aggression  §c" + c.swarmAggression.displayName,
                        () -> c.swarmAggression = c.swarmAggression.next(), null);
                addCycle("diff", () -> "Difficulty  §e" + c.swarmDifficulty.displayName,
                        () -> c.swarmDifficulty = c.swarmDifficulty.next(), null);
                addWheel("count", () -> "Cursors  §a" + c.swarmCount,
                        () -> c.swarmCount = Math.min(250, c.swarmCount + 1),
                        () -> c.swarmCount = Math.max(1, c.swarmCount - 1),
                        d -> {
                            int step = isShiftHeld() ? 10 : 1;
                            c.swarmCount = (int) Math.max(1, Math.min(250, c.swarmCount + (d > 0 ? step : -step)));
                        }, null);
                addCycle("vstyle", () -> "Style  §d" + (c.swarmVisualStyle != null ? c.swarmVisualStyle.label : "?"),
                        () -> { if (c.swarmVisualStyle != null) c.swarmVisualStyle = c.swarmVisualStyle.next(); }, null);
                addToggle("ribbons", () -> "Ribbons  " + onOff(c.swarmRibbonTrails),
                        () -> c.swarmRibbonTrails = !c.swarmRibbonTrails, null);
                addToggle("banking", () -> "Banking  " + onOff(c.swarmBanking),
                        () -> c.swarmBanking = !c.swarmBanking, null);
                addToggle("laser", () -> "Laser Web  " + onOff(c.laserWebEnabled),
                        () -> c.laserWebEnabled = !c.laserWebEnabled, null);
                addToggle("magnet", () -> "Magnet  " + onOff(c.swarmMagnetEnabled),
                        () -> c.swarmMagnetEnabled = !c.swarmMagnetEnabled, null);
                addToggle("deflect", () -> "Deflector  " + onOff(c.deflectorEnabled),
                        () -> c.deflectorEnabled = !c.deflectorEnabled, null);
                addToggle("echo", () -> "Echo Ghost  " + onOff(c.echoGhostEnabled),
                        () -> c.echoGhostEnabled = !c.echoGhostEnabled, null);
                addAction("echoplay", () -> "§b▶ Replay Echo",
                        () -> EchoGhostReplay.triggerReplay(MinecraftClient.getInstance()), null);
            }
            case 2 -> { // COMBAT
                addToggle("combat", () -> "Combat  " + onOff(c.combatEnabled),
                        () -> c.combatEnabled = !c.combatEnabled, "toggle_combat");
                addCycle("prio", () -> "Priority  §c" + c.combatPriority.label,
                        () -> c.combatPriority = c.combatPriority.next(), null);
                addWheel("radius", () -> "Scan R  §e" + (int) c.combatScanRadius,
                        () -> c.combatScanRadius = Math.min(48, c.combatScanRadius + 1),
                        () -> c.combatScanRadius = Math.max(8, c.combatScanRadius - 1),
                        d -> c.combatScanRadius = (float) Math.max(8, Math.min(48, c.combatScanRadius + (d > 0 ? 1 : -1))),
                        null);
                addToggle("exec", () -> "Execute  " + onOff(c.combatExecuteEnabled),
                        () -> c.combatExecuteEnabled = !c.combatExecuteEnabled, null);
                addToggle("chain", () -> "Chain Kill  " + onOff(c.combatChainKill),
                        () -> c.combatChainKill = !c.combatChainKill, null);
                addToggle("combo3d", () -> "3D Combo  " + onOff(c.combatCombo3D),
                        () -> c.combatCombo3D = !c.combatCombo3D, null);
                addToggle("dmgnum", () -> "Dmg Numbers  " + onOff(c.combatDamageNumbers),
                        () -> c.combatDamageNumbers = !c.combatDamageNumbers, null);
                addAction("pulse", () -> "§c◉ Radar Pulse",
                        com.arrowclickfx.combat.HostileMobScanner::triggerPulse, "radar_pulse");
            }
            case 3 -> { // PARTICLES
                addToggle("parts", () -> "Particles  " + onOff(c.particlesEnabled),
                        () -> c.particlesEnabled = !c.particlesEnabled, "toggle_particles");
                addCycle("shape", () -> "Shape  §b" + safe(c.particleShape != null ? c.particleShape.label : "?"),
                        () -> { if (c.particleShape != null) c.particleShape = c.particleShape.next(); }, null);
                addCycle("phys", () -> "Physics  §e" + safe(c.particlePhysics != null ? c.particlePhysics.label : "?"),
                        () -> { if (c.particlePhysics != null) c.particlePhysics = c.particlePhysics.next(); }, null);
                addCycle("amount", () -> "Amount  §a" + safe(c.particleAmount != null ? c.particleAmount.label : "?"),
                        () -> { if (c.particleAmount != null) c.particleAmount = c.particleAmount.next(); }, null);
                addCycle("pcolor", () -> "Color  §d" + safe(c.particleColorMode != null ? c.particleColorMode.label : "?"),
                        () -> { if (c.particleColorMode != null) c.particleColorMode = c.particleColorMode.next(); }, null);
                addToggle("pclick", () -> "On Click  " + onOff(c.particleOnClick),
                        () -> c.particleOnClick = !c.particleOnClick, null);
                addToggle("paura", () -> "Run Aura  " + onOff(c.particleAura),
                        () -> c.particleAura = !c.particleAura, null);
                addToggle("pkill", () -> "On Kill  " + onOff(c.particleOnKill),
                        () -> c.particleOnKill = !c.particleOnKill, null);
                addAction("pclear", () -> "§cClear Particles", CustomParticleEngine::clear, null);
            }
            default -> { // VISUAL
                addToggle("ripple", () -> "Ripple  " + onOff(c.enableRipple),
                        () -> c.enableRipple = !c.enableRipple, null);
                addToggle("ghost", () -> "Ghost Echo  " + onOff(c.enableGhostEcho),
                        () -> c.enableGhostEcho = !c.enableGhostEcho, null);
                addToggle("combo", () -> "Combo Sys  " + onOff(c.enableCombo),
                        () -> c.enableCombo = !c.enableCombo, null);
                addToggle("hud", () -> "HUD  " + onOff(c.showHud),
                        () -> c.showHud = !c.showHud, null);
                addWheel("maxarr", () -> "Max Arrows  §a" + c.maxArrows,
                        () -> c.maxArrows = Math.min(200, c.maxArrows + 10),
                        () -> c.maxArrows = Math.max(20, c.maxArrows - 10),
                        d -> c.maxArrows = (int) Math.max(20, Math.min(200, c.maxArrows + (d > 0 ? 10 : -10))),
                        null);
                addToggle("lowfps", () -> "LowFPS Reduce  " + onOff(c.reduceParticlesWhenLowFps),
                        () -> c.reduceParticlesWhenLowFps = !c.reduceParticlesWhenLowFps, null);
                addToggle("audio", () -> "Audio Reactive  " + onOff(c.audioReactive),
                        () -> c.audioReactive = !c.audioReactive, null);
                addToggle("bridge", () -> "Blueprint  " + onOff(c.blueprintAssistEnabled),
                        () -> c.blueprintAssistEnabled = !c.blueprintAssistEnabled, null);
            }
        }
    }

    private void addToggle(String id, java.util.function.Supplier<String> label, Runnable toggle, String kb) {
        buttons.add(new SmartButton(id, SmartButton.Kind.TOGGLE, label, toggle, toggle, null, kb));
    }

    private void addCycle(String id, java.util.function.Supplier<String> label, Runnable next, String kb) {
        buttons.add(new SmartButton(id, SmartButton.Kind.CYCLE, label, next, next, null, kb));
    }

    private void addWheel(String id, java.util.function.Supplier<String> label,
                          Runnable up, Runnable down, java.util.function.Consumer<Double> wheel, String kb) {
        buttons.add(new SmartButton(id, SmartButton.Kind.WHEEL, label, up, down, wheel, kb));
    }

    private void addAction(String id, java.util.function.Supplier<String> label, Runnable act, String kb) {
        buttons.add(new SmartButton(id, SmartButton.Kind.ACTION, label, act, act, null, kb));
    }

    @Override
    protected void init() {
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
    }

    private void fillRounded(DrawContext ctx, int x, int y, int w, int h, int color) {
        // soft pseudo-rounded: main + edge feather
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // dim world
        ctx.fill(0, 0, width, height, 0x99000000);

        ModConfig c = cfg();
        int accent = c.accentColor & 0x00FFFFFF;

        long now = System.nanoTime();
        float dt = AnimationEngine.clampDt((now - lastNs) / 1_000_000_000f);
        lastNs = now;

        openAnim = Math.min(1f, (System.currentTimeMillis() - openTime) / 280f);
        UiAnimationPreset uip = c.uiAnimPreset != null ? c.uiAnimPreset : UiAnimationPreset.APPLE_SPRING;
        float ease = uip.evaluate(openAnim);
        pageSlide = AnimationEngine.lerp(pageSlide, 1f, Math.min(1f, dt * 10f));

        int x = panelX;
        int y = panelY + (int) ((1f - ease) * 24);
        float scaleBias = 0.96f + ease * 0.04f;

        // outer glow / shadow layers
        int shadow = (int) (ease * 40);
        fillRounded(ctx, x + 6, y + 10, panelW, panelH, (shadow << 24));
        fillRounded(ctx, x + 3, y + 5, panelW, panelH, ((shadow * 2 / 3) << 24));

        // glass body
        fillRounded(ctx, x, y, panelW, panelH, 0xE80A0C14);
        // inner highlight strip
        ctx.fill(x + 8, y + 2, x + panelW - 8, y + 3, 0x22FFFFFF);
        // accent top bar
        ctx.fill(x + 2, y, x + panelW - 2, y + 3, 0xFF000000 | accent);
        // soft accent wash
        ctx.fill(x + 2, y + 3, x + panelW - 2, y + 28, 0x18000000 | accent);

        // title
        ctx.drawText(textRenderer, "§lArrowClickFX", x + 14, y + 10, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "§7v1.8 · Right Shift", x + panelW - 100, y + 12, 0xFF888899, false);

        // page pills
        String[] pages = {"Core", "Swarm", "Combat", "FX", "Visual"};
        int tx = x + 12;
        int pillY = y + 34;
        for (int i = 0; i < pages.length; i++) {
            boolean on = page == i;
            int pw = textRenderer.getWidth(pages[i]) + 14;
            if (on) {
                fillRounded(ctx, tx, pillY - 2, pw, 14, 0xFF000000 | accent);
                ctx.drawText(textRenderer, pages[i], tx + 7, pillY, 0xFF000000, false);
            } else {
                fillRounded(ctx, tx, pillY - 2, pw, 14, 0x33222833);
                ctx.drawText(textRenderer, pages[i], tx + 7, pillY, 0xFFAAAAAA, false);
            }
            tx += pw + 6;
        }

        // divider
        ctx.fill(x + 12, y + 52, x + panelW - 12, y + 53, 0x33FFFFFF);

        float time = (System.currentTimeMillis() % 100000) / 1000f;
        int by = y + 60;
        int slideX = (int) ((1f - pageSlide) * 16);

        for (int i = 0; i < buttons.size(); i++) {
            SmartButton b = buttons.get(i);
            b.x = x + 12 + slideX;
            b.y = by + i * (btnH + btnGap);
            b.w = panelW - 24;
            b.h = btnH;
            if (b.y + b.h > y + panelH - 28) break;
            boolean hovered = b.contains(mouseX, mouseY);
            b.update(dt, hovered);
            b.render(ctx, textRenderer, 0xFF000000 | accent, mouseX, mouseY, time);
        }

        // footer glass strip
        ctx.fill(x + 2, y + panelH - 22, x + panelW - 2, y + panelH - 2, 0x44000000);
        String footer = KeybindRegistry.isListening()
                ? "§e● Press a key…  ESC/DEL clears"
                : "§8MMB bind  ·  Wheel adjust  ·  Shift+Wheel ×10";
        ctx.drawText(textRenderer, footer, x + 14, y + panelH - 16, 0xFFCCCCCC, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        int x = panelX;
        int y = panelY;
        int tx = x + 12;
        String[] pages = {"Core", "Swarm", "Combat", "FX", "Visual"};
        for (int i = 0; i < pages.length; i++) {
            int pw = textRenderer.getWidth(pages[i]) + 14;
            if (mouseX >= tx && mouseX <= tx + pw && mouseY >= y + 32 && mouseY <= y + 48) {
                buildPage(i);
                return true;
            }
            tx += pw + 6;
        }

        boolean shift = isShiftHeld();
        for (SmartButton b : buttons) {
            if (!b.contains(mouseX, mouseY)) continue;
            if (button == 2 || (button == 0 && shift)) {
                if (b.keybindId != null) KeybindRegistry.startListening(b.keybindId);
                b.pulse = 1f;
                return true;
            }
            if (button == 0) { b.clickLeft(); cfg().save(); return true; }
            if (button == 1) { b.clickRight(); cfg().save(); return true; }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (SmartButton b : buttons) {
            if (b.onWheel != null && b.contains(mouseX, mouseY)) {
                b.scroll(verticalAmount);
                cfg().save();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (KeybindRegistry.onKeyPressed(keyCode)) return true;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            cfg().save();
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
