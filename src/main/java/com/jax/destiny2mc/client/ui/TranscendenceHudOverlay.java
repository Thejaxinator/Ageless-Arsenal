package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.binder.client.BinderKeys;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Renders the Prismatic Dual Light (#77D4FC) & Darkness (#D9822B) Transcendence HUD bar
 * directly between the Super bar and the 3 ability cooldown tiles when Prismatic is active.
 */
@OnlyIn(Dist.CLIENT)
public final class TranscendenceHudOverlay {
    public static final int LIGHT_COLOR = 0xFF77D4FC;
    public static final int DARK_COLOR = 0xFFD9822B;
    public static final int PRISMATIC_PINK = 0xFFE582B2;
    public static final int BAR_HEIGHT = 10;

    private TranscendenceHudOverlay() {}

    public static boolean isVisible(PlayerSubclassData data) {
        return data != null && data.activeDefinition().isSynthesis();
    }

    public static void draw(GuiGraphics g, Font font, PlayerSubclassData data, int x, int y, int width, int style) {
        if (!isVisible(data)) return;

        int barY = y + 1;
        int barH = 4;
        int mid = x + width / 2;
        int halfW = (width - 4) / 2;

        // Trough background
        int troughBg = style == 1 ? 0xCC1E1E1E : 0xCC10151C;
        g.fill(x, barY, x + width, barY + barH, troughBg);
        g.fill(x, barY, x + width, barY + 1, 0x36FFFFFF);

        if (data.isTranscendent()) {
            float frac = Math.clamp(data.transcendenceActiveTicks() / (float) Math.max(1, data.transcendenceMaxTicks()), 0f, 1f);
            int span = Math.round(halfW * frac);
            g.fill(mid - span, barY + 1, mid + span, barY + barH - 1, PRISMATIC_PINK);
            DestinyUiTextures.drawFilledDiamond(g, mid, barY + 2, 3, 0xFFF5DC56, PRISMATIC_PINK);

            String activeTxt = "TRANSCENDENT";
            g.pose().pushPose();
            g.pose().translate(mid - (font.width(activeTxt) * 0.62f) / 2f, barY + 5, 0);
            g.pose().scale(0.62f, 0.62f, 1.0f);
            g.drawString(font, activeTxt, 0, 0, PRISMATIC_PINK, true);
            g.pose().popPose();
            return;
        }

        float lightFrac = Math.clamp(data.lightTranscendence() / 1000.0f, 0.0f, 1.0f);
        float darkFrac = Math.clamp(data.darkTranscendence() / 1000.0f, 0.0f, 1.0f);
        int lightFill = Math.round(halfW * lightFrac);
        int darkFill = Math.round(halfW * darkFrac);

        // Left Light bar fills inward toward center diamond; Right Darkness bar fills inward toward center diamond
        if (lightFill > 0) {
            g.fill(x + 1, barY + 1, x + 1 + lightFill, barY + barH - 1, LIGHT_COLOR);
        }
        if (darkFill > 0) {
            g.fill(x + width - 1 - darkFill, barY + 1, x + width - 1, barY + barH - 1, DARK_COLOR);
        }

        boolean ready = data.canActivateTranscendence();
        boolean pulse = ready && ((System.currentTimeMillis() / 220L) % 2L == 0L);
        int diamondFill = ready ? (pulse ? 0xFFF5DC56 : PRISMATIC_PINK) : 0xFF232B35;
        DestinyUiTextures.drawFilledDiamond(g, mid, barY + 2, 2, diamondFill, ready ? 0xFFFFFFFF : 0x88FFFFFF);

        if (ready) {
            String prompt = "[" + BinderKeys.transcendKeyName() + "] TRANSCEND";
            g.pose().pushPose();
            g.pose().translate(mid - (font.width(prompt) * 0.62f) / 2f, barY + 5, 0);
            g.pose().scale(0.62f, 0.62f, 1.0f);
            g.drawString(font, prompt, 0, 0, pulse ? 0xFFF5DC56 : PRISMATIC_PINK, true);
            g.pose().popPose();
        }
    }
}
