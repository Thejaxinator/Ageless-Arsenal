package com.jax.destiny2mc.binder.client;

/**
 * Computes lower-left HUD layout coordinates for the Ammo card (hidden when unarmed)
 * and the Super + Ability cooldown cluster, guaranteeing zero overlap with the vanilla
 * hotbar, offhand slot, hearts, armor, and XP bar even on high GUI scales (Scale 3/4, 110%).
 */
public record CombatHudLayout(int left, int ammoBaseline, int abilityTop, int topMostY, float scale) {
    private static final int MARGIN = 6;
    private static final int LEFT = 10;

    public static int ammoWidth(int style) {
        return style == 1 ? 128 : 134;
    }

    public static int ammoHeight(int style) {
        return style == 1 ? 34 : 30;
    }

    public static int abilityLeft(int left, int style, int rowWidth, float scale, boolean armed) {
        if (!armed) return left;
        return left;
    }

    public static int gap(float scale) {
        return Math.max(2, (int) Math.ceil(3 * scale));
    }

    public static CombatHudLayout place(int guiWidth, int guiHeight, int style, float scale,
                                        int abilityWidth, int abilityHeight, int reservedBottom,
                                        boolean armed, boolean hasOffhand) {
        int baseWidth = armed ? ammoWidth(style) : 0;
        int contentWidth = Math.max(baseWidth, abilityWidth);
        int left = Math.min(LEFT, Math.max(4, guiWidth / 16));

        float fitted = Math.min(scale, (float) Math.max(1, guiWidth - left - 4) / Math.max(1, contentWidth));
        int estimatedRight = left + (int) Math.ceil(contentWidth * fitted);

        // Vanilla hotbar spans [guiWidth/2 - 91 .. guiWidth/2 + 91], and offhand extends to guiWidth/2 - 120.
        int hotbarLeft = guiWidth / 2 - (hasOffhand ? 122 : 93);
        boolean collidesWithCenterHud = (estimatedRight + 6) > hotbarLeft;
        int bottom = guiHeight - (collidesWithCenterHud ? Math.max(MARGIN, reservedBottom) : MARGIN);

        int ammoLogical = armed ? (ammoHeight(style) + 14) : 0; // +14 reserves perk banner clearance
        int gapLogical = (armed && abilityHeight > 0) ? 3 : 0;
        int logicalHeight = ammoLogical + gapLogical + abilityHeight;

        if (bottom < 16) bottom = Math.max(12, guiHeight - MARGIN);
        if (logicalHeight > 0) {
            fitted = Math.min(fitted, (float) Math.max(1, bottom - 6) / logicalHeight);
        }

        int abilityPixels = (int) Math.ceil(abilityHeight * fitted);
        int gapPx = (armed && abilityHeight > 0) ? gap(fitted) : 0;
        int abilityTop = bottom - abilityPixels;
        int ammoBaseline = abilityTop - gapPx;
        int topMost = armed
                ? (ammoBaseline - (int) Math.ceil((ammoHeight(style) + 14) * fitted))
                : abilityTop;
        return new CombatHudLayout(left, ammoBaseline, abilityTop, Math.max(4, topMost), fitted);
    }
}
