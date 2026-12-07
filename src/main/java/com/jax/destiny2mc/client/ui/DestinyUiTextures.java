package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Shared studio geometry, emblem, and tooltip primitives for SubclassSelectorScreen,
 * WeaponExamineScreen, VanguardVendorPage, GunsmithScreen, AbilityGlyph, and CreativePerkForgeScreen.
 */
@OnlyIn(Dist.CLIENT)
public final class DestinyUiTextures {
    public static final int BG_DEEP = 0xFF131E27;
    public static final int BG_BOTTOM = 0xFF0E171E;
    public static final int FOOTER_BLACK = 0xFF000000;
    public static final int DIVIDER = 0x58FFFFFF;
    public static final int RULE_SOFT = 0x26FFFFFF;
    public static final int TEXT_BRIGHT = 0xFFF5F5F5;
    public static final int TEXT_SUB = 0xFFB8C4CE;
    public static final int TEXT_MUTED = 0xFF8C9AA6;

    public static final int D1_PERK_BLUE = 0xFF4684B8;
    public static final int D1_UPGRADE_GREEN = 0xFF68B868;
    public static final int D1_STAT_LOSS = 0xFFD9534F;
    public static final int D1_EXOTIC_GOLD = 0xFFCEAE33;
    public static final int D1_LEGENDARY_PURPLE = 0xFF6E4387;
    public static final int D1_RARE_BLUE = 0xFF5076A3;
    public static final int D1_UNCOMMON_GREEN = 0xFF366F42;
    public static final int D1_COMMON_CREAM = 0xFFC3BCB4;
    public static final int TOOLTIP_HEADER = 0xF60D1013;
    public static final int TOOLTIP_BODY = 0xF416191D;

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    private DestinyUiTextures() {}

    public static ResourceLocation tex(String relativeGuiPath) {
        return CACHE.computeIfAbsent(relativeGuiPath,
                p -> ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/" + p));
    }

    private static String perkDir() {
        HudConfig.ensureLoaded();
        return HudConfig.pixelArtIcons ? "perks_pixel/" : "perks/";
    }

    public static String abilityDir() {
        HudConfig.ensureLoaded();
        return HudConfig.pixelArtIcons ? "abilities_pixel/" : "abilities_hd/";
    }

    public static ResourceLocation perkTexture(int perkId, ItemStack stack, int col, int row) {
        String dir = perkDir();
        if (col == 0 && row == 1) {
            return tex(dir + "exotic_awakening.png");
        }
        if (col == 0 && row == 0) {
            if (stack != null && !stack.isEmpty() && WeaponTierClassifier.isTrueExoticWeapon(stack)) {
                return tex(dir + "frame_exotic.png");
            }
            if (stack != null && stack.getItem() instanceof DestinyGunItem dg && dg.spec.frameLabel != null) {
                String fl = dg.spec.frameLabel.toLowerCase(Locale.ROOT);
                if (fl.contains("precision")) return tex(dir + "frame_precision.png");
                if (fl.contains("aggressive")) return tex(dir + "frame_aggressive.png");
                if (fl.contains("lightweight")) return tex(dir + "frame_lightweight.png");
                if (fl.contains("rapid")) return tex(dir + "frame_rapid_fire.png");
                if (fl.contains("high-impact") || fl.contains("high impact")) return tex(dir + "frame_high_impact.png");
            }
            return tex(dir + "frame_adaptive.png");
        }
        if ((perkId >= 101 && perkId <= 112)
                || (perkId >= 201 && perkId <= 214)
                || (perkId >= 301 && perkId <= 326)
                || (perkId >= 401 && perkId <= 430)
                || (perkId >= 500 && perkId <= 507)
                || (perkId >= 600 && perkId <= 608)
                || (perkId >= 701 && perkId <= 706)
                || (perkId >= 711 && perkId <= 716)
                || (perkId >= 801 && perkId <= 810)
                || (perkId >= 901 && perkId <= 912)) {
            return tex(dir + "perk_" + perkId + ".png");
        }
        return col > 0 && row == 1 ? tex(dir + "perk_600.png") : tex(dir + "perk_601.png");
    }

    public static ResourceLocation abilityTexture(String abilityId) {
        String safe = (abilityId == null || abilityId.isBlank()) ? "unbound" : abilityId.toLowerCase(Locale.ROOT);
        return tex(abilityDir() + safe + ".png");
    }

    public static ResourceLocation subclassEmblem(String element) {
        if (element == null) return tex("destiny/subclass_kinetic.png");
        return switch (element.toLowerCase(Locale.ROOT)) {
            case "solar" -> tex("destiny/subclass_solar.png");
            case "arc" -> tex("destiny/subclass_arc.png");
            case "void" -> tex("destiny/subclass_void.png");
            case "stasis" -> tex("destiny/subclass_stasis.png");
            case "strand" -> tex("destiny/subclass_strand.png");
            case "prismatic" -> tex("destiny/subclass_prismatic.png");
            default -> tex("destiny/subclass_kinetic.png");
        };
    }

    public static ResourceLocation subclassSuperEmblem(String element) {
        if (element == null) return tex("destiny/emblem_tricorn.png");
        return switch (element.toLowerCase(Locale.ROOT)) {
            case "solar" -> tex("destiny/subclass_super_solar.png");
            case "arc" -> tex("destiny/subclass_super_arc.png");
            case "void" -> tex("destiny/subclass_super_void.png");
            case "stasis" -> tex("destiny/subclass_super_stasis.png");
            case "strand" -> tex("destiny/subclass_super_strand.png");
            case "prismatic" -> tex("destiny/subclass_prismatic.png");
            default -> tex("destiny/emblem_tricorn.png");
        };
    }

    public static ResourceLocation elementEmblemByCode(int elemCode) {
        return switch (elemCode) {
            case 1 -> tex("destiny/subclass_solar.png");
            case 2 -> tex("destiny/subclass_arc.png");
            case 3 -> tex("destiny/subclass_void.png");
            case 4 -> tex("destiny/subclass_stasis.png");
            case 5 -> tex("destiny/subclass_strand.png");
            default -> tex("destiny/subclass_kinetic.png");
        };
    }

    public static void drawTinted(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, int argb) {
        if (w <= 0 || h <= 0 || (argb >>> 24) == 0) return;
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float gr = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(r, gr, b, a);
        g.blit(texture, x, y, 0f, 0f, w, h, w, h);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void drawPerkIcon(GuiGraphics g, int perkId, ItemStack stack, int col, int row,
                                    int cx, int cy, int size, int argb) {
        ResourceLocation rl = perkTexture(perkId, stack, col, row);
        drawTinted(g, rl, cx - size / 2, cy - size / 2, size, size, argb);
    }

    public static void drawIconStylePill(GuiGraphics g, Font font, int x, int y, int w, int h, boolean hovered) {
        HudConfig.ensureLoaded();
        boolean pixel = HudConfig.pixelArtIcons;
        int accent = pixel ? D1_UPGRADE_GREEN : D1_PERK_BLUE;
        int bg = hovered ? ((0x64 << 24) | (accent & 0x00FFFFFF)) : 0x3014202B;
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + 2, y + h, accent);
        drawSharpOutline(g, x, y, w, h, hovered ? TEXT_BRIGHT : 0x55FFFFFF);
        String lbl = pixel ? "ICONS: 16x PIXEL" : "ICONS: 64x HD";
        g.pose().pushPose();
        g.pose().translate(x + (w - font.width(lbl) * 0.72f) / 2f, y + (h - 6) / 2f, 0);
        g.pose().scale(0.72f, 0.72f, 1.0f);
        g.drawString(font, lbl, 0, 0, hovered ? TEXT_BRIGHT : (pixel ? D1_UPGRADE_GREEN : TEXT_SUB), false);
        g.pose().popPose();
    }

    public static void drawStudioCanvas800x450(GuiGraphics g, int ringCenterX, int ringCenterY, int glowRgb) {
        g.fillGradient(0, 0, 800, 450, BG_DEEP, BG_BOTTOM);
        int baseGlow = (0x12 << 24) | (glowRgb & 0x00FFFFFF);
        for (int i = 6; i >= 1; i--) {
            int rx = i * 68;
            int ry = i * 44;
            g.fill(ringCenterX - rx, ringCenterY - ry, ringCenterX + rx, ringCenterY + ry, baseGlow);
        }

        drawCircleRing(g, ringCenterX, ringCenterY, 158, 0x18FFFFFF, 96);
        drawCircleRing(g, ringCenterX, ringCenterY, 122, 0x22FFFFFF, 80);
        drawCircleRing(g, ringCenterX, ringCenterY, 82, 0x16FFFFFF, 56);
        for (int a = 0; a < 360; a += 6) {
            if ((a % 90) < 24) continue;
            double rad = Math.toRadians(a);
            int x1 = ringCenterX + (int) Math.round(Math.cos(rad) * 163);
            int y1 = ringCenterY + (int) Math.round(Math.sin(rad) * 163);
            int x2 = ringCenterX + (int) Math.round(Math.cos(rad) * 169);
            int y2 = ringCenterY + (int) Math.round(Math.sin(rad) * 169);
            g.fill(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2) + 1, Math.max(y1, y2) + 1, 0x1EFFFFFF);
        }
    }

    public static void drawD1Tooltip(GuiGraphics g, Font font, String title, String statusLine, int statusColor,
                                     String body, int anchorX, int anchorY, int anchorRadius) {
        int boxW = 236;
        List<FormattedCharSequence> descLines = font.split(Component.literal(body == null ? "" : body), boxW - 16);
        int headerH = 26;
        int bodyH = 10 + Math.max(1, descLines.size()) * 11 + 8;
        int totalH = headerH + bodyH;

        int tx = Mth.clamp(anchorX - 18, 20, 800 - boxW - 16);
        int ty = anchorY + anchorRadius + 8;
        if (ty + totalH > 420) {
            ty = Math.max(28, anchorY - anchorRadius - totalH - 8);
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        g.fill(tx + 2, ty + 2, tx + boxW + 2, ty + totalH + 2, 0x88000000);
        g.fill(tx, ty, tx + boxW, ty + headerH, TOOLTIP_HEADER);
        g.fill(tx, ty + headerH, tx + boxW, ty + totalH, TOOLTIP_BODY);
        g.fill(tx, ty, tx + boxW, ty + 1, 0xCCFFFFFF);
        g.fill(tx, ty + headerH, tx + boxW, ty + headerH + 1, 0x33FFFFFF);
        drawSharpOutline(g, tx, ty, boxW, totalH, 0x664A525D);

        g.drawString(font, title, tx + 8, ty + 6, TEXT_BRIGHT, false);
        g.pose().pushPose();
        g.pose().translate(tx + 8, ty + 17, 0);
        g.pose().scale(0.72f, 0.72f, 1.0f);
        g.drawString(font, statusLine, 0, 0, statusColor, false);
        g.pose().popPose();

        int ly = ty + headerH + 7;
        for (FormattedCharSequence line : descLines) {
            g.drawString(font, line, tx + 8, ly, 0xFFD8DEE4, false);
            ly += 11;
        }
        g.pose().popPose();
    }

    public static void drawSharpOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void drawFilledCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        int r2 = r * r;
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(Math.max(0, r2 - dy * dy));
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    public static void drawCircleRing(GuiGraphics g, int cx, int cy, int r, int color, int steps) {
        for (int i = 0; i < steps; i++) {
            double a = (Math.PI * 2.0 * i) / steps;
            int px = cx + (int) Math.round(Math.cos(a) * r);
            int py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    public static void drawProgressArc(GuiGraphics g, int cx, int cy, int r, float fraction, int color) {
        int steps = Math.round(40 * Mth.clamp(fraction, 0f, 1f));
        for (int i = 0; i < steps; i++) {
            double a = -Math.PI / 2.0 + (Math.PI * 2.0 * i) / 40.0;
            int px = cx + (int) Math.round(Math.cos(a) * r);
            int py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px, py, px + 2, py + 2, color);
        }
    }

    public static void drawFilledDiamond(GuiGraphics g, int cx, int cy, int r, int fill, int border) {
        for (int dy = -r; dy <= r; dy++) {
            int span = r - Math.abs(dy);
            g.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, fill);
        }
        if ((border >>> 24) != 0) {
            for (int d = 0; d <= r; d++) {
                g.fill(cx - r + d, cy - d, cx - r + d + 1, cy - d + 1, border);
                g.fill(cx + r - d, cy - d, cx + r - d + 1, cy - d + 1, border);
                g.fill(cx - r + d, cy + d, cx - r + d + 1, cy + d + 1, border);
                g.fill(cx + r - d, cy + d, cx + r - d + 1, cy + d + 1, border);
            }
        }
    }
}
