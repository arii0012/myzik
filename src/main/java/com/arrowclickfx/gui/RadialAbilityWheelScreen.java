package com.arrowclickfx.gui;

import com.arrowclickfx.ability.AbilityCategory;
import com.arrowclickfx.ability.CursorAbility;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Two-tier glass-style selector. Hold V/middle mouse, choose a branch, then an ability. */
public final class RadialAbilityWheelScreen extends Screen {
    private static final float TAU = (float) (Math.PI * 2.0);
    private static CursorAbility selected = CursorAbility.DOMINION;
    private static AbilityCategory selectedCategory = AbilityCategory.ARTIFICIAL;
    private float open;
    private float openVelocity;
    private int hoveredCategory = -1;
    private int hoveredAbility = -1;

    public RadialAbilityWheelScreen() { super(Text.literal("ArrowClickFX Ability Wheel")); }
    public static CursorAbility getSelected() { return selected; }
    public static void setSelected(CursorAbility ability) {
        if (ability == null) return;
        selected = ability;
        for (AbilityCategory category : AbilityCategory.values()) {
            if (category.abilities().contains(ability)) selectedCategory = category;
        }
    }
    @Override public boolean shouldPause() { return false; }

    public void updatePointer(double mouseX, double mouseY) {
        float dx = (float) mouseX - width * 0.5f;
        float dy = (float) mouseY - height * 0.5f;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        hoveredCategory = -1;
        hoveredAbility = -1;
        if (distance >= 104.0f && distance <= 174.0f) {
            hoveredCategory = sector(dx, dy, AbilityCategory.values().length);
            selectedCategory = AbilityCategory.values()[hoveredCategory];
        } else if (distance >= 34.0f && distance <= 96.0f) {
            hoveredAbility = sector(dx, dy, Math.max(1, selectedCategory.abilities().size()));
        }
    }

    private static int sector(float dx, float dy, int count) {
        float angle = (float) Math.atan2(dy, dx) + (float) Math.PI * 0.5f;
        if (angle < 0) angle += TAU;
        return Math.min(count - 1, (int) (angle / TAU * count));
    }

    @Override public void mouseMoved(double mouseX, double mouseY) { updatePointer(mouseX, mouseY); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        updatePointer(mouseX, mouseY);
        openVelocity += (1.0f - open) * 0.20f;
        openVelocity *= 0.70f;
        open = Math.min(1.0f, Math.max(0.0f, open + openVelocity));
        int cx = width / 2, cy = height / 2;
        ctx.fill(0, 0, width, height, 0x68040A14);

        // Soft concentric glass rings.
        drawRing(ctx, cx, cy, (int) (174 * open), 0x334DD9FF, 112);
        drawRing(ctx, cx, cy, (int) (101 * open), 0x5577C7E8, 96);
        drawRing(ctx, cx, cy, (int) (31 * open), 0x8865B9D8, 72);

        AbilityCategory[] categories = AbilityCategory.values();
        for (int i = 0; i < categories.length; i++) {
            float mid = (i + 0.5f) * TAU / categories.length - (float) Math.PI * 0.5f;
            float a0 = i * TAU / categories.length - (float) Math.PI * 0.5f;
            float a1 = a0 + TAU / categories.length;
            boolean active = i == (hoveredCategory >= 0 ? hoveredCategory : selectedCategory.ordinal());
            drawSector(ctx, cx, cy, (int) (108 * open), (int) (168 * open), a0, a1,
                    active ? 0xA83AC8E8 : 0x663B526C);
            int tx = cx + (int) (Math.cos(mid) * 137 * open);
            int ty = cy + (int) (Math.sin(mid) * 137 * open);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(categories[i].icon), tx, ty - 11,
                    active ? 0xFFFFFFFF : 0xFFB6C8D9);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(categories[i].title), tx, ty + 5,
                    active ? 0xFFBCEEFF : 0xFF9AADC2);
        }

        AbilityCategory branch = hoveredCategory >= 0 ? categories[hoveredCategory] : selectedCategory;
        var abilities = branch.abilities();
        for (int i = 0; i < abilities.size(); i++) {
            float mid = (i + 0.5f) * TAU / abilities.size() - (float) Math.PI * 0.5f;
            float a0 = i * TAU / abilities.size() - (float) Math.PI * 0.5f;
            float a1 = a0 + TAU / abilities.size();
            boolean active = branch == selectedCategory && i == hoveredAbility;
            drawSector(ctx, cx, cy, (int) (38 * open), (int) (91 * open), a0, a1,
                    active ? 0xC05ADCF5 : 0x884A6683);
            int tx = cx + (int) (Math.cos(mid) * 64 * open);
            int ty = cy + (int) (Math.sin(mid) * 64 * open);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(abilities.get(i).icon), tx, ty - 7,
                    active ? 0xFFFFFFFF : 0xFFD1E2F2);
        }

        CursorAbility preview = hoveredAbility >= 0 && hoveredCategory < 0
                ? abilities.get(Math.min(hoveredAbility, abilities.size() - 1)) : selected;
        if (hoveredCategory >= 0) {
            var next = branch.abilities();
            preview = next.contains(selected) ? selected : next.get(0);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(preview.title), cx, cy - 8, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(preview.subtitle), cx, cy + 8, 0xFFB1C6DA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ВНЕШНИЙ КРУГ — КАТЕГОРИЯ  ·  ВНУТРЕННИЙ — СПОСОБНОСТЬ"),
                cx, cy + 194, 0xFF9CB5CB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Отпусти V, чтобы подтвердить выбор"),
                cx, cy + 208, 0xFFB9C9DB);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ARROWCLICKFX  •  GLASS PROTOCOL"),
                cx, cy - 202, 0xFF72D8FF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    public void commitSelection() {
        AbilityCategory[] categories = AbilityCategory.values();
        if (hoveredCategory >= 0 && hoveredCategory < categories.length) {
            selectedCategory = categories[hoveredCategory];
            if (!selectedCategory.abilities().contains(selected)) selected = selectedCategory.abilities().get(0);
            return;
        }
        var abilities = selectedCategory.abilities();
        if (hoveredAbility >= 0 && hoveredAbility < abilities.size()) selected = abilities.get(hoveredAbility);
    }

    private static void drawRing(DrawContext ctx, int cx, int cy, int radius, int color, int segments) {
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
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float a = start + (end - start) * i / steps;
            float b = start + (end - start) * (i + 1) / steps;
            int x1 = cx + (int) (Math.cos(a) * inner), y1 = cy + (int) (Math.sin(a) * inner);
            int x2 = cx + (int) (Math.cos(a) * outer), y2 = cy + (int) (Math.sin(a) * outer);
            int x3 = cx + (int) (Math.cos(b) * outer), y3 = cy + (int) (Math.sin(b) * outer);
            ctx.fill(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2) + 1, Math.max(y1, y2) + 1, color);
            ctx.fill(Math.min(x1, x3), Math.min(y1, y3), Math.max(x1, x3) + 1, Math.max(y1, y3) + 1, color);
        }
    }
}
