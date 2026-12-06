package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.ProgressionPayloads;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Architect's Perk Forge Screen (`destiny2mc:creative_perk_forge`, Creative Mode only).
 * Three-column calibration interface for weapon acquisition, column depth control (1-4 rows),
 * custom perk socketing across all 83 perks, and progression state toggles.
 */
@OnlyIn(Dist.CLIENT)
public final class CreativePerkForgeScreen extends Screen {
    private static final int VW = 800;
    private static final int VH = 450;
    private static final String[] COL_SHORT = {"BARREL", "MAG", "TRAIT 1", "TRAIT 2", "MW", "MOD"};
    private static final String[] FILTER_LABELS = {"ALL", "BARREL", "MAG", "TRAIT 1", "TRAIT 2", "MW", "MOD"};
    private static final int PALETTE_COLS = 2;
    private static final int PALETTE_ROWS = 7;
    private static final int PALETTE_PAGE = PALETTE_COLS * PALETTE_ROWS;
    private static final int LEFT_ROWS = 9;

    private final Screen parent;
    private float scale = 1.0f;
    private int ox;
    private int oy;

    private boolean spawnCatalogMode = false;
    private int leftScroll = 0;
    private int selectedInvSlot = -1;
    private int selectedSpawnIndex = 0;

    private int targetCol = 2;
    private int targetRow = 0;

    private int perkFilter = 0;
    private int paletteScroll = 0;

    private record CarriedGun(int invSlot, ItemStack stack) {}
    private record HitRect(String id, int x, int y, int w, int h, int paramA, int paramB) {
        boolean contains(double vx, double vy) {
            return vx >= x && vx < x + w && vy >= y && vy < y + h;
        }
    }

    private final List<HitRect> hitRects = new ArrayList<>();

    public CreativePerkForgeScreen(Screen parent) {
        super(Component.literal("Architect's Perk Forge"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        scale = Math.min(width / (float) VW, height / (float) VH);
        ox = Math.round((width - VW * scale) / 2.0f);
        oy = Math.round((height - VH * scale) / 2.0f);
        ensureValidCarriedSelection();
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null || !minecraft.player.isCreative()) {
            onClose();
            return;
        }
        ensureValidCarriedSelection();
    }

    private List<CarriedGun> carriedGuns() {
        List<CarriedGun> list = new ArrayList<>();
        Player p = minecraft != null ? minecraft.player : null;
        if (p == null) return list;
        int mainIdx = p.getInventory().selected;
        if (mainIdx >= 0 && mainIdx < 9) {
            ItemStack main = p.getInventory().getItem(mainIdx);
            if (main.getItem() instanceof DestinyGunItem) {
                list.add(new CarriedGun(mainIdx, main));
            }
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (i == mainIdx) continue;
            ItemStack st = p.getInventory().getItem(i);
            if (st.getItem() instanceof DestinyGunItem) {
                list.add(new CarriedGun(i, st));
            }
        }
        return list;
    }

    private void ensureValidCarriedSelection() {
        List<CarriedGun> guns = carriedGuns();
        if (guns.isEmpty()) {
            selectedInvSlot = -1;
            return;
        }
        boolean found = false;
        for (CarriedGun cg : guns) {
            if (cg.invSlot == selectedInvSlot) {
                found = true;
                break;
            }
        }
        if (!found) {
            selectedInvSlot = guns.getFirst().invSlot;
        }
        ItemStack st = activeWeaponStack();
        if (st.getItem() instanceof DestinyGunItem dg) {
            var roll = WeaponPerkRegistry.resolveRoll(st, dg.spec);
            targetCol = Math.clamp(targetCol, 0, 5);
            targetRow = Math.clamp(targetRow, 0, Math.max(0, roll.columnSize(targetCol) - 1));
        }
    }

    private ItemStack activeWeaponStack() {
        Player p = minecraft != null ? minecraft.player : null;
        if (p == null || selectedInvSlot < 0 || selectedInvSlot >= p.getInventory().getContainerSize()) {
            return ItemStack.EMPTY;
        }
        ItemStack st = p.getInventory().getItem(selectedInvSlot);
        return st.getItem() instanceof DestinyGunItem ? st : ItemStack.EMPTY;
    }

    private List<Integer> filteredPerks() {
        List<Integer> out = new ArrayList<>();
        for (int p : WeaponPerkRegistry.ALL_SELECTABLE_PERKS) {
            boolean match = switch (perkFilter) {
                case 1 -> p >= 101 && p <= 112;
                case 2 -> p >= 201 && p <= 214;
                case 3 -> p >= 301 && p <= 320;
                case 4 -> p >= 401 && p <= 422;
                case 5 -> p >= 501 && p <= 507;
                case 6 -> p >= 601 && p <= 608;
                default -> true;
            };
            if (match) out.add(p);
        }
        return out;
    }

    private static boolean isMinorExoticPerk(int p) {
        return p == 310 || p == 319 || p == 320 || p == 408 || p == 410
                || p == 417 || p == 418 || p == 420 || p == 421 || p == 422 || p == 607;
    }

    private static String categoryShort(int p) {
        if (p >= 101 && p <= 112) return "BARREL";
        if (p >= 201 && p <= 214) return "MAGAZINE";
        if (p >= 301 && p <= 320) return isMinorExoticPerk(p) ? "★ TRAIT 1" : "TRAIT 1";
        if (p >= 401 && p <= 422) return isMinorExoticPerk(p) ? "★ TRAIT 2" : "TRAIT 2";
        if (p >= 501 && p <= 507) return "MASTERWORK";
        return isMinorExoticPerk(p) ? "★ ADEPT MOD" : "MOD";
    }

    private static int categoryAccent(int p) {
        if (isMinorExoticPerk(p)) return D1_EXOTIC_GOLD;
        if (p >= 101 && p <= 112) return 0xFF90B4CE;
        if (p >= 201 && p <= 214) return 0xFF68A6D4;
        if (p >= 301 && p <= 320) return D1_PERK_BLUE;
        if (p >= 401 && p <= 422) return 0xFFB57EDC;
        if (p >= 501 && p <= 507) return D1_EXOTIC_GOLD;
        return D1_UPGRADE_GREEN;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        scale = Math.min(width / (float) VW, height / (float) VH);
        ox = Math.round((width - VW * scale) / 2.0f);
        oy = Math.round((height - VH * scale) / 2.0f);
        double vx = (mx - ox) / scale;
        double vy = (my - oy) / scale;
        hitRects.clear();

        g.fillGradient(0, 0, width, height, BG_DEEP, BG_BOTTOM);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(scale, scale, 1.0f);

        drawStudioCanvas800x450(g, 368, 225, 0xCEAE33);

        g.fillGradient(0, 0, VW, 26, 0xAA0A0F14, 0x550A0F14);
        g.fill(0, 26, VW, 27, 0x44CEAE33);
        drawTinted(g, tex("destiny/emblem_tricorn.png"), 20, 5, 16, 16, D1_EXOTIC_GOLD);
        g.drawString(font, "ARCHITECT'S PERK FORGE  //  WEAPON CALIBRATION MATRIX", 42, 9, D1_EXOTIC_GOLD, false);

        HitRect iconPill = new HitRect("iconstyle", 548, 4, 124, 18, 0, 0);
        hitRects.add(iconPill);
        drawIconStylePill(g, font, 548, 4, 124, 18, iconPill.contains(vx, vy));

        HitRect closeBtn = new HitRect("close", 680, 4, 102, 18, 0, 0);
        hitRects.add(closeBtn);
        drawForgeButton(g, "DISMISS [ESC]", 680, 4, 102, 18, D1_STAT_LOSS, false, true, closeBtn.contains(vx, vy));

        // 1. Left Panel: Carried Firearms & Arsenal Requisition
        g.fill(18, 34, 204, 416, 0xAA0E161E);
        g.fill(18, 34, 204, 36, D1_EXOTIC_GOLD);
        drawSharpOutline(g, 18, 34, 186, 382, 0x44FFFFFF);

        List<CarriedGun> carried = carriedGuns();
        HitRect tabCarried = new HitRect("mode_carried", 22, 40, 88, 20, 0, 0);
        HitRect tabSpawn = new HitRect("mode_spawn", 112, 40, 88, 20, 0, 0);
        hitRects.add(tabCarried);
        hitRects.add(tabSpawn);
        drawForgeButton(g, "CARRIED (" + carried.size() + ")", 22, 40, 88, 20,
                D1_PERK_BLUE, !spawnCatalogMode, true, tabCarried.contains(vx, vy));
        drawForgeButton(g, "ARSENAL (" + WeaponSpec.ALL.length + ")", 112, 40, 88, 20,
                D1_EXOTIC_GOLD, spawnCatalogMode, true, tabSpawn.contains(vx, vy));

        if (!spawnCatalogMode) {
            int maxOff = Math.max(0, carried.size() - LEFT_ROWS);
            leftScroll = Math.clamp(leftScroll, 0, maxOff);
            if (carried.isEmpty()) {
                g.drawString(font, "No firearm carried.", 28, 110, TEXT_SUB, false);
                g.drawString(font, "Open [ARSENAL] above to", 28, 124, TEXT_MUTED, false);
                g.drawString(font, "acquire any weapon.", 28, 136, D1_EXOTIC_GOLD, false);
            } else {
                for (int i = 0; i < LEFT_ROWS && leftScroll + i < carried.size(); i++) {
                    CarriedGun cg = carried.get(leftScroll + i);
                    int ry = 66 + i * 34;
                    boolean sel = cg.invSlot == selectedInvSlot;
                    HitRect hr = new HitRect("pick_carried", 22, ry, 178, 31, cg.invSlot, 0);
                    hitRects.add(hr);
                    boolean over = hr.contains(vx, vy);
                    ArsenalRarity rar = WeaponTierClassifier.rarityOfWeapon(cg.stack);
                    int rarCol = rarityColor(rar);
                    g.fill(22, ry, 200, ry + 31, sel ? 0x6628435A : (over ? 0x3828435A : 0x44121C24));
                    g.fill(22, ry, 25, ry + 31, rarCol);
                    drawSharpOutline(g, 22, ry, 178, 31, sel ? TEXT_BRIGHT : (over ? 0x88FFFFFF : RULE_SOFT));
                    g.renderItem(cg.stack, 28, ry + 7);
                    String nm = clipText(cg.stack.getHoverName().getString(), 124);
                    g.drawString(font, nm, 48, ry + 5, TEXT_BRIGHT, false);
                    int curN = ProgressionComponents.getWeaponRank(cg.stack);
                    int maxN = WeaponPerkRegistry.getTotalUnlockableNodes(cg.stack, ((DestinyGunItem) cg.stack.getItem()).spec);
                    String meta = (cg.invSlot < 9 ? "Hotbar " + (cg.invSlot + 1) : "Slot " + cg.invSlot) + " • " + curN + "/" + maxN + " Nodes";
                    drawScaled(g, meta, 48, ry + 18, 0.72f, rarCol);
                }
            }
            HitRect lp = new HitRect("left_prev", 22, 376, 36, 18, 0, 0);
            HitRect ln = new HitRect("left_next", 164, 376, 36, 18, 0, 0);
            hitRects.add(lp);
            hitRects.add(ln);
            drawForgeButton(g, "‹", 22, 376, 36, 18, D1_PERK_BLUE, false, leftScroll > 0, lp.contains(vx, vy));
            drawForgeButton(g, "›", 164, 376, 36, 18, D1_PERK_BLUE, false, leftScroll + LEFT_ROWS < carried.size(), ln.contains(vx, vy));
            String pg = carried.isEmpty() ? "0 / 0" : ((leftScroll + 1) + "–" + Math.min(leftScroll + LEFT_ROWS, carried.size()) + " / " + carried.size());
            drawCentered(g, pg, 111, 381, TEXT_SUB);
        } else {
            int totalSpecs = WeaponSpec.ALL.length;
            int maxOff = Math.max(0, totalSpecs - (LEFT_ROWS - 1));
            leftScroll = Math.clamp(leftScroll, 0, maxOff);
            for (int i = 0; i < LEFT_ROWS - 1 && leftScroll + i < totalSpecs; i++) {
                int wIdx = leftScroll + i;
                WeaponSpec ws = WeaponSpec.ALL[wIdx];
                ItemStack preview = ModRegistries.createWeaponStackByIndex(wIdx);
                ArsenalRarity rar = WeaponTierClassifier.rarityOfWeapon(preview);
                int rarCol = rarityColor(rar);
                int ry = 66 + i * 34;
                boolean sel = wIdx == selectedSpawnIndex;
                HitRect hr = new HitRect("pick_spawn", 22, ry, 178, 31, wIdx, 0);
                hitRects.add(hr);
                boolean over = hr.contains(vx, vy);
                g.fill(22, ry, 200, ry + 31, sel ? 0x66443818 : (over ? 0x38443818 : 0x44121C24));
                g.fill(22, ry, 25, ry + 31, rarCol);
                drawSharpOutline(g, 22, ry, 178, 31, sel ? D1_EXOTIC_GOLD : (over ? 0x88FFFFFF : RULE_SOFT));
                g.renderItem(preview, 28, ry + 7);
                g.drawString(font, clipText(preview.getHoverName().getString(), 124), 48, ry + 5, TEXT_BRIGHT, false);
                drawScaled(g, rar.label.toUpperCase(Locale.ROOT) + " • " + ws.frameLabel, 48, ry + 18, 0.66f, rarCol);
            }
            HitRect spawnBtn = new HitRect("do_spawn", 22, 342, 178, 26, selectedSpawnIndex, 0);
            hitRects.add(spawnBtn);
            drawForgeButton(g, "+ ACQUIRE WEAPON", 22, 342, 178, 26,
                    D1_EXOTIC_GOLD, true, true, spawnBtn.contains(vx, vy));

            HitRect lp = new HitRect("left_prev", 22, 376, 36, 18, 0, 0);
            HitRect ln = new HitRect("left_next", 164, 376, 36, 18, 0, 0);
            hitRects.add(lp);
            hitRects.add(ln);
            drawForgeButton(g, "‹", 22, 376, 36, 18, D1_EXOTIC_GOLD, false, leftScroll > 0, lp.contains(vx, vy));
            drawForgeButton(g, "›", 164, 376, 36, 18, D1_EXOTIC_GOLD, false, leftScroll + (LEFT_ROWS - 1) < totalSpecs, ln.contains(vx, vy));
            String pg = (leftScroll + 1) + "–" + Math.min(leftScroll + LEFT_ROWS - 1, totalSpecs) + " / " + totalSpecs;
            drawCentered(g, pg, 111, 381, TEXT_SUB);
        }

        // 2. Center Stage: 6-Column x 1-4 Row Perk Matrix
        g.fill(212, 34, 522, 416, 0x9E0E1720);
        g.fill(212, 34, 522, 36, D1_PERK_BLUE);
        drawSharpOutline(g, 212, 34, 310, 382, 0x44FFFFFF);

        ItemStack gunStack = activeWeaponStack();
        int hoveredPerkId = 0;
        String hoveredTitle = null;
        String hoveredSub = null;
        int hoveredSubCol = D1_PERK_BLUE;
        String hoveredDesc = null;
        int hoveredAnchorX = 0;
        int hoveredAnchorY = 0;

        if (gunStack.isEmpty() || !(gunStack.getItem() instanceof DestinyGunItem dg)) {
            drawCentered(g, "SELECT OR ACQUIRE A FIREARM", 367, 196, D1_EXOTIC_GOLD);
            drawCentered(g, "Open the Arsenal tab on the left to pull any weapon.", 367, 214, TEXT_SUB);
        } else {
            WeaponSpec spec = dg.spec;
            ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(gunStack);
            int rarCol = rarityColor(rarity);
            var roll = WeaponPerkRegistry.resolveRoll(gunStack, spec);
            int curNodes = ProgressionComponents.getWeaponRank(gunStack);
            int maxNodes = WeaponPerkRegistry.getTotalUnlockableNodes(gunStack, spec);

            g.fill(220, 42, 514, 90, (0x55 << 24) | (rarCol & 0x00FFFFFF));
            drawSharpOutline(g, 220, 42, 294, 48, rarCol);
            g.fill(226, 48, 262, 84, 0xCC0D131A);
            drawSharpOutline(g, 226, 48, 36, 36, TEXT_BRIGHT);
            g.pose().pushPose();
            g.pose().translate(230, 52, 0);
            g.pose().scale(1.75f, 1.75f, 1.0f);
            g.renderItem(gunStack, 0, 0);
            g.pose().popPose();

            String upGunName = clipText(gunStack.getHoverName().getString().toUpperCase(Locale.ROOT), 236);
            g.drawString(font, upGunName, 270, 49, TEXT_BRIGHT, false);
            String subInfo = rarity.label.toUpperCase(Locale.ROOT) + "  •  NODES " + curNodes + " / " + maxNodes
                    + (ProgressionComponents.isExoticAwakened(gunStack) ? "  •  ★ AWAKENED" : "");
            drawScaled(g, subInfo, 270, 63, 0.80f, curNodes >= maxNodes ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);
            String targetBanner = "TARGET SOCKET:  " + WeaponPerkRegistry.getSlotTitle(targetCol) + "  [ROW " + (targetRow + 1) + "]";
            drawScaled(g, targetBanner, 270, 75, 0.78f, TEXT_BRIGHT);

            for (int col = 0; col < 6; col++) {
                int colCenterX = 241 + col * 50;
                boolean isTargetCol = col == targetCol;
                g.fill(colCenterX - 22, 98, colCenterX + 22, 326, isTargetCol ? 0x284684B8 : 0x16000000);
                if (isTargetCol) {
                    g.fill(colCenterX - 22, 98, colCenterX + 22, 100, D1_EXOTIC_GOLD);
                }
                drawScaledCentered(g, COL_SHORT[col], colCenterX, 104, 0.68f, isTargetCol ? D1_EXOTIC_GOLD : TEXT_SUB);

                int depth = roll.columnSize(col);
                int activeRow = roll.selectedRow(col);
                for (int r = 0; r < depth; r++) {
                    int cy = 136 + r * 44;
                    int rad = 16;
                    int pid = roll.perkAt(col, r);
                    boolean isTargetCell = (col == targetCol && r == targetRow);
                    boolean isActiveChoice = (r == activeRow);
                    boolean isUnlocked = WeaponPerkRegistry.isNodeUnlocked(gunStack, spec, col, r);

                    HitRect nodeHit = new HitRect("cell", colCenterX - 18, cy - 18, 36, 36, col, r);
                    hitRects.add(nodeHit);
                    boolean overNode = nodeHit.contains(vx, vy);

                    if (isTargetCell) {
                        drawCircleRing(g, colCenterX, cy, rad + 4, D1_EXOTIC_GOLD, 36);
                        drawCircleRing(g, colCenterX, cy, rad + 3, D1_EXOTIC_GOLD, 36);
                    } else if (overNode) {
                        drawCircleRing(g, colCenterX, cy, rad + 3, TEXT_BRIGHT, 32);
                    }

                    int fill = isActiveChoice
                            ? (isMinorExoticPerk(pid) ? 0xDD8C701B : D1_PERK_BLUE)
                            : (isUnlocked ? 0xCC1B2B38 : 0x8810161C);
                    int ring = isActiveChoice ? TEXT_BRIGHT : (isUnlocked ? D1_UPGRADE_GREEN : 0x55FFFFFF);
                    drawFilledCircle(g, colCenterX, cy, rad, fill);
                    drawCircleRing(g, colCenterX, cy, rad, ring, 32);
                    drawPerkIcon(g, pid, gunStack, col + 1, r, colCenterX, cy, 20, isUnlocked ? 0xFFFFFFFF : 0x88B0BCC8);

                    if (overNode) {
                        hoveredPerkId = pid;
                        hoveredTitle = WeaponPerkRegistry.getPerkName(pid).toUpperCase(Locale.ROOT);
                        hoveredSub = COL_SHORT[col] + " ROW " + (r + 1)
                                + (isActiveChoice ? " • EQUIPPED" : (isUnlocked ? " • UNLOCKED" : " • LOCKED"))
                                + "  (Right-Click to Equip)";
                        hoveredSubCol = isTargetCell ? D1_EXOTIC_GOLD : (isActiveChoice ? D1_UPGRADE_GREEN : TEXT_SUB);
                        hoveredDesc = WeaponPerkRegistry.getPerkDesc(pid);
                        hoveredAnchorX = colCenterX;
                        hoveredAnchorY = cy;
                    }
                }

                HitRect addRowBtn = new HitRect("col_add_row", colCenterX - 20, 304, 19, 18, col, 0);
                HitRect remRowBtn = new HitRect("col_rem_row", colCenterX + 1, 304, 19, 18, col, 0);
                hitRects.add(addRowBtn);
                hitRects.add(remRowBtn);
                drawForgeButton(g, "+", colCenterX - 20, 304, 19, 18, D1_UPGRADE_GREEN, false, depth < 4, addRowBtn.contains(vx, vy));
                drawForgeButton(g, "-", colCenterX + 1, 304, 19, 18, D1_STAT_LOSS, false, depth > 1, remRowBtn.contains(vx, vy));
            }

            int curCellPerk = roll.perkAt(targetCol, Math.min(targetRow, roll.columnSize(targetCol) - 1));
            String editHint = "SOCKET " + COL_SHORT[targetCol] + " R" + (targetRow + 1) + ":  "
                    + WeaponPerkRegistry.getPerkName(curCellPerk) + "  •  Select any perk on the right";
            g.drawString(font, clipText(editHint, 294), 220, 334, D1_EXOTIC_GOLD, false);

            HitRect maxBtn = new HitRect("op_max", 220, 350, 143, 26, 1, 0);
            HitRect rstBtn = new HitRect("op_reset", 371, 350, 143, 26, 0, 0);
            HitRect rndBtn = new HitRect("op_rand", 220, 382, 143, 26, 3, 0);
            HitRect exmBtn = new HitRect("open_examine", 371, 382, 143, 26, 0, 0);
            hitRects.add(maxBtn);
            hitRects.add(rstBtn);
            hitRects.add(rndBtn);
            hitRects.add(exmBtn);

            drawForgeButton(g, "★ UNLOCK ALL & AWAKEN", 220, 350, 143, 26, D1_EXOTIC_GOLD, curNodes < maxNodes, true, maxBtn.contains(vx, vy));
            drawForgeButton(g, "RESET NODE XP", 371, 350, 143, 26, D1_PERK_BLUE, false, true, rstBtn.contains(vx, vy));
            drawForgeButton(g, "REROLL ALL COLUMNS", 220, 382, 143, 26, 0xFF9B6ED8, false, true, rndBtn.contains(vx, vy));
            drawForgeButton(g, "EXAMINE WEAPON", 371, 382, 143, 26, D1_UPGRADE_GREEN, false, true, exmBtn.contains(vx, vy));
        }

        // 3. Right Panel: 83-Perk Archive
        g.fill(530, 34, 782, 416, 0xAA0E161E);
        g.fill(530, 34, 782, 36, D1_UPGRADE_GREEN);
        drawSharpOutline(g, 530, 34, 252, 382, 0x44FFFFFF);

        g.drawString(font, "WEAPON PERK ARCHIVE", 538, 42, TEXT_BRIGHT, false);

        for (int f = 0; f < FILTER_LABELS.length; f++) {
            int fx = 536 + (f % 4) * 61;
            int fy = 55 + (f / 4) * 18;
            int fw = (f == 6) ? 118 : 58;
            HitRect fHit = new HitRect("filter", fx, fy, fw, 16, f, 0);
            hitRects.add(fHit);
            drawForgeButton(g, FILTER_LABELS[f], fx, fy, fw, 16,
                    perkFilter == f ? D1_EXOTIC_GOLD : D1_PERK_BLUE, perkFilter == f, true, fHit.contains(vx, vy));
        }

        List<Integer> perks = filteredPerks();
        int maxPalOff = Math.max(0, ((perks.size() - 1) / PALETTE_COLS) * PALETTE_COLS - (PALETTE_ROWS - 1) * PALETTE_COLS);
        paletteScroll = Math.clamp(paletteScroll, 0, maxPalOff);

        boolean canApply = !gunStack.isEmpty();
        for (int i = 0; i < PALETTE_PAGE && paletteScroll + i < perks.size(); i++) {
            int pid = perks.get(paletteScroll + i);
            int c = i % PALETTE_COLS;
            int r = i / PALETTE_COLS;
            int px = 536 + c * 121;
            int py = 96 + r * 40;
            int pw = 118;
            int ph = 36;

            HitRect pHit = new HitRect("apply_perk", px, py, pw, ph, pid, 0);
            hitRects.add(pHit);
            boolean over = pHit.contains(vx, vy);
            int acc = categoryAccent(pid);

            g.fill(px, py, px + pw, py + ph, over && canApply ? 0x662B455C : 0x48121B24);
            g.fill(px, py, px + 3, py + ph, acc);
            drawSharpOutline(g, px, py, pw, ph, over && canApply ? TEXT_BRIGHT : (isMinorExoticPerk(pid) ? 0x88CEAE33 : RULE_SOFT));

            drawFilledCircle(g, px + 16, py + 18, 11, 0xCC162430);
            drawCircleRing(g, px + 16, py + 18, 11, acc, 24);
            drawPerkIcon(g, pid, gunStack, 2, 0, px + 16, py + 18, 15, 0xFFFFFFFF);

            String pName = clipText(WeaponPerkRegistry.getPerkName(pid), 84);
            drawScaled(g, pName, px + 31, py + 6, 0.80f, TEXT_BRIGHT);
            drawScaled(g, categoryShort(pid), px + 31, py + 20, 0.66f, acc);

            if (over) {
                hoveredPerkId = pid;
                hoveredTitle = WeaponPerkRegistry.getPerkName(pid).toUpperCase(Locale.ROOT);
                hoveredSub = categoryShort(pid) + "  •  CLICK TO SOCKET IN " + COL_SHORT[targetCol] + " ROW " + (targetRow + 1);
                hoveredSubCol = acc;
                hoveredDesc = WeaponPerkRegistry.getPerkDesc(pid);
                hoveredAnchorX = px + 20;
                hoveredAnchorY = py + 18;
            }
        }

        HitRect pp = new HitRect("pal_prev", 536, 382, 42, 22, 0, 0);
        HitRect pn = new HitRect("pal_next", 734, 382, 42, 22, 0, 0);
        hitRects.add(pp);
        hitRects.add(pn);
        drawForgeButton(g, "‹", 536, 382, 42, 22, D1_PERK_BLUE, false, paletteScroll > 0, pp.contains(vx, vy));
        drawForgeButton(g, "›", 734, 382, 42, 22, D1_PERK_BLUE, false, paletteScroll + PALETTE_PAGE < perks.size(), pn.contains(vx, vy));
        String palPg = (perks.isEmpty() ? 0 : paletteScroll + 1) + "–" + Math.min(paletteScroll + PALETTE_PAGE, perks.size()) + " OF " + perks.size();
        drawCentered(g, palPg, 656, 389, TEXT_SUB);

        // 4. Footer Bar & Tooltip
        g.fill(0, 424, VW, VH, FOOTER_BLACK);
        g.drawString(font, "ARCHITECT'S PERK FORGE  •  ALL SIX EQUIPPED SOCKETS APPLY IN COMBAT",
                18, 433, D1_EXOTIC_GOLD, false);
        String keys = "[L-Click] Socket   [R-Click] Equip Row   [V] 64x/16x   [Esc] Close";
        g.drawString(font, keys, 784 - font.width(keys), 433, TEXT_BRIGHT, false);

        if (hoveredPerkId > 0 && hoveredTitle != null) {
            DestinyUiTextures.drawD1Tooltip(g, font, hoveredTitle, hoveredSub, hoveredSubCol,
                    hoveredDesc, hoveredAnchorX, hoveredAnchorY, 16);
        }

        g.pose().popPose();
    }

    private void drawForgeButton(GuiGraphics g, String label, int x, int y, int w, int h,
                                 int accent, boolean activeSel, boolean enabled, boolean hovered) {
        int fill = !enabled ? 0x14FFFFFF
                : (activeSel ? ((0x68 << 24) | (accent & 0x00FFFFFF))
                : (hovered ? ((0x52 << 24) | (accent & 0x00FFFFFF)) : 0x2A14202B));
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 2, y + h, enabled ? accent : RULE_SOFT);
        drawSharpOutline(g, x, y, w, h, (activeSel || hovered) && enabled ? TEXT_BRIGHT : (enabled ? 0x58FFFFFF : RULE_SOFT));
        float sc = font.width(label) > w - 8 ? Math.max(0.66f, (w - 8) / (float) Math.max(1, font.width(label))) : 0.82f;
        drawScaledCentered(g, label, x + w / 2, y + (h - Math.round(8 * sc)) / 2, sc, enabled ? TEXT_BRIGHT : TEXT_MUTED);
    }

    private void drawScaled(GuiGraphics g, String text, float x, float y, float s, int col) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1.0f);
        g.drawString(font, text, 0, 0, col, false);
        g.pose().popPose();
    }

    private void drawScaledCentered(GuiGraphics g, String text, int cx, int y, float s, int col) {
        g.pose().pushPose();
        g.pose().translate(cx - (font.width(text) * s) / 2.0f, y, 0);
        g.pose().scale(s, s, 1.0f);
        g.drawString(font, text, 0, 0, col, false);
        g.pose().popPose();
    }

    private void drawCentered(GuiGraphics g, String text, int cx, int y, int col) {
        g.drawString(font, text, cx - font.width(text) / 2, y, col, false);
    }

    private String clipText(String s, int maxPx) {
        if (font.width(s) <= maxPx) return s;
        return font.plainSubstrByWidth(s, Math.max(8, maxPx - font.width("…"))) + "…";
    }

    private static int rarityColor(ArsenalRarity r) {
        return switch (r) {
            case COMMON -> D1_COMMON_CREAM;
            case UNCOMMON -> D1_UNCOMMON_GREEN;
            case RARE -> D1_RARE_BLUE;
            case LEGENDARY -> D1_LEGENDARY_PURPLE;
            case EXOTIC -> D1_EXOTIC_GOLD;
        };
    }

    private void sendForgePerkPacket(int socket, int row, int opMode, int perkId) {
        if (selectedInvSlot < 0) return;
        int packed = (socket & 0xF) | ((row & 0xF) << 4) | ((opMode & 0xF) << 8);
        PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                ProgressionPayloads.ACTION_CREATIVE_SET_PERK, selectedInvSlot, packed, perkId, ""));
    }

    private void sendSandboxOp(int mode, int weaponIdx) {
        PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                ProgressionPayloads.ACTION_CREATIVE_SANDBOX_OP, selectedInvSlot, mode, weaponIdx, ""));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double vx = (mx - ox) / scale;
        double vy = (my - oy) / scale;
        for (HitRect hr : hitRects) {
            if (!hr.contains(vx, vy)) continue;
            switch (hr.id) {
                case "iconstyle" -> {
                    HudConfig.toggleIconArtStyle();
                    return true;
                }
                case "close" -> {
                    onClose();
                    return true;
                }
                case "mode_carried" -> {
                    spawnCatalogMode = false;
                    leftScroll = 0;
                    return true;
                }
                case "mode_spawn" -> {
                    spawnCatalogMode = true;
                    leftScroll = 0;
                    return true;
                }
                case "pick_carried" -> {
                    selectedInvSlot = hr.paramA;
                    ensureValidCarriedSelection();
                    return true;
                }
                case "pick_spawn" -> {
                    selectedSpawnIndex = hr.paramA;
                    if (button == 1) {
                        sendSandboxOp(2, selectedSpawnIndex);
                        spawnCatalogMode = false;
                    }
                    return true;
                }
                case "do_spawn" -> {
                    sendSandboxOp(2, selectedSpawnIndex);
                    spawnCatalogMode = false;
                    leftScroll = 0;
                    return true;
                }
                case "left_prev" -> {
                    leftScroll = Math.max(0, leftScroll - (spawnCatalogMode ? (LEFT_ROWS - 1) : LEFT_ROWS));
                    return true;
                }
                case "left_next" -> {
                    leftScroll += (spawnCatalogMode ? (LEFT_ROWS - 1) : LEFT_ROWS);
                    return true;
                }
                case "cell" -> {
                    targetCol = hr.paramA;
                    targetRow = hr.paramB;
                    if (button == 1 && selectedInvSlot >= 0) {
                        PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                                ProgressionPayloads.ACTION_SELECT_PERK_ROW, selectedInvSlot, targetCol, targetRow, ""));
                    }
                    return true;
                }
                case "col_add_row" -> {
                    targetCol = hr.paramA;
                    sendForgePerkPacket(hr.paramA, 0, 1, 0);
                    ItemStack st = activeWeaponStack();
                    if (st.getItem() instanceof DestinyGunItem dg) {
                        targetRow = Math.min(3, WeaponPerkRegistry.resolveRoll(st, dg.spec).columnSize(hr.paramA));
                    }
                    return true;
                }
                case "col_rem_row" -> {
                    targetCol = hr.paramA;
                    sendForgePerkPacket(hr.paramA, 0, 2, 0);
                    targetRow = Math.max(0, targetRow - 1);
                    return true;
                }
                case "op_max" -> {
                    if (selectedInvSlot >= 0) sendSandboxOp(1, 0);
                    return true;
                }
                case "op_reset" -> {
                    if (selectedInvSlot >= 0) sendSandboxOp(0, 0);
                    return true;
                }
                case "op_rand" -> {
                    if (selectedInvSlot >= 0) sendSandboxOp(3, 0);
                    return true;
                }
                case "open_examine" -> {
                    if (selectedInvSlot >= 0 && minecraft != null) {
                        WeaponExamineScreen.openForPlayer(this, selectedInvSlot);
                    }
                    return true;
                }
                case "filter" -> {
                    perkFilter = hr.paramA;
                    paletteScroll = 0;
                    return true;
                }
                case "apply_perk" -> {
                    if (selectedInvSlot >= 0) {
                        sendForgePerkPacket(targetCol, targetRow, 0, hr.paramA);
                        ItemStack st = activeWeaponStack();
                        if (button == 1 && st.getItem() instanceof DestinyGunItem dg) {
                            int depth = WeaponPerkRegistry.resolveRoll(st, dg.spec).columnSize(targetCol);
                            if (targetRow + 1 < depth) targetRow++;
                            else { targetCol = (targetCol + 1) % 6; targetRow = 0; }
                        }
                    }
                    return true;
                }
                case "pal_prev" -> {
                    paletteScroll = Math.max(0, paletteScroll - PALETTE_PAGE);
                    return true;
                }
                case "pal_next" -> {
                    paletteScroll += PALETTE_PAGE;
                    return true;
                }
                default -> {}
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy == 0) return false;
        double vx = (mx - ox) / scale;
        if (vx < 208) {
            leftScroll = Math.max(0, leftScroll + (dy > 0 ? -2 : 2));
            return true;
        }
        if (vx >= 528) {
            paletteScroll = Math.max(0, paletteScroll + (dy > 0 ? -PALETTE_COLS * 2 : PALETTE_COLS * 2));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_V) {
            HudConfig.toggleIconArtStyle();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
