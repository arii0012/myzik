package com.arrowclickfx.gui;

import com.arrowclickfx.anim.AnimationEngine;
import com.arrowclickfx.anim.UiAnimationPreset;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.config.ProfileManager;
import com.arrowclickfx.input.KeybindRegistry;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.swarm.SwarmEvolutionSystem;
import com.arrowclickfx.swarm.SwarmVisualForm;
import com.arrowclickfx.swarm.EchoGhostReplay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.util.Identifier;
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
    private int panelW = 560;
    private int panelH = 440;
    private final int btnH = 28;
    private final int btnGap = 7;
    private float contentScroll;
    private float targetScroll;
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

    private static Text uiText(String value) {
        return Text.literal(value).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("minecraft", "uniform"))));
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
        page = Math.max(0, Math.min(9, p));
        pageSlide = 0f;
        contentScroll = 0f;
        targetScroll = 0f;
        buttons.clear();
        ModConfig c = cfg();
        switch (page) {
            case 0 -> {
                addToggle("enabled", () -> "Мод  " + onOff(c.enabled),
                        () -> c.enabled = !c.enabled, "toggle_mod");
                addToggle("swarm", () -> "Курсоры  " + onOff(c.swarmEnabled),
                        () -> { c.swarmEnabled = !c.swarmEnabled; if (!c.swarmEnabled) CursorSwarmManager.reset(); },
                        "toggle_swarm");
                addToggle("visuals", () -> "Свечение и эффекты  " + onOff(c.showVisuals),
                        () -> c.showVisuals = !c.showVisuals, "toggle_visuals");
                addCycle("theme", () -> "Цветовая тема  §b" + safe(c.masterTheme != null ? c.masterTheme.label : "?"),
                        () -> { if (c.masterTheme != null) { c.masterTheme = c.masterTheme.next(); c.applyMasterTheme(); } }, null);
                addToggle("autosave", () -> "Автосохранение  " + onOff(Boolean.TRUE.equals(c.autoSaveEnabled)),
                        () -> c.autoSaveEnabled = !Boolean.TRUE.equals(c.autoSaveEnabled), null);
                addAction("saveNow", () -> "§aСохранить настройки сейчас",
                        () -> { com.arrowclickfx.client.AutoSaveManager.saveEverythingNow(); }, null);
            }
            case 1 -> {
                addCycle("formation", () -> "Режим роя  §b" + (c.swarmFormation != null ? c.swarmFormation.label : "Рядом со мной"),
                        () -> {
                            // Explicit formation selection takes precedence over the
                            // legacy follow-behind toggle, which otherwise masks every mode.
                            c.swarmFollowBehind = false;
                            c.swarmFormation = (c.swarmFormation == null
                                    ? com.arrowclickfx.swarm.SwarmFormation.ORBIT : c.swarmFormation.next());
                        }, null);
                addWheel("count", () -> "Количество курсоров  §a" + c.swarmCount,
                        () -> c.swarmCount = Math.min(250, c.swarmCount + 1),
                        () -> c.swarmCount = Math.max(1, c.swarmCount - 1),
                        d -> { int step = isShiftHeld() ? 5 : 1;
                            c.swarmCount = Math.max(1, Math.min(250, c.swarmCount + (d > 0 ? step : -step))); }, null);
                addCycle("vstyle", () -> "Внешний вид  §d" + (c.swarmVisualStyle != null ? c.swarmVisualStyle.label : "?"),
                        () -> { if (c.swarmVisualStyle != null) c.swarmVisualStyle = c.swarmVisualStyle.next(); }, null);
                addCycle("visualForm", () -> "Форма роя  §d" + (c.swarmVisualForm != null ? c.swarmVisualForm.label : "Объёмные курсоры"),
                        () -> { if (c.swarmVisualForm == null) c.swarmVisualForm = SwarmVisualForm.TRUE_3D;
                            else c.swarmVisualForm = c.swarmVisualForm.next(); }, null);
                addCycle("evolutionStage", () -> {
                            if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.isCreative())
                                return "Стадия в креативе  §6" + SwarmEvolutionSystem.Stage.values()[c.swarmCreativeStage].label;
                            return "Эволюция  §b" + SwarmEvolutionSystem.getStage(MinecraftClient.getInstance()).label
                                    + "  §7• XP " + SwarmEvolutionSystem.getXp();
                        },
                        () -> {
                            MinecraftClient mc = MinecraftClient.getInstance();
                            if (mc.player != null && mc.player.isCreative()) {
                                c.swarmCreativeStage = (c.swarmCreativeStage + 1) % 5;
                                SwarmEvolutionSystem.setCreativeStage(c.swarmCreativeStage);
                                c.save();
                            } else if (mc.player != null) {
                                mc.player.sendMessage(Text.literal("§bArrowClickFX §7• §fXP: " + SwarmEvolutionSystem.getXp()
                                        + " §7| Убийства: " + SwarmEvolutionSystem.getKills()
                                        + " §7| Блоки: " + SwarmEvolutionSystem.getBlocks()
                                        + " §7| Расчётная мощь стадии: " + SwarmEvolutionSystem.getDisplayedDamage(mc)), true);
                            }
                        }, null);
                addWheel("cursorscale", () -> "Размер курсоров  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.swarmCursorScale),
                        () -> c.swarmCursorScale = Math.min(1.5f, c.swarmCursorScale + 0.05f),
                        () -> c.swarmCursorScale = Math.max(0.25f, c.swarmCursorScale - 0.05f),
                        d -> c.swarmCursorScale = Math.max(0.25f, Math.min(1.5f, c.swarmCursorScale + (d > 0 ? 0.05f : -0.05f))), null);
                addToggle("mirrorFollow", () -> "Повторять мои движения позади  " + onOff(c.swarmFollowBehind),
                        () -> c.swarmFollowBehind = !c.swarmFollowBehind, null);
                addWheel("orbitRadius", () -> "Расстояние от меня  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.swarmOrbitRadius),
                        () -> c.swarmOrbitRadius = Math.min(2.5f, c.swarmOrbitRadius + 0.05f),
                        () -> c.swarmOrbitRadius = Math.max(0.45f, c.swarmOrbitRadius - 0.05f),
                        d -> c.swarmOrbitRadius = Math.max(0.45f, Math.min(2.5f, c.swarmOrbitRadius + (d > 0 ? 0.05f : -0.05f))), null);
            }
            case 2 -> {
                addToggle("combat", () -> "Помощь против мобов  " + onOff(c.combatEnabled),
                        () -> c.combatEnabled = !c.combatEnabled, "toggle_combat");
                addToggle("mining", () -> "Автодобыча  " + onOff(c.swarmMiningEnabled),
                        () -> c.swarmMiningEnabled = !c.swarmMiningEnabled, null);
                addToggle("mineores", () -> "В первую очередь руды  " + onOff(c.swarmMineOres),
                        () -> c.swarmMineOres = !c.swarmMineOres, null);
                addToggle("manualOrders", () -> "Только по моим командам  " + onOff(c.swarmManualOrdersOnly),
                        () -> c.swarmManualOrdersOnly = !c.swarmManualOrdersOnly, null);
                addToggle("autoAttack", () -> "Автоматически выбирать мобов  " + onOff(c.swarmAutoAttack),
                        () -> c.swarmAutoAttack = !c.swarmAutoAttack, null);
                addToggle("autoMine", () -> "Самостоятельно искать блоки  " + onOff(c.swarmAutoMine),
                        () -> c.swarmAutoMine = !c.swarmAutoMine, null);
                addToggle("defendPlayer", () -> "Защищать меня от агрессоров  " + onOff(c.swarmDefendPlayer),
                        () -> c.swarmDefendPlayer = !c.swarmDefendPlayer, null);
                addAction("assignTarget", () -> "§b⌖ Назначить цель под прицелом",
                        () -> {
                            boolean assigned = CursorSwarmManager.assignCrosshairTarget(MinecraftClient.getInstance());
                            MinecraftClient client = MinecraftClient.getInstance();
                            if (client.player != null) client.player.sendMessage(Text.literal(assigned
                                    ? "§b[Рой] §fЦель назначена" : "§e[Рой] §fНаведи прицел на моба или доступный блок"), true);
                        }, null);
                addAction("clearTarget", () -> "§c× Сбросить назначенную цель",
                        CursorSwarmManager::clearAssignedTarget, null);
                addWheel("radius", () -> "Обнаружение мобов  §e" + (int) c.combatScanRadius,
                        () -> c.combatScanRadius = Math.min(32, c.combatScanRadius + 1),
                        () -> c.combatScanRadius = Math.max(6, c.combatScanRadius - 1),
                        d -> c.combatScanRadius = (float) Math.max(6, Math.min(32, c.combatScanRadius + (d > 0 ? 1 : -1))), null);
            }
            case 3 -> {
                addToggle("bridge", () -> "Помощник строительства  " + onOff(c.blueprintAssistEnabled),
                        () -> c.blueprintAssistEnabled = !c.blueprintAssistEnabled, null);
                addToggle("placeOnOrder", () -> "Ставить блоки только по команде  " + onOff(!c.autoPlace),
                        () -> c.autoPlace = !c.autoPlace, null);
                addToggle("manualPlace", () -> "Разрешить помощь со строительством  " + onOff(c.canPlaceBlocks),
                        () -> c.canPlaceBlocks = !c.canPlaceBlocks, null);
                addToggle("clutchwater", () -> "Спасение водой  " + onOff(c.clutchWaterBucket),
                        () -> c.clutchWaterBucket = !c.clutchWaterBucket, null);
                addToggle("clutchweb", () -> "Спасение паутиной  " + onOff(c.clutchCobweb),
                        () -> c.clutchCobweb = !c.clutchCobweb, null);
                addWheel("clutchspeed", () -> "Скорость срабатывания  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.clutchTriggerFallSpeed),
                        () -> c.clutchTriggerFallSpeed = Math.min(1.5f, c.clutchTriggerFallSpeed + 0.05f),
                        () -> c.clutchTriggerFallSpeed = Math.max(0.25f, c.clutchTriggerFallSpeed - 0.05f),
                        d -> c.clutchTriggerFallSpeed = Math.max(0.25f, Math.min(1.5f, c.clutchTriggerFallSpeed + (d > 0 ? 0.05f : -0.05f))), null);
                addToggle("deflect", () -> "Защитный купол  " + onOff(c.deflectorEnabled),
                        () -> c.deflectorEnabled = !c.deflectorEnabled, null);
                addToggle("threatwarn", () -> "Радар угроз  " + onOff(c.threatWarningsEnabled),
                        () -> c.threatWarningsEnabled = !c.threatWarningsEnabled, null);
                addWheel("threatdistance", () -> "Радиус радара  §e" + (int) c.threatWarningRadius + "м",
                        () -> c.threatWarningRadius = Math.min(100f, c.threatWarningRadius + 2f),
                        () -> c.threatWarningRadius = Math.max(6f, c.threatWarningRadius - 2f),
                        d -> c.threatWarningRadius = Math.max(6f, Math.min(100f, c.threatWarningRadius + (d > 0 ? 2f : -2f))), null);
            }
            case 4 -> {
                addToggle("magnet", () -> "Магнит роя  " + onOff(c.swarmMagnetEnabled),
                        () -> c.swarmMagnetEnabled = !c.swarmMagnetEnabled, null);
                addToggle("magnetitems", () -> "Предметы  " + onOff(c.magnetItems),
                        () -> c.magnetItems = !c.magnetItems, null);
                addToggle("magnetxp", () -> "Сферы опыта  " + onOff(c.magnetExperience),
                        () -> c.magnetExperience = !c.magnetExperience, null);
                addWheel("magnetradius", () -> "Радиус притяжения  §e" + (int) c.magnetRadius,
                        () -> c.magnetRadius = Math.min(32f, c.magnetRadius + 1f),
                        () -> c.magnetRadius = Math.max(3f, c.magnetRadius - 1f),
                        d -> c.magnetRadius = Math.max(3f, Math.min(32f, c.magnetRadius + (d > 0 ? 1f : -1f))), null);
                addWheel("magnetstrength", () -> "Сила притяжения  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.magnetStrength),
                        () -> c.magnetStrength = Math.min(0.8f, c.magnetStrength + 0.05f),
                        () -> c.magnetStrength = Math.max(0.05f, c.magnetStrength - 0.05f),
                        d -> c.magnetStrength = Math.max(0.05f, Math.min(0.8f, c.magnetStrength + (d > 0 ? 0.05f : -0.05f))), null);
                addToggle("magnetnear", () -> "Только ближайшие  " + onOff(c.magnetOnlyNearby),
                        () -> c.magnetOnlyNearby = !c.magnetOnlyNearby, null);
            }
            case 5 -> {
                addToggle("lift", () -> "Временный полёт роя  " + onOff(c.swarmLiftEnabled),
                        () -> c.swarmLiftEnabled = !c.swarmLiftEnabled, null);
                addAction("liftactivate", () -> "§b↑  Активировать подъём  §8[" + KeybindRegistry.label("swarm_lift") + "]",
                        () -> com.arrowclickfx.swarm.SwarmLiftAssist.activate(MinecraftClient.getInstance()), "swarm_lift");
                addWheel("liftduration", () -> "Время подъёма  §e" + (c.swarmLiftDurationTicks / 20) + "с",
                        () -> c.swarmLiftDurationTicks = Math.min(160, c.swarmLiftDurationTicks + 5),
                        () -> c.swarmLiftDurationTicks = Math.max(20, c.swarmLiftDurationTicks - 5),
                        d -> c.swarmLiftDurationTicks = Math.max(20, Math.min(160, c.swarmLiftDurationTicks + (d > 0 ? 5 : -5))), null);
                addWheel("glideduration", () -> "Время снижения  §e" + (c.swarmGlideDurationTicks / 20) + "с",
                        () -> c.swarmGlideDurationTicks = Math.min(180, c.swarmGlideDurationTicks + 5),
                        () -> c.swarmGlideDurationTicks = Math.max(20, c.swarmGlideDurationTicks - 5),
                        d -> c.swarmGlideDurationTicks = Math.max(20, Math.min(180, c.swarmGlideDurationTicks + (d > 0 ? 5 : -5))), null);
                addWheel("liftpower", () -> "Сила подъёма  §e" + String.format(java.util.Locale.ROOT, "%.2f", c.swarmLiftPower),
                        () -> c.swarmLiftPower = Math.min(0.28f, c.swarmLiftPower + 0.01f),
                        () -> c.swarmLiftPower = Math.max(0.08f, c.swarmLiftPower - 0.01f),
                        d -> c.swarmLiftPower = Math.max(0.08f, Math.min(0.28f, c.swarmLiftPower + (d > 0 ? 0.01f : -0.01f))), null);
                addWheel("liftcooldown", () -> "Перезарядка  §e" + (c.swarmLiftCooldownTicks / 20) + "с",
                        () -> c.swarmLiftCooldownTicks = Math.min(600, c.swarmLiftCooldownTicks + 20),
                        () -> c.swarmLiftCooldownTicks = Math.max(60, c.swarmLiftCooldownTicks - 20),
                        d -> c.swarmLiftCooldownTicks = Math.max(60, Math.min(600, c.swarmLiftCooldownTicks + (d > 0 ? 20 : -20))), null);
            }
            case 6 -> {
                addCycle("sceneSlot", () -> "Визуальная сцена  §b" + (c.sceneSlot + 1) + "/3",
                        () -> c.sceneSlot = (c.sceneSlot + 1) % 3, null);
                addAction("sceneSave", () -> "§aСохранить визуальную сцену",
                        () -> com.arrowclickfx.config.ScenePresetManager.save(c.sceneSlot), null);
                addToggle("worldProfiles", () -> "Автопрофили миров  " + onOff(c.worldProfilesEnabled),
                        () -> c.worldProfilesEnabled = !c.worldProfilesEnabled, null);
                addAction("sceneLoad", () -> "§eЗагрузить визуальную сцену  §7(" +
                                (com.arrowclickfx.config.ScenePresetManager.exists(c.sceneSlot) ? "сохранена" : "пусто") + ")",
                        () -> com.arrowclickfx.config.ScenePresetManager.load(c.sceneSlot), null);
                addAction("particleLab", () -> "§dОткрыть Particle Laboratory",
                        () -> MinecraftClient.getInstance().setScreen(new ParticleLabScreen(this)), null);
                addToggle("parts", () -> "Частицы  " + onOff(c.particlesEnabled),
                        () -> c.particlesEnabled = !c.particlesEnabled, "toggle_particles");
                addCycle("shape", () -> "Форма частиц  §b" + safe(c.particleShape != null ? c.particleShape.label : "?"),
                        () -> { if (c.particleShape != null) c.particleShape = c.particleShape.next(); }, null);
                addCycle("phys", () -> "Физика частиц  §e" + safe(c.particlePhysics != null ? c.particlePhysics.label : "?"),
                        () -> { if (c.particlePhysics != null) c.particlePhysics = c.particlePhysics.next(); }, null);
                addCycle("amount", () -> "Количество частиц  §a" + safe(c.particleAmount != null ? c.particleAmount.label : "?"),
                        () -> { if (c.particleAmount != null) c.particleAmount = c.particleAmount.next(); }, null);
                addCycle("pcolor", () -> "Цвет частиц  §d" + safe(c.particleColorMode != null ? c.particleColorMode.label : "?"),
                        () -> { if (c.particleColorMode != null) c.particleColorMode = c.particleColorMode.next(); }, null);
                addToggle("pclick", () -> "Частицы при клике  " + onOff(c.particleOnClick),
                        () -> c.particleOnClick = !c.particleOnClick, null);
                addToggle("paura", () -> "Частицы движения  " + onOff(c.particleAura),
                        () -> c.particleAura = !c.particleAura, null);
                addToggle("pkill", () -> "Частицы игровых событий  " + onOff(c.particleOnKill),
                        () -> c.particleOnKill = !c.particleOnKill, null);
                addToggle("lowfps", () -> "Снижать эффекты при низком FPS  " + onOff(c.reduceParticlesWhenLowFps),
                        () -> c.reduceParticlesWhenLowFps = !c.reduceParticlesWhenLowFps, null);
                addWheel("lowfpsthreshold", () -> "Порог оптимизации  §e" + c.lowFpsThreshold + " FPS",
                        () -> c.lowFpsThreshold = Math.min(120, c.lowFpsThreshold + 5),
                        () -> c.lowFpsThreshold = Math.max(20, c.lowFpsThreshold - 5),
                        d -> c.lowFpsThreshold = Math.max(20, Math.min(120, c.lowFpsThreshold + (d > 0 ? 5 : -5))), null);
                addToggle("audio", () -> "Реакция на звук  " + onOff(c.audioReactive),
                        () -> c.audioReactive = !c.audioReactive, null);
                addToggle("ripple", () -> "Волны клика  " + onOff(c.enableRipple),
                        () -> c.enableRipple = !c.enableRipple, null);
                addToggle("ghost", () -> "Призрачное эхо  " + onOff(c.enableGhostEcho),
                        () -> c.enableGhostEcho = !c.enableGhostEcho, null);
                addToggle("combo", () -> "Комбо-эффекты  " + onOff(c.enableCombo),
                        () -> c.enableCombo = !c.enableCombo, null);
                addToggle("hud", () -> "Показывать HUD  " + onOff(c.showHud),
                        () -> c.showHud = !c.showHud, null);
                addWheel("hudx", () -> "Позиция HUD X  §b" + c.hudX,
                        () -> c.hudX = Math.min(3000, c.hudX + 5),
                        () -> c.hudX = Math.max(0, c.hudX - 5),
                        d -> c.hudX = Math.max(0, Math.min(3000, c.hudX + (d > 0 ? 5 : -5))), null);
                addWheel("hudy", () -> "Позиция HUD Y  §b" + c.hudY,
                        () -> c.hudY = Math.min(3000, c.hudY + 5),
                        () -> c.hudY = Math.max(0, c.hudY - 5),
                        d -> c.hudY = Math.max(0, Math.min(3000, c.hudY + (d > 0 ? 5 : -5))), null);
                addToggle("showcps", () -> "HUD: клики в секунду  " + onOff(c.showCps),
                        () -> c.showCps = !c.showCps, null);
                addToggle("showperf", () -> "HUD: статистика  " + onOff(c.showPerformanceStats),
                        () -> c.showPerformanceStats = !c.showPerformanceStats, null);
                addToggle("hudfps", () -> "Виджет HUD: FPS  " + onOff(c.hudWidgetFps),
                        () -> c.hudWidgetFps = !c.hudWidgetFps, null);
                addToggle("hudcps", () -> "Виджет HUD: CPS  " + onOff(c.hudWidgetCps),
                        () -> c.hudWidgetCps = !c.hudWidgetCps, null);
                addToggle("hudcombo", () -> "Виджет HUD: комбо  " + onOff(c.hudWidgetCombo),
                        () -> c.hudWidgetCombo = !c.hudWidgetCombo, null);
                addToggle("hudswarm", () -> "Виджет HUD: рой  " + onOff(c.hudWidgetSwarm),
                        () -> c.hudWidgetSwarm = !c.hudWidgetSwarm, null);
                addToggle("hudradar", () -> "Виджет HUD: радар  " + onOff(c.hudWidgetRadar),
                        () -> c.hudWidgetRadar = !c.hudWidgetRadar, null);
                addWheel("hudscale", () -> "Масштаб HUD  §b" + Math.round(c.hudScale * 100) + "%",
                        () -> c.hudScale = Math.min(1.60f, c.hudScale + 0.05f),
                        () -> c.hudScale = Math.max(0.65f, c.hudScale - 0.05f),
                        d -> c.hudScale = Math.max(0.65f, Math.min(1.60f, c.hudScale + (d > 0 ? 0.05f : -0.05f))), null);
                addAction("hudEditor", () -> "§bОткрыть редактор HUD (перетаскивание)",
                        () -> MinecraftClient.getInstance().setScreen(new HUDLayoutEditorScreen(this)), null);
                addAction("timelineStudio", () -> "§dОткрыть Timeline Studio — визуальная шкала",
                        () -> MinecraftClient.getInstance().setScreen(new TimelineStudioScreen(this)), null);
                addAction("timelineAdd", () -> "§aTimeline: добавить событие (" +
                                com.arrowclickfx.timeline.EffectTimeline.cueCount() + "/8)",
                        com.arrowclickfx.timeline.EffectTimeline::addCue, null);
                addWheel("timelineDelay", () -> "Задержка последнего события  §e" +
                                com.arrowclickfx.timeline.EffectTimeline.lastDelayTicks() + " тиков",
                        () -> com.arrowclickfx.timeline.EffectTimeline.adjustLastDelay(1),
                        () -> com.arrowclickfx.timeline.EffectTimeline.adjustLastDelay(-1),
                        d -> com.arrowclickfx.timeline.EffectTimeline.adjustLastDelay(d > 0 ? 1 : -1), null);
                addWheel("timelineAmount", () -> "Интенсивность последнего события  §b" +
                                com.arrowclickfx.timeline.EffectTimeline.lastAmount(),
                        () -> com.arrowclickfx.timeline.EffectTimeline.adjustLastAmount(2),
                        () -> com.arrowclickfx.timeline.EffectTimeline.adjustLastAmount(-2),
                        d -> com.arrowclickfx.timeline.EffectTimeline.adjustLastAmount(d > 0 ? 2 : -2), null);
                addAction("timelinePlay", () -> "§bTimeline: воспроизвести",
                        com.arrowclickfx.timeline.EffectTimeline::play, null);
                addAction("timelineClear", () -> "§cTimeline: очистить",
                        com.arrowclickfx.timeline.EffectTimeline::clear, null);
                addWheel("maxarr", () -> "Лимит визуальных эффектов  §a" + c.maxArrows,
                        () -> c.maxArrows = Math.min(200, c.maxArrows + 10),
                        () -> c.maxArrows = Math.max(20, c.maxArrows - 10),
                        d -> c.maxArrows = Math.max(20, Math.min(200, c.maxArrows + (d > 0 ? 10 : -10))), null);
                addWheel("glowstrength", () -> "Сила свечения  §b" + String.format(java.util.Locale.ROOT, "%.1f", c.glowStrength),
                        () -> c.glowStrength = Math.min(2.5f, c.glowStrength + 0.1f),
                        () -> c.glowStrength = Math.max(0.1f, c.glowStrength - 0.1f),
                        d -> c.glowStrength = Math.max(0.1f, Math.min(2.5f, c.glowStrength + (d > 0 ? 0.1f : -0.1f))), null);
                addWheel("trailength", () -> "Длина шлейфа  §d" + String.format(java.util.Locale.ROOT, "%.1f", c.trailLength),
                        () -> c.trailLength = Math.min(2.0f, c.trailLength + 0.1f),
                        () -> c.trailLength = Math.max(0.1f, c.trailLength - 0.1f),
                        d -> c.trailLength = Math.max(0.1f, Math.min(2.0f, c.trailLength + (d > 0 ? 0.1f : -0.1f))), null);
                addWheel("arrowsize", () -> "Размер эффектов  §e" + String.format(java.util.Locale.ROOT, "%.1f", c.arrowSize),
                        () -> c.arrowSize = Math.min(2.5f, c.arrowSize + 0.1f),
                        () -> c.arrowSize = Math.max(0.3f, c.arrowSize - 0.1f),
                        d -> c.arrowSize = Math.max(0.3f, Math.min(2.5f, c.arrowSize + (d > 0 ? 0.1f : -0.1f))), null);
                addToggle("glow", () -> "Свечение  " + onOff(c.enableGlow), () -> c.enableGlow = !c.enableGlow, null);
                addToggle("trail", () -> "Шлейфы  " + onOff(c.enableTrail), () -> c.enableTrail = !c.enableTrail, null);
                addToggle("singularityfx", () -> "Гравитационная аномалия  " + onOff(c.singularityVisualEnabled),
                        () -> c.singularityVisualEnabled = !c.singularityVisualEnabled, "singularity_visual");
                addToggle("environmentfx", () -> "Реакция на окружение  " + onOff(c.environmentalResonance),
                        () -> c.environmentalResonance = !c.environmentalResonance, null);
                addWheel("ascension", () -> "Эволюция роя  §dTier " + c.swarmAscensionTier,
                        () -> c.swarmAscensionTier = Math.min(5, c.swarmAscensionTier + 1),
                        () -> c.swarmAscensionTier = Math.max(1, c.swarmAscensionTier - 1),
                        d -> c.swarmAscensionTier = Math.max(1, Math.min(5, c.swarmAscensionTier + (d > 0 ? 1 : -1))), null);
                addToggle("cinematic", () -> "Кинорежим  " + onOff(c.cinematicMode),
                        () -> c.cinematicMode = !c.cinematicMode, "cinematic");
                addToggle("letterbox", () -> "Кино-полосы  " + onOff(c.cinematicLetterbox),
                        () -> c.cinematicLetterbox = !c.cinematicLetterbox, null);
                addWheel("cinematicbars", () -> "Размер кино-полос  §e" + String.format(java.util.Locale.ROOT, "%.1f", c.cinematicBarScale),
                        () -> c.cinematicBarScale = Math.min(1.8f, c.cinematicBarScale + 0.1f),
                        () -> c.cinematicBarScale = Math.max(0.5f, c.cinematicBarScale - 0.1f),
                        d -> c.cinematicBarScale = Math.max(0.5f, Math.min(1.8f, c.cinematicBarScale + (d > 0 ? 0.1f : -0.1f))), null);
                addToggle("stats", () -> "Статистика производительности  " + onOff(c.showPerformanceStats),
                        () -> c.showPerformanceStats = !c.showPerformanceStats, null);
            }
            case 7 -> {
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
        panelW = Math.max(320, Math.min(560, width - 24));
        panelH = Math.max(300, Math.min(440, height - 24));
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
        ctx.fill(x + 2, y + 2, x + w - 2, y + 3, 0x18FFFFFF);
        ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x66000000);
        ModConfig c = cfg();
        int accent = c.accentColor & 0x00FFFFFF;

        long now = System.nanoTime();
        float dt = AnimationEngine.clampDt((now - lastNs) / 1_000_000_000f);
        lastNs = now;
        openAnim = Math.min(1f, (System.currentTimeMillis() - openTime) / 420f);
        float openEase = 1f - (float) Math.pow(1f - openAnim, 3.0);
        pageSlide += (1f - pageSlide) * Math.min(1f, dt * 4.5f);
        contentScroll = AnimationEngine.lerp(contentScroll, targetScroll, Math.min(1f, dt * 5.0f));

        int x = panelX;
        int y = panelY + (int) ((1f - openEase) * 12f);
        panelBody(ctx, x + 4, y + 8, panelW, panelH, 0x38000000);
        panelBody(ctx, x, y, panelW, panelH, 0xF20B1019);
        ctx.fill(x + 1, y + 1, x + 2, y + panelH - 1, 0x445C7898);
        ctx.fill(x + panelW - 2, y + 1, x + panelW - 1, y + panelH - 1, 0x335C7898);

        // Restrained header: no scanline, no flashing glow.
        ctx.fill(x + 1, y + 1, x + panelW - 1, y + 2, 0xFF000000 | accent);
        ctx.drawText(textRenderer, uiText("ArrowClickFX"), x + 20, y + 13, 0xFFF2F5FA, true);
        ctx.drawText(textRenderer, uiText("SWARM CONTROL  /  PERSONAL COMMAND CENTER"), x + 20, y + 27, 0xFF73869B, false);
        ctx.drawText(textRenderer, uiText("АКТИВНО: " + RadialAbilityWheelScreen.getSelected().title), x + 20, y + 40, 0xFF9FB5CB, false);

        String status = CursorSwarmManager.getAlive() + " курсоров";
        int statusWidth = textRenderer.getWidth(uiText(status));
        ctx.fill(x + panelW - statusWidth - 56, y + 11, x + panelW - 36, y + 29, 0x442D9FC2);
        ctx.drawText(textRenderer, uiText(status), x + panelW - statusWidth - 46, y + 17, 0xFFB8D9EE, false);
        ctx.fill(x + panelW - 29, y + 10, x + panelW - 11, y + 28, 0x553D4B5D);
        ctx.drawCenteredTextWithShadow(textRenderer, uiText("×"), x + panelW - 20, y + 15, 0xFFD8E3EF);

        // Quiet vertical navigation. Each page has one clear purpose.
        ctx.fill(x + 10, y + 54, x + 130, y + panelH - 34, 0x5518202D);
        String[] pages = {"Главная", "Рой", "Бой", "Защита", "Предметы", "Полёт", "Эффекты", "Курсоры", "Обзор", "Клавиши"};
        String[] pageNumbers = {"01", "02", "03", "04", "05", "06", "07", "08", "09", "10"};
        String[] subtitles = {
                "Основные переключатели и сохранение",
                "Построение, размер и дистанция",
                "Цели, добыча и защита от агрессоров",
                "Щит, блоки и спасение при падении",
                "Подбор предметов и опыта",
                "Подъём и управление планированием",
                "Частицы и интерфейс",
                "Внешний вид курсоров",
                "Возможности мода",
                "Управление и горячие клавиши"
        };
        for (int i = 0; i < pages.length; i++) {
            int itemY = y + 59 + i * 27;
            boolean selected = page == i;
            if (selected) {
                ctx.fill(x + 14, itemY - 4, x + 124, itemY + 22, 0x552D9FC2);
                ctx.fill(x + 14, itemY - 4, x + 17, itemY + 22, 0xFF000000 | accent);
            }
            ctx.drawText(textRenderer, uiText(pageNumbers[i]), x + 20, itemY + 1,
                    selected ? (0xFF000000 | accent) : 0xFF65758A, selected);
            ctx.drawText(textRenderer, uiText(pages[i]), x + 45, itemY + 1,
                    selected ? 0xFFF0F7FF : 0xFF9AA5B4, selected);
            if (selected) ctx.fill(x + 45, itemY + 18, x + 118, itemY + 19, 0x663FAFD0);
        }

        ctx.fill(x + 138, y + 54, x + 139, y + panelH - 34, 0x22FFFFFF);
        ctx.drawText(textRenderer, uiText(pages[page]), x + 152, y + 59, 0xFFE7EDF6, true);
        ctx.drawText(textRenderer, uiText(subtitles[page]), x + 152, y + 74, 0xFF7F8B9B, false);

        int by = y + 96;
        int maxY = y + panelH - 34;
        float slide = (1f - pageSlide) * 7f;
        ctx.enableScissor(x + 144, by, x + panelW - 14, maxY);
        for (int i = 0; i < buttons.size(); i++) {
            SmartButton b = buttons.get(i);
            b.x = x + 150 + (int) slide;
            b.y = by + i * (btnH + btnGap) - (int) contentScroll;
            b.w = panelW - 172;
            b.h = btnH;
            if (b.y + b.h < by || b.y > maxY) continue;
            boolean hovered = b.contains(mouseX, mouseY);
            b.update(dt, hovered);
            b.render(ctx, textRenderer, accent, mouseX, mouseY,
                    (float) (System.currentTimeMillis() % 100000) / 1000f);
        }
        ctx.disableScissor();

        if (page == 7) {
            renderSwarmGallery(ctx, x, y, mouseX, mouseY, accent);
        }
        if (page == 8) {
            renderConceptGallery(ctx, x, y, mouseX, mouseY, accent);
        }

        if (page == 9) {
            String[] helpLines = {
                    "F9 — включить или выключить рой",
                    "F10 — отправить курсоры / вернуть",
                    "V — колесо способностей, R — активировать",
                    "B — удерживать защитный купол",
                    "X — атаковать видимые цели, Z — ставить блоки под ногами",
                    "F8 — кинорежим",
                    "Right Shift — открыть это меню",
                    "",
                    "ЛКМ — переключить настройку",
                    "ПКМ — дополнительное действие",
                    "СКМ или Shift + ЛКМ — назначить клавишу",
                    "Колесо над настройкой — изменить значение",
                    "Shift + колесо — быстрый шаг",
                    "",
                    "Автоклатч, полёт и магнит работают в одиночной игре.",
                    "Полёт ограничен по времени и завершается снижением."
            };
            int helpY = y + 104;
            for (String line : helpLines) {
                if (line.isEmpty()) { helpY += 7; continue; }
                ctx.drawText(textRenderer, uiText(line), x + 152, helpY, 0xFFBEC9D8, false);
                helpY += 17;
            }
        }

        if (selectedInfoId != null) {
            String info = RussianLocalization.info(selectedInfoId);
            int boxX = x + 146;
            int boxY = y + panelH - 88;
            ctx.fill(boxX, boxY, x + panelW - 12, boxY + 48, 0xF0182230);
            ctx.fill(boxX, boxY, boxX + 2, boxY + 48, 0xFF000000 | accent);
            ctx.drawText(textRenderer, uiText("ПОДСКАЗКА"), boxX + 10, boxY + 6, 0xFF9CCBE8, true);
            int endLine = Math.min(info.length(), 66);
            int split = info.lastIndexOf(" ", endLine);
            if (split < 18) split = endLine;
            ctx.drawText(textRenderer, uiText(info.substring(0, split)), boxX + 10, boxY + 21, 0xFFD8E1EC, false);
            if (split < info.length()) {
                ctx.drawText(textRenderer, uiText(info.substring(split + 1, Math.min(info.length(), split + 66))),
                        boxX + 10, boxY + 34, 0xFFD8E1EC, false);
            }
        }

        ctx.fill(x + 1, y + panelH - 27, x + panelW - 1, y + panelH - 1, 0xAA080B10);
        ctx.drawText(textRenderer, uiText(KeybindRegistry.isListening()
                        ? "Нажми клавишу или мышь · ESC — отмена"
                        : "СКМ — бинд   ·   Колесо — значение   ·   ESC — закрыть"),
                x + 18, y + panelH - 16, 0xFF8491A2, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderSwarmGallery(DrawContext ctx, int x, int y, int mouseX, int mouseY, int accent) {
        com.arrowclickfx.swarm.SwarmVisualStyle[] styles = com.arrowclickfx.swarm.SwarmVisualStyle.values();
        int startX = x + 150;
        int startY = y + 102;
        int cardW = 140;
        int cardH = 53;
        int gapX = 8;
        int gapY = 6;
        int[] colors = {0xFF63D8FF, 0xFFFF9BCB, 0xFF67E6C1, 0xFFFFC56B,
                0xFFB79CFF, 0xFFB9D7E8, 0xFF79F0D8, 0xFF8DAAFF, 0xFFFFC56B};
        for (int i = 0; i < styles.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int cx = startX + col * (cardW + gapX);
            int cy = startY + row * (cardH + gapY);
            boolean selected = cfg().swarmVisualStyle == styles[i];
            boolean hovered = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH;
            int edge = selected ? (0xFF000000 | accent) : (hovered ? 0xFF53677D : 0xFF263344);
            ctx.fill(cx, cy, cx + cardW, cy + cardH, selected ? 0xD9233445 : 0xD916202C);
            ctx.fill(cx, cy, cx + cardW, cy + 1, edge);
            ctx.fill(cx, cy, cx + 1, cy + cardH, edge);
            ctx.fill(cx + cardW - 1, cy, cx + cardW, cy + cardH, edge);
            ctx.fill(cx, cy + cardH - 1, cx + cardW, cy + cardH, edge);
            int color = colors[i];
            int px = cx + 25;
            int py = cy + 26;
            // Each card gets its own recognizable miniature motif.
            double phase = System.currentTimeMillis() / 850.0;
            switch (i) {
                case 0 -> { // Crystal: layered diamond facets
                    ctx.fill(px - 2, py - 10, px + 3, py + 10, color);
                    ctx.fill(px - 7, py - 3, px + 8, py + 4, color);
                    ctx.fill(px - 3, py - 6, px + 4, py + 7, 0xFF101722);
                    ctx.fill(px - 1, py - 7, px + 2, py + 7, 0xFFBDEFFF);
                }
                case 1 -> { // Anime: star core with orbiting sparks
                    for (int dot = 0; dot < 5; dot++) {
                        double a = phase + dot * Math.PI * 2 / 5;
                        int dx = (int) (Math.cos(a) * 10), dy = (int) (Math.sin(a) * 8);
                        ctx.fill(px + dx - 2, py + dy - 2, px + dx + 2, py + dy + 2, color);
                    }
                    ctx.fill(px - 3, py - 3, px + 4, py + 4, 0xFFFFFFFF);
                }
                case 2 -> { // Cyber Wire: nested square brackets
                    ctx.fill(px - 10, py - 9, px - 7, py + 9, color);
                    ctx.fill(px + 7, py - 9, px + 10, py + 9, color);
                    ctx.fill(px - 10, py - 9, px + 10, py - 6, color);
                    ctx.fill(px - 10, py + 6, px + 10, py + 9, color);
                    ctx.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
                }
                case 3 -> { // Retro: pixel-art cluster
                    int[][] pixels = {{-7,-7},{0,-7},{7,-7},{-7,0},{0,0},{7,0},{-7,7},{0,7},{7,7}};
                    for (int[] pixel : pixels)
                        ctx.fill(px + pixel[0] - 2, py + pixel[1] - 2, px + pixel[0] + 2, py + pixel[1] + 2, color);
                }
                case 4 -> { // Spirit: three drifting blades
                    for (int blade = 0; blade < 3; blade++) {
                        int bx = px + (int) (Math.sin(phase + blade * 2.1) * 7);
                        int by = py + (blade - 1) * 6;
                        ctx.fill(bx - 1, by - 6, bx + 2, by + 6, color);
                        ctx.fill(bx - 4, by - 1, bx + 5, by + 2, 0xFFDCEBFF);
                    }
                }
                case 5 -> { // Minimal: one crisp dot
                    ctx.fill(px - 4, py - 4, px + 5, py + 5, color);
                    ctx.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFFFFF);
                }
                case 6 -> { // Aurora: flowing luminous ribbons
                    for (int ribbon = 0; ribbon < 3; ribbon++) {
                        int yy = py - 6 + ribbon * 6;
                        for (int seg = 0; seg < 7; seg++) {
                            int xx = px - 10 + seg * 3;
                            int wave = (int) (Math.sin(phase + seg * 0.55 + ribbon) * 3);
                            ctx.fill(xx, yy + wave, xx + 3, yy + wave + 2, color);
                        }
                    }
                }
                default -> { // Orbital: rotating dotted rings
                    for (int dot = 0; dot < 8; dot++) {
                        double a = phase + dot * Math.PI / 4;
                        int dx = (int) (Math.cos(a) * 10), dy = (int) (Math.sin(a) * 7);
                        ctx.fill(px + dx - 1, py + dy - 1, px + dx + 2, py + dy + 2, color);
                    }
                    ctx.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
                }
            }
            ctx.drawText(textRenderer, uiText(styles[i].label), cx + 48, cy + 14, 0xFFEAF1FA, selected);
            ctx.drawText(textRenderer, uiText(selected ? "АКТИВЕН · выбран" : "Нажми для выбора"),
                    cx + 48, cy + 29, selected ? color : 0xFF8292A5, false);
        }
        ctx.drawText(textRenderer, uiText("9 СТИЛЕЙ · GOD WAND — ОТДЕЛЬНЫЙ ВИЗУАЛЬНЫЙ РЕЖИМ"),
                startX, y + 386, 0xFF91A4B9, false);
    }

    private void renderConceptGallery(DrawContext ctx, int x, int y, int mouseX, int mouseY, int accent) {
        String[] names = {"Эволюция роя", "Новая оболочка GUI", "Blueprint Builder 2.0",
                "Тактический радар", "Dynamic Effects Engine"};
        String[] notes = {"5 ступеней развития", "Темы, поиск и избранное",
                "Схемы и безопасный предпросмотр", "Направление и дистанция мобов",
                "Эффекты реагируют на движение"};
        int[] colors = {0xFF75D9FF, 0xFFB89CFF, 0xFF76E0B2, 0xFFFFC56D, 0xFFFF8FB8};
        int startX = x + 150, startY = y + 102, cardW = 140, cardH = 70;
        for (int i = 0; i < names.length; i++) {
            int col = i % 2, row = i / 2;
            int cx = startX + col * 148, cy = startY + row * 78;
            boolean hovered = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH;
            int color = colors[i];
            ctx.fill(cx, cy, cx + cardW, cy + cardH, hovered ? 0xE0263548 : 0xD916202C);
            ctx.fill(cx, cy, cx + cardW, cy + 2, hovered ? (0xFF000000 | accent) : 0xFF334256);
            int px = cx + 22, py = cy + 25;
            switch (i) {
                case 0 -> {
                    for (int n = 0; n < 5; n++) {
                        int h = 4 + n * 3;
                        ctx.fill(px - 10 + n * 5, py + 10 - h, px - 7 + n * 5, py + 11, color);
                    }
                }
                case 1 -> {
                    ctx.fill(px - 12, py - 11, px + 13, py + 10, 0xFF0B111A);
                    ctx.fill(px - 12, py - 11, px + 13, py - 8, color);
                    ctx.fill(px - 8, py - 4, px + 8, py - 2, 0xFF9FB2C8);
                    ctx.fill(px - 8, py + 1, px + 4, py + 3, 0xFF9FB2C8);
                    ctx.fill(px - 8, py + 6, px + 7, py + 8, color);
                }
                case 2 -> {
                    for (int gx = 0; gx < 4; gx++) for (int gy = 0; gy < 4; gy++) {
                        int bx = px - 10 + gx * 7, by = py - 10 + gy * 7;
                        ctx.fill(bx, by, bx + 5, by + 5, (gx + gy) % 2 == 0 ? color : 0xFF42546A);
                    }
                }
                case 3 -> {
                    for (int ring = 1; ring <= 3; ring++) {
                        int radius = ring * 5;
                        ctx.fill(px - radius, py - 1, px + radius, py + 1, 0x885B9AB8);
                        ctx.fill(px - 1, py - radius, px + 1, py + radius, 0x885B9AB8);
                    }
                    ctx.fill(px + 7, py - 8, px + 11, py - 4, color);
                    ctx.fill(px - 10, py + 6, px - 6, py + 10, 0xFFFF7777);
                }
                default -> {
                    for (int n = 0; n < 7; n++) {
                        int bx = px - 12 + n * 4;
                        int by = py + (int) (Math.sin(n * 0.8 + System.currentTimeMillis() / 500.0) * 7);
                        ctx.fill(bx, by, bx + 3, by + 3, color);
                    }
                }
            }
            ctx.drawText(textRenderer, uiText(names[i]), cx + 42, cy + 18, 0xFFEAF1FA, true);
            ctx.drawText(textRenderer, uiText(notes[i]), cx + 42, cy + 34, 0xFF9AAABD, false);
        }
        ctx.drawText(textRenderer, uiText("КОНЦЕПЦИИ · ПЛАН РАЗВИТИЯ MYZIK"),
                startX, y + 333, 0xFF91A4B9, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        int x = panelX;
        int y = panelY;
        if (button == 0 && mouseX >= x + panelW - 32 && mouseX <= x + panelW - 8
                && mouseY >= y + 8 && mouseY <= y + 32) {
            com.arrowclickfx.client.AutoSaveManager.saveEverythingNow();
            close();
            return true;
        }
        if (button == 0 && mouseY >= y + 4 && mouseY <= y + 48
                && mouseX >= x && mouseX <= x + panelW) {
            dragging = true;
            dragOffsetX = mouseX - panelX;
            dragOffsetY = mouseY - panelY;
            return true;
        }
        if (mouseX >= x + 10 && mouseX <= x + 130
                && mouseY >= y + 55 && mouseY <= y + 55 + 10 * 27) {
            int selectedPage = (int) ((mouseY - (y + 55)) / 27);
            if (selectedPage >= 0 && selectedPage < 10) {
                buildPage(selectedPage);
                selectedInfoId = null;
                return true;
            }
        }

        if (page == 7 && button == 0) {
            int startX = x + 150;
            int startY = y + 102;
            int cardW = 140, cardH = 53, gapX = 8, gapY = 6;
            for (int i = 0; i < com.arrowclickfx.swarm.SwarmVisualStyle.values().length; i++) {
                int cx = startX + (i % 2) * (cardW + gapX);
                int cy = startY + (i / 2) * (cardH + gapY);
                if (mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH) {
                    cfg().swarmVisualStyle = com.arrowclickfx.swarm.SwarmVisualStyle.values()[i];
                    com.arrowclickfx.client.AutoSaveManager.saveEverythingNow();
                    return true;
                }
            }
        }

        boolean shift = isShiftHeld();
        for (SmartButton b : buttons) {
            if (b.y < y + 94 || b.y + b.h > y + panelH - 30 || !b.contains(mouseX, mouseY)) continue;
            if (button == 0 && mouseX >= b.x + b.w - 21) {
                selectedInfoId = b.id;
                return true;
            }
            if (button == 2 || (button == 0 && shift)) {
                if (b.keybindId != null) KeybindRegistry.startListening(b.keybindId);
                b.pulse = 1f;
                return true;
            }
            if (button == 0) { b.clickLeft(); com.arrowclickfx.client.AutoSaveManager.saveEverythingNow(); return true; }
            if (button == 1) { b.clickRight(); com.arrowclickfx.client.AutoSaveManager.saveEverythingNow(); return true; }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (SmartButton b : buttons) {
            if (b.onWheel != null && b.y >= panelY + 94 && b.y + b.h <= panelY + panelH - 30
                    && b.contains(mouseX, mouseY)) {
                b.scroll(verticalAmount);
                com.arrowclickfx.client.AutoSaveManager.saveEverythingNow();
                return true;
            }
        }
        if (mouseX >= panelX && mouseX <= panelX + panelW
                && mouseY >= panelY + 94 && mouseY <= panelY + panelH - 30) {
            int viewport = panelH - 132;
            int maxScroll = Math.max(0, buttons.size() * (btnH + 5) - viewport);
            targetScroll = Math.max(0f, Math.min((float) maxScroll,
                    targetScroll - (float) (verticalAmount * (btnH + btnGap) * 2.2)));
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
            com.arrowclickfx.client.AutoSaveManager.saveEverythingNow();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (KeybindRegistry.onKeyPressed(keyCode)) return true;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            com.arrowclickfx.client.AutoSaveManager.saveEverythingNow();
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
