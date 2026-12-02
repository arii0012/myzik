package com.arrowclickfx.config;

import com.arrowclickfx.swarm.RemoteWorkerController;
import com.arrowclickfx.swarm.SwarmAggressionLevel;
import com.arrowclickfx.swarm.SwarmBehaviorType;
import com.arrowclickfx.swarm.SwarmDifficultyMode;
import com.arrowclickfx.combat.HostileMobScanner;
import com.arrowclickfx.anim.ClickAnimationStyle;
import com.arrowclickfx.anim.UiAnimationPreset;
import com.arrowclickfx.anim.MasterThemePreset;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.swarm.SwarmVisualStyle;
import com.arrowclickfx.swarm.SwarmVisualForm;
import com.arrowclickfx.swarm.SwarmFormation;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("arrowclickfx.json");

    // ===== Core =====
    public boolean enabled = true;
    public boolean showVisuals = true;
    public boolean onlySingleplayer = true;
    public boolean persistPoints = true;
    public Boolean autoSaveEnabled = Boolean.TRUE;
    public int autoSaveIntervalSeconds = 30;
    public boolean autoSaveSettings = true;
    public boolean autoSaveActionPoints = true;
    public boolean autoSaveOnWorldExit = true;
    public int menuX = -1;
    public int menuY = -1;
    public int profileSlot = 0;
    public int sceneSlot = 0;
    public boolean worldProfilesEnabled = true;
    public boolean threatWarningsEnabled = true;
    public float threatWarningRadius = 18.0f;

    // ===== Visuals =====
    public String preset = "CHAOTIC";
    public float arrowSize = 1.0f;
    public float arrowLifetime = 0.55f;
    public int maxArrows = 80;
    public boolean randomRotation = true;
    public boolean enableGlow = true;
    public boolean enableRipple = true;
    public boolean enableTrail = true;
    public float trailLength = 0.7f;
    public boolean enableGhostEcho = true;
    public int leftClickColor = 0xFF55FFFF;
    public int rightClickColor = 0xFFFF55FF;
    public float glowStrength = 1.0f;

    // ===== Performance =====
    public boolean reduceParticlesWhenLowFps = true;
    public int lowFpsThreshold = 45;
    public boolean enableFrustumCulling = true;
    public boolean useObjectPooling = true;

    // ===== Automation (Action Points) =====
    public boolean enableAutomation = false;
    public float actionRadius = 4.5f;
    public float actionRange = 4.5f;
    public int actionDelayMs = 180;
    public boolean preferHostile = true;
    public boolean prioritizeMobs = true;
    public boolean canBreakBlocks = true;
    public boolean autoBreak = true;
    public boolean canPlaceBlocks = true;
    public boolean autoPlace = true;
    public boolean canAttack = true;
    public boolean attackPlayers = false;
    public int attackColor = 0xFFFF5C5C;
    public int breakColor = 0xFF5CFF8A;
    public boolean autoAttack = true;
    public boolean smartTargeting = true;
    public int maxActionPoints = 12;
    public int maxActivePoints = 12;
    public float pointLifetimeSec = 0;
    public boolean showPointMarkers = true;
    public float markerScale = 1.0f;
    public boolean markerRotate = true;
    public boolean markersThroughWalls = false;

    // ===== Combo =====
    public boolean enableCombo = true;
    public int comboTimeoutMs = 900;
    public boolean overdriveEnabled = true;
    public float overdriveThreshold = 8.0f;

    // ===== HUD =====
    public boolean showHud = true;
    public boolean showHudInfo = true;
    public boolean showCps = true;
    public boolean showPreset = true;
    public boolean showPointsCount = true;
    public boolean hudWidgetFps = true;
    public boolean hudWidgetCps = true;
    public boolean hudWidgetCombo = true;
    public boolean hudWidgetSwarm = true;
    public boolean hudWidgetRadar = true;
    public int hudX = 8;
    public int hudY = 8;
    public float hudScale = 1.0f;
    public boolean hudCardBackground = true;
    public boolean hudCardAccentRail = true;
    public float hudCardOpacity = 0.72f;

    // ===== Cinematic =====
    public boolean cinematicMode = false;

    // ===== Sounds =====
    public boolean enableSounds = true;
    public float soundVolume = 0.35f;
    public float pitchRandom = 0.12f;

    // ===== Theme =====
    public int accentColor = 0xFF00E5FF;
    public float uiOpacity = 0.82f;
    public float uiRoundness = 8f;
    public float uiAnimSpeed = 1.0f;
    public boolean uiBoldLabels = false;

    // ===== SWARM AI =====
    public boolean swarmEnabled = true;
    public int swarmCount = 12;
    public boolean swarmMiningEnabled = true;
    /** Workers only act after an explicit player order by default. */
    public boolean swarmManualOrdersOnly = true;
    public boolean swarmAutoAttack = false;
    public boolean swarmAutoMine = false;
    public boolean swarmDefendPlayer = true;
    public boolean swarmFollowBehind = false;
    public boolean swarmCompactMode = true;
    public SwarmFormation swarmFormation = SwarmFormation.ORBIT;
    public float swarmCursorScale = 0.72f;
    public float swarmOrbitRadius = 1.35f;
    public boolean magnetItems = true;
    public boolean magnetExperience = true;
    public float magnetRadius = 12.0f;
    public float magnetStrength = 0.22f;
    public boolean magnetOnlyNearby = false;
    public boolean blueprintForwardBridge = false;
    public int blueprintBridgeDistance = 2;
    public int blueprintBridgeIntervalTicks = 1;
    public boolean clutchWaterBucket = true;
    public boolean clutchCobweb = true;
    public float clutchTriggerFallSpeed = 0.45f;
    public boolean swarmLiftEnabled = true;
    public int swarmLiftDurationTicks = 120;
    public int swarmGlideDurationTicks = 140;
    public int swarmLiftCooldownTicks = 160;
    public float swarmLiftPower = 0.18f;
    public float swarmGlideFallSpeed = 0.075f;
    public boolean parkourAutoJump = false;
    public boolean parkourSprintOnly = false;
    public int parkourJumpCooldownTicks = 8;
    public int swarmMiningRadius = 4;
    public int swarmMiningVerticalRange = 3;
    public float swarmMiningPlayerClearance = 2.5f;
    public float swarmMiningMaxHardness = 8.0f;
    public boolean swarmMiningAvoidPlayer = true;
    public boolean swarmMineOres = true;
    public boolean swarmMineLogs = true;
    public boolean swarmMineStone = false;
    public boolean swarmMineTerrain = false;
    public boolean swarmMineCrops = false;
    public boolean swarmMineAllBlocks = false;
    public float swarmSpeed = 0.85f;
    public SwarmBehaviorType swarmBehavior = SwarmBehaviorType.LOYAL;
    public SwarmAggressionLevel swarmAggression = SwarmAggressionLevel.DEFENSIVE;
    public SwarmDifficultyMode swarmDifficulty = SwarmDifficultyMode.STAMINA;
    public boolean swarmPvpAssist = false;
    public int swarmMaxCps = 8;               // multiplayer safety
    public boolean swarmRemoteEnabled = true;
    public float swarmRemoteRadius = 24f;
    public RemoteWorkerController.TaskFilter swarmRemoteTask = RemoteWorkerController.TaskFilter.MOBS;
    public boolean swarmKillFx = true;
    public boolean swarmDeathFx = true;

    
    // ===== COMBAT & RADAR =====
    public boolean combatEnabled = true;
    public float combatScanRadius = 24f;
    public HostileMobScanner.PriorityMode combatPriority = HostileMobScanner.PriorityMode.NEAREST;
    public boolean combatScanHostiles = true;
    public boolean combatScanPlayers = true;
    public boolean combatScanBosses = true;
    public boolean combatIgnoreTeammates = true;
    public boolean combatAutoPulse = true;
    public int combatPulseIntervalMs = 4000;
    public boolean combatShowMarkers = true;
    public boolean combatExecuteEnabled = true;
    public float combatExecuteThreshold = 0.20f;
    public boolean combatChainKill = true;
    public Boolean combatCriticalAssist = Boolean.TRUE;
    public boolean combatCombo3D = true;
    public float combatComboScale = 1.0f;
    public boolean combatDamageNumbers = true;
    public boolean combatStyleRank = true;
    public boolean combatHitstop = true;
    public int combatHitstopMs = 40;
    public boolean combatWeaponMorph = false;
    public boolean combatStreakAura = true;

    
    // ===== VISUAL ENGINE =====
    public UiAnimationPreset uiAnimPreset = UiAnimationPreset.APPLE_SPRING;
    public ClickAnimationStyle clickAnimStyle = ClickAnimationStyle.SHOCKWAVE;
    public MasterThemePreset masterTheme = MasterThemePreset.NEON_CYBER;
    public boolean swarmRibbonTrails = false;
    public boolean additiveGlow = true;
    public boolean swarmBanking = true;

    
    // ===== PARTICLES =====
    public boolean particlesEnabled = true;
    public CustomParticleEngine.Shape particleShape = CustomParticleEngine.Shape.NEON_SPARKS;
    public CustomParticleEngine.Physics particlePhysics = CustomParticleEngine.Physics.BURST;
    public CustomParticleEngine.Amount particleAmount = CustomParticleEngine.Amount.MED;
    public CustomParticleEngine.ColorMode particleColorMode = CustomParticleEngine.ColorMode.PRESET;
    public boolean particleOnClick = true;
    public boolean particleAura = true;
    public boolean particleOnKill = true;

    
    // ===== STAGE 2 MECHANICS =====
    public boolean audioReactive = true;
    public SwarmVisualStyle swarmVisualStyle = SwarmVisualStyle.CRYSTAL;
    public SwarmVisualForm swarmVisualForm = SwarmVisualForm.TRUE_3D;
    public String selectedSwarmAbility = "HEAVENLY_BLADE_JUDGMENT";
    public int swarmCreativeStage = 4;
    public boolean laserWebEnabled = false;
    public boolean swarmMagnetEnabled = true;
    public boolean deflectorEnabled = true;
    public boolean blueprintAssistEnabled = true;
    public boolean echoGhostEnabled = true;

    // ===== Cosmetic swarm atmosphere =====
    public boolean singularityVisualEnabled = false;
    public boolean environmentalResonance = true;
    public boolean stepAuraEnabled = true;
    public boolean dimensionalRiftEnabled = true;
    public int swarmAscensionTier = 2;
    public boolean cinematicLetterbox = true;
    public float cinematicBarScale = 1.0f;
    public boolean showPerformanceStats = true;
    public boolean eventEffectsEnabled = true;
    public boolean toastNotificationsEnabled = true;
    public boolean diagnosticsEnabled = true;

    public String getPresetDisplayName() {
        return switch (preset) {
            case "CLEAN" -> "Clean";
            case "NEON" -> "Neon";
            case "RAINBOW" -> "Rainbow";
            case "MINIMAL" -> "Minimal";
            case "CYBER" -> "Cyber";
            default -> "Chaotic";
        };
    }

    public void applyMasterTheme() {
        if (masterTheme == null) return;
        accentColor = masterTheme.accent;
        switch (masterTheme) {
            case CELESTIAL -> { clickAnimStyle = ClickAnimationStyle.SACRED; uiAnimPreset = UiAnimationPreset.ZEN_SILK; }
            case NEON_CYBER -> { clickAnimStyle = ClickAnimationStyle.CYBER_LOCK; uiAnimPreset = UiAnimationPreset.CYBER_GLITCH; }
            case ABYSSAL -> { clickAnimStyle = ClickAnimationStyle.VORTEX; uiAnimPreset = UiAnimationPreset.ORIGAMI_FOLD; }
            case SAKURA -> { clickAnimStyle = ClickAnimationStyle.SAKURA; uiAnimPreset = UiAnimationPreset.LIQUID_MORPH; }
            case RETRO -> { clickAnimStyle = ClickAnimationStyle.STARBURST; uiAnimPreset = UiAnimationPreset.APPLE_SPRING; }
        }
    }

    public void nextPreset() {
        preset = switch (preset) {
            case "CHAOTIC" -> "CLEAN";
            case "CLEAN" -> "NEON";
            case "NEON" -> "RAINBOW";
            case "RAINBOW" -> "MINIMAL";
            case "MINIMAL" -> "CYBER";
            default -> "CHAOTIC";
        };
    }

    public void syncAliases() {
        actionRange = actionRadius;
        prioritizeMobs = preferHostile;
        autoBreak = canBreakBlocks;
        autoPlace = canPlaceBlocks;
        autoAttack = canAttack;
        maxActivePoints = maxActionPoints;
        showHudInfo = showHud;
    }

    public static ModConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ModConfig cfg = GSON.fromJson(json, ModConfig.class);
                if (cfg != null) {
                    // Prefer clean target tethers over the old many-ribbon trail clutter.
                    cfg.swarmRibbonTrails = false;
                    // Defaults for new fields if loading old config
                    if (cfg.autoSaveEnabled == null) cfg.autoSaveEnabled = Boolean.TRUE;
                    cfg.profileSlot = Math.max(0, Math.min(2, cfg.profileSlot));
                    cfg.hudScale = Math.max(0.65f, Math.min(1.60f, cfg.hudScale));
                    cfg.hudCardOpacity = Math.max(0.15f, Math.min(0.95f, cfg.hudCardOpacity));
                    cfg.lowFpsThreshold = Math.max(20, Math.min(120, cfg.lowFpsThreshold));
                    if (cfg.autoSaveIntervalSeconds < 5 || cfg.autoSaveIntervalSeconds > 600) cfg.autoSaveIntervalSeconds = 30;
                    cfg.swarmMiningRadius = Math.max(2, Math.min(12, cfg.swarmMiningRadius));
                    cfg.swarmCursorScale = Math.max(0.25f, Math.min(1.5f, cfg.swarmCursorScale));
                    cfg.swarmOrbitRadius = Math.max(0.45f, Math.min(2.5f, cfg.swarmOrbitRadius));
                    cfg.magnetRadius = Math.max(3f, Math.min(32f, cfg.magnetRadius));
                    cfg.magnetStrength = Math.max(0.05f, Math.min(0.8f, cfg.magnetStrength));
                    cfg.blueprintBridgeDistance = Math.max(1, Math.min(5, cfg.blueprintBridgeDistance));
                    cfg.blueprintBridgeIntervalTicks = Math.max(0, Math.min(10, cfg.blueprintBridgeIntervalTicks));
                    cfg.clutchTriggerFallSpeed = Math.max(0.25f, Math.min(1.5f, cfg.clutchTriggerFallSpeed));
                    cfg.swarmLiftDurationTicks = Math.max(20, Math.min(160, cfg.swarmLiftDurationTicks));
                    cfg.swarmGlideDurationTicks = Math.max(20, Math.min(180, cfg.swarmGlideDurationTicks));
                    cfg.swarmLiftCooldownTicks = Math.max(60, Math.min(600, cfg.swarmLiftCooldownTicks));
                    cfg.swarmLiftPower = Math.max(0.08f, Math.min(0.28f, cfg.swarmLiftPower));
                    cfg.swarmGlideFallSpeed = Math.max(0.035f, Math.min(0.12f, cfg.swarmGlideFallSpeed));
                    cfg.parkourJumpCooldownTicks = Math.max(3, Math.min(20, cfg.parkourJumpCooldownTicks));
                    cfg.swarmAscensionTier = Math.max(1, Math.min(5, cfg.swarmAscensionTier));
                    cfg.cinematicBarScale = Math.max(0.5f, Math.min(1.8f, cfg.cinematicBarScale));
                    cfg.swarmMiningVerticalRange = Math.max(1, Math.min(6, cfg.swarmMiningVerticalRange));
                    cfg.swarmMiningPlayerClearance = Math.max(1.0f, Math.min(8.0f, cfg.swarmMiningPlayerClearance));
                    cfg.swarmMiningMaxHardness = Math.max(0.5f, Math.min(50.0f, cfg.swarmMiningMaxHardness));
                    if (cfg.threatWarningRadius < 6.0f || cfg.threatWarningRadius > 100.0f) cfg.threatWarningRadius = 18.0f;
                    if (cfg.swarmBehavior == null) cfg.swarmBehavior = SwarmBehaviorType.LOYAL;
                    if (cfg.swarmAggression == null) cfg.swarmAggression = SwarmAggressionLevel.DEFENSIVE;
                    if (cfg.swarmDifficulty == null) cfg.swarmDifficulty = SwarmDifficultyMode.STAMINA;
                    if (cfg.swarmRemoteTask == null) cfg.swarmRemoteTask = RemoteWorkerController.TaskFilter.MOBS;
                    if (cfg.combatPriority == null) cfg.combatPriority = HostileMobScanner.PriorityMode.NEAREST;
                    if (cfg.combatCriticalAssist == null) cfg.combatCriticalAssist = Boolean.TRUE;
                    if (cfg.uiAnimPreset == null) cfg.uiAnimPreset = UiAnimationPreset.APPLE_SPRING;
                    if (cfg.clickAnimStyle == null) cfg.clickAnimStyle = ClickAnimationStyle.SHOCKWAVE;
                    if (cfg.masterTheme == null) cfg.masterTheme = MasterThemePreset.NEON_CYBER;
                    if (cfg.particleShape == null) cfg.particleShape = CustomParticleEngine.Shape.NEON_SPARKS;
                    if (cfg.particlePhysics == null) cfg.particlePhysics = CustomParticleEngine.Physics.BURST;
                    if (cfg.particleAmount == null) cfg.particleAmount = CustomParticleEngine.Amount.MED;
                    if (cfg.particleColorMode == null) cfg.particleColorMode = CustomParticleEngine.ColorMode.PRESET;
                    if (cfg.swarmVisualStyle == null) cfg.swarmVisualStyle = SwarmVisualStyle.CRYSTAL;
                    if (cfg.swarmVisualForm == null) cfg.swarmVisualForm = SwarmVisualForm.TRUE_3D;
                    cfg.swarmCreativeStage = Math.max(0, Math.min(4, cfg.swarmCreativeStage));
                    if (cfg.swarmFormation == null) cfg.swarmFormation = SwarmFormation.ORBIT;
                    if (cfg.swarmCount < 1) cfg.swarmCount = 12;
                    if (cfg.swarmCount > 250) cfg.swarmCount = 250;
                    cfg.syncAliases();
                    return cfg;
                }
            } catch (Exception error) {
                // Keep a recoverable copy instead of silently overwriting a damaged config.
                try {
                    Path backup = CONFIG_PATH.resolveSibling("arrowclickfx.json.broken");
                    Files.copy(CONFIG_PATH, backup, StandardCopyOption.REPLACE_EXISTING);
                    System.err.println("[ArrowClickFX] Invalid config was backed up to " + backup);
                } catch (IOException backupError) {
                    System.err.println("[ArrowClickFX] Could not back up invalid config: " + backupError.getMessage());
                }
            }
        }
        ModConfig fresh = new ModConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        syncAliases();
        Path tempPath = CONFIG_PATH.resolveSibling("arrowclickfx.json.tmp");
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(tempPath, GSON.toJson(this));
            try {
                Files.move(tempPath, CONFIG_PATH,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tempPath, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tempPath);
            } catch (IOException cleanupError) {
                e.addSuppressed(cleanupError);
            }
            System.err.println("[ArrowClickFX] Failed to save config: " + e.getMessage());
        }
    }
}
