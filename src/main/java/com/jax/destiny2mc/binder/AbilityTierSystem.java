package com.jax.destiny2mc.binder;

import java.util.Locale;

/**
 * Authoritative Tiered Ability Leveling & Rank I-III Upgrade curves across Destiny & Warframe abilities.
 * - Tiers 1..5 unlock at Paracausal Career Levels 1, 8, 16, 26, and 36.
 * - Supers (Tier V, 72s-80s base cooldown) require substantially higher Mote, Glimmer, Mod Component, and Level investment.
 * - Upgrades (Rank I -> II -> III) grant -12% / -24% cooldown reduction and +18% / +35% potency.
 */
public final class AbilityTierSystem {
    public static final int MAX_RANK = 3;
    public static final int PRESET_COUNT = 4;
    private static final int[] TIER_REQUIRED_CAREER_LEVEL = {1, 1, 8, 16, 26, 36};
    private static final String[] ROMAN = {"I", "I", "II", "III", "IV", "V"};

    private AbilityTierSystem() {}

    public static boolean isSuper(BinderAbility a) {
        return a != null && "super".equalsIgnoreCase(a.category());
    }

    public static int tierOf(BinderAbility a) {
        if (a == null) return 1;
        String cat = a.category().toLowerCase(Locale.ROOT);
        if ("super".equals(cat) || a.cooldownTicks() >= 1400 || a.motes() >= 17) {
            return 5;
        }
        if ("movement".equals(cat) || "warframe_movement".equals(cat) || a.levels() <= 2 || a.motes() <= 9) {
            return 1;
        }
        if (a.motes() <= 11) {
            return 2;
        }
        if (a.motes() <= 13) {
            return 3;
        }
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
        if (isSuper(a)) {
            if (nextRank == 2) return 42;
            if (nextRank >= 3) return 48;
            return base;
        }
        if (nextRank == 2) return Math.min(50, Math.max(4, base + 4));
        if (nextRank >= 3) return Math.min(50, Math.max(10, base + 10));
        return base;
    }

    public static int upgradeMoteCost(BinderAbility a, int nextRank) {
        if (isSuper(a)) {
            return nextRank == 2 ? 18 : 30;
        }
        int tier = tierOf(a);
        return nextRank == 2 ? (2 + tier * 2) : (4 + tier * 3);
    }

    public static int upgradeGlimmerCost(BinderAbility a, int nextRank) {
        if (isSuper(a)) {
            return nextRank == 2 ? 3600 : 7800;
        }
        int tier = tierOf(a);
        return nextRank == 2 ? (400 * tier) : (900 * tier);
    }

    public static int upgradeModCompCost(BinderAbility a, int nextRank) {
        if (isSuper(a)) {
            return nextRank == 2 ? 2 : 5;
        }
        return nextRank >= 3 ? 2 : 0;
    }

    public static float cooldownMultiplier(int rank) {
        int r = Math.clamp(rank, 1, MAX_RANK);
        return switch (r) {
            case 2 -> 0.88f;
            case 3 -> 0.76f;
            default -> 1.0f;
        };
    }

    public static float potencyMultiplier(int rank) {
        int r = Math.clamp(rank, 1, MAX_RANK);
        return switch (r) {
            case 2 -> 1.18f;
            case 3 -> 1.35f;
            default -> 1.0f;
        };
    }

    public static int effectiveCooldownTicks(BinderAbility a, int rank) {
        if (a == null || a.cooldownTicks() <= 0) return 0;
        return Math.max(20, Math.round(a.cooldownTicks() * cooldownMultiplier(rank)));
    }

    public static String presetName(int idx) {
        int clamped = Math.clamp(idx, 0, PRESET_COUNT - 1);
        return "Set " + (char) ('A' + clamped);
    }
}
