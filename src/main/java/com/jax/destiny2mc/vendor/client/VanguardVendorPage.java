package com.jax.destiny2mc.vendor.client;

import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.vendor.VendorBountyPayloads;
import com.jax.destiny2mc.vendor.VendorBountyState;
import com.jax.destiny2mc.vendor.VendorCatalog;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Destiny 1-Styled Vanguard Quartermaster & Bounty Tracker Page (800x450 virtual canvas):
 * - Matches WeaponExamineScreen's slate-teal atmospheric studio backdrop, concentric SPECTRAL DUST
 *   technical HUD rings, Banshee-44 / Vanguard watermarks, #58FFFFFF horizontal dividers,
 *   sharp 0px #0D1013/#16191D hover tooltip cards, and #000000 solid black control footer.
 * - Left stage: 3x2 D1 Square Bounty Tile Grid (4 Daily Tactical + 2 Weekly Pinnacle) with live
 *   progress bars + full D1 briefing & Accept/Claim button.
 * - Right stage: 5x2 D1 Square Material & Engram Requisition Grid (all 10 Quartermaster offers
 *   visible at once) + inspection readout & Requisition button.
 */
@OnlyIn(Dist.CLIENT)
public final class VanguardVendorPage {
    private int selectedBounty = 0;
    private int selectedOffer = 0;
    private boolean focusStore = false;

    // Bounty 3x2 tile geometry (x=42, y=148)
    private static final int B_START_X = 42, B_START_Y = 148, B_SIZE = 56, B_STEP_X = 68, B_STEP_Y = 68;
    // Quartermaster 5x2 tile geometry (x=422, y=148)
    private static final int Q_START_X = 422, Q_START_Y = 148, Q_SIZE = 54, Q_STEP_X = 68, Q_STEP_Y = 68;

    public void draw(GuiGraphics g, Font font, Player player, double vx, double vy) {
        if (player == null) return;
        List<VendorCatalog.BountySpec> board = VendorBountyState.currentBoard(player);
        Set<String> active = VendorBountyState.activeIds(player);
        Set<String> claimed = VendorBountyState.claimedIds(player);
        int vRank = VendorBountyState.vanguardRank(player);
        int vRep = VendorBountyState.vanguardRep(player);
        int careerLvl = BinderClientState.snapshot().careerLevel();

        // 1. D1 Studio Backdrop + Concentric Technical Rings + Vanguard/Gunsmith Watermarks
        drawStudioCanvas800x450(g, 560, 226, 0x2C4659);
        drawTinted(g, tex("destiny/crest_vanguard.png"), 640, 286, 120, 120, 0x16DCE8F2);
        drawTinted(g, tex("destiny/crest_gunsmith.png"), 276, 152, 92, 92, 0x12DCE8F2);

        // 2. D1 Vendor Identity Header (x=42, y=50..118), mirroring WeaponExamineScreen
        g.fill(42, 50, 82, 90, D1_EXOTIC_GOLD);
        g.fill(44, 52, 80, 88, 0xDD121820);
        drawSharpOutline(g, 42, 50, 40, 40, 0xFFEAEAEA);
        drawTinted(g, tex("banshee_44.png"), 45, 53, 34, 34, 0xFFFFFFFF);

        g.pose().pushPose();
        g.pose().translate(92, 51, 0);
        g.pose().scale(1.65f, 1.65f, 1.0f);
        g.drawString(font, "VANGUARD QUARTERMASTER", 0, 0, TEXT_BRIGHT, false);
        g.pose().popPose();
        g.drawString(font, "TOWER BOUNTY TRACKER & FOUNDRY REQUISITIONS  •  PARACAUSAL LEVEL " + careerLvl,
                92, 72, TEXT_SUB, false);

        // Iconic D1 Rotated 45° Vanguard Reputation Diamond + Circular Progress Ring (x=540, y=70)
        int repCx = 532, repCy = 70;
        drawCircleRing(g, repCx, repCy, 20, 0x38FFFFFF, 40);
        drawProgressArc(g, repCx, repCy, 20, (vRep % 500) / 500.0f, D1_PERK_BLUE);
        drawFilledDiamond(g, repCx, repCy, 15, 0xEE182633, D1_EXOTIC_GOLD);
        drawTinted(g, tex("destiny/emblem_vanguard.png"), repCx - 8, repCy - 8, 16, 16, D1_EXOTIC_GOLD);
        g.drawString(font, "VANGUARD RANK " + vRank, 560, 58, TEXT_BRIGHT, false);
        g.drawString(font, (vRep % 500) + " / 500 REP", 560, 71, D1_PERK_BLUE, false);

        // Sharp 0px D1 Rotate Bounties Button (x=654..768, y=56..84)
        boolean overRefresh = vx >= 654 && vx < 768 && vy >= 56 && vy < 84;
        g.fill(654, 56, 768, 84, overRefresh ? 0x664684B8 : 0x3016222C);
        g.fill(654, 56, 657, 84, D1_PERK_BLUE);
        drawSharpOutline(g, 654, 56, 114, 28, overRefresh ? TEXT_BRIGHT : 0x88FFFFFF);
        String rotLbl = "ROTATE [250G]";
        g.drawString(font, rotLbl, 654 + (114 - font.width(rotLbl)) / 2, 66, TEXT_BRIGHT, false);

        // Full-width D1 Top Divider (OMOLON TEST FR1 rule)
        g.fill(42, 102, 768, 103, DIVIDER);

        // =========================================================================
        // 3. LEFT STAGE: D1 SQUARE BOUNTY TILE GRID (x=42..386)
        // =========================================================================
        drawTinted(g, tex("destiny/emblem_pursuits.png"), 42, 114, 16, 16, D1_EXOTIC_GOLD);
        g.drawString(font, "TACTICAL & PINNACLE BOUNTIES", 62, 118, TEXT_BRIGHT, false);
        String actTag = active.size() + " / 6 ACTIVE";
        g.drawString(font, actTag, 382 - font.width(actTag), 118, active.size() >= 6 ? D1_EXOTIC_GOLD : TEXT_SUB, false);
        g.drawString(font, "Dailies reset every MC Day (20m)  •  Weeklies every 7 Days", 42, 132, TEXT_MUTED, false);

        selectedBounty = Mth.clamp(selectedBounty, 0, Math.max(0, board.size() - 1));
        for (int i = 0; i < board.size(); i++) {
            VendorCatalog.BountySpec b = board.get(i);
            int tx = B_START_X + (i % 3) * B_STEP_X;
            int ty = B_START_Y + (i / 3) * B_STEP_Y;
            boolean sel = !focusStore && i == selectedBounty;
            boolean over = vx >= tx && vx < tx + B_SIZE && vy >= ty && vy < ty + B_SIZE;
            boolean isAct = active.contains(b.id());
            boolean isClm = claimed.contains(b.id());
            int prog = VendorBountyState.progress(player, b.id());
            boolean ready = isAct && (prog >= b.goal() || player.isCreative());

            int accent = isClm ? TEXT_MUTED : (ready ? D1_EXOTIC_GOLD : (isAct ? D1_UPGRADE_GREEN : (b.weekly() ? D1_EXOTIC_GOLD : D1_PERK_BLUE)));
            int bg = isClm ? 0x8810151B : (ready ? 0x55CEAE33 : (b.weekly() ? 0x443D2C16 : 0x66162432));
            g.fill(tx, ty, tx + B_SIZE, ty + B_SIZE, bg);
            g.fill(tx, ty, tx + B_SIZE, ty + 3, accent);

            // Official Bungie Daily/Weekly Bounty Crest inside tile
            drawTinted(g, tex(b.weekly() ? "destiny/bounty_weekly.png" : "destiny/bounty_daily.png"),
                    tx + 6, ty + 6, 44, 44, isClm ? 0x66B8C4CE : 0xEEFFFFFF);

            // Bonus part mini-icon in bottom-right corner of tile
            ItemStack bonus = VendorCatalog.bonusStack(b);
            if (!bonus.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(tx + 36, ty + 35, 10);
                g.pose().scale(0.95f, 0.95f, 1.0f);
                g.renderItem(bonus, 0, 0);
                g.pose().popPose();
            }

            // Sharp D1 tile border + active outer selection reticle
            drawSharpOutline(g, tx, ty, B_SIZE, B_SIZE, (sel || over) ? TEXT_BRIGHT : accent);
            if (sel) {
                drawSharpOutline(g, tx - 2, ty - 2, B_SIZE + 4, B_SIZE + 4, TEXT_BRIGHT);
            }

            // Status pill top-left ("W" or "✓" or "!")
            String corner = isClm ? "✓" : (ready ? "!" : (isAct ? (prog + "/" + b.goal()) : (b.weekly() ? "WK" : "DL")));
            g.pose().pushPose();
            g.pose().translate(tx + 4, ty + 6, 20);
            g.pose().scale(0.72f, 0.72f, 1.0f);
            g.drawString(font, corner, 0, 0, ready ? D1_EXOTIC_GOLD : (isAct ? D1_UPGRADE_GREEN : TEXT_BRIGHT), true);
            g.pose().popPose();

            // Thin D1 progress bar right under each square tile
            g.fill(tx, ty + B_SIZE + 3, tx + B_SIZE, ty + B_SIZE + 7, RULE_SOFT);
            float frac = isClm ? 1f : (isAct ? Mth.clamp(prog / (float) b.goal(), 0f, 1f) : 0f);
            if (frac > 0f) {
                g.fill(tx, ty + B_SIZE + 3, tx + Math.round(B_SIZE * frac), ty + B_SIZE + 7,
                        isClm ? TEXT_MUTED : (ready ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN));
            }
        }

        // Left Stage Divider + Selected Bounty Inspection Block (y=288..410)
        g.fill(42, 288, 386, 289, DIVIDER);
        if (!board.isEmpty()) {
            VendorCatalog.BountySpec b = board.get(selectedBounty);
            boolean isAct = active.contains(b.id());
            boolean isClm = claimed.contains(b.id());
            int prog = VendorBountyState.progress(player, b.id());
            boolean ready = isAct && (prog >= b.goal() || player.isCreative());

            g.drawString(font, trim(font, b.title().toUpperCase(Locale.ROOT), 245), 42, 296, TEXT_BRIGHT, false);
            String kindLbl = (b.weekly() ? "WEEKLY PINNACLE" : "DAILY TACTICAL")
                    + (isClm ? "  •  CLAIMED" : (isAct ? ("  •  PROGRESS " + prog + "/" + b.goal()) : ""));
            g.drawString(font, kindLbl, 42, 309, b.weekly() ? D1_EXOTIC_GOLD : D1_PERK_BLUE, false);

            List<FormattedCharSequence> desc = font.split(Component.literal(b.description()), 340);
            int dy = 324;
            for (int l = 0; l < Math.min(2, desc.size()); l++) {
                g.drawString(font, desc.get(l), 42, dy, 0xFFD8E2EC, false);
                dy += 10;
            }

            String rw = "+" + b.careerXpReward() + " XP  •  +" + b.vanguardRepReward() + " Rep  •  +" + b.glimmerReward() + "G"
                    + (b.shardReward() > 0 ? "  •  +" + b.shardReward() + " LS" : "");
            g.drawString(font, rw, 42, 350, D1_EXOTIC_GOLD, false);
            ItemStack bonus = VendorCatalog.bonusStack(b);
            if (!bonus.isEmpty()) {
                g.drawString(font, "Reward Part: " + bonus.getCount() + "x " + bonus.getHoverName().getString(),
                        42, 363, D1_UPGRADE_GREEN, false);
            }

            String btnLbl = isClm ? "BOUNTY COMPLETED" : (ready ? "CLAIM REWARD" : (isAct ? "TRACKING IN FIELD" : ("ACCEPT BOUNTY [" + (b.weekly() ? "250G" : "100G") + "]")));
            boolean btnEnabled = !isClm && (ready || !isAct);
            boolean overBtn = vx >= 42 && vx < 248 && vy >= 380 && vy < 408;
            int btnFill = !btnEnabled ? 0x16FFFFFF : (ready ? 0x70CEAE33 : (overBtn ? 0x704684B8 : 0x424684B8));
            g.fill(42, 380, 248, 408, btnFill);
            g.fill(42, 380, 45, 408, ready ? D1_EXOTIC_GOLD : (btnEnabled ? D1_PERK_BLUE : RULE_SOFT));
            drawSharpOutline(g, 42, 380, 206, 28, btnEnabled ? TEXT_BRIGHT : RULE_SOFT);
            g.drawString(font, btnLbl, 42 + (206 - font.width(btnLbl)) / 2, 390, btnEnabled ? TEXT_BRIGHT : TEXT_MUTED, false);
        }

        // Vertical Center Hairline
        g.fill(402, 114, 403, 408, RULE_SOFT);

        // =========================================================================
        // 4. RIGHT STAGE: 5x2 D1 SQUARE QUARTERMASTER REQUISITION GRID (x=422..768)
        // =========================================================================
        drawTinted(g, tex("destiny/emblem_strike.png"), 422, 114, 16, 16, D1_PERK_BLUE);
        g.drawString(font, "QUARTERMASTER REQUISITIONS", 442, 118, TEXT_BRIGHT, false);
        g.drawString(font, "Foundry Calibration, Engrams, Cores & Field Munitions", 422, 132, TEXT_MUTED, false);

        List<VendorCatalog.ShopOffer> offers = VendorCatalog.SHOP_OFFERS;
        selectedOffer = Mth.clamp(selectedOffer, 0, offers.size() - 1);
        for (int idx = 0; idx < Math.min(10, offers.size()); idx++) {
            VendorCatalog.ShopOffer o = offers.get(idx);
            int tx = Q_START_X + (idx % 5) * Q_STEP_X;
            int ty = Q_START_Y + (idx / 5) * Q_STEP_Y;
            boolean sel = focusStore && idx == selectedOffer;
            boolean isChosen = idx == selectedOffer;
            boolean over = vx >= tx && vx < tx + Q_SIZE && vy >= ty && vy < ty + Q_SIZE;
            boolean rankOk = player.isCreative() || vRank >= o.requiredVanguardRank();

            int rarityCol = offerAccentColor(o);
            g.fill(tx, ty, tx + Q_SIZE, ty + Q_SIZE, rankOk ? 0x7814202B : 0x88101418);
            g.fill(tx, ty, tx + Q_SIZE, ty + 4, rankOk ? rarityCol : D1_STAT_LOSS);

            g.pose().pushPose();
            g.pose().translate(tx + 11, ty + 12, 10);
            g.pose().scale(2.0f, 2.0f, 1.0f);
            g.renderItem(o.iconStack(), 0, 0);
            g.pose().popPose();

            if (o.resultCount() > 1) {
                String cnt = "x" + o.resultCount();
                g.drawString(font, cnt, tx + Q_SIZE - font.width(cnt) - 4, ty + Q_SIZE - 11, TEXT_BRIGHT, true);
            }
            if (!rankOk) {
                g.pose().pushPose();
                g.pose().translate(tx + 4, ty + 7, 20);
                g.pose().scale(0.72f, 0.72f, 1.0f);
                g.drawString(font, "R" + o.requiredVanguardRank(), 0, 0, D1_STAT_LOSS, true);
                g.pose().popPose();
            }

            drawSharpOutline(g, tx, ty, Q_SIZE, Q_SIZE, (sel || over || isChosen) ? TEXT_BRIGHT : rarityCol);
            if (isChosen) {
                drawSharpOutline(g, tx - 2, ty - 2, Q_SIZE + 4, Q_SIZE + 4, sel ? D1_EXOTIC_GOLD : TEXT_BRIGHT);
            }
        }

        // Right Stage Divider + Selected Requisition Inspection Block (y=288..410)
        g.fill(422, 288, 768, 289, DIVIDER);
        VendorCatalog.ShopOffer selOff = offers.get(selectedOffer);
        boolean rankOk = player.isCreative() || vRank >= selOff.requiredVanguardRank();
        boolean canBuy = player.isCreative() || (rankOk
                && PlayerWallet.glimmer(player) >= selOff.glimmerCost()
                && PlayerWallet.modComponents(player) >= selOff.modCompCost()
                && PlayerWallet.legendaryShards(player) >= selOff.shardCost()
                && PlayerWallet.enhancementCores(player) >= selOff.coreCost());

        g.drawString(font, selOff.title().toUpperCase(Locale.ROOT), 422, 296, TEXT_BRIGHT, false);
        String reqRankStr = "REQ. VANGUARD RANK " + selOff.requiredVanguardRank()
                + (rankOk ? "  •  AUTHORIZED" : "  •  RANK LOCKED");
        g.drawString(font, reqRankStr, 422, 309, rankOk ? D1_UPGRADE_GREEN : D1_STAT_LOSS, false);

        List<FormattedCharSequence> subLines = font.split(Component.literal(selOff.subtitle()), 340);
        int sdy = 324;
        for (int l = 0; l < Math.min(2, subLines.size()); l++) {
            g.drawString(font, subLines.get(l), 422, sdy, 0xFFD8E2EC, false);
            sdy += 10;
        }
        g.drawString(font, "Requisition Cost:  " + costSummary(selOff), 422, 352, canBuy ? D1_EXOTIC_GOLD : D1_STAT_LOSS, false);

        boolean overBuy = vx >= 422 && vx < 628 && vy >= 380 && vy < 408;
        g.fill(422, 380, 628, 408, canBuy ? (overBuy ? 0x7068B868 : 0x4468B868) : 0x16FFFFFF);
        g.fill(422, 380, 425, 408, canBuy ? D1_UPGRADE_GREEN : RULE_SOFT);
        drawSharpOutline(g, 422, 380, 206, 28, canBuy ? TEXT_BRIGHT : RULE_SOFT);
        String buyLbl = !rankOk ? ("REQUIRES RANK " + selOff.requiredVanguardRank()) : (canBuy ? "REQUISITION SUPPLY" : "INSUFFICIENT WALLET");
        g.drawString(font, buyLbl, 422 + (206 - font.width(buyLbl)) / 2, 390, canBuy ? TEXT_BRIGHT : TEXT_MUTED, false);

        // Watermark bottom-right above black footer (matches OMOLON watermark in WeaponExamineScreen)
        g.pose().pushPose();
        String wm = "VANGUARD";
        g.pose().translate(768 - font.width(wm) * 1.35f, 392, 0);
        g.pose().scale(1.35f, 1.35f, 1.0f);
        g.drawString(font, wm, 0, 0, 0x30DCE8F2, false);
        g.pose().popPose();

        // 5. Solid #000000 D1 Bottom Control Bar (y=424..450)
        g.fill(0, 424, 800, 450, FOOTER_BLACK);
        String wallet = String.format("GLIMMER %d   •   MOD COMP %d   •   SHARDS %d   •   CORES %d",
                PlayerWallet.glimmer(player), PlayerWallet.modComponents(player),
                PlayerWallet.legendaryShards(player), PlayerWallet.enhancementCores(player));
        g.drawString(font, wallet, 20, 433, D1_EXOTIC_GOLD, false);
        String prompts = "[Click] Inspect   [Enter] Accept/Claim/Buy   [R] Rotate   [Tab] Foundry   [Esc] Dismiss";
        g.drawString(font, prompts, 784 - font.width(prompts), 433, TEXT_BRIGHT, false);
    }

    /** Renders sharp 0px D1 hover tooltip card when hovering any Bounty or Quartermaster tile! */
    public void drawTooltips(GuiGraphics g, Font font, Player player, double vx, double vy) {
        if (player == null) return;
        List<VendorCatalog.BountySpec> board = VendorBountyState.currentBoard(player);
        Set<String> active = VendorBountyState.activeIds(player);
        Set<String> claimed = VendorBountyState.claimedIds(player);

        for (int i = 0; i < board.size(); i++) {
            int tx = B_START_X + (i % 3) * B_STEP_X;
            int ty = B_START_Y + (i / 3) * B_STEP_Y;
            if (vx >= tx && vx < tx + B_SIZE && vy >= ty && vy < ty + B_SIZE) {
                VendorCatalog.BountySpec b = board.get(i);
                boolean isAct = active.contains(b.id());
                boolean isClm = claimed.contains(b.id());
                int prog = VendorBountyState.progress(player, b.id());
                boolean ready = isAct && prog >= b.goal();
                String status = isClm ? "COMPLETED TODAY"
                        : (ready ? "COMPLETE  •  CLICK TO CLAIM!"
                        : (isAct ? ("ACTIVE  •  " + prog + " / " + b.goal())
                        : ((b.weekly() ? "WEEKLY PINNACLE  •  250G" : "DAILY TACTICAL  •  100G"))));
                int stCol = ready ? D1_EXOTIC_GOLD : (isAct ? D1_UPGRADE_GREEN : 0xFF84C2F5);
                String body = b.description() + "  Rewards: +" + b.careerXpReward() + " XP, +" + b.glimmerReward() + "G.";
                DestinyUiTextures.drawD1Tooltip(g, font, b.title().toUpperCase(Locale.ROOT), status, stCol,
                        body, tx + B_SIZE / 2, ty + B_SIZE / 2, B_SIZE / 2);
                return;
            }
        }

        List<VendorCatalog.ShopOffer> offers = VendorCatalog.SHOP_OFFERS;
        int vRank = VendorBountyState.vanguardRank(player);
        for (int idx = 0; idx < Math.min(10, offers.size()); idx++) {
            int tx = Q_START_X + (idx % 5) * Q_STEP_X;
            int ty = Q_START_Y + (idx / 5) * Q_STEP_Y;
            if (vx >= tx && vx < tx + Q_SIZE && vy >= ty && vy < ty + Q_SIZE) {
                VendorCatalog.ShopOffer o = offers.get(idx);
                boolean rankOk = player.isCreative() || vRank >= o.requiredVanguardRank();
                String status = "COST: " + costSummary(o) + "  •  REQ RANK " + o.requiredVanguardRank();
                DestinyUiTextures.drawD1Tooltip(g, font, o.title().toUpperCase(Locale.ROOT), status,
                        rankOk ? D1_UPGRADE_GREEN : D1_STAT_LOSS,
                        o.subtitle(), tx + Q_SIZE / 2, ty + Q_SIZE / 2, Q_SIZE / 2);
                return;
            }
        }
    }

    public boolean click(double vx, double vy, Player player) {
        if (player == null) return false;
        if (vx >= 654 && vx < 768 && vy >= 56 && vy < 84) {
            PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                    VendorBountyPayloads.ACT_REFRESH_DAILY, 0, ""));
            return true;
        }
        List<VendorCatalog.BountySpec> board = VendorBountyState.currentBoard(player);
        for (int i = 0; i < board.size(); i++) {
            int tx = B_START_X + (i % 3) * B_STEP_X;
            int ty = B_START_Y + (i / 3) * B_STEP_Y;
            if (vx >= tx && vx < tx + B_SIZE && vy >= ty && vy < ty + B_SIZE) {
                if (selectedBounty == i && !focusStore) {
                    triggerSelectedBounty(player, board.get(i));
                } else {
                    selectedBounty = i;
                    focusStore = false;
                }
                return true;
            }
        }
        if (!board.isEmpty() && vx >= 42 && vx < 248 && vy >= 380 && vy < 408) {
            focusStore = false;
            triggerSelectedBounty(player, board.get(selectedBounty));
            return true;
        }

        List<VendorCatalog.ShopOffer> offers = VendorCatalog.SHOP_OFFERS;
        for (int idx = 0; idx < Math.min(10, offers.size()); idx++) {
            int tx = Q_START_X + (idx % 5) * Q_STEP_X;
            int ty = Q_START_Y + (idx / 5) * Q_STEP_Y;
            if (vx >= tx && vx < tx + Q_SIZE && vy >= ty && vy < ty + Q_SIZE) {
                if (selectedOffer == idx && focusStore) {
                    PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                            VendorBountyPayloads.ACT_BUY_OFFER, offers.get(idx).id(), ""));
                } else {
                    selectedOffer = idx;
                    focusStore = true;
                }
                return true;
            }
        }
        if (vx >= 422 && vx < 628 && vy >= 380 && vy < 408) {
            focusStore = true;
            PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                    VendorBountyPayloads.ACT_BUY_OFFER, offers.get(selectedOffer).id(), ""));
            return true;
        }
        return false;
    }

    public boolean key(int key, Player player) {
        if (key == GLFW.GLFW_KEY_R) {
            PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                    VendorBountyPayloads.ACT_REFRESH_DAILY, 0, ""));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (focusStore) {
                PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                        VendorBountyPayloads.ACT_BUY_OFFER, VendorCatalog.SHOP_OFFERS.get(selectedOffer).id(), ""));
            } else {
                List<VendorCatalog.BountySpec> board = VendorBountyState.currentBoard(player);
                if (!board.isEmpty()) triggerSelectedBounty(player, board.get(selectedBounty));
            }
            return true;
        }
        return false;
    }

    private static void triggerSelectedBounty(Player player, VendorCatalog.BountySpec b) {
        boolean isAct = VendorBountyState.activeIds(player).contains(b.id());
        int prog = VendorBountyState.progress(player, b.id());
        if (isAct && (prog >= b.goal() || player.isCreative())) {
            PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                    VendorBountyPayloads.ACT_CLAIM_BOUNTY, 0, b.id()));
        } else if (!isAct && !VendorBountyState.claimedIds(player).contains(b.id())) {
            PacketDistributor.sendToServer(new VendorBountyPayloads.VendorActionPayload(
                    VendorBountyPayloads.ACT_ACCEPT_BOUNTY, 0, b.id()));
        }
    }

    public boolean scroll(double vx, double vy, double dy) {
        if (dy == 0) return false;
        int step = dy > 0 ? -1 : 1;
        if (vx < 402) {
            focusStore = false;
            selectedBounty = Mth.clamp(selectedBounty + step, 0, 5);
        } else {
            focusStore = true;
            selectedOffer = Mth.clamp(selectedOffer + step, 0, VendorCatalog.SHOP_OFFERS.size() - 1);
        }
        return true;
    }

    private static int offerAccentColor(VendorCatalog.ShopOffer o) {
        return switch (o.id()) {
            case 5, 8 -> D1_EXOTIC_GOLD;
            case 7, 9 -> D1_LEGENDARY_PURPLE;
            case 0, 4, 6 -> D1_RARE_BLUE;
            default -> D1_UNCOMMON_GREEN;
        };
    }

    private static String costSummary(VendorCatalog.ShopOffer o) {
        StringBuilder sb = new StringBuilder();
        if (o.glimmerCost() > 0) sb.append(o.glimmerCost()).append("G");
        if (o.modCompCost() > 0) sb.append(sb.isEmpty() ? "" : " + ").append(o.modCompCost()).append(" MC");
        if (o.shardCost() > 0) sb.append(sb.isEmpty() ? "" : " + ").append(o.shardCost()).append(" LS");
        if (o.coreCost() > 0) sb.append(sb.isEmpty() ? "" : " + ").append(o.coreCost()).append(" EC");
        return sb.toString();
    }

    private static String trim(Font f, String s, int maxW) {
        if (f.width(s) <= maxW) return s;
        String t = s;
        while (!t.isEmpty() && f.width(t + "...") > maxW) t = t.substring(0, t.length() - 1);
        return t + "...";
    }
}
