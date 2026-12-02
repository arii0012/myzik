package com.arrowclickfx.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/**
 * Null-safe helpers for client render/tick (prevents crashes during world load).
 */
public final class RenderSafety {

    private RenderSafety() {}

    public static boolean worldReady() {
        MinecraftClient c = MinecraftClient.getInstance();
        return c != null && c.player != null && c.world != null && c.gameRenderer != null;
    }

    public static Vec3d cameraPosOrNull() {
        try {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c == null || c.gameRenderer == null) return null;
            Camera cam = c.gameRenderer.getCamera();
            if (cam == null) return null;
            return cam.getCameraPos();
        } catch (Throwable t) {
            return null;
        }
    }
}
