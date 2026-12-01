package com.arrowclickfx.client;

import com.arrowclickfx.action.ActionManager;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.fx.ComboSystem;
import com.arrowclickfx.gui.CustomClickGuiScreen;
import com.arrowclickfx.render.CursorRenderer;
import com.arrowclickfx.render.WorldMarkers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ArrowClickFXClient implements ClientModInitializer {

    public static final String MOD_ID = "arrowclickfx";
    public static ModConfig CONFIG;

    public static KeyBinding menuKey;
    public static KeyBinding clearKey;
    public static KeyBinding nextPresetKey;
    public static KeyBinding addPointKey;
    public static KeyBinding toggleAutoKey;
    public static KeyBinding cinematicKey;

    private static boolean wasLeftPressed = false;
    private static boolean wasRightPressed = false;

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();
        WorldMarkers.register();

        // ===== Keybinds =====
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.arrowclickfx"
        ));

        clearKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.clear",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                "category.arrowclickfx"
        ));

        nextPresetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.next_preset",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT,
                "category.arrowclickfx"
        ));

        addPointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.add_point",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_INSERT,
                "category.arrowclickfx"
        ));

        toggleAutoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.toggle_auto",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_DELETE,
                "category.arrowclickfx"
        ));

        cinematicKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.cinematic",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                "category.arrowclickfx"
        ));

        // ===== Client Tick =====
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            // Open custom GUI
            while (menuKey.wasPressed()) {
                if (client.currentScreen instanceof CustomClickGuiScreen) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new CustomClickGuiScreen());
                }
            }

            while (clearKey.wasPressed()) {
                CursorRenderer.clearAll();
                ActionManager.clearPoints();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fCleared"), true);
            }

            while (nextPresetKey.wasPressed()) {
                CONFIG.nextPreset();
                CONFIG.save();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fPreset: §b" + CONFIG.getPresetDisplayName()), true);
            }

            while (addPointKey.wasPressed()) {
                ActionManager.addPointFromCrosshair(client);
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fPoint §7#" + ActionManager.getPoints().size()), true);
            }

            while (toggleAutoKey.wasPressed()) {
                CONFIG.enableAutomation = !CONFIG.enableAutomation;
                CONFIG.save();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fAuto: " +
                        (CONFIG.enableAutomation ? "§aON" : "§cOFF")), true);
            }

            while (cinematicKey.wasPressed()) {
                CONFIG.cinematicMode = !CONFIG.cinematicMode;
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fCinematic: " +
                        (CONFIG.cinematicMode ? "§aON" : "§cOFF")), true);
            }

            // Real mouse click detection (only when no screen or our GUI)
            if (CONFIG.enabled && CONFIG.showVisuals && !(client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen)) {
                long window = client.getWindow().getHandle();
                boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

                double mx = client.mouse.getX() * client.getWindow().getScaledWidth() / (double) client.getWindow().getWidth();
                double my = client.mouse.getY() * client.getWindow().getScaledHeight() / (double) client.getWindow().getHeight();

                if (left && !wasLeftPressed) {
                    int color = ComboSystem.modulateColor(CONFIG.leftClickColor);
                    CursorRenderer.addClick(mx, my, color, true);
                    ComboSystem.onClick();
                }
                if (right && !wasRightPressed) {
                    int color = ComboSystem.modulateColor(CONFIG.rightClickColor);
                    CursorRenderer.addClick(mx, my, color, false);
                    ComboSystem.onClick();
                }
                wasLeftPressed = left;
                wasRightPressed = right;
            } else {
                wasLeftPressed = false;
                wasRightPressed = false;
            }

            ComboSystem.tick();

            // Automation tick
            if (CONFIG.enabled && CONFIG.enableAutomation) {
                if (CONFIG.onlySingleplayer && !client.isInSingleplayer()) {
                    // Safety: do nothing on servers
                } else {
                    ActionManager.tick(client);
                }
            }
        });

        // ===== HUD =====
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || !CONFIG.enabled) return;
            if (CONFIG.cinematicMode) return; // Hide HUD in cinematic

            if (CONFIG.showHud) {
                renderHud(context, client);
            }

            // Always render click FX (even in cinematic, unless visuals disabled)
            if (CONFIG.showVisuals) {
                CursorRenderer.render(context, tickCounter.getTickProgress(false));
            }
        });
    }

    private void renderHud(DrawContext ctx, MinecraftClient client) {
        int x = CONFIG.hudX;
        int y = CONFIG.hudY;
        int color = CONFIG.accentColor;

        if (CONFIG.showPreset) {
            ctx.drawText(client.textRenderer, "§7Preset: §f" + CONFIG.getPresetDisplayName(), x, y, 0xFFFFFFFF, true);
            y += 12;
        }
        if (CONFIG.showCps) {
            String cps = String.format("CPS: %.1f", ComboSystem.getCps());
            if (ComboSystem.isOverdrive()) cps = "§c§l" + cps + " OVERDRIVE";
            ctx.drawText(client.textRenderer, cps, x, y, color, true);
            y += 12;
        }
        if (CONFIG.showPointsCount) {
            int pts = ActionManager.getPoints().size();
            String auto = CONFIG.enableAutomation ? "§aON" : "§cOFF";
            ctx.drawText(client.textRenderer, "Points: §f" + pts + " §7| Auto: " + auto, x, y, 0xFFAAAAAA, true);
            y += 12;
        }
        if (ComboSystem.getCombo() > 1) {
            ctx.drawText(client.textRenderer, "§6Combo x" + ComboSystem.getCombo(), x, y, 0xFFFFAA00, true);
        }
    }
}
