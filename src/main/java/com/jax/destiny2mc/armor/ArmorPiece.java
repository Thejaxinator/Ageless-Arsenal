package com.jax.destiny2mc.armor;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Canonical Destiny Master Armor Roster:
 * - 9 Complete 4-Piece Destiny Sets (4 Generic Progression + 5 Raid Legendary = 36 pieces)
 * - 11 Destiny Exotic Armor Pieces (Rank 0-20)
 */
public enum ArmorPiece {
    // --- Set #1: Cosmodrome Scavenger Rig (Common, Rank 5, 11 Total Armor) ---
    SCAVENGERS_HOOD("Scavenger's Hood", Suit.SCAVENGER, Type.HELMET),
    PATCHED_FIELD_VEST("Patched Field Vest", Suit.SCAVENGER, Type.CHESTPLATE),
    DRIFTERS_CARGO_PANTS("Drifter's Cargo Pants", Suit.SCAVENGER, Type.LEGGINGS),
    WORN_FRONTIER_BOOTS("Worn Frontier Boots", Suit.SCAVENGER, Type.BOOTS),

    // --- Set #2: Field-Forged Militia Plate (Uncommon, Rank 10, 15 Total Armor) ---
    MILITIA_VISOR("Militia Visor", Suit.MILITIA, Type.HELMET),
    RIVETED_CHESTPLATE("Riveted Chestplate", Suit.MILITIA, Type.CHESTPLATE),
    TACTICAL_GREAVES("Tactical Greaves", Suit.MILITIA, Type.LEGGINGS),
    IRONSHOD_SABATONS("Ironshod Sabatons", Suit.MILITIA, Type.BOOTS),

    // --- Set #3: Vanguard Knight-Errant Suit (Rare, Rank 15, 17 Armor, +1 Toughness) ---
    KNIGHT_ERRANT_HELM("Knight-Errant Helm", Suit.KNIGHT_ERRANT, Type.HELMET),
    VANGUARD_FIELD_PLATE("Vanguard Field Plate", Suit.KNIGHT_ERRANT, Type.CHESTPLATE),
    RANGERS_BRACED_LEGS("Ranger's Braced Legs", Suit.KNIGHT_ERRANT, Type.LEGGINGS),
    PATHFINDER_BOOTS("Pathfinder Boots", Suit.KNIGHT_ERRANT, Type.BOOTS),

    // --- Set #4: Iron Companion Regalia (World Legendary, Rank 20, 20 Armor, +1.5 Toughness) ---
    IRON_COMPANION_HELM("Iron Companion Helm", Suit.IRON_COMPANION, Type.HELMET),
    IRON_COMPANION_VESTMENTS("Iron Companion Vestments", Suit.IRON_COMPANION, Type.CHESTPLATE),
    IRONBREED_GREAVES("Ironbreed Greaves", Suit.IRON_COMPANION, Type.LEGGINGS),
    WOLFSWOOD_BOOTS("Wolfswood Boots", Suit.IRON_COMPANION, Type.BOOTS),

    // --- Set #5: Kabr's Suit (Vault of Glass Raid, Rank 20, 20 Armor, +2.5 Toughness) ---
    BATTLECAGE_OF_KABR("Battlecage of Kabr", Suit.KABR, Type.HELMET),
    KABRS_WRATH("Kabr's Wrath", Suit.KABR, Type.CHESTPLATE),
    LIGHT_OF_THE_GREAT_PRISM("Light of the Great Prism", Suit.KABR, Type.LEGGINGS),
    KABRS_FORCEFUL_GREAVES("Kabr's Forceful Greaves", Suit.KABR, Type.BOOTS),

    // --- Set #6: Willbreaker's Suit (Crota's End Raid, Rank 20, 20 Armor, +2.5 Toughness) ---
    WILLBREAKERS_WATCH("Willbreaker's Watch", Suit.WILLBREAKER, Type.HELMET),
    WILLBREAKERS_RESOLVE("Willbreaker's Resolve", Suit.WILLBREAKER, Type.CHESTPLATE),
    MARK_OF_THE_PIT("Mark of the Pit", Suit.WILLBREAKER, Type.LEGGINGS),
    WILLBREAKERS_GREAVES("Willbreaker's Greaves", Suit.WILLBREAKER, Type.BOOTS),

    // --- Set #7: Shadow of Rull (Leviathan Raid, Rank 20, 20 Armor, +3.0 Toughness) ---
    MASK_OF_RULL("Mask of Rull", Suit.RULL, Type.HELMET),
    CHASSIS_OF_RULL("Chassis of Rull", Suit.RULL, Type.CHESTPLATE),
    SHADOWS_MARK("Shadow's Mark", Suit.RULL, Type.LEGGINGS),
    GREAVES_OF_RULL("Greaves of Rull", Suit.RULL, Type.BOOTS),

    // --- Set #8: Spliced Cosmoclast (Plaguelands SIVA Raid, Rank 20, 20 Armor, +2.5 Toughness) ---
    COSMOCLAST_HELM("Cosmoclast Helm", Suit.COSMOCLAST, Type.HELMET),
    COSMOCLAST_PLATE("Cosmoclast Plate", Suit.COSMOCLAST, Type.CHESTPLATE),
    NANOMANIA_CUISSES("Nanomania Cuisses", Suit.COSMOCLAST, Type.LEGGINGS),
    SPLICERS_STRIDE("Splicer's Stride", Suit.COSMOCLAST, Type.BOOTS),

    // --- Set #9: Resonant Witness (Dread Monoliths Raid, Rank 20, 20 Armor, +3.0 Toughness) ---
    CROWN_OF_THE_FIRST_DISCIPLE("Crown of the First Disciple", Suit.RESONANT_WITNESS, Type.HELMET),
    VESTMENTS_OF_THE_UPENDED("Vestments of the Upended", Suit.RESONANT_WITNESS, Type.CHESTPLATE),
    SUBJUGATORS_GREAVES("Subjugator's Greaves", Suit.RESONANT_WITNESS, Type.LEGGINGS),
    TREADS_OF_FINALITY("Treads of Finality", Suit.RESONANT_WITNESS, Type.BOOTS),

    // --- 11 Destiny Exotic Armors (Rank 0-20) ---
    HELM_OF_SAINT_14("Helm of Saint-14", Suit.SAINT14, Type.HELMET),
    THE_ARMAMENTARIUM("The Armamentarium", Suit.ARMAMENTARIUM, Type.CHESTPLATE),
    MASK_OF_BAKRIS("Mask of Bakris", Suit.BAKRIS, Type.HELMET),
    NECROTIC_GRIP("Necrotic Grip", Suit.NECROTIC_GRIP_SUIT, Type.CHESTPLATE),
    ACTIUM_WAR_RIG("Actium War Rig", Suit.ACTIUM_WAR_RIG_SUIT, Type.CHESTPLATE),
    SYNTHOCEPS("Synthoceps", Suit.SYNTHOCEPS_SUIT, Type.CHESTPLATE),
    HEART_OF_INMOST_LIGHT("Heart of Inmost Light", Suit.INMOST_LIGHT_SUIT, Type.CHESTPLATE),
    LUCKY_PANTS("Lucky Pants", Suit.LUCKY_PANTS_SUIT, Type.LEGGINGS),
    CELESTIAL_NIGHTHAWK("Celestial Nighthawk", Suit.NIGHTHAWK_SUIT, Type.HELMET),
    NEZARECS_SIN("Nezarec's Sin", Suit.NEZAREC_SUIT, Type.HELMET),
    LION_RAMPANT("Lion Rampant", Suit.LION_RAMPANT_SUIT, Type.BOOTS);

    public final String id, displayName, setName, source, trait, description;
    public final boolean exotic;
    public final int defense;
    public final float toughness, knockback;
    public final Suit suit;
    public final Type type;

    ArmorPiece(String name, Suit suit, Type type) {
        this.id = name().toLowerCase(Locale.ROOT);
        this.displayName = name;
        this.suit = suit;
        this.type = type;
        this.setName = suit.label;
        this.source = suit.source;
        this.trait = suit.trait;
        this.description = suit.description;
        this.exotic = suit.exotic;
        this.defense = suit.protection.get(type);
        this.toughness = suit.toughness;
        this.knockback = suit.knockback;
    }

    public static ResourceLocation key(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    public enum Suit {
        SCAVENGER("Cosmodrome Scavenger Rig", "Cosmodrome • Common", "Muffled Step (2pc)",
                "2pc: -25% firearm cave acoustic aggro radius (32->24m) & +32 Primary ammo reserve.",
                "ether_induction_coil", 2, 4, 3, 2, 12, 0f, 0f, false),
        MILITIA("Field-Forged Militia Plate", "EDZ Frontier • Uncommon", "Braced Stance (2pc)",
                "2pc: -30% ADS flinch & +15% weapon ready/stow handling.",
                "ether_induction_coil", 3, 6, 4, 2, 15, 0.5f, 0f, false),
        KNIGHT_ERRANT("Vanguard Knight-Errant Suit", "The Last City • Rare", "Frontier Recon (2pc) & Breaker's Resupply (3pc)",
                "2pc: -15% burn/splash dmg + 20m elite outline. 3pc: Matching shield break refunds 20% Special mag + handling.",
                "ether_induction_coil", 3, 6, 5, 3, 20, 1.0f, 0f, false),
        IRON_COMPANION("Iron Companion Regalia", "Felwinter Peak • Legendary", "Ironborne Poise (2pc) & Strength of the Pack (3pc)",
                "2pc: +1.5 Toughness & 35% KB resist. 3pc: Elite/low-HP kills heal 2 Hearts & -2s Subclass ability CD.",
                "breech_seal", 3, 8, 6, 3, 26, 1.5f, 0.08f, false),
        KABR("Kabr Suit", "Vault of Glass • Vex", "Glass Lattice (2pc) & Aegis of the Conflux (3pc)",
                "2pc: -18% projectile dmg & Radiolaria immunity. 3pc: 3 rapid crits rewind 15% mag & drop Chronometric Mote (-2.5s CD).",
                "conduit_lens", 3, 8, 6, 3, 28, 2.5f, 0f, false),
        WILLBREAKER("Willbreaker", "Crota's End • Hive", "Tithe of the Pit (2pc) & Sword Logic Ascendant (3pc)",
                "2pc: -20% melee/blast/poison dmg & melee kill purges Wither/Poison. 3pc: Sword Logic x4 (+24% dmg) & DoT Void Traces.",
                "runed_marrow", 3, 8, 6, 3, 28, 2.5f, 0f, false),
        RULL("Rull Suit", "Leviathan • Cabal", "Imperial Land Tank (2pc) & Opulent Colossus (3pc)",
                "2pc: +2 Toughness, 50% KB resist, 35% Brick on shield break. 3pc: Brick/Orb pickup empowers Heavy stagger blasts.",
                "breech_seal", 3, 8, 6, 3, 30, 3.0f, 0.12f, false),
        COSMOCLAST("Spliced Cosmoclast", "Plaguelands • SIVA Raid", "Directive: Replicate (2pc) & Perfected Swarm (3pc)",
                "2pc: +15% sprint mobility & <30% HP nanite blind vent. 3pc: +2 Scorch SIVA seekers & Subclass cast splices weapons for 8s.",
                "ether_induction_coil", 3, 8, 6, 3, 29, 2.5f, 0.05f, false),
        RESONANT_WITNESS("Resonant Witness", "Dread Monoliths • Raid", "Harmonic Dissonance (2pc) & The Upended (3pc)",
                "2pc: -25% CC/Warden sonic dmg & +15% matched shield dmg. 3pc: Primer/Elite kill grants 10s 2.0x Subclass CD & Energy Orb.",
                "resonant_tine", 3, 8, 6, 3, 30, 3.0f, 0.10f, false),

        // --- 11 Destiny Exotic Suits ---
        SAINT14("Saint-14", "The Last City • Titan", "Starless Night",
                "R0: Blinds foes entering Ward of Dawn / Rifts. R20: Regenerating Void Overshield on Ward entry & melee finishers.",
                "conduit_lens", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        ARMAMENTARIUM("Armamentarium", "The Last City • Titan", "Firepower Ordnance",
                "R0: Bonus Grenade cooldown refund window. R20: Grenade kills spawn Energy Orbs & grenade casts auto-load 25% Heavy.",
                "breech_seal", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        BAKRIS("House Salvation", "Europa • Fallen", "Light Shift",
                "R0: Converts Dodge into 10-block Shift-Blink. R20: Slows nearby foes on shift & grants 10s +25% Arc/Stasis Surge.",
                "ether_induction_coil", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        NECROTIC_GRIP_SUIT("Weapons of Sorrow", "Throne World • Warlock", "Grasp of the Devourer",
                "R0: Melees apply escalating Necrotic DoT. R20: Poisoned kills burst 6m contagion chaining off Weapons of Sorrow.",
                "runed_marrow", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        ACTIUM_WAR_RIG_SUIT("Vanguard Heavy", "The Last City • Titan", "War Rig Overdrive",
                "R0: Auto-loads 10% of Auto Rifle & MG mags every 1.5s. R20: Sustained fire ramps stability & up to +15% AR/MG damage.",
                "breech_seal", 3, 8, 6, 3, 32, 2.5f, 0.05f, true),
        SYNTHOCEPS_SUIT("Biotic Frame", "Sol • Titan", "Biotic Enhancements",
                "R0: +50% Quick-Melee lunge & melee damage when 3+ foes within 8m. R20: Lingers 5s & buffs Super/Glaive/Sword +35%.",
                "dark_ether_bellows", 3, 8, 6, 3, 32, 2.5f, 0.05f, true),
        INMOST_LIGHT_SUIT("Paracausal Core", "The Last City • Titan", "Overflowing Light x2",
                "R0: Casting any Subclass ability empowers the other slots (+regen & +potency) for 8s. R20: Stacks up to 2x.",
                "inversion_knot", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        LUCKY_PANTS_SUIT("Tex Mechanica", "Frontier • Hunter", "Illegally Modded Holster",
                "R0: Extreme HC/Sidearm ready speed, holster auto-load, & aerial accuracy. R20: Swapping to full HC stacks +40% crit boss DPS.",
                "ether_induction_coil", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        NIGHTHAWK_SUIT("Solar Hawk", "The Last City • Hunter", "Hawkeye Hack",
                "R0: Condenses Golden Gun into 1 instant 6x precision shot. R20: Sniper/LFR crit kills refund +6% Super energy.",
                "conduit_lens", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        NEZAREC_SUIT("Abyssal Reliquary", "Lunar Pyramid • Warlock", "Abyssal Surge",
                "R0: Void weapon/ability kills grant Abyssal Extractors. R20: Accelerates all Subclass ability & Super recharge by 2.5x.",
                "resonant_tine", 3, 8, 6, 3, 32, 2.5f, 0f, true),
        LION_RAMPANT_SUIT("Jump-Jet Frame", "The Last City • Titan", "Jump-Jet Stabilizers",
                "R0: -50% fall impact & full hip-fire accuracy midair. R20: Zero airborne spread penalty on Rockets, GLs, & Bows.",
                "breech_seal", 3, 8, 6, 3, 32, 2.5f, 0f, true);

        public final String id, label, source, trait, description, repairItem;
        public final Map<Type, Integer> protection;
        public final int multiplier;
        public final float toughness, knockback;
        public final boolean exotic;
        public final Holder<ArmorMaterial> holder;

        Suit(String label, String source, String trait, String description, String repairItem,
             int head, int chest, int legs, int feet, int multiplier,
             float toughness, float knockback, boolean exotic) {
            this.id = name().toLowerCase(Locale.ROOT);
            this.label = label;
            this.source = source;
            this.trait = trait;
            this.description = description;
            this.repairItem = repairItem;
            this.protection = Map.of(Type.HELMET, head, Type.CHESTPLATE, chest, Type.LEGGINGS, legs, Type.BOOTS, feet, Type.BODY, 0);
            this.multiplier = multiplier;
            this.toughness = toughness;
            this.knockback = knockback;
            this.exotic = exotic;
            this.holder = DeferredHolder.create(Registries.ARMOR_MATERIAL, ResourceLocation.fromNamespaceAndPath("destiny2mc", id));
        }

        ArmorMaterial material() {
            Supplier<Ingredient> repair = () -> {
                var item = BuiltInRegistries.ITEM.get(key(repairItem));
                return Ingredient.of(item != Items.AIR ? item : Items.IRON_INGOT);
            };
            return new ArmorMaterial(protection, exotic ? 18 : 14, SoundEvents.ARMOR_EQUIP_IRON, repair,
                    List.of(new ArmorMaterial.Layer(key(id))), toughness, knockback);
        }
    }
}
