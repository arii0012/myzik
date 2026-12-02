package com.arrowclickfx.gui;

import com.arrowclickfx.ability.CursorAbility;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Lightweight non-pausing radial selector. The selected ability is committed on release. */
public final class RadialAbilityWheelScreen extends Screen {
    private static final int COUNT = CursorAbility.values().length;
    private static final float TAU = (float) (Math.PI * 2.0);
    private static CursorAbility selected = CursorAbility.DOMINION;
    private float open = 0.0f;
    private float openVelocity = 0.0f;
    private int hovered = -1;

    public RadialAbilityWheelScreen() {
        super(Text.literal("Cursor Ability Wheel"));
    }

    public static CursorAbility getSelected() { return selected; }
    public static void setSelected(CursorAbility ability) { selected = ability; }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (client == null || !GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_V).equals(GLFW.GLFW_PRESS)) {
            // The client tick handler closes and commits the wheel when V is released.
        }
    }

    public void updatePointer(double mouseX, double mouseY) {
        float dx = (float) mouseX - width * 0.5f;
        float dy = (float) mouseY - height * 0.5f;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance < 38.0f || distance > 170.0f) {
            hovered = -1;
            return;
        }
        float angle = (float) Math.atan2(dy, dx) + (float) Math.PI * 0.5f;
        if (angle < 0) angle += TAU;
        hovered = Math.min(COUNT - 1, (int) (angle / TAU * COUNT));
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        updatePointer(mouseX, mouseY);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        openVelocity += (1.0f - open) * 0.22f;
        openVelocity *= 0.72f;
        open += openVelocity;
        open = Math.min(1.0f, Math.max(0.0f, open));

        int cx = width / 2;
        int cy = height / 2;
        int radius = (int) (118 * open);
        ctx.fill(0, 0, width, height, 0x72030914);

        // Soft concentric rings, built from small quads for compatibility with vanilla GUI rendering.
        for (int ring = 0; ring < 3; ring++) {
            int r = radius - ring * 7;
            int color = ring == 0 ? 0xB91B2A40 : 0x7C526B91;
            drawCircle(ctx, cx, cy, r, color, 96);
        }

        for (int i = 0; i < COUNT; i++) {
            float mid = (i + 0.5f) * TAU / COUNT - (float) Math.PI * 0.5f;
            float a0 = i * TAU / COUNT - (float) Math.PI * 0.5f;
            float a1 = a0 + TAU / COUNT;
            int inner = (int) (47 * open);
            int outer = (int) (111 * open);
            boolean active = i == hovered;
            int color = active ? 0xB93EDCFF : 0x643F5C7B;
            drawSector(ctx, cx, cy, inner, outer, a0, a1, color);
            int ix = cx + (int) (Math.cos(mid) * 79 * open);
            int iy = cy + (int) (Math.sin(mid) * 79 * open);
            CursorAbility ability = CursorAbility.values()[i];
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(ability.icon), ix, iy - 8,
                    active ? 0xFFFFFFFF : 0xFFB8C9DE);
        }

        CursorAbility current = hovered >= 0 ? CursorAbility.values()[hovered] : selected;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(current.title), cx, cy - 8,
                0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(current.subtitle), cx, cy + 7,
                0xFF9FB5D0);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Release V to Select"), cx, cy + 145,
                0xFFB9C9DB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ARROWCLICKFX  •  SWARM PROTOCOL"), cx, cy - 151,
                0xFF72D8FF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    public void commitSelection() {
        if (hovered >= 0 && hovered < COUNT) selected = CursorAbility.values()[hovered];
    }

    private static void drawCircle(DrawContext ctx, int cx, int cy, int radius, int color, int segments) {
        if (radius <= 0) return;
        for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2.0 / segments;
            int x = cx + (int) (Math.cos(a) * radius);
            int y = cy + (int) (Math.sin(a) * radius);
            ctx.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private static void drawSector(DrawContext ctx, int cx, int cy, int inner, int outer,
                                   float start, float end, int color) {
        if (outer <= 0) return;
        int steps = 18;
        for (int i = 0; i < steps; i++) {
            float a = start + (end - start) * i / steps;
            float b = start + (end - start) * (i + 1) / steps;
            int x0 = cx + (int) (Math.cos(a) * inner);
            int y0 = cy + (int) (Math.sin(a) * inner);
            int x1 = cx + (int) (Math.cos(a) * outer);
            int y1 = cy + (int) (Math.sin(a) * outer);
            int x2 = cx + (int) (Math.cos(b) * outer);
            int y2 = cy + (int) (Math.sin(b) * outer);
            ctx.fill(Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1) + 1, Math.max(y0, y1) + 1, color);
            ctx.fill(Math.min(x0, x2), Math.min(y0, y2), Math.max(x0, x2) + 1, Math.max(y0, y2) + 1, color);
        }
    }
}
