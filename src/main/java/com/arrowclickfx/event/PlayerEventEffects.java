package com.arrowclickfx.event;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.hud.ToastManager;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Lightweight client-side event recognizer. It reacts only to local player state
 * transitions and emits cosmetic feedback; it never changes movement or combat.
 */
public final class PlayerEventEffects {
    private static float lastHealth = -1f;
    private static boolean wasGrounded = true;
    private static boolean wasSprinting = false;
    private static boolean initialized = false;
    private static long lastDamageNoticeMs = 0L;

    private PlayerEventEffects() {}

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            initialized = false;
            lastHealth = -1f;
            return;
        }

        PlayerEntity player = client.player;
        float health = player.getHealth();
        boolean grounded = player.isOnGround();
        boolean sprinting = player.isSprinting();

        if (!initialized) {
            lastHealth = health;
            wasGrounded = grounded;
            wasSprinting = sprinting;
            initialized = true;
            return;
        }

        if (ArrowClickFXClient.CONFIG.enabled && ArrowClickFXClient.CONFIG.eventEffectsEnabled) {
            if (wasGrounded && !grounded && player.getVelocity().y > 0.08) {
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.15, player.getZ(),
                        5, ArrowClickFXClient.CONFIG.accentColor);
            }

            if (health + 0.01f < lastHealth) {
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.9, player.getZ(),
                        7, 0xFFFF6677);
                long now = System.currentTimeMillis();
                if (now - lastDamageNoticeMs > 1800L) {
                    ToastManager.push("Событие", "Получен урон");
                    lastDamageNoticeMs = now;
                }
            }

            if (!wasSprinting && sprinting) {
                CustomParticleEngine.spawnBurst(player.getX(), player.getY() + 0.1, player.getZ(),
                        3, 0xFF75D9FF);
            }
        }

        lastHealth = health;
        wasGrounded = grounded;
        wasSprinting = sprinting;
    }

    public static void reset() {
        initialized = false;
        lastHealth = -1f;
        wasGrounded = true;
        wasSprinting = false;
    }
}
