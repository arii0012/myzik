package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.anim.ClickAnimationStyle;
import com.arrowclickfx.anim.MasterThemePreset;
import com.arrowclickfx.anim.UiAnimationPreset;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.input.KeybindManager;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.SwarmAggressionLevel;
import com.arrowclickfx.swarm.SwarmBehaviorType;
import com.arrowclickfx.swarm.SwarmDifficultyMode;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Minimal button-only GUI: toggle / cycle / step buttons + inline keybinds.
 */
public class ButtonOnlyClickGuiScreen extends Screen {

    private enum BtnType { TOGGLE, CYCLE, STEP, ACTION }

    private static final class Btn {
        final String id;
        final BtnType type;
        final Supplier<String> label;
        final Runnable onLeft;
        final Runnable onRight;
        final Consumer<Double> onScroll; // nullable
        final String keybindId; // nullable
        int x, y, w, h;
        float hover = 0f;
        float pulse = 0f;

        Btn(String id, BtnType type, Supplier<String> label, Runnable onLeft, Runnable onRight,
            Consumer<Double> onScroll, String keybindId) {
            this.id = id;
            this.type = type;
            this.label = label;
            this.onLeft = onLeft;
            this.onRight = onRight;
            this.onScroll = onScroll;
            this.keybindId = keybindId;
        }
    }

    private final List<Btn> buttons = new ArrayList<>();
    private int page = 0; // 0=core 1=swarm 2=combat 3=particles 4=visual
    private long openTime;
    private float openAnim;
    private int panelX, panelY;
    private final int panelW = 300;
    private final int panelH = 340;
    private final int btnH = 22;
    private final int btnGap = 4;

    public ButtonOnlyClickGuiScreen() {
        super(Text.literal("ArrowClickFX"));
        openTime = System.currentTimeMillis();
        buildPage(0);
    }

    private ModConfig cfg() { return ArrowClickFXClient.CONFIG; }

    private void buildPage(int p) {
        page = p;
        buttons.clear();
        ModConfig c = cfg();

        switch (p) {
            case 0 -> { // CORE
                addToggle("enabled", () -> "Mod: " + onOff(c.enabled),
                        () -> c.enabled = !c.enabled, "toggle_mod");
                addToggle("visuals", () -> "Visuals: " + onOff(c.showVisuals),
                        () -> c.showVisuals = !c.showVisuals, "toggle_visuals");
                addToggle("cinematic", () -> "Cinematic: " + onOff(c.cinematicMode),
                        () -> c.cinematicMode = !c.cinematicMode, "cinematic");
                addCycle("theme", () -> "Theme: " + (c.masterTheme != null ? c.masterTheme.label : "?"),
                        () -> { c.masterTheme = c.masterTheme.next(); c.applyMasterTheme(); },
                        () -> { /* reverse skip */ c.masterTheme = c.masterTheme.next(); c.applyMasterTheme(); },
                        "next_theme");
                addCycle("clickfx", () -> "Click FX: " + (c.clickAnimStyle != null ? c.clickAnimStyle.label : "?"),
                        () -> c.clickAnimStyle = c.clickAnimStyle.next(),
                        () -> c.clickAnimStyle = c.clickAnimStyle.next(),
                        "next_click_style");
                addCycle("uianim", () -> "UI Anim: " + (c.uiAnimPreset != null ? c.uiAnimPreset.label : "?"),
                        () -> c.uiAnimPreset = c.uiAnimPreset.next(),
                        () -> c.uiAnimPreset = c.uiAnimPreset.next(), null);
                addToggle("glow", () -> "Glow: " + onOff(c.enableGlow),
                        () -> c.enableGlow = !c.enableGlow, null);
                addToggle("trail", () -> "Trail: " + onOff(c.enableTrail),
                        () -> c.enableTrail = !c.enableTrail, null);
                addAction("clear", () -> "Clear All FX", () -> {
                    CursorRenderer.clearAll();
                    CustomParticleEngine.clear();
                    CursorSwarmManager.reset();
                }, null);
            }
            case 1 -> { // SWARM
                addToggle("swarm", () -> "Swarm: " + onOff(c.swarmEnabled),
                        () -> { c.swarmEnabled = !c.swarmEnabled; if (!c.swarmEnabled) CursorSwarmManager.reset(); },
                        "toggle_swarm");
                addCycle("behavior", () -> "Behavior: " + c.swarmBehavior.displayName,
                        () -> c.swarmBehavior = c.swarmBehavior.next(),
                        () -> c.swarmBehavior = c.swarmBehavior.next(), null);
                addCycle("aggr", () -> "Aggression: " + c.swarmAggression.displayName,
                        () -> c.swarmAggression = c.swarmAggression.next(),
                        () -> c.swarmAggression = c.swarmAggression.next(), null);
                addCycle("diff", () -> "Difficulty: " + c.swarmDifficulty.displayName,
                        () -> c.swarmDifficulty = c.swarmDifficulty.next(),
                        () -> c.swarmDifficulty = c.swarmDifficulty.next(), null);
                addStep("count", () -> "Cursors: " + c.swarmCount,
                        () -> c.swarmCount = Math.min(48, c.swarmCount + 4),
                        () -> c.swarmCount = Math.max(4, c.swarmCount - 4),
                        d -> c.swarmCount = (int) Math.max(4, Math.min(48, c.swarmCount + (d > 0 ? 4 : -4))),
                        null);
                addToggle("remote", () -> "Remote: " + onOff(c.swarmRemoteEnabled),
                        () -> c.swarmRemoteEnabled = !c.swarmRemoteEnabled, "swarm_remote");
                addToggle("ribbons", () -> "Ribbons: " + onOff(c.swarmRibbonTrails),
                        () -> c.swarmRibbonTrails = !c.swarmRibbonTrails, null);
                addToggle("banking", () -> "Banking: " + onOff(c.swarmBanking),
                        () -> c.swarmBanking = !c.swarmBanking, null);
            }
            case 2 -> { // COMBAT
                addToggle("combat", () -> "Combat: " + onOff(c.combatEnabled),
                        () -> c.combatEnabled = !c.combatEnabled, "toggle_combat");
                addCycle("prio", () -> "Priority: " + c.combatPriority.label,
                        () -> c.combatPriority = c.combatPriority.next(),
                        () -> c.combatPriority = c.combatPriority.next(), null);
                addStep("radius", () -> "Scan R: " + (int) c.combatScanRadius,
                        () -> c.combatScanRadius = Math.min(48, c.combatScanRadius + 2),
                        () -> c.combatScanRadius = Math.max(8, c.combatScanRadius - 2),
                        d -> c.combatScanRadius = (float) Math.max(8, Math.min(48, c.combatScanRadius + (d > 0 ? 2 : -2))),
                        null);
                addToggle("exec", () -> "Execute: " + onOff(c.combatExecuteEnabled),
                        () -> c.combatExecuteEnabled = !c.combatExecuteEnabled, null);
                addToggle("chain", () -> "Chain Kill: " + onOff(c.combatChainKill),
                        () -> c.combatChainKill = !c.combatChainKill, null);
                addToggle("combo3d", () -> "3D Combo: " + onOff(c.combatCombo3D),
                        () -> c.combatCombo3D = !c.combatCombo3D, null);
                addToggle("dmgnum", () -> "Dmg Numbers: " + onOff(c.combatDamageNumbers),
                        () -> c.combatDamageNumbers = !c.combatDamageNumbers, null);
                addToggle("style", () -> "Style Rank: " + onOff(c.combatStyleRank),
                        () -> c.combatStyleRank = !c.combatStyleRank, null);
                addAction("pulse", () -> "Radar Pulse",
                        com.arrowclickfx.combat.HostileMobScanner::triggerPulse, "radar_pulse");
            }
            case 3 -> { // PARTICLES
                addToggle("parts", () -> "Particles: " + onOff(c.particlesEnabled),
                        () -> c.particlesEnabled = !c.particlesEnabled, "toggle_particles");
                addCycle("shape", () -> "Shape: " + (c.particleShape != null ? c.particleShape.label : "?"),
                        () -> c.particleShape = c.particleShape.next(),
                        () -> c.particleShape = c.particleShape.next(), null);
                addCycle("phys", () -> "Physics: " + (c.particlePhysics != null ? c.particlePhysics.label : "?"),
                        () -> c.particlePhysics = c.particlePhysics.next(),
                        () -> c.particlePhysics = c.particlePhysics.next(), null);
                addCycle("amount", () -> "Amount: " + (c.particleAmount != null ? c.particleAmount.label : "?"),
                        () -> c.particleAmount = c.particleAmount.next(),
                        () -> c.particleAmount = c.particleAmount.next(), null);
                addCycle("pcolor", () -> "Color: " + (c.particleColorMode != null ? c.particleColorMode.label : "?"),
                        () -> c.particleColorMode = c.particleColorMode.next(),
                        () -> c.particleColorMode = c.particleColorMode.next(), null);
                addToggle("pclick", () -> "On Click: " + onOff(c.particleOnClick),
                        () -> c.particleOnClick = !c.particleOnClick, null);
                addToggle("paura", () -> "Run Aura: " + onOff(c.particleAura),
                        () -> c.particleAura = !c.particleAura, null);
                addToggle("pkill", () -> "On Kill: " + onOff(c.particleOnKill),
                        () -> c.particleOnKill = !c.particleOnKill, null);
                addAction("pclear", () -> "Clear Particles", CustomParticleEngine::clear, null);
            }
            default -> { // VISUAL EXTRA
                addToggle("ripple", () -> "Ripple: " + onOff(c.enableRipple),
                        () -> c.enableRipple = !c.enableRipple, null);
                addToggle("ghost", () -> "Ghost Echo: " + onOff(c.enableGhostEcho),
                        () -> c.enableGhostEcho = !c.enableGhostEcho, null);
                addToggle("combo", () -> "Combo Sys: " + onOff(c.enableCombo),
                        () -> c.enableCombo = !c.enableCombo, null);
                addToggle("hud", () -> "HUD: " + onOff(c.showHud),
                        () -> c.showHud = !c.showHud, null);
                addStep("maxarr", () -> "Max Arrows: " + c.maxArrows,
                        () -> c.maxArrows = Math.min(200, c.maxArrows + 10),
                        () -> c.maxArrows = Math.max(20, c.maxArrows - 10),
                        d -> c.maxArrows = (int) Math.max(20, Math.min(200, c.maxArrows + (d > 0 ? 10 : -10))),
                        null);
                addToggle("lowfps", () -> "LowFPS Reduce: " + onOff(c.reduceParticlesWhenLowFps),
                        () -> c.reduceParticlesWhenLowFps = !c.reduceParticlesWhenLowFps, null);
            }
        }
        layoutButtons();
    }

    private String onOff(boolean v) { return v ? "§aON" : "§cOFF"; }

    private void addToggle(String id, Supplier<String> label, Runnable toggle, String kb) {
        buttons.add(new Btn(id, BtnType.TOGGLE, label, toggle, toggle, null, kb));
    }

    private void addCycle(String id, Supplier<String> label, Runnable next, Runnable prev, String kb) {
        buttons.add(new Btn(id, BtnType.CYCLE, label, next, prev, null, kb));
    }

    private void addStep(String id, Supplier<String> label, Runnable up, Runnable down,
                         Consumer<Double> scroll, String kb) {
        buttons.add(new Btn(id, BtnType.STEP, label, up, down, scroll, kb));
    }

    private void addAction(String id, Supplier<String> label, Runnable act, String kb) {
        buttons.add(new Btn(id, BtnType.ACTION, label, act, act, null, kb));
    }

    private void layoutButtons() {
        // called after panel pos known; positions set in render/init
    }

    @Override
    protected void init() {
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        layoutButtons();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x88000000);

        ModConfig c = cfg();
        int accent = c.accentColor;
        openAnim = Math.min(1f, (System.currentTimeMillis() - openTime) / 220f);
        float ease = c.uiAnimPreset != null ? c.uiAnimPreset.evaluate(openAnim) : openAnim;

        int x = panelX;
        int y = panelY + (int) ((1f - ease) * 20);

        // Shadow + body
        ctx.fill(x + 4, y + 6, x + panelW + 3, y + panelH + 4, 0x55000000);
        ctx.fill(x, y, x + panelW, y + panelH, 0xDD0E0E16);
        ctx.fill(x, y, x + panelW, y + 2, accent);

        ctx.drawText(textRenderer, "§lArrowClickFX", x + 12, y + 10, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Buttons + Binds", x + 12, y + 22, 0xFF888888, false);

        // Page tabs
        String[] pages = {"Core", "Swarm", "Combat", "FX", "Visual"};
        int tx = x + 12;
        for (int i = 0; i < pages.length; i++) {
            boolean on = page == i;
            int col = on ? accent : 0xFF666666;
            ctx.drawText(textRenderer, pages[i], tx, y + 38, col, on);
            if (on) ctx.fill(tx, y + 48, tx + textRenderer.getWidth(pages[i]), y + 50, accent);
            tx += textRenderer.getWidth(pages[i]) + 14;
        }

        // Buttons grid
        int by = y + 58;
        float time = (System.currentTimeMillis() % 100000) / 1000f;
        // Spotlight center = mouse
        for (int i = 0; i < buttons.size(); i++) {
            Btn b = buttons.get(i);
            b.x = x + 12;
            b.y = by + i * (btnH + btnGap);
            b.w = panelW - 24;
            b.h = btnH;

            boolean hovered = mouseX >= b.x && mouseX <= b.x + b.w && mouseY >= b.y && mouseY <= b.y + b.h;
            b.hover = AnimationEngine.lerp(b.hover, hovered ? 1f : 0f, 0.25f);
            if (b.pulse > 0) b.pulse = Math.max(0f, b.pulse - 0.08f);

            // Distance spotlight
            float cx = b.x + b.w / 2f;
            float cy = b.y + b.h / 2f;
            float dist = (float) Math.sqrt((mouseX - cx) * (mouseX - cx) + (mouseY - cy) * (mouseY - cy));
            float spot = Math.max(0f, 1f - dist / 120f) * 0.15f;

            int bgA = (int) (0x55 + b.hover * 40 + spot * 80);
            int bg = (Math.min(255, bgA) << 24) | 0x001A1A28;
            ctx.fill(b.x, b.y, b.x + b.w, b.y + b.h, bg);

            // Border glow
            if (b.hover > 0.05f || b.pulse > 0.05f) {
                int ba = (int) ((b.hover * 0.7f + b.pulse * 0.5f) * 200);
                int bc = (ba << 24) | (accent & 0x00FFFFFF);
                ctx.fill(b.x, b.y, b.x + b.w, b.y + 1, bc);
                ctx.fill(b.x, b.y + b.h - 1, b.x + b.w, b.y + b.h, bc);
                ctx.fill(b.x, b.y, b.x + 1, b.y + b.h, bc);
                ctx.fill(b.x + b.w - 1, b.y, b.x + b.w, b.y + b.h, bc);
            }

            // Label
            String text = b.label.get();
            ctx.drawText(textRenderer, text, b.x + 8, b.y + 7, 0xFFFFFFFF, false);

            // Type hint
            String hint = switch (b.type) {
                case TOGGLE -> "LMB";
                case CYCLE -> "LMB/RMB";
                case STEP -> "LMB/RMB/Wheel";
                case ACTION -> "LMB";
            };
            int hw = textRenderer.getWidth(hint);
            ctx.drawText(textRenderer, "§8" + hint, b.x + b.w - hw - 36, b.y + 7, 0xFF555555, false);

            // Keybind badge
            if (b.keybindId != null) {
                boolean listening = KeybindManager.isListening() && b.keybindId.equals(KeybindManager.listeningId);
                String badge = listening ? "..." : KeybindManager.label(b.keybindId);
                int bw = textRenderer.getWidth(badge) + 6;
                int bx = b.x + b.w - bw - 4;
                int badgeCol = listening ? 0xFFFFAA00 : 0xFF333344;
                ctx.fill(bx, b.y + 4, bx + bw, b.y + b.h - 4, badgeCol);
                ctx.drawText(textRenderer, badge, bx + 3, b.y + 7, listening ? 0xFF000000 : 0xFFCCCCCC, false);
            }
        }

        // Footer
        String footer = KeybindManager.isListening()
                ? "§ePress a key... ESC/DEL to clear"
                : "§7MMB or Shift+LMB on button = bind  |  Wheel on steps";
        ctx.drawText(textRenderer, footer, x + 12, y + panelH - 16, 0xFFAAAAAA, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        // Page tabs
        int x = panelX;
        int y = panelY;
        int tx = x + 12;
        String[] pages = {"Core", "Swarm", "Combat", "FX", "Visual"};
        for (int i = 0; i < pages.length; i++) {
            int tw = textRenderer.getWidth(pages[i]);
            if (mouseX >= tx && mouseX <= tx + tw && mouseY >= y + 38 && mouseY <= y + 50) {
                buildPage(i);
                return true;
            }
            tx += tw + 14;
        }

        boolean shift = Screen.hasShiftDown();

        for (Btn b : buttons) {
            if (mouseX >= b.x && mouseX <= b.x + b.w && mouseY >= b.y && mouseY <= b.y + b.h) {
                // Middle click or Shift+LMB = rebind
                if (button == 2 || (button == 0 && shift)) {
                    if (b.keybindId != null) {
                        KeybindManager.startListening(b.keybindId);
                        b.pulse = 1f;
                    }
                    return true;
                }
                if (button == 0) {
                    b.onLeft.run();
                    b.pulse = 1f;
                    cfg().save();
                    return true;
                }
                if (button == 1) {
                    b.onRight.run();
                    b.pulse = 1f;
                    cfg().save();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (Btn b : buttons) {
            if (b.onScroll != null
                    && mouseX >= b.x && mouseX <= b.x + b.w
                    && mouseY >= b.y && mouseY <= b.y + b.h) {
                b.onScroll.accept(verticalAmount);
                b.pulse = 0.6f;
                cfg().save();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();

        if (KeybindManager.onKeyPressed(keyCode)) {
            return true;
        }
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
