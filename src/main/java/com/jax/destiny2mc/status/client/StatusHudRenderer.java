package com.jax.destiny2mc.status.client;

import com.jax.destiny2mc.binder.client.BinderHud;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import com.jax.destiny2mc.status.StatusInstance;
import com.jax.destiny2mc.status.StatusType;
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
 * 2-theme Status, Buff & Debuff HUD renderer matching HudConfig.validStyle():
 * - 0: Destiny 2 (lower-left vertical buff/debuff feed dynamically anchored above the Super/Ammo cluster)
 * - 1: Minecraft (vanilla slot-styled status pills along top-left)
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
        renderStyledStatuses(g, mc.font, list, HudConfig.validStyle(), g.guiWidth(), g.guiHeight(), HudConfig.getScale(), false);
    }

    public static void renderPreviewInViewport(GuiGraphics g, int vx, int vy, int vw, int vh) {
        Minecraft mc = Minecraft.getInstance();
        HudConfig.ensureLoaded();
        List<StatusInstance.WireEntry> live = StatusClientCache.playerStatuses();
        List<StatusInstance.WireEntry> entries = live.isEmpty() ? StatusClientCache.samplePreviewStatuses() : live;
        g.enableScissor(vx, vy, vx + vw, vy + vh);
        g.pose().pushPose();
        g.pose().translate(vx, vy, 0);
        renderStyledStatuses(g, mc.font, entries, HudConfig.validStyle(), vw, vh, Math.min(0.76f, HudConfig.getScale()), true);
        g.pose().popPose();
        g.disableScissor();
    }

    private static void renderStyledStatuses(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                             int style, int areaW, int areaH, float scale, boolean preview) {
        int maxRows = preview ? Math.min(2, list.size()) : Math.min(5, list.size());
        if (style == 1) {
            renderMinecraftCompact(g, font, list, maxRows, areaW, scale, preview);
        } else {
            renderDestinyFeed(g, font, list, maxRows, areaW, areaH, scale, preview);
        }
    }

    private static void renderDestinyFeed(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                          int count, int areaW, int areaH, float scale, boolean preview) {
        int baseX = preview ? Math.max(6, areaW - Math.round(132 * scale)) : 10;
        int clusterTop = BinderHud.lastClusterTopY();
        int bottomY = preview
                ? (areaH - 6)
                : (clusterTop > 0 ? Math.max(24, clusterTop - 4) : (areaH - Math.round(64 * scale)));

        g.pose().pushPose();
        g.pose().translate(baseX, bottomY, 0);
        g.pose().scale(scale, scale, 1.0f);

        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = list.get(i);
            StatusType t = e.type();
            int y = -(i + 1) * 15;
            if (!preview && (bottomY + Math.round(y * scale)) < 4) break;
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

    private static void renderMinecraftCompact(GuiGraphics g, Font font, List<StatusInstance.WireEntry> list,
                                               int count, int areaW, float scale, boolean preview) {
        int baseX = preview ? Math.max(6, areaW - Math.round(126 * scale)) : 8;
        g.pose().pushPose();
        g.pose().translate(baseX, preview ? 4 : 8, 0);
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
}
