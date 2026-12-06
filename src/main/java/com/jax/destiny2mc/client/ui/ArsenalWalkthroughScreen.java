package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.binder.client.AbilityGlyph;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.HudSettingsScreen;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Interactive Animated Progression & Mechanics Walkthrough UI (`destiny2mc:arsenal_codex`):
 * Modeled directly on the D1/D2 Split-Menu UI (left vertical navigation rail with emerald-accented
 * active pill + bottom live telemetry box, paired with dual side-by-side animated studio sub-stages
 * on the right) and driven by smooth 60fps real-time `Util.getMillis()` animations!
 */
@OnlyIn(Dist.CLIENT)
public final class ArsenalWalkthroughScreen extends Screen {
    private static final String[] CHAPTER_BUTTONS = {
            "1. Tier & Engram Ladder",
            "2. D1 Node Weapon Leveling",
            "3. Foundry & Column Reroll",
            "4. Subclass & Set A-D Swap",
            "5. Bounties & Bore Care",
            "6. Faction Biomes & Loot"
    };

    private final Screen parent;
    private int chapter = 1; // Opens on D1 Node Leveling or Tier 0; let's default to Chapter 0 for full walkthrough!
    private long transitionStartMs = 0L;
    private boolean paused = false;
    private long pauseFreezeMs = 0L;
    private long accumulatedPauseMs = 0L;
    private int manualRerollCol = -1; // -1 = auto-cycle in Chapter 3 demo; 0..5 = user-clicked column!

    public ArsenalWalkthroughScreen(Screen parent) {
        super(Component.literal("Vanguard Progression Codex"));
        this.parent = parent;
        this.chapter = 0;
        this.transitionStartMs = Util.getMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private double animTimeSec() {
        long now = paused ? pauseFreezeMs : Util.getMillis();
        return (now - accumulatedPauseMs) / 1000.0;
    }

    private void togglePause() {
        long now = Util.getMillis();
        if (!paused) {
            paused = true;
            pauseFreezeMs = now;
        } else {
            paused = false;
            accumulatedPauseMs += (now - pauseFreezeMs);
        }
    }

    private void selectChapter(int idx) {
        int next = Mth.clamp(idx, 0, CHAPTER_BUTTONS.length - 1);
        if (next != chapter) {
            chapter = next;
            transitionStartMs = Util.getMillis();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        float factor = Math.min(width / 800.0f, height / 450.0f);
        float ox = (width - 800.0f * factor) / 2.0f;
        float oy = (height - 450.0f * factor) / 2.0f;
        double vx = (mx - ox) / factor;
        double vy = (my - oy) / factor;
        double tSec = animTimeSec();

        g.fillGradient(0, 0, width, height, 0xFF0D1319, 0xFF090E13);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(factor, factor, 1.0f);

        // Top Title Banner (y=0..34)
        g.fill(0, 0, 800, 34, 0xFF0A0F14);
        g.fill(0, 33, 800, 34, D1_UPGRADE_GREEN);
        drawTinted(g, tex("destiny/emblem_tricorn.png"), 16, 7, 18, 18, 0xFFF5F5F5);
        g.drawString(font, "VANGUARD PROGRESSION & MECHANICS CODEX", 40, 8, TEXT_BRIGHT, false);
        drawScaledText(g, "Interactive Animated Field Walkthrough  •  Click Chapters [1-6]  •  [Space] Pause/Play  •  [V] HD/16x Icons",
                40, 21, 0.72f, TEXT_SUB);

        // Header Right Pills: [SPACE: LIVE / PAUSED] + [ICONS: OFFICIAL HD <-> PIXEL 16x]
        drawAnimPill(g, 526, 7, 118, 19, vx >= 526 && vx < 644 && vy >= 7 && vy < 26);
        drawIconStylePill(g, font, 650, 7, 134, 19, vx >= 650 && vx < 784 && vy >= 7 && vy < 26);

        // =========================================================================
        // LEFT NAVIGATION RAIL (x=14..230, y=42..420) — Modeled on Picture 08!
        // =========================================================================
        drawAnimatedSubStageBg(g, 14, 42, 216, 378, 122, 220, 0x2C4659, tSec * 0.5);
        drawSharpOutline(g, 14, 42, 216, 378, 0x42FFFFFF);

        g.fill(22, 50, 222, 76, 0xDD0C1218);
        drawSharpOutline(g, 22, 50, 200, 26, 0x40FFFFFF);
        drawScaledText(g, "WALKTHROUGH CHAPTERS", 30, 55, 0.80f, TEXT_BRIGHT);
        drawScaledText(g, "Select topic or press [1]-[6]", 30, 66, 0.66f, TEXT_MUTED);

        for (int i = 0; i < CHAPTER_BUTTONS.length; i++) {
            int by = 82 + i * 28;
            boolean active = (chapter == i);
            boolean over = vx >= 22 && vx < 222 && vy >= by && vy < by + 24;
            int pulseAlpha = active ? (0x58 + (int) Math.round(18 * Math.sin(tSec * 3.5))) : (over ? 0x36 : 0xCC);
            int fill = active ? ((pulseAlpha << 24) | (D1_UPGRADE_GREEN & 0x00FFFFFF))
                    : (over ? 0x364684B8 : 0xCC182430);
            g.fill(22, by, 222, by + 24, fill);
            if (active) {
                g.fill(22, by, 25, by + 24, D1_UPGRADE_GREEN);
            }
            drawSharpOutline(g, 22, by, 200, 24, active ? 0xFFFFFFFF : (over ? 0x99FFFFFF : 0x40FFFFFF));
            drawScaledText(g, CHAPTER_BUTTONS[i], 31, by + 8, 0.78f, active ? 0xFFFFFFFF : TEXT_SUB);
        }

        // Bottom-Left Live Guardian Telemetry & Quick-Launch Box (y=254..412)
        g.fill(22, 254, 222, 412, 0xE60F161E);
        drawSharpOutline(g, 22, 254, 200, 158, 0x38FFFFFF);
        drawScaledText(g, "LIVE GUARDIAN TELEMETRY", 30, 262, 0.76f, D1_UPGRADE_GREEN);
        Player player = minecraft != null ? minecraft.player : null;
        int glim = player != null ? PlayerWallet.glimmer(player) : 0;
        int mc = player != null ? PlayerWallet.modComponents(player) : 0;
        int shards = player != null ? PlayerWallet.legendaryShards(player) : 0;
        int cores = player != null ? PlayerWallet.enhancementCores(player) : 0;
        int career = BinderClientState.snapshot().careerLevel();
        drawScaledText(g, "• Glimmer: " + glim + "   • Mod Comp: " + mc, 30, 276, 0.70f, 0xFFD7E1EB);
        drawScaledText(g, "• Shards: " + shards + "    • Cores: " + cores, 30, 289, 0.70f, 0xFFD7E1EB);
        drawScaledText(g, "• Paracausal Level: " + career, 30, 302, 0.70f, D1_EXOTIC_GOLD);
        drawScaledText(g, "• Icon Mode: " + HudConfig.getIconArtStyleName(), 30, 315, 0.70f,
                HudConfig.pixelArtIcons ? D1_UPGRADE_GREEN : 0xFF84C2F5);
        drawScaledText(g, "Quick-Launch Tools:", 30, 332, 0.68f, TEXT_MUTED);

        drawMiniActionBtn(g, 30, 344, 184, 24, "OPEN WEAPON EXAMINE [I]", D1_PERK_BLUE,
                vx >= 30 && vx < 214 && vy >= 344 && vy < 368);
        drawMiniActionBtn(g, 30, 374, 184, 24, "OPEN HUD & ICON SETTINGS [O]", D1_UPGRADE_GREEN,
                vx >= 30 && vx < 214 && vy >= 374 && vy < 398);

        // =========================================================================
        // RIGHT DUAL-COLUMN INTERACTIVE ANIMATED STAGE (x=238..786, y=42..420)
        // =========================================================================
        g.fill(238, 42, 786, 420, 0xFF101820);
        drawSharpOutline(g, 238, 42, 548, 378, 0x42FFFFFF);

        float transProg = Mth.clamp((Util.getMillis() - transitionStartMs) / 210.0f, 0.0f, 1.0f);
        float ease = 1.0f - (1.0f - transProg) * (1.0f - transProg) * (1.0f - transProg);
        float slideX = (1.0f - ease) * 14.0f;

        g.pose().pushPose();
        g.pose().translate(slideX, 0, 0);
        switch (chapter) {
            case 0 -> renderChapter0ProgressionAndEngrams(g, tSec);
            case 1 -> renderChapter1D1NodeLeveling(g, tSec);
            case 2 -> renderChapter2FoundryAndColumnReroll(g, tSec, vx, vy);
            case 3 -> renderChapter3SubclassAndPresets(g, tSec);
            case 4 -> renderChapter4BountiesAndMaintenance(g, tSec);
            default -> renderChapter5BiomesAndLoot(g, tSec);
        }
        g.pose().popPose();

        // Solid #000000 D1 Footer Bar (y=426..450)
        g.fill(0, 426, 800, 450, FOOTER_BLACK);
        drawScaledText(g, "VANGUARD CODEX  //  CRAFT: 1 BOOK + 1 COPPER INGOT", 16, 435, 0.74f, D1_EXOTIC_GOLD);
        String ftr = "[1-6 / Scroll] Chapters   [Space] Pause Anim   [V] HD/16x Icons   [Esc] Close";
        drawScaledText(g, ftr, 786 - Math.round(font.width(ftr) * 0.74f), 435, 0.74f, TEXT_BRIGHT);

        g.pose().popPose();
    }

    // =========================================================================
    // CHAPTER 0: TIER LADDER, ENGRAM SYNTHESIS & CRYPTARCH SURVIVAL RITUAL
    // =========================================================================
    private void renderChapter0ProgressionAndEngrams(GuiGraphics g, double tSec) {
        int lx = 246, rx = 516, sy = 50, sw = 262, sh = 362;
        drawSubStageShell(g, lx, sy, sw, sh, "ARSENAL TIER & ENGRAM LADDER", "NO NETHERITE", 0xFF74C2FF, 0x2C4A66, tSec);
        drawSubStageShell(g, rx, sy, sw, sh, "CRYPTARCH SURVIVAL RITUAL", "100% KNOCKOUT", D1_EXOTIC_GOLD, 0x58461E, tSec);

        // Left Stage: Animated 5-Tier Conveyor with Traveling Golden Pulse!
        String[][] tiers = {
                {"COMMON & STARTER", "Direct craft (Khvostov 7G-02, MK1). 1-2 perks/col.", "khvostov_7g_02"},
                {"UNCOMMON FIELD", "Direct craft starter frames. Fast XP, 1-2 perks/col.", "wire_rifle"},
                {"RARE ENGRAMS", "No raw-ore craft! Synthesize at Foundry (1-2 perks/col).", "rare_engram"},
                {"LEGENDARY & SIVA", "Focus 8 Factions or SIVA Clusters (2-4 perks/col!).", "legendary_engram"},
                {"EXOTIC PINNACLE", "60s Cryptarch Survival Ritual -> 2-4 perks/col + Awaken.", "exotic_engram"}
        };
        int[] cols = {D1_COMMON_CREAM, D1_UNCOMMON_GREEN, D1_RARE_BLUE, D1_LEGENDARY_PURPLE, D1_EXOTIC_GOLD};

        double pulsePos = (tSec * 0.65) % 5.0;
        int spineX = lx + 26;
        g.fill(spineX, sy + 52, spineX + 2, sy + 292, 0x35FFFFFF);
        int pulseY = sy + 52 + (int) Math.round((pulsePos / 5.0) * 240.0);
        drawFilledCircle(g, spineX + 1, pulseY, 5, D1_EXOTIC_GOLD);

        for (int i = 0; i < tiers.length; i++) {
            int ry = sy + 44 + i * 56;
            boolean lit = Math.abs(pulsePos - (i + 0.35)) < 0.65;
            int c = cols[i];
            g.fill(lx + 12, ry, lx + sw - 12, ry + 48, lit ? ((0x48 << 24) | (c & 0x00FFFFFF)) : 0xAA131E28);
            g.fill(lx + 12, ry, lx + 15, ry + 48, c);
            drawSharpOutline(g, lx + 12, ry, sw - 24, 48, lit ? 0xFFFFFFFF : ((0xAA << 24) | (c & 0x00FFFFFF)));

            int bob = (int) Math.round(Math.sin(tSec * 3.0 + i) * 1.5);
            renderModItem(g, tiers[i][2], lx + 20, ry + 15 + bob);
            drawScaledText(g, tiers[i][0], lx + 42, ry + 9, 0.78f, lit ? 0xFFFFFFFF : c);
            drawWrapped(g, tiers[i][1], lx + 42, ry + 22, sw - 58, 0.66f, 0xFFD4E0EC);
        }
        drawScaledText(g, "Rule: Past Uncommon, ALL weapons forge via Engrams & Salvage!", lx + 14, sy + 334, 0.67f, D1_UPGRADE_GREEN);

        // Right Stage: Live Animated 60s Cryptarch Survival Ritual Ring + Currency Loop
        int rcx = rx + sw / 2;
        int rcy = sy + 132;
        float ritualProg = (float) ((tSec * 0.18) % 1.0);
        boolean stabilized = ritualProg > 0.82f;

        drawCircleRing(g, rcx, rcy, 48, 0x33FFFFFF, 64);
        drawCircleRing(g, rcx, rcy, 38, stabilized ? D1_EXOTIC_GOLD : D1_PERK_BLUE, 52);
        drawProgressArc(g, rcx, rcy, 48, stabilized ? 1.0f : (ritualProg / 0.82f),
                stabilized ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);

        // Orbiting telemetry sparks around Exotic Engram
        for (int s = 0; s < 3; s++) {
            double ang = tSec * 2.4 + s * (Math.PI * 2 / 3);
            int sxp = rcx + (int) Math.round(Math.cos(ang) * 43);
            int syp = rcy + (int) Math.round(Math.sin(ang) * 43);
            drawFilledCircle(g, sxp, syp, 3, stabilized ? D1_EXOTIC_GOLD : 0xFF74C2FF);
        }
        int ebob = (int) Math.round(Math.sin(tSec * 3.2) * 3.0);
        g.pose().pushPose();
        g.pose().translate(rcx - 16, rcy - 16 + ebob, 0);
        g.pose().scale(2.0f, 2.0f, 1.0f);
        renderModItem(g, "exotic_engram", 0, 0);
        g.pose().popPose();

        String rState = stabilized
                ? "STABILIZED! DECODE FOR UNOWNED EXOTIC"
                : String.format("RITUAL STABILIZING... %ds / 60s", Math.round((ritualProg / 0.82f) * 60));
        drawCenteredScaled(g, rState, rcx, sy + 194, 0.74f, stabilized ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);

        g.fill(rx + 14, sy + 214, rx + sw - 14, sy + 348, 0xCC101820);
        drawSharpOutline(g, rx + 14, sy + 214, sw - 28, 134, 0x38FFFFFF);
        drawScaledText(g, "ECONOMY & TELEMETRY LOOP", rx + 22, sy + 222, 0.75f, D1_EXOTIC_GOLD);
        String[] econ = {
                "• Combat & Bounties grant Wallet Glimmer, Mod Comp & Shards.",
                "• Dismantle mastered Rares for Foundry Calibration Data.",
                "• Dismantle leveled guns -> Telemetry Core (transfers 50% XP",
                "  to any matching-archetype firearm!).",
                "• Right-click Mote of Light -> 15:00 of 2.0x Combat Weapon XP!"
        };
        for (int i = 0; i < econ.length; i++) {
            drawScaledText(g, econ[i], rx + 22, sy + 238 + i * 20, 0.66f, 0xFFD5E0EA);
        }
    }

    // =========================================================================
    // CHAPTER 1: AUTHENTIC D1 NODE-BY-NODE WEAPON LEVELING (1-2 vs 2-4 PERKS/COL)
    // =========================================================================
    private void renderChapter1D1NodeLeveling(GuiGraphics g, double tSec) {
        int lx = 246, rx = 516, sy = 50, sw = 262, sh = 362;
        drawSubStageShell(g, lx, sy, sw, sh, "LOWER TIERS: 1-2 PERKS / COL", "FAST XP / NODE", D1_UNCOMMON_GREEN, 0x244C36, tSec);
        drawSubStageShell(g, rx, sy, sw, sh, "LEGENDARY+: 2-4 PERKS / COL", "LONGER XP / NODE", D1_LEGENDARY_PURPLE, 0x482C62, tSec);

        // Left Demo: Uncommon gun with [2, 1, 2, 1, 1, 2] = 9 total nodes (unlocks fast!)
        int[][] lowCols = {
                {103, 107},
                {204},
                {301, 311},
                {402},
                {502},
                {602, 606}
        };
        drawAnimatedD1TreeSim(g, lx, sy, sw, lowCols, tSec * 1.45, 95, "UNCOMMON PULSE  •  9 TOTAL NODES",
                "• Common, Uncommon & Rare guns roll 1-2 perks per column.",
                "• Gun has ONLY 9 levels (1 per perk node — NOT '30 levels'!).",
                "• Unlocks fast (~80-180 XP/node) for snappy early progression.");

        // Right Demo: Legendary gun with [3, 4, 3, 4, 2, 3] = 19 total nodes (slower, deeper!)
        int[][] highCols = {
                {104, 107, 101},
                {211, 206, 212, 214},
                {308, 310, 319},
                {417, 421, 408, 420},
                {501, 506},
                {607, 601, 605}
        };
        drawAnimatedD1TreeSim(g, rx, sy, sw, highCols, tSec * 0.78, 520, "LEGENDARY SCOUT  •  19 TOTAL NODES",
                "• Legendary, SIVA & Exotic guns roll 2-4 perks per column!",
                "• Higher-tier firearms take more XP per node (~300-980 XP).",
                "• Watch order: Row 0->1->2->3 down Col 1, then Col 2, like D1!");
    }

    private void drawAnimatedD1TreeSim(GuiGraphics g, int sx, int sy, int sw, int[][] cols,
                                       double simClock, int xpPerNode, String gunHdr,
                                       String b1, String b2, String b3) {
        int totalNodes = 0;
        int maxDepth = 1;
        for (int[] c : cols) {
            totalNodes += c.length;
            if (c.length > maxDepth) maxDepth = c.length;
        }
        double cycle = simClock % (totalNodes + 1.8);
        int unlockedCount = Math.min(totalNodes, (int) Math.floor(cycle));
        float curArc = unlockedCount >= totalNodes ? 1.0f : (float) (cycle - unlockedCount);

        // Weapon mini-banner + Node progress bar
        g.fill(sx + 12, sy + 42, sx + sw - 12, sy + 76, 0xCC101822);
        drawSharpOutline(g, sx + 12, sy + 42, sw - 24, 34, 0x40FFFFFF);
        drawScaledText(g, gunHdr, sx + 18, sy + 47, 0.73f, TEXT_BRIGHT);
        String nodeReadout = unlockedCount >= totalNodes
                ? ("NODES " + totalNodes + "/" + totalNodes + " [MASTERED ★]")
                : ("UNLOCKING NODE " + (unlockedCount + 1) + " / " + totalNodes
                + "  (" + Math.round(curArc * xpPerNode) + "/" + xpPerNode + " XP)");
        drawScaledText(g, nodeReadout, sx + 18, sy + 58, 0.66f,
                unlockedCount >= totalNodes ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);
        g.fill(sx + 18, sy + 69, sx + sw - 18, sy + 73, RULE_SOFT);
        int fillW = Math.round((sw - 36) * ((unlockedCount + (unlockedCount < totalNodes ? curArc : 0f)) / totalNodes));
        g.fill(sx + 18, sy + 69, sx + 18 + Mth.clamp(fillW, 0, sw - 36), sy + 73,
                unlockedCount >= totalNodes ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);

        // Animated 6-Column D1 Perk Grid!
        String[] shortNames = {"BRL", "MAG", "TRT1", "TRT2", "MW", "MOD"};
        int rad = maxDepth >= 4 ? 13 : 15;
        int icSz = maxDepth >= 4 ? 15 : 18;
        int r0Y = sy + (maxDepth >= 4 ? 108 : 118);
        int rStep = maxDepth >= 4 ? 34 : 46;

        int seq = 0;
        for (int c = 0; c < cols.length; c++) {
            int cx = sx + 28 + c * 41;
            drawCenteredScaled(g, shortNames[c], cx, sy + 84, 0.64f, TEXT_SUB);
            int depth = cols[c].length;
            for (int r = 0; r < depth - 1; r++) {
                int yA = r0Y + r * rStep + rad;
                int yB = r0Y + (r + 1) * rStep - rad;
                g.fill(cx, yA, cx + 1, yB, (unlockedCount > seq + r + 1) ? 0x66FFFFFF : 0x24FFFFFF);
            }
            for (int r = 0; r < depth; r++) {
                int cy = r0Y + r * rStep;
                int pid = cols[c][r];
                boolean isUnl = unlockedCount > seq;
                boolean isUnlockingNow = (unlockedCount == seq) && (unlockedCount < totalNodes);
                boolean isActive = isUnl && (r == 0);

                if (isActive) {
                    drawCircleRing(g, cx, cy, rad + 2, 0xBBFFFFFF, 28);
                    drawFilledCircle(g, cx, cy, rad, D1_PERK_BLUE);
                    drawPerkIcon(g, pid, ItemStack.EMPTY, c + 1, r, cx, cy, icSz, 0xFFFFFFFF);
                } else if (isUnl) {
                    drawFilledCircle(g, cx, cy, rad, 0xCC192936);
                    drawCircleRing(g, cx, cy, rad, D1_UPGRADE_GREEN, 28);
                    drawCircleRing(g, cx, cy, rad + 1, D1_UPGRADE_GREEN, 28);
                    drawPerkIcon(g, pid, ItemStack.EMPTY, c + 1, r, cx, cy, icSz, 0xFFFFFFFF);
                } else {
                    drawFilledCircle(g, cx, cy, rad, 0x9910161D);
                    drawCircleRing(g, cx, cy, rad, isUnlockingNow ? 0x99FFFFFF : 0x35FFFFFF, 24);
                    if (isUnlockingNow) {
                        drawProgressArc(g, cx, cy, rad + 1, curArc, D1_UPGRADE_GREEN);
                    }
                    drawPerkIcon(g, pid, ItemStack.EMPTY, c + 1, r, cx, cy, icSz,
                            isUnlockingNow ? 0xDDFFFFFF : 0x559EB0C0);
                }
                seq++;
            }
        }

        // Summary Card at Bottom
        g.fill(sx + 12, sy + 246, sx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, sx + 12, sy + 246, sw - 24, 104, 0x38FFFFFF);
        drawScaledText(g, "HOW D1 NODE UNLOCKING WORKS", sx + 18, sy + 254, 0.72f, D1_UPGRADE_GREEN);
        drawWrapped(g, b1, sx + 18, sy + 269, sw - 36, 0.65f, 0xFFD8E2EC);
        drawWrapped(g, b2, sx + 18, sy + 294, sw - 36, 0.65f, 0xFFD8E2EC);
        drawWrapped(g, b3, sx + 18, sy + 319, sw - 36, 0.65f, D1_EXOTIC_GOLD);
    }

    // =========================================================================
    // CHAPTER 2: ARMORY FOUNDRY & SINGLE-COLUMN REROLL (INTERACTIVE!)
    // =========================================================================
    private void renderChapter2FoundryAndColumnReroll(GuiGraphics g, double tSec, double vx, double vy) {
        int lx = 246, rx = 516, sy = 50, sw = 262, sh = 362;
        drawSubStageShell(g, lx, sy, sw, sh, "SINGLE-COLUMN PERK REROLL", "CLICK ANY COL!", D1_PERK_BLUE, 0x264866, tSec);
        drawSubStageShell(g, rx, sy, sw, sh, "★ PINNING & POLARIZATION", "KEEP 2-4 COLS", D1_EXOTIC_GOLD, 0x52421C, tSec);

        // Left Stage: Interactive / Auto-Animated Vertical Column Reroll Spotlight!
        int[] rerollCycleCols = {1, 2, 3, 4, 5}; // Col 0 is ★ Pinned!
        int targetCol = manualRerollCol >= 0 ? manualRerollCol : rerollCycleCols[((int) (tSec / 2.8)) % rerollCycleCols.length];
        double localPhase = (tSec % 2.8) / 2.8;
        int rollGeneration = (int) Math.floor(tSec / 2.8);
        boolean flash = localPhase > 0.78 && targetCol != 0;

        String[] colNames = {"★BRL", "MAG", "TRT1", "TRT2", "MW", "MOD"};
        int[][] basePerks = {
                {104, 107, 101},
                {206, 211, 212},
                {308, 310, 301},
                {417, 408, 420},
                {501, 506, 502},
                {607, 603, 605}
        };
        int[][] altPerks = {
                {104, 107, 101},
                {214, 203, 209},
                {309, 313, 320},
                {421, 415, 410},
                {507, 503, 505},
                {601, 604, 608}
        };

        drawScaledText(g, "TARGET VERTICAL COLUMN: [" + WeaponPerkRegistry.getSlotTitle(targetCol) + "]"
                + (targetCol == 0 ? " (★ PINNED!)" : ""), lx + 14, sy + 44, 0.70f,
                targetCol == 0 ? D1_EXOTIC_GOLD : 0xFF84D0FF);

        for (int c = 0; c < 6; c++) {
            int colX = lx + 13 + c * 40;
            int colY = sy + 60;
            boolean isTarget = (c == targetCol);
            boolean pinned = (c == 0);
            boolean over = vx >= colX && vx < colX + 36 && vy >= colY && vy < colY + 168;

            if (isTarget) {
                int bandFill = pinned ? 0x40CEAE33 : (flash ? 0x8884D0FF : 0x444684B8);
                g.fill(colX, colY, colX + 36, colY + 168, bandFill);
                drawSharpOutline(g, colX, colY, 36, 168, pinned ? D1_EXOTIC_GOLD : 0xFFFFFFFF);
            } else {
                g.fill(colX, colY, colX + 36, colY + 168, over ? 0x26FFFFFF : 0x88101820);
                drawSharpOutline(g, colX, colY, 36, 168, pinned ? 0x99CEAE33 : 0x28FFFFFF);
            }

            drawCenteredScaled(g, colNames[c], colX + 18, colY + 6, 0.62f,
                    pinned ? D1_EXOTIC_GOLD : (isTarget ? 0xFFFFFFFF : TEXT_SUB));

            boolean useAlt = (!pinned && isTarget && (rollGeneration % 2 == 1));
            int[] pList = useAlt ? altPerks[c] : basePerks[c];
            for (int r = 0; r < 3; r++) {
                int cy = colY + 36 + r * 44;
                int fillC = pinned ? 0xCC584818 : (isTarget ? D1_PERK_BLUE : 0xCC182632);
                int ringC = pinned ? D1_EXOTIC_GOLD : (isTarget ? 0xFFFFFFFF : D1_UPGRADE_GREEN);
                drawFilledCircle(g, colX + 18, cy, 14, fillC);
                drawCircleRing(g, colX + 18, cy, 14, ringC, 24);
                drawPerkIcon(g, pList[r], ItemStack.EMPTY, c + 1, r, colX + 18, cy, 16, 0xFFFFFFFF);
            }
            drawCenteredScaled(g, pinned ? "LOCKED" : (isTarget ? "REROLLS!" : "KEPT"),
                    colX + 18, colY + 154, 0.56f, pinned ? D1_EXOTIC_GOLD : (isTarget ? 0xFFFFE074 : D1_UPGRADE_GREEN));
        }

        g.fill(lx + 12, sy + 236, lx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, lx + 12, sy + 236, sw - 24, 114, 0x38FFFFFF);
        drawScaledText(g, "COLUMN REROLL RULES (MOD & COLUMN REROLL)", lx + 18, sy + 244, 0.70f, 0xFF84D0FF);
        String[] rules = {
                "• Select any 1 vertical column (Barrel..Mod) or press [R].",
                "• Rerolls ONLY that column (1-2 lower / 2-4 Legendary+ perks);",
                "  the other 5 columns stay 100% untouched!",
                "• Cost: 250G (Com/Unc), 450G+Calib (Rare), 750G+2LS+Calib (Leg)."
        };
        for (int i = 0; i < rules.length; i++) {
            drawScaledText(g, rules[i], lx + 18, sy + 260 + i * 20, 0.64f, 0xFFD8E2EC);
        }

        // Right Stage: Polarization ★x1 -> ★x3 & Item Lock
        int polStage = 1 + (((int) (tSec / 2.2)) % 3);
        int pinnedAllowed = polStage == 1 ? 2 : (polStage == 2 ? 3 : 4);
        int pcx = rx + sw / 2;
        drawCenteredScaled(g, "POLARIZATION STAGE:  " + "★".repeat(polStage) + "  (" + polStage + " / 3)",
                pcx, sy + 50, 0.85f, D1_EXOTIC_GOLD);
        drawCenteredScaled(g, "Retains " + pinnedAllowed + " Pinned Columns Unlocked at 0 XP!",
                pcx, sy + 66, 0.70f, D1_UPGRADE_GREEN);

        for (int i = 0; i < 4; i++) {
            int bx = rx + 20 + i * 58;
            int by = sy + 88;
            boolean kept = i < pinnedAllowed;
            g.fill(bx, by, bx + 50, by + 54, kept ? 0x55CEAE33 : 0xAA141E28);
            drawSharpOutline(g, bx, by, 50, 54, kept ? D1_EXOTIC_GOLD : 0x38FFFFFF);
            drawPerkIcon(g, basePerks[i][0], ItemStack.EMPTY, i + 1, 0, bx + 25, by + 22, 20, 0xFFFFFFFF);
            drawCenteredScaled(g, kept ? "★ PINNED" : "FRESH", bx + 25, by + 42, 0.60f,
                    kept ? D1_EXOTIC_GOLD : TEXT_SUB);
        }
        if (polStage == 3) {
            g.fill(rx + 20, sy + 150, rx + sw - 20, sy + 172, 0x55CEAE33);
            drawSharpOutline(g, rx + 20, sy + 150, sw - 40, 22, D1_EXOTIC_GOLD);
            drawCenteredScaled(g, "★x3 BONUS: +10% GILDED RANGE / STABILITY / HANDLING!", pcx, sy + 157, 0.66f, 0xFFFFFFFF);
        } else {
            g.fill(rx + 20, sy + 150, rx + sw - 20, sy + 172, 0x6616222E);
            drawCenteredScaled(g, "Reach ★x3 Polarization to unlock Gilded Masterwork +10%!", pcx, sy + 157, 0.64f, TEXT_SUB);
        }

        g.fill(rx + 12, sy + 184, rx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, rx + 12, sy + 184, sw - 24, 166, 0x38FFFFFF);
        drawScaledText(g, "PINNING, POLARIZATION & EXOTIC AWAKENING", rx + 18, sy + 192, 0.70f, D1_EXOTIC_GOLD);
        String[] pLines = {
                "• [F] or Right-Click pins a favorite column (★).",
                "• Unlock ALL perk nodes on a Rare/Legendary gun, then press [P]",
                "  at the Foundry (1 Polarization Core + 12 Salvage + 2,500G).",
                "• Resets XP to 0 while keeping 2->3->4 ★ Pinned columns active",
                "  immediately and rolling fresh perks on unpinned columns!",
                "• On Exotics, unlocking the Final Node enables [K] Signature",
                "  Awakening & Catalyst Masterwork (multikill Orbs/Void Traces).",
                "• [L] Item Lock blocks accidental Column Reroll & Dismantling."
        };
        for (int i = 0; i < pLines.length; i++) {
            drawScaledText(g, pLines[i], rx + 18, sy + 209 + i * 17, 0.63f, 0xFFD8E2EC);
        }
    }

    // =========================================================================
    // CHAPTER 3: 126 SUBCLASS ABILITIES, TIERS I-V & SET A-D SWAP
    // =========================================================================
    private void renderChapter3SubclassAndPresets(GuiGraphics g, double tSec) {
        int lx = 246, rx = 516, sy = 50, sw = 262, sh = 362;
        String[] elems = {"solar", "arc", "void", "stasis", "strand", "prismatic"};
        int[] elemCols = {0xFFF2721B, 0xFF5CC2F2, 0xFFB184E5, 0xFF4D88FF, 0xFF35E076, 0xFFE582B2};
        int eIdx = ((int) (tSec / 2.4)) % elems.length;
        int eCol = elemCols[eIdx];

        drawSubStageShell(g, lx, sy, sw, sh, "126 ABILITIES & TIERS I-V", elems[eIdx].toUpperCase(), eCol, eCol & 0x00FFFFFF, tSec);
        drawSubStageShell(g, rx, sy, sw, sh, "RANK I-III & SET A-D SWAP", "[G] HOT-SWAP", D1_UPGRADE_GREEN, 0x244838, tSec);

        // Left Stage: Animated 45° Subclass Super Diamond + 3x2 Constellation!
        int dcx = lx + sw / 2;
        int dcy = sy + 88;
        int pulseR = 26 + (int) Math.round(Math.sin(tSec * 3.5) * 2.0);
        drawCircleRing(g, dcx, dcy, pulseR + 6, (0x88 << 24) | (eCol & 0x00FFFFFF), 40);
        drawFilledDiamond(g, dcx, dcy, 22, 0xDD141E28, 0xFFFFFFFF);
        drawTinted(g, subclassEmblem(elems[eIdx]), dcx - 13, dcy - 13, 26, 26, 0xFFFFFFFF);

        String[] sampleAbs = {
                "hellion_mortar", "luminous_moth_cage", "twilight_arsenal",
                "bleak_watcher", "whirling_maelstrom", "rime_coat_aegis"
        };
        int[] abCols = {0xFFF2721B, 0xFF5CC2F2, 0xFFB184E5, 0xFF4D88FF, 0xFF35E076, 0xFF4D88FF};
        g.fill(lx + 56, sy + 154, lx + 206, sy + 155, 0x28FFFFFF);
        g.fill(lx + 56, sy + 206, lx + 206, sy + 207, 0x28FFFFFF);
        for (int i = 0; i < 6; i++) {
            int nx = lx + 56 + (i % 3) * 75;
            int ny = sy + 154 + (i / 3) * 52;
            boolean hi = (i == (eIdx % 6));
            if (hi) drawCircleRing(g, nx, ny, 20, 0xFFFFFFFF, 32);
            drawFilledCircle(g, nx, ny, 17, abCols[i]);
            drawCircleRing(g, nx, ny, 17, 0xFFFFFFFF, 28);
            AbilityGlyph.draw(g, sampleAbs[i], nx - 10, ny - 10, 20, 0xFFFFFFFF);
        }

        g.fill(lx + 12, sy + 240, lx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, lx + 12, sy + 240, sw - 24, 110, 0x38FFFFFF);
        drawScaledText(g, "PARACAUSAL LEVEL -> ABILITY TIERS", lx + 18, sy + 248, 0.70f, eCol);
        String[] tLines = {
                "• Tier I (Lvl 1)  • Tier II (Lvl 8)  • Tier III (Lvl 16)",
                "• Tier IV (Lvl 26) • Tier V Supers & Ultimates (Lvl 36)",
                "• Includes 86 Destiny powers (Souls, Final Shape Supers,",
                "  Minor Exotics) + 40 Void-Bound Tenno powers!"
        };
        for (int i = 0; i < tLines.length; i++) {
            drawScaledText(g, tLines[i], lx + 18, sy + 265 + i * 19, 0.64f, 0xFFD8E2EC);
        }

        // Right Stage: Live Rank I -> II -> III Stat Delta Sweep + Set A-D Carousel!
        int simRank = 1 + (((int) (tSec / 2.0)) % 3);
        drawScaledText(g, "UPGRADE PREVIEW:  RANK " + ("I".repeat(simRank)) + " / III", rx + 16, sy + 48, 0.78f,
                simRank == 3 ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);
        int cdBase = 48, cdTarget = 48 + (simRank - 1) * 22;
        int potBase = 52, potTarget = 52 + (simRank - 1) * 20;
        drawSimDeltaBar(g, rx + 16, sy + 68, sw - 32, "Cooldown Rate", cdBase, cdTarget,
                simRank == 1 ? "Base CD" : (simRank == 2 ? "-12% CD" : "-24% CD ★"));
        drawSimDeltaBar(g, rx + 16, sy + 96, sw - 32, "Light Potency", potBase, potTarget,
                simRank == 1 ? "+0% Dmg" : (simRank == 2 ? "+18% Dmg" : "+35% Dmg ★"));

        // Animated Set A..D Switcher
        int activeSet = ((int) (tSec / 1.8)) % 4;
        drawScaledText(g, "ON-THE-FLY LOADOUT SETS  (PRESS [G] IN COMBAT!)", rx + 16, sy + 138, 0.70f, TEXT_BRIGHT);
        for (int p = 0; p < 4; p++) {
            int px0 = rx + 16 + p * 59;
            boolean sel = (p == activeSet);
            int col = sel ? D1_EXOTIC_GOLD : D1_PERK_BLUE;
            g.fill(px0, sy + 154, px0 + 53, sy + 182, sel ? 0x66CEAE33 : 0x331A2C3B);
            g.fill(px0, sy + 154, px0 + 3, sy + 182, col);
            drawSharpOutline(g, px0, sy + 154, 53, 28, sel ? 0xFFFFFFFF : 0x55FFFFFF);
            drawCenteredScaled(g, "SET " + (char) ('A' + p), px0 + 27, sy + 165, 0.74f, 0xFFFFFFFF);
        }

        g.fill(rx + 12, sy + 196, rx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, rx + 12, sy + 196, sw - 24, 154, 0x38FFFFFF);
        drawScaledText(g, "LOADOUT SETS & COOLDOWN INTEGRITY", rx + 18, sy + 204, 0.70f, D1_UPGRADE_GREEN);
        String[] sLines = {
                "• Save 4 complete (4 Active [Z/X/C/V] + 2 Passive) builds",
                "  inside the Energy Binder or Tenno Binder.",
                "• Press [G] mid-fight (or click [A][B][C][D] in your",
                "  Inventory Drawer) to swap loadouts instantaneously!",
                "• Cooldowns track strictly per Ability ID — swapping sets",
                "  never exploits or resets active ability timers.",
                "• Press [V] anytime to switch between Official HD (64x64)",
                "  and PixelForge 16x16 Pixel Art icons!"
        };
        for (int i = 0; i < sLines.length; i++) {
            drawScaledText(g, sLines[i], rx + 18, sy + 220 + i * 15, 0.63f, 0xFFD8E2EC);
        }
    }

    // =========================================================================
    // CHAPTER 4: VANGUARD BOUNTIES, RESET CLOCK & BORE MAINTENANCE
    // =========================================================================
    private void renderChapter4BountiesAndMaintenance(GuiGraphics g, double tSec) {
        int lx = 246, rx = 516, sy = 50, sw = 262, sh = 362;
        drawSubStageShell(g, lx, sy, sw, sh, "OVERWORLD BOUNTY CLOCK", "20m / 2h 20m", D1_EXOTIC_GOLD, 0x4E3E1C, tSec);
        drawSubStageShell(g, rx, sy, sw, sh, "BORE CARE & JAM RACKING", "OFF-HUD CLEAN", D1_UPGRADE_GREEN, 0x224636, tSec);

        // Left Stage: Animated Overworld Sun/Moon Day Dial!
        int ccx = lx + sw / 2;
        int ccy = sy + 104;
        float dayFrac = (float) ((tSec * 0.22) % 1.0);
        int simDay = 1 + (((int) (tSec * 0.22)) % 7);
        drawCircleRing(g, ccx, ccy, 42, 0x40FFFFFF, 56);
        drawProgressArc(g, ccx, ccy, 42, dayFrac, D1_EXOTIC_GOLD);
        double sunAng = -Math.PI / 2 + dayFrac * Math.PI * 2;
        int sunX = ccx + (int) Math.round(Math.cos(sunAng) * 42);
        int sunY = ccy + (int) Math.round(Math.sin(sunAng) * 42);
        drawFilledCircle(g, sunX, sunY, 5, dayFrac < 0.55f ? 0xFFFFDF6B : 0xFF8AB4FF);
        drawTinted(g, tex("destiny/emblem_vanguard.png"), ccx - 14, ccy - 18, 28, 28, D1_EXOTIC_GOLD);
        drawCenteredScaled(g, "MC DAY " + simDay + " / 7", ccx, ccy + 14, 0.72f, TEXT_BRIGHT);

        g.fill(lx + 12, sy + 164, lx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, lx + 12, sy + 164, sw - 24, 186, 0x38FFFFFF);
        drawScaledText(g, "EXACT REFRESH TIMING & QUARTERMASTER", lx + 18, sy + 172, 0.70f, D1_EXOTIC_GOLD);
        String[] bLines = {
                "• Uses Overworld Day Clock (overworld.getDayTime() / 24000):",
                "  paused & offline worlds never miss a rotation!",
                "• 4 Daily Bounties: Refresh every 1 MC Day (24,000 ticks =",
                "  20m 00s, or immediately at dawn after sleeping in a bed).",
                "• ROTATE [250G]: Re-deals 4 fresh Dailies on demand.",
                "• 2 Weekly Pinnacles: Refresh every 7 MC Days (168,000",
                "  ticks = 2h 20m: Day 0, 7, 14, 21...).",
                "• In-progress bounties (max 6) NEVER wipe on rollover!",
                "• Quartermaster sells Calibration Data, Engrams & Forma."
        };
        for (int i = 0; i < bLines.length; i++) {
            drawScaledText(g, bLines[i], lx + 18, sy + 189 + i * 17, 0.63f, 0xFFD8E2EC);
        }

        // Right Stage: Animated Bore Cleanliness -> Jam -> Double-Tap [R] Rack -> Maintenance Kit!
        double mPhase = (tSec % 6.0) / 6.0; // 0..0.55 drains, 0.55..0.78 JAMMED, 0.78..1.0 RACKED & CLEANED!
        boolean jammed = mPhase >= 0.52 && mPhase < 0.76;
        boolean cleaned = mPhase >= 0.76;
        float cleanVal = cleaned ? Mth.lerp((float) ((mPhase - 0.76) / 0.24), 0.22f, 1.0f)
                : (jammed ? 0.14f : Mth.lerp((float) (mPhase / 0.52), 1.0f, 0.14f));
        int barCol = jammed ? D1_STAT_LOSS : (cleanVal >= 0.70f ? D1_UPGRADE_GREEN : D1_EXOTIC_GOLD);

        g.fill(rx + 16, sy + 52, rx + sw - 16, sy + 148, 0xCC101822);
        drawSharpOutline(g, rx + 16, sy + 52, sw - 32, 96, jammed ? D1_STAT_LOSS : 0x45FFFFFF);
        renderModItem(g, "maintenance_kit", rx + 26, sy + 62);
        String cleanTitle = jammed ? "⚠ BORE JAMMED! DOUBLE-TAP [R]!"
                : (cleaned ? "✓ RACKED & KIT SERVICED (" + Math.round(cleanVal * 100) + "%)"
                : ("FIRING WEAR: BORE CLEANLINESS " + Math.round(cleanVal * 100) + "%"));
        drawScaledText(g, cleanTitle, rx + 48, sy + 66, 0.70f, barCol);

        g.fill(rx + 26, sy + 92, rx + sw - 26, sy + 104, RULE_SOFT);
        g.fill(rx + 26, sy + 92, rx + 26 + Math.round((sw - 52) * cleanVal), sy + 104, barCol);
        drawCenteredScaled(g, jammed ? "[R] + [R]  RACK SLIDE TO CLEAR JAM" : "HUD STAYS 100% CLEAN UNLESS JAMMED!",
                rx + sw / 2, sy + 120, 0.68f, jammed ? 0xFFFFB0AC : TEXT_SUB);

        g.fill(rx + 12, sy + 164, rx + sw - 12, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, rx + 12, sy + 164, sw - 24, 186, 0x38FFFFFF);
        drawScaledText(g, "CLEAN HUD & FIELD MAINTENANCE", rx + 18, sy + 172, 0.70f, D1_UPGRADE_GREEN);
        String[] mLines = {
                "• Weapon XP, Rank/Node count & Wallet live inside [I]",
                "  Weapon Examine and workstations — zero HUD clutter!",
                "• Sustained firing slowly fouls Bore Cleanliness.",
                "• Below 25% cleanliness, shots risk triggering a Bore Jam.",
                "• Double-tap [R] Reload in combat to rack the slide clear!",
                "• Channel a Field Maintenance Kit (3.0s, 4 charges, 350G",
                "  at Quartermaster) to restore +50% Cleanliness.",
                "• Primary Ammo Bricks instantly top up Primary magazines."
        };
        for (int i = 0; i < mLines.length; i++) {
            drawScaledText(g, mLines[i], rx + 18, sy + 189 + i * 19, 0.63f, 0xFFD8E2EC);
        }
    }

    // =========================================================================
    // CHAPTER 5: 4 FACTION BIOMES, 12 32x32 BLOCKS & NORMALIZED DROPS
    // =========================================================================
    private void renderChapter5BiomesAndLoot(GuiGraphics g, double tSec) {
        int lx = 246, rx = 516, sy = 50, sw = 262, sh = 362;
        drawSubStageShell(g, lx, sy, sw, sh, "4 BIOMES & 12 32x32 BLOCKS", "WORLDGEN & NBT", 0xFF74C2FF, 0x28465E, tSec);
        drawSubStageShell(g, rx, sy, sw, sh, "NORMALIZED SALVAGE DROPS", "SILK vs SALVAGE", D1_EXOTIC_GOLD, 0x4E3E1C, tSec);

        String[][] factions = {
                {"FALLEN TIMBERLAND", "fallen_ketch_plating", "fallen_splice_grate", "fallen_ether_conduit", "ether_induction_coil"},
                {"HIVE CRAGS", "hive_chitin_stone", "hive_runed_basalt", "hive_soulfire_brazier", "runed_marrow"},
                {"RADIOLARIAN EXPANSE", "vex_machined_stone", "vex_brass_casing", "vex_optic_core", "conduit_lens"},
                {"CABAL BARRENS", "cabal_imperial_plating", "cabal_bastion_trim", "cabal_thermal_vent", "breech_seal"}
        };
        int[] fCols = {0xFF5CA8E6, 0xFF7AD66C, 0xFFE6C25C, 0xFFE06858};
        int hiFac = ((int) (tSec / 2.0)) % 4;

        for (int i = 0; i < 4; i++) {
            int fy = sy + 44 + i * 76;
            boolean hi = (i == hiFac);
            int fc = fCols[i];
            g.fill(lx + 12, fy, lx + sw - 12, fy + 68, hi ? ((0x40 << 24) | (fc & 0x00FFFFFF)) : 0xAA121C26);
            g.fill(lx + 12, fy, lx + 15, fy + 68, fc);
            drawSharpOutline(g, lx + 12, fy, sw - 24, 68, hi ? 0xFFFFFFFF : 0x38FFFFFF);
            drawScaledText(g, factions[i][0], lx + 22, fy + 7, 0.74f, fc);

            for (int b = 0; b < 3; b++) {
                int bx = lx + 24 + b * 44;
                int by = fy + 22;
                if (b == 2) {
                    int glowA = 0x45 + (int) Math.round(35 * (0.5 + 0.5 * Math.sin(tSec * 4.0 + i)));
                    drawFilledCircle(g, bx + 12, by + 12, 16, (glowA << 24) | (fc & 0x00FFFFFF));
                }
                g.fill(bx, by, bx + 24, by + 24, 0xCC0D141C);
                drawSharpOutline(g, bx, by, 24, 24, b == 2 ? fc : 0x55FFFFFF);
                renderModItem(g, factions[i][1 + b], bx + 4, by + 4);
            }
            drawScaledText(g, "-> Salvage:", lx + 162, fy + 26, 0.62f, TEXT_SUB);
            renderModItem(g, factions[i][4], lx + 216, fy + 22);
            drawScaledText(g, "Plating • Trim • Light Core", lx + 24, fy + 52, 0.60f, TEXT_MUTED);
        }

        // Right Stage: Normalized Drop Pipeline Diagram
        int pulse = (int) Math.round(Math.sin(tSec * 3.5) * 2.0);
        g.fill(rx + 14, sy + 46, rx + sw - 14, sy + 186, 0xCC101822);
        drawSharpOutline(g, rx + 14, sy + 46, sw - 28, 140, 0x40FFFFFF);
        drawScaledText(g, "MINING EMISSIVE FACTION LIGHT CORES", rx + 22, sy + 54, 0.73f, D1_EXOTIC_GOLD);

        renderModItem(g, factions[hiFac][3], rx + 28, sy + 82 + pulse);
        drawScaledText(g, "Standard Pickaxe:", rx + 58, sy + 78, 0.70f, D1_UPGRADE_GREEN);
        drawScaledText(g, "Drops 1-2x " + factions[hiFac][4].replace('_', ' '), rx + 58, sy + 90, 0.66f, 0xFFFFFFFF);
        renderModItem(g, factions[hiFac][4], rx + 216, sy + 80);

        drawScaledText(g, "Silk Touch Pickaxe:", rx + 58, sy + 116, 0.70f, 0xFF84C2F5);
        drawScaledText(g, "Drops intact Light 12-14 Core block!", rx + 58, sy + 128, 0.66f, 0xFFFFFFFF);

        drawScaledText(g, "Plating & Grates/Trim:", rx + 58, sy + 152, 0.70f, TEXT_SUB);
        drawScaledText(g, "100% self-drop + 4x craftable from salvage!", rx + 58, sy + 164, 0.65f, 0xFFD8E2EC);

        g.fill(rx + 14, sy + 198, rx + sw - 14, sy + 350, 0xCC0F161E);
        drawSharpOutline(g, rx + 14, sy + 198, sw - 28, 152, 0x38FFFFFF);
        drawScaledText(g, "STRUCTURES, CACHES & ARMOR SETS", rx + 22, sy + 206, 0.72f, 0xFF74C2FF);
        String[] wLines = {
                "• Applied across all 33 .nbt structures, 19 worldgen",
                "  features, and FactionSurfaceRules!",
                "• Normalized chest loot tables seed Faction Salvage,",
                "  Floor Engrams, Primary/Heavy Ammo & Calibration Data.",
                "• Salvage directly fuels 8-Faction Armory Focusing,",
                "  Single-Column Perk Rerolling & Armor Rank 0-20!",
                "• 12 Armor Sets (2pc & 3pc Raid bonuses) + 12 Exotic",
                "  Armor pieces complete your endgame Guardian build."
        };
        for (int i = 0; i < wLines.length; i++) {
            drawScaledText(g, wLines[i], rx + 22, sy + 223 + i * 15, 0.63f, 0xFFD8E2EC);
        }
    }

    // =========================================================================
    // SHARED STUDIO SHELL & ANIMATION PRIMITIVES
    // =========================================================================
    private void drawSubStageShell(GuiGraphics g, int x, int y, int w, int h,
                                   String title, String badge, int accentArgb, int glowRgb, double tSec) {
        drawAnimatedSubStageBg(g, x, y, w, h, x + w / 2, y + h / 2, glowRgb, tSec);
        g.fill(x, y, x + w, y + 34, 0xDD0A1016);
        g.fill(x, y + 33, x + w, y + 34, (0xAA << 24) | (accentArgb & 0x00FFFFFF));
        drawScaledText(g, title, x + 10, y + 12, 0.76f, accentArgb);

        int bw = Math.round(font.width(badge) * 0.64f) + 12;
        int bx = x + w - bw - 8;
        g.fill(bx, y + 8, bx + bw, y + 25, 0x381C2C3B);
        g.fill(bx, y + 8, bx + 2, y + 25, accentArgb);
        drawSharpOutline(g, bx, y + 8, bw, 17, 0x66FFFFFF);
        drawScaledText(g, badge, bx + 6, y + 13, 0.64f, TEXT_BRIGHT);
        drawSharpOutline(g, x, y, w, h, 0x45FFFFFF);
    }

    private void drawAnimatedSubStageBg(GuiGraphics g, int x, int y, int w, int h,
                                        int cx, int cy, int glowRgb, double tSec) {
        g.fillGradient(x, y, x + w, y + h, BG_DEEP, BG_BOTTOM);
        int pulseA = 0x10 + (int) Math.round(6 * (0.5 + 0.5 * Math.sin(tSec * 2.2)));
        int glowCol = (pulseA << 24) | (glowRgb & 0x00FFFFFF);
        for (int i = 4; i >= 1; i--) {
            int rx = Math.min(w / 2 - 4, i * 28);
            int ry = Math.min(h / 2 - 4, i * 28);
            g.fill(cx - rx, cy - ry, cx + rx, cy + ry, glowCol);
        }

        // Rotating SPECTRAL DUST dashed telemetry ticks!
        double rot = tSec * 14.0;
        int rOuter = Math.min(w, h) / 2 - 16;
        drawCircleRing(g, cx, cy, rOuter - 12, 0x16FFFFFF, 48);
        drawCircleRing(g, cx, cy, Math.max(24, rOuter - 38), 0x12FFFFFF, 36);
        for (int a = 0; a < 360; a += 15) {
            if ((a % 90) < 30) continue;
            double rad = Math.toRadians(a + rot);
            int px = cx + (int) Math.round(Math.cos(rad) * rOuter);
            int py = cy + (int) Math.round(Math.sin(rad) * rOuter);
            if (px > x + 2 && px < x + w - 3 && py > y + 36 && py < y + h - 3) {
                g.fill(px, py, px + 2, py + 2, 0x28FFFFFF);
            }
        }

        // Drifting Light Motes
        for (int m = 0; m < 6; m++) {
            double phase = (tSec * (0.18 + m * 0.03) + m * 0.19) % 1.0;
            int myp = y + h - 8 - (int) Math.round(phase * (h - 48));
            int mxp = x + 18 + ((m * 39 + (int) Math.round(Math.sin(tSec * 1.6 + m) * 8)) % Math.max(12, w - 36));
            int ma = (int) Math.round(70 * Math.sin(phase * Math.PI));
            if (ma > 6 && myp > y + 36) {
                g.fill(mxp, myp, mxp + 2, myp + 2, (ma << 24) | 0xDCEEFF);
            }
        }
    }

    private void drawSimDeltaBar(GuiGraphics g, int x, int y, int totalW, String label, int basePct, int nextPct, String tag) {
        drawScaledText(g, label, x, y, 0.68f, TEXT_SUB);
        drawScaledText(g, tag, x + totalW - Math.round(font.width(tag) * 0.68f), y, 0.68f, D1_UPGRADE_GREEN);
        g.fill(x, y + 10, x + totalW, y + 17, RULE_SOFT);
        int bPx = Math.round(totalW * (basePct / 100f));
        int nPx = Math.round(totalW * (nextPct / 100f));
        g.fill(x, y + 10, x + bPx, y + 17, TEXT_BRIGHT);
        if (nPx > bPx) {
            g.fill(x + bPx, y + 10, x + nPx, y + 17, D1_UPGRADE_GREEN);
        }
    }

    private void drawAnimPill(GuiGraphics g, int x, int y, int w, int h, boolean hovered) {
        int accent = paused ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN;
        g.fill(x, y, x + w, y + h, hovered ? 0x552A4256 : 0x3014202B);
        g.fill(x, y, x + 2, y + h, accent);
        drawSharpOutline(g, x, y, w, h, hovered ? TEXT_BRIGHT : 0x55FFFFFF);
        String lbl = paused ? "ANIM: PAUSED [SPC]" : "ANIM: LIVE 60FPS";
        drawCenteredScaled(g, lbl, x + w / 2, y + (h - 6) / 2, 0.68f, paused ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);
    }

    private void drawMiniActionBtn(GuiGraphics g, int x, int y, int w, int h, String label, int accent, boolean over) {
        g.fill(x, y, x + w, y + h, over ? ((0x68 << 24) | (accent & 0x00FFFFFF)) : 0x28182634);
        g.fill(x, y, x + 3, y + h, accent);
        drawSharpOutline(g, x, y, w, h, over ? 0xFFFFFFFF : 0x58FFFFFF);
        drawCenteredScaled(g, label, x + w / 2, y + 8, 0.68f, 0xFFFFFFFF);
    }

    private void renderModItem(GuiGraphics g, String itemPath, int x, int y) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("destiny2mc", itemPath);
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            ItemStack fallback = ModRegistries.createWeaponStackByIndex(0);
            g.renderItem(fallback, x, y);
            return;
        }
        g.renderItem(new ItemStack(item), x, y);
    }

    private void drawScaledText(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawCenteredScaled(GuiGraphics g, String text, int cx, int y, float scale, int color) {
        float w = font.width(text) * scale;
        g.pose().pushPose();
        g.pose().translate(cx - w / 2.0f, y, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawWrapped(GuiGraphics g, String text, int x, int y, int maxWidthPx, float scale, int color) {
        int wrapW = Math.max(40, Math.round(maxWidthPx / scale));
        List<FormattedCharSequence> lines = font.split(Component.literal(text), wrapW);
        int ly = y;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(x, ly, 0);
            g.pose().scale(scale, scale, 1.0f);
            g.drawString(font, lines.get(i), 0, 0, color, false);
            g.pose().popPose();
            ly += Math.round(10 * scale) + 2;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(mx, my, button);
        float factor = Math.min(width / 800.0f, height / 450.0f);
        double vx = (mx - (width - 800.0f * factor) / 2.0f) / factor;
        double vy = (my - (height - 450.0f * factor) / 2.0f) / factor;

        if (vx >= 526 && vx < 644 && vy >= 7 && vy < 26) {
            togglePause();
            return true;
        }
        if (vx >= 650 && vx < 784 && vy >= 7 && vy < 26) {
            HudConfig.toggleIconArtStyle();
            return true;
        }
        for (int i = 0; i < CHAPTER_BUTTONS.length; i++) {
            int by = 82 + i * 28;
            if (vx >= 22 && vx < 222 && vy >= by && vy < by + 24) {
                selectChapter(i);
                return true;
            }
        }
        if (vx >= 30 && vx < 214 && vy >= 344 && vy < 368) {
            WeaponExamineScreen.openForPlayer(this, -1);
            return true;
        }
        if (vx >= 30 && vx < 214 && vy >= 374 && vy < 398 && minecraft != null) {
            minecraft.setScreen(new HudSettingsScreen());
            return true;
        }
        if (chapter == 2) {
            for (int c = 0; c < 6; c++) {
                int colX = 246 + 13 + c * 40;
                if (vx >= colX && vx < colX + 36 && vy >= 110 && vy < 278) {
                    manualRerollCol = (manualRerollCol == c) ? -1 : c;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy != 0) {
            selectChapter(chapter + (dy > 0 ? -1 : 1));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_E) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE) {
            togglePause();
            return true;
        }
        if (key == GLFW.GLFW_KEY_V) {
            HudConfig.toggleIconArtStyle();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_LEFT) {
            selectChapter(Math.floorMod(chapter - 1, CHAPTER_BUTTONS.length));
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_TAB) {
            selectChapter(Math.floorMod(chapter + 1, CHAPTER_BUTTONS.length));
            return true;
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_6) {
            selectChapter(key - GLFW.GLFW_KEY_1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_I) {
            WeaponExamineScreen.openForPlayer(this, -1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_O && minecraft != null) {
            minecraft.setScreen(new HudSettingsScreen());
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }
}
