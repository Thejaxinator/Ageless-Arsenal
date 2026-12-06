package com.jax.destiny2mc.binder;

import java.util.Locale;

/**
 * Authoritative Tiered Ability Leveling & Rank I-III Upgrade curves across all 98 Destiny & Warframe abilities.
 * - Tiers 1..5 unlock at Paracausal Career Levels 1, 8, 16, 26, and 36.
 * - Upgrades (Rank I -> II -> III) grant -12% / -24% cooldown reduction and +18% / +35% potency.
 */
public final class AbilityTierSystem {
    public static final int MAX_RANK = 3;
    public static final int PRESET_COUNT = 4;
    private static final int[] TIER_REQUIRED_CAREER_LEVEL = {1, 1, 8, 16, 26, 36};
    private static final String[] ROMAN = {"I", "I", "II", "III", "IV", "V"};

    private AbilityTierSystem() {}

    public static int tierOf(BinderAbility a) {
        if (a == null) return 1;
        String cat = a.category().toLowerCase(Locale.ROOT);
        // Tier V (Paracausal Level 36): Pinnacle Supers & 17+ Mote Ultimate Capabilities
        if ("super".equals(cat) || a.cooldownTicks() >= 3000 || a.motes() >= 17) {
            return 5;
        }
        // Tier I (Paracausal Level 1): Starter Grenades, Melees, Dodges, & Core Guardian/Tenno Jumps
        if ("movement".equals(cat) || "warframe_movement".equals(cat) || a.levels() <= 2 || a.motes() <= 9) {
            return 1;
        }
        // Tier II (Paracausal Level 8): Core Elemental Grenades, Charged Melees & Class Abilities (10-11 Motes)
        if (a.motes() <= 11) {
            return 2;
        }
        // Tier III (Paracausal Level 16): Rifts, Barricades, Strand Grapple, Helminth & Tenno Signatures (12-13 Motes)
        if (a.motes() <= 13) {
            return 3;
        }
        // Tier IV (Paracausal Level 26): High-Impact Aspects, Subsumed Powers & Heavy Void-Bound Casts (14-16 Motes)
        return 4;
    }

    public static String tierRoman(int tier) {
        return ROMAN[Math.clamp(tier, 1, 5)];
    }

    public static String rankRoman(int rank) {
        return ROMAN[Math.clamp(rank, 1, MAX_RANK)];
    }

    public static int requiredCareerLevelForUnlock(BinderAbility a) {
        int tier = tierOf(a);
        return TIER_REQUIRED_CAREER_LEVEL[tier];
    }

    public static int requiredCareerLevelForUpgrade(BinderAbility a, int nextRank) {
        int base = requiredCareerLevelForUnlock(a);
        if (nextRank == 2) return Math.min(50, Math.max(4, base + 4));
        if (nextRank >= 3) return Math.min(50, Math.max(10, base + 10));
        return base;
    }

    public static int upgradeMoteCost(BinderAbility a, int nextRank) {
        int tier = tierOf(a);
        return nextRank == 2 ? (2 + tier * 2) : (4 + tier * 3);
    }

    public static int upgradeGlimmerCost(BinderAbility a, int nextRank) {
        int tier = tierOf(a);
        return nextRank == 2 ? (400 * tier) : (900 * tier);
    }

    public static int upgradeModCompCost(BinderAbility a, int nextRank) {
        return nextRank >= 3 ? 2 : 0;
    }

    public static float cooldownMultiplier(int rank) {
        int r = Math.clamp(rank, 1, MAX_RANK);
        return switch (r) {
            case 2 -> 0.88f; // -12% cooldown
            case 3 -> 0.76f; // -24% cooldown
            default -> 1.0f;
        };
    }

    public static float potencyMultiplier(int rank) {
        int r = Math.clamp(rank, 1, MAX_RANK);
        return switch (r) {
            case 2 -> 1.18f; // +18% potency
            case 3 -> 1.35f; // +35% potency
            default -> 1.0f;
        };
    }

    public static int effectiveCooldownTicks(BinderAbility a, int rank) {
        if (a == null || a.cooldownTicks() <= 0) return 0;
        return Math.max(20, Math.round(a.cooldownTicks() * cooldownMultiplier(rank)));
    }

    public static String presetName(int index) {
        return switch (Math.clamp(index, 0, PRESET_COUNT - 1)) {
            case 1 -> "SET B";
            case 2 -> "SET C";
            case 3 -> "SET D";
            default -> "SET A";
        };
    }
}
