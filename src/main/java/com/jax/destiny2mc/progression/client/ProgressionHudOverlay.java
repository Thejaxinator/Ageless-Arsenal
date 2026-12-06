package com.jax.destiny2mc.progression.client;

import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Minimalist combat alert overlay:
 * Weapon leveling, XP bars, perk columns, and wallet telemetry now live inside the
 * D1-styled Weapon Examination Screen ([I] / Inventory [EXAMINE] button) and Armory Foundry.
 * On-screen HUD remains clean except for an active Bore Jam prompt or active 2x Telemetry timer.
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

        GuiGraphics g = event.getGuiGraphics();
        Font font = mc.font;
        int sw = g.guiWidth();
        int sh = g.guiHeight();

        ItemStack held = player.getMainHandItem();
        if (GearProgressionEngine.isProgressableWeapon(held) && ProgressionComponents.isJammed(held)) {
            String alert = "BORE JAMMED — DOUBLE-TAP [R] TO RACK";
            int w = font.width(alert) + 12;
            int x = (sw - w) / 2;
            int y = sh - 58;
            g.fill(x, y, x + w, y + 13, 0xCC16191D);
            g.fill(x, y, x + w, y + 1, 0xFFFF3B30);
            g.drawString(font, alert, x + 6, y + 3, 0xFFFF5544, false);
        }

        int telTicks = PlayerWallet.clientTelemetryTicks();
        if (telTicks > 0) {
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
