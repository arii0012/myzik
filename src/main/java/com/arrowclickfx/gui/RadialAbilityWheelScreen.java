package com.arrowclickfx.gui;

import com.arrowclickfx.ability.AbilityBranch;
import com.arrowclickfx.ability.CursorAbility;
import com.arrowclickfx.ability.SwarmAbility;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Five-branch, eight-sector glass radial selector. Hold V/middle mouse and release to commit. */
public final class RadialAbilityWheelScreen extends Screen {
    private static final float TAU = (float) (Math.PI * 2.0);
    private static SwarmAbility selected = SwarmAbility.HEAVENLY_BLADE_JUDGMENT;
    private static AbilityBranch selectedBranch = AbilityBranch.COMBAT;
    private float open, openVelocity;
    private int hoveredBranch = -1, hoveredAbility = -1;
    // Keep the branch preview locked while the pointer moves inward to choose an ability.
    private AbilityBranch previewBranch = selectedBranch;

    public RadialAbilityWheelScreen() { super(Text.literal("ArrowClickFX Ability Wheel")); }
    public static SwarmAbility getSelectedSwarmAbility() { return selected; }
    public static CursorAbility getSelected() { return legacyAbility(selected); }

    private static CursorAbility legacyAbility(SwarmAbility ability) {
        return switch (ability) {
            case TELEKINETIC_GIANT_HANDS -> CursorAbility.GOD_HAND;
            case TELEKINETIC_PALM_FLIGHT -> CursorAbility.HAND_FLIGHT;
            case CYBER_SKY_BRIDGE -> CursorAbility.SKY_BRIDGE;
            case CURSOR_METEOR_STRIKE -> CursorAbility.METEOR;
            case BLADE_TORNADO_BARRAGE -> CursorAbility.TORNADO;
            case DEFLECTOR_AEGIS_DOME -> CursorAbility.DOME;
            case SWARM_SUPERNOVA, HEAVENLY_BLADE_JUDGMENT, EXECUTIONERS_GUILLOTINE -> CursorAbility.NOVA;
            case CRIMSON_WALTZ -> CursorAbility.SPATIAL_DASH;
            case LONG_REACH_LINK -> CursorAbility.LONG_REACH;
            default -> CursorAbility.DOMINION;
        };
    }

    public static void setSelected(SwarmAbility ability) {
        if (ability == null) return;
        selected = ability;
        selectedBranch = AbilityBranch.of(ability);
    }

    public static void setSelected(CursorAbility ability) {
        if (ability == null) return;
        for (AbilityBranch branch : AbilityBranch.values())
            for (SwarmAbility candidate : branch.abilities())
                if (legacyAbility(candidate) == ability) { setSelected(candidate); return; }
    }

    @Override public boolean shouldPause() { return false; }

    public void updatePointer(double mouseX, double mouseY) {
        float dx = (float) mouseX - width * 0.5f, dy = (float) mouseY - height * 0.5f;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        hoveredBranch = hoveredAbility = -1;
        if (distance >= 108 && distance <= 176) {
            hoveredBranch = sector(dx, dy, 5);
            previewBranch = AbilityBranch.values()[hoveredBranch];
        } else if (distance >= 36 && distance <= 98) {
            // Do not fall back to the previously selected branch when the cursor
            // crosses from the outer branch ring into the inner ability ring.
            hoveredAbility = sector(dx, dy, 8);
        }
    }

    private static int sector(float dx, float dy, int count) {
        float angle = (float) Math.atan2(dy, dx) + (float) Math.PI * 0.5f;
        if (angle < 0) angle += TAU;
        return Math.min(count - 1, (int) (angle / TAU * count));
    }

    @Override public void mouseMoved(double mouseX, double mouseY) { updatePointer(mouseX, mouseY); }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        updatePointer(mouseX, mouseY);
        openVelocity += (1 - open) * 0.20f;
        openVelocity *= 0.70f;
        open = Math.min(1, Math.max(0, open + openVelocity));
        int cx = width / 2, cy = height / 2;
        ctx.fill(0, 0, width, height, 0x68040A14);
        drawRing(ctx, cx, cy, (int)(176 * open), 0x4455DFFF, 128);
        drawRing(ctx, cx, cy, (int)(103 * open), 0x6677C7E8, 112);
        drawRing(ctx, cx, cy, (int)(32 * open), 0xAA65B9D8, 80);

        AbilityBranch[] branches = AbilityBranch.values();
        for (int i = 0; i < 5; i++) {
            float mid = (i + 0.5f) * TAU / 5 - (float)Math.PI * 0.5f;
            float a0 = i * TAU / 5 - (float)Math.PI * 0.5f, a1 = a0 + TAU / 5;
            boolean active = branches[i] == previewBranch;
            drawSector(ctx, cx, cy, (int)(109 * open), (int)(170 * open), a0, a1,
                    active ? 0xB83AC8E8 : 0x663B526C);
            int tx = cx + (int)(Math.cos(mid) * 139 * open), ty = cy + (int)(Math.sin(mid) * 139 * open);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(branches[i].icon), tx, ty - 11, active ? 0xFFFFFFFF : 0xFFB6C8D9);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(branches[i].title), tx, ty + 5, active ? 0xFFBCEEFF : 0xFF9AADC2);
        }

        AbilityBranch branch = previewBranch;
        var abilities = branch.abilities();
        for (int i = 0; i < 8; i++) {
            float mid = (i + 0.5f) * TAU / 8 - (float)Math.PI * 0.5f;
            float a0 = i * TAU / 8 - (float)Math.PI * 0.5f, a1 = a0 + TAU / 8;
            boolean active = branch == previewBranch && i == hoveredAbility;
            drawSector(ctx, cx, cy, (int)(38 * open), (int)(99 * open), a0, a1,
                    active ? 0xD05ADCF5 : 0x884A6683);
            int tx = cx + (int)(Math.cos(mid) * 68 * open), ty = cy + (int)(Math.sin(mid) * 68 * open);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(abilities.get(i).icon), tx, ty - 7, active ? 0xFFFFFFFF : 0xFFD1E2F2);
        }

        SwarmAbility preview = hoveredAbility >= 0 ? abilities.get(hoveredAbility) : selected;
        if (!branch.abilities().contains(preview)) preview = abilities.get(0);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(preview.title), cx, cy - 8, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(preview.subtitle), cx, cy + 8, 0xFFB1C6DA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("5 ВЕТОК  ·  8 СПОСОБНОСТЕЙ В КАЖДОЙ"), cx, cy + 194, 0xFF9CB5CB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Внешний круг — ветка · внутренний — способность"), cx, cy + 208, 0xFFB9C9DB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ARROWCLICKFX  •  GLASS PROTOCOL"), cx, cy - 202, 0xFF72D8FF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    public void commitSelection() {
        // Commit the previewed branch first, then the inner-ring ability.
        // This allows one continuous V-hold gesture: outer ring -> inner ring.
        selectedBranch = previewBranch == null ? selectedBranch : previewBranch;
        if (hoveredAbility >= 0 && hoveredAbility < 8) {
            selected = selectedBranch.abilities().get(hoveredAbility);
        } else if (!selectedBranch.abilities().contains(selected)) {
            selected = selectedBranch.abilities().get(0);
        }
    }

    private static void drawRing(DrawContext ctx, int cx, int cy, int radius, int color, int segments) {
        if (radius <= 0) return;
        for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2 / segments;
            int x = cx + (int)(Math.cos(a) * radius), y = cy + (int)(Math.sin(a) * radius);
            ctx.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private static void drawSector(DrawContext ctx, int cx, int cy, int inner, int outer, float start, float end, int color) {
        if (outer <= 0) return;
        int steps = 20;
        for (int i = 0; i < steps; i++) {
            float a = start + (end - start) * i / steps, b = start + (end - start) * (i + 1) / steps;
            int x1 = cx + (int)(Math.cos(a) * inner), y1 = cy + (int)(Math.sin(a) * inner);
            int x2 = cx + (int)(Math.cos(a) * outer), y2 = cy + (int)(Math.sin(a) * outer);
            int x3 = cx + (int)(Math.cos(b) * outer), y3 = cy + (int)(Math.sin(b) * outer);
            ctx.fill(Math.min(x1,x2), Math.min(y1,y2), Math.max(x1,x2)+1, Math.max(y1,y2)+1, color);
            ctx.fill(Math.min(x1,x3), Math.min(y1,y3), Math.max(x1,x3)+1, Math.max(y1,y3)+1, color);
        }
    }
}