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
        return parent -> createConfigScreen(parent);
    }

    public static Screen createConfigScreen(Screen parent) {
        ModConfig cfg = com.arrowclickfx.client.ArrowClickFXClient.CONFIG;

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("ArrowClickFX Settings"))
                .setSavingRunnable(cfg::save);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        // General
        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
        general.addEntry(entryBuilder.startBooleanToggle(Text.literal("Enabled"), cfg.enabled)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.enabled = v)
                .build());
        general.addEntry(entryBuilder.startBooleanToggle(Text.literal("Only in Singleplayer"), cfg.onlySingleplayer)
                .setDefaultValue(true)
                .setTooltip(Text.literal("Recommended: disable automation on multiplayer servers"))
                .setSaveConsumer(v -> cfg.onlySingleplayer = v)
                .build());
        general.addEntry(entryBuilder.startBooleanToggle(Text.literal("Show Visual Arrows"), cfg.showVisuals)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.showVisuals = v)
                .build());
        general.addEntry(entryBuilder.startBooleanToggle(Text.literal("Enable Automation"), cfg.enableAutomation)
                .setDefaultValue(false)
                .setTooltip(Text.literal("Allows virtual points to attack / break / place"))
                .setSaveConsumer(v -> cfg.enableAutomation = v)
                .build());

        // Visual
        ConfigCategory visual = builder.getOrCreateCategory(Text.literal("Visual"));
        visual.addEntry(entryBuilder.startFloatField(Text.literal("Arrow Size"), cfg.arrowSize)
                .setDefaultValue(1.0f).setMin(0.3f).setMax(3.0f)
                .setSaveConsumer(v -> cfg.arrowSize = v).build());
        visual.addEntry(entryBuilder.startFloatField(Text.literal("Arrow Lifetime (sec)"), cfg.arrowLifetime)
                .setDefaultValue(1.5f).setMin(0.3f).setMax(5.0f)
                .setSaveConsumer(v -> cfg.arrowLifetime = v).build());
        visual.addEntry(entryBuilder.startIntField(Text.literal("Max Arrows"), cfg.maxArrows)
                .setDefaultValue(120).setMin(20).setMax(300)
                .setSaveConsumer(v -> cfg.maxArrows = v).build());
        visual.addEntry(entryBuilder.startBooleanToggle(Text.literal("Random Rotation"), cfg.randomRotation)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.randomRotation = v).build());

        // Automation
        ConfigCategory auto = builder.getOrCreateCategory(Text.literal("Automation"));
        auto.addEntry(entryBuilder.startFloatField(Text.literal("Action Range"), cfg.actionRange)
                .setDefaultValue(4.5f).setMin(2.0f).setMax(6.0f)
                .setSaveConsumer(v -> cfg.actionRange = v).build());
        auto.addEntry(entryBuilder.startIntField(Text.literal("Action Delay (ms)"), cfg.actionDelayMs)
                .setDefaultValue(150).setMin(50).setMax(1000)
                .setSaveConsumer(v -> cfg.actionDelayMs = v).build());
        auto.addEntry(entryBuilder.startBooleanToggle(Text.literal("Auto Attack"), cfg.autoAttack)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.autoAttack = v).build());
        auto.addEntry(entryBuilder.startBooleanToggle(Text.literal("Auto Break Blocks"), cfg.autoBreak)
                .setDefaultValue(false)
                .setSaveConsumer(v -> cfg.autoBreak = v).build());
        auto.addEntry(entryBuilder.startBooleanToggle(Text.literal("Auto Place Blocks"), cfg.autoPlace)
                .setDefaultValue(false)
                .setSaveConsumer(v -> cfg.autoPlace = v).build());
        auto.addEntry(entryBuilder.startIntField(Text.literal("Max Active Points"), cfg.maxActivePoints)
                .setDefaultValue(8).setMin(1).setMax(20)
                .setSaveConsumer(v -> cfg.maxActivePoints = v).build());

        return builder.build();
    }
}
