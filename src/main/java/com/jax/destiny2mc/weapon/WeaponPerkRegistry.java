package com.jax.destiny2mc.weapon;

import com.jax.destiny2mc.ageless.materials.AgelessPerkPools;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.ProgressionPayloads;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Six validated, persistent perk columns governed by authentic Destiny 1 Node-by-Node Leveling:
 * - Lower tiers (Common / Uncommon / Rare) roll 1-2 distinct perks per column.
 * - Legendary, SIVA & Exotic tiers roll 2-4 distinct perks per column.
 * - Leveling unlocks nodes strictly row-by-row (0..depth-1) down Column 1, then Column 2, repeating
 *   across all 6 columns (plus the Exotic Signature node at the end on Exotics), so a gun has
 *   exactly as many levels as it has unlockable perks!
 * - Foundry Reroll resets ONE WHOLE VERTICAL COLUMN at a time (`rerollSingleColumn`).
 */
public class WeaponPerkRegistry {
    public static final int SLOT_COUNT = 6;
    public static final int[] POOLS = LegacyWeaponPerks.POOLS;
    public static boolean jsonLoaded = true;
    private static final String[] TITLES = {"BARREL", "MAGAZINE", "TRAIT 1", "TRAIT 2", "MASTERWORK", "MOD"};

    public static void ensureJsonLoaded() {
        LegacyWeaponPerks.ensureJsonLoaded();
    }

    public static String getSlotKey(int s) {
        return "d2_pk" + s;
    }

    public static String getSlotTitle(int s) {
        return s >= 0 && s < 6 ? TITLES[s] : "UNKNOWN";
    }

    public static boolean isSlotPinned(ItemStack st, int slot) {
        if (st == null || st.isEmpty()) return false;
        String prefix = slot + ":";
        for (String pin : ProgressionComponents.getPinnedNodes(st)) {
            if (pin.startsWith(prefix)) return true;
        }
        return false;
    }

    /**
     * Sequential 0-based D1 node index for `(slot, row)`:
     * Steps row-by-row (`0 .. columnSize(slot)-1`) inside each column, then advances to the next column!
     */
    public static int nodeSequentialIndex(ProgressionComponents.WeaponPerkRollData roll, int slot, int row) {
        int idx = 0;
        for (int c = 0; c < slot && c < SLOT_COUNT; c++) {
            idx += roll.columnSize(c);
        }
        return idx + Math.clamp(row, 0, Math.max(0, roll.columnSize(slot) - 1));
    }

    /** Total unlockable D1 nodes on this weapon (all rolled perk nodes across columns 0..5 + 1 Exotic Signature node if Exotic). */
    public static int getTotalUnlockableNodes(ItemStack st, WeaponSpec sp) {
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        return getTotalUnlockableNodesWithRoll(st, roll);
    }

    public static int getTotalUnlockableNodesWithRoll(ItemStack st, ProgressionComponents.WeaponPerkRollData roll) {
        int base = roll.totalPerkNodes();
        if (st != null && !st.isEmpty() && WeaponTierClassifier.EXOTIC_SPECS.containsKey(WeaponTierClassifier.itemId(st))) {
            base += 1;
        }
        return Math.max(1, base);
    }

    /** Human-readable name of the 1-based node `nodeOneBased` (`1..totalNodes`) for D1 unlock toasts! */
    public static String describeNodeOneBased(ItemStack st, WeaponSpec sp, int nodeOneBased) {
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        int targetIdx = Math.max(0, nodeOneBased - 1);
        int cursor = 0;
        for (int s = 0; s < SLOT_COUNT; s++) {
            int depth = roll.columnSize(s);
            if (targetIdx < cursor + depth) {
                int r = targetIdx - cursor;
                return getPerkName(roll.perkAt(s, r)) + " (" + getSlotTitle(s) + ")";
            }
            cursor += depth;
        }
        if (st != null) {
            WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(WeaponTierClassifier.itemId(st));
            if (ex != null) return ex.r20Title() + " (EXOTIC SIGNATURE)";
        }
        return "Mastery Node";
    }

    /** True if specific `(slot, row)` perk circle has been unlocked by D1 node progression (or column is Pinned). */
    public static boolean isNodeUnlocked(ItemStack st, WeaponSpec sp, int slot, int row) {
        if (st == null || st.isEmpty()) return true;
        if (isSlotPinned(st, slot)) return true;
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        int unlockedNodes = ProgressionComponents.getWeaponRank(st);
        return unlockedNodes > nodeSequentialIndex(roll, slot, row);
    }

    /** True if at least Row 0 of `slot` has been unlocked (or `slot` is Pinned). */
    public static boolean isSlotActiveAtCurrentRank(ItemStack st, int slot) {
        if (st == null || st.isEmpty()) return true;
        if (isSlotPinned(st, slot)) return true;
        WeaponSpec sp = (st.getItem() instanceof DestinyGunItem dg) ? dg.spec : null;
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        int unlockedNodes = ProgressionComponents.getWeaponRank(st);
        return unlockedNodes > nodeSequentialIndex(roll, slot, 0);
    }

    /** Required 1-based node count (`1..totalNodes`) needed to unlock `(slot, row)`. */
    public static int requiredNodeNumber(ItemStack st, WeaponSpec sp, int slot, int row) {
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        return nodeSequentialIndex(roll, slot, row) + 1;
    }

    public static int requiredRankForSlot(int s) {
        return s + 1;
    }

    /**
     * Determines how many perk options roll in `slot` for a weapon's rarity:
     * - Lower tiers (COMMON, UNCOMMON, RARE): 1-2 options per column.
     * - Legendary & above (LEGENDARY, SIVA, EXOTIC): 2-4 options per column.
     */
    public static int rollColumnDepth(ArsenalRarity rarity, boolean isSiva, int slot, RandomSource rng) {
        return switch (rarity) {
            case COMMON -> (slot == 0) ? (1 + rng.nextInt(2)) : (rng.nextFloat() < 0.35f ? 2 : 1);
            case UNCOMMON -> 1 + rng.nextInt(2);
            case RARE -> (slot < 3) ? (rng.nextFloat() < 0.72f ? 2 : 1) : (1 + rng.nextInt(2));
            case LEGENDARY -> {
                if (isSiva && slot < 4) yield 3 + rng.nextInt(2); // 3-4 on SIVA traits/barrels!
                yield slot < 4 ? (2 + rng.nextInt(3)) : (2 + rng.nextInt(2)); // 2-4 options!
            }
            case EXOTIC -> slot < 4 ? (2 + rng.nextInt(3)) : (2 + rng.nextInt(2)); // 2-4 options!
        };
    }

    private static int deterministicColumnDepth(ArsenalRarity rarity, boolean isSiva, int weaponIdx, int slot) {
        int h = Math.abs(weaponIdx * 37 + slot * 13 + 7);
        return switch (rarity) {
            case COMMON -> (slot == 0 || h % 3 == 0) ? 2 : 1;
            case UNCOMMON -> (h % 2 == 0) ? 2 : 1;
            case RARE -> (slot < 3 || h % 2 == 0) ? 2 : 1;
            case LEGENDARY -> isSiva && slot < 4 ? (3 + (h % 2)) : (slot < 4 ? (2 + (h % 3)) : (2 + (h % 2)));
            case EXOTIC -> slot < 4 ? (2 + (h % 3)) : (2 + (h % 2));
        };
    }

    /**
     * Builds the curated expanded perk pool for a specific weapon & socket (10-12 distinct perks per column!),
     * combining the weapon's 4 base signature perks with archetype-, element-, and Minor-Exotic-matched perks.
     */
    public static List<Integer> expandedPoolForWeapon(int weaponIdx, int slot) {
        if (weaponIdx < 0 || weaponIdx >= WeaponSpec.ALL.length || slot < 0 || slot >= SLOT_COUNT) {
            return List.of();
        }
        WeaponSpec sp = WeaponSpec.ALL[weaponIdx];
        if (slot == 4) {
            return List.of(500, 501, 502, 503, 504, 505, 506, 507);
        }
        if (slot == 5) {
            return List.of(600, 601, 602, 603, 604, 605, 606, 607, 608);
        }

        Set<Integer> pool = new LinkedHashSet<>();
        for (int o = 0; o < 4; o++) {
            int base = weaponIdx >= 52
                    ? AgelessPerkPools.option(sp.id, slot, o)
                    : LegacyWeaponPerks.getPoolOption(weaponIdx, slot, o);
            if (base > 0) pool.add(base);
        }

        switch (slot) {
            case 0 -> {
                pool.add(107);
                pool.add(109);
                if (sp.archetype == 1 || sp.archetype == 3) {
                    pool.add(110);
                    pool.add(111);
                } else {
                    pool.add(108);
                    pool.add(112);
                }
            }
            case 1 -> {
                pool.add(207);
                pool.add(208);
                pool.add(209);
                pool.add(210);
                pool.add(211);
                if (sp.fullAuto || sp.archetype == 3 || sp.archetype == 0) {
                    pool.add(212);
                } else {
                    pool.add(214);
                }
                if (sp.element > 0) pool.add(213);
            }
            case 2 -> {
                pool.add(307);
                pool.add(308);
                pool.add(309);
                pool.add(311);
                pool.add(312);
                pool.add(313);
                pool.add(315);
                pool.add(316);
                pool.add(318);
                pool.add(320);
                if (sp.element == 1 || sp.element == 0) pool.add(310);
                if (sp.element == 4) pool.add(314);
                if (sp.archetype == 2 || sp.archetype == 5 || sp.archetype == 1) {
                    pool.add(317);
                    pool.add(319);
                }
            }
            case 3 -> {
                pool.add(413);
                pool.add(414);
                pool.add(418);
                pool.add(419);
                pool.add(421);
                if (sp.fullAuto || sp.burstCount > 1 || sp.archetype == 0) {
                    pool.add(415);
                    pool.add(416);
                }
                if (sp.usesSpecialAmmo || sp.archetype >= 4) {
                    pool.add(420);
                }
                switch (sp.element) {
                    case 1 -> { pool.add(407); pool.add(417); pool.add(420); }
                    case 2 -> { pool.add(408); pool.add(409); }
                    case 3 -> { pool.add(410); pool.add(419); }
                    case 4 -> pool.add(411);
                    case 5 -> { pool.add(412); pool.add(422); }
                    default -> { pool.add(417); pool.add(422); }
                }
            }
            default -> {}
        }
        return List.copyOf(pool);
    }

    public static int optionCount(int slot) {
        return slot == 4 ? 8 : slot == 5 ? 9 : (slot >= 0 && slot < 4 ? 12 : 0);
    }

    public static int optionCountForWeapon(int weaponIdx, int slot) {
        return expandedPoolForWeapon(weaponIdx, slot).size();
    }

    public static int getPoolOption(int w, int s, int o) {
        List<Integer> pool = expandedPoolForWeapon(w, s);
        if (pool.isEmpty() || o < 0) return 0;
        return pool.get(o % pool.size());
    }

    public static boolean isValidPerkForWeapon(int w, int s, int p) {
        if (w < 0 || w >= WeaponSpec.ALL.length || s < 0 || s >= 6) return false;
        if (s == 0) return p >= 101 && p <= 112;
        if (s == 1) return p >= 201 && p <= 214;
        if (s == 2) return p >= 301 && p <= 320;
        if (s == 3) return p >= 401 && p <= 422;
        if (s == 4) return p >= 500 && p <= 507;
        return p >= 600 && p <= 608;
    }

    private static List<Integer> pickDistinctColumnOptions(int weaponIndex, int slot, int depth,
                                                           List<Integer> avoidFirst, int seedFirstPerk,
                                                           RandomSource rng) {
        List<Integer> pool = expandedPoolForWeapon(weaponIndex, slot);
        List<Integer> fresh = new ArrayList<>();
        List<Integer> fallback = new ArrayList<>();
        for (int p : pool) {
            if (slot >= 4 && (p == 500 || p == 600)) continue;
            if (avoidFirst != null && avoidFirst.contains(p)) {
                if (!fallback.contains(p)) fallback.add(p);
            } else {
                if (!fresh.contains(p)) fresh.add(p);
            }
        }
        shuffleInPlace(fresh, rng);
        shuffleInPlace(fallback, rng);

        List<Integer> out = new ArrayList<>(Math.max(1, depth));
        if (seedFirstPerk > 0 && isValidPerkForWeapon(weaponIndex, slot, seedFirstPerk)
                && seedFirstPerk != 500 && seedFirstPerk != 600) {
            out.add(seedFirstPerk);
        }
        for (int p : fresh) {
            if (out.size() >= depth) break;
            if (!out.contains(p)) out.add(p);
        }
        for (int p : fallback) {
            if (out.size() >= depth) break;
            if (!out.contains(p)) out.add(p);
        }
        if (out.isEmpty()) {
            out.add(slot == 4 ? 501 : (slot == 5 ? 601 : (101 + slot * 100)));
        }
        return List.copyOf(out);
    }

    private static void shuffleInPlace(List<Integer> list, RandomSource rng) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = list.get(i);
            list.set(i, list.get(j));
            list.set(j, tmp);
        }
    }

    /** Ensures a DestinyGunItem has a persistent 6-column variable-depth perk matrix on the server. */
    public static void ensureDualRollInitialized(ItemStack st, WeaponSpec sp, RandomSource rng) {
        if (st == null || st.isEmpty() || sp == null) return;
        Optional<ProgressionComponents.WeaponPerkRollData> existing = ProgressionComponents.getWeaponPerkRoll(st);
        if (existing.isPresent() && existing.get().columns().size() == SLOT_COUNT) {
            return;
        }
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(st);
        boolean siva = WeaponTierClassifier.isSivaWeapon(st);
        List<List<Integer>> cols = new ArrayList<>(SLOT_COUNT);
        for (int s = 0; s < SLOT_COUNT; s++) {
            int depth = rollColumnDepth(rarity, siva, s, rng);
            int rawStored = GunDataHelper.getInt(st, getSlotKey(s), -1);
            cols.add(pickDistinctColumnOptions(sp.index, s, depth, null, rawStored, rng));
        }
        ProgressionComponents.WeaponPerkRollData roll = new ProgressionComponents.WeaponPerkRollData(cols, 0);
        ItemStack copy = st.copy();
        copy.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), roll);
        syncStoredPerksToRoll(copy, sp, roll);
        st.applyComponents(copy.getComponentsPatch());
    }

    /** Freshly rolls variable-depth (1-2 on lower tiers, 2-4 on Legendary+) columns on a newly minted weapon. */
    public static void initializeFreshDualRoll(ItemStack st, RandomSource rng) {
        if (st == null || !(st.getItem() instanceof DestinyGunItem gun)) return;
        WeaponSpec sp = gun.spec;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(st);
        boolean siva = WeaponTierClassifier.isSivaWeapon(st);
        List<List<Integer>> cols = new ArrayList<>(SLOT_COUNT);
        for (int s = 0; s < SLOT_COUNT; s++) {
            int depth = rollColumnDepth(rarity, siva, s, rng);
            cols.add(pickDistinctColumnOptions(sp.index, s, depth, null, -1, rng));
        }
        ProgressionComponents.WeaponPerkRollData roll = new ProgressionComponents.WeaponPerkRollData(cols, 0);
        st.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), roll);
        syncStoredPerksToRoll(st, sp, roll);
    }

    /**
     * Foundry Single-Column Reroll:
     * Re-rolls ONE WHOLE VERTICAL COLUMN (`targetSocket` in `0..5`) with `1-2` options (lower tiers)
     * or `2-4` options (Legendary/SIVA/Exotic), leaving the other 5 columns 100% untouched!
     */
    public static void rerollSingleColumn(ItemStack copy, WeaponSpec sp, int targetSocket, RandomSource rng) {
        int sock = Math.clamp(targetSocket, 0, SLOT_COUNT - 1);
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(copy);
        boolean siva = WeaponTierClassifier.isSivaWeapon(copy);
        ProgressionComponents.WeaponPerkRollData current = resolveRoll(copy, sp);
        int depth = rollColumnDepth(rarity, siva, sock, rng);
        List<Integer> nextCol = pickDistinctColumnOptions(sp.index, sock, depth, current.column(sock), -1, rng);
        ProgressionComponents.WeaponPerkRollData updated = current.withColumn(sock, nextCol, 0);
        copy.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), updated);
        syncStoredPerksToRoll(copy, sp, updated);

        long xp = ProgressionComponents.getWeaponXp(copy);
        int maxNodes = getTotalUnlockableNodesWithRoll(copy, updated);
        int nextUnlocked = GearProgressionEngine.computeDestinyUnlockedNodes(xp, rarity, maxNodes);
        copy.set(ProgressionComponents.WEAPON_RANK.get(), nextUnlocked);
    }

    /** Used during Max-Node Polarization to re-roll all unpinned columns while keeping pinned columns intact. */
    public static void rerollUnpinnedColumns(ItemStack copy, WeaponSpec sp, RandomSource rng, Set<Integer> pinnedSockets) {
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(copy);
        boolean siva = WeaponTierClassifier.isSivaWeapon(copy);
        ProgressionComponents.WeaponPerkRollData current = resolveRoll(copy, sp);
        ProgressionComponents.WeaponPerkRollData updated = current;
        for (int s = 0; s < SLOT_COUNT; s++) {
            if (pinnedSockets != null && pinnedSockets.contains(s)) continue;
            int depth = rollColumnDepth(rarity, siva, s, rng);
            List<Integer> nextCol = pickDistinctColumnOptions(sp.index, s, depth, current.column(s), -1, rng);
            updated = updated.withColumn(s, nextCol, 0);
        }
        copy.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), updated);
        syncStoredPerksToRoll(copy, sp, updated);
    }

    public static void rerollUnpinnedDualRows(ItemStack copy, WeaponSpec sp, RandomSource rng, Set<Integer> pinnedSockets) {
        rerollUnpinnedColumns(copy, sp, rng, pinnedSockets);
    }

    /** Passive inventory tick for carried/held perks (Reconstruction, Perpetual Motion, Scout's Compass). */
    public static void onWeaponInventoryTick(ItemStack st, WeaponSpec sp, Level level, Entity holder, boolean selected) {
        if (level.isClientSide() || !(holder instanceof ServerPlayer player) || st.isEmpty()) return;
        long now = level.getGameTime();
        int t1 = getActivePerk(st, sp, 2);

        if (t1 == 308 && now % 40L == 0L) {
            int baseCap = getEffectiveMagSize(st, sp);
            int maxOver = Math.max(baseCap + 1, Math.round(baseCap * 1.5f));
            int curMag = CleanroomProfileResolver.isCleanroomGun(st)
                    ? GunStateAccess.getOrInit(st, player).magazineAmmo()
                    : GunDataHelper.getMag(st, sp);
            if (curMag < maxOver) {
                topUpMagazine(player, st, sp, Math.max(1, baseCap / 10), maxOver);
            }
        }

        if (!selected) return;

        if (t1 == 307) {
            boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.0025 || player.isSprinting();
            if (moving && now % 20L == 0L) {
                int run = Math.min(6, GunDataHelper.getInt(st, "d2_pm_sec", 0) + 1);
                GunDataHelper.setInt(st, "d2_pm_sec", run);
                GunDataHelper.setInt(st, "d2_pm_stk", run >= 5 ? 2 : (run >= 2 ? 1 : 0));
                GunDataHelper.setLong(st, "d2_pm_exp", now + 45L);
            } else if (!moving && now % 20L == 0L) {
                GunDataHelper.setInt(st, "d2_pm_sec", 0);
            }
        }

        if (t1 == 319 && now % 20L == 0L) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, false, false, true));
        }
    }

    public static void topUpMagazine(ServerPlayer player, ItemStack st, WeaponSpec sp, int addRounds, int maxCap) {
        if (st == null || st.isEmpty() || addRounds <= 0) return;
        int nextLegacy = Math.min(maxCap, GunDataHelper.getMag(st, sp) + addRounds);
        GunDataHelper.setInt(st, "d2_mag", nextLegacy);
        if (player != null && CleanroomProfileResolver.isCleanroomGun(st)) {
            GunStateAccess.updateHeld(player, st, p -> p.withMagazine(Math.min(maxCap, p.magazineAmmo() + addRounds), true));
        }
    }

    public static float getRpmMultiplier(ItemStack st, WeaponSpec w, long now) {
        float m = 1.0f;
        if (isSlotActiveAtCurrentRank(st, 1) && getActivePerk(st, w, 1) == 212) {
            m *= 1.10f;
        }
        if (isSlotActiveAtCurrentRank(st, 3)) {
            int t2 = getActivePerk(st, w, 3);
            if (t2 == 415 && GunDataHelper.getLong(st, "d2_desp_rk") > now) {
                m *= 1.25f;
            } else if (t2 == 416 && GunDataHelper.getLong(st, "d2_ons_exp") > now) {
                int stk = Math.clamp(GunDataHelper.getInt(st, "d2_ons_stk", 0), 0, 3);
                if (stk == 1) m *= 1.12f;
                else if (stk == 2) m *= 1.22f;
                else if (stk >= 3) m *= 1.32f;
            }
        }
        if (has(st, w, 506)) {
            m *= 1.08f;
        }
        return m;
    }

    public static float getChargeDurationMultiplier(ItemStack st, WeaponSpec w) {
        return has(st, w, 506) ? 0.90f : 1.0f;
    }

    public static int getBonusPierce(ItemStack st, WeaponSpec w) {
        if (!isSlotActiveAtCurrentRank(st, 1)) return 0;
        int mag = getActivePerk(st, w, 1);
        return (mag == 209 || mag == 211) ? 1 : 0;
    }

    /** Resolves a deterministic 6-column variable-depth roll even on client preview stacks before first server tick. */
    public static ProgressionComponents.WeaponPerkRollData resolveRoll(ItemStack st, WeaponSpec sp) {
        if (st != null && !st.isEmpty()) {
            Optional<ProgressionComponents.WeaponPerkRollData> opt = ProgressionComponents.getWeaponPerkRoll(st);
            if (opt.isPresent() && opt.get().columns().size() == SLOT_COUNT) {
                return opt.get();
            }
        }
        int w = sp != null ? sp.index : 0;
        ArsenalRarity rarity = (st != null && !st.isEmpty()) ? WeaponTierClassifier.rarityOfWeapon(st)
                : (sp != null && sp.isExotic ? ArsenalRarity.EXOTIC : ArsenalRarity.LEGENDARY);
        boolean siva = st != null && !st.isEmpty() && WeaponTierClassifier.isSivaWeapon(st);
        List<List<Integer>> cols = new ArrayList<>(SLOT_COUNT);
        for (int s = 0; s < SLOT_COUNT; s++) {
            int depth = deterministicColumnDepth(rarity, siva, w, s);
            List<Integer> pool = expandedPoolForWeapon(w, s);
            List<Integer> col = new ArrayList<>(depth);
            int seed = st != null ? GunDataHelper.getInt(st, getSlotKey(s), -1) : -1;
            if (seed > 0 && isValidPerkForWeapon(w, s, seed) && seed != 500 && seed != 600) {
                col.add(seed);
            }
            int count = pool.size();
            for (int step = 0; step < count && col.size() < depth; step++) {
                int cand = pool.get((w * 5 + s * 3 + step * 2) % count);
                if (cand == 500 || cand == 600 || col.contains(cand)) continue;
                col.add(cand);
            }
            if (col.isEmpty()) col.add(s == 4 ? 501 : (s == 5 ? 601 : (101 + s * 100)));
            cols.add(List.copyOf(col));
        }
        return new ProgressionComponents.WeaponPerkRollData(cols, 0);
    }

    public static int getRowPerk(ItemStack st, WeaponSpec sp, int slot, int row) {
        if (slot < 0 || slot >= SLOT_COUNT) return 0;
        return resolveRoll(st, sp).perkAt(slot, row);
    }

    public static int getSelectedRow(ItemStack st, WeaponSpec sp, int slot) {
        return resolveRoll(st, sp).selectedRow(slot);
    }

    public static void syncStoredPerksToRoll(ItemStack st, WeaponSpec sp, ProgressionComponents.WeaponPerkRollData roll) {
        if (st == null || sp == null || roll == null) return;
        for (int s = 0; s < SLOT_COUNT; s++) {
            int chosen = roll.activeChoice(s);
            if (isValidPerkForWeapon(sp.index, s, chosen)) {
                GunDataHelper.setInt(st, getSlotKey(s), chosen);
            }
        }
        int mag = GunDataHelper.getInt(st, "d2_mag", sp.magSize);
        int cap = Math.round(getEffectiveMagSize(st, sp) * 1.8f);
        GunDataHelper.setInt(st, "d2_mag", Math.max(0, Math.min(mag, cap)));
    }

    /** Free, instant toggle between any unlocked row (`0..3`) inside a weapon's column! */
    public static void serverSelectPerkRow(ServerPlayer player, int inventorySlot, int socket, int row) {
        if (player == null || player.isSpectator() || socket < 0 || socket >= SLOT_COUNT) return;
        if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(inventorySlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof DestinyGunItem gun)) return;
        WeaponSpec spec = gun.spec;

        ensureDualRollInitialized(stack, spec, player.getRandom());
        ProgressionComponents.WeaponPerkRollData current = resolveRoll(stack, spec);
        int clampedRow = Math.clamp(row, 0, Math.max(0, current.columnSize(socket) - 1));

        if (!player.isCreative() && !isNodeUnlocked(stack, spec, socket, clampedRow)) {
            int reqNode = requiredNodeNumber(stack, spec, socket, clampedRow);
            player.displayClientMessage(Component.literal(
                    "Level this weapon to Node " + reqNode + "/" + getTotalUnlockableNodes(stack, spec)
                            + " to unlock " + getPerkName(current.perkAt(socket, clampedRow)) + "!")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        ProgressionComponents.WeaponPerkRollData next = current.withSelectedRow(socket, clampedRow);
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), next);
        syncStoredPerksToRoll(copy, spec, next);
        player.getInventory().setItem(inventorySlot, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();

        int chosenPerk = next.activeChoice(socket);
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "ui.button.click", 0.65f, 1.35f);
        player.displayClientMessage(Component.literal(
                getSlotTitle(socket) + " -> " + getPerkName(chosenPerk) + " [ROW " + (clampedRow + 1) + "]")
                .withStyle(ChatFormatting.AQUA), true);
    }

    public static int getStoredPerk(ItemStack st, WeaponSpec sp, int s) {
        if (st != null && !st.isEmpty() && s >= 0 && s < SLOT_COUNT) {
            Optional<ProgressionComponents.WeaponPerkRollData> opt = ProgressionComponents.getWeaponPerkRoll(st);
            if (opt.isPresent() && opt.get().columns().size() == SLOT_COUNT) {
                int p = opt.get().activeChoice(s);
                if (isValidPerkForWeapon(sp.index, s, p)) return p;
            }
        }
        int def = getPoolOption(sp.index, s, 0);
        int v = st == null ? def : GunDataHelper.getInt(st, getSlotKey(s), def);
        return isValidPerkForWeapon(sp.index, s, v) ? v : def;
    }

    public static int getActivePerk(ItemStack st, WeaponSpec sp, int s) {
        if (st != null && !isSlotActiveAtCurrentRank(st, s)) {
            return s == 4 ? 500 : (s == 5 ? 600 : 0);
        }
        if (st != null && !st.isEmpty() && s >= 0 && s < SLOT_COUNT) {
            ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
            int selRow = roll.selectedRow(s);
            int useRow = isNodeUnlocked(st, sp, s, selRow) ? selRow : 0;
            int p = roll.perkAt(s, useRow);
            if (isValidPerkForWeapon(sp.index, s, p)) return p;
        }
        return getStoredPerk(st, sp, s);
    }

    public static void setActivePerk(ItemStack st, WeaponSpec sp, int s, int p) {
        if (st == null || !isValidPerkForWeapon(sp.index, s, p)) return;
        GunDataHelper.setInt(st, getSlotKey(s), p);
        Optional<ProgressionComponents.WeaponPerkRollData> opt = ProgressionComponents.getWeaponPerkRoll(st);
        if (opt.isPresent() && opt.get().columns().size() == SLOT_COUNT && s >= 0 && s < SLOT_COUNT) {
            var roll = opt.get();
            List<Integer> col = new ArrayList<>(roll.column(s));
            int idx = col.indexOf(p);
            if (idx >= 0) {
                st.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), roll.withSelectedRow(s, idx));
            } else {
                col.set(roll.selectedRow(s), p);
                st.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), roll.withColumn(s, col, roll.selectedRow(s)));
            }
        }
        int mag = GunDataHelper.getInt(st, "d2_mag", sp.magSize);
        GunDataHelper.setInt(st, "d2_mag", Math.max(0, Math.min(mag, getEffectiveMagSize(st, sp))));
    }

    public static String getPerkName(int p) {
        return LegacyWeaponPerks.getPerkName(p);
    }

    public static String getPerkDesc(int p) {
        return LegacyWeaponPerks.getPerkDesc(p);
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
        int n = isSlotActiveAtCurrentRank(s, 1) ? LegacyWeaponPerks.getEffectiveMagSize(s, w) : w.magSize;
        return n + (has(s, w, 602) ? Math.max(1, (int) Math.ceil(n * .15)) : 0);
    }

    public static float getEffectiveRange(ItemStack s, WeaponSpec w, long t) {
        float base = isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getEffectiveRange(s, w, t) : w.range;
        return base * (has(s, w, 501) ? 1.1f : 1.0f) * (hasGilded(s, "RANGE") ? 1.10f : 1.0f);
    }

    public static float getEffectiveSpread(ItemStack s, WeaponSpec w, int ads, long t) {
        float base = isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getEffectiveSpread(s, w, ads, t)
                : (ads != 0 ? w.adsSpread : w.hipSpread);
        return base
                * (has(s, w, 504) ? .88f : 1f)
                * (has(s, w, 505) ? .90f : 1f)
                * (ads != 0 && has(s, w, 601) ? .85f : 1f)
                * (ads == 0 && has(s, w, 608) ? .88f : 1f)
                * (hasGilded(s, "HANDLING") ? 0.90f : 1.0f);
    }

    public static float getRecoilPitchMult(ItemStack s, WeaponSpec w) {
        float base = isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getRecoilPitchMult(s, w) : 1.0f;
        return base * (has(s, w, 502) ? .88f : 1f) * (hasGilded(s, "STABILITY") ? 0.88f : 1.0f);
    }

    public static float getRecoilYawMult(ItemStack s, WeaponSpec w) {
        float base = isSlotActiveAtCurrentRank(s, 0) ? LegacyWeaponPerks.getRecoilYawMult(s, w) : 1.0f;
        return base * (has(s, w, 502) ? .88f : 1f) * (has(s, w, 603) ? .8f : 1f)
                * (hasGilded(s, "STABILITY") ? 0.88f : 1.0f);
    }

    public static int getEffectiveReloadTicks(ItemStack s, WeaponSpec w, long t) {
        int base = isSlotActiveAtCurrentRank(s, 1) ? LegacyWeaponPerks.getEffectiveReloadTicks(s, w, t) : w.reloadTicks;
        return Math.max(1, Math.round(base
                * (has(s, w, 503) ? .88f : 1f)
                * (has(s, w, 505) ? .92f : 1f)
                * (has(s, w, 608) ? .90f : 1f)
                * (hasGilded(s, "HANDLING") ? 0.90f : 1.0f)));
    }

    public static float computeSwappableDamageMult(ItemStack s, WeaponSpec w, LivingEntity e, int crit, long t) {
        boolean anyActive = isSlotActiveAtCurrentRank(s, 1) || isSlotActiveAtCurrentRank(s, 2) || isSlotActiveAtCurrentRank(s, 3);
        float traitMult = anyActive ? LegacyWeaponPerks.computeSwappableDamageMult(s, w, e, crit, t) : 1.0f;
        if (has(s, w, 507)) traitMult *= 1.05f;
        if (e != null) {
            float maxHp = e.getMaxHealth();
            if (maxHp >= 40f && has(s, w, 604)) traitMult *= 1.08f;
            if (maxHp >= 100f && has(s, w, 605)) traitMult *= 1.10f;
            if (maxHp < 40f && has(s, w, 606)) traitMult *= 1.10f;
            if (maxHp >= 40f && has(s, w, 607)) traitMult *= 1.09f;
        }
        return traitMult;
    }

    public static void onSwappableReloadComplete(ServerPlayer shooter, ItemStack s, WeaponSpec w, long t) {
        if (isSlotActiveAtCurrentRank(s, 2) || isSlotActiveAtCurrentRank(s, 3)) {
            LegacyWeaponPerks.onSwappableReloadComplete(shooter, s, w, t);
        }
    }

    public static void onSwappableReloadComplete(ItemStack s, WeaponSpec w, long t) {
        if (isSlotActiveAtCurrentRank(s, 2) || isSlotActiveAtCurrentRank(s, 3)) {
            LegacyWeaponPerks.onSwappableReloadComplete(null, s, w, t);
        }
    }

    public static void onSwappableWallHit(ServerLevel l, ServerPlayer p, ItemStack s, WeaponSpec w, Vec3 v) {
        if (isSlotActiveAtCurrentRank(s, 1)) LegacyWeaponPerks.onSwappableWallHit(l, p, s, w, v);
    }

    public static void onSwappablePostHit(ServerLevel l, ServerPlayer p, ItemStack s, WeaponSpec w, LivingEntity e, Vec3 v, int c, int k, long t) {
        if (isSlotActiveAtCurrentRank(s, 1) || isSlotActiveAtCurrentRank(s, 2) || isSlotActiveAtCurrentRank(s, 3)) {
            LegacyWeaponPerks.onSwappablePostHit(l, p, s, w, e, v, c, k, t);
        }
    }

    public static void appendPerkTooltips(ItemStack s, WeaponSpec w, List<Component> out) {
        if (ProgressionComponents.isItemLocked(s)) {
            out.add(Component.literal("[LOCKED — Protected from Dismantle & Column Reroll]").withStyle(ChatFormatting.GOLD));
        }
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(s, w);
        for (int slot = 0; slot < 6; slot++) {
            boolean unlocked = isSlotActiveAtCurrentRank(s, slot);
            boolean pinned = isSlotPinned(s, slot);
            int activeChoice = getActivePerk(s, w, slot);
            if (!unlocked) activeChoice = roll.perkAt(slot, 0);
            int depth = roll.columnSize(slot);
            int unlockedInCol = 0;
            for (int r = 0; r < depth; r++) {
                if (isNodeUnlocked(s, w, slot, r)) unlockedInCol++;
            }
            String statusPrefix = pinned ? "[★ PIN] " : (unlocked ? "" : "[NODE " + requiredNodeNumber(s, w, slot, 0) + "] ");
            ChatFormatting fmt = !unlocked ? ChatFormatting.DARK_GRAY
                    : (pinned ? ChatFormatting.LIGHT_PURPLE : (slot < 2 ? ChatFormatting.GRAY : slot < 4 ? ChatFormatting.YELLOW : ChatFormatting.AQUA));
            out.add(Component.literal(statusPrefix + getSlotTitle(slot) + ": " + getPerkName(activeChoice)
                    + (depth > 1 ? "  (" + unlockedInCol + "/" + depth + " options)" : "")).withStyle(fmt));
        }
    }

    public static void serverTrySocketPerk(ServerPlayer p, int inventorySlot, int socket, int perk) {
        if (p.isSpectator() || inventorySlot < 0 || inventorySlot >= p.getInventory().getContainerSize()) return;
        ItemStack s = p.getInventory().getItem(inventorySlot);
        if (s.isEmpty() || !(s.getItem() instanceof DestinyGunItem gun)) return;
        WeaponSpec w = gun.spec;
        ensureDualRollInitialized(s, w, p.getRandom());

        if (socket >= 0 && socket < 6) {
            int currentRolled = getStoredPerk(s, w, socket);
            String pinSpec = socket + ":" + currentRolled;
            GearProgressionEngine.handleServerAction(p, new ProgressionPayloads.ProgressionActionPayload(
                    ProgressionPayloads.ACTION_PIN_NODE, inventorySlot, socket, currentRolled, pinSpec));
            boolean nowPinned = isSlotPinned(p.getInventory().getItem(inventorySlot), socket);
            p.displayClientMessage(Component.literal(
                    (nowPinned ? "Pinned " : "Unpinned ") + getSlotTitle(socket) + " [" + getPerkName(currentRolled)
                            + "] (Protected during Column Reroll & Max-Node Polarization).")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }
}
