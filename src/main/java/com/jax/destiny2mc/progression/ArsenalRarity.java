package com.jax.destiny2mc.progression;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Rarity;

/**
 * Authoritative 5-Tier Rarity matrix for Ageless Arsenal 8.0 weapons and armor.
 */
public enum ArsenalRarity {
    COMMON("Common", 5, 5, 0, 0, 10, 10, ChatFormatting.WHITE, Rarity.COMMON, 1.00f),
    UNCOMMON("Uncommon", 10, 10, 0, 0, 15, 15, ChatFormatting.GREEN, Rarity.UNCOMMON, 1.10f),
    RARE("Rare", 20, 15, 1, 1, 20, 40, ChatFormatting.AQUA, Rarity.RARE, 1.22f),
    LEGENDARY("Legendary", 30, 20, 3, 2, 30, 60, ChatFormatting.LIGHT_PURPLE, Rarity.RARE, 1.34f),
    EXOTIC("Exotic", 30, 20, 0, 0, 30, 60, ChatFormatting.GOLD, Rarity.EPIC, 1.42f);

    public final String label;
    public final int maxWeaponRank;
    public final int maxArmorRank;
    public final int maxDestinyWeaponPolarizations;
    public final int maxArmorPolarizations;
    public final int baseModCapacity;
    public final int catalyzedModCapacity;
    public final ChatFormatting color;
    public final Rarity vanillaRarity;
    /** Normalized raw base damage scalar within archetype (strictly constrained to 35%-45% span). */
    public final float archetypeBaseScalar;

    ArsenalRarity(String label, int maxWeaponRank, int maxArmorRank,
                  int maxDestinyWeaponPolarizations, int maxArmorPolarizations,
                  int baseModCapacity, int catalyzedModCapacity,
                  ChatFormatting color, Rarity vanillaRarity, float archetypeBaseScalar) {
        this.label = label;
        this.maxWeaponRank = maxWeaponRank;
        this.maxArmorRank = maxArmorRank;
        this.maxDestinyWeaponPolarizations = maxDestinyWeaponPolarizations;
        this.maxArmorPolarizations = maxArmorPolarizations;
        this.baseModCapacity = baseModCapacity;
        this.catalyzedModCapacity = catalyzedModCapacity;
        this.color = color;
        this.vanillaRarity = vanillaRarity;
        this.archetypeBaseScalar = archetypeBaseScalar;
    }
}
