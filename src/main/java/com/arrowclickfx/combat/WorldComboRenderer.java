package com.arrowclickfx.combat;

import com.arrowclickfx.util.RenderSafety;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 3D combo counters + floating damage numbers over entities.
 * Billboarded text + pooled damage numbers.
 */
public final class WorldComboRenderer {

    // Per-entity combo
    private static final Map<Integer, ComboState> combos = new HashMap<>(32);

    // Pooled floating damage
    private static final int DMG_POOL = 48;
    private static final List<DmgNum> activeDmg = new ArrayList<>(DMG_POOL);
    private static final List<DmgNum> dmgPool = new ArrayList<>(DMG_POOL);

    static {
        for (int i = 0; i < DMG_POOL; i++) dmgPool.add(new DmgNum());
    }

    private WorldComboRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldComboRenderer::renderWorld);
    }

    public static void onHit(LivingEntity target, float damage, boolean crit) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatEnabled) return;

        int id = target.getId();
        ComboState st = combos.get(id);
        if (st == null) {
            st = new ComboState();
            combos.put(id, st);
        }
        st.count++;
        st.lastHitMs = System.currentTimeMillis();
        st.pop = 1.0f;
        st.target = target;

        if (cfg.combatDamageNumbers) {
            spawnDamage(target, damage, crit);
        }
    }

    private static void spawnDamage(LivingEntity target, float damage, boolean crit) {
        if (activeDmg.size() >= DMG_POOL) return;
        DmgNum n = dmgPool.isEmpty() ? new DmgNum() : dmgPool.remove(dmgPool.size() - 1);
        n.x = target.getX() + (Math.random() - 0.5) * 0.4;
        n.y = target.getY() + target.getHeight() * 0.8;
        n.z = target.getZ() + (Math.random() - 0.5) * 0.4;
        n.vy = 0.08 + Math.random() * 0.04;
        n.life = 1f;
        n.damage = damage;
        n.crit = crit;
        activeDmg.add(n);
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        // Expire combos
        Iterator<Map.Entry<Integer, ComboState>> it = combos.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ComboState> e = it.next();
            ComboState st = e.getValue();
            if (now - st.lastHitMs > 2200 || st.target == null || !st.target.isAlive()) {
                it.remove();
            } else {
                st.pop = Math.max(0f, st.pop - 0.08f);
            }
        }

        // Damage numbers
        for (int i = activeDmg.size() - 1; i >= 0; i--) {
            DmgNum n = activeDmg.get(i);
            n.life -= 0.035f;
            n.y += n.vy;
            n.vy *= 0.96;
            if (n.life <= 0) {
                activeDmg.remove(i);
                if (dmgPool.size() < DMG_POOL) dmgPool.add(n);
            }
        }
    }

    private static void renderWorld(WorldRenderContext context) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatEnabled || cfg.cinematicMode) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        Vec3d cam = RenderSafety.cameraPosOrNull();
        if (cam == null) return;
        TextRenderer tr = client.textRenderer;
        float tickDelta = client.getRenderTickCounter().getTickProgress(false);

        // Combo text over entities
        if (cfg.combatCombo3D) {
            for (ComboState st : combos.values()) {
                if (st.target == null || !st.target.isAlive()) continue;
                LivingEntity e = st.target;
                double x = MathHelper.lerp(tickDelta, e.lastX, e.getX()) - cam.x;
                double y = MathHelper.lerp(tickDelta, e.lastY, e.getY()) - cam.y + e.getHeight() + 0.45;
                double z = MathHelper.lerp(tickDelta, e.lastZ, e.getZ()) - cam.z;

                matrices.push();
                matrices.translate(x, y, z);
                // Billboard
                matrices.multiply(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());
                float scale = 0.025f * cfg.combatComboScale * (1f + st.pop * 0.45f);
                matrices.scale(-scale, -scale, scale);

                String text = "x" + st.count + (st.count >= 10 ? " COMBO!" : "");
                int color = comboColor(st.count);
                int w = tr.getWidth(text);
                tr.draw(text, -w / 2f, 0, color, false,
                        matrices.peek().getPositionMatrix(),
                        consumers, TextRenderer.TextLayerType.NORMAL, 0x44000000, 0x00F000F0);

                // Hunt mark for primary
                if (e == HostileMobScanner.getPrimaryTarget() || e == SmartKillEngine.getExecuteTarget()) {
                    drawHuntMark(matrices, consumers, st.count);
                }

                matrices.pop();
            }
        }

        // Floating damage
        if (cfg.combatDamageNumbers) {
            for (DmgNum n : activeDmg) {
                double x = n.x - cam.x;
                double y = n.y - cam.y;
                double z = n.z - cam.z;
                matrices.push();
                matrices.translate(x, y, z);
                matrices.multiply(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());
                float sc = 0.022f * (n.crit ? 1.35f : 1f);
                matrices.scale(-sc, -sc, sc);
                int alpha = (int) (Math.min(1f, n.life) * 255);
                String text = n.crit ? ("CRIT -" + formatDmg(n.damage) + "!") : ("-" + formatDmg(n.damage));
                int col = n.crit ? (alpha << 24) | 0x00FFEE55 : (alpha << 24) | 0x00FFFFFF;
                int w = tr.getWidth(text);
                tr.draw(text, -w / 2f, 0, col, false,
                        matrices.peek().getPositionMatrix(),
                        consumers, TextRenderer.TextLayerType.NORMAL, 0, 0x00F000F0);
                matrices.pop();
            }
        }

        // Radar pulse rings under scanned mobs
        if (HostileMobScanner.isPulseActive() || cfg.combatShowMarkers) {
            VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
            for (LivingEntity e : HostileMobScanner.getLastResults()) {
                double x = e.getX() - cam.x;
                double y = e.getY() - cam.y + 0.05;
                double z = e.getZ() - cam.z;
                float danger = Math.min(1f, e.getMaxHealth() / 40f);
                float r = 0.3f + danger * 0.7f;
                float g = 1f - danger * 0.7f;
                float b = 0.15f;
                drawGroundRing(matrices, lines, x, y, z, 0.55f, r, g, b, 0.75f);
            }

            // Expanding pulse
            if (HostileMobScanner.isPulseActive()) {
                double px = client.player.getX() - cam.x;
                double py = client.player.getY() - cam.y;
                double pz = client.player.getZ() - cam.z;
                float pr = HostileMobScanner.getPulseRadius();
                float alpha = 1f - (pr / cfg.combatScanRadius);
                drawGroundRing(matrices, lines, px, py, pz, pr, 0.2f, 0.9f, 1f, alpha * 0.6f);
            }
        }
    }

    private static void drawHuntMark(MatrixStack matrices, VertexConsumerProvider consumers, int combo) {
        // Small rotating diamond above combo text
        matrices.push();
        matrices.translate(0, -12, 0);
        VertexConsumer buf = consumers.getBuffer(RenderLayers.lines());
        Matrix4f mat = matrices.peek().getPositionMatrix();
        float s = 6f;
        float t = (System.currentTimeMillis() % 2000) / 2000f * 6.28f;
        float cs = (float) Math.cos(t);
        float sn = (float) Math.sin(t);
        // diamond
        line(buf, mat, 0, -s, 0, s * cs, 0, s * sn, 1f, 0.3f, 0.3f, 0.9f);
        line(buf, mat, s * cs, 0, s * sn, 0, s, 0, 1f, 0.3f, 0.3f, 0.9f);
        line(buf, mat, 0, s, 0, -s * cs, 0, -s * sn, 1f, 0.3f, 0.3f, 0.9f);
        line(buf, mat, -s * cs, 0, -s * sn, 0, -s, 0, 1f, 0.3f, 0.3f, 0.9f);
        matrices.pop();
    }

    private static void drawGroundRing(MatrixStack matrices, VertexConsumer buf,
                                       double x, double y, double z, float radius,
                                       float r, float g, float b, float a) {
        matrices.push();
        matrices.translate(x, y, z);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        int seg = 20;
        for (int i = 0; i < seg; i++) {
            float a0 = (float) (i * Math.PI * 2 / seg);
            float a1 = (float) ((i + 1) * Math.PI * 2 / seg);
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            line(buf, mat, x0, 0, z0, x1, 0, z1, r, g, b, a);
        }
        matrices.pop();
    }

    private static void line(VertexConsumer buf, Matrix4f mat,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0).lineWidth(2.0f);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0).lineWidth(2.0f);
    }

    private static int comboColor(int count) {
        if (count >= 25) {
            float h = (System.currentTimeMillis() % 1000) / 1000f * 360f;
            return 0xFF000000 | hsb(h);
        }
        if (count >= 15) return 0xFFFFCC00;
        if (count >= 10) return 0xFFCC66FF;
        if (count >= 5) return 0xFF66CCFF;
        return 0xFFFFFFFF;
    }

    private static int hsb(float hue) {
        float c = 1f, x = 1f - Math.abs((hue / 60f) % 2 - 1);
        float r = 0, g = 0, b = 0;
        if (hue < 60) { r = c; g = x; }
        else if (hue < 120) { r = x; g = c; }
        else if (hue < 180) { g = c; b = x; }
        else if (hue < 240) { g = x; b = c; }
        else if (hue < 300) { r = x; b = c; }
        else { r = c; b = x; }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    private static String formatDmg(float d) {
        if (d == (int) d) return String.valueOf((int) d);
        return String.format("%.1f", d);
    }

    /** HUD overlay: style rank + banners */
    public static void renderHud(DrawContext ctx) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.combatEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || cfg.cinematicMode) return;

        int sw = ctx.getScaledWindowWidth();

        // Style rank
        if (cfg.combatStyleRank) {
            CombatStyleTracker.Rank rank = CombatStyleTracker.getRank();
            String label = "§l" + rank.label;
            int w = client.textRenderer.getWidth(rank.label);
            ctx.drawText(client.textRenderer, label, sw - w - 14, 14, rank.color, true);
            // small bar
            float pct = Math.min(1f, CombatStyleTracker.getStylePoints() / 80f);
            ctx.fill(sw - 62, 28, sw - 12, 32, 0xFF222222);
            ctx.fill(sw - 62, 28, sw - 62 + (int) (50 * pct), 32, rank.color);
        }

        // Banner
        String banner = CombatStyleTracker.getBanner();
        if (banner != null) {
            int w = client.textRenderer.getWidth(banner);
            ctx.drawText(client.textRenderer, "§6§l" + banner, sw / 2 - w / 2, 50, 0xFFFFCC00, true);
        }

        // Execute hint
        if (SmartKillEngine.isExecuteActive()) {
            ctx.drawText(client.textRenderer, "§c§lEXECUTE", sw / 2 - 30, 64, 0xFFFF3333, true);
        }
    }

    private static final class ComboState {
        int count;
        long lastHitMs;
        float pop;
        LivingEntity target;
    }

    private static final class DmgNum {
        double x, y, z, vy;
        float life, damage;
        boolean crit;
    }
}
