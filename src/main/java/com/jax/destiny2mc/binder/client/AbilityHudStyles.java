package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import com.jax.destiny2mc.client.ui.TranscendenceHudOverlay;
import com.jax.destiny2mc.subclass.SubclassDefinition;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the dedicated horizontal Super Bar ([Z]), optional Prismatic Dual Transcendence Bar ([B]),
 * and 3 Ability Cooldown Tiles ([X] Grenade, [C] Melee, [V] Class) in strictly 2 themes:
 * 0 = Destiny 2, 1 = Minecraft.
 */
public final class AbilityHudStyles {
    public record CooldownTile(
            String iconId,
            String element,
            String keyLabel,
            int remainingTicks,
            int maxTicks,
            float holdChargeRatio
    ) {
        public float chargeRatio() {
            if (remainingTicks <= 0) return 1.0f;
            return Math.clamp(1.0f - (remainingTicks / (float) Math.max(1, maxTicks)), 0.0f, 1.0f);
        }

        public boolean ready() {
            return remainingTicks <= 0;
        }
    }

    private static final int WHITE = 0xFFF7F7EF;
    private static final int MUTED = 0xFFA0A9AD;
    private static final int SUPER_GOLD = 0xFFF5DC56;
    private static final ResourceLocation HOTBAR = ResourceLocation.withDefaultNamespace("hud/hotbar");

    private static final int DESTINY_WIDTH = 134;
    private static final int MINECRAFT_WIDTH = 128;

    private AbilityHudStyles() {}

    public static int width(int style) {
        return style == 1 ? MINECRAFT_WIDTH : DESTINY_WIDTH;
    }

    public static int height(int style, boolean synthesisActive) {
        int base = style == 1 ? 47 : 49; // 15px Super row + 32..34px 3-tile row
        return synthesisActive ? (base + TranscendenceHudOverlay.BAR_HEIGHT + 1) : base;
    }

    public static void drawCluster(GuiGraphics g, int style, int x, int y,
                                   PlayerSubclassData data, String superIconId, String superKey,
                                   List<CooldownTile> tiles) {
        Font font = Minecraft.getInstance().font;
        int w = width(style);
        SubclassDefinition def = data.activeDefinition();
        boolean synthesis = TranscendenceHudOverlay.isVisible(data);

        // 1. Horizontal Super Bar ([Z])
        drawSuperBar(g, font, style, x, y, w, data, def, superIconId, superKey);
        int cursorY = y + 16;

        // 2. Optional Prismatic Dual Light / Darkness Transcendence Bar ([B])
        if (synthesis) {
            TranscendenceHudOverlay.draw(g, font, data, x, cursorY, w, style);
            cursorY += TranscendenceHudOverlay.BAR_HEIGHT + 1;
        }

        // 3. Three Cooldown Tiles ([X] Grenade, [C] Melee, [V] Class)
        if (style == 1) {
            drawMinecraftTiles(g, font, x, cursorY, tiles);
        } else {
            drawDestinyTiles(g, font, x, cursorY, def.accentArgb(), data.isTranscendent(), tiles);
        }
    }

    private static void drawSuperBar(GuiGraphics g, Font font, int style, int x, int y, int w,
                                     PlayerSubclassData data, SubclassDefinition def,
                                     String superIconId, String superKey) {
        boolean midSuper = data.isMidSuper();
        boolean full = !midSuper && data.superEnergy() >= 1000;
        boolean pulse = full && ((System.currentTimeMillis() / 260L) % 2L == 0L);
        float frac = midSuper
                ? Math.clamp(data.superActiveTicks() / (float) Math.max(1, data.superMaxTicks()), 0f, 1f)
                : Math.clamp(data.superEnergy() / 1000.0f, 0.0f, 1.0f);

        int diamondR = 7;
        int diamondCx = x + 8;
        int diamondCy = y + 7;
        int barX = x + 18;
        int barY = y + 3;
        int barW = w - 18;
        int barH = 8;

        int fillCol = (full || midSuper) ? SUPER_GOLD : def.accentArgb();
        int diamondBg = (full || midSuper) ? (pulse ? 0xFFFFEA75 : 0xFFE5B82E) : 0xDD18222C;
        int diamondRim = (full || midSuper) ? 0xFFFFFFFF : def.accentArgb();

        DestinyUiTextures.drawFilledDiamond(g, diamondCx, diamondCy, diamondR, diamondBg, diamondRim);
        AbilityGlyph.draw(g, superIconId, diamondCx - 5, diamondCy - 5, 10, (full || midSuper) ? 0xFF1A1405 : WHITE);

        if (style == 1) {
            g.fill(barX, barY, barX + barW, barY + barH, 0xFF111111);
            g.fill(barX + 1, barY + 1, barX + barW - 1, barY + barH - 1, 0xFF2D2D2D);
            int lit = Math.round((barW - 2) * frac);
            if (lit > 0) {
                g.fill(barX + 1, barY + 1, barX + 1 + lit, barY + barH - 1, fillCol);
                g.fill(barX + 1, barY + 1, barX + 1 + lit, barY + 2, 0x55FFFFFF);
            }
        } else {
            g.fill(barX, barY, barX + barW, barY + barH, 0xCC121820);
            DestinyUiTextures.drawSharpOutline(g, barX, barY, barW, barH, (full || midSuper) ? SUPER_GOLD : 0x55FFFFFF);
            int lit = Math.round((barW - 2) * frac);
            if (lit > 0) {
                g.fill(barX + 1, barY + 1, barX + 1 + lit, barY + barH - 1, fillCol);
            }
            // Authentic Destiny 2 quarter-bar tick dividers
            for (int q = 1; q <= 3; q++) {
                int qx = barX + (barW * q) / 4;
                g.fill(qx, barY + 1, qx + 1, barY + barH - 1, 0x660B0F14);
            }
        }

        String tag = "[" + compactKey(superKey) + "] " + (midSuper ? "ACTIVE" : (full ? "SUPER READY" : (data.superEnergy() / 10) + "%"));
        g.pose().pushPose();
        g.pose().translate(barX + 3, barY + 1.5f, 0);
        g.pose().scale(0.66f, 0.66f, 1.0f);
        g.drawString(font, tag, 0, 0, (full || midSuper) ? (style == 1 ? 0xFFFFF8C4 : 0xFF1A1405) : WHITE, !(full || midSuper));
        g.pose().popPose();
    }

    private static void drawDestinyTiles(GuiGraphics g, Font font, int x, int y,
                                         int subclassAccent, boolean transcendent, List<CooldownTile> tiles) {
        int tileSize = 24;
        int step = 28;
        for (int i = 0; i < Math.min(3, tiles.size()); i++) {
            CooldownTile tile = tiles.get(i);
            int tx = x + i * step;
            boolean ready = tile.ready();
            boolean transOverride = transcendent && (i == 0 || i == 1);
            int rim = ready ? (transOverride ? 0xFFE582B2 : 0xE8DDE6EC) : 0x788A9198;

            g.fill(tx, y, tx + tileSize, y + tileSize, rim);
            g.fill(tx + 1, y + 1, tx + tileSize - 1, y + tileSize - 1, tileBg(tile.element(), transOverride));

            int chargePx = Math.round(22 * tile.chargeRatio());
            if (chargePx < 22) {
                g.fill(tx + 1, y + 1, tx + 23, y + 23 - chargePx, 0xD41B1F27);
            }
            AbilityGlyph.draw(g, tile.iconId(), tx + 4, y + 3, 16, ready ? WHITE : 0xAAADB8C2);

            int barPx = Math.round(20 * tile.chargeRatio());
            int barCol = transOverride ? 0xFFE582B2 : BinderGraphics.color(tile.element());
            if (barPx > 0) {
                g.fill(tx + 2, y + 21, tx + 2 + barPx, y + 22, barCol);
            }
            if (tile.holdChargeRatio() > 0.01f) {
                int holdPx = Math.round(22 * tile.holdChargeRatio());
                g.fill(tx + 1, y + 1, tx + 1 + holdPx, y + 3, SUPER_GOLD);
            }

            drawTimer(g, font, tile.remainingTicks(), tx + 22, y + 13);
            drawKeyLabel(g, font, tile.keyLabel(), tx + 12, y + 25, 24, ready ? WHITE : MUTED);
        }
    }

    private static void drawMinecraftTiles(GuiGraphics g, Font font, int x, int y, List<CooldownTile> tiles) {
        // 3-slot vanilla hotbar slice (62x22)
        g.blitSprite(HOTBAR, 182, 22, 0, 0, x, y, 21, 22);
        g.blitSprite(HOTBAR, 182, 22, 21, 0, x + 21, y, 20, 22);
        g.blitSprite(HOTBAR, 182, 22, 161, 0, x + 41, y, 21, 22);

        for (int i = 0; i < Math.min(3, tiles.size()); i++) {
            CooldownTile tile = tiles.get(i);
            int tx = x + 1 + i * 20;
            int tint = tile.ready() ? BinderGraphics.color(tile.element()) : 0x99A0A9AD;
            AbilityGlyph.draw(g, tile.iconId(), tx + 2, y + 3, 16, tint);
            int covered = 16 - Math.round(16 * tile.chargeRatio());
            if (covered > 0) {
                g.fill(tx + 2, y + 19 - covered, tx + 18, y + 19, 0x8A333840);
            }
            if (tile.holdChargeRatio() > 0.01f) {
                int holdPx = Math.round(16 * tile.holdChargeRatio());
                g.fill(tx + 2, y + 2, tx + 2 + holdPx, y + 3, SUPER_GOLD);
            }
            drawTimer(g, font, tile.remainingTicks(), tx + 19, y + 11);
            drawKeyLabel(g, font, tile.keyLabel(), tx + 10, y + 23, 19, tile.ready() ? WHITE : MUTED);
        }
    }

    private static int tileBg(String element, boolean transOverride) {
        if (transOverride) return 0xE68F4A74;
        return switch (element == null ? "" : element) {
            case "arc" -> 0xE33B7694;
            case "solar" -> 0xE3B45C2B;
            case "void" -> 0xE3754C94;
            case "stasis" -> 0xE33B5594;
            case "strand" -> 0xE32E7A4B;
            default -> 0xE384567E;
        };
    }

    private static String compactKey(String key) {
        if (key == null || key.isBlank()) return "-";
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "left shift" -> "LSh";
            case "right shift" -> "RSh";
            case "left control", "left ctrl" -> "LCtl";
            case "right control", "right ctrl" -> "RCtl";
            case "left alt" -> "LAlt";
            case "right alt" -> "RAlt";
            case "left button" -> "M1";
            case "right button" -> "M2";
            case "middle button" -> "M3";
            case "not bound" -> "-";
            default -> key.startsWith("Button ") ? "M" + key.substring(7)
                    : key.startsWith("Mouse Button ") ? "M" + key.substring(13) : key;
        };
    }

    private static void drawKeyLabel(GuiGraphics g, Font font, String rawKey, int cx, int y, int width, int color) {
        String key = compactKey(rawKey);
        float scale = Math.clamp(width / (float) Math.max(1, font.width(key)), 0.72f, 0.92f);
        String display = BinderGraphics.clip(font, key, (int) (width / scale));
        var pose = g.pose();
        pose.pushPose();
        pose.translate(cx, y, 0);
        pose.scale(scale, scale, 1);
        g.drawString(font, display, -font.width(display) / 2, 0, color, true);
        pose.popPose();
    }

    private static void drawTimer(GuiGraphics g, Font font, int remainingTicks, int right, int y) {
        if (remainingTicks <= 0) return;
        String readout = Long.toString((remainingTicks + 19L) / 20L);
        int x = right - font.width(readout);
        int outline = 0xFF14181D;
        g.drawString(font, readout, x - 1, y, outline, false);
        g.drawString(font, readout, x + 1, y, outline, false);
        g.drawString(font, readout, x, y - 1, outline, false);
        g.drawString(font, readout, x, y + 1, outline, false);
        g.drawString(font, readout, x, y, WHITE, false);
    }
}
