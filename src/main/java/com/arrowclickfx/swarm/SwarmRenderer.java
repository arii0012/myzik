package com.arrowclickfx.swarm;

import com.arrowclickfx.anim.RibbonTrailRenderer;
import com.arrowclickfx.audio.AudioReactiveEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.ability.CursorAbilityManager;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.util.RenderSafety;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import com.arrowclickfx.combat.HostileMobScanner;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class SwarmRenderer {

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(SwarmRenderer::afterEntities);
    }

    private static void afterEntities(WorldRenderContext context) {
        try {
            ModConfig cfg = ArrowClickFXClient.CONFIG;
            if (cfg == null || !cfg.swarmEnabled) return;
            if (!RenderSafety.worldReady()) return;

            int count = CursorSwarmManager.getAgentCount();
            MatrixStack matrices = context.matrices();
            VertexConsumerProvider consumers = context.consumers();
            if (matrices == null || consumers == null) return;

            Vec3d cam = RenderSafety.cameraPosOrNull();
            if (cam == null) return;

            float time = (System.currentTimeMillis() % 100000) / 1000f;
            // More helpers make the visual swarm feel livelier without changing world interactions.
            float density = Math.max(0, count - 1);
            float visualTempo = 1f + Math.min(0.18f, density * 0.0025f);
            float ascension = 1f + (Math.max(1, Math.min(5, cfg.swarmAscensionTier)) - 1) * 0.075f;
            float cinematicBoost = cfg.cinematicMode ? 1.22f : 1f;
            float glow = (cfg.audioReactive ? AudioReactiveEngine.glowBoost() : 1f)
                    * (1f + Math.min(0.10f, density * 0.0015f))
                    * ascension * cinematicBoost;

            SwarmVisualForm visualForm = cfg.swarmVisualForm == null
                    ? SwarmVisualForm.TRUE_3D : cfg.swarmVisualForm;
            MinecraftClient renderClient = MinecraftClient.getInstance();
            boolean firstPerson = renderClient.player != null && renderClient.options.getPerspective().isFirstPerson();
            Vec3d viewForward = renderClient.player == null ? Vec3d.ZERO : renderClient.player.getRotationVec(1.0f);
            float evolutionScale = SwarmEvolutionSystem.getScale(renderClient);
            float densityScale = count > 40 ? Math.max(0.55f, 1.0f - (count - 40) * 0.0018f) : 1.0f;

            if (count > 0 && visualForm != SwarmVisualForm.GHOUL_KAGUNE) {
                if (cfg.swarmRibbonTrails && count <= 72) {
                    RibbonTrailRenderer.capture();
                    RibbonTrailRenderer.render(matrices, consumers, cam, time * visualTempo);
                }

                VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());
                SwarmVisualStyle style = cfg.swarmVisualStyle != null ? cfg.swarmVisualStyle : SwarmVisualStyle.CRYSTAL;

                for (int i = 0; i < count; i++) {
                    double worldX = CursorSwarmManager.getX(i);
                    double worldY = CursorSwarmManager.getY(i);
                    double worldZ = CursorSwarmManager.getZ(i);
                    double ax = worldX - cam.x;
                    double ay = worldY - cam.y;
                    double az = worldZ - cam.z;
                    double distanceSq = ax * ax + ay * ay + az * az;
                    if (distanceSq > 36 * 36) continue;
                    // Keep the first-person sightline clear: near-camera agents in the
                    // forward cone are hidden rather than drawn over the crosshair.
                    if (firstPerson && distanceSq < 64.0) {
                        double invDistance = 1.0 / Math.sqrt(Math.max(1.0e-5, distanceSq));
                        double facing = (ax * viewForward.x + ay * viewForward.y + az * viewForward.z) * invDistance;
                        if (facing > 0.38 && distanceSq < 30.25) continue;
                    }

                    boolean worker = CursorSwarmManager.isMiningAgent(i);
                    float s = CursorSwarmManager.getSize(i) * glow * evolutionScale * densityScale
                            * (worker ? 3.4f : 1f);
                    int col = CursorSwarmManager.getColor(i);
                    float r = ((col >> 16) & 0xFF) / 255f;
                    float g = ((col >> 8) & 0xFF) / 255f;
                    float b = (col & 0xFF) / 255f;
                    float a = Math.min(0.88f, Math.max(0.28f, ((col >> 24) & 0xFF) / 255f));

                    float pulse = 1f + (0.08f + Math.min(0.035f, density * 0.0007f))
                            * (float) Math.sin(CursorSwarmManager.getPhase(i) * 2 * visualTempo);
                    float stretch = cfg.swarmBanking ? 1f + 0.12f * pulse : 1f;
                    if (style == SwarmVisualStyle.SPIRIT && cfg.additiveGlow) stretch *= 1.12f;

                    matrices.push();
                    matrices.translate(ax, ay, az);
                    matrices.scale(s * pulse * stretch, s * pulse, s * pulse);
                    Matrix4f mat = matrices.peek().getPositionMatrix();

                    if (worker) {
                        drawMiningWorker(buffer, mat, r, g, b, a);
                    } else if (visualForm == SwarmVisualForm.PARASITE) {
                        drawParasite(buffer, mat, time, CursorSwarmManager.getPhase(i), r, g, b, a);
                    } else if (count > 120) {
                        // Dense swarms use the lightweight glyph path to keep frame time stable.
                        drawMinimal(buffer, mat, r, g, b, a);
                    } else {
                        switch (style) {
                            case ANIME -> drawAnime(buffer, mat, r, g, b, a);
                            case WIREFRAME -> drawWire(buffer, mat, r, g, b, a);
                            case RETRO -> drawRetro(buffer, mat, r, g, b, a);
                            case SPIRIT -> drawSpirit(buffer, mat, r, g, b, a);
                            case MINIMAL -> drawMinimal(buffer, mat, r, g, b, a);
                            case AURORA -> drawAurora(buffer, mat, r, g, b, a);
                            case ORBITAL -> drawOrbital(buffer, mat, time, r, g, b, a);
                            case GOD_WAND -> drawOrbital(buffer, mat, time, Math.max(r, 0.84f), Math.max(g, 0.66f), Math.max(b, 0.30f), a);
                            default -> drawCrystal(buffer, mat, r, g, b, a);
                        }
                    }
                    if (cfg.additiveGlow && (count <= 24 || (count <= 120 && i % 3 == 0))) {
                        drawHalo(buffer, mat, time * visualTempo, CursorSwarmManager.getPhase(i), r, g, b, a);
                    }
                    matrices.pop();
                }
            }

            if (visualForm == SwarmVisualForm.GHOUL_KAGUNE) {
                SwarmKagunePhysics.render(matrices, consumers, cam, time);
            }
            renderAbilityConstructs(matrices, consumers, cam, time);

            if ((cfg.swarmAscensionTier >= 4 || SwarmLiftAssist.isActive()) && MinecraftClient.getInstance().player != null) {
                renderAscension(matrices, consumers, cam, time, Math.max(4, cfg.swarmAscensionTier));
            }

            LaserWebMode.render(matrices, consumers, cam, time);
            EchoGhostReplay.render(matrices, consumers, cam);

            // Persistent order markers: cyan for the selected mob, amber for the selected block.
            if (CursorSwarmManager.isManualFocusTarget() || CursorSwarmManager.isManualMiningTarget()) {
                VertexConsumer orderBuffer = consumers.getBuffer(RenderLayers.lines());
                Matrix4f orderMat = matrices.peek().getPositionMatrix();
                Entity orderedEntity = CursorSwarmManager.isManualFocusTarget()
                        ? CursorSwarmManager.getFocusTarget() : null;
                if (orderedEntity != null && !orderedEntity.isRemoved()) {
                    net.minecraft.util.math.Box box = orderedEntity.getBoundingBox().expand(0.10);
                    drawOrderBox(orderBuffer, orderMat, box, cam, 0.30f, 0.88f, 1.0f, 0.95f);
                }
                net.minecraft.util.math.BlockPos orderedBlock = CursorSwarmManager.isManualMiningTarget()
                        ? CursorSwarmManager.getMiningTarget() : null;
                if (orderedBlock != null) {
                    net.minecraft.util.math.Box box = new net.minecraft.util.math.Box(orderedBlock).expand(0.035);
                    drawOrderBox(orderBuffer, orderMat, box, cam, 1.0f, 0.72f, 0.25f, 0.95f);
                }
            }

            // One clean tether per visible character in radar range; never one line per cursor.
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && cfg.combatShowMarkers) {
                VertexConsumer threatBuffer = consumers.getBuffer(RenderLayers.lines());
                    double px = mc.player.getX() - cam.x;
                    double py = mc.player.getY() + mc.player.getHeight() * 0.55 - cam.y;
                    double pz = mc.player.getZ() - cam.z;
                    double maxSq = cfg.combatScanRadius * cfg.combatScanRadius;
                    for (LivingEntity target : HostileMobScanner.getLastResults()) {
                        if (target == null || !target.isAlive() || !mc.player.canSee(target)
                                || target.squaredDistanceTo(mc.player) > maxSq) continue;
                        float tx = (float) (target.getX() - cam.x);
                        float ty = (float) (target.getY() + target.getHeight() * 0.5 - cam.y);
                        float tz = (float) (target.getZ() - cam.z);
                        bufLine(threatBuffer, matrices.peek().getPositionMatrix(),
                                (float) px, (float) py, (float) pz, tx, ty, tz,
                                1.0f, 0.30f, 0.38f, 0.48f);
                    }
            }

            if (DeflectorDome.isFlashing() && MinecraftClient.getInstance().player != null) {
                VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());
                Matrix4f mat = matrices.peek().getPositionMatrix();
                float alpha = DeflectorDome.flashAlpha() * 0.7f;
                double px = MinecraftClient.getInstance().player.getX();
                double py = MinecraftClient.getInstance().player.getY() + 1;
                double pz = MinecraftClient.getInstance().player.getZ();
                int seg = 20;
                float rad = DeflectorDome.isShieldActive() ? 4.5f : 3f;
                for (int i = 0; i < seg; i++) {
                    float a0 = (float) (i * Math.PI * 2 / seg);
                    float a1 = (float) ((i + 1) * Math.PI * 2 / seg);
                    bufLine(buffer, mat,
                            (float) (px + Math.cos(a0) * rad - cam.x), (float) (py - cam.y), (float) (pz + Math.sin(a0) * rad - cam.z),
                            (float) (px + Math.cos(a1) * rad - cam.x), (float) (py - cam.y), (float) (pz + Math.sin(a1) * rad - cam.z),
                            0.4f, 0.9f, 1f, alpha);
                }
            }

            if (KillDeathFxRenderer.isMemorialActive() && KillDeathFxRenderer.getDeathPos() != null) {
                Vec3d dp = KillDeathFxRenderer.getDeathPos();
                VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());
                matrices.push();
                matrices.translate(dp.x - cam.x, dp.y + 1.5 - cam.y, dp.z - cam.z);
                Matrix4f mat = matrices.peek().getPositionMatrix();
                int segments = 24;
                float radius = 1.8f;
                for (int i = 0; i < segments; i++) {
                    float a0 = (float) (i * Math.PI * 2 / segments + time);
                    float a1 = (float) ((i + 1) * Math.PI * 2 / segments + time);
                    bufLine(buffer, mat,
                            (float) Math.cos(a0) * radius, 0, (float) Math.sin(a0) * radius,
                            (float) Math.cos(a1) * radius, 0, (float) Math.sin(a1) * radius,
                            0.6f, 0.7f, 1f, 0.7f);
                }
                matrices.pop();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void renderAbilityConstructs(MatrixStack matrices, VertexConsumerProvider consumers,
                                                Vec3d camera, float time) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Entity held = CursorAbilityManager.getTelekineticTarget();
        if (held != null && !held.isRemoved()) {
            Vec3d look = mc.player.getRotationVec(1.0f);
            double sx = mc.player.getX() + look.x * 0.42 - camera.x;
            double sy = mc.player.getY() + mc.player.getHeight() * 0.72 - camera.y;
            double sz = mc.player.getZ() + look.z * 0.42 - camera.z;
            double tx = held.getX() - camera.x;
            double ty = held.getY() + held.getHeight() * 0.55 - camera.y;
            double tz = held.getZ() - camera.z;
            float pulse = 0.72f + 0.22f * (float) Math.sin(time * 5.0f);
            bufLine(buffer, mat, (float)sx,(float)sy,(float)sz,(float)tx,(float)ty,(float)tz,
                    1.0f,0.72f,0.28f,pulse);
            for (int finger = -1; finger <= 1; finger++) {
                float fx = (float)tx + finger * 0.34f;
                float fz = (float)tz + 0.18f;
                bufLine(buffer, mat, fx, (float)ty - 0.38f, fz,
                        (float)tx, (float)ty + 0.08f, (float)tz, 1.0f,0.82f,0.42f,pulse * 0.88f);
            }
        }
        if (CursorAbilityManager.isHandFlightVisualActive()) {
            double px = mc.player.getX() - camera.x;
            double py = mc.player.getY() - camera.y - 0.12;
            double pz = mc.player.getZ() - camera.z;
            float[][] palm = {{-0.72f,0f,-0.48f},{0.72f,0f,-0.48f},{0.78f,0f,0.34f},
                    {-0.78f,0f,0.34f},{-0.72f,0f,-0.48f}};
            for (int i=0;i<palm.length-1;i++) bufLine(buffer,mat,
                    (float)px+palm[i][0],(float)py,(float)pz+palm[i][2],
                    (float)px+palm[i+1][0],(float)py,(float)pz+palm[i+1][2],
                    0.48f,0.82f,1.0f,0.82f);
            for (int i=0;i<5;i++) {
                float x = -0.62f + i * 0.31f;
                float z = -0.48f - (float)Math.sin(i * Math.PI / 4.0) * 0.32f;
                bufLine(buffer,mat,(float)px+x,(float)py,(float)pz+z,
                        (float)px+x*1.12f,(float)py+0.12f,(float)pz+z-0.42f,
                        0.60f,0.88f,1.0f,0.76f);
            }
            float glow = 0.24f + 0.10f * (float)Math.sin(time * 3.2f);
            for (int i=0;i<20;i++) {
                float a0=(float)(i*Math.PI*2/20+time*0.4f);
                float a1=(float)((i+1)*Math.PI*2/20+time*0.4f);
                bufLine(buffer,mat,(float)px+(float)Math.cos(a0)*0.92f,(float)py-0.04f,(float)pz+(float)Math.sin(a0)*0.92f,
                        (float)px+(float)Math.cos(a1)*0.92f,(float)py-0.04f,(float)pz+(float)Math.sin(a1)*0.92f,
                        0.38f,0.78f,1.0f,glow);
            }
        }
    }

    private static void renderAscension(MatrixStack matrices, VertexConsumerProvider consumers,
                                         Vec3d camera, float time, int tier) {
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        VertexConsumer buffer = consumers.getBuffer(RenderLayers.lines());
        matrices.push();
        matrices.translate(player.getX() - camera.x, player.getY() - camera.y,
                player.getZ() - camera.z);
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float pulse = 0.82f + 0.18f * (float) Math.sin(time * 2.4f);
        float wingFlap = 0.88f + 0.12f * (float) Math.sin(time * 7.5f);
        // Tier IV: restrained energy wings behind the player, gently opening and folding.
        for (int side : new int[]{-1, 1}) {
            float sx = side;
            float[][] wing = {
                    {0.0f, 1.55f, -0.18f},
                    {sx * 0.42f, 1.95f, -0.22f},
                    {sx * 0.92f, 1.78f, -0.18f},
                    {sx * 1.25f, 1.30f, -0.10f},
                    {sx * 0.78f, 1.42f, -0.16f},
                    {sx * 0.38f, 1.18f, -0.12f}
            };
            for (int i = 0; i < wing.length - 1; i++) {
                float alpha = (i < 3 ? 0.66f : 0.38f) * pulse;
                bufLine(buffer, mat, wing[i][0] * wingFlap, wing[i][1], wing[i][2],
                        wing[i + 1][0] * wingFlap, wing[i + 1][1], wing[i + 1][2],
                        0.35f, 0.82f, 1.0f, alpha);
            }
            bufLine(buffer, mat, 0, 1.55f, -0.18f, sx * 0.78f * wingFlap, 1.42f, -0.16f,
                    0.72f, 0.48f, 1.0f, 0.55f * pulse);
        }

        // Tier V: a small floating crown with a warm, non-flashing halo.
        if (tier >= 5) {
            float radius = 0.48f;
            float crownY = 2.25f + 0.035f * (float) Math.sin(time * 1.8f);
            for (int i = 0; i < 20; i++) {
                float a0 = (float) (i * Math.PI * 2 / 20 + time * 0.35f);
                float a1 = (float) ((i + 1) * Math.PI * 2 / 20 + time * 0.35f);
                float x0 = (float) Math.cos(a0) * radius;
                float z0 = (float) Math.sin(a0) * radius;
                float x1 = (float) Math.cos(a1) * radius;
                float z1 = (float) Math.sin(a1) * radius;
                bufLine(buffer, mat, x0, crownY, z0, x1, crownY, z1,
                        1.0f, 0.78f, 0.28f, 0.82f * pulse);
            }
            for (int i = 0; i < 5; i++) {
                float a = (float) (i * Math.PI * 2 / 5 + time * 0.35f);
                float x = (float) Math.cos(a) * radius;
                float z = (float) Math.sin(a) * radius;
                bufLine(buffer, mat, x, crownY, z,
                        x * 0.72f, crownY + 0.22f, z * 0.72f,
                        1.0f, 0.9f, 0.55f, 0.9f * pulse);
            }
        }
        matrices.pop();
    }

    /** Articulated parasite silhouette: segmented shell, six animated legs and moving mandibles. */
    private static void drawParasite(VertexConsumer buf, Matrix4f mat, float time, float phase,
                                     float r, float g, float b, float a) {
        float pulse = 0.92f + 0.12f * (float) Math.sin(time * 5.2f + phase);
        float bodyX = 0.48f * pulse, bodyY = 0.56f * pulse, bodyZ = 0.34f * pulse;
        // Front/back shell contours give the creature a compact volumetric body.
        for (int ring = 0; ring < 2; ring++) {
            float z = ring == 0 ? -bodyZ : bodyZ;
            float[][] corners = {{-bodyX,0,z},{-bodyX*0.55f,bodyY,z},{bodyX*0.55f,bodyY,z},
                    {bodyX,0,z},{bodyX*0.55f,-bodyY,z},{-bodyX*0.55f,-bodyY,z}};
            for (int j=0;j<corners.length;j++) {
                float[] p0=corners[j], p1=corners[(j+1)%corners.length];
                bufLine(buf,mat,p0[0],p0[1],p0[2],p1[0],p1[1],p1[2],r,g,b,a);
            }
        }
        // A third recessed shell ring and radial ribs make the abdomen read as a solid low-poly body.
        for (int ring = 0; ring < 3; ring++) {
            float z = (ring - 1) * bodyZ * 0.58f;
            float k = ring == 1 ? 0.72f : 1.0f;
            for (int j = 0; j < 6; j++) {
                float a0 = (float)(j * Math.PI / 3.0);
                float a1 = (float)((j + 1) * Math.PI / 3.0);
                bufLine(buf,mat,(float)Math.cos(a0)*bodyX*k,(float)Math.sin(a0)*bodyY*k,z,
                        (float)Math.cos(a1)*bodyX*k,(float)Math.sin(a1)*bodyY*k,z,
                        r,g,b,a*(ring == 1 ? 0.52f : 0.76f));
            }
        }
        for (int j=0;j<6;j++) {
            float angle=(float)(j*Math.PI/3.0);
            float sx=(float)Math.cos(angle)*bodyX*0.72f;
            float sy=(float)Math.sin(angle)*bodyY*0.72f;
            bufLine(buf,mat,sx,sy,-bodyZ,sx,sy,bodyZ,r,g,b,a*0.72f);
            // Jointed shell ribs connect front, waist and rear rings.
            bufLine(buf,mat,sx*0.92f,sy*0.92f,-bodyZ*0.82f,
                    sx*0.70f,sy*0.70f,0,r,g,b,a*0.66f);
            bufLine(buf,mat,sx*0.70f,sy*0.70f,0,
                    sx*0.92f,sy*0.92f,bodyZ*0.82f,r,g,b,a*0.66f);
            for (int side : new int[]{-1,1}) {
                float z=side*0.10f;
                float swing=(float)Math.sin(time*9.0f+phase+j*1.7f)*0.14f;
                bufLine(buf,mat,sx,sy,z,sx+(float)Math.cos(angle)*0.48f,sy-0.18f+swing,z+side*0.12f,
                        r,g,b,a*0.88f);
                bufLine(buf,mat,sx+(float)Math.cos(angle)*0.48f,sy-0.18f+swing,z+side*0.12f,
                        sx+(float)Math.cos(angle)*0.66f,sy-0.42f-swing,z+side*0.18f,
                        r,g,b,a*0.68f);
            }
        }
        float jaw=(float)Math.sin(time*7.0f+phase)*0.09f;
        bufLine(buf,mat,-0.12f,0.02f,bodyZ,0,-0.20f-jaw,bodyZ+0.22f,1f,0.22f,0.28f,a);
        bufLine(buf,mat,0.12f,0.02f,bodyZ,0,-0.20f-jaw,bodyZ+0.22f,1f,0.22f,0.28f,a);
        // Bioluminescent core.
        bufLine(buf,mat,0,0.22f,bodyZ+0.025f,0,-0.22f,bodyZ+0.025f,0.72f,0.96f,1f,a);
        bufLine(buf,mat,-0.18f,0,bodyZ+0.025f,0.18f,0,bodyZ+0.025f,0.72f,0.96f,1f,a*0.8f);
    }

    /** Low-poly 3D mouse pointer with front, back and connecting bevels. */
    private static void drawCrystal(VertexConsumer buf, Matrix4f mat, float r, float g, float b, float a) {
        float d = 0.16f;
        float[][] front = {
                {0f, 1.4f}, {-0.62f, 0.18f}, {-0.2f, -0.04f},
                {-0.04f, -0.96f}, {0.28f, -0.8f}, {0.16f, -0.02f}, {0.7f, 0.28f}
        };
        // Front and rear perimeter rails form a genuinely volumetric pointer silhouette.
        for (int i = 0; i < front.length; i++) {
            int n = (i + 1) % front.length;
            bufLine(buf, mat, front[i][0], front[i][1], d,
                    front[n][0], front[n][1], d, r, g, b, a);
            bufLine(buf, mat, front[i][0] * 0.88f, front[i][1] * 0.88f, -d,
                    front[n][0] * 0.88f, front[n][1] * 0.88f, -d, r, g, b, a * 0.68f);
        }
        for (int i = 0; i < front.length; i++) {
            int n = (i + 1) % front.length;
            if (i % 2 == 0 || i == 6) {
                bufLine(buf, mat, front[i][0], front[i][1], d,
                        front[i][0] * 0.88f, front[i][1] * 0.88f, -d, r, g, b, a * 0.82f);
            }
            // Facet ribs converge toward a recessed inner core.
            float cx = (front[i][0] + front[n][0]) * 0.5f;
            float cy = (front[i][1] + front[n][1]) * 0.5f;
            bufLine(buf, mat, cx, cy, d, cx * 0.42f, cy * 0.42f, d * 1.18f,
                    Math.min(1f, r + 0.18f), Math.min(1f, g + 0.18f),
                    Math.min(1f, b + 0.18f), a * 0.62f);
        }
        // Raised center spine and two depth layers create a faceted crystal body.
        bufLine(buf, mat, 0f, 0.82f, d * 0.95f, 0.02f, -0.62f, d * 0.95f,
                1f, 1f, 1f, a * 0.56f);
        bufLine(buf, mat, -0.26f, 0.08f, -d * 0.62f, 0.02f, 0.40f, -d * 0.62f,
                r, g, b, a * 0.72f);
        bufLine(buf, mat, 0.02f, 0.40f, -d * 0.62f, 0.34f, 0.12f, -d * 0.62f,
                r, g, b, a * 0.72f);
        bufLine(buf, mat, -0.18f, 0.12f, d + 0.01f,
                0.08f, -0.64f, d + 0.01f, 1f, 1f, 1f, a * 0.7f);
        bufLine(buf, mat, 0f, 1.4f, d, 0.12f, 1.04f, d * 1.35f,
                1f, 1f, 1f, a * 0.5f);
        // Inner faceted core and a short luminous spine make the pointer readable at a glance.
        bufLine(buf, mat, -0.28f, 0.12f, d + 0.015f,
                0.02f, 0.42f, d + 0.015f, 1f, 1f, 1f, a * 0.42f);
        bufLine(buf, mat, 0.02f, 0.42f, d + 0.015f,
                0.30f, 0.16f, d + 0.015f, 1f, 1f, 1f, a * 0.42f);
        bufLine(buf, mat, 0.30f, 0.16f, d + 0.015f,
                0.08f, -0.64f, d + 0.015f, 1f, 1f, 1f, a * 0.34f);
        bufLine(buf, mat, 0.02f, 0.42f, d + 0.02f,
                0.02f, -0.72f, d + 0.02f, r, g, b, a * 0.48f);
        bufLine(buf, mat, -0.34f, 0.18f, d + 0.015f,
                0.0f, 0.52f, d + 0.015f, r, g, b, a * 0.52f);
        bufLine(buf, mat, 0.0f, 0.52f, d + 0.015f,
                0.34f, 0.18f, d + 0.015f, r, g, b, a * 0.52f);
    }

    /** Small articulated worker silhouette shown while a swarm agent is assigned to mining. */
    private static void drawMiningWorker(VertexConsumer buf, Matrix4f mat,
                                         float r, float g, float b, float a) {
        float hx = 0.30f;
        float hz = 0.24f;
        float top = 1.75f;
        float bottom = 1.18f;
        // Head: a compact faceted cube.
        bufLine(buf, mat, -hx, bottom, -hz, hx, bottom, -hz, r, g, b, a);
        bufLine(buf, mat, hx, bottom, -hz, hx, top, -hz, r, g, b, a);
        bufLine(buf, mat, hx, top, -hz, -hx, top, -hz, r, g, b, a);
        bufLine(buf, mat, -hx, top, -hz, -hx, bottom, -hz, r, g, b, a);
        bufLine(buf, mat, -hx, bottom, hz, hx, bottom, hz, r, g, b, a * 0.75f);
        bufLine(buf, mat, hx, bottom, hz, hx, top, hz, r, g, b, a * 0.75f);
        bufLine(buf, mat, hx, top, hz, -hx, top, hz, r, g, b, a * 0.75f);
        bufLine(buf, mat, -hx, top, hz, -hx, bottom, hz, r, g, b, a * 0.75f);
        bufLine(buf, mat, -hx, bottom, -hz, -hx, bottom, hz, r, g, b, a);
        bufLine(buf, mat, hx, bottom, -hz, hx, bottom, hz, r, g, b, a);
        bufLine(buf, mat, -hx, top, -hz, -hx, top, hz, r, g, b, a);
        bufLine(buf, mat, hx, top, -hz, hx, top, hz, r, g, b, a);
        // Torso, articulated arms and legs.
        bufLine(buf, mat, 0, 1.12f, 0, 0, 0.25f, 0, r, g, b, a);
        bufLine(buf, mat, -0.42f, 0.98f, 0, 0.42f, 0.98f, 0, r, g, b, a);
        bufLine(buf, mat, -0.42f, 0.98f, 0, -0.58f, 0.42f, 0, r, g, b, a);
        bufLine(buf, mat, 0.42f, 0.98f, 0, 0.58f, 0.42f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 0.25f, 0, -0.30f, -0.38f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 0.25f, 0, 0.30f, -0.38f, 0, r, g, b, a);
        // Pickaxe-like tool silhouette.
        bufLine(buf, mat, 0.58f, 0.42f, 0, 0.78f, 0.92f, 0, 1f, 1f, 1f, a);
        bufLine(buf, mat, 0.55f, 0.92f, 0, 1.00f, 0.92f, 0, 1f, 1f, 1f, a);
    }

    /** Two lightweight orbit rings give each helper a readable 3D silhouette. */
    private static void drawHalo(VertexConsumer buf, Matrix4f mat, float time, float phase,
                                 float r, float g, float b, float alpha) {
        int segments = 12;
        float rotation = time * 0.65f + phase;
        float radius = 1.55f;
        for (int i = 0; i < segments; i++) {
            float a0 = rotation + (float) (i * Math.PI * 2.0 / segments);
            float a1 = rotation + (float) ((i + 1) * Math.PI * 2.0 / segments);
            bufLine(buf, mat,
                    (float) Math.cos(a0) * radius, 0.12f, (float) Math.sin(a0) * radius,
                    (float) Math.cos(a1) * radius, 0.12f, (float) Math.sin(a1) * radius,
                    r, g, b, alpha * 0.22f);
        }
        float inner = 0.82f;
        for (int i = 0; i < 8; i++) {
            float a0 = -rotation * 1.4f + (float) (i * Math.PI / 4.0);
            float a1 = -rotation * 1.4f + (float) ((i + 1) * Math.PI / 4.0);
            bufLine(buf, mat,
                    (float) Math.cos(a0) * inner, -0.2f, (float) Math.sin(a0) * inner,
                    (float) Math.cos(a1) * inner, -0.2f, (float) Math.sin(a1) * inner,
                    r, g, b, alpha * 0.12f);
        }
    }

    private static void drawAnime(VertexConsumer buf, Matrix4f mat, float r, float g, float b, float a) {
        bufLine(buf, mat, 0, 1.3f, 0, 0, -0.8f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 1.3f, 0, 0.7f, 0.3f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 1.3f, 0, -0.7f, 0.3f, 0, r, g, b, a);
        bufLine(buf, mat, -0.9f, 0.2f, 0, -1.3f, 0.5f, 0, r, g, b, a * 0.5f);
        bufLine(buf, mat, -0.9f, -0.2f, 0, -1.3f, -0.5f, 0, r, g, b, a * 0.5f);
    }

    private static void drawWire(VertexConsumer buf, Matrix4f mat, float r, float g, float b, float a) {
        float s = 0.8f;
        bufLine(buf, mat, -s, -s, -s, s, -s, -s, r, g, b, a);
        bufLine(buf, mat, s, -s, -s, s, -s, s, r, g, b, a);
        bufLine(buf, mat, s, -s, s, -s, -s, s, r, g, b, a);
        bufLine(buf, mat, -s, -s, s, -s, -s, -s, r, g, b, a);
        bufLine(buf, mat, -s, s, -s, s, s, -s, r, g, b, a);
        bufLine(buf, mat, s, s, -s, s, s, s, r, g, b, a);
        bufLine(buf, mat, s, s, s, -s, s, s, r, g, b, a);
        bufLine(buf, mat, -s, s, s, -s, s, -s, r, g, b, a);
        bufLine(buf, mat, -s, -s, -s, -s, s, -s, r, g, b, a);
        bufLine(buf, mat, s, -s, -s, s, s, -s, r, g, b, a);
        bufLine(buf, mat, s, -s, s, s, s, s, r, g, b, a);
        bufLine(buf, mat, -s, -s, s, -s, s, s, r, g, b, a);
    }

    private static void drawRetro(VertexConsumer buf, Matrix4f mat, float r, float g, float b, float a) {
        float s = 0.7f;
        bufLine(buf, mat, -s, -s, 0, s, -s, 0, r, g, b, a);
        bufLine(buf, mat, s, -s, 0, s, s, 0, r, g, b, a);
        bufLine(buf, mat, s, s, 0, -s, s, 0, r, g, b, a);
        bufLine(buf, mat, -s, s, 0, -s, -s, 0, r, g, b, a);
        bufLine(buf, mat, 0, s, 0, 0, s + 0.8f, 0, r, g, b, a);
    }

    private static void drawSpirit(VertexConsumer buf, Matrix4f mat, float r, float g, float b, float a) {
        bufLine(buf, mat, 0, 1.6f, 0, 0, -1.2f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 1.6f, 0, 0.35f, 0.8f, 0, r, g, b, a * 0.8f);
        bufLine(buf, mat, 0, 1.6f, 0, -0.35f, 0.8f, 0, r, g, b, a * 0.8f);
        bufLine(buf, mat, 0, -0.5f, 0, 0.25f, -1.0f, 0, r, g, b, a * 0.6f);
        bufLine(buf, mat, 0, -0.5f, 0, -0.25f, -1.0f, 0, r, g, b, a * 0.6f);
    }

    private static void drawMinimal(VertexConsumer buf, Matrix4f mat,
                                     float r, float g, float b, float a) {
        bufLine(buf, mat, 0, 0.9f, 0, 0.48f, 0, 0, r, g, b, a);
        bufLine(buf, mat, 0.48f, 0, 0, 0, -0.9f, 0, r, g, b, a);
        bufLine(buf, mat, 0, -0.9f, 0, -0.48f, 0, 0, r, g, b, a);
        bufLine(buf, mat, -0.48f, 0, 0, 0, 0.9f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 0.25f, 0.04f, 0, -0.25f, 0.04f, 1f, 1f, 1f, a * 0.65f);
    }

    private static void drawAurora(VertexConsumer buf, Matrix4f mat,
                                   float r, float g, float b, float a) {
        bufLine(buf, mat, 0, 1.25f, 0, 0, -0.95f, 0, r, g, b, a);
        bufLine(buf, mat, 0, 1.0f, 0, 0.72f, 0.25f, 0, r, g, b, a);
        bufLine(buf, mat, 0.72f, 0.25f, 0, 0.35f, -0.45f, 0, r, g, b, a * 0.72f);
        bufLine(buf, mat, 0, 1.0f, 0, -0.72f, 0.25f, 0, r, g, b, a);
        bufLine(buf, mat, -0.72f, 0.25f, 0, -0.35f, -0.45f, 0, r, g, b, a * 0.72f);
        bufLine(buf, mat, -0.35f, -0.45f, 0, 0, -0.95f, 0, r, g, b, a * 0.55f);
    }

    private static void drawOrbital(VertexConsumer buf, Matrix4f mat, float time,
                                    float r, float g, float b, float a) {
        int segments = 16;
        float rotation = time * 1.1f;
        for (int i = 0; i < segments; i++) {
            float a0 = rotation + (float) (i * Math.PI * 2.0 / segments);
            float a1 = rotation + (float) ((i + 1) * Math.PI * 2.0 / segments);
            bufLine(buf, mat, (float) Math.cos(a0) * 0.68f, (float) Math.sin(a0) * 0.68f, 0,
                    (float) Math.cos(a1) * 0.68f, (float) Math.sin(a1) * 0.68f, 0,
                    r, g, b, a);
        }
        bufLine(buf, mat, 0, 1.0f, 0, 0, -1.0f, 0, 1f, 1f, 1f, a * 0.55f);
        bufLine(buf, mat, -0.45f, 0, 0, 0.45f, 0, 0, 1f, 1f, 1f, a * 0.55f);
    }

    private static void drawOrderBox(VertexConsumer buf, Matrix4f mat,
                                      net.minecraft.util.math.Box box, Vec3d cam,
                                      float red, float green, float blue, float alpha) {
        float x0 = (float) (box.minX - cam.x), x1 = (float) (box.maxX - cam.x);
        float y0 = (float) (box.minY - cam.y), y1 = (float) (box.maxY - cam.y);
        float z0 = (float) (box.minZ - cam.z), z1 = (float) (box.maxZ - cam.z);
        bufLine(buf, mat, x0,y0,z0, x1,y0,z0, red,green,blue,alpha);
        bufLine(buf, mat, x1,y0,z0, x1,y0,z1, red,green,blue,alpha);
        bufLine(buf, mat, x1,y0,z1, x0,y0,z1, red,green,blue,alpha);
        bufLine(buf, mat, x0,y0,z1, x0,y0,z0, red,green,blue,alpha);
        bufLine(buf, mat, x0,y1,z0, x1,y1,z0, red,green,blue,alpha);
        bufLine(buf, mat, x1,y1,z0, x1,y1,z1, red,green,blue,alpha);
        bufLine(buf, mat, x1,y1,z1, x0,y1,z1, red,green,blue,alpha);
        bufLine(buf, mat, x0,y1,z1, x0,y1,z0, red,green,blue,alpha);
        bufLine(buf, mat, x0,y0,z0, x0,y1,z0, red,green,blue,alpha);
        bufLine(buf, mat, x1,y0,z0, x1,y1,z0, red,green,blue,alpha);
        bufLine(buf, mat, x1,y0,z1, x1,y1,z1, red,green,blue,alpha);
        bufLine(buf, mat, x0,y0,z1, x0,y1,z1, red,green,blue,alpha);
    }

    private static void bufLine(VertexConsumer buf, Matrix4f mat,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float r, float g, float b, float a) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0).lineWidth(2.0f);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0).lineWidth(2.0f);
    }
}
