package com.jax.destiny2mc.vendor;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoSystem;
import com.jax.destiny2mc.progression.ProgressionItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Vanguard Quartermaster & Banshee-44 Bounty Board Catalog:
 * - 14 Tactical Daily Bounties + 4 Weekly Pinnacle Bounties (4 Daily + 2 Weekly active per rotation).
 * - 10 Quartermaster Exchange Offers for Foundry Calibration Data, Cores, Engrams, Mod Packs, and Munitions.
 */
public final class VendorCatalog {
    public enum BountyKind {
        FACTION_SLAYER,
        PRECISION_KILLS,
        FOUNDRY_ARCHETYPE,
        ELEMENTAL_ABILITY,
        BOSS_HUNT,
        ELITE_HUNT
    }

    public record BountySpec(
            String id,
            String title,
            String description,
            boolean weekly,
            BountyKind kind,
            String targetFilter,
            int goal,
            int careerXpReward,
            int vanguardRepReward,
            int glimmerReward,
            int modCompReward,
            int shardReward,
            ResourceLocation bonusItem,
            int bonusCount
    ) {}

    public record ShopOffer(
            int id,
            String title,
            String subtitle,
            int requiredVanguardRank,
            int glimmerCost,
            int modCompCost,
            int shardCost,
            int coreCost,
            ResourceLocation resultItem,
            int resultCount,
            ResourceLocation extraItem,
            int extraCount
    ) {
        public ItemStack iconStack() {
            Item item = BuiltInRegistries.ITEM.get(resultItem);
            return new ItemStack(item, Math.max(1, resultCount));
        }
    }

    public static final List<BountySpec> DAILY_POOL = List.of(
            new BountySpec("d_fallen", "Eliksni Scavenger Sweep", "Defeat 15 Fallen combatants in any region.",
                    false, BountyKind.FACTION_SLAYER, "fallen", 15, 110, 60, 650, 2, 0,
                    ResourceLocation.fromNamespaceAndPath("destiny2mc", "ether_induction_coil"), 4),
            new BountySpec("d_hive", "Cull the Brood", "Defeat 15 Hive combatants across the Frontier.",
                    false, BountyKind.FACTION_SLAYER, "hive", 15, 110, 60, 650, 2, 0,
                    ResourceLocation.fromNamespaceAndPath("destiny2mc", "runed_marrow"), 4),
            new BountySpec("d_vex", "Network Interdiction", "Shatter 15 Vex constructs.",
                    false, BountyKind.FACTION_SLAYER, "vex", 15, 110, 60, 650, 2, 0,
                    ResourceLocation.fromNamespaceAndPath("destiny2mc", "conduit_lens"), 4),
            new BountySpec("d_cabal", "Break the Phalanx", "Defeat 15 Imperial Cabal soldiers.",
                    false, BountyKind.FACTION_SLAYER, "cabal", 15, 110, 60, 650, 2, 0,
                    ResourceLocation.fromNamespaceAndPath("destiny2mc", "breech_seal"), 4),
            new BountySpec("d_darkness", "Shadow Containment", "Defeat 12 Taken, Scorn, Dread, or Corpus foes.",
                    false, BountyKind.FACTION_SLAYER, "darkness", 12, 125, 70, 750, 3, 1,
                    ProgressionItems.RARE_ENGRAM, 1),
            new BountySpec("d_precision", "Banshee's Marksmanship", "Land 12 precision final blows or weakpoint kills.",
                    false, BountyKind.PRECISION_KILLS, "any", 12, 130, 75, 800, 3, 1,
                    ProgressionItems.FOUNDRY_CALIBRATION_DATA, 1),
            new BountySpec("d_rifle_test", "Foundry Rifle Field-Test", "Defeat 16 enemies with Auto, Pulse, or Scout Rifles.",
                    false, BountyKind.FOUNDRY_ARCHETYPE, "rifle", 16, 120, 65, 700, 3, 0,
                    ProgressionItems.FOUNDRY_CALIBRATION_DATA, 1),
            new BountySpec("d_side_hc", "Close-Quarters Calibration", "Defeat 15 enemies with Hand Cannons, SMGs, or Sidearms.",
                    false, BountyKind.FOUNDRY_ARCHETYPE, "cqc", 15, 120, 65, 700, 3, 0,
                    ProgressionItems.RARE_ENGRAM, 1),
            new BountySpec("d_special_test", "Omolon Special Prototype", "Defeat 12 enemies with Fusion Rifles, Shotguns, Snipers, Glaives, or Trace Rifles.",
                    false, BountyKind.FOUNDRY_ARCHETYPE, "special", 12, 135, 75, 850, 3, 2,
                    ProgressionItems.FOUNDRY_CALIBRATION_DATA, 1),
            new BountySpec("d_blade_bow", "Silent Blade & Draw", "Defeat 14 enemies with Bows, Swords, Polearms, or Gunblades.",
                    false, BountyKind.FOUNDRY_ARCHETYPE, "melee_bow", 14, 120, 65, 700, 3, 1,
                    ProgressionItems.MAINTENANCE_KIT, 1),
            new BountySpec("d_paracausal", "Paracausal Conduit", "Score 15 Ability hits or Elemental-primed final blows.",
                    false, BountyKind.ELEMENTAL_ABILITY, "ability", 15, 140, 80, 800, 2, 2,
                    ResourceLocation.fromNamespaceAndPath("destiny2mc", "mote_of_light"), 4),
            new BountySpec("d_elites", "High-Value Targets", "Eliminate 5 Elite faction combatants (45+ HP).",
                    false, BountyKind.ELITE_HUNT, "elite", 5, 150, 85, 950, 3, 2,
                    ProgressionItems.RARE_ENGRAM, 1)
    );

    public static final List<BountySpec> WEEKLY_POOL = List.of(
            new BountySpec("w_bosses", "Pinnacle: Vanguard Strike Directive", "Defeat 2 Faction, Stronghold, or Sigil Bosses.",
                    true, BountyKind.BOSS_HUNT, "boss", 2, 360, 200, 2500, 6, 6,
                    ProgressionItems.LEGENDARY_ENGRAM, 1),
            new BountySpec("w_veterans", "Pinnacle: Frontier Purge", "Eliminate 15 Elite or Boss faction combatants.",
                    true, BountyKind.ELITE_HUNT, "elite_or_boss", 15, 340, 180, 2200, 6, 5,
                    ProgressionItems.POLARIZATION_CORE, 1),
            new BountySpec("w_calib_master", "Pinnacle: Banshee-44 Master Calibration", "Score 30 Precision Kills across any Arsenal firearms.",
                    true, BountyKind.PRECISION_KILLS, "any", 30, 320, 175, 2000, 8, 5,
                    ProgressionItems.FOUNDRY_CALIBRATION_DATA, 2),
            new BountySpec("w_paracausal_surge", "Pinnacle: Light & Void Mastery", "Land 40 Ability hits or Elemental-primed kills.",
                    true, BountyKind.ELEMENTAL_ABILITY, "ability", 40, 350, 190, 2200, 5, 6,
                    ProgressionItems.LEGENDARY_ENGRAM, 1)
    );

    public static final List<ShopOffer> SHOP_OFFERS = List.of(
            new ShopOffer(0, "Foundry Calibration Data", "Required for Legendary Synthesis & Perk Refactoring",
                    1, 1100, 2, 0, 0, ProgressionItems.FOUNDRY_CALIBRATION_DATA, 1, null, 0),
            new ShopOffer(1, "Field Maintenance Kit", "4-use bore cleaning brush (+50% Cleanliness, clears jams)",
                    1, 350, 0, 0, 0, ProgressionItems.MAINTENANCE_KIT, 1, null, 0),
            new ShopOffer(2, "Vanguard Munition Resupply", "8x Primary Ammo + 6x Special Ammo Bricks",
                    1, 250, 0, 0, 0, ProgressionItems.PRIMARY_AMMO, 8,
                    ResourceLocation.fromNamespaceAndPath("destiny2mc", "special_ammo"), 6),
            new ShopOffer(3, "Heavy Ordinance Pack", "2x Heavy Ammo Bricks for Rockets, MGs & Linear Fusions",
                    1, 550, 1, 0, 0, ResourceLocation.fromNamespaceAndPath("destiny2mc", "heavy_ammo"), 2, null, 0),
            new ShopOffer(4, "Encrypted Rare Engram", "Decode at Foundry for Rare Rank 0-20 gear",
                    1, 850, 2, 0, 0, ProgressionItems.RARE_ENGRAM, 1, null, 0),
            new ShopOffer(5, "Enhancement Core", "Wallet +1 Enhancement Core for Awakening & Catalysts",
                    1, 1600, 0, 4, 0, ProgressionItems.ENERGY_ORB, 1, null, 0),
            new ShopOffer(6, "Warframe Mod Card Pack", "Unpacks randomized Tenno weapon/melee mod cards",
                    1, 950, 3, 0, 0, ResourceLocation.fromNamespaceAndPath("destiny2mc", "mod_pack"), 1, null, 0),
            new ShopOffer(7, "Encrypted Legendary Engram", "Requires Vanguard Rank 2 • Focusable at Foundry",
                    2, 2200, 0, 7, 0, ProgressionItems.LEGENDARY_ENGRAM, 1, null, 0),
            new ShopOffer(8, "Polarization Core (Forma)", "Requires Vanguard Rank 2 • Rank 30 Polarize / Forma",
                    2, 3200, 0, 10, 1, ProgressionItems.POLARIZATION_CORE, 1, null, 0),
            new ShopOffer(9, "SIVA Nanite Canister (x4)", "Requires Vanguard Rank 3 • Plaguelands SIVA Particulate",
                    3, 1500, 0, 4, 0, ProgressionItems.SIVA_PARTICULATE, 4, null, 0)
    );

    private VendorCatalog() {}

    public static BountySpec byId(String id) {
        if (id == null) return null;
        for (BountySpec b : DAILY_POOL) if (b.id().equals(id)) return b;
        for (BountySpec b : WEEKLY_POOL) if (b.id().equals(id)) return b;
        return null;
    }

    /** Returns 4 rotating Daily Bounties + 2 Weekly Pinnacle Bounties for the given rotation seed. */
    public static List<BountySpec> activeBoard(long dayIndex, int personalRefreshSalt) {
        List<BountySpec> dailies = new ArrayList<>(DAILY_POOL);
        Collections.shuffle(dailies, new Random(dayIndex * 1315423911L + personalRefreshSalt * 977L));
        List<BountySpec> weeklies = new ArrayList<>(WEEKLY_POOL);
        Collections.shuffle(weeklies, new Random((dayIndex / 7L) * 2654435761L + 17L));

        List<BountySpec> out = new ArrayList<>(6);
        for (int i = 0; i < 4 && i < dailies.size(); i++) out.add(dailies.get(i));
        for (int i = 0; i < 2 && i < weeklies.size(); i++) out.add(weeklies.get(i));
        return List.copyOf(out);
    }

    public static ItemStack bonusStack(BountySpec spec) {
        if (spec == null || spec.bonusItem() == null || spec.bonusCount() <= 0) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(spec.bonusItem());
        return new ItemStack((ItemLike) item, spec.bonusCount());
    }

    /** Grants Heavy Ammo cleanly via registry lookup if present. */
    public static Item heavyAmmoItem() {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", "heavy_ammo"));
        return item != null ? item : (Item) ModRegistries.SPECIAL_AMMO.get();
    }
}
