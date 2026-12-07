package com.jax.destiny2mc.subclass;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * Authoritative Subclass 3.0 Registry supporting the 6 canonical Destiny subclasses
 * (Solar, Arc, Void, Stasis, Strand, Prismatic) plus seamless 7th-subclass extensibility.
 */
public final class SubclassRegistry {
    public static final ResourceLocation SOLAR = id("solar");
    public static final ResourceLocation ARC = id("arc");
    public static final ResourceLocation VOID = id("void");
    public static final ResourceLocation STASIS = id("stasis");
    public static final ResourceLocation STRAND = id("strand");
    public static final ResourceLocation PRISMATIC = id("prismatic");

    private static final Map<ResourceLocation, SubclassDefinition> REGISTRY = new LinkedHashMap<>();
    private static final Map<ResourceLocation, SubclassPerkEntry> ALL_PERKS = new LinkedHashMap<>();

    // Shared Movement Jumps
    private static final SubclassPerkEntry JUMP_BURST_GLIDE = SubclassPerkEntry.jump(
            "burst_glide", "Burst Glide", "kinetic",
            "Press and hold Jump while airborne for a strong initial forward burst and controlled slow descent.");
    private static final SubclassPerkEntry JUMP_STRAFE_LIFT = SubclassPerkEntry.jump(
            "strafe_lift", "Strafe Lift", "kinetic",
            "Press and hold Jump while airborne for directional upward thrust with strong lateral air control.");
    private static final SubclassPerkEntry JUMP_TRIPLE_JUMP = SubclassPerkEntry.jump(
            "triple_jump", "Triple Jump", "kinetic",
            "Tap Jump while airborne to execute up to two additional directional air jumps.");
    private static final SubclassPerkEntry JUMP_BLINK = SubclassPerkEntry.jump(
            "blink", "Blink", "void",
            "Tap Jump while airborne to vanish across space in a short-range paracausal teleport.");

    // Supers
    private static final SubclassPerkEntry SUP_GOLDEN_GUN = SubclassPerkEntry.ability(
            "golden_gun", "Golden Gun", "solar", "super", "PRESS [Z] AT 100% SUPER",
            "Summon a flaming Solar hand cannon firing 3 hitscan precision rounds that Scorch and trigger Solar Ignition.", 75,
            List.of("scorch", "ignition", "radiant"));
    private static final SubclassPerkEntry SUP_WELL_OF_RADIANCE = SubclassPerkEntry.ability(
            "well_of_radiance", "Well of Radiance", "solar", "super", "PRESS [Z] AT 100% SUPER",
            "Thrust a Solar Dawnblade into the ground, projecting a 15s sanctuary of Radiant empowerment and Restoration x2.", 80,
            List.of("radiant"));
    private static final SubclassPerkEntry SUP_SONG_OF_FLAME = SubclassPerkEntry.ability(
            "song_of_flame", "Song of Flame", "solar", "super", "PRESS [Z] AT 100% SUPER",
            "Enter 14s of Solar overcharge: 50% damage resistance, 4x ability regen, Radiant allies, and Scorching rounds.", 78,
            List.of("scorch", "radiant"));
    private static final SubclassPerkEntry SUP_THUNDERCRASH = SubclassPerkEntry.ability(
            "thundercrash", "Thundercrash", "arc", "super", "PRESS [Z] AT 100% SUPER",
            "Hurtling through the air as an Arc missile, detonate on impact in a cataclysmic Jolting meteor shockwave.", 75,
            List.of("jolt"));
    private static final SubclassPerkEntry SUP_STORMS_EDGE = SubclassPerkEntry.ability(
            "storms_edge", "Storm's Edge", "arc", "super", "PRESS [Z] AT 100% SUPER",
            "Hurl an electrified Arc dagger and blink-teleport to the impact site in a lethal spinning Jolt vortex.", 72,
            List.of("jolt"));
    private static final SubclassPerkEntry SUP_NOVA_BOMB = SubclassPerkEntry.ability(
            "nova_bomb_cataclysm", "Nova Bomb: Cataclysm", "void", "super", "PRESS [Z] AT 100% SUPER",
            "Hurl an explosive Void singularity that tracks foes, inflicts Volatile & Weaken, and fractures into 4 seekers.", 78,
            List.of("volatile"));
    private static final SubclassPerkEntry SUP_TWILIGHT_ARSENAL = SubclassPerkEntry.ability(
            "twilight_arsenal", "Twilight Arsenal", "void", "super", "PRESS [Z] AT 100% SUPER",
            "Hurl three heavy Void Axes that pull enemies inward, inflict Weaken x2, and detonate Volatile blasts.", 78,
            List.of("volatile"));
    private static final SubclassPerkEntry SUP_WARD_OF_DAWN = SubclassPerkEntry.ability(
            "ward_of_dawn", "Ward of Dawn", "void", "super", "PRESS [Z] AT 100% SUPER",
            "Shape an indestructible dome of Void Light granting Void Overshield and Weapons of Light (+25% weapon damage).", 76,
            List.of());
    private static final SubclassPerkEntry SUP_SILENCE_SQUALL = SubclassPerkEntry.ability(
            "silence_and_squall", "Silence and Squall", "stasis", "super", "PRESS [Z] AT 100% SUPER",
            "Hurl twin Stasis Kamas: Silence flash-Freezes targets on impact; Squall roams as a lethal Shatter blizzard.", 76,
            List.of("freeze", "shatter"));
    private static final SubclassPerkEntry SUP_NEEDLESTORM = SubclassPerkEntry.ability(
            "needlestorm", "Needlestorm", "strand", "super", "PRESS [Z] AT 100% SUPER",
            "Conjure 9 hardened Strand needles that detonate in Unraveling blasts before evolving into 5 homing Threadlings.", 78,
            List.of("unravel"));

    // Class Abilities
    private static final SubclassPerkEntry CLS_HEALING_RIFT = SubclassPerkEntry.ability(
            "healing_rift", "Healing Rift", "solar", "class", "PRESS [V]",
            "Conjure a well of Light for 8s that continuously heals allies and builds protective overshields.", 28, List.of());
    private static final SubclassPerkEntry CLS_EMPOWERING_RIFT = SubclassPerkEntry.ability(
            "empowering_rift", "Empowering Rift", "arc", "class", "PRESS [V]",
            "Conjure a well of Light for 8s that increases outgoing weapon damage by +20% for all allies inside.", 28, List.of());
    private static final SubclassPerkEntry CLS_PHOENIX_DIVE = SubclassPerkEntry.ability(
            "phoenix_dive", "Phoenix Dive", "solar", "class", "PRESS [V]",
            "Dive rapidly to the ground, granting Cure + Restoration to nearby allies and Scorching nearby enemies.", 22,
            List.of("scorch"));
    private static final SubclassPerkEntry CLS_ACROBATS_DODGE = SubclassPerkEntry.ability(
            "acrobats_dodge", "Acrobat's Dodge", "solar", "class", "PRESS [V]",
            "Perform an acrobatic vault and slam down to make yourself and nearby allies Radiant for 8s.", 26,
            List.of("radiant"));
    private static final SubclassPerkEntry CLS_MARKSMANS_DODGE = SubclassPerkEntry.ability(
            "marksmans_dodge", "Marksman's Dodge", "arc", "class", "PRESS [V]",
            "Evade incoming fire with a quick directional tumble that automatically reloads your equipped weapon.", 24, List.of());
    private static final SubclassPerkEntry CLS_GAMBLERS_DODGE = SubclassPerkEntry.ability(
            "gamblers_dodge", "Gambler's Dodge", "void", "class", "PRESS [V]",
            "Tumble past enemy fire; dodging near combatants fully recharges your Powered Melee ability.", 24, List.of());
    private static final SubclassPerkEntry CLS_THRUSTER = SubclassPerkEntry.ability(
            "thruster", "Thruster", "arc", "class", "PRESS [V]",
            "Execute a low-cooldown lateral burst evade that builds Bolt Charge and Jolts close pursuers.", 15,
            List.of("jolt"));
    private static final SubclassPerkEntry CLS_TOWERING_BARRICADE = SubclassPerkEntry.ability(
            "towering_barricade", "Towering Barricade", "void", "class", "PRESS [V]",
            "Create a large Void barrier that blocks enemy munitions for 8s and disorients hostiles passing through.", 30, List.of());
    private static final SubclassPerkEntry CLS_RALLY_BARRICADE = SubclassPerkEntry.ability(
            "rally_barricade", "Rally Barricade", "solar", "class", "PRESS [V]",
            "Create a waist-high tactical barrier granting faster reload speed, stability, and range to allies.", 25, List.of());

    // Melees
    private static final SubclassPerkEntry MEL_INCINERATOR_SNAP = SubclassPerkEntry.ability(
            "incinerator_snap", "Incinerator Snap", "solar", "melee", "PRESS [C]",
            "Snap your fingers to fan out 5 fiery Solar sparks that stack Scorch and trigger Ignition.", 14,
            List.of("scorch", "ignition"));
    private static final SubclassPerkEntry MEL_THROWING_HAMMER = SubclassPerkEntry.ability(
            "throwing_hammer", "Throwing Hammer", "solar", "melee", "PRESS [C]",
            "Hurl a Solar hammer from afar that Scorches on hit; catching the rebounding hammer cures you and refunds Melee.", 15,
            List.of("scorch", "radiant"));
    private static final SubclassPerkEntry MEL_CHAIN_LIGHTNING = SubclassPerkEntry.ability(
            "chain_lightning", "Chain Lightning", "arc", "melee", "PRESS [C]",
            "Unleash an extended-range Arc melee shock that Jolts the target and chains lightning to nearby enemies.", 14,
            List.of("jolt"));
    private static final SubclassPerkEntry MEL_THUNDERCLAP = SubclassPerkEntry.ability(
            "thunderclap", "Thunderclap", "arc", "melee", "PRESS [C]",
            "Plant your feet and unleash a devastating directional Arc blast inflicting Jolt and heavy knockback.", 18,
            List.of("jolt"));
    private static final SubclassPerkEntry MEL_BALLISTIC_SLAM = SubclassPerkEntry.ability(
            "ballistic_slam", "Ballistic Slam", "arc", "melee", "PRESS [C]",
            "Launch forward and crash into the ground in a Jolting Arc seismic shockwave that builds Bolt Charge.", 16,
            List.of("jolt"));
    private static final SubclassPerkEntry MEL_SHIELD_THROW = SubclassPerkEntry.ability(
            "shield_throw", "Shield Throw", "void", "melee", "PRESS [C]",
            "Hurl a Void Sentinel shield that ricochets between up to 3 targets, granting Void Overshield per hit.", 16, List.of());
    private static final SubclassPerkEntry MEL_POCKET_SINGULARITY = SubclassPerkEntry.ability(
            "pocket_singularity", "Pocket Singularity", "void", "melee", "PRESS [C]",
            "Launch an unstable tracking Void ball that detonates near enemies, knocking them back and applying Volatile.", 15,
            List.of("volatile"));
    private static final SubclassPerkEntry MEL_WITHERING_BLADE = SubclassPerkEntry.ability(
            "withering_blade", "Withering Blade", "stasis", "melee", "PRESS [C]",
            "Toss a Stasis kama shuriken that bounces off surfaces and targets, stacking Slow toward Freeze.", 14,
            List.of("freeze"));
    private static final SubclassPerkEntry MEL_PENUMBRAL_BLAST = SubclassPerkEntry.ability(
            "penumbral_blast", "Penumbral Blast", "stasis", "melee", "PRESS [C]",
            "Raise your Stasis staff and fire a bolt that immediately encases struck enemies in Stasis Freeze.", 17,
            List.of("freeze", "shatter"));
    private static final SubclassPerkEntry MEL_SHIVER_STRIKE = SubclassPerkEntry.ability(
            "shiver_strike", "Shiver Strike", "stasis", "melee", "PRESS [C]",
            "Lunge forward encased in Stasis matter, slowing nearby foes and triggering immediate Shatter on Frozen targets.", 16,
            List.of("freeze", "shatter"));
    private static final SubclassPerkEntry MEL_ARCANE_NEEDLE = SubclassPerkEntry.ability(
            "arcane_needle", "Arcane Needle", "strand", "melee", "PRESS [C]",
            "Sling a woven Strand needle that tracks your target, embedding to Unravel and Sever them.", 15,
            List.of("unravel"));
    private static final SubclassPerkEntry MEL_THREADED_SPIKE = SubclassPerkEntry.ability(
            "threaded_spike", "Threaded Spike", "strand", "melee", "PRESS [C]",
            "Throw a Strand rope dart that bounces across up to 4 enemies, Severing their outgoing damage by 35%.", 16, List.of());
    private static final SubclassPerkEntry MEL_NECROTIC_WAVE = SubclassPerkEntry.ability(
            "necrotic_wave", "Necrotic Wave", "strand", "melee", "PRESS [C]",
            "Project a Soulfire palm wave inflicting escalating toxin that spreads contagiously on target death.", 16, List.of());

    // Grenades
    private static final SubclassPerkEntry GRN_SOLAR = SubclassPerkEntry.ability(
            "solar_grenade", "Solar Grenade", "solar", "grenade", "TAP [X]",
            "Creates a flare of Solar Light that continually damages and stacks Scorch on trapped enemies toward Ignition.", 20,
            List.of("scorch", "ignition"));
    private static final SubclassPerkEntry GRN_THERMITE = SubclassPerkEntry.ability(
            "thermite_grenade", "Thermite Grenade", "solar", "grenade", "TAP [X]",
            "A grenade that sends forth four burning lines of Solar fire, inflicting heavy Scorch.", 20,
            List.of("scorch", "ignition"));
    private static final SubclassPerkEntry GRN_HEALING = SubclassPerkEntry.ability(
            "healing_grenade", "Healing Grenade", "solar", "grenade", "TAP [X]",
            "Cures allies on impact and creates an orb of benevolent Solar Light granting continuous Restoration.", 18, List.of());
    private static final SubclassPerkEntry GRN_SWARM = SubclassPerkEntry.ability(
            "swarm_grenade", "Swarm Grenade", "solar", "grenade", "TAP [X]",
            "Detonates on impact, releasing 5 seeking Solar drones that attack and Scorch nearby enemies.", 19,
            List.of("scorch"));
    private static final SubclassPerkEntry GRN_PULSE = SubclassPerkEntry.ability(
            "pulse_grenade", "Pulse Grenade", "arc", "grenade", "TAP [X]",
            "A grenade that periodically damages enemies inside its explosion radius and triggers Jolt lightning.", 20,
            List.of("jolt"));
    private static final SubclassPerkEntry GRN_FLASHBANG = SubclassPerkEntry.ability(
            "flashbang", "Flashbang Grenade", "arc", "grenade", "TAP [X]",
            "An explosive Arc grenade that deals damage and Blinds enemies looking at or caught in the blast.", 18, List.of());
    private static final SubclassPerkEntry GRN_MOTH_CAGE = SubclassPerkEntry.ability(
            "luminous_moth_cage", "Luminous Moth Cage", "arc", "grenade", "TAP [X]",
            "Releases twin Arc/Void Lucent Moths: one Jolts & Blinds enemies while the other shields an ally.", 21,
            List.of("jolt"));
    private static final SubclassPerkEntry GRN_VORTEX = SubclassPerkEntry.ability(
            "vortex_grenade", "Vortex Grenade", "void", "grenade", "TAP [X]",
            "Creates a Void vortex that pulls targets inward and continually damages and Weakens those trapped inside.", 22, List.of());
    private static final SubclassPerkEntry GRN_SCATTER = SubclassPerkEntry.ability(
            "scatter_grenade", "Scatter Grenade", "void", "grenade", "TAP [X]",
            "Splits into 6 Void submunitions covering a wide area with multiple Volatile explosions.", 19,
            List.of("volatile"));
    private static final SubclassPerkEntry GRN_SUPPRESSOR = SubclassPerkEntry.ability(
            "suppressor_grenade", "Suppressor Grenade", "void", "grenade", "TAP [X]",
            "An explosive Void grenade that Suppresses enemies, preventing them from using special abilities.", 20, List.of());
    private static final SubclassPerkEntry GRN_DUSKFIELD = SubclassPerkEntry.ability(
            "duskfield_grenade", "Duskfield Grenade", "stasis", "grenade", "TAP [X]",
            "Saps heat in a Stasis dome, rapidly stacking Slow on trapped targets until they Freeze solid.", 22,
            List.of("freeze", "shatter"));
    private static final SubclassPerkEntry GRN_COLDSNAP = SubclassPerkEntry.ability(
            "coldsnap_grenade", "Coldsnap Grenade", "stasis", "grenade", "TAP [X]",
            "Freezes on impact and sends out a Stasis seeker that chains Freeze across up to 3 nearby targets.", 19,
            List.of("freeze", "shatter"));
    private static final SubclassPerkEntry GRN_GLACIER = SubclassPerkEntry.ability(
            "glacier_grenade", "Glacier Grenade", "stasis", "grenade", "TAP [X]",
            "Forms Stasis crystal walls on impact that flash-Freeze nearby targets before detonating a Shatter wave.", 21,
            List.of("freeze", "shatter"));
    private static final SubclassPerkEntry GRN_SHACKLE = SubclassPerkEntry.ability(
            "shackle_grenade", "Shackle Grenade", "strand", "grenade", "TAP [X]",
            "A thrown weapon of weighted Strand matter that detonates on impact, Suspending targets midair.", 22,
            List.of("suspend"));
    private static final SubclassPerkEntry GRN_THREADLING = SubclassPerkEntry.ability(
            "threadling_grenade", "Threadling Grenade", "strand", "grenade", "TAP [X]",
            "A woven projectile that reweaves itself into 3 homing Strand Threadlings that Unravel struck targets.", 22,
            List.of("unravel"));
    private static final SubclassPerkEntry GRN_GRAPPLE = SubclassPerkEntry.ability(
            "strand_grapple", "Grapple", "strand", "grenade", "TAP [X]",
            "Weave a grappling hook of Strand matter, pulling yourself forward with Woven Mail and Unraveling momentum.", 22,
            List.of("unravel"));
    private static final SubclassPerkEntry GRN_MAELSTROM = SubclassPerkEntry.ability(
            "whirling_maelstrom", "Whirling Maelstrom", "strand", "grenade", "TAP [X]",
            "Hurl a spinning Strand Tangle dervish that seeks foes and continuously slices and Unravels them.", 23,
            List.of("unravel"));

    // Prismatic Transcendent Grenades (Pickable in Prismatic TRANSCENDENCE socket, overrides [X] while Transcendent)
    private static final SubclassPerkEntry TGRN_HAILFIRE_SPIKE = SubclassPerkEntry.ability(
            "hailfire_spike", "Hailfire Spike", "prismatic", "transcendent_grenade", "PRESS [X] WHILE TRANSCENDENT",
            "Stasis + Solar Transcendent device that encases targets in Stasis Freeze before erupting in a Solar Ignition.", 12,
            List.of("freeze", "shatter", "scorch", "ignition"));
    private static final SubclassPerkEntry TGRN_FREEZING_SINGULARITY = SubclassPerkEntry.ability(
            "freezing_singularity", "Freezing Singularity", "prismatic", "transcendent_grenade", "PRESS [X] WHILE TRANSCENDENT",
            "Void + Stasis singularity that pulls and Weakens enemies inward while a Stasis core Freezes and Shatters them.", 12,
            List.of("freeze", "shatter", "volatile"));
    private static final SubclassPerkEntry TGRN_ELECTRIFIED_SNARE = SubclassPerkEntry.ability(
            "electrified_snare", "Electrified Snare", "prismatic", "transcendent_grenade", "PRESS [X] WHILE TRANSCENDENT",
            "Strand + Arc snare that Suspends combatants helplessly midair in a high-voltage Arc Jolt lightning field.", 12,
            List.of("suspend", "jolt"));

    static {
        registerDefaults();
    }

    private SubclassRegistry() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    private static void registerDefaults() {
        // 1. SOLAR (#F2721B, LIGHT)
        register(new SubclassDefinition(
                SOLAR, "Solar", "Fury of undying stars • Light", Alignment.LIGHT, 0xFFF2721B,
                "destiny/subclass_solar.png", true,
                List.of(SUP_GOLDEN_GUN, SUP_WELL_OF_RADIANCE, SUP_SONG_OF_FLAME),
                List.of(CLS_HEALING_RIFT, CLS_PHOENIX_DIVE, CLS_ACROBATS_DODGE, CLS_EMPOWERING_RIFT, CLS_MARKSMANS_DODGE, CLS_RALLY_BARRICADE),
                List.of(JUMP_BURST_GLIDE, JUMP_STRAFE_LIFT, JUMP_TRIPLE_JUMP),
                List.of(MEL_INCINERATOR_SNAP, MEL_THROWING_HAMMER),
                List.of(GRN_SOLAR, GRN_THERMITE, GRN_HEALING, GRN_SWARM),
                List.of(
                        SubclassPerkEntry.aspect("hellion", "hellion_mortar", "Hellion", "solar", 2,
                                "CAST CLASS ABILITY [V]",
                                "Activate your Class Ability to grant Radiant and summon an orbiting Solar Soul mortar for 12s that lobs Scorching shells.",
                                List.of("scorch", "radiant")),
                        SubclassPerkEntry.aspect("consecration", "consecration_slam", "Consecration", "solar", 2,
                                "SPRINT / SLIDE + MELEE [C]",
                                "While sliding or sprinting, activate Melee to launch a forward wave of Scorch followed by an Igniting ground slam.",
                                List.of("scorch", "ignition")),
                        SubclassPerkEntry.aspect("knock_em_down", "knock_em_down", "Knock 'Em Down", "solar", 2,
                                "PASSIVE COMBAT LOOP",
                                "While Radiant, final blows with your equipped Solar Melee fully refund Melee energy and grant +45 Super energy.",
                                List.of("radiant")),
                        SubclassPerkEntry.aspect("gunpowder_gamble_aspect", "gunpowder_gamble", "Gunpowder Gamble", "solar", 3,
                                "HOLD GRENADE [X] (0.45s)",
                                "Hold [X] to overcharge your grenade into an improvised Solar explosive bundle that triggers an immediate Solar Ignition.",
                                List.of("scorch", "ignition"))
                ),
                List.of(
                        SubclassPerkEntry.fragment("ember_of_solace", "ember_of_solace", "Ember of Solace", "solar",
                                new StatDeltas(0, 0, 10, 0, 0),
                                "Radiant and Restoration effects have increased duration; defeating Scorched targets grants Cure and Restoration.",
                                List.of("scorch", "radiant")),
                        SubclassPerkEntry.fragment("ember_of_ashes", "ember_of_solace", "Ember of Ashes", "solar",
                                new StatDeltas(10, -10, 0, 0, 0),
                                "You apply +50% more Scorch stacks to targets with Solar abilities and weapons.",
                                List.of("scorch", "ignition")),
                        SubclassPerkEntry.fragment("ember_of_torches", "knock_em_down", "Ember of Torches", "solar",
                                new StatDeltas(-10, 10, 0, 0, 0),
                                "Powered Melee attacks against combatants make you and nearby allies Radiant.",
                                List.of("radiant")),
                        SubclassPerkEntry.fragment("ember_of_eruption", "gunpowder_gamble", "Ember of Eruption", "solar",
                                new StatDeltas(0, 0, -10, 0, 10),
                                "Your Solar Ignitions have +30% increased eruption radius and grant bonus Super energy.",
                                List.of("ignition")),
                        SubclassPerkEntry.fragment("ember_of_searing", "incinerator_snap", "Ember of Searing", "solar",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Defeating Scorched targets grants Melee energy and spawns an Orb of Power.",
                                List.of("scorch")),
                        SubclassPerkEntry.fragment("ember_of_empyrean", "healing_grenade", "Ember of Empyrean", "solar",
                                new StatDeltas(0, 0, 0, -10, 10),
                                "Solar weapon or ability final blows extend the duration of active Restoration and Radiant effects.",
                                List.of("radiant"))
                ),
                List.of()
        ));

        // 2. ARC (#5CC2F2, LIGHT)
        register(new SubclassDefinition(
                ARC, "Arc", "Conduit of living storm • Light", Alignment.LIGHT, 0xFF5CC2F2,
                "destiny/subclass_arc.png", true,
                List.of(SUP_THUNDERCRASH, SUP_STORMS_EDGE),
                List.of(CLS_THRUSTER, CLS_MARKSMANS_DODGE, CLS_GAMBLERS_DODGE, CLS_EMPOWERING_RIFT, CLS_RALLY_BARRICADE),
                List.of(JUMP_STRAFE_LIFT, JUMP_BURST_GLIDE, JUMP_TRIPLE_JUMP, JUMP_BLINK),
                List.of(MEL_CHAIN_LIGHTNING, MEL_THUNDERCLAP, MEL_BALLISTIC_SLAM),
                List.of(GRN_PULSE, GRN_FLASHBANG, GRN_MOTH_CAGE),
                List.of(
                        SubclassPerkEntry.aspect("lightning_surge", "lightning_surge", "Lightning Surge", "arc", 2,
                                "SPRINT / SLIDE + MELEE [C]",
                                "While sliding or sprinting, activate Melee to blink forward as pure Arc lightning, Jolting surrounding targets.",
                                List.of("jolt")),
                        SubclassPerkEntry.aspect("electrostatic_mind", "electrostatic_mind", "Electrostatic Mind", "arc", 2,
                                "PASSIVE COMBAT LOOP",
                                "Defeating Arc-debuffed (Jolted or Blinded) targets creates an energy trace and makes you Amplified.",
                                List.of("jolt")),
                        SubclassPerkEntry.aspect("touch_of_thunder", "pulse_grenade", "Touch of Thunder", "arc", 2,
                                "HOLD GRENADE [X] (0.45s)",
                                "Hold [X] to overcharge your Arc grenade (+30% potency, immediate Jolt discharge, and +3 Bolt Charge stacks).",
                                List.of("jolt")),
                        SubclassPerkEntry.aspect("tempest_conduct", "thruster", "Tempest Conduct", "arc", 3,
                                "CAST CLASS ABILITY [V]",
                                "Activating your Class Ability discharges a 4.5m Arc Jolt shockwave around you and grants Amplified.",
                                List.of("jolt"))
                ),
                List.of(
                        SubclassPerkEntry.fragment("spark_of_haste", "spark_of_haste", "Spark of Haste", "arc",
                                new StatDeltas(0, 10, 10, 0, 0),
                                "Sprinting for 1 second grants Amplified movement speed and greatly increased resilience while moving.",
                                List.of()),
                        SubclassPerkEntry.fragment("spark_of_shock", "pulse_grenade", "Spark of Shock", "arc",
                                new StatDeltas(-10, 0, 0, 0, 0),
                                "Your Arc grenades Jolt targets on impact.",
                                List.of("jolt")),
                        SubclassPerkEntry.fragment("spark_of_ions", "electrostatic_mind", "Spark of Ions", "arc",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Defeating a Jolted target refunds ability cooldowns across all equipped slots.",
                                List.of("jolt")),
                        SubclassPerkEntry.fragment("spark_of_resistance", "thundercrash", "Spark of Resistance", "arc",
                                new StatDeltas(0, 0, 0, 10, 0),
                                "While surrounded by 2 or more combatants, you are more resistant to incoming damage (+15% DR).",
                                List.of()),
                        SubclassPerkEntry.fragment("spark_of_discharge", "chain_lightning", "Spark of Discharge", "arc",
                                new StatDeltas(0, 0, -10, 0, 10),
                                "Arc weapon final blows build Bolt Charge stacks and grant bonus Super energy.",
                                List.of("jolt")),
                        SubclassPerkEntry.fragment("spark_of_beacons", "flashbang", "Spark of Beacons", "arc",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "While you are Amplified, Arc Special and Heavy weapon final blows create a blinding explosion.",
                                List.of())
                ),
                List.of()
        ));

        // 3. VOID (#B184E5, LIGHT)
        register(new SubclassDefinition(
                VOID, "Void", "Gravity between the stars • Light", Alignment.LIGHT, 0xFFB184E5,
                "destiny/subclass_void.png", true,
                List.of(SUP_NOVA_BOMB, SUP_TWILIGHT_ARSENAL, SUP_WARD_OF_DAWN),
                List.of(CLS_TOWERING_BARRICADE, CLS_HEALING_RIFT, CLS_GAMBLERS_DODGE, CLS_MARKSMANS_DODGE, CLS_EMPOWERING_RIFT),
                List.of(JUMP_BURST_GLIDE, JUMP_STRAFE_LIFT, JUMP_TRIPLE_JUMP, JUMP_BLINK),
                List.of(MEL_SHIELD_THROW, MEL_POCKET_SINGULARITY),
                List.of(GRN_VORTEX, GRN_SCATTER, GRN_SUPPRESSOR),
                List.of(
                        SubclassPerkEntry.aspect("child_of_the_old_gods", "void_soul", "Child of the Old Gods", "void", 2,
                                "CAST CLASS ABILITY [V]",
                                "Cast your Class Ability to deploy a sentient Void Soul that Weakens targets and siphons health + ability energy.",
                                List.of("devour")),
                        SubclassPerkEntry.aspect("feed_the_void", "feed_the_void", "Feed the Void", "void", 2,
                                "PASSIVE COMBAT LOOP",
                                "Defeat a target with a Void ability or Void debuff to activate Devour, restoring health and Grenade energy on kills.",
                                List.of("devour")),
                        SubclassPerkEntry.aspect("chaos_accelerant", "vortex_grenade", "Chaos Accelerant", "void", 2,
                                "HOLD GRENADE [X] (0.45s)",
                                "Hold [X] to overcharge your Void grenade, making it deadlier (+30% damage) and applying Volatile + Weaken.",
                                List.of("volatile")),
                        SubclassPerkEntry.aspect("stylish_executioner", "echo_of_reprisal", "Stylish Executioner", "void", 3,
                                "PASSIVE COMBAT LOOP",
                                "Defeating a Weakened, Suppressed, or Volatile target grants 4s Invisibility and empowers your next melee to Weaken.",
                                List.of("volatile"))
                ),
                List.of(
                        SubclassPerkEntry.fragment("echo_of_reprisal", "echo_of_reprisal", "Echo of Reprisal", "void",
                                new StatDeltas(0, 0, 0, 0, 10),
                                "Final blows when crouched or surrounded by combatants grant Super energy and Void Overshield.",
                                List.of()),
                        SubclassPerkEntry.fragment("echo_of_undermining", "vortex_grenade", "Echo of Undermining", "void",
                                new StatDeltas(-20, 0, 0, 0, 0),
                                "Your Void grenades Weaken targets (+15% incoming damage).",
                                List.of()),
                        SubclassPerkEntry.fragment("echo_of_instability", "scatter_grenade", "Echo of Instability", "void",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "Defeating targets with grenades grants Volatile Rounds to your Void weapons for 8s.",
                                List.of("volatile")),
                        SubclassPerkEntry.fragment("echo_of_starvation", "feed_the_void", "Echo of Starvation", "void",
                                new StatDeltas(0, 0, -10, 0, 0),
                                "Picking up an Orb of Power or Void Trace grants Devour.",
                                List.of("devour")),
                        SubclassPerkEntry.fragment("echo_of_persistence", "ward_of_dawn", "Echo of Persistence", "void",
                                new StatDeltas(0, 0, -10, 10, 0),
                                "Void buffs applied to you (Void Overshield, Devour, Invisibility) have +40% increased duration.",
                                List.of("devour")),
                        SubclassPerkEntry.fragment("echo_of_leeching", "pocket_singularity", "Echo of Leeching", "void",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Melee final blows start health regeneration for you and nearby allies.",
                                List.of())
                ),
                List.of()
        ));

        // 4. STASIS (#4D88FF, DARKNESS)
        register(new SubclassDefinition(
                STASIS, "Stasis", "Absolute zero crystalline control • Darkness", Alignment.DARKNESS, 0xFF4D88FF,
                "destiny/subclass_stasis.png", true,
                List.of(SUP_SILENCE_SQUALL),
                List.of(CLS_HEALING_RIFT, CLS_RALLY_BARRICADE, CLS_MARKSMANS_DODGE, CLS_GAMBLERS_DODGE, CLS_TOWERING_BARRICADE),
                List.of(JUMP_BURST_GLIDE, JUMP_STRAFE_LIFT, JUMP_TRIPLE_JUMP),
                List.of(MEL_WITHERING_BLADE, MEL_PENUMBRAL_BLAST, MEL_SHIVER_STRIKE),
                List.of(GRN_DUSKFIELD, GRN_COLDSNAP, GRN_GLACIER),
                List.of(
                        SubclassPerkEntry.aspect("bleak_watcher", "bleak_watcher", "Bleak Watcher", "stasis", 2,
                                "HOLD GRENADE [X] (0.45s)",
                                "Hold [X] to convert your grenade into an autonomous Stasis Turret that fires Slow-stacking salvos until foes Freeze. Tap [X] for base grenade.",
                                List.of("freeze", "shatter")),
                        SubclassPerkEntry.aspect("rime_coat_aegis", "rime_coat_aegis", "Rime-Coat Aegis", "stasis", 2,
                                "PASSIVE COMBAT LOOP",
                                "While protected by Frost Armor, Overshield, or a Rift, nearby hostiles accumulate Stasis Slow bursts every 2s.",
                                List.of("freeze")),
                        SubclassPerkEntry.aspect("howl_of_the_storm", "penumbral_blast", "Howl of the Storm", "stasis", 2,
                                "SPRINT / SLIDE + MELEE [C]",
                                "While sliding or sprinting, activate Melee to launch a wave of Stasis crystals that Freeze targets in front of you.",
                                List.of("freeze", "shatter")),
                        SubclassPerkEntry.aspect("grim_harvest", "whisper_of_chains", "Grim Harvest", "stasis", 3,
                                "PASSIVE COMBAT LOOP",
                                "Defeating Slowed or Frozen combatants builds Frost Armor stacks (up to 40% DR) and refunds Melee energy.",
                                List.of("freeze", "shatter"))
                ),
                List.of(
                        SubclassPerkEntry.fragment("whisper_of_chains", "whisper_of_chains", "Whisper of Chains", "stasis",
                                new StatDeltas(0, 0, 10, 10, 0),
                                "While near Frozen targets or Slowed combatants, you build protective Frost Armor stacks.",
                                List.of("freeze")),
                        SubclassPerkEntry.fragment("whisper_of_fissures", "glacier_grenade", "Whisper of Fissures", "stasis",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "Increases the damage and burst radius of Stasis Shatter detonations by 30%.",
                                List.of("shatter")),
                        SubclassPerkEntry.fragment("whisper_of_shards", "duskfield_grenade", "Whisper of Shards", "stasis",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "Shattering a Frozen target boosts your Grenade recharge rate for 5 seconds.",
                                List.of("freeze", "shatter")),
                        SubclassPerkEntry.fragment("whisper_of_rime", "rime_coat_aegis", "Whisper of Rime", "stasis",
                                new StatDeltas(0, 0, 0, 10, 0),
                                "Frost Armor has increased maximum duration and +5% extra damage resistance while active.",
                                List.of()),
                        SubclassPerkEntry.fragment("whisper_of_durance", "withering_blade", "Whisper of Durance", "stasis",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Slow effects that you apply to targets last +40% longer.",
                                List.of("freeze")),
                        SubclassPerkEntry.fragment("whisper_of_rending", "shiver_strike", "Whisper of Rending", "stasis",
                                new StatDeltas(0, 0, 0, 0, 10),
                                "Primary ammo and Kinetic weapons do +35% increased damage to Frozen targets.",
                                List.of("freeze", "shatter"))
                ),
                List.of()
        ));

        // 5. STRAND (#35E076, DARKNESS)
        register(new SubclassDefinition(
                STRAND, "Strand", "Psychic weave of cosmic threads • Darkness", Alignment.DARKNESS, 0xFF35E076,
                "destiny/subclass_strand.png", true,
                List.of(SUP_NEEDLESTORM),
                List.of(CLS_THRUSTER, CLS_HEALING_RIFT, CLS_ACROBATS_DODGE, CLS_GAMBLERS_DODGE, CLS_RALLY_BARRICADE),
                List.of(JUMP_BURST_GLIDE, JUMP_STRAFE_LIFT, JUMP_TRIPLE_JUMP),
                List.of(MEL_ARCANE_NEEDLE, MEL_THREADED_SPIKE, MEL_NECROTIC_WAVE),
                List.of(GRN_SHACKLE, GRN_THREADLING, GRN_GRAPPLE, GRN_MAELSTROM),
                List.of(
                        SubclassPerkEntry.aspect("flechette_storm", "flechette_storm", "Flechette Storm", "strand", 2,
                                "SPRINT / SLIDE + MELEE [C]",
                                "While sliding or sprinting, activate Melee to leap upward and hurl a 5-blade storm of Unraveling Strand projectiles.",
                                List.of("unravel")),
                        SubclassPerkEntry.aspect("into_the_fray", "into_the_fray", "Into the Fray", "strand", 2,
                                "PASSIVE COMBAT LOOP",
                                "Casting a Class or Strand ability weaves Woven Mail (45% DR) and increases Melee regeneration while protected.",
                                List.of()),
                        SubclassPerkEntry.aspect("mindspun_invocation", "shackle_grenade", "Mindspun Invocation", "strand", 2,
                                "HOLD GRENADE [X] (0.45s)",
                                "Hold [X] to weave your Strand grenade into a Suspending Weaver's Trance burst + Woven Mail + 3 homing Threadlings.",
                                List.of("suspend", "unravel")),
                        SubclassPerkEntry.aspect("weavers_call", "threadling_grenade", "Weaver's Call", "strand", 3,
                                "CAST CLASS ABILITY [V]",
                                "Cast your Class Ability to weave and deploy three homing Strand Threadlings that seek and Unravel nearby foes.",
                                List.of("unravel"))
                ),
                List.of(
                        SubclassPerkEntry.fragment("thread_of_warding", "thread_of_warding", "Thread of Warding", "strand",
                                new StatDeltas(0, 0, 0, -10, 10),
                                "Picking up an Orb of Power or XP orb grants Woven Mail (45% combat damage resistance).",
                                List.of()),
                        SubclassPerkEntry.fragment("thread_of_generation", "strand_grapple", "Thread of Generation", "strand",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "Dealing damage with any weapon or ability generates bonus Grenade energy.",
                                List.of()),
                        SubclassPerkEntry.fragment("thread_of_continuity", "shackle_grenade", "Thread of Continuity", "strand",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Suspend, Unravel, and Sever effects applied to targets have +40% increased duration.",
                                List.of("suspend", "unravel")),
                        SubclassPerkEntry.fragment("thread_of_fury", "whirling_maelstrom", "Thread of Fury", "strand",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Damaging targets with Strand abilities or explosives grants bonus Melee energy.",
                                List.of()),
                        SubclassPerkEntry.fragment("thread_of_propagation", "arcane_needle", "Thread of Propagation", "strand",
                                new StatDeltas(0, 10, -10, 0, 0),
                                "Powered Melee final blows grant Unraveling Rounds to your Strand weapons for 8s.",
                                List.of("unravel")),
                        SubclassPerkEntry.fragment("thread_of_ascent", "threaded_spike", "Thread of Ascent", "strand",
                                new StatDeltas(0, 0, 10, 0, 0),
                                "Activating your Grenade ability automatically reloads your equipped weapon.",
                                List.of())
                ),
                List.of()
        ));

        // 6. PRISMATIC (#E582B2, SYNTHESIS) — Curated Multi-Elemental Pools + 12 Exclusive Facets + 3 Transcendent Grenades
        register(new SubclassDefinition(
                PRISMATIC, "Prismatic", "Harmony of Light & Darkness • Synthesis", Alignment.SYNTHESIS, 0xFFE582B2,
                "destiny/subclass_prismatic.png", true,
                List.of(SUP_SONG_OF_FLAME, SUP_STORMS_EDGE, SUP_TWILIGHT_ARSENAL, SUP_SILENCE_SQUALL, SUP_NEEDLESTORM),
                List.of(CLS_PHOENIX_DIVE, CLS_THRUSTER, CLS_GAMBLERS_DODGE, CLS_HEALING_RIFT, CLS_RALLY_BARRICADE),
                List.of(JUMP_BURST_GLIDE, JUMP_STRAFE_LIFT, JUMP_TRIPLE_JUMP, JUMP_BLINK),
                List.of(MEL_INCINERATOR_SNAP, MEL_CHAIN_LIGHTNING, MEL_SHIELD_THROW, MEL_WITHERING_BLADE, MEL_ARCANE_NEEDLE),
                List.of(GRN_HEALING, GRN_PULSE, GRN_VORTEX, GRN_DUSKFIELD, GRN_SHACKLE),
                List.of(
                        SubclassPerkEntry.aspect("feed_the_void", "feed_the_void", "Feed the Void", "void", 2,
                                "ANY ABILITY FINAL BLOW",
                                "Defeat a target with ANY elemental ability to activate Devour, restoring health and Grenade energy on every kill.",
                                List.of("devour")),
                        SubclassPerkEntry.aspect("hellion", "hellion_mortar", "Hellion", "solar", 3,
                                "CAST CLASS ABILITY [V]",
                                "Activate your Class Ability to summon a Solar mortar soul for 12s that lobs Scorching projectiles at foes.",
                                List.of("scorch", "radiant")),
                        SubclassPerkEntry.aspect("bleak_watcher", "bleak_watcher", "Bleak Watcher", "stasis", 2,
                                "HOLD GRENADE [X] (0.45s)",
                                "Hold [X] to convert ANY equipped grenade into a Stasis Turret that Slows and Freezes nearby combatants.",
                                List.of("freeze", "shatter")),
                        SubclassPerkEntry.aspect("consecration", "consecration_slam", "Consecration", "solar", 2,
                                "SPRINT / SLIDE + MELEE [C]",
                                "While sliding or sprinting, activate Melee to unleash a forward Scorch wave followed by a Solar Ignition slam.",
                                List.of("scorch", "ignition")),
                        SubclassPerkEntry.aspect("lightning_surge", "lightning_surge", "Lightning Surge", "arc", 3,
                                "SPRINT / SLIDE + MELEE [C]",
                                "While sliding or sprinting, activate Melee to blink forward in an Arc lightning storm that Jolts targets.",
                                List.of("jolt")),
                        SubclassPerkEntry.aspect("stylish_executioner", "echo_of_reprisal", "Stylish Executioner", "void", 2,
                                "ANY DEBUFFED FINAL BLOW",
                                "Defeating a target affected by ANY elemental debuff grants 4s Invisibility and makes your next melee Weaken.",
                                List.of("volatile", "scorch", "jolt", "freeze", "suspend", "unravel"))
                ),
                List.of(
                        SubclassPerkEntry.fragment("facet_of_balance", "facet_of_ruin", "Facet of Balance", "prismatic",
                                new StatDeltas(10, 10, 0, 0, 0),
                                "Defeating targets with Light damage grants Melee energy; defeating targets with Darkness damage grants Grenade energy.",
                                List.of()),
                        SubclassPerkEntry.fragment("facet_of_grace", "facet_of_ruin", "Facet of Grace", "prismatic",
                                new StatDeltas(-10, 0, 0, 0, 15),
                                "Damaging targets with Kinetic weapons grants bonus Transcendence energy to both Light and Darkness meters.",
                                List.of()),
                        SubclassPerkEntry.fragment("facet_of_hope", "healing_rift", "Facet of Hope", "prismatic",
                                new StatDeltas(0, 0, 10, 0, 0),
                                "While you have any elemental buff, your Class Ability regenerates 40% faster.",
                                List.of("radiant", "devour")),
                        SubclassPerkEntry.fragment("facet_of_protection", "ward_of_dawn", "Facet of Protection", "prismatic",
                                new StatDeltas(0, 0, 0, 10, 0),
                                "While surrounded by combatants, you are more resistant to incoming damage (15% DR; 25% DR while Transcendent).",
                                List.of()),
                        SubclassPerkEntry.fragment("facet_of_purpose", "song_of_flame", "Facet of Purpose", "prismatic",
                                new StatDeltas(0, 0, -10, 0, 10),
                                "Picking up an Orb of Power grants an elemental buff matching your equipped Super element.",
                                List.of("radiant")),
                        SubclassPerkEntry.fragment("facet_of_ruin", "facet_of_ruin", "Facet of Ruin", "prismatic",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Increases the size and damage of Stasis Shatters and Solar Ignitions by 25%, and fractures Frozen/Scorched foes.",
                                List.of("shatter", "ignition")),
                        SubclassPerkEntry.fragment("facet_of_dawn", "incinerator_snap", "Facet of Dawn", "prismatic",
                                new StatDeltas(0, -10, 0, 0, 0),
                                "Powered Melee hits against targets make you Radiant; Powered Melee final blows make nearby allies Radiant.",
                                List.of("radiant")),
                        SubclassPerkEntry.fragment("facet_of_dominance", "pulse_grenade", "Facet of Dominance", "prismatic",
                                new StatDeltas(-10, 0, 0, 0, 0),
                                "Your Void grenades Weaken targets and your Arc grenades Jolt targets.",
                                List.of("jolt")),
                        SubclassPerkEntry.fragment("facet_of_bravery", "arcane_needle", "Facet of Bravery", "prismatic",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "Grenade final blows grant Volatile Rounds to Void weapons; Powered Melee final blows grant Unraveling Rounds to Strand weapons.",
                                List.of("volatile", "unravel")),
                        SubclassPerkEntry.fragment("facet_of_courage", "prism_cleave", "Facet of Courage", "prismatic",
                                new StatDeltas(10, 10, 0, 0, 0),
                                "Your Arc, Solar, and Void abilities deal +15% increased damage to targets afflicted with Darkness debuffs.",
                                List.of("freeze", "suspend", "unravel")),
                        SubclassPerkEntry.fragment("facet_of_devotion", "freezing_singularity", "Facet of Devotion", "prismatic",
                                new StatDeltas(0, 10, 0, 0, 0),
                                "Defeating targets afflicted with Darkness debuffs (Stasis or Strand) grants bonus Light Transcendence energy.",
                                List.of("freeze", "suspend", "unravel")),
                        SubclassPerkEntry.fragment("facet_of_sacrifice", "hailfire_spike", "Facet of Sacrifice", "prismatic",
                                new StatDeltas(10, 0, 0, 0, 0),
                                "While you have a Light buff, ability final blows grant bonus Darkness Transcendence energy.",
                                List.of("radiant", "devour"))
                ),
                List.of(TGRN_HAILFIRE_SPIKE, TGRN_FREEZING_SINGULARITY, TGRN_ELECTRIFIED_SNARE)
        ));
    }

    /**
     * Registers a SubclassDefinition (including any future 7th subclass with unlockedByDefault = false).
     */
    public static synchronized void register(SubclassDefinition def) {
        REGISTRY.put(def.id(), def);
        indexPool(def.supers());
        indexPool(def.classAbilities());
        indexPool(def.jumps());
        indexPool(def.melees());
        indexPool(def.grenades());
        indexPool(def.aspects());
        indexPool(def.fragments());
        indexPool(def.transcendentGrenades());
    }

    private static void indexPool(List<SubclassPerkEntry> pool) {
        for (SubclassPerkEntry e : pool) {
            ALL_PERKS.putIfAbsent(e.id(), e);
        }
    }

    public static Collection<SubclassDefinition> all() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    public static SubclassDefinition get(ResourceLocation id) {
        return id == null ? null : REGISTRY.get(id);
    }

    public static SubclassDefinition getOrSolar(ResourceLocation id) {
        SubclassDefinition d = get(id);
        return d != null ? d : REGISTRY.get(SOLAR);
    }

    public static SubclassPerkEntry getAnyPerk(ResourceLocation id) {
        return id == null ? null : ALL_PERKS.get(id);
    }

    /**
     * Resolves any damage element key ("solar", "arc", "void", "stasis", "strand", "prismatic", "kinetic",
     * or any dynamically registered 7th subclass path) to its Alignment for Prismatic Transcendence routing.
     * Returns null for "kinetic" (which charges BOTH Light and Darkness bars equally).
     */
    public static Alignment resolveElementAlignment(String elementKey) {
        if (elementKey == null || elementKey.isEmpty() || "kinetic".equalsIgnoreCase(elementKey)) {
            return null;
        }
        String norm = elementKey.toLowerCase(Locale.ROOT);
        for (SubclassDefinition def : REGISTRY.values()) {
            if (def.id().getPath().equals(norm)) {
                return def.alignment();
            }
        }
        return switch (norm) {
            case "solar", "arc", "void" -> Alignment.LIGHT;
            case "stasis", "strand" -> Alignment.DARKNESS;
            case "prismatic", "resonance" -> Alignment.SYNTHESIS;
            default -> null;
        };
    }
}
