package com.jax.destiny2mc.status.client;

import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import com.jax.destiny2mc.status.StatusInstance;
import com.jax.destiny2mc.status.StatusType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Renders the Active Statuses, Buffs & Debuffs panel on the right side of the Minecraft
 * InventoryScreen and CreativeModeInventoryScreen using native Minecraft container chrome,
 * live stack badges, countdown timers, and rich hover tooltips.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class StatusInventoryOverlay {
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int ROW_H = 22;

    private StatusInventoryOverlay() {}

    @SubscribeEvent
    public static void afterScreenRender(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return;
        AbstractContainerScreen<?> container = (AbstractContainerScreen<?>) screen;

        List<StatusInstance.WireEntry> entries = StatusClientCache.playerStatuses();
        float overguard = StatusClientCache.overguard();
        if (entries.isEmpty() && overguard <= 0.05f) return;

        int rightEdge = container.getGuiLeft() + container.getXSize() + 4;
        int availW = screen.width - rightEdge - 4;
        if (availW < 30) return;

        boolean compact = availW < 108;
        int panelW = compact ? 28 : Math.min(126, availW);
        int topY = container.getGuiTop();
        int maxRows = Math.max(1, Math.min(7, (screen.height - topY - 8) / (ROW_H + 2)));
        int count = Math.min(entries.size(), maxRows);

        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int mx = event.getMouseX();
        int my = event.getMouseY();

        StatusInstance.WireEntry hovered = null;

        for (int i = 0; i < count; i++) {
            StatusInstance.WireEntry e = entries.get(i);
            StatusType t = e.type();
            int y = topY + i * (ROW_H + 2);

            drawStoneCard(g, rightEdge, y, panelW, ROW_H, t.isBeneficial() ? 0xFF3E8E53 : 0xFFB83A3A);
            g.blitSprite(SLOT, rightEdge + 3, y + 3, 16, 16);
            DestinyUiTextures.drawTinted(g, StatusHudRenderer.iconFor(t), rightEdge + 4, y + 4, 14, 14, 0xFFFFFFFF);

            if (compact) {
                if (e.stacks() > 1) {
                    String s = Integer.toString(e.stacks());
                    g.drawString(font, s, rightEdge + 22 - font.width(s), y + 11, 0xFFFFFFFF, true);
                }
            } else {
                String title = t.displayName() + (e.stacks() > 1 ? (" x" + e.stacks()) : "");
                String clipped = font.plainSubstrByWidth(title, panelW - 25);
                g.drawString(font, clipped, rightEdge + 22, y + 3, 0xFF2B2B2B, false);

                String tm = StatusHudRenderer.formatTimer(e.remainingTicks(), false);
                String kindTag = switch (t.kind()) {
                    case BUFF -> "Buff";
                    case WEAPON_BUFF -> "Perk";
                    case ELEMENTAL_PROC -> "Proc";
                    case DEBUFF -> "Debuff";
                };
                g.drawString(font, kindTag + " · " + tm, rightEdge + 22, y + 12, 0xFF484848, false);
            }

            if (mx >= rightEdge && mx < rightEdge + panelW && my >= y && my < y + ROW_H) {
                hovered = e;
            }
        }

        if (hovered != null) {
            StatusType t = hovered.type();
            List<Component> lines = new ArrayList<>();
            ChatFormatting headFmt = t.isBeneficial() ? ChatFormatting.GOLD : ChatFormatting.RED;
            String stackNote = hovered.stacks() > 1 ? (" (Stacks: " + hovered.stacks() + "/" + t.maxStacks() + ")") : "";
            lines.add(Component.literal(t.displayName() + stackNote).withStyle(headFmt, ChatFormatting.BOLD));
            lines.add(Component.literal(t.series().name() + " " + t.kind().name().replace('_', ' ')
                    + "  •  " + StatusHudRenderer.formatTimer(hovered.remainingTicks(), false) + " remaining")
                    .withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal(t.summary()).withStyle(ChatFormatting.GRAY));
            g.renderTooltip(font, lines, Optional.empty(), mx, my);
        }
    }

    private static void drawStoneCard(GuiGraphics g, int x, int y, int w, int h, int accentArgb) {
        g.fill(x, y, x + w, y + h, 0xFF373737);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 2, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 1, y + 2, x + 3, y + h - 2, accentArgb);
    }
}
