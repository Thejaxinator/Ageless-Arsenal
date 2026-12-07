package com.jax.destiny2mc.status.client;

import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import com.jax.destiny2mc.status.StatusInstance;
import com.jax.destiny2mc.status.StatusType;
import com.jax.destiny2mc.tenno.client.VitruvianUi;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Multi-theme Status, Buff & Debuff HUD renderer adapting automatically to HudConfig.hudStyle:
 * - 0: Destiny 2 FUI (lower-left vertical buff/debuff feed with chevrons, xN stacks, and 0:08 timer)
 * - 1: Minecraft Compact (vanilla stone/slot styled status pills along top-left)
 * - 2: Simple Minimal (clean borderless icon + stack + timer strip)
 * - 3: Borderlands 2 (angled Vault Hunter hazard badges)
 * - 4: Borderlands 4 (chamfered modern tech chips with elemental top-rails)
 * - 5: Tenno Vitruvian (Warframe top-right horizontal icon tray with stack badge & countdown)
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class StatusHudRenderer {
    private static final ResourceLocation MC_SLOT = ResourceLocation.withDefaultNamespace("container/slot");

    private StatusHudRenderer() {}

    public static ResourceLocation iconFor(StatusType type) {
        HudConfig.ensureLoaded();
        String folder = HudConfig.pixelArtIcons ? "statuses_pixel/" : "statuses/";
        return DestinyUiTextures.tex(folder + type.id() + ".png");
    }

    public static String formatTimer(int remainingTicks, boolean compactSeconds) {
        int sec = Math.max(0, (remainingTicks + 19) / 20);
        if (compactSeconds) {
            return sec >= 60 ? ((sec / 60) + "m") : (sec + "s");
        }
        return String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
    }

    @SubscribeEvent
    public static void onRenderHud(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || mc.options.hideGui || player.isSpectator()) return;

        HudConfig.ensureLoaded();
        List<StatusInstance.WireEntry> list = StatusClientCache.playerStatuses();
        if (list.isEmpty()) return;

        GuiGraphics g = event.getGuiGraphics();
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        int style = HudConfig.hudStyle;
        float scale = HudConfig.getScale();

        renderStyledStatuses(g, mc.font, list, style, sw, sh, scale, false);
    }

    public static void renderPreviewInViewport(GuiGraphics g, int vx, int vy, int vw, int vh) {
        Minecraft mc = Minecraft.getInstance();
        HudConfig.ensureLoaded();
        List<StatusInstance.WireEntry> live = StatusClientCache.playerStatuses();
        List<StatusInstance.WireEntry> entries = live.isEmpty() ? StatusClientCache.samplePreviewStatuses() : live;
        g.enableScissor(vx, vy, vx + vw, vy + vh);
        g.pose().pushPose();
        g.pose().translate(vx, vy, 0);
        renderStyledStatuses(g, mc.font, entries, HudConfig.hudStyle, vw, vh, Math.min(0.80f, HudConfig.getScale()), true);
        g.pose().popPose();
        g.disableScissor();
    }

    private static void renderStyledStatuses(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                             int style, int areaW, int areaH, float scale, boolean preview) {
        int maxRows = preview ? Math.min(3, list.size()) : Math.min(6, list.size());
        switch (style) {
            case 5 -> renderTennoTopRight(g, font, list, maxRows, areaW, scale, preview);
            case 1 -> renderMinecraftCompact(g, font, list, maxRows, scale);
            case 2 -> renderMinimal(g, font, list, maxRows, areaH, scale, preview);
            case 3 -> renderBorderlands2(g, font, list, maxRows, areaH, scale, preview);
            case 4 -> renderBorderlands4(g, font, list, maxRows, areaH, scale, preview);
            default -> renderDestinyFeed(g, font, list, maxRows, areaH, scale, preview);
        }
    }

    private static void renderDestinyFeed(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                          int count, int areaH, float scale, boolean preview) {
        int baseX = preview ? 6 : 12;
        int bottomY = preview ? (areaH - 6) : (areaH - Math.round(92 * scale));
        g.pose().pushPose();
        g.pose().translate(baseX, bottomY, 0);
        g.pose().scale(scale, scale, 1.0f);

        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            int y = -(i + 1) * 15;
            boolean buff = t.isBeneficial();
            int accent = t.argbColor();

            String stackStr = (e.stacks() > 1 || t.stackRule() == StatusType.StackRule.THRESHOLD_100)
                    ? (" x" + e.stacks()) : "";
            String label = t.displayName() + stackStr;
            String timer = formatTimer(e.remainingTicks(), false);
            int rowW = 24 + font.width(label) + 8 + font.width(timer) + 6;

            g.fill(0, y, rowW, y + 13, 0xB010151B);
            g.fill(0, y, 2, y + 13, buff ? 0xFF66E0A3 : 0xFFFF5252);
            DestinyUiTextures.drawTinted(g, iconFor(t), 4, y + 1, 11, 11, 0xFFFFFFFF);

            String chevron = buff ? "▲" : "▼";
            g.drawString(font, chevron, 16, y + 3, buff ? 0xFF7AE582 : 0xFFFF6B6B, false);
            g.drawString(font, label, 23, y + 3, 0xFFF2F5F8, true);
            g.drawString(font, timer, rowW - font.width(timer) - 4, y + 3, accent, true);
        }
        g.pose().popPose();
    }

    private static void renderTennoTopRight(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                            int count, int areaW, float scale, boolean preview) {
        int rightX = areaW - (preview ? 6 : 10);
        int topY = preview ? 6 : 22;
        g.pose().pushPose();
        g.pose().translate(rightX, topY, 0);
        g.pose().scale(scale, scale, 1.0f);

        int cellW = 24;
        int gap = 4;
        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            int x = -(i + 1) * (cellW + gap) + gap;
            boolean buff = t.isBeneficial();
            int border = buff ? VitruvianUi.CYAN : VitruvianUi.NEGATIVE;

            g.fill(x, 0, x + cellW, 22, 0xD410151C);
            g.fill(x, 0, x + cellW, 2, border);
            g.fill(x, 21, x + cellW, 22, 0x6649525E);
            int progW = Math.round((cellW - 2) * e.durationRatio());
            g.fill(x + 1, 20, x + 1 + progW, 21, t.argbColor());

            DestinyUiTextures.drawTinted(g, iconFor(t), x + 4, 3, 15, 15, 0xFFFFFFFF);

            if (e.stacks() > 1 || t.stackRule() == StatusType.StackRule.THRESHOLD_100) {
                String st = Integer.toString(e.stacks());
                g.pose().pushPose();
                g.pose().translate(x + cellW - 1 - font.width(st) * 0.68f, 12, 0);
                g.pose().scale(0.68f, 0.68f, 1.0f);
                g.drawString(font, st, 0, 0, 0xFFFFFFFF, true);
                g.pose().popPose();
            }

            String tm = formatTimer(e.remainingTicks(), true);
            g.pose().pushPose();
            g.pose().translate(x + (cellW - font.width(tm) * 0.72f) / 2f, 24, 0);
            g.pose().scale(0.72f, 0.72f, 1.0f);
            g.drawString(font, tm, 0, 0, buff ? VitruvianUi.SKY_BLUE_SOFT : 0xFFFF8888, true);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    private static void renderMinecraftCompact(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                               int count, float scale) {
        g.pose().pushPose();
        g.pose().translate(8, 8, 0);
        g.pose().scale(scale, scale, 1.0f);

        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            int y = i * 20;
            String label = t.displayName() + (e.stacks() > 1 ? (" x" + e.stacks()) : "");
            String tm = formatTimer(e.remainingTicks(), true);
            int w = 22 + font.width(label) + 8 + font.width(tm) + 6;

            g.fill(0, y, w, y + 18, 0xFFC6C6C6);
            g.fill(0, y, w, y + 1, 0xFFFFFFFF);
            g.fill(0, y + 17, w, y + 18, 0xFF555555);
            g.blitSprite(MC_SLOT, 1, y + 1, 16, 16);
            DestinyUiTextures.drawTinted(g, iconFor(t), 2, y + 2, 14, 14, 0xFFFFFFFF);
            g.drawString(font, label, 20, y + 5, 0xFF303030, false);
            g.drawString(font, tm, w - font.width(tm) - 4, y + 5, t.isBeneficial() ? 0xFF1F6E32 : 0xFF9E2A2B, false);
        }
        g.pose().popPose();
    }

    private static void renderMinimal(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                      int count, int areaH, float scale, boolean preview) {
        int baseY = preview ? (areaH - 22) : (areaH - Math.round(78 * scale));
        g.pose().pushPose();
        g.pose().translate(10, baseY, 0);
        g.pose().scale(scale, scale, 1.0f);
        int cx = 0;
        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            DestinyUiTextures.drawTinted(g, iconFor(t), cx, 0, 12, 12, 0xFFFFFFFF);
            String txt = (e.stacks() > 1 ? ("x" + e.stacks() + " ") : "") + formatTimer(e.remainingTicks(), true);
            g.drawString(font, txt, cx + 14, 2, t.argbColor(), true);
            cx += 18 + font.width(txt) + 6;
        }
        g.pose().popPose();
    }

    private static void renderBorderlands2(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                           int count, int areaH, float scale, boolean preview) {
        int baseY = preview ? 6 : (areaH - Math.round(96 * scale));
        g.pose().pushPose();
        g.pose().translate(12, baseY, 0);
        g.pose().scale(scale, scale, 1.0f);
        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            int x = i * 32;
            int y = preview ? 0 : -24;
            int border = t.isBeneficial() ? 0xFFFFCF38 : 0xFFFF4438;
            g.fill(x - 1, y - 1, x + 27, y + 23, 0xFF0A0C0E);
            g.fill(x, y, x + 26, y + 22, 0xDD1A2228);
            g.fill(x, y, x + 26, y + 2, border);
            DestinyUiTextures.drawTinted(g, iconFor(t), x + 5, y + 3, 15, 15, 0xFFFFFFFF);
            String badge = e.stacks() > 1 ? ("x" + e.stacks()) : formatTimer(e.remainingTicks(), true);
            g.drawString(font, badge, x + (26 - font.width(badge)) / 2, y + 14, 0xFFFFF4B8, true);
        }
        g.pose().popPose();
    }

    private static void renderBorderlands4(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                           int count, int areaH, float scale, boolean preview) {
        int baseY = preview ? (areaH - 6) : (areaH - Math.round(92 * scale));
        g.pose().pushPose();
        g.pose().translate(12, baseY, 0);
        g.pose().scale(scale, scale, 1.0f);
        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            int y = -(i + 1) * 16;
            String lbl = t.displayName().toUpperCase(Locale.ROOT) + (e.stacks() > 1 ? (" [" + e.stacks() + "]") : "");
            String tm = formatTimer(e.remainingTicks(), true);
            int w = 22 + font.width(lbl) + 10 + font.width(tm) + 6;
            g.fill(0, y, w, y + 14, 0xD812161D);
            g.fill(0, y, w, y + 1, t.argbColor());
            g.fill(0, y, 3, y + 14, 0xFFFB9154);
            DestinyUiTextures.drawTinted(g, iconFor(t), 5, y + 2, 11, 11, 0xFFFFFFFF);
            g.drawString(font, lbl, 19, y + 3, 0xFFF4F6FA, true);
            g.drawString(font, tm, w - font.width(tm) - 4, y + 3, 0xFFFB9154, true);
        }
        g.pose().popPose();
    }
}
