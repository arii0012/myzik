package com.arrowclickfx.ability;

import com.arrowclickfx.util.RenderSafety;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Low-overhead volumetric combat silhouettes. No player-to-agent web of lines is generated. */
public final class CombatAbilityRenderer {
    private CombatAbilityRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(CombatAbilityRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        SwarmAbility ability = CombatAbilityEngine.activeAbility();
        if (ability == null || !RenderSafety.worldReady()) return;
        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        Vec3d camera = RenderSafety.cameraPosOrNull();
        if (matrices == null || consumers == null || camera == null) return;

        Vec3d center = CombatAbilityEngine.activeOrigin();
        int phase = CombatAbilityEngine.phaseTicks();
        float time = (MinecraftClient.getInstance().world == null ? 0
                : MinecraftClient.getInstance().world.getTime()) + phase;
        float[] tint = color(ability);
        matrices.push();
        matrices.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        switch (ability) {
            case HEAVENLY_BLADE_JUDGMENT -> {
                ring(lines, matrix, 6.0f, 0.02f, time * 0.035f, tint, 64);
                for (int i = 0; i < 12; i++) {
                    float a = (float)(i * Math.PI * 2.0 / 12.0 + time * 0.04);
                    sword(lines, matrix, (float)Math.cos(a) * 4.0f, 0.0f,
                            (float)Math.sin(a) * 4.0f, a, 3.5f, tint);
                }
            }
            case CRIMSON_WALTZ -> {
                for (int i = 0; i < 3; i++) {
                    float y = 0.3f + i * 0.55f;
                    arc(lines, matrix, 2.2f, y, (float)(time * 0.12 + i * 1.8), tint, 24);
                }
                slash(lines, matrix, 1.8f, (float)Math.sin(time * 0.1) * 0.8f, tint);
            }
            case HYPER_RAILGUN_LANCE -> {
                Vec3d dir = CombatAbilityEngine.activeDirection().normalize();
                Vec3d right = dir.crossProduct(new Vec3d(0, 1, 0));
                if (right.lengthSquared() < 1.0e-5) right = new Vec3d(1, 0, 0);
                right = right.normalize();
                Vec3d up = dir.crossProduct(right).normalize();
                for (int i = 0; i < 3; i++) {
                    float distance = 1.2f + i * 0.75f;
                    ringPlane(lines, matrix, dir, right, up, distance, 0.72f + i * 0.24f, time * 0.12f, tint);
                }
                for (int i = 0; i < 3; i++) {
                    Vec3d a = dir.multiply(i * 0.7);
                    Vec3d b = dir.multiply(45.0);
                    line(lines, matrix, a, b, tint, 0.45f);
                }
            }
            case BLADE_TORNADO_BARRAGE -> {
                for (int strand = 0; strand < 4; strand++) {
                    Vec3d previous = null;
                    for (int i = 0; i <= 36; i++) {
                        double t = i / 36.0;
                        double a = t * Math.PI * 5.0 + time * 0.16 + strand * Math.PI * 0.5;
                        Vec3d point = new Vec3d(Math.cos(a) * (2.5 - t * 0.35),
                                t * 5.0 - 2.5, Math.sin(a) * (2.5 - t * 0.35));
                        if (previous != null) line(lines, matrix, previous, point, tint, 0.8f);
                        previous = point;
                    }
                }
                ring(lines, matrix, 2.5f, -2.45f, 0, tint, 32);
                ring(lines, matrix, 2.15f, 2.45f, 0, tint, 32);
            }
            case EXECUTIONERS_GUILLOTINE -> {
                float y = Math.max(0.5f, 4.0f - phase * 0.12f);
                bladePlane(lines, matrix, y, 2.6f, tint);
                for (int i = 0; i < 8; i++) {
                    float x = -1.6f + i * 0.46f;
                    line(lines, matrix, new Vec3d(x, y, -0.5), new Vec3d(x, y, 0.5), tint, 0.8f);
                }
            }
            case ARC_CHAIN_LIGHTNING -> {
                for (int strand = 0; strand < 6; strand++) {
                    Vec3d prev = new Vec3d(-2.8 + strand, -1.2, 0);
                    for (int i = 1; i <= 8; i++) {
                        Vec3d next = new Vec3d(-2.8 + strand + i * 0.42,
                                -1.2 + Math.sin(i * 2.1 + time * 0.4 + strand) * 1.7,
                                Math.cos(i * 1.7 + strand) * 0.8);
                        line(lines, matrix, prev, next, tint, 0.9f);
                        prev = next;
                    }
                }
            }
            case ORBITING_PHANTOM_BLADES -> {
                for (int i = 0; i < 12; i++) {
                    float a = (float)(time * 0.08 + i * Math.PI * 2.0 / 12.0);
                    float radius = i % 2 == 0 ? 2.0f : 2.8f;
                    sword(lines, matrix, (float)Math.cos(a) * radius,
                            (float)Math.sin(a * 2.0) * 0.45f, (float)Math.sin(a) * radius,
                            a + (float)Math.PI * 0.5f, 1.6f, tint);
                }
            }
            case SWARM_SUPERNOVA -> {
                float radius = phase < 16 ? 0.15f + phase * 0.09f : 1.6f + (phase - 16) * 0.8f;
                ring(lines, matrix, radius, 0, 0, tint, 64);
                ring(lines, matrix, radius * 0.88f, 0.55f, 0.8f, new float[]{1,1,1}, 48);
                ringVertical(lines, matrix, radius * 0.78f, 0, tint, 48);
            }
            default -> { }
        }
        matrices.pop();
    }

    private static float[] color(SwarmAbility ability) {
        return switch (ability) {
            case HEAVENLY_BLADE_JUDGMENT, EXECUTIONERS_GUILLOTINE -> new float[]{1.0f,0.72f,0.20f};
            case CRIMSON_WALTZ -> new float[]{0.95f,0.08f,0.22f};
            case HYPER_RAILGUN_LANCE, ARC_CHAIN_LIGHTNING, BLADE_TORNADO_BARRAGE -> new float[]{0.35f,0.82f,1.0f};
            case ORBITING_PHANTOM_BLADES -> new float[]{0.70f,0.58f,1.0f};
            default -> new float[]{1.0f,0.96f,0.86f};
        };
    }

    private static void ring(VertexConsumer out, Matrix4f m, float radius, float y, float rotation, float[] c, int steps) {
        for (int i = 0; i < steps; i++) {
            double a0 = rotation + i * Math.PI * 2 / steps, a1 = rotation + (i + 1) * Math.PI * 2 / steps;
            line(out,m,new Vec3d(Math.cos(a0)*radius,y,Math.sin(a0)*radius),
                    new Vec3d(Math.cos(a1)*radius,y,Math.sin(a1)*radius),c,0.86f);
        }
    }

    private static void ringVertical(VertexConsumer out, Matrix4f m, float radius, float rotation, float[] c, int steps) {
        for (int i=0;i<steps;i++) {
            double a0=rotation+i*Math.PI*2/steps, a1=rotation+(i+1)*Math.PI*2/steps;
            line(out,m,new Vec3d(Math.cos(a0)*radius,Math.sin(a0)*radius,0),
                    new Vec3d(Math.cos(a1)*radius,Math.sin(a1)*radius,0),c,0.72f);
        }
    }

    private static void ringPlane(VertexConsumer out, Matrix4f m, Vec3d axis, Vec3d right, Vec3d up,
                                  double distance, double radius, double phase, float[] c) {
        Vec3d center = axis.multiply(distance);
        for (int i=0;i<32;i++) {
            double a0=phase+i*Math.PI*2/32, a1=phase+(i+1)*Math.PI*2/32;
            Vec3d p0=center.add(right.multiply(Math.cos(a0)*radius)).add(up.multiply(Math.sin(a0)*radius));
            Vec3d p1=center.add(right.multiply(Math.cos(a1)*radius)).add(up.multiply(Math.sin(a1)*radius));
            line(out,m,p0,p1,c,0.9f);
        }
    }

    private static void sword(VertexConsumer out, Matrix4f m, float x, float y, float z,
                              float angle, float length, float[] c) {
        Vec3d axis = new Vec3d(Math.cos(angle),0,Math.sin(angle));
        Vec3d side = new Vec3d(-Math.sin(angle),0,Math.cos(angle)).multiply(0.16);
        Vec3d base = new Vec3d(x,y,z);
        Vec3d tip = base.add(axis.multiply(length));
        line(out,m,base.add(side),tip,c,1.0f);
        line(out,m,base.subtract(side),tip,c,1.0f);
        line(out,m,base.add(side),base.subtract(side),c,0.85f);
        line(out,m,base.add(0,0.12,0),base.add(0,-0.12,0),new float[]{1,1,1},0.8f);
    }

    private static void arc(VertexConsumer out, Matrix4f m, float radius, float y, float phase, float[] c, int steps) {
        for (int i=0;i<steps;i++) {
            double a0=phase+i*Math.PI/steps, a1=phase+(i+1)*Math.PI/steps;
            line(out,m,new Vec3d(Math.cos(a0)*radius,y,Math.sin(a0)*radius),
                    new Vec3d(Math.cos(a1)*radius,y,Math.sin(a1)*radius),c,0.8f);
        }
    }

    private static void slash(VertexConsumer out, Matrix4f m, float size, float y, float[] c) {
        line(out,m,new Vec3d(-size,y+1.1,-0.4),new Vec3d(size,y-1.1,0.4),c,1.0f);
        line(out,m,new Vec3d(-size*0.75,y+1.1,0.4),new Vec3d(size*0.75,y-1.1,-0.4),c,0.65f);
    }

    private static void bladePlane(VertexConsumer out, Matrix4f m, float y, float width, float[] c) {
        line(out,m,new Vec3d(-width,y,0),new Vec3d(width,y,0),c,1.0f);
        line(out,m,new Vec3d(-width,y,0),new Vec3d(-width*0.72,y+0.38,0),c,0.9f);
        line(out,m,new Vec3d(width,y,0),new Vec3d(width*0.72,y+0.38,0),c,0.9f);
        line(out,m,new Vec3d(-width*0.72,y+0.38,0),new Vec3d(width*0.72,y+0.38,0),c,0.9f);
    }

    private static void line(VertexConsumer out, Matrix4f m, Vec3d a, Vec3d b, float[] c, float alpha) {
        out.vertex(m,(float)a.x,(float)a.y,(float)a.z).color(c[0],c[1],c[2],alpha).normal(0,1,0).lineWidth(2.2f);
        out.vertex(m,(float)b.x,(float)b.y,(float)b.z).color(c[0],c[1],c[2],alpha).normal(0,1,0).lineWidth(2.2f);
    }
}