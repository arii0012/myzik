package com.arrowclickfx.client;

import com.arrowclickfx.action.ActionManager;
import com.arrowclickfx.ability.CursorAbilityManager;
import com.arrowclickfx.ability.CombatAbilityEngine;
import com.arrowclickfx.ability.CombatAbilityRenderer;
import com.arrowclickfx.ability.AbilityBranch;
import com.arrowclickfx.ability.SwarmEnergyManager;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import com.arrowclickfx.gui.CustomClickGuiScreen;
import com.arrowclickfx.gui.RadialAbilityWheelScreen;
import com.arrowclickfx.particle.CustomParticleRenderer;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.arrowclickfx.input.KeybindRegistry;
import com.arrowclickfx.event.PlayerEventEffects;
import com.arrowclickfx.timeline.EffectTimeline;
import com.arrowclickfx.hud.ToastManager;
import com.arrowclickfx.gui.ButtonOnlyClickGuiScreen;
import com.arrowclickfx.gui.MainMenuStyle;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.render.WorldMarkers;
import com.arrowclickfx.swarm.CursorSwarmManager;
import com.arrowclickfx.audio.AudioReactiveEngine;
import com.arrowclickfx.swarm.LaserWebMode;
import com.arrowclickfx.swarm.SwarmMagnet;
import com.arrowclickfx.swarm.DeflectorDome;
import com.arrowclickfx.swarm.EchoGhostReplay;
import com.arrowclickfx.swarm.BlueprintAssist;
import com.arrowclickfx.swarm.ParkourAssist;
import com.arrowclickfx.swarm.SwarmAmbientEffects;
import com.arrowclickfx.swarm.CinematicOverlay;
import com.arrowclickfx.swarm.SwarmLiftAssist;

import com.arrowclickfx.swarm.KillDeathFxRenderer;
import com.arrowclickfx.swarm.RemoteWorkerController;
import com.arrowclickfx.swarm.SwarmRenderer;
import com.arrowclickfx.combat.CombatStyleTracker;
import com.arrowclickfx.combat.HostileMobScanner;
import com.arrowclickfx.combat.SmartKillEngine;
import com.arrowclickfx.combat.WorldComboRenderer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ArrowClickFXClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("ArrowClickFX");
    private static long lastTickErrorLog;
    private static long lastHudErrorLog;

    public static final String MOD_ID = "arrowclickfx";
    public static final KeyBinding.Category KEY_CATEGORY = KeyBinding.Category.create(Identifier.of("arrowclickfx", "main"));
    public static ModConfig CONFIG;

    public static KeyBinding menuKey;
    public static KeyBinding clearKey;
    public static KeyBinding nextPresetKey;
    public static KeyBinding addPointKey;
    public static KeyBinding toggleAutoKey;
    public static KeyBinding cinematicKey;
    public static KeyBinding swarmToggleKey;
    public static KeyBinding swarmRemoteKey;
    public static KeyBinding combatPulseKey;
    public static KeyBinding abilityWheelKey;
    public static KeyBinding abilityUseKey;
    public static KeyBinding shieldKey;
    public static KeyBinding attackAllKey;
    public static KeyBinding scaffoldKey;

    private static boolean wasLeftPressed = false;
    private static boolean wasRightPressed = false;
    private static boolean wasDead = false;
    private static boolean wheelWasHeld = false;

    @Override
    public void onInitializeClient() {
        AbilityBranch.validateRegistry();
        CONFIG = ModConfig.load();
        com.arrowclickfx.gui.RadialAbilityWheelScreen.restoreSelection(CONFIG.selectedSwarmAbility);
        KeybindRegistry.load();
        EffectTimeline.load();
        WorldMarkers.register();
        // Render the swarm as solid baked 3D cursor models (no line buffers).
        SwarmRenderer.register();
        CombatAbilityRenderer.register();
        WorldComboRenderer.register();
        CustomParticleRenderer.register();
        MainMenuStyle.register();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KEY_CATEGORY));
        clearKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.clear", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, KEY_CATEGORY));
        nextPresetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.next_preset", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_ALT, KEY_CATEGORY));
        addPointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.add_point", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_INSERT, KEY_CATEGORY));
        toggleAutoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.toggle_auto", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_DELETE, KEY_CATEGORY));
        cinematicKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.cinematic", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, KEY_CATEGORY));
        swarmToggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.swarm_toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F9, KEY_CATEGORY));
        swarmRemoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.swarm_remote", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F10, KEY_CATEGORY));
        combatPulseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.combat_pulse", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7, KEY_CATEGORY));
        abilityWheelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.ability_wheel", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, KEY_CATEGORY));
        abilityUseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.ability_activate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, KEY_CATEGORY));
        shieldKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.shield_b", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, KEY_CATEGORY));
        attackAllKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.attack_all", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, KEY_CATEGORY));
        scaffoldKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.scaffold", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, KEY_CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            AutoSaveManager.tick(client);
            if (client.player == null || client.world == null) return;
            try {
            ThreatAwareness.tick(client, CONFIG);
            // Ignore gameplay commands while a menu or inventory screen has focus.
            boolean gameplayInput = client.currentScreen == null;
            long inputWindow = client.getWindow().getHandle();
            // Poll the physical keys directly: opening a Screen can clear KeyBinding's
            // pressed state, which previously made the V wheel close on the next tick.
            boolean shieldHeld = gameplayInput
                    && GLFW.glfwGetKey(inputWindow, GLFW.GLFW_KEY_B) == GLFW.GLFW_PRESS
                    && CONFIG.deflectorEnabled;
            DeflectorDome.setShieldHeld(shieldHeld);
            BlueprintAssist.setScaffoldHeld(gameplayInput
                    && GLFW.glfwGetKey(inputWindow, GLFW.GLFW_KEY_Z) == GLFW.GLFW_PRESS);
            while (attackAllKey.wasPressed()) {
                if (gameplayInput && CONFIG.swarmEnabled && CONFIG.combatEnabled) {
                    HostileMobScanner.triggerPulse();
                    CursorSwarmManager.commandAttackVisibleTargets(client);
                }
            }

            // V is the only radial-wheel control. The mouse wheel/middle button
            // must never open or cycle abilities: it remains available to Minecraft.
            boolean wheelHeld = GLFW.glfwGetKey(inputWindow, GLFW.GLFW_KEY_V) == GLFW.GLFW_PRESS;
            if (wheelHeld && !wheelWasHeld && client.currentScreen == null) {
                client.setScreen(new RadialAbilityWheelScreen());
            } else if (!wheelHeld && client.currentScreen instanceof RadialAbilityWheelScreen wheel) {
                wheel.commitSelection();
                client.setScreen(null);
            }
            wheelWasHeld = wheelHeld;

            // GUI
            while (menuKey.wasPressed()) {
                if (client.currentScreen instanceof CustomClickGuiScreen) client.setScreen(null);
                else if (client.currentScreen == null) client.setScreen(new ButtonOnlyClickGuiScreen());
            }
            while (clearKey.wasPressed()) {
                CursorRenderer.clearAll();
                ActionManager.clearPoints();
                CursorSwarmManager.reset();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fЭффекты очищены"), true);
            }
            while (nextPresetKey.wasPressed()) {
                CONFIG.nextPreset();
                CONFIG.save();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fPreset: §b" + CONFIG.getPresetDisplayName()), true);
            }
            while (addPointKey.wasPressed()) {
                ActionManager.addPointFromCrosshair(client);
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fТочка §7#" + ActionManager.getPoints().size()), true);
            }
            while (toggleAutoKey.wasPressed()) {
                CONFIG.enableAutomation = !CONFIG.enableAutomation;
                CONFIG.save();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fАвтоматизация: " + (CONFIG.enableAutomation ? "§aВКЛ" : "§cВЫКЛ")), true);
            }
            while (cinematicKey.wasPressed()) {
                CONFIG.cinematicMode = !CONFIG.cinematicMode;
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fКинорежим: " + (CONFIG.cinematicMode ? "§aВКЛ" : "§cВЫКЛ")), true);
            }
            while (swarmToggleKey.wasPressed()) {
                CONFIG.swarmEnabled = !CONFIG.swarmEnabled;
                CONFIG.save();
                if (!CONFIG.swarmEnabled) CursorSwarmManager.reset();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fРой: " + (CONFIG.swarmEnabled ? "§aВКЛ" : "§cВЫКЛ")), true);
            }
            while (swarmRemoteKey.wasPressed()) {
                if (CONFIG.swarmEnabled) {
                    CursorSwarmManager.toggleRemote(client);
                    client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fЭкспедиция: " +
                            (CursorSwarmManager.isRemoteActive() ? "§aАКТИВНА" : "§cВЫКЛ")), true);
                }
            }

            // Click FX
            if (CONFIG.enabled && CONFIG.showVisuals && !(client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen)) {
                long window = client.getWindow().getHandle();
                boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
                double mx = client.mouse.getX() * client.getWindow().getScaledWidth() / (double) client.getWindow().getWidth();
                double my = client.mouse.getY() * client.getWindow().getScaledHeight() / (double) client.getWindow().getHeight();

                if (left && !wasLeftPressed) {
                    CursorRenderer.addClick(mx, my, ComboSystem.modulateColor(CONFIG.leftClickColor), true);
                    ComboSystem.onClick();
                    if (CONFIG.particlesEnabled && CONFIG.particleOnClick && client.player != null) {
                        CustomParticleEngine.spawnBurst(client.player.getX(), client.player.getY() + 1.2, client.player.getZ(), 8, CONFIG.leftClickColor);
                    }
                }
                if (right && !wasRightPressed) {
                    CursorRenderer.addClick(mx, my, ComboSystem.modulateColor(CONFIG.rightClickColor), false);
                    ComboSystem.onClick();
                }
                wasLeftPressed = left;
                wasRightPressed = right;
            } else {
                wasLeftPressed = wasRightPressed = false;
            }

            ComboSystem.tick();
            KillDeathFxRenderer.tick();
            KeybindRegistry.tick(client);
            PlayerEventEffects.tick(client);
            EffectTimeline.tick(client);
            SwarmLiftAssist.tick(client);
            AudioReactiveEngine.tick(client);
            if (CONFIG.particlesEnabled) CustomParticleEngine.tick(client);

            // Action Points
            if (CONFIG.enabled && CONFIG.enableAutomation) {
                if (!CONFIG.onlySingleplayer || client.isInSingleplayer()) {
                    ActionManager.tick(client);
                }
            }

            // Combat
            if (CONFIG.combatEnabled) {
                HostileMobScanner.tick(client);
                SmartKillEngine.tick(client);
                CombatStyleTracker.tick(client);
                WorldComboRenderer.tick();
            }
            while (combatPulseKey.wasPressed()) {
                if (CONFIG.combatEnabled) HostileMobScanner.triggerPulse();
            }

            // Swarm
            if (CONFIG.swarmEnabled) {
                CursorSwarmManager.tick(client);
                RemoteWorkerController.tick(client);
                LaserWebMode.tick(client);
                SwarmMagnet.tick(client);
                DeflectorDome.tick(client);
                EchoGhostReplay.tick(client);
                ParkourAssist.tick(client);
                SwarmAmbientEffects.tick(client);
                CombatAbilityEngine.tick(client);
                CursorAbilityManager.tick(client);
            }

            // Emergency clutch and scaffold must remain active even when the visual swarm is disabled.
            BlueprintAssist.tick(client);

            // Death detection
            boolean dead = client.player.isDead() || client.player.getHealth() <= 0;
            if (dead && !wasDead) {
                CursorSwarmManager.onPlayerDeath(client);
            }
            if (!dead && wasDead) {
                // Respawned — reinit swarm
                CursorSwarmManager.reset();
            }
            wasDead = dead;
            } catch (RuntimeException t) {
                long now = System.currentTimeMillis();
                if (now - lastTickErrorLog > 5000L) {
                    lastTickErrorLog = now;
                    LOGGER.error("ArrowClickFX client tick failed; gameplay tick was safely aborted", t);
                }
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null || CONFIG == null || !CONFIG.enabled) return;

            if (!CONFIG.cinematicMode && CONFIG.showHud) {
                renderHud(context, client);
            }
            if (CONFIG.showVisuals) {
                CursorRenderer.render(context, tickCounter.getTickProgress(false));
            }
            KillDeathFxRenderer.renderOverlay(context);
            WorldComboRenderer.renderHud(context);
            ToastManager.render(context, client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());
            CinematicOverlay.render(context);
            if (CONFIG.swarmEnabled) renderEnergyHud(context, client);
            } catch (RuntimeException t) {
                long now = System.currentTimeMillis();
                if (now - lastHudErrorLog > 5000L) {
                    lastHudErrorLog = now;
                    LOGGER.error("ArrowClickFX HUD render failed", t);
                }
            }
        });
    }


    private void renderEnergyHud(DrawContext ctx, MinecraftClient client) {
        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        int barWidth = 94;
        int x = width - barWidth - 12;
        int y = height - 58;
        float energy = SwarmEnergyManager.getDisplayedEnergy();
        ctx.fill(x - 7, y - 15, x + barWidth + 7, y + 10, 0xA90A1220);
        ctx.drawText(client.textRenderer, "SWARM CHARGE", x, y - 12, 0xFFB7DFFF, false);
        ctx.drawText(client.textRenderer, String.format(java.util.Locale.ROOT, "%.0f / %.0f", energy,
                SwarmEnergyManager.MAX), x + barWidth - 42, y - 12, 0xFFFFFFFF, false);
        ctx.fill(x, y, x + barWidth, y + 5, 0xFF263448);
        int fill = (int) (barWidth * SwarmEnergyManager.getProgress());
        if (fill > 0) ctx.fill(x, y, x + fill, y + 5, 0xFF46D9FF);
        ctx.fill(x, y + 6, x + barWidth, y + 7, 0x663B91B8);
    }

    private void renderHud(DrawContext ctx, MinecraftClient client) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(CONFIG.hudScale, CONFIG.hudScale);
        int x = CONFIG.hudX;
        int y = CONFIG.hudY;
        int accent = CONFIG.accentColor;

        // A lightweight adaptive card gives the HUD a consistent visual frame.
        int visibleRows = 0;
        if (CONFIG.showPreset) visibleRows++;
        if (CONFIG.showCps && CONFIG.hudWidgetCps) visibleRows++;
        if (CONFIG.showPointsCount) visibleRows++;
        if (CONFIG.showPerformanceStats && CONFIG.hudWidgetFps) visibleRows++;
        if (CONFIG.hudWidgetCombo && ComboSystem.getCombo() > 1) visibleRows++;
        int extraHeight = 0;
        if (CONFIG.hudWidgetSwarm && CONFIG.swarmEnabled) {
            visibleRows++;
            extraHeight += 9; // stamina bar
            if (CONFIG.swarmDifficulty == com.arrowclickfx.swarm.SwarmDifficultyMode.HARDCORE) extraHeight += 9;
            if (CursorSwarmManager.isRemoteActive()) visibleRows++;
        }
        if (CONFIG.hudWidgetRadar && CONFIG.threatWarningsEnabled && ThreatAwareness.hasThreat()) extraHeight += 19;
        int panelHeight = Math.max(20, visibleRows * 11 + extraHeight + 10);
        int panelWidth = 224;
        if (CONFIG.hudWidgetRadar && CONFIG.threatWarningsEnabled && ThreatAwareness.hasThreat()) {
            String radarMeasure = "⚠ ВИДИМЫХ УГРОЗ: " + ThreatAwareness.visibleThreatCount()
                    + " | Ближайший: " + ThreatAwareness.threatName() + " ("
                    + Math.round(ThreatAwareness.threatDistance() * 10.0) / 10.0 + " м)";
            panelWidth = Math.max(panelWidth, client.textRenderer.getWidth(radarMeasure) + 18);
        }
        if (CONFIG.showPerformanceStats && CONFIG.hudWidgetFps) {
            String statsMeasure = "FPS " + client.getCurrentFps() + " | Рой "
                    + CursorSwarmManager.getAlive() + " | Задачи " + ActionManager.getPoints().size();
            panelWidth = Math.max(panelWidth, client.textRenderer.getWidth(statsMeasure) + 18);
        }
        if (CONFIG.hudCardBackground) {
            int alpha = Math.round(CONFIG.hudCardOpacity * 255.0f) << 24;
            ctx.fill(x - 6, y - 6, x + panelWidth, y + panelHeight - 6, alpha | 0x00101828);
            if (CONFIG.hudCardAccentRail) {
                ctx.fill(x - 6, y - 6, x - 3, y + panelHeight - 6, accent);
            }
            ctx.fill(x - 3, y - 6, x + panelWidth, y - 5, 0x44FFFFFF);
        }

        if (CONFIG.showPreset) {
            ctx.drawText(client.textRenderer, "§7Тема: §f" + com.arrowclickfx.gui.RussianLocalization.translate(CONFIG.getPresetDisplayName()), x, y, 0xFFFFFFFF, true);
            y += 11;
        }
        if (CONFIG.showCps && CONFIG.hudWidgetCps) {
            String cps = String.format("КЛИК/С: %.1f", ComboSystem.getCps());
            if (ComboSystem.isOverdrive()) cps = "§c§l" + cps + " УСИЛЕНИЕ";
            ctx.drawText(client.textRenderer, cps, x, y, accent, true);
            y += 11;
        }
        if (CONFIG.showPointsCount) {
            String auto = CONFIG.enableAutomation ? "§aВКЛ" : "§cВЫКЛ";
            ctx.drawText(client.textRenderer, "Точки: §f" + ActionManager.getPoints().size() + " §7| Авто: " + auto, x, y, 0xFFAAAAAA, true);
            y += 11;
        }
        if (CONFIG.showPerformanceStats && CONFIG.hudWidgetFps) {
            int fps = client.getCurrentFps();
            String performance = "§bFPS §f" + fps + " §7| Рой §f" + CursorSwarmManager.getAlive()
                    + " §7| Задачи §f" + ActionManager.getPoints().size();
            ctx.drawText(client.textRenderer, performance, x, y, 0xFFE0EAF5, true);
            y += 11;
        }
        if (CONFIG.hudWidgetCombo && ComboSystem.getCombo() > 1) {
            ctx.drawText(client.textRenderer, "§6Комбо x" + ComboSystem.getCombo(), x, y, 0xFFFFAA00, true);
            y += 11;
        }

        // Swarm HUD
        if (CONFIG.hudWidgetSwarm && CONFIG.swarmEnabled) {
            y += 4;
            ctx.drawText(client.textRenderer, "§bРой §f" + CursorSwarmManager.getAlive() +
                    " §7| " + com.arrowclickfx.gui.RussianLocalization.translate(CONFIG.swarmBehavior.displayName), x, y, 0xFFFFFFFF, true);
            y += 11;

            // Stamina bar
            int barW = 60;
            ctx.fill(x, y, x + barW, y + 5, 0xFF222222);
            int st = (int) (CursorSwarmManager.getStamina() * barW);
            ctx.fill(x, y, x + st, y + 5, 0xFF44FF88);
            ctx.drawText(client.textRenderer, "СТА", x + barW + 4, y - 1, 0xFF88FFAA, false);
            y += 9;

            if (CONFIG.swarmDifficulty == com.arrowclickfx.swarm.SwarmDifficultyMode.HARDCORE) {
                ctx.fill(x, y, x + barW, y + 5, 0xFF222222);
                int hu = (int) (CursorSwarmManager.getHunger() * barW);
                ctx.fill(x, y, x + hu, y + 5, 0xFFFFAA44);
                ctx.drawText(client.textRenderer, "ГОЛ", x + barW + 4, y - 1, 0xFFFFCC88, false);
                y += 9;
            }

            if (CursorSwarmManager.isRemoteActive()) {
                ctx.drawText(client.textRenderer, "§e§lУДАЛЁННАЯ РАБОТА", x, y, 0xFFFFFF55, true);
            }
        }

        if (CONFIG.hudWidgetRadar && CONFIG.threatWarningsEnabled && ThreatAwareness.hasThreat()) {
            double metres = Math.round(ThreatAwareness.threatDistance() * 10.0) / 10.0;
            int threats = ThreatAwareness.visibleThreatCount();
            String warning = "§c⚠ ВИДИМЫХ УГРОЗ: §f" + threats + " §7| Ближайший: "
                    + ThreatAwareness.threatName() + " (" + metres + " м)";
            int warningY = y + 3;
            int warningW = client.textRenderer.getWidth(warning);
            ctx.fill(x - 4, warningY - 4, x + warningW + 8, warningY + 12, 0xB8201018);
            ctx.fill(x - 4, warningY - 4, x - 2, warningY + 12, 0xFFFF5555);
            ctx.drawText(client.textRenderer, warning, x, warningY, 0xFFFFFFFF, true);
        }
        ctx.getMatrices().popMatrix();
    }
}
