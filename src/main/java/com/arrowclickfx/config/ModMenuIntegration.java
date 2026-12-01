package com.arrowclickfx.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ModMenuIntegration::createConfigScreen;
    }

    public static Screen createConfigScreen(Screen parent) {
        ModConfig cfg = com.arrowclickfx.client.ArrowClickFXClient.CONFIG;

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("ArrowClickFX — Settings"))
                .setSavingRunnable(cfg::save)
                .setTransparentBackground(true);

        ConfigEntryBuilder eb = builder.entryBuilder();

        // ========== GENERAL ==========
        ConfigCategory general = builder.getOrCreateCategory(Text.literal("§eGeneral"));

        general.addEntry(eb.startBooleanToggle(Text.literal("Enable Mod"), cfg.enabled)
                .setDefaultValue(true)
                .setTooltip(Text.literal("Master switch for the entire mod"))
                .setSaveConsumer(v -> cfg.enabled = v)
                .build());

        general.addEntry(eb.startBooleanToggle(Text.literal("Only in Singleplayer"), cfg.onlySingleplayer)
                .setDefaultValue(true)
                .setTooltip(Text.literal("Strongly recommended. Disables automation on multiplayer."))
                .setSaveConsumer(v -> cfg.onlySingleplayer = v)
                .build());

        general.addEntry(eb.startBooleanToggle(Text.literal("Show Visual Arrows"), cfg.showVisuals)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.showVisuals = v)
                .build());

        general.addEntry(eb.startBooleanToggle(Text.literal("Enable Automation"), cfg.enableAutomation)
                .setDefaultValue(false)
                .setTooltip(Text.literal("Allows Action Points to attack / break / place"))
                .setSaveConsumer(v -> cfg.enableAutomation = v)
                .build());

        general.addEntry(eb.startBooleanToggle(Text.literal("Show HUD Info"), cfg.showHudInfo)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.showHudInfo = v)
                .build());

        // ========== VISUAL ==========
        ConfigCategory visual = builder.getOrCreateCategory(Text.literal("§bVisual"));

        visual.addEntry(eb.startFloatField(Text.literal("Arrow Size"), cfg.arrowSize)
                .setDefaultValue(1.15f).setMin(0.4f).setMax(3.0f)
                .setSaveConsumer(v -> cfg.arrowSize = v).build());

        visual.addEntry(eb.startFloatField(Text.literal("Arrow Lifetime (seconds)"), cfg.arrowLifetime)
                .setDefaultValue(1.8f).setMin(0.3f).setMax(6.0f)
                .setSaveConsumer(v -> cfg.arrowLifetime = v).build());

        visual.addEntry(eb.startFloatField(Text.literal("Fade Speed"), cfg.fadeSpeed)
                .setDefaultValue(1.1f).setMin(0.3f).setMax(3.0f)
                .setSaveConsumer(v -> cfg.fadeSpeed = v).build());

        visual.addEntry(eb.startIntField(Text.literal("Max Arrows on Screen"), cfg.maxArrows)
                .setDefaultValue(180).setMin(20).setMax(400)
                .setSaveConsumer(v -> cfg.maxArrows = v).build());

        visual.addEntry(eb.startBooleanToggle(Text.literal("Random Rotation"), cfg.randomRotation)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.randomRotation = v).build());

        visual.addEntry(eb.startBooleanToggle(Text.literal("Enable Glow"), cfg.enableGlow)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.enableGlow = v).build());

        visual.addEntry(eb.startBooleanToggle(Text.literal("Enable Click Ripple"), cfg.enableRipple)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.enableRipple = v).build());

        visual.addEntry(eb.startFloatField(Text.literal("Glow Strength"), cfg.glowStrength)
                .setDefaultValue(0.55f).setMin(0.0f).setMax(1.0f)
                .setSaveConsumer(v -> cfg.glowStrength = v).build());

        visual.addEntry(eb.startFloatField(Text.literal("Trail Opacity"), cfg.trailOpacity)
                .setDefaultValue(0.75f).setMin(0.1f).setMax(1.0f)
                .setSaveConsumer(v -> cfg.trailOpacity = v).build());

        visual.addEntry(eb.startIntSlider(Text.literal("Arrow Style"), cfg.arrowStyle, 0, 2)
                .setDefaultValue(1)
                .setTooltip(Text.literal("0 = Simple, 1 = Classic Pointer, 2 = Bold"))
                .setSaveConsumer(v -> cfg.arrowStyle = v)
                .build());

        // ========== AUTOMATION ==========
        ConfigCategory auto = builder.getOrCreateCategory(Text.literal("§cAutomation"));

        auto.addEntry(eb.startFloatField(Text.literal("Action Range"), cfg.actionRange)
                .setDefaultValue(4.5f).setMin(2.0f).setMax(6.0f)
                .setTooltip(Text.literal("How far action points can reach"))
                .setSaveConsumer(v -> cfg.actionRange = v).build());

        auto.addEntry(eb.startIntField(Text.literal("Action Delay (ms)"), cfg.actionDelayMs)
                .setDefaultValue(140).setMin(40).setMax(1000)
                .setSaveConsumer(v -> cfg.actionDelayMs = v).build());

        auto.addEntry(eb.startBooleanToggle(Text.literal("Auto Attack"), cfg.autoAttack)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.autoAttack = v).build());

        auto.addEntry(eb.startBooleanToggle(Text.literal("Auto Break Blocks"), cfg.autoBreak)
                .setDefaultValue(false)
                .setSaveConsumer(v -> cfg.autoBreak = v).build());

        auto.addEntry(eb.startBooleanToggle(Text.literal("Auto Place Blocks"), cfg.autoPlace)
                .setDefaultValue(false)
                .setSaveConsumer(v -> cfg.autoPlace = v).build());

        auto.addEntry(eb.startBooleanToggle(Text.literal("Prioritize Hostile Mobs"), cfg.prioritizeMobs)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.prioritizeMobs = v).build());

        auto.addEntry(eb.startBooleanToggle(Text.literal("Smart Targeting"), cfg.smartTargeting)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.smartTargeting = v).build());

        auto.addEntry(eb.startBooleanToggle(Text.literal("Attack Players"), cfg.attackPlayers)
                .setDefaultValue(false)
                .setTooltip(Text.literal("Dangerous. Keep disabled unless you know what you are doing."))
                .setSaveConsumer(v -> cfg.attackPlayers = v).build());

        auto.addEntry(eb.startIntField(Text.literal("Max Active Points"), cfg.maxActivePoints)
                .setDefaultValue(10).setMin(1).setMax(25)
                .setSaveConsumer(v -> cfg.maxActivePoints = v).build());

        auto.addEntry(eb.startFloatField(Text.literal("Point Lifetime (seconds)"), cfg.pointLifetimeSec)
                .setDefaultValue(45.0f).setMin(5.0f).setMax(300.0f)
                .setSaveConsumer(v -> cfg.pointLifetimeSec = v).build());

        // ========== PERFORMANCE ==========
        ConfigCategory perf = builder.getOrCreateCategory(Text.literal("§aPerformance"));

        perf.addEntry(eb.startBooleanToggle(Text.literal("Reduce Effects on Low FPS"), cfg.reduceParticlesWhenLowFps)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.reduceParticlesWhenLowFps = v).build());

        perf.addEntry(eb.startIntField(Text.literal("Low FPS Threshold"), cfg.lowFpsThreshold)
                .setDefaultValue(45).setMin(20).setMax(100)
                .setSaveConsumer(v -> cfg.lowFpsThreshold = v).build());

        perf.addEntry(eb.startBooleanToggle(Text.literal("Use Object Pooling"), cfg.useObjectPooling)
                .setDefaultValue(true)
                .setTooltip(Text.literal("Reduces garbage collection pressure"))
                .setSaveConsumer(v -> cfg.useObjectPooling = v).build());

        return builder.build();
    }
}
