package com.arrowclickfx.client;

import com.arrowclickfx.action.ActionManager;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.render.CursorRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ArrowClickFXClient implements ClientModInitializer {

    public static final String MOD_ID = "arrowclickfx";
    public static ModConfig CONFIG;

    public static KeyBinding toggleKey;
    public static KeyBinding clearKey;
    public static KeyBinding nextPresetKey;
    public static KeyBinding addPointKey;
    public static KeyBinding toggleAutoKey;

    private static boolean wasLeftPressed = false;
    private static boolean wasRightPressed = false;

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();

        // ===== Keybinds =====
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowclickfx.toggle",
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

        // ===== Tick =====
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            // Keybinds
            while (toggleKey.wasPressed()) {
                CONFIG.enabled = !CONFIG.enabled;
                CONFIG.save();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §f" + (CONFIG.enabled ? "§aEnabled" : "§cDisabled")), true);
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
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fPoint added (" + ActionManager.getPoints().size() + ")"), true);
            }

            while (toggleAutoKey.wasPressed()) {
                CONFIG.enableAutomation = !CONFIG.enableAutomation;
                CONFIG.save();
                client.player.sendMessage(Text.literal("§e[ArrowClickFX] §fAutomation: " + (CONFIG.enableAutomation ? "§aON" : "§cOFF")), true);
            }

            // Real mouse click detection for visuals
            if (CONFIG.enabled && CONFIG.showVisuals) {
                long window = client.getWindow().getHandle();
                boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

                double mx = client.mouse.getX() * client.getWindow().getScaledWidth() / client.getWindow().getWidth();
                double my = client.mouse.getY() * client.getWindow().getScaledHeight() / client.getWindow().getHeight();

                if (left && !wasLeftPressed) {
                    CursorRenderer.addClick(mx, my, CONFIG.leftClickColor, true);
                }
                if (right && !wasRightPressed) {
                    CursorRenderer.addClick(mx, my, CONFIG.rightClickColor, false);
                }

                wasLeftPressed = left;
                wasRightPressed = right;
            }

            // Automation tick
            if (CONFIG.enabled) {
                ActionManager.tick(client);
            }
        });

        // ===== Render =====
        // HudRenderCallback still works on 1.21.11 (deprecated but functional).
        // Prefer getTickProgress over the old getTickDelta name.
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            if (!CONFIG.enabled) return;

            float delta = 1.0f;
            try {
                // Yarn 1.21.11: RenderTickCounter#getTickProgress(boolean)
                delta = tickCounter.getTickProgress(false);
            } catch (Throwable t) {
                // Fallback for older mappings / future renames
                try {
                    delta = (float) tickCounter.getClass()
                            .getMethod("getTickDelta", boolean.class)
                            .invoke(tickCounter, false);
                } catch (Exception ignored) {}
            }

            CursorRenderer.render(drawContext, delta);

            // Richer HUD status
            if (CONFIG.showHudInfo) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player != null) {
                    String auto = CONFIG.enableAutomation ? "§a●AUTO" : "§c○AUTO";
                    String pts = "§fPts:§b" + ActionManager.getPoints().size();
                    String preset = "§f" + CONFIG.getPresetDisplayName();
                    drawContext.drawTextWithShadow(client.textRenderer,
                            "§eACFX §7| " + preset + " " + auto + " §7| " + pts,
                            8, 8, 0xFFFFFFFF);
                }
            }
        });
    }
}
