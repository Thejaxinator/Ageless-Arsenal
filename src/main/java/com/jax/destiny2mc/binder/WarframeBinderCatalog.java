package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.tenno.abilities.WarframeAbilityId;
import com.jax.destiny2mc.tenno.abilities.WarframeId;
import java.util.List;

/**
 * Authoritative Void-Bound Warframe Active Powers, Frame Passives, and Parkour 2.0 entries.
 * Every ability description matches its server-authoritative combat execution 1-to-1 across all 26 Warframes.
 * Zero Exalted weapon-swap abilities are included.
 */
public final class WarframeBinderCatalog {
    public static final String TENNO_PARKOUR = "wf_tenno_parkour";
    public static final String PASSIVE_URIEL = "wf_passive_uriel";
    public static final String PASSIVE_EXCALIBUR = "wf_passive_excalibur";
    public static final String PASSIVE_MAG = "wf_passive_mag";
    public static final String PASSIVE_VOLT = "wf_passive_volt";
    public static final String PASSIVE_NYX = "wf_passive_nyx";
    public static final String PASSIVE_KULLERVO = "wf_passive_kullervo";
    public static final String PASSIVE_VORUNA = "wf_passive_voruna";
    public static final String PASSIVE_VALKYR = "wf_passive_valkyr";
    public static final String PASSIVE_FROST = "wf_passive_frost";
    public static final String PASSIVE_FOLLIE = "wf_passive_follie";
    public static final String PASSIVE_CITRINE = "wf_passive_citrine";
    public static final String PASSIVE_STYANAX = "wf_passive_styanax";
    public static final String PASSIVE_GYRE = "wf_passive_gyre";
    public static final String PASSIVE_CALIBAN = "wf_passive_caliban";
    public static final String PASSIVE_YARELI = "wf_passive_yareli";
    public static final String PASSIVE_LAVOS = "wf_passive_lavos";
    public static final String PASSIVE_WUKONG = "wf_passive_wukong";
    public static final String PASSIVE_GAUSS = "wf_passive_gauss";
    public static final String PASSIVE_REVENANT = "wf_passive_revenant";
    public static final String PASSIVE_WISP = "wf_passive_wisp";
    public static final String PASSIVE_NOVA = "wf_passive_nova";
    public static final String PASSIVE_SARYN = "wf_passive_saryn";
    public static final String PASSIVE_DANTE = "wf_passive_dante";
    public static final String PASSIVE_PROTEA = "wf_passive_protea";
    public static final String PASSIVE_RHINO = "wf_passive_rhino";
    public static final String PASSIVE_MIRAGE = "wf_passive_mirage";

    private static final List<BinderAbility> ACTIVES = List.of(
        // 1. Uriel
        active(WarframeAbilityId.URIEL_INFERNALIS, "solar", 12, 3,
            "Launch into hellfire flight for 7s, inflicting Heat and weakening nearby foes in a blazing demon-flame aura."),
        active(WarframeAbilityId.URIEL_REMEDIUM, "solar", 12, 3,
            "Enter brief invulnerability, cleanse all negative statuses, and restore 50% missing Health with Solar Restoration."),
        active(WarframeAbilityId.URIEL_DEMONIUM, "solar", 14, 4,
            "Unleash 3 seeking demon souls that scorch targets with Heat and apply +30% incoming damage vulnerability."),
        active(WarframeAbilityId.URIEL_BRIMSTONE, "solar", 16, 4,
            "Erupt a 10-block molten brimstone field that pulses with ramping Heat DoTs and Corrosive armor erosion for 6s."),

        // 2. Excalibur (3 non-Exalted)
        active(WarframeAbilityId.EXCALIBUR_SLASH_DASH, "kinetic", 10, 3,
            "Chain-dash through up to 5 enemies while invulnerable, inflicting heavy Slash Bleed stacks."),
        active(WarframeAbilityId.EXCALIBUR_RADIAL_BLIND, "solar", 12, 3,
            "Emit a radiant flash across 14 blocks, blinding all enemies and opening them to +40% finisher damage."),
        active(WarframeAbilityId.EXCALIBUR_RADIAL_JAVELIN, "kinetic", 15, 4,
            "Launch energy javelins into up to 12 nearby enemies, dealing high impact damage and guaranteed Slash Bleed."),

        // 3. Mag
        active(WarframeAbilityId.MAG_PULL, "arc", 10, 3,
            "Yank enemies and loot into a frontal magnetic vortex, dealing bonus damage to Magnetic-afflicted foes and granting Overshields."),
        active(WarframeAbilityId.MAG_MAGNETIZE, "arc", 13, 3,
            "Encase your aimed foe in a 7s Magnetic bubble that absorbs weapon fire, drags enemies inward, and implodes on expiry."),
        active(WarframeAbilityId.MAG_POLARIZE, "arc", 14, 4,
            "Emit an expanding magnetic pulse stripping enemy shields and armor shards while restoring ally Overshields."),
        active(WarframeAbilityId.MAG_CRUSH, "arc", 16, 4,
            "Magnetize the bones of enemies within 14 blocks in a 3-pulse crushing slam, forging Overguard per target hit."),

        // 4. Volt
        active(WarframeAbilityId.VOLT_SHOCK, "arc", 9, 2,
            "Fire a high-voltage bolt that chains across up to 5 nearby enemies (detonating Electric Shields if struck)."),
        active(WarframeAbilityId.VOLT_SPEED, "arc", 11, 3,
            "Overcharge yourself and allies with Speed III, faster reloads, and a Shocking Speed lightning aura for 12s."),
        active(WarframeAbilityId.VOLT_ELECTRIC_SHIELD, "arc", 13, 3,
            "Deploy an Arc barrier blocking hostile fire; shooting through it adds +50% Crit Damage and guaranteed Electricity (walk through in Speed to carry)."),
        active(WarframeAbilityId.VOLT_DISCHARGE, "arc", 16, 4,
            "Turn paralyzed foes across 16 blocks into arcing Tesla Coils that shock nearby enemies every 0.75s and restore Overshields."),

        // 5. Nyx
        active(WarframeAbilityId.NYX_MIND_CONTROL, "void", 11, 3,
            "Seize control of an aimed combatant for 14s; striking it pumps up to +300% bonus damage into its attacks against foes."),
        active(WarframeAbilityId.NYX_PSYCHIC_BOLTS, "void", 12, 3,
            "Launch 6 seeking telekinetic bolts that strip 80% armor, wipe shields, and inflict Radiation confusion."),
        active(WarframeAbilityId.NYX_CHAOS, "void", 14, 4,
            "Shatter hostile minds in an 18-block field for 12s, forcing mobs to fight each other with +35% vulnerability."),
        active(WarframeAbilityId.NYX_ABSORB, "void", 16, 4,
            "Enter a 3s invulnerable psychic sphere taunting & absorbing hits, then detonate (or recast early) for scaled Magnetic wave + weapon buff."),

        // 6. Kullervo
        active(WarframeAbilityId.KULLERVO_WRATHFUL_ADVANCE, "kinetic", 12, 3,
            "Teleport to your aimed foe for a guaranteed 2.2x Heavy Cleave and 10s of Wrathful Advance critical empowerment."),
        active(WarframeAbilityId.KULLERVO_RECOMPENSE, "kinetic", 13, 3,
            "Launch 10 seeking Vaenn daggers: hits heal & forge Overguard, while any dagger that misses flies back and stabs Kullervo himself."),
        active(WarframeAbilityId.KULLERVO_COLLECTIVE_CURSE, "void", 14, 4,
            "Project a traveling Void curse wave chaining foes for 14s so 75% of damage dealt to any cursed enemy echoes across all linked targets."),
        active(WarframeAbilityId.KULLERVO_STORM_OF_UKKO, "kinetic", 16, 4,
            "Call down a 10s tempest of raining Void daggers over target zone, inflicting rapid Slash Bleed and extending Wrathful Advance."),

        // 7. Voruna
        active(WarframeAbilityId.VORUNA_SHROUD_OF_DYNAR, "void", 12, 3,
            "Cloak in invisibility with Speed III; attacking from stealth triggers 4s of 2x crits and guaranteed Slash Bleed."),
        active(WarframeAbilityId.VORUNA_FANGS_OF_RAKSH, "strand", 12, 3,
            "Lunge onto your target to inflict 5 distinct elemental status stacks; killing the marked prey spreads all statuses across 9 blocks."),
        active(WarframeAbilityId.VORUNA_LYCATH_HUNT, "solar", 14, 4,
            "Activate a 14s predator aura: melee kills drop Energy Orbs and ranged kills restore Health while extending duration."),
        active(WarframeAbilityId.VORUNA_ULFRUN_DESCENT, "kinetic", 16, 4,
            "Unleash a 4-target feral pounce combo dealing escalating Slash Bleed and Viral damage (+50% per status on prey)."),

        // 8. Valkyr (3 non-Exalted)
        active(WarframeAbilityId.VALKYR_RIP_LINE, "kinetic", 9, 2,
            "Fire a grappling hook pulling yourself rapidly to terrain or yanking a distant enemy into Slash Bleed melee range."),
        active(WarframeAbilityId.VALKYR_WARCRY, "solar", 14, 4,
            "Unleash an Eternal Warcry slowing nearby foes while granting melee speed, armor, Overshields, and 18% melee lifesteal."),
        active(WarframeAbilityId.VALKYR_PARALYSIS, "kinetic", 11, 3,
            "Discharge 33% of your Overshields into a concussive blast scaling with shields spent, pulling and opening foes to +40% finisher damage."),

        // 9. Frost
        active(WarframeAbilityId.FROST_FREEZE, "stasis", 9, 2,
            "Fire a cryogenic lance encasing the target in solid ice (cast into your Snow Globe to detonate it in a radial ice-shard blast)."),
        active(WarframeAbilityId.FROST_ICE_WAVE, "stasis", 12, 3,
            "Send a 14-block forward razor crest of ice crystals dealing heavy Cold stacks and leaving a chilling frost wake."),
        active(WarframeAbilityId.FROST_SNOW_GLOBE, "stasis", 14, 4,
            "Flash-freeze foes and push them out of an 18s projectile-blocking cryo dome that chills intruders and shatters on expiry."),
        active(WarframeAbilityId.FROST_AVALANCHE, "stasis", 16, 4,
            "Summon a 15-block blizzard freezing all foes solid, stripping armor, and forging Overguard per frozen enemy."),

        // 10. Follie
        active(WarframeAbilityId.FOLLIE_INKWELL_MIRAGE, "void", 12, 3,
            "Vault back in brief invisibility, leaving a taunting Ink Effigy for 8s that draws aggro and blinds foes before detonating."),
        active(WarframeAbilityId.FOLLIE_SHADOWGRAPH, "arc", 13, 3,
            "Conjure a volatile elemental Ink Barrel that explodes for target max-HP scaling damage plus Electricity & Toxin."),
        active(WarframeAbilityId.FOLLIE_SELF_PORTRAIT, "void", 14, 4,
            "Paint a living Ink Replica ward for 14s that cleanses debuffs and scales up to 75% DR as you score kills."),
        active(WarframeAbilityId.FOLLIE_PLEIN_AIR, "strand", 16, 4,
            "Hoist enemies midair on Ink Balloons for 3.5s while stripping 80% armor, then violently slam them into the floor."),

        // 11. Citrine
        active(WarframeAbilityId.CITRINE_FRACTURED_BLAST, "kinetic", 10, 3,
            "Slash a frontal cone with crystal shards inflicting Slash Bleed & Impact while healing allies and dropping Energy Orbs on kills."),
        active(WarframeAbilityId.CITRINE_PRESERVING_SHELL, "solar", 13, 3,
            "Weave a crystalline Preserving Shell granting stacking damage reduction up to 90% as you score kills."),
        active(WarframeAbilityId.CITRINE_PRISMATIC_GEM, "prismatic", 14, 4,
            "Deploy an Aurora Gem for 12s that fires Heat, Cold, Toxin, and Electric beams whenever you strike an enemy with weapons."),
        active(WarframeAbilityId.CITRINE_CRYSTALLIZE, "stasis", 16, 4,
            "Send seeking crystal growths to paralyze enemies for 6s; weapon or melee hits shatter crystals for 2.0x Critical damage."),

        // 12. Styanax
        active(WarframeAbilityId.STYANAX_AXIOS_JAVELIN, "kinetic", 10, 3,
            "Hurl an Axios Javelin that impales its target and erupts into a vacuum vortex pulling surrounding foes inward."),
        active(WarframeAbilityId.STYANAX_THARROS_STRIKE, "kinetic", 12, 3,
            "Sweep Phalanx shields in a wide cone, stripping defenses (+40% dmg taken + Corrosive), knocking back, and healing per hit."),
        active(WarframeAbilityId.STYANAX_RALLY_POINT, "arc", 14, 4,
            "Raise a Spartan challenge drawing aggro for 16s, regenerating Energy, and forging Overguard on every kill or assist."),
        active(WarframeAbilityId.STYANAX_FINAL_STAND, "arc", 16, 4,
            "Rise midair for 3.5s flanked by spectral Hoplites and rain 14 explosive Axios Javelins toward your aim reticle."),

        // 13. Gyre
        active(WarframeAbilityId.GYRE_ARCSPHERE, "arc", 11, 3,
            "Launch a gyratory lightning sphere dealing heavy impact shock on arrival and pulsing periodic Electricity fields for 8s."),
        active(WarframeAbilityId.GYRE_COIL_HORIZON, "arc", 12, 3,
            "Throw a rolling Gyratory Sphere (recast early to implode) that yanks enemies into an 11-block electric vortex."),
        active(WarframeAbilityId.GYRE_CATHODE_GRACE, "arc", 14, 4,
            "Gain +50% critical empowerment and Energy regen for 14s; each kill releases a radial shock burst and extends duration."),
        active(WarframeAbilityId.GYRE_ROTORSWELL, "arc", 16, 4,
            "Spin internal Tesla mechanisms for 14s; every weapon or ability hit triggers chaining high-voltage lightning arcs."),

        // 14. Caliban
        active(WarframeAbilityId.CALIBAN_RAZOR_GYRE, "void", 12, 3,
            "Spin into a high-speed Tau vortex dash (2x damage vs Sentient Wrath lifted foes) restoring Health, Shields, and Overshields."),
        active(WarframeAbilityId.CALIBAN_SENTIENT_WRATH, "void", 14, 4,
            "Slam the ground to project a 14-block radial Tau wave lifting enemies helplessly midair with +45% damage vulnerability."),
        active(WarframeAbilityId.CALIBAN_LETHAL_PROGENY, "void", 15, 4,
            "Summon Sentient Conculyst/Ortholyst support for 14s that continuously recharges allied Overshields and fires Tau salvos."),
        active(WarframeAbilityId.CALIBAN_FUSION_STRIKE, "void", 16, 4,
            "Converge three sweeping Tau energy beams into a lingering fallout field that strips 100% of enemy shields and armor."),

        // 15. Yareli
        active(WarframeAbilityId.YARELI_SEA_SNARES, "stasis", 10, 3,
            "Release 5 homing water globules that ensnare enemies midair, deal escalating Cold DoT, and apply +30% vulnerability."),
        active(WarframeAbilityId.YARELI_MERULINA_DASH, "stasis", 12, 3,
            "Surf forward on a pressurized Merulina wave, cleansing negative statuses, launching Sea Snares, and gaining 75% DR for 10s."),
        active(WarframeAbilityId.YARELI_AQUABLADES, "stasis", 12, 3,
            "Orbit 3 whirling pressurized water blades for 13s inflicting rapid Slash Bleed (Sneak-cast while active to hurl a ranged blade)."),
        active(WarframeAbilityId.YARELI_RIPTIDE, "stasis", 16, 4,
            "Conjure a crushing water maelstrom dragging enemies inward before bursting for Cold damage scaling +35% per captive."),

        // 16. Lavos (Valence Mixing Alchemist)
        active(WarframeAbilityId.LAVOS_OPHIDIAN_BITE, "strand", 10, 3,
            "Lash venomous serpents inflicting Toxin, healing 25% of damage dealt, and imbuing Toxin into your next Lavos cast."),
        active(WarframeAbilityId.LAVOS_VIAL_RUSH, "stasis", 12, 3,
            "Dash forward shattering cryo vials into 6s frost pools and imbuing Cold into your next Lavos cast (mixes Viral/Magnetic/Blast)."),
        active(WarframeAbilityId.LAVOS_TRANSMUTATION_PROBE, "arc", 13, 3,
            "Launch an Electric probe converting drops into Universal Ammo/Orbs, cutting cooldowns by 3s, and imbuing Electricity."),
        active(WarframeAbilityId.LAVOS_CATALYZE, "solar", 16, 4,
            "Unleash Catalyst Probes dealing Heat + imbued combined element, doubled (+100% per unique status) on Condition-primed foes."),

        // 17. Wukong (Top #1 Global 2025, 3 non-Exalted)
        active(WarframeAbilityId.WUKONG_CELESTIAL_TWIN, "solar", 13, 3,
            "Summon an autonomous roaming Twin (melees when you shoot, shoots when you melee); recast on a foe to mark for 2.0x focus damage."),
        active(WarframeAbilityId.WUKONG_CLOUD_WALKER, "arc", 12, 3,
            "Dissolve into invulnerable 3D mist flight for 3s, cleansing debuffs, blinding foes passed through, and healing per meter traveled."),
        active(WarframeAbilityId.WUKONG_DEFY, "kinetic", 14, 4,
            "Taunt nearby enemies in a 3s invulnerable staff spin absorbing all fire, then sweep back 2.5x absorbed damage + Iron Skin."),

        // 18. Gauss (Top #2 Global 2025)
        active(WarframeAbilityId.GAUSS_MACH_RUSH, "kinetic", 10, 3,
            "Sprint forward at supersonic speed (+Battery); crashing into walls or crowds detonates a 10m shockwave (imbued by Thermal Sunder)."),
        active(WarframeAbilityId.GAUSS_KINETIC_PLATING, "arc", 13, 3,
            "Battery-powered plating granting up to 85% DR, converting incoming kinetic hits into Energy, and adding Slash to melee."),
        active(WarframeAbilityId.GAUSS_THERMAL_SUNDER, "prismatic", 13, 3,
            "Create an 8s Cold ring (Tap) or Heat ring (Sneak); overlapping Cold + Heat detonates an armor-stripping Blast implosion/explosion!"),
        active(WarframeAbilityId.GAUSS_REDLINE, "arc", 16, 4,
            "Push past the Redline: builds a 0-100% overdrive counter firing constant arcing bolts, +40% fire/reload speed, and instant-freeze Sunder."),

        // 19. Revenant (Top 2025)
        active(WarframeAbilityId.REVENANT_ENTHRALL, "void", 11, 3,
            "Convert aimed foe into an Alpha Thrall (free CD refund on Mesmer-stunned foes) that infects others and erupts a 6s Energy Pillar on death."),
        active(WarframeAbilityId.REVENANT_MESMER_SKIN, "void", 15, 4,
            "Envelop yourself in 10 Mesmer Skin charges; each incoming hit is 100% negated while sleep-stunning the attacker."),
        active(WarframeAbilityId.REVENANT_REAVE, "void", 13, 3,
            "Dash as an Eidolon wave leeching 12% (28% from Thralls) max HP/Shields and restoring +1 Mesmer Skin charge per Thrall hit."),
        active(WarframeAbilityId.REVENANT_DANSE_MACABRE, "prismatic", 16, 4,
            "Spin 5 sweeping Sentient laser beams for 6s that dynamically adapt to enemy defenses (Magnetic / Corrosive / Gas)."),

        // 20. Wisp (Top 2025)
        active(WarframeAbilityId.WISP_RESERVOIRS, "solar", 14, 4,
            "Plant a persistent 30s Fused Tri-Mote Reservoir pod on the ground that continuously refreshes Vitality, Haste, and Shock Motes."),
        active(WarframeAbilityId.WISP_WIL_O_WISP, "void", 11, 3,
            "Project a flying spectral decoy drawing enemy aggro while cloaked; recast in flight to swap positions, blind foes, and gain 3s invulnerability."),
        active(WarframeAbilityId.WISP_BREACH_SURGE, "solar", 14, 4,
            "Blind nearby foes (teleports & doubles radius if aimed at your Reservoir) so weapon hits spawn seeking 1.8x Radiation surge sparks."),
        active(WarframeAbilityId.WISP_SOL_GATE, "solar", 16, 4,
            "Open a solar portal beam for 5s ramping +20% damage per tick with Heat, Radiation, and Mote-fueled Corrosive bursts."),

        // 21. Nova (Top 2025)
        active(WarframeAbilityId.NOVA_NULL_STAR, "void", 12, 3,
            "Orbit 14 antimatter spheres (up to 75% DR) that peel off to seek foes every 0.6s; killing Molecular Primed foes refunds +2 spheres."),
        active(WarframeAbilityId.NOVA_ANTIMATTER_DROP, "void", 14, 4,
            "Launch an aim-steerable Antimatter Orb that absorbs your weapon fire at 4.0x multiplier before detonating a massive Radiation/Blast implosion."),
        active(WarframeAbilityId.NOVA_WORMHOLE, "void", 11, 3,
            "Tear open a persistent 8s Wormhole portal pair warping you and allies up to 24 blocks forward with a Speed III burst."),
        active(WarframeAbilityId.NOVA_MOLECULAR_PRIME, "void", 16, 4,
            "Project an expanding 22m antimatter wave (Tap: Slowva, Sneak: Speedva) priming foes as it reaches them for 2.0x damage and death explosions."),

        // 22. Saryn (Top 2025)
        active(WarframeAbilityId.SARYN_SPORES, "strand", 11, 3,
            "Infect target with Corrosive Spores whose tick damage escalates every second while active; popping Spores spreads plague across 14m."),
        active(WarframeAbilityId.SARYN_MOLT, "strand", 12, 3,
            "Shed a standing Decoy Effigy cleansing debuffs, boosting Speed, absorbing mob attacks, and exploding in a scaled Toxin cloud."),
        active(WarframeAbilityId.SARYN_TOXIC_LASH, "strand", 13, 3,
            "Imbue all ranged guns and melee blades for 14s with guaranteed Toxin stacks and 100% automatic Spore burst on every hit."),
        active(WarframeAbilityId.SARYN_MIASMA, "strand", 16, 4,
            "Unleash a 6s, 16-block Viral miasma cloud stunning foes and dealing 4.0x bonus damage to Spore- or Toxin-infected targets."),

        // 23. Dante (4 Non-Exalted Verses with live 2-Verse Noctua tracking)
        active(WarframeAbilityId.DANTE_LIGHT_VERSE, "solar", 11, 3,
            "Inscribe a Light Verse [L]: heal allies, forge +15 Overguard, and record Light into your 2-slot Final Verse sequence."),
        active(WarframeAbilityId.DANTE_DARK_VERSE, "kinetic", 11, 3,
            "Inscribe a Dark Verse [D]: carve twin crimson slashes inflicting guaranteed Slash Bleed, pulling foes, and recording Dark."),
        active(WarframeAbilityId.DANTE_WORDWARDEN, "solar", 14, 4,
            "Conjure floating Noctua Tomes for 16s that fire synchronized Slash & Radiation page-bolts on every gun shot or melee swing."),
        active(WarframeAbilityId.DANTE_FINAL_VERSE, "prismatic", 16, 4,
            "Requires 2 Verses: L+L Triumph (+40 Overguard & kill regen), D+D Tragedy (3.0x instant DoT detonation), L+D Wordwarden, D+L Pageflight (3 Paragrimm Owls)."),

        // 24. Protea
        active(WarframeAbilityId.PROTEA_GRENADE_FAN, "arc", 11, 3,
            "Tap: throw 3 lingering 6s Slash Shrapnel Vortexes. Sneak: deploy Orbiting Shield Satellites restoring Overshields & Overguard."),
        active(WarframeAbilityId.PROTEA_BLAZE_ARTILLERY, "solar", 14, 4,
            "Deploy an autonomous plasma turret for 8s whose piercing Heat salvos build a +25% damage combo per enemy hit."),
        active(WarframeAbilityId.PROTEA_DISPENSARY, "solar", 14, 4,
            "Deploy a 14s supply cache cycling empowered Health pulses, Primary/Special Ammo, and Orbs of Power."),
        active(WarframeAbilityId.PROTEA_TEMPORAL_ANCHOR, "void", 16, 4,
            "Drop a 5s Temporal Anchor (cheats lethal damage by rewinding); on expiry/recast, implodes 35% of all damage dealt before rewinding."),

        // 25. Rhino
        active(WarframeAbilityId.RHINO_CHARGE, "kinetic", 10, 3,
            "Bull-rush through foes with a 1x/2x/4x combo window (2x damage vs Stomped targets, +Overguard while Iron Skin is active)."),
        active(WarframeAbilityId.RHINO_IRON_SKIN, "kinetic", 14, 4,
            "Cleanse debuffs and enter a 3s invulnerable absorption forge converting incoming enemy fire 2.0x into hardened Iron Skin Overguard."),
        active(WarframeAbilityId.RHINO_ROAR, "solar", 14, 4,
            "Unleash a 20s battle cry granting +30% universal faction and status DoT damage to yourself and allies within 16 blocks."),
        active(WarframeAbilityId.RHINO_STOMP, "kinetic", 16, 4,
            "Stomp with enough force to disrupt time across 15 blocks, suspending foes in midair stasis for 8s and reinforcing Iron Skin."),

        // 26. Mirage
        active(WarframeAbilityId.MIRAGE_HALL_OF_MIRRORS, "void", 13, 3,
            "Project 4 flanking hologram clones for 16s that fire real synchronized multishot volleys on gun/melee attacks and evade 35% of hits."),
        active(WarframeAbilityId.MIRAGE_SLEIGHT_OF_HAND, "prismatic", 12, 3,
            "Plant 4 proximity Prism Jewels for 10s plus an immediate pulse that detonate with Blind, Radiation, and Shock when foes approach."),
        active(WarframeAbilityId.MIRAGE_ECLIPSE, "prismatic", 14, 4,
            "Adapts dynamically to local light (Bright = +35% Solar dmg, Shadow = 50% Lunar DR); Sneak-cast to lock Lunar or recast to lock Solar."),
        active(WarframeAbilityId.MIRAGE_PRISM, "prismatic", 16, 4,
            "Launch an aim-guided laser sphere for 7s sweeping 6 rainbow Heat/Radiation beams scaled by light before blinding all foes.")
    );

    private static final List<BinderAbility> PASSIVES = List.of(
        new BinderAbility(TENNO_PARKOUR, "Void-Bound Parkour", "kinetic", "warframe_movement",
            "Unlock Void-Bound Parkour 2.0: Bullet Jump (with stamina bar), Double Jump, 1-block Slide, Jump Kick, Tap-Sprint Dodge Roll (75% DR), Aim Glide, Chained Wall Dash, Wall Latch, and Ledge Mantle.",
            12, 3, 0),
        passive(PASSIVE_EXCALIBUR, "Excalibur: Swordsmanship", "kinetic",
            "Swords and Tenno blades strike 25% harder and grant Haste II while held.", 14, 3),
        passive(PASSIVE_URIEL, "Uriel: Hellfire Body", "solar",
            "Permanent Fire Resistance, Regeneration near fire or burning foes, and attackers ignite with Heat on contact.", 14, 3),
        passive(PASSIVE_MAG, "Mag: Magnetic Vacuum", "arc",
            "Continuously pull dropped items and XP orbs within 11 blocks, granting short Absorption on pickup.", 12, 3),
        passive(PASSIVE_VOLT, "Volt: Static Discharge", "arc",
            "Build up to 150 static charge while moving to unleash +18 chain Electricity damage on your next hit.", 16, 4),
        passive(PASSIVE_NYX, "Nyx: Psychic Evasion", "void",
            "25% chance to phase through incoming attacks and reflect a weakening psychic bolt back at the attacker.", 18, 4),
        passive(PASSIVE_KULLERVO, "Kullervo: Heavy Blade", "kinetic",
            "Deal 25% increased melee damage, and every 3rd melee hit delivers a guaranteed 1.5x heavy strike.", 16, 4),
        passive(PASSIVE_VORUNA, "Voruna: Pack Stride", "void",
            "Maintain constant Speed II and Jump Boost I while navigating the battlefield.", 14, 3),
        passive(PASSIVE_VALKYR, "Valkyr: Nimble Landing", "solar",
            "Negate all fall damage and unleash a radial shockwave slam when landing from over 4 blocks.", 14, 3),
        passive(PASSIVE_FROST, "Frost: Cryogenic Shell", "stasis",
            "35% chance to deep-freeze and counter-blast attackers, plus +15% damage against slowed or frozen foes.", 16, 4),
        passive(PASSIVE_FOLLIE, "Follie: Inkblot", "void",
            "Sprinting leaves a blinding, slowing ink wake that damages pursuing enemies.", 12, 3),
        passive(PASSIVE_CITRINE, "Citrine: Geoluminescence", "solar",
            "Continuously regenerate health for yourself and nearby allies, scaling higher with every kill.", 16, 4),
        passive(PASSIVE_STYANAX, "Styanax: Hoplite", "arc",
            "Deal +20% damage while above 75% health or shielded, and gain stacking Absorption shields on kills.", 16, 4),
        passive(PASSIVE_GYRE, "Gyre: Cathode Surge", "arc",
            "Deal +25% bonus critical damage to shocked, slowed, or glowing foes with a 30% chance to arc chain lightning.", 18, 4),
        passive(PASSIVE_CALIBAN, "Caliban: Adaptive Armor", "void",
            "Build up to 50% stacking damage reduction as you take hits and share Resistance with nearby allies.", 18, 4),
        passive(PASSIVE_YARELI, "Yareli: Critical Flow", "stasis",
            "Moving continuously for 1.5s grants +35% outgoing damage and Speed I until you stop.", 16, 4),
        passive(PASSIVE_LAVOS, "Lavos: Valence Alchemist", "strand",
            "Automatically cleanse harmful status effects and imbue attacks with cycling elemental procs every 3s.", 18, 4),
        passive(PASSIVE_WUKONG, "Wukong: Five Levels of Mortality", "solar",
            "Prevent lethal damage once every 60s, restoring 50% Health with 2s invulnerability and Overguard.", 18, 4),
        passive(PASSIVE_GAUSS, "Gauss: Kinetic Battery", "arc",
            "Moving charges your Kinetic Battery, boosting shield recharge rate and granting Speed above 50%.", 16, 4),
        passive(PASSIVE_REVENANT, "Revenant: Eidolon Pulse", "void",
            "When shields or Absorption break, emit a 7-block radial shockwave knocking down and weakening nearby attackers.", 16, 4),
        passive(PASSIVE_WISP, "Wisp: Phased", "void",
            "Become invisible to hostile targeting while airborne and for a brief moment after landing.", 16, 4),
        passive(PASSIVE_NOVA, "Nova: Antimatter Burst", "void",
            "Taking heavy melee impact releases a 6-block radial Blast wave knocking down nearby foes.", 14, 3),
        passive(PASSIVE_SARYN, "Saryn: Potent Contagion", "strand",
            "All inflicted elemental and physical status effects last +25% longer and deal +15% periodic DoT damage.", 16, 4),
        passive(PASSIVE_DANTE, "Dante: Chronicler's Mark", "solar",
            "Deal +25% bonus damage against targets afflicted by 2 or more status effects.", 16, 4),
        passive(PASSIVE_PROTEA, "Protea: Overcharged Savant", "solar",
            "Every 4th ability cast gains +50% potency and refunds 25% of its cooldown.", 16, 4),
        passive(PASSIVE_RHINO, "Rhino: Heavyweight Impact", "kinetic",
            "Hard landings from 3+ blocks emit a 6-block seismic shockwave staggering and damaging surrounding foes.", 14, 3),
        passive(PASSIVE_MIRAGE, "Mirage: Acrobat's Grace", "prismatic",
            "Parkour maneuvers, slides, and dodges travel +25% faster and grant brief evasion.", 14, 3)
    );

    private WarframeBinderCatalog() {}

    private static BinderAbility active(WarframeAbilityId id, String element, int motes, int levels, String desc) {
        return new BinderAbility(id.key(), id.displayName(), element, "warframe_active", desc, motes, levels, id.cooldownTicks());
    }

    private static BinderAbility passive(String id, String name, String element, String desc, int motes, int levels) {
        return new BinderAbility(id, name, element, "warframe_passive", desc, motes, levels, 0);
    }

    public static List<BinderAbility> actives() { return ACTIVES; }
    public static List<BinderAbility> passives() { return PASSIVES; }

    public static WarframeId warframeFor(String abilityId) {
        if (abilityId == null || abilityId.isEmpty()) return null;
        WarframeAbilityId active = WarframeAbilityId.byKey(abilityId);
        if (active != null) return active.warframe();
        if (abilityId.startsWith("wf_passive_")) {
            return WarframeId.byKey(abilityId.substring("wf_passive_".length()));
        }
        return null;
    }

    public static int accentColor(String abilityId) {
        WarframeId wf = warframeFor(abilityId);
        return wf != null ? (0xFF000000 | wf.accentRgb()) : 0xFF3FA9D6;
    }
}
