package com.arrowclickfx.swarm;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.util.RenderSafety;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * Solid 3D cursor swarm renderer.
 *
 * The old renderer drew every cursor, trail and marker as line segments. Apart
 * from looking like a wire cage, that path was incompatible with the 1.21.11
 * line vertex format on some Fabric/Sodium combinations. This renderer uses
 * Minecraft's baked 3D amethyst-cluster block model instead: no line buffers,
 * no line-width attributes, and no custom GL state.
 */
public final class SwarmRenderer {
    private SwarmRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(SwarmRenderer::afterEntities);
    }

    private static void afterEntities(WorldRenderContext context) {
        try {
            ModConfig cfg = ArrowClickFXClient.CONFIG;
            MinecraftClient client = MinecraftClient.getInstance();
            if (cfg == null || !cfg.enabled || !cfg.swarmEnabled
                    || client.player == null || client.world == null
                    || !RenderSafety.worldReady()) return;

            MatrixStack matrices = context.matrices();
            if (matrices == null || context.consumers() == null) return;
            Vec3d camera = RenderSafety.cameraPosOrNull();
            if (camera == null) return;

            int count = Math.min(250, CursorSwarmManager.getAgentCount());
            if (count <= 0) return;

            boolean firstPerson = client.options.getPerspective().isFirstPerson();
            Vec3d look = client.player.getRotationVec(1.0f);
            float tick = client.getRenderTickCounter().getTickProgress(false);
            float time = (client.world.getTime() + tick) * 0.075f;
            float evolutionScale = SwarmEvolutionSystem.getScale(client);
            float densityScale = count > 100 ? 0.86f : 1.0f;

            var blockRenderer = client.getBlockRenderManager();
            var crystal = Blocks.AMETHYST_CLUSTER.getDefaultState();
            var workerCrystal = Blocks.LARGE_AMETHYST_BUD.getDefaultState();

            for (int i = 0; i < count; i++) {
                double x = CursorSwarmManager.getX(i) - camera.x;
                double y = CursorSwarmManager.getY(i) - camera.y;
                double z = CursorSwarmManager.getZ(i) - camera.z;
                double distanceSq = x * x + y * y + z * z;
                if (distanceSq > 34.0 * 34.0) continue;

                // Keep the crosshair and the immediate first-person view clear.
                if (firstPerson && distanceSq < 49.0) {
                    double inv = 1.0 / Math.sqrt(Math.max(1.0e-5, distanceSq));
                    double facing = (x * look.x + y * look.y + z * look.z) * inv;
                    if (facing > 0.30) continue;
                }

                boolean worker = CursorSwarmManager.isMiningAgent(i);
                float phase = CursorSwarmManager.getPhase(i);
                float pulse = 1.0f + 0.10f * (float) Math.sin(time * 2.0f + phase);
                float size = Math.max(0.10f, Math.min(0.30f,
                        CursorSwarmManager.getSize(i) * 2.6f * evolutionScale * densityScale));
                if (worker) size *= 1.32f;

                matrices.push();
                matrices.translate(x, y + Math.sin(time * 1.7f + phase) * 0.035, z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation(time * 0.9f + phase));
                matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) Math.sin(time + phase) * 0.20f));
                matrices.scale(size * pulse, size * pulse, size * pulse);
                matrices.translate(-0.5, -0.5, -0.5);

                // Baked vanilla geometry is a genuine volumetric model, not a wireframe.
                blockRenderer.renderBlockAsEntity(worker ? workerCrystal : crystal,
                        matrices, context.consumers(), 0x00F000F0, 0);
                matrices.pop();
            }
        } catch (RuntimeException ignored) {
            // A visual failure must never take down the render thread.
        }
    }
}
