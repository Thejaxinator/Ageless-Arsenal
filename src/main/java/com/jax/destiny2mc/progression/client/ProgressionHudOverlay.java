package com.jax.destiny2mc.progression.client;

import com.jax.destiny2mc.progression.PlayerWallet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Top-right HUD indicator for active Mote of Light 2.0x Field Telemetry timer.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class ProgressionHudOverlay {
    private ProgressionHudOverlay() {}

    @SubscribeEvent
    public static void onRenderHud(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator() || mc.screen != null) return;

        int telTicks = PlayerWallet.clientTelemetryTicks();
        if (telTicks > 0) {
            GuiGraphics g = event.getGuiGraphics();
            Font font = mc.font;
            int sw = g.guiWidth();
            int totalSec = telTicks / 20;
            String buff = String.format("FIELD TELEMETRY 2.0x  %d:%02d", totalSec / 60, totalSec % 60);
            int bw = font.width(buff) + 10;
            int bx = sw - bw - 6;
            int by = 6;
            g.fill(bx, by, bx + bw, by + 12, 0xAA0D1013);
            g.fill(bx, by, bx + 2, by + 12, 0xFF4684B8);
            g.drawString(font, buff, bx + 5, by + 2, 0xFF9AD8FF, false);
        }
    }
}
