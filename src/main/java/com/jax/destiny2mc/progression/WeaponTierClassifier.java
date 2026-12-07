package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.armor.ArsenalArmorItem;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Authoritative classification table for all Destiny, Marathon, SIVA, Faction, Starter,
 * and Exotic weapons/armor: Rarity Tier, Archetype Key, Faction Salvage binding, Acoustic Radius,
 * SIVA Splice membership, and Exotic Awakening specifications.
 */
public final class WeaponTierClassifier {
    public record ExoticAwakeningSpec(
            String faction,
            Item vanillaCatalystMaterial,
            int vanillaCount,
            String r0Title,
            String r0Summary,
            String r20Title,
            String r20Summary
    ) {
        public Item salvageItem() {
            return FactionComponents.itemForFaction(faction);
        }
    }

    public static final Set<String> SIVA_WEAPONS = Set.of(
            "outbreak_perfected",
            "genesis_chain",
            "chaos_dogma",
            "quantiplasm",
            "ex_machina",
            "steel_medulla",
            "young_wolfs_howl"
    );

    public static final Set<String> SILENT_ZERO_ACOUSTIC_IDS = Set.of(
            "le_monarque",
            "ce_tactical_sidearm"
    );

    public static final Set<String> COMMON_WEAPONS = Set.of(
            "khvostov_7g_02", "ded_acumen", "marshal_a0"
    );

    public static final Set<String> UNCOMMON_WEAPONS = Set.of(
            "wire_rifle", "vex_slap_rifle", "cabal_slug_rifle"
    );

    public static final Set<String> RARE_WEAPONS = Set.of(
            "hive_boomer", "scorn_crossbow", "taken_shrapnel_launcher", "subjugator_glaive",
            "six_dreg_pride", "murmur", "strangers_rifle", "skyburners_annex_scout",
            "stolen_will", "subjugators_shard",
            // Marathon Rare Runner Workhorses (4)
            "ce_tactical_sidearm", "overrun_ar", "copperhead_rf", "misriah_2442"
    );

    /** Authoritative 45 Exotic Weapons (44 Destiny Exotics + 1 Marathon Tau Ceti Exotic). */
    public static final Map<String, ExoticAwakeningSpec> EXOTIC_SPECS = Map.ofEntries(
            // --- Kinetic & Primary Exotics (18) ---
            Map.entry("khvostov_7g_0x", new ExoticAwakeningSpec("fallen", Items.COPPER_INGOT, 16,
                    "Eyes Up, Guardian", "Crisp recoil; every 7th round deals bonus precision damage.",
                    "The Right Choice", "7th shot ricochets up to 4 foes; Orb of Power empowers next mag with high-crit ricochets.")),
            Map.entry("sweet_business", new ExoticAwakeningSpec("cabal", Items.IRON_INGOT, 16,
                    "Payday", "150-round spooling rotary drum with accurate hip-fire.",
                    "Business Time", "Ammo Brick pickup auto-reloads drum; spun-up fire shoots explosive micro-shells every 12th round + 40% flinch resist.")),
            Map.entry("monte_carlo", new ExoticAwakeningSpec("fallen", Items.IRON_INGOT, 16,
                    "Monte Carlo Method", "Hits shave Melee cooldown; Quick-Melee uses bayonet for +25% reach.",
                    "Markov Chain", "Kills stack up to 5x (+65% dmg); melee/bayonet kill refills mag & 50% chance to fully refund Melee charge.")),
            Map.entry("cerberus_plus_1", new ExoticAwakeningSpec("scorn", Items.COPPER_INGOT, 16,
                    "Four-Headed Dog", "Fires 4 erratic kinetic pellets simultaneously; tighter bore in ADS.",
                    "Spread Shot Package", "Hold [R] toggles slower heavy shotgun-slug cluster that shreds shields & staggers brutes.")),
            Map.entry("outbreak_perfected", new ExoticAwakeningSpec("fallen", Items.REDSTONE_BLOCK, 8,
                    "The Corruption Spreads", "Rapid hits & precision kills spawn homing SIVA nanite swarms.",
                    "Parasitism", "Nanite-infested foes take up to +45% escalating damage from SIVA & Elemental detonations; nanite kills spawn seekers.")),
            Map.entry("graviton_lance", new ExoticAwakeningSpec("taken", Items.ENDER_PEARL, 8,
                    "Black Hole", "2nd burst round has zero falloff, high crit multiplier, & ragdoll knockback.",
                    "Cosmology", "Kills implode into Void singularities & Axion seekers chaining Volatile blasts + feeding Grenade energy.")),
            Map.entry("riskrunner", new ExoticAwakeningSpec("fallen", Items.AMETHYST_SHARD, 16,
                    "Arc Conductor", "Taking any Arc damage grants 50% Arc DR for 6s.",
                    "Superconductor", "While active, 50% chance to chain forked lightning, return rounds from thin air, & Jolt shielded elites.")),
            Map.entry("dead_mans_tale", new ExoticAwakeningSpec("cabal", Items.GOLD_INGOT, 12,
                    "Dark Forged Trigger", "Lever-action scout; hip-fire boosts RPM to 150 & removes strafe penalty.",
                    "Cranial Spike", "Chaining precision hits stacks up to 5x range, AA, reload, & +40% precision damage.")),
            Map.entry("ace_of_spades", new ExoticAwakeningSpec("vex", Items.GOLD_INGOT, 12,
                    "Firefly & Third Eye", "ADS threat radar; precision kills trigger Solar blast & fast reload.",
                    "Memento Mori", "Reloading after kill loads 6x 1.3x damage rounds persisting until fired + Outlaw handling.")),
            Map.entry("sunshot", new ExoticAwakeningSpec("cabal", Items.BLAZE_POWDER, 12,
                    "Sunburn", "Explosive Solar slugs with zero blast falloff & high stagger.",
                    "Sunblast", "All kills erupt in Solar combustion applying 40 Scorch stacks to neighbors, chaining explosions.")),
            Map.entry("thorn", new ExoticAwakeningSpec("hive", Items.SOUL_SAND, 16,
                    "Mark of the Devourer", "Piercing rounds inflict lingering necrotic poison DoT.",
                    "Soul Devourer", "Kills drop Soulfire Remnants; pickup overflows mag up to 2x, doubles poison DoT for 8s, & restores Melee energy.")),
            Map.entry("crimson", new ExoticAwakeningSpec("cabal", Items.REDSTONE, 16,
                    "Banned Weapon", "3-round burst revolver + restorative Quick-Melee bayonet.",
                    "Cruel Remedy", "Kills heal 2.5 Hearts & start regen; precision kills refill magazine from thin air.")),
            Map.entry("the_last_word", new ExoticAwakeningSpec("fallen", Items.GOLD_INGOT, 12,
                    "Fan Fire", "Full-auto hip-fire revolver with hip stability & reload.",
                    "Hip-Fire Grip Supreme", "Hip-fire crits stack up to 4x draw speed, pinpoint hip accuracy, & +30% crit damage.")),
            Map.entry("the_first_curse", new ExoticAwakeningSpec("vex", Items.GOLD_INGOT, 12,
                    "Dead Eye", "ADS grants extreme range, ADS move speed, & zero bloom.",
                    "The First Curse", "First precision kill per mag refills cylinder from reserves & locks +25% range, stability, & flinch immunity until reload.")),
            Map.entry("first_and_last", new ExoticAwakeningSpec("dread", Items.GOLD_INGOT, 16,
                    "Twin Tex Legends", "Alternates Last Word hip fan-fire & First Curse precision slugs.",
                    "Yin and Yang", "Hip hits mark target for 2x crit ADS execution; ADS crit kills reload both cylinders & grant 6s Amplified haste.")),
            Map.entry("necrochasm", new ExoticAwakeningSpec("hive", Items.ECHO_SHARD, 4,
                    "Cursebringer", "Precision kills trigger Cursed Thrall Arc-poison explosion.",
                    "Desperation", "Reloading after precision/Thrall kill boosts RPM to 900 with max stability & spreads necrotic poison.")),
            Map.entry("vex_mythoclast", new ExoticAwakeningSpec("vex", Items.AMETHYST_SHARD, 16,
                    "Timeless Mythoclast", "Full-auto single Solar fusion bolts using Primary ammo.",
                    "Temporal Unlimiter", "Kills build up to 6 Overcharge stacks; Hold [R] swaps to 3-shot Linear Fusion Railgun mode.")),
            Map.entry("le_monarque", new ExoticAwakeningSpec("taken", Items.AMETHYST_SHARD, 16,
                    "Poison Arrows", "Quick release after full draw inflicts lingering Void poison.",
                    "Butterfly's Grace", "Perfect-draw crits burst a 5-block Void poison cloud applying -15% Weaken & Unrelenting heal on rapid kills.")),

            // --- Special Ammo Exotics (14) ---
            Map.entry("izanagis_burden", new ExoticAwakeningSpec("fallen", Items.QUARTZ, 16,
                    "Honed Edge", "Hold [R] compresses up to 4 Special rounds into 1 super-bullet.",
                    "Peerless Edge (4x)", "Full 4x Honed Edge multiplier (5x w/ Catalyst) + Outlaw reload on crit kill.")),
            Map.entry("cloudstrike", new ExoticAwakeningSpec("fallen", Items.COPPER_INGOT, 16,
                    "Mortal Polarity", "Precision kills strike an Arc lightning bolt at victim.",
                    "Stormbringer", "3 rapid precision hits summon a localized Thunderstorm repeatedly Jolting & spawning Ionic Traces.")),
            Map.entry("ice_breaker", new ExoticAwakeningSpec("vex", Items.BLAZE_POWDER, 12,
                    "No Backpack", "Regenerates 1 Solar round every 4s or on other-weapon kill; cannot manual-reload.",
                    "Ice Breaker Ignition", "Kills combust targets; hitting Scorched/Frozen targets triggers instant Solar Ignition & +50% battery regen.")),
            Map.entry("the_chaperone", new ExoticAwakeningSpec("cabal", Items.LEATHER, 12,
                    "Precision Slug", "Pinpoint single slug + whip-crack reload + lightweight sprint boost.",
                    "The Roadborn", "Precision kill grants 8s of +40% range, faster ROF, handling, & +25% crit slug damage.")),
            Map.entry("conditional_finality", new ExoticAwakeningSpec("dread", Items.BLAZE_POWDER, 12,
                    "Split Decision", "Barrel 1 triangular Stasis spread; Barrel 2 circular Solar spread.",
                    "Paracausal Pellets", "Majority Barrel 1 pellets Freeze elites/bosses; Barrel 2 Ignites in a dual-element shatter blast.")),
            Map.entry("lord_of_wolves", new ExoticAwakeningSpec("fallen", Items.BLAZE_POWDER, 12,
                    "Shrapnel Launcher", "5-round Solar flame burst.",
                    "Release the Wolves", "Hold [R] toggles 10-round full-auto Solar stream stacking heavy Scorch.")),
            Map.entry("telesto", new ExoticAwakeningSpec("taken", Items.AMETHYST_SHARD, 16,
                    "Unplanned Reprieve", "7 sticky proximity Void fusion bolts.",
                    "Harbinger's Pulse", "Bolt multikills reload Telesto & Primary weapon + spawn Volatile Void seekers.")),
            Map.entry("jotunn", new ExoticAwakeningSpec("cabal", Items.BLAZE_POWDER, 12,
                    "Charge Shot", "Homing Solar artillery fireball leaving napalm patch.",
                    "Incandescent Shield-Cracker", "Shielded hits detonate oversized disorienting Solar blast spreading 50 Scorch stacks.")),
            Map.entry("merciless", new ExoticAwakeningSpec("vex", Items.GOLD_INGOT, 12,
                    "Conserve Momentum", "Non-lethal bursts progressively shorten charge time until kill.",
                    "Impetus", "Reloading after high-momentum kill grants +50% damage for 6s.")),
            Map.entry("coldheart", new ExoticAwakeningSpec("vex", Items.AMETHYST_SHARD, 16,
                    "Cold Fusion", "Zero-recoil continuous Arc laser beam.",
                    "Longest Winter", "Sustained lock ramps damage up to +80% & spawns Ionic Traces recharging Subclass abilities.")),
            Map.entry("prometheus_lens", new ExoticAwakeningSpec("vex", Items.QUARTZ, 16,
                    "Prismatic Inferno", "Solar beam + expanding Scorch heat bubble.",
                    "Flame Refraction", "Kills return ammo from reserves to active mag + chain Solar Ignitions at max bubble.")),
            Map.entry("witherhoard", new ExoticAwakeningSpec("taken", Items.SOUL_SAND, 16,
                    "Primeval's Torment", "5-block corrupted floor blight pool OR direct-burrow heavy DoT.",
                    "Silent Alarm & Blighted Tally", "Direct-stuck targets take +20% damage in floor blight; stowing for 2.5s auto-reloads.")),
            Map.entry("forerunner", new ExoticAwakeningSpec("cabal", Items.IRON_INGOT, 16,
                    "Full Stop", "2x scope tactical magnum with high unshielded crit multiplier.",
                    "The Rock", "After precision kill, Hold [R] consumes 6 Special rounds to throw a high-blast Fragmentation Grenade.")),
            Map.entry("arbalest", new ExoticAwakeningSpec("scorn", Items.QUARTZ, 16,
                    "Compounding Force", "Massive bonus damage to ALL elemental shields + pierces Phalanx/Barriers.",
                    "Disruption Break", "Breaking any shield refills mag from reserves & applies +50% Kinetic vulnerability for 6s.")),

            // --- Heavy Ammo Exotics (6) ---
            Map.entry("whisper_of_the_worm", new ExoticAwakeningSpec("taken", Items.ECHO_SHARD, 4,
                    "Mulligan & Blight Optics", "High-contrast Deep Dark scope; 25% missed-shot return.",
                    "White Nail", "3 rapid precision hits refill 3-round mag from thin air + scoped Whispered Breathing +35% crit DPS.")),
            Map.entry("darci", new ExoticAwakeningSpec("vex", Items.AMETHYST_SHARD, 16,
                    "Personal Assistant", "0.4s ADS lock displays HP/shield telemetry & weakpoint outline.",
                    "Target Acquired", "Locked crits gain near-zero recoil, +30% crit damage, & apply Arc Jolt every 2nd hit.")),
            Map.entry("tractor_cannon", new ExoticAwakeningSpec("cabal", Items.ENDER_PEARL, 8,
                    "Repulsor Force", "Gravitational Void impulse wave + Suppresses enemy abilities.",
                    "The Scientific Method", "Applies 30% universal damage vulnerability for 10s + +35% Sprint/Slide/Handling haste.")),
            Map.entry("sleeper_simulant", new ExoticAwakeningSpec("vex", Items.QUARTZ, 16,
                    "Dornroschen", "Overpenetrating zero-falloff Warmind laser.",
                    "Refraction Core", "Beam splits into 5 high-damage Solar ricochet lasers on block impact.")),
            Map.entry("gjallarhorn", new ExoticAwakeningSpec("cabal", Items.GOLD_INGOT, 16,
                    "Tracking & High-Velocity Tube", "Target lock-on + proximity detonation.",
                    "Wolfpack Rounds", "Detonation spawns tracking Wolfpack missiles; allies within 15m gain Pack Hunter seekers on Legendary rockets.")),
            Map.entry("two_tailed_fox", new ExoticAwakeningSpec("dread", Items.BLAZE_POWDER, 12,
                    "Twintails", "Fires intertwined Void + Solar tracking rockets simultaneously.",
                    "Play With Your Prey", "Void Suppresses, Solar inflicts 60 Scorch, & Awakened Catalyst adds a 3rd Arc Jolting rocket per volley.")),

            // --- Destiny Flagship Exotics (6) ---
            Map.entry("the_lament", new ExoticAwakeningSpec("vex", Items.BLAZE_POWDER, 12,
                    "Revved Guard", "Heavy Solar chainsaw sword; holding Block revs toothed blade.",
                    "Banshee's Wail", "Revved strikes pierce barriers, stack up to 9x cleave damage, and heal wielder on hit.")),
            Map.entry("buried_bloodline", new ExoticAwakeningSpec("scorn", Items.ENDER_PEARL, 8,
                    "Hungering Quarrel", "Dual-bolt Special-ammo Scorn crossbow pistol leeching health on hit.",
                    "Insatiable Devour", "Rapid kills grant Devour (full heal + Grenade energy per subsequent kill).")),
            Map.entry("anarchy", new ExoticAwakeningSpec("fallen", Items.COPPER_BLOCK, 8,
                    "Conduction Tethers", "Fires up to 6 sticky Arc mines tethering continuous lightning tripwires.",
                    "Arc Traps", "Doubles tether duration and Jolts attached bosses continuously while stowed.")),
            Map.entry("osteo_striga", new ExoticAwakeningSpec("hive", Items.SOUL_SAND, 16,
                    "Screaming Swarm", "Fires tracking sentient toxic micro-projectiles inflicting necrotic DoT.",
                    "Toxic Overload", "Poisoned kills or sustained crits trigger spreading necrotic bursts & overflow mag up to 3x.")),
            Map.entry("euphony", new ExoticAwakeningSpec("dread", Items.ECHO_SHARD, 4,
                    "Harmonic Triad", "3-burst resonant Special Linear Fusion beam rifle.",
                    "Unwound Spindle", "Sustained precision hits spawn seeking Threadlings & ramp Spindle damage up to 25x.")),
            Map.entry("young_wolfs_howl", new ExoticAwakeningSpec("fallen", Items.REDSTONE_BLOCK, 8,
                    "SIVA Thermite Cleave", "Heavy slam launches lingering Solar-SIVA thermite eruption + uppercut.",
                    "Howling Flames", "Slam weakens boss armor by 25% for 8s and ignites surrounding packs.")),

            // --- Marathon (Tau Ceti IV) Flagship Exotic (1) ---
            Map.entry("biotoxic_disinjector", new ExoticAwakeningSpec("hive", Items.SLIME_BALL, 16,
                    "Hyphatic Dual-Injector", "Self-recharging 30-unit Hyphatic Gel bio-sac; Hold [R] toggles 600 RPM Corrosive Gel Beam and arcing Bio-Grenade Mortar.",
                    "Symbiotic Hyphae", "Eliminations burst a 3.8-block contagious spore cloud, refund 8 Hyphatic Gel to the sac, and heal +3.0 HP."))
    );

    private WeaponTierClassifier() {}

    public static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key != null ? key.getPath() : "";
    }

    public static boolean isRareWeaponId(String id) {
        return id != null && RARE_WEAPONS.contains(id);
    }

    public static boolean isTrueExoticWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return EXOTIC_SPECS.containsKey(itemId(stack));
    }

    public static boolean isTrueExoticArmor(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && stack.getItem() instanceof ArsenalArmorItem armor
                && armor.piece.exotic;
    }

    public static ArsenalRarity rarityOfWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ArsenalRarity.COMMON;
        String id = itemId(stack);
        if (EXOTIC_SPECS.containsKey(id)) return ArsenalRarity.EXOTIC;
        if (COMMON_WEAPONS.contains(id)) return ArsenalRarity.COMMON;
        if (UNCOMMON_WEAPONS.contains(id)) return ArsenalRarity.UNCOMMON;
        if (RARE_WEAPONS.contains(id)) return ArsenalRarity.RARE;
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) return dm.meleeSpec.rarity;
        if (stack.getItem() instanceof DestinyGunItem) {
            return ArsenalRarity.LEGENDARY;
        }
        return ArsenalRarity.COMMON;
    }

    public static ArsenalRarity rarityOfArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ArsenalRarity.COMMON;
        if (stack.getItem() instanceof ArsenalArmorItem armor) {
            if (armor.piece.exotic) return ArsenalRarity.EXOTIC;
            return switch (armor.piece.suit.id) {
                case "scavenger" -> ArsenalRarity.COMMON;
                case "militia" -> ArsenalRarity.UNCOMMON;
                case "knight_errant" -> ArsenalRarity.RARE;
                default -> ArsenalRarity.LEGENDARY;
            };
        }
        return ArsenalRarity.COMMON;
    }

    public static String archetypeKey(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "auto";
        String id = itemId(stack);
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) {
            return dm.meleeSpec == DestinyMeleeWeaponItem.Spec.ETHERIC_ARC_SPEAR ? "polearm" : "sword";
        }
        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec w = dg.spec;
            return switch (id) {
                case "outbreak_perfected", "graviton_lance", "oversoul_edict", "bxr_55_battler",
                     "strangers_rifle", "steel_medulla" -> "pulse";
                case "tarnished_mettle", "total_lockdown", "fang_of_ir_yut", "vision_of_confluence",
                     "dead_mans_tale", "hung_jury_sr4", "skyburners_annex_scout", "doom_of_chelchis",
                     "chaos_dogma", "repeater_hpr", "stryder_m1t" -> "scout";
                case "blood_feud", "riskrunner", "the_recluse", "osteo_striga",
                     "copperhead_rf", "bully_smg" -> "smg";
                case "brigands_law", "forerunner", "marshal_a0", "indebted_kindness",
                     "subjugators_shard", "buried_bloodline", "ce_tactical_sidearm" -> "sidearm";
                case "song_of_ir_yut", "hammerhead", "conquest_lmg" -> "mg";
                case "subjugator_glaive", "lubraes_ruin" -> "glaive";
                case "magnum_mc" -> "hc";
                case "longshot" -> "sniper";
                case "misriah_2442", "wstr_combat_shotgun", "v85_circuit_breaker" -> "shotgun";
                case "v00_zeus_rg" -> "linear";
                case "biotoxic_disinjector" -> "trace";
                default -> switch (w.archetype) {
                    case 1 -> "hc";
                    case 2 -> "sniper";
                    case 3 -> "shotgun";
                    case 4 -> "fusion";
                    case 5 -> "linear";
                    case 6 -> "trace";
                    case 7 -> "rocket";
                    case 8 -> "gl";
                    case 9 -> "bow";
                    default -> "auto";
                };
            };
        }
        return "auto";
    }

    public static String factionForWeapon(ItemStack stack) {
        String id = itemId(stack);
        ExoticAwakeningSpec ex = EXOTIC_SPECS.get(id);
        if (ex != null) return ex.faction();
        if (SIVA_WEAPONS.contains(id)) return "fallen";
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) return dm.meleeSpec.faction;
        return switch (id) {
            case "abyss_defiant", "fang_of_ir_yut", "oversoul_edict", "word_of_crota", "swordbreaker",
                 "song_of_ir_yut", "hive_boomer", "murmur", "zaoulis_bane" -> "hive";
            case "fatebringer", "vision_of_confluence", "praedyths_revenge", "found_verdict",
                 "vex_slap_rifle", "strangers_rifle", "chroniton_trace_carbine",
                 "copperhead_rf", "magnum_mc", "repeater_hpr", "longshot", "stryder_m1t",
                 "v00_zeus_rg", "v85_circuit_breaker" -> "vex";
            case "wrongful_ingress", "parole", "total_lockdown", "eternal_retribution",
                 "cabal_slug_rifle", "skyburners_annex_scout", "tusk_of_the_boar",
                 "misriah_2442", "impact_har", "bully_smg", "wstr_combat_shotgun", "conquest_lmg" -> "cabal";
            case "taken_shrapnel_launcher", "stolen_will", "doom_of_chelchis", "dreadfang" -> "taken";
            case "scorn_crossbow", "indebted_kindness", "hollow_denial" -> "scorn";
            case "subjugator_glaive", "taipan_4fr", "subjugators_shard", "lubraes_ruin", "critical_anomaly" -> "dread";
            default -> "fallen";
        };
    }

    /** Base acoustic aggro broadcast radius in blocks (0 for Bows & Suppressed weapons). */
    public static int baseAcousticRadius(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        String id = itemId(stack);
        if (SILENT_ZERO_ACOUSTIC_IDS.contains(id)) return 0;
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) {
            return dm.meleeSpec == DestinyMeleeWeaponItem.Spec.THE_LAMENT ? 24 : 8;
        }
        return switch (archetypeKey(stack)) {
            case "bow" -> 0;
            case "sidearm", "smg" -> 22;
            case "auto", "pulse", "scout", "hc", "trace", "glaive" -> 26;
            case "shotgun", "fusion", "sniper" -> 30;
            case "rocket", "gl", "linear", "mg" -> 32;
            default -> 26;
        };
    }

    public static boolean isSivaWeapon(ItemStack stack) {
        return stack != null && !stack.isEmpty() && SIVA_WEAPONS.contains(itemId(stack));
    }
}
