package com.jax.destiny2mc.weapon;

import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.marathon.MarathonWeapons;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Six validated, persistent sockets governed by Ageless Arsenal 8.0 Rank 0-30 Node Progression
 * and Polarization PinnedNodes (Zero Deterministic "Red Border" Trait Crafting).
 */
public class WeaponPerkRegistry {
    public static final int SLOT_COUNT = 6;
    public static final int[] POOLS = LegacyWeaponPerks.POOLS;
    public static boolean jsonLoaded = true;
    private static final String[] TITLES = {"BARREL", "MAGAZINE", "TRAIT 1", "TRAIT 2", "MASTERWORK", "MOD"};
    private static final int[] REQUIRED_RANKS = {3, 5, 10, 15, 20, 25};

    public static void ensureJsonLoaded() {
        LegacyWeaponPerks.ensureJsonLoaded();
    }

    public static String getSlotKey(int s) {
        return "d2_pk" + s;
    }

    public static String getSlotTitle(int s) {
        return s >= 0 && s < 6 ? TITLES[s] : "UNKNOWN";
    }

    public static String getSlotTitle(WeaponSpec w, int s) {
        if (MarathonWeapons.isMarathon(w)) {
            return MarathonWeapons.socketTitle(w, s);
        }
        return getSlotTitle(s);
    }

    public static int requiredRankForSlot(int s) {
        return s >= 0 && s < REQUIRED_RANKS.length ? REQUIRED_RANKS[s] : 0;
    }

    public static boolean isSlotPinned(ItemStack st, int slot) {
        if (st == null || st.isEmpty()) return false;
        String prefix = slot + ":";
        for (String pin : ProgressionComponents.getPinnedNodes(st)) {
            if (pin.startsWith(prefix)) return true;
        }
        return false;
    }

    public static boolean isSlotActiveAtCurrentRank(ItemStack st, int slot) {
        if (st == null || st.isEmpty()) return true;
        return isSlotPinned(st, slot) || ProgressionComponents.getWeaponRank(st) >= requiredRankForSlot(slot);
    }

    public static int optionCount(int slot) {
        return slot >= 4 && slot < 6 ? 5 : slot >= 0 && slot < 4 ? 4 : 0;
    }

    public static int getPoolOption(int w, int s, int o) {
        if (w < 0 || w >= WeaponSpec.ALL.length || s < 0 || s >= 6 || o < 0 || o >= optionCount(s)) return 0;
        return s < 4 ? LegacyWeaponPerks.getPoolOption(w, s, o) : (s == 4 ? 500 : 600) + o;
    }

    public static boolean isValidPerkForWeapon(int w, int s, int p) {
        if (w < 0 || w >= WeaponSpec.ALL.length || s < 0 || s >= 6) return false;
        for (int i = 0; i < optionCount(s); i++) if (getPoolOption(w, s, i) == p) return true;
        return false;
    }

    public static int getStoredPerk(ItemStack st, WeaponSpec sp, int s) {
        int def = getPoolOption(sp.index, s, 0);
        int v = st == null ? def : GunDataHelper.getInt(st, getSlotKey(s), def);
        return isValidPerkForWeapon(sp.index, s, v) ? v : def;
    }

    public static int getActivePerk(ItemStack st, WeaponSpec sp, int s) {
        if (st != null && !isSlotActiveAtCurrentRank(st, s)) {
            return s == 4 ? 500 : (s == 5 ? 600 : 0);
        }
        return getStoredPerk(st, sp, s);
    }

    public static void setActivePerk(ItemStack st, WeaponSpec sp, int s, int p) {
        if (st == null || !isValidPerkForWeapon(sp.index, s, p)) return;
        GunDataHelper.setInt(st, getSlotKey(s), p);
        int mag = GunDataHelper.getInt(st, "d2_mag", sp.magSize);
        GunDataHelper.setInt(st, "d2_mag", Math.max(0, Math.min(mag, getEffectiveMagSize(st, sp))));
    }

    public static String getPerkName(WeaponSpec w, int p) {
        if (MarathonWeapons.isMarathon(w)) {
            String mn = MarathonWeapons.perkName(w, p);
            if (mn != null) return mn;
        }
        return getPerkName(p);
    }

    public static String getPerkName(int p) {
        String mn = MarathonWeapons.perkName(p);
        if (mn != null) return mn;
        return switch (p) {
            case 500 -> "Factory finish";
            case 501 -> "Range masterwork";
            case 502 -> "Stability masterwork";
            case 503 -> "Reload masterwork";
            case 504 -> "Accuracy masterwork";
            case 600 -> "Empty mod socket";
            case 601 -> "Targeting adjuster";
            case 602 -> "Backup mag";
            case 603 -> "Counterbalance stock";
            case 604 -> "Major spec";
            default -> LegacyWeaponPerks.getPerkName(p);
        };
    }

    public static String getPerkDesc(int p) {
        String md = MarathonWeapons.perkDesc(p);
        if (md != null) return md;
        return switch (p) {
            case 500, 600 -> "No additional modifier. Existing weapon traits remain active.";
            case 501 -> "Increases effective range by 10%.";
            case 502 -> "Reduces vertical and horizontal recoil by 12%.";
            case 503 -> "Reduces reload time by 12%.";
            case 504 -> "Reduces hip-fire and aimed spread by 12%.";
            case 601 -> "Reduces aimed spread by a further 15%.";
            case 602 -> "Adds 15% magazine capacity, rounded up; at least one round.";
            case 603 -> "Reduces horizontal recoil by a further 20%.";
            case 604 -> "Deals 8% more damage to targets with at least 40 maximum health.";
            default -> LegacyWeaponPerks.getPerkDesc(p);
        };
    }

    private static boolean has(ItemStack s, WeaponSpec w, int p) {
        return getActivePerk(s, w, p < 600 ? 4 : 5) == p;
    }

    private static boolean hasGilded(ItemStack s, String statName) {
        if (s == null || s.isEmpty()) return false;
        Optional<String> g = ProgressionComponents.getGildedStat(s);
        return g.isPresent() && statName.equalsIgnoreCase(g.get());
    }

    public static int getEffectiveMagSize(ItemStack s, WeaponSpec w) {
        int n = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyMagSize(s, w, w.magSize, getActivePerk(s, w, 1))
                : (isSlotActiveAtCurrentRank(s, 1) ? LegacyWeaponPerks.getEffectiveMagSize(s, w) : w.magSize);
        return n + (has(s, w, 602) ? Math.max(1, (int) Math.ceil(n * .15)) : 0);
    }

    public static float getEffectiveRange(ItemStack s, WeaponSpec w, long t) {
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyRange(s, w, w.range, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t)
                : (isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getEffectiveRange(s, w, t) : w.range);
        return base * (has(s, w, 501) ? 1.1f : 1.0f) * (hasGilded(s, "RANGE") ? 1.10f : 1.0f);
    }

    public static float getEffectiveSpread(ItemStack s, WeaponSpec w, int ads, long t) {
        float raw = ads != 0 ? w.adsSpread : w.hipSpread;
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifySpread(s, w, raw, ads, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2), t)
                : (isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getEffectiveSpread(s, w, ads, t) : raw);
        return base * (has(s, w, 504) ? .88f : 1f) * (ads != 0 && has(s, w, 601) ? .85f : 1f)
                * (hasGilded(s, "HANDLING") ? 0.90f : 1.0f);
    }

    public static float getRecoilPitchMult(ItemStack s, WeaponSpec w) {
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyRecoilPitch(s, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2))
                : (isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getRecoilPitchMult(s, w) : 1.0f);
        return base * (has(s, w, 502) ? .88f : 1f) * (hasGilded(s, "STABILITY") ? 0.88f : 1.0f);
    }

    public static float getRecoilYawMult(ItemStack s, WeaponSpec w) {
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyRecoilYaw(getActivePerk(s, w, 0), getActivePerk(s, w, 1))
                : (isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getRecoilYawMult(s, w) : 1.0f);
        return base * (has(s, w, 502) ? .88f : 1f) * (has(s, w, 603) ? .8f : 1f)
                * (hasGilded(s, "STABILITY") ? 0.88f : 1.0f);
    }

    public static int getEffectiveReloadTicks(ItemStack s, WeaponSpec w, long t) {
        int base = MarathonWeapons.isMarathon(w)
                ? Math.max(10, Math.round(MarathonWeapons.modifyReloadTicks(s, w, w.reloadTicks, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t)))
                : (isSlotActiveAtCurrentRank(s, 1) ? LegacyWeaponPerks.getEffectiveReloadTicks(s, w, t) : w.reloadTicks);
        return Math.max(1, Math.round(base * (has(s, w, 503) ? .88f : 1f) * (hasGilded(s, "HANDLING") ? 0.90f : 1.0f)));
    }

    public static float computeSwappableDamageMult(ItemStack s, WeaponSpec w, LivingEntity e, int crit, long t) {
        float traitMult = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyDamage(s, w, e, crit, getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t)
                : (isSlotActiveAtCurrentRank(s, 2) ? LegacyWeaponPerks.computeSwappableDamageMult(s, w, e, crit, t) : 1.0f);
        return traitMult * (e != null && e.getMaxHealth() >= 40 && has(s, w, 604) ? 1.08f : 1.0f);
    }

    public static void onSwappableReloadComplete(ItemStack s, WeaponSpec w, long t) {
        if (!MarathonWeapons.isMarathon(w) && isSlotActiveAtCurrentRank(s, 2)) {
            LegacyWeaponPerks.onSwappableReloadComplete(s, w, t);
        }
    }

    public static void onSwappableWallHit(ServerLevel l, ServerPlayer p, ItemStack s, WeaponSpec w, Vec3 v) {
        if (!MarathonWeapons.isMarathon(w) && isSlotActiveAtCurrentRank(s, 2)) {
            LegacyWeaponPerks.onSwappableWallHit(l, p, s, w, v);
        }
    }

    public static void onSwappablePostHit(ServerLevel l, ServerPlayer p, ItemStack s, WeaponSpec w, LivingEntity e, Vec3 v, int c, int k, long t) {
        if (MarathonWeapons.isMarathon(w)) {
            MarathonWeapons.onPostHit(l, p, s, w, e, v, c != 0, k != 0,
                    getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t);
            return;
        }
        if (isSlotActiveAtCurrentRank(s, 2)) {
            LegacyWeaponPerks.onSwappablePostHit(l, p, s, w, e, v, c, k, t);
        }
    }

    public static void appendPerkTooltips(ItemStack s, WeaponSpec w, List<Component> out) {
        for (int slot = 0; slot < 6; slot++) {
            boolean unlocked = isSlotActiveAtCurrentRank(s, slot);
            boolean pinned = isSlotPinned(s, slot);
            int stored = getStoredPerk(s, w, slot);
            String statusPrefix = pinned ? "[PINNED] " : (unlocked ? "" : "[R" + requiredRankForSlot(slot) + " LOCKED] ");
            ChatFormatting fmt = !unlocked ? ChatFormatting.DARK_GRAY
                    : (pinned ? ChatFormatting.LIGHT_PURPLE : (slot < 2 ? ChatFormatting.GRAY : slot < 4 ? ChatFormatting.YELLOW : ChatFormatting.AQUA));
            out.add(Component.literal(statusPrefix + getSlotTitle(w, slot) + ": " + getPerkName(w, stored)).withStyle(fmt));
        }
    }

    /**
     * HARD GUARDRAIL #3: Zero Deterministic Workbench Trait Crafting!
     * - Slots 0..3 (Barrel, Mag, Trait 1 / Chip 1, Trait 2 / Chip 2) CANNOT be deterministically crafted ("Red Border" banned).
     *   Instead, selecting a node in Gunsmith toggles its Polarization Pin so it stays active at Rank 0 on Polarization!
     * - Slots 4..5 (Masterwork / Optic & Mod / Core Socket) can be tuned once the weapon reaches Rank 20 / Rank 25 using Glimmer + Mod Components.
     */
    public static void serverTrySocketPerk(ServerPlayer p, int inventorySlot, int socket, int perk) {
        if (p.isSpectator() || inventorySlot < 0 || inventorySlot >= p.getInventory().getContainerSize()) return;
        ItemStack s = p.getInventory().getItem(inventorySlot);
        if (s.isEmpty() || !(s.getItem() instanceof DestinyGunItem gun)) return;
        WeaponSpec w = gun.spec;

        if (socket >= 0 && socket < 4) {
            int currentRolled = getStoredPerk(s, w, socket);
            String pinSpec = socket + ":" + currentRolled;
            GearProgressionEngine.handleServerAction(p, new com.jax.destiny2mc.progression.ProgressionPayloads.ProgressionActionPayload(
                    com.jax.destiny2mc.progression.ProgressionPayloads.ACTION_PIN_NODE, inventorySlot, socket, currentRolled, pinSpec));
            boolean nowPinned = isSlotPinned(p.getInventory().getItem(inventorySlot), socket);
            p.displayClientMessage(Component.literal(
                    (nowPinned ? "Pinned " : "Unpinned ") + getSlotTitle(w, socket) + " [" + getPerkName(w, currentRolled)
                            + "] for Rank 30 Polarization (Traits re-roll via Polarization, never Red-Border crafting).")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }

        if (!isValidPerkForWeapon(w.index, socket, perk) || getStoredPerk(s, w, socket) == perk) return;
        int reqRank = requiredRankForSlot(socket);
        if (!p.isCreative() && ProgressionComponents.getWeaponRank(s) < reqRank && !isSlotPinned(s, socket)) {
            p.displayClientMessage(Component.literal("Reach Weapon Rank " + reqRank + " to unlock " + getSlotTitle(w, socket) + "!").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!p.isCreative() && !PlayerWallet.spend(p, 500, 2, 0, 0)) {
            p.displayClientMessage(Component.literal("Requires 500 Glimmer and 2 Mod Components."), true);
            return;
        }
        ItemStack copy = s.copy();
        setActivePerk(copy, w, socket, perk);
        p.getInventory().setItem(inventorySlot, copy);
        p.getInventory().setChanged();
        p.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "block.smithing_table.use", .9f, 1.35f);
        p.displayClientMessage(Component.literal("Calibrated " + getSlotTitle(w, socket) + ": " + getPerkName(w, perk)), true);
    }
}
