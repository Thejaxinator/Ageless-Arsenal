package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.tenno.abilities.WarframeAbilityId;
import com.jax.destiny2mc.tenno.abilities.WarframeActiveAbilities;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * Authoritative Pure Destiny Subclass Active Pool (60 Active Powers: 20 Grenades, 18 Melees, 12 Class, 10 Supers).
 * All Warframe/Helminth bleed entries and Exalted abilities have been removed from the Destiny catalog.
 * Supers require Tier V (Paracausal Level 36), 32 Motes of Light, 10 XP Levels, and pure cooldowns capped at 80s max.
 */
public final class ActiveAbilities {
    private ActiveAbilities() {}

    public enum Action {
        // --- Section 1: Tactical / Grenade (20 Pure Destiny Entries, 18s-26s Base CD) ---
        SOLAR_GRENADE("Solar Grenade", "solar", "grenade", 10, 3, 20, "A burning sun pulses four times over three seconds, stacking Scorch toward Ignition."),
        THERMITE_GRENADE("Thermite Grenade", "solar", "grenade", 10, 3, 20, "Projects four forward waves of Solar fire inflicting heavy Scorch stacks."),
        HEALING_GRENADE("Healing Grenade", "solar", "grenade", 8, 2, 18, "Throws a restorative Solar grenade granting instant Cure and continuous Restoration to allies."),
        SWARM_GRENADE("Swarm Grenade", "solar", "grenade", 9, 3, 19, "Detonates on impact to release 5 seeking Solar micro-drones that Scorch nearby foes."),
        GUNPOWDER_GAMBLE("Gunpowder Gamble", "solar", "grenade", 14, 4, 24, "Hurls an improvised bundle of Solar explosives that triggers an immediate Solar Ignition blast."),
        PULSE_GRENADE("Pulse Grenade", "arc", "grenade", 9, 3, 20, "An Arc field pulses Jolt chain lightning strikes and spawns Ionic/Void Traces."),
        FLASHBANG("Flashbang Grenade", "arc", "grenade", 6, 2, 18, "An Arc flash inflicts Blind and halts enemy target acquisition within five blocks."),
        LUMINOUS_MOTH_CAGE("Luminous Moth Cage", "arc", "grenade", 13, 3, 21, "[Minor Mothkeeper] Releases twin Lucent Moths: one seeks foes to Jolt & Blind, one seeks allies to grant Void Overshield."),
        VORTEX_GRENADE("Vortex Grenade", "void", "grenade", 12, 3, 22, "A dark Void singularity pulls enemies inward and inflicts Weaken."),
        SCATTER_GRENADE("Scatter Grenade", "void", "grenade", 10, 3, 19, "Splits into 6 Void submunitions covering the impact zone in Volatile blasts."),
        SUPPRESSOR_GRENADE("Suppressor Grenade", "void", "grenade", 8, 3, 20, "Inflicts Suppress and Weaken, silencing enemy special attacks and cutting outgoing damage."),
        DUSKFIELD_GRENADE("Duskfield Grenade", "stasis", "grenade", 10, 3, 22, "An expanding Stasis dome stacks Slow on trapped enemies until they Freeze solid."),
        COLDSNAP_GRENADE("Coldsnap Grenade", "stasis", "grenade", 9, 3, 19, "Seeking Stasis ice snaps across up to three nearby enemies, encasing each in Stasis Freeze."),
        GLACIER_GRENADE("Glacier Grenade", "stasis", "grenade", 11, 3, 21, "Erupts Stasis crystal pillars that flash-freeze nearby hostiles before detonating a Shatter blast."),
        SHACKLE_GRENADE("Shackle Grenade", "strand", "grenade", 10, 3, 22, "Detonates a Strand bola that lifts and Suspends enemies helplessly midair."),
        THREADLING_GRENADE("Threadling Grenade", "strand", "grenade", 12, 4, 22, "Deploys three homing Strand Threadlings that seek foes and inflict Unravel."),
        STRAND_GRAPPLE("Strand Grapple", "strand", "grenade", 12, 3, 22, "Grapple-swing forward with physical momentum, gain Woven Mail, and unleash an Unraveling strike."),
        WHIRLING_MAELSTROM("Whirling Maelstrom", "strand", "grenade", 14, 4, 23, "Spins a seeking Strand Tangle dervish that continuously slices, Severs, and Unravels nearby foes."),
        FREEZING_SINGULARITY("Freezing Singularity", "prismatic", "grenade", 16, 5, 26, "A Prismatic Void well reels and Weakens enemies inward before its Stasis core Freezes and Shatters."),
        HAILFIRE_SPIKE("Hailfire Spike", "prismatic", "grenade", 16, 5, 26, "Encases nearby enemies in Stasis Freeze on impact, then detonates a Solar Ignition aftershock."),

        // --- Section 2: Powered Melee / Aspect Strike (18 Pure Destiny Entries, 14s-18s Base CD) ---
        INCINERATOR_SNAP("Incinerator Snap", "solar", "melee", 7, 2, 14, "Snaps a 5-spark fan of Solar embers stacking Scorch and triggering an immediate Ignition on focus targets."),
        THROWING_HAMMER("Throwing Hammer", "solar", "melee", 10, 3, 15, "Throws a Radiant Solar hammer that Scorches on hit; rebounding catch grants Cure and refreshes melee."),
        CONSECRATION_SLAM("Consecration Slam", "solar", "melee", 14, 4, 18, "Launches a forward wave of Scorching Solar fire, followed by a ground slam that Ignites Scorched foes."),
        CHAIN_LIGHTNING("Chain Lightning", "arc", "melee", 8, 2, 14, "Jolting close-range Arc strike that chains across nearby hostiles and builds Bolt Charge."),
        THUNDERCLAP("Thunderclap", "arc", "melee", 10, 3, 18, "Charged directional Arc concussive blast inflicting Jolt, Bolt Charge, and heavy knockback."),
        BALLISTIC_SLAM("Ballistic Slam", "arc", "melee", 11, 3, 16, "Rockets forward and crashes downward with a Jolting Arc seismic shockwave granting Bolt Charge."),
        LIGHTNING_SURGE("Lightning Surge", "arc", "melee", 14, 4, 17, "Blink-teleports forward as pure Arc lightning, Jolting surrounding foes and granting Amplified."),
        SHIELD_THROW("Shield Throw", "void", "melee", 10, 3, 16, "Ricochets a Void Sentinel shield across up to 3 enemies, granting Void Overshield per hit."),
        POCKET_SINGULARITY("Pocket Singularity", "void", "melee", 8, 2, 15, "Launches a tracking Void bolt that blasts foes backward and inflicts Volatile."),
        SHIVER_STRIKE("Shiver Strike", "stasis", "melee", 9, 3, 16, "Lunges forward, applying Stasis Slow and triggering instant Shatter on Slowed or Frozen foes."),
        PENUMBRAL_BLAST("Penumbral Blast", "stasis", "melee", 10, 3, 17, "Fires a Stasis staff bolt that immediately encases struck enemies in Stasis Freeze."),
        WITHERING_BLADE("Withering Blade", "stasis", "melee", 9, 2, 14, "Ricochets a Stasis shuriken across up to 3 enemies, inflicting heavy Slow and granting Frost Armor."),
        THREADED_SPIKE("Threaded Spike", "strand", "melee", 9, 3, 16, "Ricochets a Strand rope dart across up to 4 targets, inflicting Sever (-35% outgoing damage)."),
        ARCANE_NEEDLE("Arcane Needle", "strand", "melee", 10, 3, 15, "Fires a seeking Strand needle inflicting both Unravel and Sever."),
        FLECHETTE_STORM("Flechette Storm", "strand", "melee", 14, 4, 18, "Vaults upward and hurls a 5-blade storm of Strand projectiles inflicting Unravel and Sever."),
        NECROTIC_WAVE("Necrotic Wave", "strand", "melee", 13, 3, 16, "[Minor Necrotic Grip] Unleashes a Soulfire palm wave inflicting escalating Necrotic toxin that spreads on death."),
        PRISM_CLEAVE("Prism Cleave", "prismatic", "melee", 14, 4, 18, "Slices a frontal cone with Stasis Freeze, then detonates a Solar Ignition fracture."),
        STORM_SNARE("Storm Snare", "prismatic", "melee", 14, 4, 18, "Suspends the primary target in Strand weave and chains Arc Jolt across surrounding foes."),

        // --- Section 3: Class Sustain, Elemental Souls & Exotic Tech (13 Pure Destiny Entries, 15s-30s Base CD) ---
        MARKSMANS_DODGE("Marksman's Dodge", "arc", "class", 9, 3, 24, "Directional evade that instantly reloads your held weapon from reserves."),
        ACROBATS_DODGE("Acrobat's Dodge", "solar", "class", 10, 3, 26, "Acrobatic vault granting 8s of Radiant (+25% weapon damage & shield-piercing rounds) to nearby allies."),
        GAMBLERS_DODGE("Gambler's Dodge", "void", "class", 10, 3, 24, "Evade near hostiles to immediately recharge your Powered Melee ability."),
        THRUSTER("Thruster", "arc", "class", 8, 2, 15, "Low-cooldown lateral Arc burst evade granting Bolt Charge and Jolting nearby pursuers."),
        PHOENIX_DIVE("Phoenix Dive", "solar", "class", 11, 3, 22, "Dive rapidly downward, granting Cure + Restoration to allies and Scorching nearby foes."),
        HEALING_RIFT("Healing Rift", "solar", "class", 12, 4, 28, "Conjures an 8s ground sanctuary granting continuous Restoration and Void Overshield."),
        EMPOWERING_RIFT("Empowering Rift", "arc", "class", 12, 4, 28, "Conjures an 8s ground sanctuary granting +20% outgoing weapon damage."),
        TOWERING_BARRICADE("Towering Barricade", "void", "class", 13, 4, 30, "Projects a tall Void wall intercepting hostile fire for 8s and blinding enemies who cross it."),
        RALLY_BARRICADE("Rally Barricade", "solar", "class", 11, 3, 25, "Waist-high cover granting rapid reload speed, stability, and flinch resistance."),
        BLEAK_WATCHER("Bleak Watcher", "stasis", "class", 15, 4, 30, "Deploys an autonomous Stasis Turret for 12s that fires Slow-stacking salvos until enemies Freeze."),
        VOID_SOUL("Child of the Old Gods", "void", "class", 15, 4, 28, "Deploys a sentient Void Soul field that Weakens enemies and siphons Health and ability energy."),
        HELLION_MORTAR("Hellion", "solar", "class", 15, 4, 28, "Grants Radiant and summons an orbiting Solar Soul for 12s that lobs Scorching mortar shells."),
        HAZARDOUS_VOLLEY("Hazardous Volley", "solar", "class", 14, 4, 26, "[Minor Hazardous Propulsion] Evade backward while firing 4 tracking Exodus micro-rockets."),

        // --- Section 4: Ultimate / Super (10 Pure Destiny Entries, 32 Motes, 10 XP Levels, 72s-80s Max Base CD) ---
        GOLDEN_GUN("Golden Gun", "solar", "super", 32, 10, 75, "Unleashes 3 hitscan Solar precision shots triggering Ignition (Celestial Nighthawk condenses into 1x massive shot)."),
        NOVA_BOMB_CATACLYSM("Nova Bomb: Cataclysm", "void", "super", 32, 10, 78, "Hurls a slow-tracking Void singularity inflicting Weaken & Volatile before splitting into 4 seeking Axion bolts."),
        TWILIGHT_ARSENAL("Twilight Arsenal", "void", "super", 32, 10, 78, "Hurls three massive Void Axes that pull, Weaken (x2), and detonate Volatile blasts on impact."),
        THUNDERCRASH("Thundercrash", "arc", "super", 32, 10, 75, "Launches you in Arc ballistic flight granting Amplified & DR, culminating in a cataclysmic Jolting meteor slam."),
        STORMS_EDGE("Storm's Edge", "arc", "super", 32, 10, 72, "Throws an electrified Arc dagger and blink-strikes to impact in a lethal Jolting vortex."),
        WARD_OF_DAWN("Ward of Dawn", "void", "super", 32, 10, 76, "Conjures an indestructible Void dome granting Void Overshield and Weapons of Light (+25% weapon damage)."),
        WELL_OF_RADIANCE("Well of Radiance", "solar", "super", 32, 10, 80, "Plunges a Solar Dawnblade into the ground, creating a 15s sanctuary of Radiant and Restoration x2."),
        SONG_OF_FLAME("Song of Flame", "solar", "super", 32, 10, 78, "14s Solar Super overdrive: 50% DR, 4.0x ability regeneration, Radiant, and Scorching weapon rounds."),
        SILENCE_AND_SQUALL("Silence and Squall", "stasis", "super", 32, 10, 76, "Hurls twin Stasis Kamas: Kama 1 flash-freezes all foes; Kama 2 summons a roaming Shatter blizzard."),
        NEEDLESTORM("Needlestorm", "strand", "super", 32, 10, 78, "Launches 9 hardened Strand needles inflicting Unravel before evolving into 5 seeking Threadlings.");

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

    public static boolean cast(ServerPlayer owner, String id) {
        if (id == null || !owner.isAlive() || owner.isSpectator()) return false;
        WarframeAbilityId warframeAbility = WarframeAbilityId.byKey(id);
        if (warframeAbility != null) {
            boolean ok = WarframeActiveAbilities.castFromBinder(owner, warframeAbility);
            if (ok) {
                owner.getPersistentData().putLong("aa_slice_until", owner.level().getGameTime() + 160L);
                for (LivingEntity near : owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        new AABB(owner.position(), owner.position()).inflate(12.0),
                        e -> e != owner && e.isAlive())) {
                    ElementalPrimerEngine.tryDetonatePrimedTarget(owner, near, id, "void");
                }
            }
            return ok;
        }
        Action action;
        try {
            action = Action.valueOf(id.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        return AbilityCombat.cast(owner, action);
    }
}
