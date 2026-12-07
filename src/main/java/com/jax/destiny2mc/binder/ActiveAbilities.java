package com.jax.destiny2mc.binder;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;

/**
 * Authoritative Destiny Subclass 3.0 Active Ability Catalog (Grenades, Transcendent Grenades,
 * Powered Melees, Aspect Strikes, Class Abilities, Elemental Souls, and Supers).
 */
public final class ActiveAbilities {
    private ActiveAbilities() {}

    public enum Action {
        // --- Section 1: Tactical / Grenade & Prismatic Transcendent Grenades ---
        SOLAR_GRENADE("Solar Grenade", "solar", "grenade", 0, 0, 20, "A burning sun pulses four times over three seconds, stacking Scorch toward Ignition."),
        THERMITE_GRENADE("Thermite Grenade", "solar", "grenade", 0, 0, 20, "Projects four forward waves of Solar fire inflicting heavy Scorch stacks."),
        HEALING_GRENADE("Healing Grenade", "solar", "grenade", 0, 0, 18, "Throws a restorative Solar grenade granting instant Cure and continuous Restoration to allies."),
        SWARM_GRENADE("Swarm Grenade", "solar", "grenade", 0, 0, 19, "Detonates on impact to release 5 seeking Solar micro-drones that Scorch nearby foes."),
        GUNPOWDER_GAMBLE("Gunpowder Gamble", "solar", "grenade", 0, 0, 24, "Hurls an improvised bundle of Solar explosives that triggers an immediate Solar Ignition blast."),
        PULSE_GRENADE("Pulse Grenade", "arc", "grenade", 0, 0, 20, "An Arc field pulses Jolt chain lightning strikes and spawns Ionic/Void Traces."),
        FLASHBANG("Flashbang Grenade", "arc", "grenade", 0, 0, 18, "An Arc flash inflicts Blind and halts enemy target acquisition within five blocks."),
        LUMINOUS_MOTH_CAGE("Luminous Moth Cage", "arc", "grenade", 0, 0, 21, "Releases twin Lucent Moths: one seeks foes to Jolt & Blind, one seeks allies to grant Void Overshield."),
        VORTEX_GRENADE("Vortex Grenade", "void", "grenade", 0, 0, 22, "A dark Void singularity pulls enemies inward and inflicts Weaken."),
        SCATTER_GRENADE("Scatter Grenade", "void", "grenade", 0, 0, 19, "Splits into 6 Void submunitions covering the impact zone in Volatile blasts."),
        SUPPRESSOR_GRENADE("Suppressor Grenade", "void", "grenade", 0, 0, 20, "Inflicts Suppress and Weaken, silencing enemy special attacks and cutting outgoing damage."),
        DUSKFIELD_GRENADE("Duskfield Grenade", "stasis", "grenade", 0, 0, 22, "An expanding Stasis dome stacks Slow on trapped enemies until they Freeze solid."),
        COLDSNAP_GRENADE("Coldsnap Grenade", "stasis", "grenade", 0, 0, 19, "Seeking Stasis ice snaps across up to three nearby enemies, encasing each in Stasis Freeze."),
        GLACIER_GRENADE("Glacier Grenade", "stasis", "grenade", 0, 0, 21, "Erupts Stasis crystal pillars that flash-freeze nearby hostiles before detonating a Shatter blast."),
        SHACKLE_GRENADE("Shackle Grenade", "strand", "grenade", 0, 0, 22, "Detonates a Strand bola that lifts and Suspends enemies helplessly midair."),
        THREADLING_GRENADE("Threadling Grenade", "strand", "grenade", 0, 0, 22, "Deploys three homing Strand Threadlings that seek foes and inflict Unravel."),
        STRAND_GRAPPLE("Strand Grapple", "strand", "grenade", 0, 0, 22, "Grapple-swing forward with physical momentum, gain Woven Mail, and unleash an Unraveling strike."),
        WHIRLING_MAELSTROM("Whirling Maelstrom", "strand", "grenade", 0, 0, 23, "Spins a seeking Strand Tangle dervish that continuously slices, Severs, and Unravels nearby foes."),
        FREEZING_SINGULARITY("Freezing Singularity", "prismatic", "grenade", 0, 0, 24, "A Prismatic Void well reels and Weakens enemies inward before its Stasis core Freezes and Shatters."),
        HAILFIRE_SPIKE("Hailfire Spike", "prismatic", "grenade", 0, 0, 24, "Encases nearby enemies in Stasis Freeze on impact, then detonates a Solar Ignition aftershock."),
        ELECTRIFIED_SNARE("Electrified Snare", "prismatic", "grenade", 0, 0, 24, "Ensnares and Suspends targets midair in a Strand lattice while pulsing high-voltage Arc Jolt lightning."),

        // --- Section 2: Powered Melee / Aspect Strike ---
        INCINERATOR_SNAP("Incinerator Snap", "solar", "melee", 0, 0, 14, "Snaps a 5-spark fan of Solar embers stacking Scorch and triggering an immediate Ignition on focus targets."),
        THROWING_HAMMER("Throwing Hammer", "solar", "melee", 0, 0, 15, "Throws a Radiant Solar hammer that Scorches on hit; rebounding catch grants Cure and refreshes melee."),
        CONSECRATION_SLAM("Consecration Slam", "solar", "melee", 0, 0, 18, "Launches a forward wave of Scorching Solar fire, followed by a ground slam that Ignites Scorched foes."),
        CHAIN_LIGHTNING("Chain Lightning", "arc", "melee", 0, 0, 14, "Jolting close-range Arc strike that chains across nearby hostiles and builds Bolt Charge."),
        THUNDERCLAP("Thunderclap", "arc", "melee", 0, 0, 18, "Charged directional Arc concussive blast inflicting Jolt, Bolt Charge, and heavy knockback."),
        BALLISTIC_SLAM("Ballistic Slam", "arc", "melee", 0, 0, 16, "Rockets forward and crashes downward with a Jolting Arc seismic shockwave granting Bolt Charge."),
        LIGHTNING_SURGE("Lightning Surge", "arc", "melee", 0, 0, 17, "Blink-teleports forward as pure Arc lightning, Jolting surrounding foes and granting Amplified."),
        SHIELD_THROW("Shield Throw", "void", "melee", 0, 0, 16, "Ricochets a Void Sentinel shield across up to 3 enemies, granting Void Overshield per hit."),
        POCKET_SINGULARITY("Pocket Singularity", "void", "melee", 0, 0, 15, "Launches a tracking Void bolt that blasts foes backward and inflicts Volatile."),
        SHIVER_STRIKE("Shiver Strike", "stasis", "melee", 0, 0, 16, "Lunges forward, applying Stasis Slow and triggering instant Shatter on Slowed or Frozen foes."),
        PENUMBRAL_BLAST("Penumbral Blast", "stasis", "melee", 0, 0, 17, "Fires a Stasis staff bolt that immediately encases struck enemies in Stasis Freeze."),
        WITHERING_BLADE("Withering Blade", "stasis", "melee", 0, 0, 14, "Ricochets a Stasis shuriken across up to 3 enemies, inflicting heavy Slow and granting Frost Armor."),
        THREADED_SPIKE("Threaded Spike", "strand", "melee", 0, 0, 16, "Ricochets a Strand rope dart across up to 4 targets, inflicting Sever (-35% outgoing damage)."),
        ARCANE_NEEDLE("Arcane Needle", "strand", "melee", 0, 0, 15, "Fires a seeking Strand needle inflicting both Unravel and Sever."),
        FLECHETTE_STORM("Flechette Storm", "strand", "melee", 0, 0, 18, "Vaults upward and hurls a 5-blade storm of Strand projectiles inflicting Unravel and Sever."),
        NECROTIC_WAVE("Necrotic Wave", "strand", "melee", 0, 0, 16, "Unleashes a Soulfire palm wave inflicting escalating Necrotic toxin that spreads on death."),
        PRISM_CLEAVE("Prism Cleave", "prismatic", "melee", 0, 0, 18, "Slices a frontal cone with Stasis Freeze, then detonates a Solar Ignition fracture."),
        STORM_SNARE("Storm Snare", "prismatic", "melee", 0, 0, 18, "Suspends the primary target in Strand weave and chains Arc Jolt across surrounding foes."),

        // --- Section 3: Class Sustain & Aspect Companions ---
        MARKSMANS_DODGE("Marksman's Dodge", "arc", "class", 0, 0, 24, "Directional evade that instantly reloads your held weapon from reserves."),
        ACROBATS_DODGE("Acrobat's Dodge", "solar", "class", 0, 0, 26, "Acrobatic vault granting 8s of Radiant (+25% weapon damage & shield-piercing rounds) to nearby allies."),
        GAMBLERS_DODGE("Gambler's Dodge", "void", "class", 0, 0, 24, "Evade near hostiles to immediately recharge your Powered Melee ability."),
        THRUSTER("Thruster", "arc", "class", 0, 0, 15, "Low-cooldown lateral Arc burst evade granting Bolt Charge and Jolting nearby pursuers."),
        PHOENIX_DIVE("Phoenix Dive", "solar", "class", 0, 0, 22, "Dive rapidly downward, granting Cure + Restoration to allies and Scorching nearby foes."),
        HEALING_RIFT("Healing Rift", "solar", "class", 0, 0, 28, "Conjures an 8s ground sanctuary granting continuous Restoration and Void Overshield."),
        EMPOWERING_RIFT("Empowering Rift", "arc", "class", 0, 0, 28, "Conjures an 8s ground sanctuary granting +20% outgoing weapon damage."),
        TOWERING_BARRICADE("Towering Barricade", "void", "class", 0, 0, 30, "Projects a tall Void wall intercepting hostile fire for 8s and blinding enemies who cross it."),
        RALLY_BARRICADE("Rally Barricade", "solar", "class", 0, 0, 25, "Waist-high cover granting rapid reload speed, stability, and flinch resistance."),
        BLEAK_WATCHER("Bleak Watcher", "stasis", "class", 0, 0, 30, "Deploys an autonomous Stasis Turret for 12s that fires Slow-stacking salvos until enemies Freeze."),
        VOID_SOUL("Child of the Old Gods", "void", "class", 0, 0, 28, "Deploys a sentient Void Soul field that Weakens enemies and siphons Health and ability energy."),
        HELLION_MORTAR("Hellion", "solar", "class", 0, 0, 28, "Grants Radiant and summons an orbiting Solar Soul for 12s that lobs Scorching mortar shells."),
        HAZARDOUS_VOLLEY("Hazardous Volley", "solar", "class", 0, 0, 26, "Evade backward while firing 4 tracking Exodus micro-rockets."),

        // --- Section 4: Ultimate / Super ---
        GOLDEN_GUN("Golden Gun", "solar", "super", 0, 0, 75, "Unleashes 3 hitscan Solar precision shots triggering Ignition (Celestial Nighthawk condenses into 1x massive shot)."),
        NOVA_BOMB_CATACLYSM("Nova Bomb: Cataclysm", "void", "super", 0, 0, 78, "Hurls a slow-tracking Void singularity inflicting Weaken & Volatile before splitting into 4 seeking Axion bolts."),
        TWILIGHT_ARSENAL("Twilight Arsenal", "void", "super", 0, 0, 78, "Hurls three massive Void Axes that pull, Weaken (x2), and detonate Volatile blasts on impact."),
        THUNDERCRASH("Thundercrash", "arc", "super", 0, 0, 75, "Launches you in Arc ballistic flight granting Amplified & DR, culminating in a cataclysmic Jolting meteor slam."),
        STORMS_EDGE("Storm's Edge", "arc", "super", 0, 0, 72, "Throws an electrified Arc dagger and blink-strikes to impact in a lethal Jolting vortex."),
        WARD_OF_DAWN("Ward of Dawn", "void", "super", 0, 0, 76, "Conjures an indestructible Void dome granting Void Overshield and Weapons of Light (+25% weapon damage)."),
        WELL_OF_RADIANCE("Well of Radiance", "solar", "super", 0, 0, 80, "Plunges a Solar Dawnblade into the ground, creating a 15s sanctuary of Radiant and Restoration x2."),
        SONG_OF_FLAME("Song of Flame", "solar", "super", 0, 0, 78, "14s Solar Super overdrive: 50% DR, 4.0x ability regeneration, Radiant, and Scorching weapon rounds."),
        SILENCE_AND_SQUALL("Silence and Squall", "stasis", "super", 0, 0, 76, "Hurls twin Stasis Kamas: Kama 1 flash-freezes all foes; Kama 2 summons a roaming Shatter blizzard."),
        NEEDLESTORM("Needlestorm", "strand", "super", 0, 0, 78, "Launches 9 hardened Strand needles inflicting Unravel before evolving into 5 seeking Threadlings.");

        final BinderAbility definition;

        Action(String name, String element, String category, int motes, int levels, int seconds, String summary) {
            definition = new BinderAbility(name().toLowerCase(Locale.ROOT), name, element, category, summary, motes, levels, seconds * 20);
        }

        String element() {
            return definition.element();
        }
    }

    private static final List<BinderAbility> CATALOG = Arrays.stream(Action.values()).map(a -> a.definition).toList();

    public static List<BinderAbility> catalog() {
        return CATALOG;
    }

    public static void accelerateHeldReload(ServerPlayer owner) {
        AbilityCombat.accelerateReload(owner, true);
    }

    public static boolean cast(ServerPlayer owner, String id) {
        if (id == null || !owner.isAlive() || owner.isSpectator()) return false;
        Action action;
        try {
            action = Action.valueOf(id.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        return AbilityCombat.cast(owner, action);
    }
}
