package com.jax.destiny2mc.gunsmith;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.ageless.materials.GunsmithBlueprint;
import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Armory Foundry direct-frame assembly rules:
 * - Common & Uncommon starter/field weapons remain directly craftable from field materials.
 * - Weapons past Uncommon (Rare & Legendary) are NEVER directly crafted from raw ores; they are
 *   acquired via Foundry Engram Synthesis, Faction/SIVA Focusing, or Floor Engram Decoding.
 * - Exotics are strictly earned via 100% Knockout Volatile Exotic Engrams or Khvostov Evolution,
 *   and once unlocked in Collections can be re-pulled at Rank 0.
 */
public class GunsmithRecipes extends LegacyGunsmithRecipes {
    // Seven non-weapon recipes occupy the saved positions 40..46. Do not renumber these.
    private static final int OFFSET = 7;
    private static final int FIRST_EXTENDED = 47;
    private static final int FIRST_BLUEPRINT = 59;
    public static final int COUNT = WeaponSpec.ALL.length + OFFSET;

    public static int recipeForWeapon(WeaponSpec weapon) {
        return weapon.index < 40 ? weapon.index : weapon.index + OFFSET;
    }

    public static WeaponSpec weaponForRecipe(int recipe) {
        if (recipe >= 0 && recipe < 40) return WeaponSpec.ALL[recipe];
        if (recipe >= FIRST_EXTENDED && recipe < COUNT) return WeaponSpec.ALL[recipe - OFFSET];
        return null;
    }

    public static ArsenalRarity rarityOfSpec(WeaponSpec weapon) {
        if (weapon == null) return ArsenalRarity.COMMON;
        if (weapon.isExotic || WeaponTierClassifier.EXOTIC_SPECS.containsKey(weapon.id)) return ArsenalRarity.EXOTIC;
        if (WeaponTierClassifier.COMMON_WEAPONS.contains(weapon.id)) return ArsenalRarity.COMMON;
        if (WeaponTierClassifier.UNCOMMON_WEAPONS.contains(weapon.id)) return ArsenalRarity.UNCOMMON;
        if (WeaponTierClassifier.RARE_WEAPONS.contains(weapon.id)) return ArsenalRarity.RARE;
        return ArsenalRarity.LEGENDARY;
    }

    public static boolean visible(Player player, WeaponSpec weapon) {
        if (weapon == null) return false;
        ArsenalRarity rarity = rarityOfSpec(weapon);
        if (rarity == ArsenalRarity.EXOTIC) {
            return PlayerWallet.isExoticUnlockedCommon(player, weapon.id);
        }
        if (rarity == ArsenalRarity.COMMON || rarity == ArsenalRarity.UNCOMMON) {
            return true;
        }
        // Rare & Legendary weapons are acquired via Foundry Engram Crafting & Focusing, not direct frame crafting!
        return false;
    }

    public static ItemStack createResultStack(int recipe) {
        if (recipe < 0 || recipe >= COUNT || recipe == 41) return ItemStack.EMPTY;
        if (recipe < FIRST_EXTENDED) return LegacyGunsmithRecipes.createResultStack(recipe);
        return ModRegistries.createWeaponStackByIndex(recipe - OFFSET);
    }

    public static Item getIngredientItem(int r, int s) {
        if (r < 0 || r >= FIRST_BLUEPRINT || s < 0 || s >= 3) return Items.AIR;
        if (r < FIRST_EXTENDED) return LegacyGunsmithRecipes.getIngredientItem(r, s);
        return switch (s) {
            case 0 -> Items.IRON_INGOT;
            case 1 -> Items.REDSTONE;
            default -> FactionComponents.itemForFaction("fallen");
        };
    }

    public static int getIngredientCount(int r, int s) {
        if (r < 0 || r >= FIRST_BLUEPRINT || s < 0 || s >= 3) return 0;
        if (r < FIRST_EXTENDED) return LegacyGunsmithRecipes.getIngredientCount(r, s);
        return switch (s) { case 0 -> 10; case 1 -> 6; default -> 4; };
    }

    public static String getResultTitle(int r) {
        if (r < 0 || r >= COUNT) return "";
        if (r >= FIRST_EXTENDED) return WeaponSpec.ALL[r - OFFSET].displayName;
        return r == 46 ? "Ageless Arsenals Field Guide" : LegacyGunsmithRecipes.getResultTitle(r);
    }

    public static String getResultSubtitle(int r) {
        if (r < 0 || r >= COUNT) return "";
        return r >= FIRST_EXTENDED ? WeaponSpec.ALL[r - OFFSET].frameLabel : LegacyGunsmithRecipes.getResultSubtitle(r);
    }

    public static List<GunsmithBlueprint.Cost> costs(Player p, int recipe) {
        if (p == null || recipe < 0 || recipe >= COUNT || recipe == 41) return List.of();
        WeaponSpec spec = weaponForRecipe(recipe);
        if (spec != null) {
            ArsenalRarity rarity = rarityOfSpec(spec);
            if (rarity == ArsenalRarity.EXOTIC) {
                if (!PlayerWallet.isExoticUnlockedCommon(p, spec.id)) {
                    return List.of();
                }
                WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(spec.id);
                Item salvage = ex != null ? ex.salvageItem() : FactionComponents.itemForFaction("fallen");
                return List.of(
                        new GunsmithBlueprint.Cost(Items.GOLD_INGOT, 8),
                        new GunsmithBlueprint.Cost(salvage, 8)
                );
            }
            if (rarity.ordinal() > ArsenalRarity.UNCOMMON.ordinal()) {
                return List.of();
            }
            if ("khvostov_7g_02".equals(spec.id)) {
                return List.of(
                        new GunsmithBlueprint.Cost(Items.IRON_INGOT, 6),
                        new GunsmithBlueprint.Cost(Items.COPPER_INGOT, 4)
                );
            }
            if ("ded_acumen".equals(spec.id) || "marshal_a0".equals(spec.id)) {
                return List.of(
                        new GunsmithBlueprint.Cost(Items.IRON_INGOT, 7),
                        new GunsmithBlueprint.Cost(Items.COPPER_INGOT, 4),
                        new GunsmithBlueprint.Cost(Items.GUNPOWDER, 2)
                );
            }
            var blueprint = GunsmithBlueprint.find(p, spec.id);
            if (blueprint != null) return blueprint.costs();
            return List.of(
                    new GunsmithBlueprint.Cost(Items.IRON_INGOT, 8),
                    new GunsmithBlueprint.Cost(Items.COPPER_INGOT, 6),
                    new GunsmithBlueprint.Cost(FactionComponents.itemForFaction("fallen"), 3)
            );
        }
        var costs = new java.util.ArrayList<GunsmithBlueprint.Cost>(3);
        for (int i = 0; i < 3; i++) {
            Item item = getIngredientItem(recipe, i);
            int count = getIngredientCount(recipe, i);
            if (item != null && item != Items.AIR && count > 0) costs.add(new GunsmithBlueprint.Cost(item, count));
        }
        return costs;
    }

    private static boolean affordable(Player p, int recipe, List<GunsmithBlueprint.Cost> costs) {
        if (p == null || p.isSpectator() || costs.isEmpty()) return false;
        if (p.isCreative()) return true;
        WeaponSpec spec = weaponForRecipe(recipe);
        if (spec != null && rarityOfSpec(spec) == ArsenalRarity.EXOTIC) {
            if (PlayerWallet.glimmer(p) < 1500 || PlayerWallet.legendaryShards(p) < 10) return false;
        }
        return costs.stream().allMatch(c -> countInInventory(p, c.item()) >= c.count());
    }

    public static boolean canCraft(Player p, int recipe) {
        return affordable(p, recipe, costs(p, recipe));
    }

    public static void tryCraftOnServer(ServerPlayer p, int recipe) {
        var costs = costs(p, recipe);
        if (!affordable(p, recipe, costs)) {
            p.displayClientMessage(Component.literal("Weapons past Uncommon require Foundry Engram Crafting & Focusing."), true);
            return;
        }
        WeaponSpec spec = weaponForRecipe(recipe);
        if (!p.isCreative() && spec != null && rarityOfSpec(spec) == ArsenalRarity.EXOTIC) {
            if (!PlayerWallet.spend(p, 1500, 0, 10, 0)) return;
        }
        var result = createResultStack(recipe);
        if (result.isEmpty()) return;
        if (!p.isCreative()) {
            for (var c : costs) consumeFromInventory(p, c.item(), c.count());
        }
        if (!p.addItem(result)) p.drop(result, false);
        p.getInventory().setChanged();
        p.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "block.smithing_table.use", .8f, 1.2f);
    }
}
