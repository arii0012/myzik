package com.arrowclickfx.client;

import com.arrowclickfx.action.ActionManager;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.render.CursorRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ArrowClickFXClient implements ClientModInitializer {

    public static final String MOD_ID = "arrowclickfx";
    public static ModConfig CONFIG;
    public static KeyBinding toggleKey;
    public static KeyBinding clearKey;
    public static KeyBinding nextPresetKey;
    public static KeyBinding addPointKey;

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();

        // Keybinds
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

        // Tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            while (toggleKey.wasPressed()) {
                CONFIG.enabled = !CONFIG.enabled;
                CONFIG.save();
            }

            while (clearKey.wasPressed()) {
                CursorRenderer.clearAll();
                ActionManager.clearPoints();
            }

            while (nextPresetKey.wasPressed()) {
                CONFIG.nextPreset();
                CONFIG.save();
            }

            while (addPointKey.wasPressed()) {
                if (client.crosshairTarget != null) {
                    ActionManager.addPointFromCrosshair(client);
                }
            }

            if (CONFIG.enabled) {
                ActionManager.tick(client);
            }
        });

        // Render
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            if (CONFIG.enabled) {
                CursorRenderer.render(drawContext, tickCounter.getTickDelta(false));
            }
        });
    }
}
