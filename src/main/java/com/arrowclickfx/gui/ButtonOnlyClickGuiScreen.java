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
 * Premium glass settings panel — tabs, spotlight, spring open, theme accent.
 */
public class ButtonOnlyClickGuiScreen extends Screen {

    private final List<SmartButton> buttons = new ArrayList<>();
    private int page = 0;
    private long openTime;
    private float openAnim;
    private int panelX, panelY;
    private final int panelW = 330;
    private final int panelH = 450;
    private final int btnH = 24;
    private final int btnGap = 4;
    private int contentScroll;
    private boolean dragging;
    private double dragOffsetX, dragOffsetY;
    private long lastNs;
    private float pageSlide;
    private float tabGlow;
    private String selectedInfoId;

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
        return v ? "§a● ВКЛ" : "§c○ ВЫКЛ";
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
        contentScroll = 0;
        buttons.clear();
        ModConfig c = cfg();
        switch (p) {
            case 0 -> {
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
                addToggle("font", () -> "Шрифт интерфейса  §b" + (c.uiBoldLabels ? "Bold" : "Classic"),
                        () -> c.uiBoldLabels = !c.uiBoldLabels, null);
                addToggle("glow", () -> "Glow  " + onOff(c.enableGlow),
                        () -> c.enableGlow = !c.enableGlow, null);
                addToggle("trail", () -> "Trail  " + onOff(c.enableTrail),
                        () -> c.enableTrail = !c.enableTrail, null);
                addAction("clear", () -> "§c✕  Clear All FX", () -> {
                    CursorRenderer.clearAll();
                    CustomParticleEngine.clear();
                    CursorSwarmManager.reset();
                }, null);
            }
            case 1 -> {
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
                        () -> c.swarmCount = Math.min(48, c.swarmCount + 1),
                        () -> c.swarmCount = Math.max(1, c.swarmCount - 1),
                        d -> {
                            int step = isShiftHeld() ? 5 : 1;
                            c.swarmCount = (int) Math.max(1, Math.min(48, c.swarmCount + (d > 0 ? step : -step)));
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
                addToggle("magnetitems", () -> "Притягивать предметы  " + onOff(c.magnetItems),
                        () -> c.magnetItems = !c.magnetItems, null);
                addToggle("magnetxp", () -> "Притягивать опыт  " + onOff(c.magnetExperience),
                        () -> c.magnetExperience = !c.magnetExperience, null);
                addWheel("magnetradius", () -> "Радиус магнита  §e" + (int) c.magnetRadius,
                        () -> c.magnetRadius = Math.min(32f, c.magnetRadius + 1f),
                        () -> c.magnetRadius = Math.max(3f, c.magnetRadius - 1f),
                        d -> c.magnetRadius = Math.max(3f, Math.min(32f, c.magnetRadius + (d > 0 ? 1f : -1f))), null);
                addWheel("magnetstrength", () -> "Сила магнита  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.magnetStrength),
                        () -> c.magnetStrength = Math.min(0.8f, c.magnetStrength + 0.05f),
                        () -> c.magnetStrength = Math.max(0.05f, c.magnetStrength - 0.05f),
                        d -> c.magnetStrength = Math.max(0.05f, Math.min(0.8f, c.magnetStrength + (d > 0 ? 0.05f : -0.05f))), null);
                addToggle("magnetnear", () -> "Только рядом  " + onOff(c.magnetOnlyNearby),
                        () -> c.magnetOnlyNearby = !c.magnetOnlyNearby, null);
                addToggle("followbehind", () -> "Рой позади  " + onOff(c.swarmFollowBehind),
                        () -> c.swarmFollowBehind = !c.swarmFollowBehind, null);
                addToggle("compact", () -> "Компактный рой  " + onOff(c.swarmCompactMode),
                        () -> c.swarmCompactMode = !c.swarmCompactMode, null);
                addWheel("cursorscale", () -> "Размер курсоров  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.swarmCursorScale),
                        () -> c.swarmCursorScale = Math.min(1.5f, c.swarmCursorScale + 0.05f),
                        () -> c.swarmCursorScale = Math.max(0.25f, c.swarmCursorScale - 0.05f),
                        d -> c.swarmCursorScale = Math.max(0.25f, Math.min(1.5f, c.swarmCursorScale + (d > 0 ? 0.05f : -0.05f))), null);
                addWheel("orbitradius", () -> "Радиус орбиты  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.swarmOrbitRadius),
                        () -> c.swarmOrbitRadius = Math.min(2.5f, c.swarmOrbitRadius + 0.05f),
                        () -> c.swarmOrbitRadius = Math.max(0.45f, c.swarmOrbitRadius - 0.05f),
                        d -> c.swarmOrbitRadius = Math.max(0.45f, Math.min(2.5f, c.swarmOrbitRadius + (d > 0 ? 0.05f : -0.05f))), null);
                addToggle("forwardbridge", () -> "Строить впереди  " + onOff(c.blueprintForwardBridge),
                        () -> c.blueprintForwardBridge = !c.blueprintForwardBridge, null);
                addWheel("bridgedistance", () -> "Длина дорожки  §e" + c.blueprintBridgeDistance,
                        () -> c.blueprintBridgeDistance = Math.min(5, c.blueprintBridgeDistance + 1),
                        () -> c.blueprintBridgeDistance = Math.max(1, c.blueprintBridgeDistance - 1),
                        d -> c.blueprintBridgeDistance = Math.max(1, Math.min(5, c.blueprintBridgeDistance + (d > 0 ? 1 : -1))), null);
                addWheel("bridgeinterval", () -> "Задержка стройки  §e" + c.blueprintBridgeIntervalTicks + " т.",
                        () -> c.blueprintBridgeIntervalTicks = Math.min(10, c.blueprintBridgeIntervalTicks + 1),
                        () -> c.blueprintBridgeIntervalTicks = Math.max(0, c.blueprintBridgeIntervalTicks - 1),
                        d -> c.blueprintBridgeIntervalTicks = Math.max(0, Math.min(10, c.blueprintBridgeIntervalTicks + (d > 0 ? 1 : -1))), null);
                addToggle("clutchwater", () -> "Автоклатч: вода  " + onOff(c.clutchWaterBucket),
                        () -> c.clutchWaterBucket = !c.clutchWaterBucket, null);
                addToggle("clutchweb", () -> "Автоклатч: паутина  " + onOff(c.clutchCobweb),
                        () -> c.clutchCobweb = !c.clutchCobweb, null);
                addWheel("clutchspeed", () -> "Порог падения  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.clutchTriggerFallSpeed),
                        () -> c.clutchTriggerFallSpeed = Math.min(1.5f, c.clutchTriggerFallSpeed + 0.05f),
                        () -> c.clutchTriggerFallSpeed = Math.max(0.25f, c.clutchTriggerFallSpeed - 0.05f),
                        d -> c.clutchTriggerFallSpeed = Math.max(0.25f, Math.min(1.5f, c.clutchTriggerFallSpeed + (d > 0 ? 0.05f : -0.05f))), null);
                addToggle("parkourjump", () -> "Автопрыжок через блоки  " + onOff(c.parkourAutoJump),
                        () -> c.parkourAutoJump = !c.parkourAutoJump, null);
                addToggle("parkoursprint", () -> "Только при беге  " + onOff(c.parkourSprintOnly),
                        () -> c.parkourSprintOnly = !c.parkourSprintOnly, null);
                addWheel("parkourcooldown", () -> "Задержка прыжка  §e" + c.parkourJumpCooldownTicks + " т.",
                        () -> c.parkourJumpCooldownTicks = Math.min(20, c.parkourJumpCooldownTicks + 1),
                        () -> c.parkourJumpCooldownTicks = Math.max(3, c.parkourJumpCooldownTicks - 1),
                        d -> c.parkourJumpCooldownTicks = Math.max(3, Math.min(20, c.parkourJumpCooldownTicks + (d > 0 ? 1 : -1))), null);
                addToggle("deflect", () -> "Deflector  " + onOff(c.deflectorEnabled),
                        () -> c.deflectorEnabled = !c.deflectorEnabled, null);
                addToggle("echo", () -> "Echo Ghost  " + onOff(c.echoGhostEnabled),
                        () -> c.echoGhostEnabled = !c.echoGhostEnabled, null);
                addAction("echoplay", () -> "§b▶  Replay Echo",
                        () -> EchoGhostReplay.triggerReplay(MinecraftClient.getInstance()), null);
                addToggle("mining", () -> "Автодобыча  " + onOff(c.swarmMiningEnabled),
                        () -> c.swarmMiningEnabled = !c.swarmMiningEnabled, null);
                addWheel("mineradius", () -> "Радиус добычи  §e" + c.swarmMiningRadius,
                        () -> c.swarmMiningRadius = Math.min(12, c.swarmMiningRadius + 1),
                        () -> c.swarmMiningRadius = Math.max(2, c.swarmMiningRadius - 1),
                        d -> c.swarmMiningRadius = (int) Math.max(2, Math.min(12, c.swarmMiningRadius + (d > 0 ? 1 : -1))), null);
                addWheel("mineheight", () -> "Высота поиска  §e" + c.swarmMiningVerticalRange,
                        () -> c.swarmMiningVerticalRange = Math.min(6, c.swarmMiningVerticalRange + 1),
                        () -> c.swarmMiningVerticalRange = Math.max(1, c.swarmMiningVerticalRange - 1),
                        d -> c.swarmMiningVerticalRange = (int) Math.max(1, Math.min(6, c.swarmMiningVerticalRange + (d > 0 ? 1 : -1))), null);
                addToggle("mineclearance", () -> "Не копать у игрока  " + onOff(c.swarmMiningAvoidPlayer),
                        () -> c.swarmMiningAvoidPlayer = !c.swarmMiningAvoidPlayer, null);
                addWheel("mineclearanceradius", () -> "Отступ от игрока  §e" + String.format(java.util.Locale.ROOT, "%.1f", c.swarmMiningPlayerClearance),
                        () -> c.swarmMiningPlayerClearance = Math.min(8f, c.swarmMiningPlayerClearance + 0.5f),
                        () -> c.swarmMiningPlayerClearance = Math.max(1f, c.swarmMiningPlayerClearance - 0.5f),
                        d -> c.swarmMiningPlayerClearance = Math.max(1f, Math.min(8f, c.swarmMiningPlayerClearance + (d > 0 ? 0.5f : -0.5f))), null);
                addToggle("mineores", () -> "Руды  " + onOff(c.swarmMineOres), () -> c.swarmMineOres = !c.swarmMineOres, null);
                addToggle("minelogs", () -> "Дерево  " + onOff(c.swarmMineLogs), () -> c.swarmMineLogs = !c.swarmMineLogs, null);
                addToggle("minestone", () -> "Камень  " + onOff(c.swarmMineStone), () -> c.swarmMineStone = !c.swarmMineStone, null);
                addToggle("mineterrain", () -> "Земля / песок  " + onOff(c.swarmMineTerrain), () -> c.swarmMineTerrain = !c.swarmMineTerrain, null);
                addToggle("minecrops", () -> "Растения  " + onOff(c.swarmMineCrops), () -> c.swarmMineCrops = !c.swarmMineCrops, null);
                addToggle("mineall", () -> "Любые блоки  " + onOff(c.swarmMineAllBlocks), () -> c.swarmMineAllBlocks = !c.swarmMineAllBlocks, null);
            }
            case 2 -> {
                addToggle("combat", () -> "Combat  " + onOff(c.combatEnabled),
                        () -> c.combatEnabled = !c.combatEnabled, "toggle_combat");
                addCycle("prio", () -> "Priority  §c" + c.combatPriority.label,
                        () -> c.combatPriority = c.combatPriority.next(), null);
                addWheel("radius", () -> "Scan Radius  §e" + (int) c.combatScanRadius,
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
                addToggle("dmgnum", () -> "Damage Numbers  " + onOff(c.combatDamageNumbers),
                        () -> c.combatDamageNumbers = !c.combatDamageNumbers, null);
                addAction("pulse", () -> "§c◉  Radar Pulse",
                        com.arrowclickfx.combat.HostileMobScanner::triggerPulse, "radar_pulse");
            }
            case 3 -> {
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
                addToggle("singularityfx", () -> "Гравитационная аномалия  " + onOff(c.singularityVisualEnabled),
                        () -> c.singularityVisualEnabled = !c.singularityVisualEnabled, "singularity_visual");
                addToggle("environmentfx", () -> "Реакция на окружение  " + onOff(c.environmentalResonance),
                        () -> c.environmentalResonance = !c.environmentalResonance, null);
                addToggle("stepaura", () -> "Неоновые следы шагов  " + onOff(c.stepAuraEnabled),
                        () -> c.stepAuraEnabled = !c.stepAuraEnabled, null);
                addToggle("riftfx", () -> "Пространственный след  " + onOff(c.dimensionalRiftEnabled),
                        () -> c.dimensionalRiftEnabled = !c.dimensionalRiftEnabled, null);
                addAction("pclear", () -> "§c✕  Clear Particles", CustomParticleEngine::clear, null);
            }
            case 4 -> {
                addToggle("ripple", () -> "Ripple  " + onOff(c.enableRipple),
                        () -> c.enableRipple = !c.enableRipple, null);
                addToggle("ghost", () -> "Ghost Echo  " + onOff(c.enableGhostEcho),
                        () -> c.enableGhostEcho = !c.enableGhostEcho, null);
                addToggle("combo", () -> "Combo System  " + onOff(c.enableCombo),
                        () -> c.enableCombo = !c.enableCombo, null);
                addToggle("hud", () -> "HUD  " + onOff(c.showHud),
                        () -> c.showHud = !c.showHud, null);
                addWheel("maxarr", () -> "Max Arrows  §a" + c.maxArrows,
                        () -> c.maxArrows = Math.min(200, c.maxArrows + 10),
                        () -> c.maxArrows = Math.max(20, c.maxArrows - 10),
                        d -> c.maxArrows = (int) Math.max(20, Math.min(200, c.maxArrows + (d > 0 ? 10 : -10))),
                        null);
                addToggle("lowfps", () -> "Low FPS Reduce  " + onOff(c.reduceParticlesWhenLowFps),
                        () -> c.reduceParticlesWhenLowFps = !c.reduceParticlesWhenLowFps, null);
                addToggle("audio", () -> "Audio Reactive  " + onOff(c.audioReactive),
                        () -> c.audioReactive = !c.audioReactive, null);
                addWheel("ascension", () -> "Эволюция роя  §dTier " + c.swarmAscensionTier,
                        () -> c.swarmAscensionTier = Math.min(5, c.swarmAscensionTier + 1),
                        () -> c.swarmAscensionTier = Math.max(1, c.swarmAscensionTier - 1),
                        d -> c.swarmAscensionTier = Math.max(1, Math.min(5, c.swarmAscensionTier + (d > 0 ? 1 : -1))), null);
                addToggle("letterbox", () -> "Кино-полосы  " + onOff(c.cinematicLetterbox),
                        () -> c.cinematicLetterbox = !c.cinematicLetterbox, null);
                addToggle("bridge", () -> "Blueprint Assist  " + onOff(c.blueprintAssistEnabled),
                        () -> c.blueprintAssistEnabled = !c.blueprintAssistEnabled, null);
                addToggle("autosave", () -> "Auto-save  " + onOff(Boolean.TRUE.equals(c.autoSaveEnabled)),
                        () -> c.autoSaveEnabled = !Boolean.TRUE.equals(c.autoSaveEnabled), null);
                addWheel("saveinterval", () -> "Save interval  §e" + c.autoSaveIntervalSeconds + "s",
                        () -> c.autoSaveIntervalSeconds = Math.min(600, c.autoSaveIntervalSeconds + 10),
                        () -> c.autoSaveIntervalSeconds = Math.max(5, c.autoSaveIntervalSeconds - 10),
                        d -> c.autoSaveIntervalSeconds = (int) Math.max(5, Math.min(600,
                                c.autoSaveIntervalSeconds + (d > 0 ? 10 : -10))), null);
                addToggle("savesettings", () -> "Сохранять настройки  " + onOff(c.autoSaveSettings),
                        () -> c.autoSaveSettings = !c.autoSaveSettings, null);
                addToggle("savepoints", () -> "Сохранять точки  " + onOff(c.autoSaveActionPoints),
                        () -> c.autoSaveActionPoints = !c.autoSaveActionPoints, null);
                addToggle("saveexit", () -> "Сохранение при выходе  " + onOff(c.autoSaveOnWorldExit),
                        () -> c.autoSaveOnWorldExit = !c.autoSaveOnWorldExit, null);
                addToggle("threatwarn", () -> "Threat alerts  " + onOff(c.threatWarningsEnabled),
                        () -> c.threatWarningsEnabled = !c.threatWarningsEnabled, null);
                addWheel("threatdistance", () -> "Threat radius  §e" + (int) c.threatWarningRadius + "m",
                        () -> c.threatWarningRadius = Math.min(100f, c.threatWarningRadius + 2f),
                        () -> c.threatWarningRadius = Math.max(6f, c.threatWarningRadius - 2f),
                        d -> c.threatWarningRadius = Math.max(6f, Math.min(100f,
                                c.threatWarningRadius + (d > 0 ? 2f : -2f))), null);
            }
            case 5 -> {
                // Help is rendered as a compact guide instead of interactive controls.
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
        ModConfig config = cfg();
        panelX = config.menuX < 0 ? (width - panelW) / 2 : config.menuX;
        panelY = config.menuY < 0 ? (height - panelH) / 2 : config.menuY;
        panelX = Math.max(0, Math.min(width - panelW, panelX));
        panelY = Math.max(0, Math.min(height - panelH, panelY));
    }

    private static double timeSeconds() { return (System.nanoTime() % 100_000_000_000L) / 1_000_000_000.0; }

    private static void panelBody(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + h, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // backdrop blur-ish dim + vignette
        ctx.fill(0, 0, width, height, 0xA6000000);
        ctx.fill(0, 0, width, 40, 0x44000000);
        ctx.fill(0, height - 40, width, height, 0x44000000);

        ModConfig c = cfg();
        int accent = (c.accentColor & 0x00FFFFFF);

        long now = System.nanoTime();
        float dt = AnimationEngine.clampDt((now - lastNs) / 1_000_000_000f);
        lastNs = now;

        openAnim = Math.min(1f, (System.currentTimeMillis() - openTime) / 320f);
        UiAnimationPreset uip = c.uiAnimPreset != null ? c.uiAnimPreset : UiAnimationPreset.APPLE_SPRING;
        float ease = uip.evaluate(openAnim);
        pageSlide = AnimationEngine.lerp(pageSlide, 1f, Math.min(1f, dt * 12f));
        tabGlow = AnimationEngine.lerp(tabGlow, 1f, Math.min(1f, dt * 8f));

        int x = panelX;
        int y = panelY + (int) ((1f - ease) * 28);

        // deep shadow stack
        panelBody(ctx, x + 8, y + 14, panelW, panelH, 0x30000000);
        panelBody(ctx, x + 4, y + 8, panelW, panelH, 0x45000000);
        panelBody(ctx, x + 2, y + 3, panelW, panelH, 0x28000000);

        // glass body
        panelBody(ctx, x, y, panelW, panelH, 0xF2080A12);

        // inner frame line
        ctx.fill(x + 6, y + 6, x + panelW - 6, y + 7, 0x18FFFFFF);
        ctx.fill(x + 6, y + panelH - 7, x + panelW - 6, y + panelH - 6, 0x10FFFFFF);

        // accent header bar + glow
        ctx.fill(x + 3, y, x + panelW - 3, y + 3, 0xFF000000 | accent);
        ctx.fill(x + 3, y + 3, x + panelW - 3, y + 36, 0x22000000 | accent);
        float scan = (float) ((Math.sin(timeSeconds() * 1.8) + 1.0) * 0.5);
        int scanX = x + 8 + (int) (scan * (panelW - 32));
        ctx.fill(scanX, y + 4, scanX + 26, y + 5, 0x8878DFFF);
        ctx.fill(scanX + 4, y + 5, scanX + 22, y + 6, 0x4478DFFF);

        // title block
        ctx.drawText(textRenderer, "§lArrowClickFX", x + 16, y + 12, 0xFFFFFFFF, true);
        String themeName = RussianLocalization.translate(c.masterTheme != null ? c.masterTheme.label : "Custom");
        ctx.drawText(textRenderer, "§8" + themeName, x + 16 + textRenderer.getWidth("ArrowClickFX") + 14, y + 13, 0xFF9AA3B2, false);

        // compact live swarm status chip
        String swarmStatus = "● " + CursorSwarmManager.getAlive() + " CURSORS";
        int sw = textRenderer.getWidth(swarmStatus) + 12;
        int sx = x + panelW - sw - 56;
        ctx.fill(sx, y + 11, sx + sw, y + 23, 0x5520A0B8);
        ctx.drawText(textRenderer, swarmStatus, sx + 6, y + 13, 0xFF8FEAFF, false);

        // version chip
        String ver = "v1.9";
        int vw = textRenderer.getWidth(ver) + 10;
        int vx = x + panelW - vw - 14;
        ctx.fill(vx, y + 11, vx + vw, y + 23, 0x55101820);
        ctx.drawText(textRenderer, ver, vx + 5, y + 13, 0xFF7A8494, false);

        // tabs as premium pills
        String[] pages = {"Главн.", "Рой", "Бой", "FX", "Вид", "Пом."};
        int tx = x + 14;
        int pillY = y + 44;
        for (int i = 0; i < pages.length; i++) {
            boolean on = page == i;
            int pw = textRenderer.getWidth(pages[i]) + 18;
            if (on) {
                // filled pill + soft outer glow
                ctx.fill(tx - 1, pillY - 1, tx + pw + 1, pillY + 15, 0x44000000 | accent);
                ctx.fill(tx, pillY, tx + pw, pillY + 14, 0xFF000000 | accent);
                ctx.drawText(textRenderer, pages[i], tx + 9, pillY + 3, 0xFF0A0C10, false);
            } else {
                ctx.fill(tx, pillY, tx + pw, pillY + 14, 0x33141A24);
                ctx.drawText(textRenderer, pages[i], tx + 9, pillY + 3, 0xFF9AA3B2, false);
            }
            tx += pw + 7;
        }

        // separator under tabs
        ctx.fill(x + 14, y + 64, x + panelW - 14, y + 65, 0x22FFFFFF);
        ctx.fill(x + 14, y + 65, x + panelW - 14, y + 66, 0x0A000000 | accent);

        float time = (System.currentTimeMillis() % 100000) / 1000f;
        int by = y + 74;
        int slideX = (int) ((1f - pageSlide) * 18);
        int maxY = y + panelH - 34;
        ctx.enableScissor(x + 8, by, x + panelW - 8, maxY);
        for (int i = 0; i < buttons.size(); i++) {
            SmartButton b = buttons.get(i);
            b.x = x + 14 + slideX;
            b.y = by + i * (btnH + btnGap) - contentScroll;
            b.w = panelW - 28;
            b.h = btnH;
            if (b.y + b.h < by || b.y > maxY) continue;
            boolean hovered = b.contains(mouseX, mouseY);
            b.update(dt, hovered);
            b.render(ctx, textRenderer, accent, mouseX, mouseY, time);
        }
        ctx.disableScissor();

        if (selectedInfoId != null) {
            String info = RussianLocalization.info(selectedInfoId);
            int anchorY = y + 78;
            for (SmartButton button : buttons) {
                if (button.id.equals(selectedInfoId)) { anchorY = button.y; break; }
            }
            int boxW = 224;
            int boxX = x + panelW + 8;
            if (boxX + boxW > width - 4) boxX = x - boxW - 8;
            boxX = Math.max(4, boxX);
            int boxY = Math.max(4, Math.min(height - 70, anchorY));
            ctx.fill(boxX, boxY, boxX + boxW, boxY + 66, 0xF0182232);
            ctx.fill(boxX, boxY, boxX + boxW, boxY + 1, 0xFF78B8FF);
            ctx.drawText(textRenderer, "§bⓘ  ЧТО ЭТО ДЕЛАЕТ?", boxX + 8, boxY + 6, 0xFFB9D7FF, false);
            int split = Math.min(34, info.length());
            int splitAt = info.lastIndexOf(" ", split);
            if (splitAt < 12) splitAt = split;
            ctx.drawText(textRenderer, info.substring(0, splitAt), boxX + 8, boxY + 20, 0xFFE0E7F0, false);
            if (splitAt < info.length()) {
                int secondEnd = Math.min(info.length(), splitAt + 35);
                int secondSplit = info.lastIndexOf(" ", secondEnd);
                if (secondSplit <= splitAt) secondSplit = secondEnd;
                ctx.drawText(textRenderer, info.substring(splitAt + 1, secondSplit), boxX + 8, boxY + 33, 0xFFE0E7F0, false);
                if (secondSplit < info.length()) {
                    int thirdEnd = Math.min(info.length(), secondSplit + 35);
                    ctx.drawText(textRenderer, info.substring(secondSplit + 1, thirdEnd), boxX + 8, boxY + 46, 0xFFE0E7F0, false);
                }
            }
        }

        if (page == 5) {
            String[] helpLines = {
                    "БЫСТРЫЙ СТАРТ",
                    "F9  Включить или выключить рой",
                    "F10  Отправить помощников / вернуть",
                    "INSERT  Добавить точку прицела",
                    "DELETE  Переключить работу с точками",
                    "ПРАВЫЙ SHIFT  Открыть или закрыть меню",
                    "ПРАВЫЙ ALT  Сменить визуальный пресет",
                    "ПРАВЫЙ CTRL  Очистить временные эффекты",
                    "F8  Включить или выключить кинорежим",
                    "",
                    "МЫШЬ",
                    "ЛКМ  Включить или изменить функцию",
                    "ПКМ  Дополнительное действие",
                    "СКМ  Назначить клавишу",
                    "Колесо  Изменить значение",
                    "Shift + колесо  Быстрое изменение",
                    "",
                    "СОХРАНЕНИЕ",
                    "Настройки и точки сохраняются автоматически",
                    "При выходе из мира также выполняется сохранение",
                    "Файлы находятся в .minecraft/config"
            };
            int helpY = y + 78;
            for (int i = 0; i < helpLines.length; i++) {
                String line = helpLines[i];
                if (line.isEmpty()) {
                    helpY += 5;
                    continue;
                }
                boolean heading = i == 0 || i == 9 || i == 16;
                if (heading) {
                    ctx.drawText(textRenderer, line, x + 20, helpY, 0xFFB8C8E8, true);
                } else {
                    ctx.drawText(textRenderer, line, x + 20, helpY, 0xFFD4D9E4, false);
                }
                helpY += 13;
            }
        }

        // footer bar
        ctx.fill(x + 3, y + panelH - 26, x + panelW - 3, y + panelH - 3, 0x66060A10);
        ctx.fill(x + 14, y + panelH - 26, x + panelW - 14, y + panelH - 25, 0x14FFFFFF);
        String footer = KeybindRegistry.isListening()
                ? "§e●  Нажми клавишу…   ESC / DEL — очистить"
                : "§8СКМ — клавиша  ·  Колесо — настройка  ·  ESC — закрыть";
        ctx.drawText(textRenderer, footer, x + 16, y + panelH - 17, 0xFFB0B8C4, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        int x = panelX;
        int y = panelY;
        if (button == 0 && mouseY >= y + 4 && mouseY <= y + 36
                && mouseX >= x && mouseX <= x + panelW) {
            dragging = true;
            dragOffsetX = mouseX - panelX;
            dragOffsetY = mouseY - panelY;
            return true;
        }
        int tx = x + 14;
        String[] pages = {"Старт", "Рой", "Модуль", "Эффекты", "Вид", "Помощь"};
        for (int i = 0; i < pages.length; i++) {
            int pw = textRenderer.getWidth(pages[i]) + 18;
            if (mouseX >= tx && mouseX <= tx + pw && mouseY >= y + 42 && mouseY <= y + 60) {
                buildPage(i);
                selectedInfoId = null;
                return true;
            }
            tx += pw + 7;
        }

        boolean shift = isShiftHeld();
        for (SmartButton b : buttons) {
            if (b.y < y + 70 || b.y + b.h > y + panelH - 30 || !b.contains(mouseX, mouseY)) continue;
            if (button == 0 && mouseX >= b.x + b.w - 21) {
                selectedInfoId = b.id;
                return true;
            }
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
            if (b.onWheel != null && b.y >= panelY + 70 && b.y + b.h <= panelY + panelH - 30
                    && b.contains(mouseX, mouseY)) {
                b.scroll(verticalAmount);
                cfg().save();
                return true;
            }
        }
        if (mouseX >= panelX && mouseX <= panelX + panelW
                && mouseY >= panelY + 70 && mouseY <= panelY + panelH - 30) {
            int viewport = panelH - 108;
            int maxScroll = Math.max(0, buttons.size() * (btnH + btnGap) - viewport);
            contentScroll = Math.max(0, Math.min(maxScroll,
                    contentScroll - (int) (verticalAmount * (btnH + btnGap) * 3)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (dragging && click.button() == 0) {
            panelX = Math.max(0, Math.min(width - panelW, (int) (click.x() - dragOffsetX)));
            panelY = Math.max(0, Math.min(height - panelH, (int) (click.y() - dragOffsetY)));
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging && click.button() == 0) {
            dragging = false;
            cfg().menuX = panelX;
            cfg().menuY = panelY;
            cfg().save();
            return true;
        }
        return super.mouseReleased(click);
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
