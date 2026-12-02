package com.arrowclickfx.gui;

import com.arrowclickfx.ability.AbilityBranch;
import com.arrowclickfx.ability.CursorAbility;
import com.arrowclickfx.ability.SwarmAbility;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Five-branch, eight-sector selector. Hold V, point at a branch and ability, release to commit. */
public final class RadialAbilityWheelScreen extends Screen {
    private static final float TAU = (float) (Math.PI * 2.0);
    private static SwarmAbility selected = SwarmAbility.HEAVENLY_BLADE_JUDGMENT;
    private static AbilityBranch selectedBranch = AbilityBranch.COMBAT;
    private float open, openVelocity;
    private int hoveredBranch = -1, hoveredAbility = -1;
    // Keep the branch preview locked while the pointer moves inward to choose an ability.
    private AbilityBranch previewBranch = selectedBranch;
    private float hoverEase;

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

    public static void restoreSelection(String id) {
        if (id == null || id.isBlank()) return;
        try {
            setSelected(SwarmAbility.valueOf(id));
        } catch (IllegalArgumentException ignored) {
            selected = SwarmAbility.HEAVENLY_BLADE_JUDGMENT;
            selectedBranch = AbilityBranch.COMBAT;
        }
    }

    public static void setSelected(SwarmAbility ability) {
        if (ability == null) return;
        selected = ability;
        selectedBranch = AbilityBranch.of(ability);
        if (com.arrowclickfx.client.ArrowClickFXClient.CONFIG != null) {
            com.arrowclickfx.client.ArrowClickFXClient.CONFIG.selectedSwarmAbility = ability.name();
        }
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
        hoverEase += ((hoveredAbility >= 0 || hoveredBranch >= 0 ? 1f : 0f) - hoverEase) * 0.18f;
        ctx.fill(0, 0, width, height, 0x99050A12);
        // A soft central disc and two clean, continuous rings replace the dotted outline.
        drawRing(ctx, cx, cy, (int)(184 * open), 0x6655C8F2, 128);
        drawRing(ctx, cx, cy, (int)(112 * open), 0x5577A9C9, 112);
        drawRing(ctx, cx, cy, (int)(38 * open), 0x8877DDF5, 80);
        drawDisc(ctx, cx, cy, (int)(35 * open), 0xE80C1522);
        ctx.fill(cx - 2, cy - 34, cx + 2, cy - 29, 0xFF76DDFB);

        AbilityBranch[] branches = AbilityBranch.values();
        for (int i = 0; i < 5; i++) {
            float mid = (i + 0.5f) * TAU / 5 - (float)Math.PI * 0.5f;
            float a0 = i * TAU / 5 - (float)Math.PI * 0.5f, a1 = a0 + TAU / 5;
            boolean active = branches[i] == previewBranch;
            drawSector(ctx, cx, cy, (int)(116 * open), (int)(178 * open), a0, a1,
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
            drawSector(ctx, cx, cy, (int)(42 * open), (int)(108 * open), a0, a1,
                    active ? 0xD05ADCF5 : 0x884A6683);
            int tx = cx + (int)(Math.cos(mid) * 66 * open), ty = cy + (int)(Math.sin(mid) * 66 * open);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(abilities.get(i).icon), tx, ty - 8, active ? 0xFFFFFFFF : 0xFFD1E2F2);
            String shortName = textRenderer.trimToWidth(abilities.get(i).title, 52);
            int lx = cx + (int)(Math.cos(mid) * 91 * open);
            int ly = cy + (int)(Math.sin(mid) * 91 * open);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(shortName), lx, ly + 1,
                    active ? 0xFFFFFFFF : 0xFFB7C9DA);
        }

        SwarmAbility preview = hoveredAbility >= 0 ? abilities.get(hoveredAbility) : selected;
        if (!branch.abilities().contains(preview)) preview = abilities.get(0);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ТЕКУЩАЯ ВЕТКА"), cx, cy - 20, 0xFF79CBEA);
        String title = textRenderer.trimToWidth(preview.title, 206);
        String subtitle = textRenderer.trimToWidth(preview.subtitle, 206);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(title), cx, cy - 6, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(subtitle), cx, cy + 9, 0xFFB1C6DA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(branch.title.toUpperCase(java.util.Locale.ROOT)), cx, cy + 23, 0xFF83A9C2);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("5 ВЕТОК  /  40 СПОСОБНОСТЕЙ"), cx, cy + 204, 0xFF9CB5CB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("V удерживать · отпустить для выбора · ESC отмена"), cx, cy + 219, 0xFFB9C9DB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ARROWCLICKFX"), cx, cy - 210, 0xFF72D8FF);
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
        if (com.arrowclickfx.client.ArrowClickFXClient.CONFIG != null) {
            com.arrowclickfx.client.ArrowClickFXClient.CONFIG.selectedSwarmAbility = selected.name();
            com.arrowclickfx.client.ArrowClickFXClient.CONFIG.save();
        }
    }

    private static void drawDisc(DrawContext ctx, int cx, int cy, int radius, int color) {
        if (radius <= 0) return;
        for (int y = -radius; y <= radius; y++) {
            int half = (int) Math.sqrt(Math.max(0, radius * radius - y * y));
            ctx.fill(cx - half, cy + y, cx + half + 1, cy + y + 1, color);
        }
    }

    private static void drawRing(DrawContext ctx, int cx, int cy, int radius, int color, int ignoredSegments) {
        if (radius <= 0) return;
        int inner = Math.max(0, radius - 2);
        for (int y = -radius; y <= radius; y++) {
            int outerHalf = (int) Math.sqrt(Math.max(0, radius * radius - y * y));
            int innerHalf = Math.abs(y) < inner
                    ? (int) Math.sqrt(Math.max(0, inner * inner - y * y)) : 0;
            if (innerHalf <= 0) {
                ctx.fill(cx - outerHalf, cy + y, cx + outerHalf + 1, cy + y + 1, color);
            } else {
                ctx.fill(cx - outerHalf, cy + y, cx - innerHalf + 1, cy + y + 1, color);
                ctx.fill(cx + innerHalf, cy + y, cx + outerHalf + 1, cy + y + 1, color);
            }
        }
    }

    private static void drawSector(DrawContext ctx, int cx, int cy, int inner, int outer,
                                   float start, float end, int color) {
        if (outer <= 0 || outer <= inner) return;
        int outerSq = outer * outer;
        int innerSq = inner * inner;
        for (int y = -outer; y <= outer; y += 2) {
            for (int x = -outer; x <= outer; x += 2) {
                int d2 = x * x + y * y;
                if (d2 < innerSq || d2 > outerSq) continue;
                float angle = (float) Math.atan2(y, x);
                if (angle < 0) angle += TAU;
                float a0 = start % TAU;
                float a1 = end % TAU;
                if (a0 < 0) a0 += TAU;
                if (a1 < 0) a1 += TAU;
                boolean inside = a0 <= a1
                        ? angle >= a0 && angle <= a1
                        : angle >= a0 || angle <= a1;
                if (inside) ctx.fill(cx + x, cy + y, cx + x + 2, cy + y + 2, color);
            }
        }
    }
}