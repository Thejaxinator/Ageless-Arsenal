package com.jax.destiny2mc.weapon;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.materials.AgelessPerkPools;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.marathon.MarathonWeapons;
import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.GearProgressionEngine;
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
 * Six validated, persistent perk columns governed by Node-by-Node Leveling for both
 * Destiny firearms and Tau Ceti IV Marathon Runner arms:
 * - Lower tiers (Common / Uncommon / Rare) roll 1-2 distinct perks per column.
 * - Legendary, SIVA & Exotic tiers roll 2-4 distinct perks per column.
 * - Leveling unlocks nodes row-by-row (0..depth-1) down Column 1, then Column 2, repeating
 *   across all 6 columns (plus the Exotic Signature node at the end on Exotics).
 * - Foundry Reroll resets one vertical column at a time (`rerollSingleColumn`).
 */
public class WeaponPerkRegistry {
    public static final int SLOT_COUNT = 6;
    public static final int[] POOLS = LegacyWeaponPerks.POOLS;
    public static boolean jsonLoaded = true;
    private static final String[] TITLES = {"BARREL", "MAGAZINE", "TRAIT 1", "TRAIT 2", "MASTERWORK", "MOD"};

    public static final int[] ALL_SELECTABLE_PERKS = buildAllSelectablePerks();

    private static int[] buildAllSelectablePerks() {
        List<Integer> ids = new ArrayList<>(120);
        for (int p = 101; p <= 112; p++) ids.add(p);
        for (int p = 201; p <= 214; p++) ids.add(p);
        for (int p = 301; p <= 326; p++) ids.add(p);
        for (int p = 401; p <= 430; p++) ids.add(p);
        for (int p = 501; p <= 507; p++) ids.add(p);
        for (int p = 601; p <= 608; p++) ids.add(p);
        for (int p = 701; p <= 706; p++) ids.add(p);
        for (int p = 711; p <= 716; p++) ids.add(p);
        for (int p = 801; p <= 810; p++) ids.add(p);
        for (int p = 901; p <= 912; p++) ids.add(p);
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    public static boolean isAnyKnownPerkId(int p) {
        return (p >= 101 && p <= 112)
                || (p >= 201 && p <= 214)
                || (p >= 301 && p <= 326)
                || (p >= 401 && p <= 430)
                || (p >= 500 && p <= 507)
                || (p >= 600 && p <= 608)
                || MarathonWeapons.isMarathonPerkId(p);
    }

    public static boolean isSelectablePerkId(int p) {
        return isAnyKnownPerkId(p) && p != 500 && p != 600;
    }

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

    public static boolean isSlotPinned(ItemStack st, int slot) {
        if (st == null || st.isEmpty()) return false;
        String prefix = slot + ":";
        for (String pin : ProgressionComponents.getPinnedNodes(st)) {
            if (pin.startsWith(prefix)) return true;
        }
        return false;
    }

    public static int nodeSequentialIndex(ProgressionComponents.WeaponPerkRollData roll, int slot, int row) {
        int idx = 0;
        for (int c = 0; c < slot && c < SLOT_COUNT; c++) {
            idx += roll.columnSize(c);
        }
        return idx + Math.clamp(row, 0, Math.max(0, roll.columnSize(slot) - 1));
    }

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

    public static String describeNodeOneBased(ItemStack st, WeaponSpec sp, int nodeOneBased) {
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        int targetIdx = Math.max(0, nodeOneBased - 1);
        int cursor = 0;
        for (int s = 0; s < SLOT_COUNT; s++) {
            int depth = roll.columnSize(s);
            if (targetIdx < cursor + depth) {
                int r = targetIdx - cursor;
                return getPerkName(sp, roll.perkAt(s, r)) + " (" + getSlotTitle(sp, s) + ")";
            }
            cursor += depth;
        }
        if (st != null) {
            WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(WeaponTierClassifier.itemId(st));
            if (ex != null) return ex.r20Title() + " (EXOTIC SIGNATURE)";
        }
        return "Mastery Node";
    }

    public static boolean isNodeUnlocked(ItemStack st, WeaponSpec sp, int slot, int row) {
        if (st == null || st.isEmpty()) return true;
        if (isSlotPinned(st, slot)) return true;
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        int unlockedNodes = ProgressionComponents.getWeaponRank(st);
        return unlockedNodes > nodeSequentialIndex(roll, slot, row);
    }

    public static boolean isSlotActiveAtCurrentRank(ItemStack st, int slot) {
        if (st == null || st.isEmpty()) return true;
        if (isSlotPinned(st, slot)) return true;
        WeaponSpec sp = (st.getItem() instanceof DestinyGunItem dg) ? dg.spec : null;
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        int unlockedNodes = ProgressionComponents.getWeaponRank(st);
        return unlockedNodes > nodeSequentialIndex(roll, slot, 0);
    }

    public static int requiredNodeNumber(ItemStack st, WeaponSpec sp, int slot, int row) {
        ProgressionComponents.WeaponPerkRollData roll = resolveRoll(st, sp);
        return nodeSequentialIndex(roll, slot, row) + 1;
    }

    public static int requiredRankForSlot(int s) {
        return s + 1;
    }

    public static int rollColumnDepth(ArsenalRarity rarity, boolean isSiva, int slot, RandomSource rng) {
        return switch (rarity) {
            case COMMON -> (slot == 0) ? (1 + rng.nextInt(2)) : (rng.nextFloat() < 0.35f ? 2 : 1);
            case UNCOMMON -> 1 + rng.nextInt(2);
            case RARE -> (slot < 3) ? (rng.nextFloat() < 0.72f ? 2 : 1) : (1 + rng.nextInt(2));
            case LEGENDARY -> {
                if (isSiva && slot < 4) yield 3 + rng.nextInt(2);
                yield slot < 4 ? (2 + rng.nextInt(3)) : (2 + rng.nextInt(2));
            }
            case EXOTIC -> slot < 4 ? (2 + rng.nextInt(3)) : (2 + rng.nextInt(2));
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

        if (MarathonWeapons.isMarathon(sp)) {
            switch (slot) {
                case 0 -> { for (int p = 701; p <= 706; p++) pool.add(p); }
                case 1 -> { for (int p = 711; p <= 716; p++) pool.add(p); }
                case 2 -> { for (int p = 801; p <= 810; p++) pool.add(p); }
                case 3 -> { for (int p = 901; p <= 912; p++) pool.add(p); }
                default -> {}
            }
            return List.copyOf(pool);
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
                pool.add(321);
                pool.add(322);
                pool.add(326);
                if (sp.element > 0) pool.add(324);
                if (sp.element == 3) pool.add(323);
                if (sp.element == 2 || sp.fullAuto) pool.add(325);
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
                pool.add(423);
                pool.add(424);
                pool.add(426);
                pool.add(427);
                pool.add(428);
                if (sp.fullAuto || sp.burstCount > 1 || sp.archetype == 0) {
                    pool.add(415);
                    pool.add(416);
                    pool.add(425);
                }
                if (sp.usesSpecialAmmo || sp.archetype >= 3) {
                    pool.add(420);
                    pool.add(429);
                    pool.add(430);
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
        if (s == 4) return p >= 500 && p <= 507;
        if (s == 5) return p >= 600 && p <= 608;
        if (MarathonWeapons.isMarathon(WeaponSpec.ALL[w])) {
            return MarathonWeapons.isValidMarathonSocketRoll(s, p);
        }
        if (s == 0) return p >= 101 && p <= 112;
        if (s == 1) return p >= 201 && p <= 214;
        if (s == 2) return p >= 301 && p <= 326;
        return p >= 401 && p <= 430;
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
            boolean marathon = weaponIndex >= 0 && weaponIndex < WeaponSpec.ALL.length
                    && MarathonWeapons.isMarathon(WeaponSpec.ALL[weaponIndex]);
            if (marathon && slot < 4) {
                out.add(slot == 0 ? 701 : slot == 1 ? 711 : slot == 2 ? 801 : 901);
            } else {
                out.add(slot == 4 ? 501 : (slot == 5 ? 601 : (101 + slot * 100)));
            }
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

    public static int[] getActiveUnlockedPerks(ItemStack st, WeaponSpec sp) {
        int[] out = new int[SLOT_COUNT];
        for (int s = 0; s < SLOT_COUNT; s++) {
            out[s] = getActivePerk(st, sp, s);
        }
        return out;
    }

    public static boolean hasActivePerkAnywhere(ItemStack st, WeaponSpec sp, int perkId) {
        for (int s = 0; s < SLOT_COUNT; s++) {
            if (getActivePerk(st, sp, s) == perkId) return true;
        }
        return false;
    }

    public static void onWeaponInventoryTick(ItemStack st, WeaponSpec sp, Level level, Entity holder, boolean selected) {
        if (level.isClientSide() || !(holder instanceof ServerPlayer player) || st.isEmpty()) return;
        long now = level.getGameTime();

        if (hasActivePerkAnywhere(st, sp, 308) && now % 40L == 0L) {
            int baseCap = getEffectiveMagSize(st, sp);
            int maxOver = Math.max(baseCap + 1, Math.round(baseCap * 1.5f));
            int curMag = CleanroomProfileResolver.isCleanroomGun(st)
                    ? GunStateAccess.getOrInit(st, player).magazineAmmo()
                    : GunDataHelper.getMag(st, sp);
            if (curMag < maxOver) {
                topUpMagazine(player, st, sp, Math.max(1, baseCap / 10), maxOver);
            }
        }

        if (!selected) {
            if (hasActivePerkAnywhere(st, sp, 428) && GunDataHelper.getInt(st, "d2_ktally_stk", 0) > 0) {
                GunDataHelper.setInt(st, "d2_ktally_stk", 0);
            }
            if (hasActivePerkAnywhere(st, sp, 326)) {
                long stowStart = GunDataHelper.getLong(st, "d2_alh_since");
                if (stowStart <= 0L) {
                    GunDataHelper.setLong(st, "d2_alh_since", now);
                } else if (now - stowStart >= 50L) {
                    int baseCap = getEffectiveMagSize(st, sp);
                    int curMag = CleanroomProfileResolver.isCleanroomGun(st)
                            ? GunStateAccess.getOrInit(st, player).magazineAmmo()
                            : GunDataHelper.getMag(st, sp);
                    if (curMag < baseCap) {
                        topUpMagazine(player, st, sp, baseCap - curMag, baseCap);
                    }
                    GunDataHelper.setLong(st, "d2_alh_since", now + 40L);
                }
            }
            return;
        }
        GunDataHelper.setLong(st, "d2_alh_since", 0L);

        if (hasActivePerkAnywhere(st, sp, 425) && player.getPersistentData().getLong("aa_cp_ready_until") > now
                && player.getPersistentData().getInt("aa_cp_source_slot") != player.getInventory().selected) {
            player.getPersistentData().putLong("aa_cp_ready_until", 0L);
            GunDataHelper.setLong(st, "d2_cp_exp", now + 90L);
        }

        if (hasActivePerkAnywhere(st, sp, 321) && player.getPersistentData().getLong("aa_discord_until") > now
                && player.getPersistentData().getInt("aa_discord_slot") != player.getInventory().selected) {
            GunDataHelper.setLong(st, "d2_disc_exp", player.getPersistentData().getLong("aa_discord_until"));
        }

        if (hasActivePerkAnywhere(st, sp, 325) && now % 10L == 0L) {
            boolean amp = com.jax.destiny2mc.status.ActiveStatusEngine.has(player, com.jax.destiny2mc.status.StatusType.AMPLIFIED, now);
            if (player.isSprinting() || amp) {
                int sTicks = Math.min(4, GunDataHelper.getInt(st, "d2_ec_chg", 0) + 1);
                GunDataHelper.setInt(st, "d2_ec_chg", sTicks);
                if (sTicks >= 3 || amp) {
                    GunDataHelper.setLong(st, "d2_ec_exp", now + 80L);
                }
            } else {
                GunDataHelper.setInt(st, "d2_ec_chg", 0);
            }
        }

        if (hasActivePerkAnywhere(st, sp, 427) && now % 10L == 0L) {
            int foes = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0),
                    e -> e != player && e.isAlive() && com.jax.destiny2mc.frontier.CombatRules.canDamage(player, e)).size();
            if (foes >= 3) {
                GunDataHelper.setLong(st, "d2_surr_exp", now + 25L);
            }
        }

        if (hasActivePerkAnywhere(st, sp, 307)) {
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

        if (hasActivePerkAnywhere(st, sp, 319) && now % 20L == 0L) {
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
        for (int p : getActiveUnlockedPerks(st, w)) {
            if (p == 212) {
                m *= 1.10f;
            } else if (p == 415 && GunDataHelper.getLong(st, "d2_desp_rk") > now) {
                m *= 1.25f;
            } else if (p == 416 && GunDataHelper.getLong(st, "d2_ons_exp") > now) {
                int stk = Math.clamp(GunDataHelper.getInt(st, "d2_ons_stk", 0), 0, 3);
                if (stk == 1) m *= 1.12f;
                else if (stk == 2) m *= 1.22f;
                else if (stk >= 3) m *= 1.32f;
            } else if (p == 425 && GunDataHelper.getLong(st, "d2_cp_exp") > now) {
                m *= 1.35f;
            } else if (p == 430 && GunDataHelper.getLong(st, "d2_cb_exp") > now) {
                m *= 1.12f;
            } else if (p == 506) {
                m *= 1.08f;
            }
        }
        return m;
    }

    public static float getChargeDurationMultiplier(ItemStack st, WeaponSpec w) {
        float m = has(st, w, 506) ? 0.90f : 1.0f;
        if (has(st, w, 430) && st != null && GunDataHelper.getLong(st, "d2_cb_exp") > 0L) {
            m *= 0.85f;
        }
        return m;
    }

    public static int getBonusPierce(ItemStack st, WeaponSpec w) {
        for (int p : getActiveUnlockedPerks(st, w)) {
            if (p == 209 || p == 211) return 1;
        }
        return 0;
    }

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
        boolean marathon = MarathonWeapons.isMarathon(sp);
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
            if (col.isEmpty()) {
                if (marathon && s < 4) {
                    col.add(s == 0 ? 701 : s == 1 ? 711 : s == 2 ? 801 : 901);
                } else {
                    col.add(s == 4 ? 501 : (s == 5 ? 601 : (101 + s * 100)));
                }
            }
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
            if (isAnyKnownPerkId(chosen)) {
                GunDataHelper.setInt(st, getSlotKey(s), chosen);
            }
        }
        int mag = GunDataHelper.getInt(st, "d2_mag", sp.magSize);
        int cap = Math.round(getEffectiveMagSize(st, sp) * 1.8f);
        GunDataHelper.setInt(st, "d2_mag", Math.max(0, Math.min(mag, cap)));
    }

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
                            + " to unlock " + getPerkName(spec, current.perkAt(socket, clampedRow)) + ".")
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
                getSlotTitle(spec, socket) + " -> " + getPerkName(spec, chosenPerk) + " [ROW " + (clampedRow + 1) + "]")
                .withStyle(ChatFormatting.AQUA), true);
    }

    public static void serverCreativeModifyPerk(ServerPlayer player, int inventorySlot, int packedTarget, int perkId) {
        if (player == null || !player.isCreative()) {
            if (player != null) {
                player.displayClientMessage(Component.literal("Creative Mode is required to use Architect's Perk Forge.")
                        .withStyle(ChatFormatting.RED), true);
            }
            return;
        }
        if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(inventorySlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof DestinyGunItem gun)) return;
        WeaponSpec spec = gun.spec;

        int socket = Math.clamp(packedTarget & 0xF, 0, SLOT_COUNT - 1);
        int row = Math.clamp((packedTarget >>> 4) & 0xF, 0, 3);
        int opMode = (packedTarget >>> 8) & 0xF;

        ensureDualRollInitialized(stack, spec, player.getRandom());
        ProgressionComponents.WeaponPerkRollData current = resolveRoll(stack, spec);
        List<Integer> col = new ArrayList<>(current.column(socket));
        int nextSelRow = current.selectedRow(socket);
        String msg;

        if (opMode == 1) {
            if (col.size() >= 4) {
                player.displayClientMessage(Component.literal(getSlotTitle(spec, socket) + " already has 4 perk rows.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            int seed = isSelectablePerkId(perkId) ? perkId : pickFallbackPerkNotIn(spec, col, socket);
            col.add(seed);
            nextSelRow = col.size() - 1;
            msg = "Added Row " + col.size() + " [" + getPerkName(spec, seed) + "] to " + getSlotTitle(spec, socket) + ".";
        } else if (opMode == 2) {
            if (col.size() <= 1) {
                player.displayClientMessage(Component.literal(getSlotTitle(spec, socket) + " requires at least 1 perk row.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            int removed = col.removeLast();
            nextSelRow = Math.min(nextSelRow, col.size() - 1);
            msg = "Removed Row " + (col.size() + 1) + " [" + getPerkName(spec, removed) + "] from " + getSlotTitle(spec, socket) + ".";
        } else {
            if (!isAnyKnownPerkId(perkId)) return;
            while (col.size() <= row && col.size() < 4) {
                col.add(perkId);
            }
            int targetRow = Math.clamp(row, 0, col.size() - 1);
            col.set(targetRow, perkId);
            nextSelRow = targetRow;
            msg = "Installed [" + getPerkName(spec, perkId) + "] in " + getSlotTitle(spec, socket) + " (Row " + (targetRow + 1) + ").";
        }

        ProgressionComponents.WeaponPerkRollData updated = current.withColumn(socket, col, nextSelRow);
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.WEAPON_PERK_ROLL.get(), updated);

        int oldMax = getTotalUnlockableNodesWithRoll(stack, current);
        int newMax = getTotalUnlockableNodesWithRoll(copy, updated);
        int curNodes = ProgressionComponents.getWeaponRank(stack);
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(copy);
        if (curNodes >= oldMax) {
            copy.set(ProgressionComponents.WEAPON_RANK.get(), newMax);
            copy.set(ProgressionComponents.CURRENT_XP.get(), GearProgressionEngine.destinyCumulativeXpForNodes(rarity, newMax));
        } else {
            copy.set(ProgressionComponents.WEAPON_RANK.get(), Math.min(curNodes, newMax));
        }

        syncStoredPerksToRoll(copy, spec, updated);
        player.getInventory().setItem(inventorySlot, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.smithing_table.use", 0.7f, 1.35f);
        player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
    }

    public static void serverCreativeSandboxOp(ServerPlayer player, int inventorySlot, int mode, int weaponIndex) {
        if (player == null || !player.isCreative()) {
            if (player != null) {
                player.displayClientMessage(Component.literal("Creative Mode is required to use Architect's Perk Forge.")
                        .withStyle(ChatFormatting.RED), true);
            }
            return;
        }

        if (mode == 2) {
            if (weaponIndex < 0 || weaponIndex >= WeaponSpec.ALL.length) return;
            ItemStack spawned = ModRegistries.createWeaponStackByIndex(weaponIndex);
            initializeFreshDualRoll(spawned, player.getRandom());
            ArsenalRarity rar = WeaponTierClassifier.rarityOfWeapon(spawned);
            int maxN = getTotalUnlockableNodes(spawned, WeaponSpec.ALL[weaponIndex]);
            spawned.set(ProgressionComponents.WEAPON_RANK.get(), maxN);
            spawned.set(ProgressionComponents.CURRENT_XP.get(), GearProgressionEngine.destinyCumulativeXpForNodes(rar, maxN));
            if (WeaponTierClassifier.EXOTIC_SPECS.containsKey(WeaponSpec.ALL[weaponIndex].id)) {
                spawned.set(ProgressionComponents.EXOTIC_AWAKENED.get(), true);
                spawned.set(ProgressionComponents.CATALYST_STATE.get(), new ProgressionComponents.CatalystData(true, true, 100));
            }
            int placedSlot = placeInInventoryReturningSlot(player, spawned);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "block.amethyst_block.chime", 0.9f, 1.4f);
            player.displayClientMessage(Component.literal(
                    "Acquired: " + spawned.getHoverName().getString()
                            + (placedSlot >= 0 ? " (Slot " + (placedSlot + 1) + ")" : ""))
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(inventorySlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof DestinyGunItem gun)) return;
        WeaponSpec spec = gun.spec;
        ensureDualRollInitialized(stack, spec, player.getRandom());
        ItemStack copy = stack.copy();
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(copy);

        if (mode == 0) {
            copy.set(ProgressionComponents.WEAPON_RANK.get(), 0);
            copy.set(ProgressionComponents.CURRENT_XP.get(), 0L);
            copy.set(ProgressionComponents.PINNED_NODES.get(), List.of());
            copy.set(ProgressionComponents.EXOTIC_AWAKENED.get(), false);
            copy.set(ProgressionComponents.CATALYST_STATE.get(), ProgressionComponents.CatalystData.NONE);
            syncStoredPerksToRoll(copy, spec, resolveRoll(copy, spec));
            player.getInventory().setItem(inventorySlot, copy);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "block.grindstone.use", 0.75f, 1.2f);
            player.displayClientMessage(Component.literal(
                    "Reset " + copy.getHoverName().getString() + " to 0 XP (0/" + getTotalUnlockableNodes(copy, spec) + " Nodes).")
                    .withStyle(ChatFormatting.YELLOW), true);
        } else if (mode == 1) {
            int maxNodes = getTotalUnlockableNodes(copy, spec);
            copy.set(ProgressionComponents.WEAPON_RANK.get(), maxNodes);
            copy.set(ProgressionComponents.CURRENT_XP.get(), GearProgressionEngine.destinyCumulativeXpForNodes(rarity, maxNodes));
            if (WeaponTierClassifier.EXOTIC_SPECS.containsKey(spec.id)) {
                copy.set(ProgressionComponents.EXOTIC_AWAKENED.get(), true);
                copy.set(ProgressionComponents.CATALYST_STATE.get(), new ProgressionComponents.CatalystData(true, true, 100));
            }
            syncStoredPerksToRoll(copy, spec, resolveRoll(copy, spec));
            int cap = getEffectiveMagSize(copy, spec);
            GunDataHelper.setInt(copy, "d2_mag", cap);
            player.getInventory().setItem(inventorySlot, copy);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "ui.toast.challenge_complete", 0.85f, 1.35f);
            player.displayClientMessage(Component.literal(
                    "Unlocked All " + maxNodes + "/" + maxNodes + " Perk Nodes & Awakened " + copy.getHoverName().getString() + ".")
                    .withStyle(ChatFormatting.GOLD), true);
        } else if (mode == 3) {
            initializeFreshDualRoll(copy, player.getRandom());
            int maxNodes = getTotalUnlockableNodes(copy, spec);
            copy.set(ProgressionComponents.WEAPON_RANK.get(), maxNodes);
            copy.set(ProgressionComponents.CURRENT_XP.get(), GearProgressionEngine.destinyCumulativeXpForNodes(rarity, maxNodes));
            player.getInventory().setItem(inventorySlot, copy);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "block.enchantment_table.use", 0.85f, 1.3f);
            player.displayClientMessage(Component.literal(
                    "Rerolled all 6 columns on " + copy.getHoverName().getString() + ".")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    private static int placeInInventoryReturningSlot(ServerPlayer player, ItemStack stack) {
        int sel = player.getInventory().selected;
        if (sel >= 0 && sel < 9 && player.getInventory().getItem(sel).isEmpty()) {
            player.getInventory().setItem(sel, stack);
            return sel;
        }
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (player.getInventory().items.get(i).isEmpty()) {
                player.getInventory().setItem(i, stack);
                return i;
            }
        }
        player.drop(stack, false);
        return -1;
    }

    private static int pickFallbackPerkNotIn(WeaponSpec spec, List<Integer> existing, int socket) {
        if (MarathonWeapons.isMarathon(spec) && socket < 4) {
            for (int p : expandedPoolForWeapon(spec.index, socket)) {
                if (!existing.contains(p)) return p;
            }
        }
        int start = socket == 0 ? 101 : socket == 1 ? 201 : socket == 2 ? 301 : socket == 3 ? 401 : socket == 4 ? 501 : 601;
        for (int p : ALL_SELECTABLE_PERKS) {
            if (p >= start && !existing.contains(p)) return p;
        }
        for (int p : ALL_SELECTABLE_PERKS) {
            if (!existing.contains(p)) return p;
        }
        return 101;
    }

    public static int getStoredPerk(ItemStack st, WeaponSpec sp, int s) {
        if (st != null && !st.isEmpty() && s >= 0 && s < SLOT_COUNT) {
            Optional<ProgressionComponents.WeaponPerkRollData> opt = ProgressionComponents.getWeaponPerkRoll(st);
            if (opt.isPresent() && opt.get().columns().size() == SLOT_COUNT) {
                int p = opt.get().activeChoice(s);
                if (isAnyKnownPerkId(p)) return p;
            }
        }
        int def = getPoolOption(sp.index, s, 0);
        int v = st == null ? def : GunDataHelper.getInt(st, getSlotKey(s), def);
        return isAnyKnownPerkId(v) ? v : def;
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
            if (isAnyKnownPerkId(p)) return p;
        }
        return getStoredPerk(st, sp, s);
    }

    public static void setActivePerk(ItemStack st, WeaponSpec sp, int s, int p) {
        if (st == null || !isAnyKnownPerkId(p)) return;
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
        return LegacyWeaponPerks.getPerkName(p);
    }

    public static String getPerkDesc(int p) {
        String md = MarathonWeapons.perkDesc(p);
        if (md != null) return md;
        return LegacyWeaponPerks.getPerkDesc(p);
    }

    private static boolean has(ItemStack s, WeaponSpec w, int p) {
        return hasActivePerkAnywhere(s, w, p);
    }

    private static boolean hasAnyActiveSlot(ItemStack s) {
        if (s == null || s.isEmpty()) return true;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (isSlotActiveAtCurrentRank(s, i)) return true;
        }
        return false;
    }

    private static boolean hasGilded(ItemStack s, String statName) {
        if (s == null || s.isEmpty()) return false;
        Optional<String> g = ProgressionComponents.getGildedStat(s);
        return g.isPresent() && statName.equalsIgnoreCase(g.get());
    }

    public static int getEffectiveMagSize(ItemStack s, WeaponSpec w) {
        int n = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyMagSize(s, w, w.magSize, getActivePerk(s, w, 1))
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.getEffectiveMagSize(s, w) : w.magSize);
        return n + (has(s, w, 602) ? Math.max(1, (int) Math.ceil(n * .15)) : 0);
    }

    public static float getEffectiveRange(ItemStack s, WeaponSpec w, long t) {
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyRange(s, w, w.range, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t)
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.getEffectiveRange(s, w, t) : w.range);
        return base * (has(s, w, 501) ? 1.1f : 1.0f) * (hasGilded(s, "RANGE") ? 1.10f : 1.0f);
    }

    public static float getEffectiveSpread(ItemStack s, WeaponSpec w, int ads, long t) {
        float raw = ads != 0 ? w.adsSpread : w.hipSpread;
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifySpread(s, w, raw, ads, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2), t)
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.getEffectiveSpread(s, w, ads, t) : raw);
        return base
                * (has(s, w, 504) ? .88f : 1f)
                * (has(s, w, 505) ? .90f : 1f)
                * (ads != 0 && has(s, w, 601) ? .85f : 1f)
                * (ads == 0 && has(s, w, 608) ? .88f : 1f)
                * (hasGilded(s, "HANDLING") ? 0.90f : 1.0f);
    }

    public static float getRecoilPitchMult(ItemStack s, WeaponSpec w) {
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyRecoilPitch(s, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2))
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.getRecoilPitchMult(s, w) : 1.0f);
        return base * (has(s, w, 502) ? .88f : 1f) * (hasGilded(s, "STABILITY") ? 0.88f : 1.0f);
    }

    public static float getRecoilYawMult(ItemStack s, WeaponSpec w) {
        float base = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyRecoilYaw(getActivePerk(s, w, 0), getActivePerk(s, w, 1))
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.getRecoilYawMult(s, w) : 1.0f);
        return base * (has(s, w, 502) ? .88f : 1f) * (has(s, w, 603) ? .8f : 1f)
                * (hasGilded(s, "STABILITY") ? 0.88f : 1.0f);
    }

    public static int getEffectiveReloadTicks(ItemStack s, WeaponSpec w, long t) {
        int base = MarathonWeapons.isMarathon(w)
                ? Math.max(10, Math.round(MarathonWeapons.modifyReloadTicks(s, w, w.reloadTicks, getActivePerk(s, w, 0), getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t)))
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.getEffectiveReloadTicks(s, w, t) : w.reloadTicks);
        return Math.max(1, Math.round(base
                * (has(s, w, 503) ? .88f : 1f)
                * (has(s, w, 505) ? .92f : 1f)
                * (has(s, w, 608) ? .90f : 1f)
                * (hasGilded(s, "HANDLING") ? 0.90f : 1.0f)));
    }

    public static float computeSwappableDamageMult(ItemStack s, WeaponSpec w, LivingEntity e, int crit, long t) {
        float traitMult = MarathonWeapons.isMarathon(w)
                ? MarathonWeapons.modifyDamage(s, w, e, crit, getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t)
                : (hasAnyActiveSlot(s) ? LegacyWeaponPerks.computeSwappableDamageMult(s, w, e, crit, t) : 1.0f);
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
        if (!MarathonWeapons.isMarathon(w) && hasAnyActiveSlot(s)) {
            LegacyWeaponPerks.onSwappableReloadComplete(shooter, s, w, t);
        }
    }

    public static void onSwappableReloadComplete(ItemStack s, WeaponSpec w, long t) {
        if (!MarathonWeapons.isMarathon(w) && hasAnyActiveSlot(s)) {
            LegacyWeaponPerks.onSwappableReloadComplete(null, s, w, t);
        }
    }

    public static void onSwappableWallHit(ServerLevel l, ServerPlayer p, ItemStack s, WeaponSpec w, Vec3 v) {
        if (!MarathonWeapons.isMarathon(w) && hasAnyActiveSlot(s)) {
            LegacyWeaponPerks.onSwappableWallHit(l, p, s, w, v);
        }
    }

    public static void onSwappablePostHit(ServerLevel l, ServerPlayer p, ItemStack s, WeaponSpec w, LivingEntity e, Vec3 v, int c, int k, long t) {
        if (MarathonWeapons.isMarathon(w)) {
            MarathonWeapons.onPostHit(l, p, s, w, e, v, c != 0, k != 0,
                    getActivePerk(s, w, 1), getActivePerk(s, w, 2), getActivePerk(s, w, 3), t);
            return;
        }
        if (hasAnyActiveSlot(s)) {
            LegacyWeaponPerks.onSwappablePostHit(l, p, s, w, e, v, c, k, t);
        }
    }

    public static void appendPerkTooltips(ItemStack s, WeaponSpec w, List<Component> out) {
        if (ProgressionComponents.isItemLocked(s)) {
            out.add(Component.literal("[LOCKED: Protected from Dismantle & Column Reroll]").withStyle(ChatFormatting.GOLD));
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
            out.add(Component.literal(statusPrefix + getSlotTitle(w, slot) + ": " + getPerkName(w, activeChoice)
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
                    (nowPinned ? "Pinned " : "Unpinned ") + getSlotTitle(w, socket) + " [" + getPerkName(w, currentRolled)
                            + "] (Protected during Column Reroll & Max-Node Polarization).")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }
}
