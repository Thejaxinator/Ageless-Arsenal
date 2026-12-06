package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.DestinyMeleeWeaponItem;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.ProgressionPayloads;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunStats;
import com.jax.destiny2mc.tenno.melee.MeleeModStats;
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import com.jax.destiny2mc.tenno.mods.ModCollection;
import com.jax.destiny2mc.tenno.mods.WeaponMod;
import com.jax.destiny2mc.tenno.mods.WeaponMods;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Destiny 1-Styled Full-Screen Weapon Examination UI:
 * - Authentic D1 variable-depth perk columns (`1-2` options/col on lower tiers, `2-4` options/col on Legendary+).
 * - Authentic D1 Node-by-Node Leveling (`0..N` total nodes = exact rolled perk count), unlocking strictly
 *   row-by-row down Column 1, then Column 2, repeating across all columns with live circular XP arc on the active node!
 * - Official Bungie HD (64x64) <-> PixelForge 16x16 Pixel Art live toggle ([V] or header pill).
 */
@OnlyIn(Dist.CLIENT)
public final class WeaponExamineScreen extends Screen {
    private final Screen parent;
    private int inventorySlot;
    private float modelYaw = -32.0f;
    private float modelPitch = 14.0f;
    private float modelZoom = 1.0f;
    private boolean draggingModel = false;
    private boolean hideUi = false;

    private record CarriedWeaponTab(int slot, ItemStack stack) {}
    private record PerkNodeHit(int col, int row, int cx, int cy, int radius, int iconSize,
                               String title, String statusLine, String desc,
                               boolean active, boolean unlocked, boolean pinned,
                               float nodeProgress, int colDepth, int socketIndex, int perkId) {}

    private final List<CarriedWeaponTab> weaponTabs = new ArrayList<>();
    private final List<PerkNodeHit> perkNodes = new ArrayList<>();
    private int lockBadgeX, lockBadgeY, lockBadgeR;

    public WeaponExamineScreen(Screen parent, int initialSlot) {
        super(Component.literal("Weapon Examination"));
        this.parent = parent;
        this.inventorySlot = initialSlot;
    }

    public static void openForPlayer(Screen parent, int preferredSlot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int slot = resolveValidWeaponSlot(mc.player, preferredSlot);
        if (slot < 0) {
            mc.player.displayClientMessage(Component.literal("Carry an Arsenal weapon to open Weapon Examination."), true);
            return;
        }
        mc.setScreen(new WeaponExamineScreen(parent, slot));
    }

    public static int resolveValidWeaponSlot(Player player, int preferred) {
        if (player == null) return -1;
        if (preferred >= 0 && preferred < player.getInventory().getContainerSize()
                && GearProgressionEngine.isProgressableWeapon(player.getInventory().getItem(preferred))) {
            return preferred;
        }
        int sel = player.getInventory().selected;
        if (sel >= 0 && sel < 9 && GearProgressionEngine.isProgressableWeapon(player.getInventory().getItem(sel))) {
            return sel;
        }
        if (GearProgressionEngine.isProgressableWeapon(player.getInventory().getItem(40))) {
            return 40;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (GearProgressionEngine.isProgressableWeapon(player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void rebuildCarriedTabs(Player player) {
        weaponTabs.clear();
        if (player == null) return;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (GearProgressionEngine.isProgressableWeapon(st)) {
                weaponTabs.add(new CarriedWeaponTab(i, st));
                if (weaponTabs.size() >= 12) break;
            }
        }
        if (!GearProgressionEngine.isProgressableWeapon(player.getInventory().getItem(inventorySlot))) {
            inventorySlot = weaponTabs.isEmpty() ? -1 : weaponTabs.getFirst().slot();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        Player player = minecraft != null ? minecraft.player : null;
        if (player == null) {
            onClose();
            return;
        }
        rebuildCarriedTabs(player);
        if (inventorySlot < 0) {
            onClose();
            return;
        }
        ItemStack stack = player.getInventory().getItem(inventorySlot);
        if (stack.isEmpty()) {
            onClose();
            return;
        }

        float factor = Math.min(width / 800.0f, height / 450.0f);
        float ox = (width - 800.0f * factor) / 2.0f;
        float oy = (height - 450.0f * factor) / 2.0f;
        double vx = (mx - ox) / factor;
        double vy = (my - oy) / factor;

        g.fillGradient(0, 0, width, height, BG_DEEP, BG_BOTTOM);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(factor, factor, 1.0f);
        drawStudioCanvas800x450(g, 540, 224, 0x2C4659);
        g.fillGradient(0, 0, 800, 26, 0x880B1015, 0x440B1015);
        g.fill(0, 26, 800, 27, 0x40FFFFFF);
        g.pose().popPose();

        int stageCx = Math.round(ox + (hideUi ? 400f : 566f) * factor);
        int stageCy = Math.round(oy + 228f * factor);
        render3dWeaponStage(g, stack, stageCx, stageCy, factor * 150.0f * modelZoom, partialTick);

        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(factor, factor, 1.0f);

        if (!hideUi) {
            drawTopWeaponSwitcher(g, vx, vy);
            PerkNodeHit hoveredNode = buildAndDrawMainInspection(g, player, stack, vx, vy);
            drawFoundryWatermark(g, stack);
            drawBottomBar(g, player, stack);
            if (hoveredNode != null) {
                int stCol = hoveredNode.active() ? 0xFF84C2F5
                        : (hoveredNode.unlocked() ? D1_UPGRADE_GREEN
                        : (hoveredNode.nodeProgress() > 0f ? D1_EXOTIC_GOLD : TEXT_MUTED));
                drawD1Tooltip(g, font, hoveredNode.title(), hoveredNode.statusLine(), stCol,
                        hoveredNode.desc(), hoveredNode.cx(), hoveredNode.cy(), hoveredNode.radius());
            }
        } else {
            g.fill(0, 424, 800, 450, FOOTER_BLACK);
            g.drawString(font, "[H] Show Menu    [Drag] Rotate Model    [Scroll] Zoom    [Esc] Dismiss",
                    490, 433, TEXT_BRIGHT, false);
        }

        g.pose().popPose();
    }

    private void drawTopWeaponSwitcher(GuiGraphics g, double vx, double vy) {
        drawTinted(g, tex("destiny/emblem_tricorn.png"), 32, 5, 16, 16, 0x88DCE8F2);
        g.drawString(font, "CARRIED ARSENAL", 52, 9, TEXT_MUTED, false);
        int tx = 152;
        for (CarriedWeaponTab tab : weaponTabs) {
            boolean sel = tab.slot() == inventorySlot;
            boolean over = vx >= tx && vx < tx + 24 && vy >= 3 && vy < 23;
            ArsenalRarity r = WeaponTierClassifier.rarityOfWeapon(tab.stack());
            int accent = rarityHex(r);
            g.fill(tx, 3, tx + 24, 23, sel ? 0x554684B8 : (over ? 0x33FFFFFF : 0x330D1013));
            g.fill(tx, 3, tx + 24, 4, sel ? TEXT_BRIGHT : accent);
            if (sel) drawSharpOutline(g, tx, 3, 24, 20, TEXT_BRIGHT);
            g.pose().pushPose();
            g.pose().translate(tx + 4, 5, 0);
            g.renderItem(tab.stack(), 0, 0);
            g.pose().popPose();
            tx += 27;
        }
        boolean overPill = vx >= 650 && vx < 774 && vy >= 4 && vy < 22;
        drawIconStylePill(g, font, 650, 4, 124, 18, overPill);
    }

    private PerkNodeHit buildAndDrawMainInspection(GuiGraphics g, Player player, ItemStack stack, double vx, double vy) {
        perkNodes.clear();
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int rarityColor = rarityHex(rarity);
        boolean locked = ProgressionComponents.isItemLocked(stack);
        boolean destinyNodes = GearProgressionEngine.isDestinyNodeWeapon(stack);

        int iconX = 52, iconY = 38, iconSize = 40;
        g.fill(iconX, iconY, iconX + iconSize, iconY + iconSize, rarityColor);
        g.fill(iconX + 2, iconY + 2, iconX + iconSize - 2, iconY + iconSize - 2, 0xCC121820);
        drawSharpOutline(g, iconX, iconY, iconSize, iconSize, 0xFFEAEAEA);
        g.pose().pushPose();
        g.pose().translate(iconX + 4, iconY + 4, 0);
        g.pose().scale(2.0f, 2.0f, 1.0f);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();

        String rawName = stack.getHoverName().getString().toUpperCase(Locale.ROOT);
        float titleScale = Math.min(1.85f, 360.0f / Math.max(1, font.width(rawName)));
        titleScale = Math.max(1.15f, titleScale);
        int titleX = 102, titleY = 39;
        g.pose().pushPose();
        g.pose().translate(titleX, titleY, 0);
        g.pose().scale(titleScale, titleScale, 1.0f);
        g.drawString(font, rawName, 0, 0, TEXT_BRIGHT, false);
        g.pose().popPose();

        lockBadgeX = titleX + Math.round(font.width(rawName) * titleScale) + 14;
        lockBadgeY = titleY + 7;
        lockBadgeR = 9;
        boolean lockHover = distSq(vx, vy, lockBadgeX, lockBadgeY) <= (lockBadgeR + 2) * (lockBadgeR + 2);
        drawFilledCircle(g, lockBadgeX, lockBadgeY, lockBadgeR, locked ? D1_EXOTIC_GOLD : (lockHover ? 0x88FFFFFF : 0x55B8C4CE));
        int lockInk = locked ? 0xFF14181C : 0xFF1B252E;
        g.fill(lockBadgeX - 3, lockBadgeY - 1, lockBadgeX + 4, lockBadgeY + 4, lockInk);
        g.fill(lockBadgeX - 2, lockBadgeY - 4, lockBadgeX - 1, lockBadgeY - 1, lockInk);
        if (locked) {
            g.fill(lockBadgeX + 2, lockBadgeY - 4, lockBadgeX + 3, lockBadgeY - 1, lockInk);
        }
        g.fill(lockBadgeX - 2, lockBadgeY - 5, lockBadgeX + 3, lockBadgeY - 4, lockInk);

        String subtitle = buildArchetypeSubtitle(stack, rarity);
        g.drawString(font, subtitle, titleX, 63, TEXT_SUB, false);

        String flavor = buildFlavorText(stack);
        List<FormattedCharSequence> flavorLines = font.split(Component.literal(flavor), 410);
        int fy = 86;
        for (int i = 0; i < Math.min(2, flavorLines.size()); i++) {
            g.drawString(font, flavorLines.get(i), 52, fy, 0xFFD2DCE4, false);
            fy += 10;
        }
        drawAmmoTierLine(g, stack, 52, 110);
        g.fill(52, 124, 466, 125, DIVIDER);

        // 2. D1 Perk Node Strip (for Destiny guns: Nodes 0/N) or Tenno Rank 0/30 Strip
        int maxSteps = GearProgressionEngine.maxRankOrNodes(stack);
        int curStep = Math.min(ProgressionComponents.getWeaponRank(stack), maxSteps);
        long curXp = ProgressionComponents.getWeaponXp(stack);
        long prevFloor = GearProgressionEngine.xpThresholdForStep(stack, curStep);
        long nextCeil = curStep < maxSteps ? GearProgressionEngine.xpThresholdForStep(stack, curStep + 1) : prevFloor + 1;
        float stepFrac = curStep >= maxSteps ? 1.0f : Math.clamp((float) (curXp - prevFloor) / Math.max(1L, nextCeil - prevFloor), 0.0f, 1.0f);
        int pols = ProgressionComponents.getPolarizationCount(stack);
        float clean = ProgressionComponents.getDurabilityState(stack);
        boolean jammed = ProgressionComponents.isJammed(stack);

        String rankHeader = (destinyNodes ? "PERK NODES " : "TENNO RANK ")
                + curStep + " / " + maxSteps + (pols > 0 ? "   ★x" + pols : "");
        g.drawString(font, rankHeader, 52, 130, curStep >= maxSteps ? D1_EXOTIC_GOLD : TEXT_BRIGHT, false);
        String xpText = curStep >= maxSteps
                ? (destinyNodes ? "ALL NODES UNLOCKED" : "MAX RANK")
                : ((curXp - prevFloor) + " / " + (nextCeil - prevFloor) + " XP");
        g.drawString(font, xpText, 248 - font.width(xpText), 130, TEXT_SUB, false);
        g.fill(52, 141, 248, 146, RULE_SOFT);
        int xpFillW = Math.round(196 * stepFrac);
        if (xpFillW > 0) {
            g.fill(52, 141, 52 + xpFillW, 146, curStep >= maxSteps ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);
        }

        int cleanPct = Math.round(clean * 100f);
        String boreStr = jammed ? "BORE JAMMED [2x R]" : ("Bore Cleanliness " + cleanPct + "%");
        int boreCol = jammed ? D1_STAT_LOSS : (clean >= 0.75f ? D1_UPGRADE_GREEN : (clean >= 0.25f ? D1_EXOTIC_GOLD : D1_STAT_LOSS));
        g.drawString(font, boreStr, 466 - font.width(boreStr), 130, boreCol, false);
        g.fill(266, 141, 466, 146, RULE_SOFT);
        g.fill(266, 141, 266 + Math.round(200 * clean), 146, boreCol);

        buildPerkNodeGrid(player, stack, curStep, stepFrac, curXp - prevFloor, nextCeil - prevFloor);
        PerkNodeHit hoveredNode = null;
        for (PerkNodeHit node : perkNodes) {
            if (distSq(vx, vy, node.cx(), node.cy()) <= (node.radius() + 2) * (node.radius() + 2)) {
                hoveredNode = node;
                break;
            }
        }

        drawAttackAndStatBars(g, player, stack, rarity, pols, hoveredNode);
        g.fill(52, 241, 466, 242, DIVIDER);
        drawPerkNodeGrid(g, stack, hoveredNode);

        if (lockHover && hoveredNode == null) {
            hoveredNode = new PerkNodeHit(-1, -1, lockBadgeX, lockBadgeY, lockBadgeR, 18,
                    locked ? "ITEM LOCKED" : "ITEM UNLOCKED",
                    "PRESS [L] OR CLICK TO TOGGLE",
                    locked ? "Protected against accidental Dismantling and Foundry Column Rerolling."
                            : "Lock this weapon to prevent accidental Dismantling or Foundry Column Rerolling.",
                    locked, true, false, 0f, 1, -1, -1);
        }
        return hoveredNode;
    }

    private void drawAttackAndStatBars(GuiGraphics g, Player player, ItemStack stack, ArsenalRarity rarity,
                                       int pols, PerkNodeHit hoveredNode) {
        int baseAttack = switch (rarity) {
            case COMMON -> 140;
            case UNCOMMON -> 180;
            case RARE -> 220;
            case LEGENDARY -> 280;
            case EXOTIC -> 310;
        };
        int masteryBonus = Math.round(GearProgressionEngine.masteryFraction(stack) * 90.0f);
        int attack = baseAttack + masteryBonus + pols * 10
                + (ProgressionComponents.isExoticAwakened(stack) ? 15 : 0)
                + (ProgressionComponents.getCatalyst(stack).unlocked() ? 15 : 0);

        int elemCode = elementCodeOf(stack);
        int elemColor = elementColorOf(stack);
        drawTinted(g, elementEmblemByCode(elemCode), 52, 174, 24, 24, elemColor);
        g.pose().pushPose();
        g.pose().translate(82, 174, 0);
        g.pose().scale(2.35f, 2.35f, 1.0f);
        g.drawString(font, Integer.toString(attack), 0, 0, TEXT_BRIGHT, false);
        g.pose().popPose();
        g.drawString(font, "ATTACK", 83, 198, TEXT_SUB, false);

        ItemStack previewStack = stack;
        if (hoveredNode != null && hoveredNode.socketIndex() >= 0
                && !hoveredNode.active() && stack.getItem() instanceof DestinyGunItem dg) {
            previewStack = stack.copy();
            var roll = WeaponPerkRegistry.resolveRoll(previewStack, dg.spec).withSelectedRow(hoveredNode.socketIndex(), hoveredNode.row());
            previewStack.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), roll);
            if (!hoveredNode.unlocked()) {
                int req = WeaponPerkRegistry.requiredNodeNumber(previewStack, dg.spec, hoveredNode.socketIndex(), hoveredNode.row());
                previewStack.set(ProgressionComponents.WEAPON_RANK.get(), req);
            }
            WeaponPerkRegistry.syncStoredPerksToRoll(previewStack, dg.spec, roll);
        }

        String[] labels = new String[6];
        int[] curVals = new int[6];
        int[] prevVals = new int[6];
        fillStatArrays(player, stack, labels, curVals);
        fillStatArrays(player, previewStack, labels, prevVals);

        int labelRightX = 248;
        int barX = 256;
        int barW = 148;
        int rowY = 155;
        for (int i = 0; i < 6; i++) {
            g.drawString(font, labels[i], labelRightX - font.width(labels[i]), rowY, TEXT_SUB, false);
            if (i == 5) {
                int diff = prevVals[5] - curVals[5];
                String magTxt = diff == 0 ? Integer.toString(curVals[5])
                        : (prevVals[5] + (diff > 0 ? " (+" + diff + ")" : " (" + diff + ")"));
                int magCol = diff > 0 ? D1_UPGRADE_GREEN : (diff < 0 ? D1_STAT_LOSS : TEXT_BRIGHT);
                g.drawString(font, magTxt, barX, rowY, magCol, false);
            } else {
                g.fill(barX, rowY + 1, barX + barW, rowY + 8, RULE_SOFT);
                int curPx = Math.round(barW * Math.clamp(curVals[i] / 100.0f, 0.02f, 1.0f));
                int prvPx = Math.round(barW * Math.clamp(prevVals[i] / 100.0f, 0.02f, 1.0f));
                if (prvPx > curPx) {
                    g.fill(barX, rowY + 1, barX + curPx, rowY + 8, TEXT_BRIGHT);
                    g.fill(barX + curPx, rowY + 1, barX + prvPx, rowY + 8, D1_UPGRADE_GREEN);
                } else if (prvPx < curPx) {
                    g.fill(barX, rowY + 1, barX + prvPx, rowY + 8, TEXT_BRIGHT);
                    g.fill(barX + prvPx, rowY + 1, barX + curPx, rowY + 8, D1_STAT_LOSS);
                } else {
                    g.fill(barX, rowY + 1, barX + curPx, rowY + 8, TEXT_BRIGHT);
                }
            }
            rowY += 14;
        }
    }

    private void fillStatArrays(Player player, ItemStack st, String[] labels, int[] vals) {
        if (st.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec w = dg.spec;
            boolean charge = w.archetype == 4 || w.archetype == 5 || w.archetype == 9;
            labels[0] = charge ? "Charge Rate" : "Rate of Fire";
            labels[1] = "Impact";
            labels[2] = "Range";
            labels[3] = "Stability";
            labels[4] = "Reload";
            labels[5] = "Magazine";

            long now = player != null ? player.level().getGameTime() : 0L;
            float rateFactor = charge
                    ? (1.0f / Math.max(0.5f, WeaponPerkRegistry.getChargeDurationMultiplier(st, w)))
                    : WeaponPerkRegistry.getRpmMultiplier(st, w, now);
            float impFactor = WeaponPerkRegistry.computeSwappableDamageMult(st, w, null, 0, now);
            vals[0] = Mth.clamp(Math.round((w.rpm * rateFactor) / 9.5f), 8, 100);
            vals[1] = Mth.clamp(Math.round(w.baseDamage * impFactor * (w.pellets > 1 ? w.pellets * 0.45f : 1.0f) * 4.2f), 10, 100);
            float effRange = WeaponPerkRegistry.getEffectiveRange(st, w, 0L);
            vals[2] = Mth.clamp(Math.round(effRange * 1.15f), 10, 100);
            float recMult = WeaponPerkRegistry.getRecoilPitchMult(st, w);
            vals[3] = Mth.clamp(Math.round(w.stability / Math.max(0.55f, recMult)), 10, 100);
            int relTicks = WeaponPerkRegistry.getEffectiveReloadTicks(st, w, 0L);
            vals[4] = Mth.clamp(108 - Math.round(relTicks * 1.25f), 10, 100);
            vals[5] = WeaponPerkRegistry.getEffectiveMagSize(st, w);
            return;
        }
        if (st.getItem() instanceof TennoGunItem tg) {
            var base = tg.profile();
            var mod = TennoGunStats.of(player, st);
            labels[0] = "Rate of Fire";
            labels[1] = "Impact";
            labels[2] = "Range";
            labels[3] = "Multishot";
            labels[4] = "Reload";
            labels[5] = "Magazine";
            vals[0] = Mth.clamp((int) Math.round(45 * mod.rateFactor()), 12, 100);
            vals[1] = Mth.clamp(Math.round(mod.damage() * 4.5f), 12, 100);
            vals[2] = Mth.clamp(Math.round(base.range() * 1.3f), 12, 100);
            vals[3] = Mth.clamp(25 + (int) Math.round(mod.multishot() * 55f), 15, 100);
            vals[4] = Mth.clamp(105 - Math.round(mod.reloadTicks() * 1.2f), 12, 100);
            vals[5] = mod.magazine();
            return;
        }
        labels[0] = "Swing Speed";
        labels[1] = "Impact";
        labels[2] = "Reach";
        labels[3] = "Guard";
        labels[4] = "Cleanliness";
        labels[5] = "Capacity";
        if (st.getItem() instanceof DestinyMeleeWeaponItem dm) {
            vals[0] = Mth.clamp((int) Math.round(dm.meleeSpec.attackSpeed * 38), 15, 100);
            vals[1] = Mth.clamp((int) Math.round(dm.meleeSpec.baseDamage * 10), 20, 100);
            vals[2] = Mth.clamp((int) Math.round(dm.meleeSpec.reach * 20), 20, 100);
            vals[3] = 75;
            vals[4] = Math.round(ProgressionComponents.getDurabilityState(st) * 100);
            vals[5] = GearProgressionEngine.effectiveWarframeModCapacity(player, st);
        } else if (st.getItem() instanceof TennoMeleeItem tm) {
            var ms = MeleeModStats.of(player, st);
            vals[0] = Mth.clamp((int) Math.round(ms.speed() * 38), 15, 100);
            vals[1] = Mth.clamp((int) Math.round(ms.damage() * 9), 15, 100);
            vals[2] = Mth.clamp((int) Math.round(ms.reach() * 20), 15, 100);
            vals[3] = Mth.clamp(tm.profile().guardAngle() / 2, 20, 100);
            vals[4] = Math.round(ProgressionComponents.getDurabilityState(st) * 100);
            vals[5] = GearProgressionEngine.effectiveWarframeModCapacity(player, st);
        }
    }

    private void buildPerkNodeGrid(Player player, ItemStack stack, int curStep, float activeStepFrac,
                                   long stepCurXp, long stepReqXp) {
        int startX = 72;
        int colStep = 56;

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            ProgressionComponents.WeaponPerkRollData roll = WeaponPerkRegistry.resolveRoll(stack, spec);
            int maxDepth = roll.maxColumnDepth();
            int radius = maxDepth >= 4 ? 14 : (maxDepth == 3 ? 16 : 18);
            int iconSz = maxDepth >= 4 ? 17 : (maxDepth == 3 ? 19 : 22);
            int row0Y = maxDepth >= 4 ? 269 : (maxDepth == 3 ? 274 : 282);
            int rowStep = maxDepth >= 4 ? 36 : (maxDepth == 3 ? 44 : 50);

            String wid = WeaponTierClassifier.itemId(stack);
            WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(wid);
            int totalNodes = WeaponPerkRegistry.getTotalUnlockableNodesWithRoll(stack, roll);

            int frameDepth = (ex != null || "khvostov_7g_02".equals(wid)) ? 2 : 1;
            perkNodes.add(new PerkNodeHit(
                    0, 0, startX, row0Y, radius, iconSz,
                    (ex != null ? ex.r0Title() : spec.perkTitle).toUpperCase(Locale.ROOT),
                    "INTRINSIC FRAME  •  ACTIVE",
                    ex != null ? ex.r0Summary() : spec.perkDesc,
                    true, true, false, 0f, frameDepth, -1, -1
            ));
            if (ex != null) {
                boolean awakened = ProgressionComponents.isExoticAwakened(stack);
                int sigSeqIdx = roll.totalPerkNodes();
                boolean sigNodeDone = curStep > sigSeqIdx || awakened;
                float sigProg = (!sigNodeDone && curStep == sigSeqIdx) ? activeStepFrac : 0f;
                perkNodes.add(new PerkNodeHit(
                        0, 1, startX, row0Y + rowStep, radius, iconSz,
                        ex.r20Title().toUpperCase(Locale.ROOT),
                        awakened ? "EXOTIC SIGNATURE  •  AWAKENED"
                                : (sigNodeDone ? "NODE UNLOCKED  •  AWAKEN AT FOUNDRY [K]"
                                : ("FINAL NODE #" + totalNodes + "  •  UNLOCKS AFTER PERK TREE")),
                        ex.r20Summary(),
                        awakened, sigNodeDone, false, sigProg, frameDepth, -2, -1
                ));
            } else if ("khvostov_7g_02".equals(wid)) {
                boolean allDone = curStep >= totalNodes;
                perkNodes.add(new PerkNodeHit(
                        0, 1, startX, row0Y + rowStep, radius, iconSz,
                        "KHVOSTOV 7G-0X EVOLUTION",
                        allDone ? "READY AT ARMORY FOUNDRY [K]" : ("UNLOCK ALL " + totalNodes + " NODES TO RESTORE EXOTIC"),
                        "Restores this Golden Age field rifle into the Exotic Khvostov 7G-0X at the Armory Foundry.",
                        false, allDone, false, 0f, frameDepth, -3, -1
                ));
            }

            // Determine exact sequential index currently gaining XP (skipping already-pinned columns if any)
            int activeUnlockSeqIdx = curStep;

            for (int s = 0; s < WeaponPerkRegistry.SLOT_COUNT; s++) {
                int cx = startX + (s + 1) * colStep;
                int depth = roll.columnSize(s);
                boolean pinned = WeaponPerkRegistry.isSlotPinned(stack, s);
                int selRow = roll.selectedRow(s);
                int effectiveActiveRow = WeaponPerkRegistry.isNodeUnlocked(stack, spec, s, selRow) ? selRow : 0;
                boolean colHasActive = player.isCreative() || WeaponPerkRegistry.isSlotActiveAtCurrentRank(stack, s);

                for (int row = 0; row < depth; row++) {
                    int cy = row0Y + row * rowStep;
                    int perkId = roll.perkAt(s, row);
                    int seqIdx = WeaponPerkRegistry.nodeSequentialIndex(roll, s, row);
                    boolean unlocked = player.isCreative() || pinned || (curStep > seqIdx);
                    boolean isSelected = colHasActive && unlocked && (effectiveActiveRow == row);
                    float prog = (!unlocked && seqIdx == activeUnlockSeqIdx) ? activeStepFrac : 0f;

                    String status;
                    if (!unlocked) {
                        status = prog > 0f
                                ? ("UNLOCKING NODE #" + (seqIdx + 1) + "/" + totalNodes + "  •  " + stepCurXp + "/" + stepReqXp + " XP")
                                : (WeaponPerkRegistry.getSlotTitle(s) + "  •  NODE #" + (seqIdx + 1) + " OF " + totalNodes);
                    } else if (isSelected) {
                        status = WeaponPerkRegistry.getSlotTitle(s) + "  •  ROW " + (row + 1) + " ACTIVE" + (pinned ? " [★ PINNED]" : "");
                    } else {
                        status = WeaponPerkRegistry.getSlotTitle(s) + "  •  CLICK TO EQUIP ROW " + (row + 1);
                    }

                    perkNodes.add(new PerkNodeHit(
                            s + 1, row, cx, cy, radius, iconSz,
                            WeaponPerkRegistry.getPerkName(perkId).toUpperCase(Locale.ROOT),
                            status,
                            WeaponPerkRegistry.getPerkDesc(perkId),
                            isSelected, unlocked, pinned, prog, depth, s, perkId
                    ));
                }
            }
            return;
        }

        // Tenno / Melee 8-slot Mod Matrix
        int radius = 18, iconSz = 22, row0Y = 282, row1Y = 332;
        String wid = WeaponTierClassifier.itemId(stack);
        WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(wid);
        String intrTitle = ex != null ? ex.r0Title() : (stack.getItem() instanceof DestinyMeleeWeaponItem dm ? dm.meleeSpec.traitTitle : "TENNO MOD MATRIX");
        String intrDesc = ex != null ? ex.r0Summary() : (stack.getItem() instanceof DestinyMeleeWeaponItem dm ? dm.meleeSpec.traitDesc
                : "Socket up to 8 Warframe Mod Cards at the Armory Foundry Mod Bench. Capacity scales with Tenno Rank 0-30 & Foundry Floor.");
        perkNodes.add(new PerkNodeHit(0, 0, startX, row0Y, radius, iconSz,
                intrTitle.toUpperCase(Locale.ROOT), "INTRINSIC TRAIT  •  ACTIVE", intrDesc,
                true, true, false, 0f, ex != null ? 2 : 1, -1, -1));
        if (ex != null) {
            boolean awakened = ProgressionComponents.isExoticAwakened(stack);
            int wRank = ProgressionComponents.getWeaponRank(stack);
            perkNodes.add(new PerkNodeHit(0, 1, startX, row1Y, radius, iconSz,
                    ex.r20Title().toUpperCase(Locale.ROOT),
                    awakened ? "EXOTIC SIGNATURE  •  AWAKENED" : "UNLOCKS AT RANK 20 (FOUNDRY)",
                    ex.r20Summary(), awakened, wRank >= 20 || awakened, false, 0f, 2, -2, -1));
        }

        List<WeaponMod> fitted = WeaponMods.installed(stack);
        for (int idx = 0; idx < 8; idx++) {
            int col = 1 + (idx / 2);
            int row = idx % 2;
            int cx = startX + col * colStep;
            int cy = row == 0 ? row0Y : row1Y;
            WeaponMod mod = idx < fitted.size() ? fitted.get(idx) : null;
            ProgressionComponents.SlotPolarity pol = ProgressionComponents.getSlotPolarity(stack, idx);
            if (mod != null) {
                int mRank = Math.max(0, ModCollection.rank(player, mod.id()));
                perkNodes.add(new PerkNodeHit(col, row, cx, cy, radius, iconSz,
                        mod.title().toUpperCase(Locale.ROOT),
                        "MOD SLOT " + (idx + 1) + "  •  RANK " + mRank + "/" + mod.maxRank()
                                + (pol != ProgressionComponents.SlotPolarity.NONE ? " [" + pol.label.toUpperCase(Locale.ROOT) + "]" : ""),
                        mod.effect(mRank) + " — " + mod.description(),
                        true, true, pol != ProgressionComponents.SlotPolarity.NONE, 0f, 2, -10, 601 + (idx % 4)));
            } else {
                perkNodes.add(new PerkNodeHit(col, row, cx, cy, radius, iconSz,
                        "EMPTY MOD SOCKET " + (idx + 1),
                        pol != ProgressionComponents.SlotPolarity.NONE
                                ? ("POLARITY: " + pol.label.toUpperCase(Locale.ROOT) + "  •  CONFIGURE AT FOUNDRY")
                                : "UNPOLARIZED  •  CONFIGURE AT ARMORY FOUNDRY",
                        "Visit an Armory Foundry Workbench (Tenno Mods tab) to install, fuse, or polarize mod cards.",
                        false, false, pol != ProgressionComponents.SlotPolarity.NONE, 0f, 2, -10, 600));
            }
        }
    }

    private void drawPerkNodeGrid(GuiGraphics g, ItemStack stack, PerkNodeHit hovered) {
        String[] shortSlotHdr = {"BRL", "MAG", "TRT 1", "TRT 2", "MW", "MOD"};
        // Draw column headers and vertical connectors between rows of each column
        for (int i = 0; i < perkNodes.size(); i++) {
            PerkNodeHit node = perkNodes.get(i);
            if (node.row() == 0) {
                int cx = node.cx();
                String colHdr;
                int hdrCol;
                if (node.col() == 0) {
                    colHdr = "FRAME";
                    hdrCol = TEXT_SUB;
                } else if (node.socketIndex() >= 0 && node.socketIndex() < 6) {
                    String base = shortSlotHdr[node.socketIndex()];
                    colHdr = node.pinned() ? ("★ " + base) : base;
                    hdrCol = node.pinned() ? D1_EXOTIC_GOLD : (node.unlocked() ? TEXT_SUB : TEXT_MUTED);
                } else {
                    colHdr = "MOD";
                    hdrCol = TEXT_SUB;
                }
                g.pose().pushPose();
                g.pose().translate(cx - font.width(colHdr) * 0.36f, 246, 0);
                g.pose().scale(0.72f, 0.72f, 1.0f);
                g.drawString(font, colHdr, 0, 0, hdrCol, false);
                g.pose().popPose();
            }
            // Connector to next row in same column if present
            for (PerkNodeHit next : perkNodes) {
                if (next.col() == node.col() && next.row() == node.row() + 1) {
                    int lineCol = (node.unlocked() && next.unlocked()) ? 0x60FFFFFF : 0x24FFFFFF;
                    g.fill(node.cx(), node.cy() + node.radius(), node.cx() + 1, next.cy() - next.radius(), lineCol);
                    break;
                }
            }
        }

        for (PerkNodeHit node : perkNodes) {
            boolean isHover = hovered == node;
            int cx = node.cx();
            int cy = node.cy();
            int r = node.radius();
            int icSz = node.iconSize();

            if (node.active()) {
                int fill = (node.col() == 0 && WeaponTierClassifier.isTrueExoticWeapon(stack)) ? D1_EXOTIC_GOLD : D1_PERK_BLUE;
                drawCircleRing(g, cx, cy, r + 3, isHover ? 0xFFFFFFFF : 0xAAFFFFFF, 36);
                drawFilledCircle(g, cx, cy, r, fill);
                drawPerkIcon(g, node.perkId(), stack, node.col(), node.row(), cx, cy, icSz, 0xFFFFFFFF);
            } else if (node.unlocked()) {
                drawFilledCircle(g, cx, cy, r, isHover ? 0xCC253949 : 0x8816222C);
                drawCircleRing(g, cx, cy, r + 1, isHover ? 0xFFFFFFFF : D1_UPGRADE_GREEN, 36);
                drawCircleRing(g, cx, cy, r, D1_UPGRADE_GREEN, 36);
                drawPerkIcon(g, node.perkId(), stack, node.col(), node.row(), cx, cy, icSz, 0xFFF2F8F4);
            } else {
                drawFilledCircle(g, cx, cy, r, 0x8810161C);
                drawCircleRing(g, cx, cy, r, isHover ? 0x88FFFFFF : 0x38FFFFFF, 32);
                if (node.nodeProgress() > 0f) {
                    drawProgressArc(g, cx, cy, r + 1, node.nodeProgress(), D1_UPGRADE_GREEN);
                }
                drawPerkIcon(g, node.perkId(), stack, node.col(), node.row(), cx, cy, icSz,
                        node.nodeProgress() > 0f ? 0xBBFFFFFF : 0x58B8C4CE);
            }
        }
    }

    private void render3dWeaponStage(GuiGraphics g, ItemStack stack, int screenX, int screenY, float scalePx, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float bob = Mth.sin((mc.player.tickCount + pt) * 0.06f) * 2.5f;

        g.pose().pushPose();
        g.pose().translate(screenX, screenY + bob, 180.0f);
        g.pose().mulPose(new Matrix4f().scaling(1.0f, -1.0f, 1.0f));
        g.pose().scale(scalePx, scalePx, scalePx);
        g.pose().mulPose(Axis.XP.rotationDegrees(modelPitch));
        g.pose().mulPose(Axis.YP.rotationDegrees(180.0f + modelYaw));

        Lighting.setupForEntityInInventory();
        var baked = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
        mc.getItemRenderer().render(
                stack,
                ItemDisplayContext.GUI,
                false,
                g.pose(),
                g.bufferSource(),
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                baked
        );
        g.flush();
        Lighting.setupFor3DItems();
        g.pose().popPose();
    }

    private void drawFoundryWatermark(GuiGraphics g, ItemStack stack) {
        String foundry = resolveFoundryWatermark(stack);
        if (foundry.contains("BLACK ARMORY")) {
            drawTinted(g, tex("destiny/emblem_black_armory.png"), 605, 382, 26, 26, 0x38DCE8F2);
        } else if (foundry.contains("CLOVIS")) {
            drawTinted(g, tex("destiny/emblem_clovis_bray.png"), 598, 382, 24, 24, 0x38DCE8F2);
        } else if (foundry.contains("VANGUARD")) {
            drawTinted(g, tex("destiny/emblem_vanguard.png"), 598, 382, 24, 24, 0x38DCE8F2);
        }
        g.pose().pushPose();
        g.pose().translate(772 - font.width(foundry) * 1.45f, 392, 0);
        g.pose().scale(1.45f, 1.45f, 1.0f);
        g.drawString(font, foundry, 0, 0, 0x38DCE8F2, false);
        g.pose().popPose();
    }

    private void drawBottomBar(GuiGraphics g, Player player, ItemStack stack) {
        g.fill(0, 424, 800, 450, FOOTER_BLACK);
        String wallet = String.format("GLIMMER %d   •   MOD COMP %d   •   SHARDS %d   •   CORES %d   •   FOUNDRY R%d",
                PlayerWallet.glimmer(player),
                PlayerWallet.modComponents(player),
                PlayerWallet.legendaryShards(player),
                PlayerWallet.enhancementCores(player),
                PlayerWallet.clientGunsmithRank());
        g.drawString(font, wallet, 20, 433, TEXT_SUB, false);

        boolean locked = ProgressionComponents.isItemLocked(stack);
        String prompts = "[Click] Equip Perk   [F] Pin Col   [V] HD/16x   [H] Hide   [L] "
                + (locked ? "Unlock" : "Lock") + "   [Esc] Dismiss";
        g.drawString(font, prompts, 784 - font.width(prompts), 433, TEXT_BRIGHT, false);
    }

    private void drawAmmoTierLine(GuiGraphics g, ItemStack stack, int x, int y) {
        AmmoTier tier = (stack.getItem() instanceof DestinyMeleeWeaponItem dm)
                ? (dm.meleeSpec.heavyAmmo ? AmmoTier.HEAVY : AmmoTier.SPECIAL)
                : AmmoTierResolver.of(stack);
        String prefix = switch (tier) {
            case SPECIAL -> "Special Weapons use ";
            case HEAVY -> "Heavy Weapons use ";
            default -> "Primary Weapons use ";
        };
        String word = switch (tier) {
            case SPECIAL -> "green";
            case HEAVY -> "purple";
            default -> "white";
        };
        int wordCol = switch (tier) {
            case SPECIAL -> 0xFF5CE07A;
            case HEAVY -> 0xFFC27BFF;
            default -> 0xFFF5F5F5;
        };
        String suffix = " ammo pickups.";
        g.drawString(font, prefix, x, y, TEXT_SUB, false);
        int wx = x + font.width(prefix);
        g.drawString(font, word, wx, y, wordCol, false);
        g.drawString(font, suffix, wx + font.width(word), y, TEXT_SUB, false);
    }

    private static String buildArchetypeSubtitle(ItemStack stack, ArsenalRarity rarity) {
        if (stack.getItem() instanceof DestinyGunItem dg) {
            return (rarity.label + "  •  " + dg.spec.frameLabel).toUpperCase(Locale.ROOT);
        }
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) {
            return dm.meleeSpec.frameLabel.toUpperCase(Locale.ROOT);
        }
        if (stack.getItem() instanceof TennoGunItem tg) {
            return (rarity.label + " TENNO " + tg.profile().kind()).toUpperCase(Locale.ROOT);
        }
        if (stack.getItem() instanceof TennoMeleeItem tm) {
            return (rarity.label + " TENNO " + tm.profile().family()).toUpperCase(Locale.ROOT);
        }
        return rarity.label.toUpperCase(Locale.ROOT);
    }

    private static String buildFlavorText(ItemStack stack) {
        String id = WeaponTierClassifier.itemId(stack);
        WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(id);
        if (ex != null) return ex.r0Title() + " — " + ex.r0Summary();
        if (stack.getItem() instanceof DestinyGunItem dg) return dg.spec.perkDesc;
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) return dm.meleeSpec.traitDesc;
        if (stack.getItem() instanceof TennoGunItem tg) return tg.profile().note();
        if (stack.getItem() instanceof TennoMeleeItem tm) return tm.profile().description();
        return "Field-calibrated Ageless Arsenal armament.";
    }

    private static String resolveFoundryWatermark(ItemStack stack) {
        String id = WeaponTierClassifier.itemId(stack);
        if (WeaponTierClassifier.isSivaWeapon(stack)) return "SIVA // CLOVIS BRAY";
        if (stack.getItem() instanceof TennoGunItem || stack.getItem() instanceof TennoMeleeItem) return "OROKIN // TENNO";
        if ("the_last_word".equals(id) || "the_first_curse".equals(id) || "first_and_last".equals(id)
                || "dead_mans_tale".equals(id) || "the_chaperone".equals(id)) return "TEX MECHANICA";
        if ("coldheart".equals(id) || "prometheus_lens".equals(id) || "hung_jury_sr4".equals(id)
                || "hollow_denial".equals(id) || "euphony".equals(id)) return "OMOLON";
        if ("hammerhead".equals(id) || "izanagis_burden".equals(id) || "jotunn".equals(id)
                || "le_monarque".equals(id)) return "BLACK ARMORY";
        if ("the_recluse".equals(id) || "taipan_4fr".equals(id)) return "VEIST";
        return switch (WeaponTierClassifier.factionForWeapon(stack)) {
            case "vex" -> "VEX // VAULT";
            case "hive" -> "HIVE // ASCENDANT";
            case "cabal" -> "CABAL // IMPERIAL";
            case "taken" -> "TAKEN // PARACAUSAL";
            case "scorn" -> "ELIKSNI // SCORN";
            case "dread" -> "PYRAMID // DREAD";
            default -> "VANGUARD // FOUNDRY";
        };
    }

    private static int rarityHex(ArsenalRarity rarity) {
        return switch (rarity) {
            case EXOTIC -> D1_EXOTIC_GOLD;
            case LEGENDARY -> D1_LEGENDARY_PURPLE;
            case RARE -> D1_RARE_BLUE;
            case UNCOMMON -> D1_UNCOMMON_GREEN;
            case COMMON -> D1_COMMON_CREAM;
        };
    }

    private static int elementCodeOf(ItemStack stack) {
        if (stack.getItem() instanceof DestinyGunItem dg) return dg.spec.element;
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) return dm.meleeSpec.element;
        return 0;
    }

    private static int elementColorOf(ItemStack stack) {
        return switch (elementCodeOf(stack)) {
            case 1 -> 0xFFF2721B;
            case 2 -> 0xFF7AECF3;
            case 3 -> 0xFFB184C5;
            case 4 -> 0xFF4D88FF;
            case 5 -> 0xFF35E076;
            default -> 0xFFE2E6EC;
        };
    }

    private static double distSq(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2, dy = y1 - y2;
        return dx * dx + dy * dy;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        float factor = Math.min(width / 800.0f, height / 450.0f);
        float ox = (width - 800.0f * factor) / 2.0f;
        float oy = (height - 450.0f * factor) / 2.0f;
        double vx = (mx - ox) / factor;
        double vy = (my - oy) / factor;

        if (!hideUi) {
            int tx = 152;
            for (CarriedWeaponTab tab : weaponTabs) {
                if (vx >= tx && vx < tx + 24 && vy >= 3 && vy < 23) {
                    inventorySlot = tab.slot();
                    return true;
                }
                tx += 27;
            }

            if (vx >= 650 && vx < 774 && vy >= 4 && vy < 22) {
                HudConfig.toggleIconArtStyle();
                return true;
            }

            if (distSq(vx, vy, lockBadgeX, lockBadgeY) <= (lockBadgeR + 2) * (lockBadgeR + 2)) {
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_TOGGLE_LOCK, inventorySlot, 0, 0, ""));
                return true;
            }

            for (PerkNodeHit node : perkNodes) {
                if (distSq(vx, vy, node.cx(), node.cy()) <= (node.radius() + 2) * (node.radius() + 2)) {
                    if (node.socketIndex() >= 0) {
                        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                            PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                                    ProgressionPayloads.ACTION_PIN_NODE, inventorySlot, node.socketIndex(),
                                    node.perkId(), node.socketIndex() + ":" + node.perkId()));
                        } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                            PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                                    ProgressionPayloads.ACTION_SELECT_PERK_ROW, inventorySlot, node.socketIndex(), node.row(), ""));
                        }
                        return true;
                    }
                }
            }
        }

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && vx >= 430) {
            draggingModel = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) draggingModel = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingModel || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            modelYaw += (float) dx * 0.65f;
            modelPitch = Mth.clamp(modelPitch + (float) dy * 0.45f, -45.0f, 45.0f);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy != 0) {
            modelZoom = Mth.clamp(modelZoom + (float) dy * 0.08f, 0.65f, 1.65f);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_E || key == GLFW.GLFW_KEY_I) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_V) {
            HudConfig.toggleIconArtStyle();
            return true;
        }
        if (key == GLFW.GLFW_KEY_H) {
            hideUi = !hideUi;
            return true;
        }
        if (key == GLFW.GLFW_KEY_L) {
            PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                    ProgressionPayloads.ACTION_TOGGLE_LOCK, inventorySlot, 0, 0, ""));
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB && !weaponTabs.isEmpty()) {
            int curIdx = 0;
            for (int i = 0; i < weaponTabs.size(); i++) {
                if (weaponTabs.get(i).slot() == inventorySlot) { curIdx = i; break; }
            }
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1;
            inventorySlot = weaponTabs.get(Math.floorMod(curIdx + step, weaponTabs.size())).slot();
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && minecraft != null && minecraft.player != null) {
            double mx = minecraft.mouseHandler.xpos() * width / Math.max(1, minecraft.getWindow().getScreenWidth());
            double my = minecraft.mouseHandler.ypos() * height / Math.max(1, minecraft.getWindow().getScreenHeight());
            float factor = Math.min(width / 800.0f, height / 450.0f);
            double vx = (mx - (width - 800.0f * factor) / 2.0f) / factor;
            double vy = (my - (height - 450.0f * factor) / 2.0f) / factor;
            for (PerkNodeHit node : perkNodes) {
                if (node.socketIndex() >= 0 && node.socketIndex() < 6
                        && distSq(vx, vy, node.cx(), node.cy()) <= (node.radius() + 2) * (node.radius() + 2)) {
                    PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                            ProgressionPayloads.ACTION_PIN_NODE, inventorySlot, node.socketIndex(),
                            node.perkId(), node.socketIndex() + ":" + node.perkId()));
                    return true;
                }
            }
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
