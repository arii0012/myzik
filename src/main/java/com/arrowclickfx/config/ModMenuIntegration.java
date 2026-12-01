package com.arrowclickfx.config;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.text.Text;

/**
 * Cloth Config + Mod Menu integration (fallback UI).
 * Primary UI is CustomClickGuiScreen (Right Shift).
 */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            ModConfig cfg = ArrowClickFXClient.CONFIG;

            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Text.literal("ArrowClickFX Config"))
                    .setSavingRunnable(cfg::save);

            ConfigEntryBuilder entry = builder.entryBuilder();

            // --- General ---
            ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
            general.addEntry(entry.startBooleanToggle(Text.literal("Enabled"), cfg.enabled)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enabled = v).build());
            general.addEntry(entry.startBooleanToggle(Text.literal("Show Visuals"), cfg.showVisuals)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.showVisuals = v).build());
            general.addEntry(entry.startBooleanToggle(Text.literal("Only Singleplayer"), cfg.onlySingleplayer)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.onlySingleplayer = v).build());
            general.addEntry(entry.startBooleanToggle(Text.literal("Cinematic Mode"), cfg.cinematicMode)
                    .setDefaultValue(false).setSaveConsumer(v -> cfg.cinematicMode = v).build());

            // --- Visuals ---
            ConfigCategory visuals = builder.getOrCreateCategory(Text.literal("Visuals"));
            visuals.addEntry(entry.startBooleanToggle(Text.literal("Glow"), cfg.enableGlow)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enableGlow = v).build());
            visuals.addEntry(entry.startBooleanToggle(Text.literal("Ripple"), cfg.enableRipple)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enableRipple = v).build());
            visuals.addEntry(entry.startBooleanToggle(Text.literal("Trail"), cfg.enableTrail)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enableTrail = v).build());
            visuals.addEntry(entry.startBooleanToggle(Text.literal("Ghost Echo"), cfg.enableGhostEcho)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enableGhostEcho = v).build());
            visuals.addEntry(entry.startFloatField(Text.literal("Arrow Size"), cfg.arrowSize)
                    .setDefaultValue(1.0f).setMin(0.3f).setMax(3.0f)
                    .setSaveConsumer(v -> cfg.arrowSize = v).build());
            visuals.addEntry(entry.startFloatField(Text.literal("Arrow Lifetime"), cfg.arrowLifetime)
                    .setDefaultValue(0.55f).setMin(0.15f).setMax(2.0f)
                    .setSaveConsumer(v -> cfg.arrowLifetime = v).build());
            visuals.addEntry(entry.startIntField(Text.literal("Max Arrows"), cfg.maxArrows)
                    .setDefaultValue(80).setMin(10).setMax(200)
                    .setSaveConsumer(v -> cfg.maxArrows = v).build());

            // --- Automation ---
            ConfigCategory auto = builder.getOrCreateCategory(Text.literal("Automation"));
            auto.addEntry(entry.startBooleanToggle(Text.literal("Enable Automation"), cfg.enableAutomation)
                    .setDefaultValue(false).setSaveConsumer(v -> cfg.enableAutomation = v).build());
            auto.addEntry(entry.startBooleanToggle(Text.literal("Persist Points"), cfg.persistPoints)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.persistPoints = v).build());
            auto.addEntry(entry.startBooleanToggle(Text.literal("Attack"), cfg.canAttack)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.canAttack = v).build());
            auto.addEntry(entry.startBooleanToggle(Text.literal("Break Blocks"), cfg.canBreakBlocks)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.canBreakBlocks = v).build());
            auto.addEntry(entry.startBooleanToggle(Text.literal("Place Blocks"), cfg.canPlaceBlocks)
                    .setDefaultValue(false).setSaveConsumer(v -> cfg.canPlaceBlocks = v).build());
            auto.addEntry(entry.startBooleanToggle(Text.literal("Prefer Hostile"), cfg.preferHostile)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.preferHostile = v).build());
            auto.addEntry(entry.startFloatField(Text.literal("Action Radius"), cfg.actionRadius)
                    .setDefaultValue(4.5f).setMin(1.5f).setMax(8.0f)
                    .setSaveConsumer(v -> cfg.actionRadius = v).build());
            auto.addEntry(entry.startIntField(Text.literal("Action Delay (ms)"), cfg.actionDelayMs)
                    .setDefaultValue(180).setMin(50).setMax(1000)
                    .setSaveConsumer(v -> cfg.actionDelayMs = v).build());

            // --- Performance ---
            ConfigCategory perf = builder.getOrCreateCategory(Text.literal("Performance"));
            perf.addEntry(entry.startBooleanToggle(Text.literal("Reduce on Low FPS"), cfg.reduceParticlesWhenLowFps)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.reduceParticlesWhenLowFps = v).build());
            perf.addEntry(entry.startIntField(Text.literal("Low FPS Threshold"), cfg.lowFpsThreshold)
                    .setDefaultValue(45).setMin(20).setMax(100)
                    .setSaveConsumer(v -> cfg.lowFpsThreshold = v).build());
            perf.addEntry(entry.startBooleanToggle(Text.literal("Frustum Culling"), cfg.enableFrustumCulling)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enableFrustumCulling = v).build());

            // --- Combo ---
            ConfigCategory combo = builder.getOrCreateCategory(Text.literal("Combo"));
            combo.addEntry(entry.startBooleanToggle(Text.literal("Enable Combo"), cfg.enableCombo)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.enableCombo = v).build());
            combo.addEntry(entry.startBooleanToggle(Text.literal("Overdrive"), cfg.overdriveEnabled)
                    .setDefaultValue(true).setSaveConsumer(v -> cfg.overdriveEnabled = v).build());
            combo.addEntry(entry.startFloatField(Text.literal("Overdrive CPS Threshold"), cfg.overdriveThreshold)
                    .setDefaultValue(8.0f).setMin(4.0f).setMax(20.0f)
                    .setSaveConsumer(v -> cfg.overdriveThreshold = v).build());

            return builder.build();
        };
    }
}
