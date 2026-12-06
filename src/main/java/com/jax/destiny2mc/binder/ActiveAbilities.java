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
 * Authoritative 8.0 Four-Slot Prismatic x Helminth Energy Binder Active Pool (71 Active Powers).
 * Preserves all existing ability IDs for save compatibility and expands with iconic Witch Queen,
 * Lightfall, The Final Shape, Elemental Souls, and Minor Exotic ability concepts.
 */
public final class ActiveAbilities {
    private ActiveAbilities() {}

    public enum Action {
        // --- Slot 1: Tactical / Grenade (22 Entries, 18s-26s Base CD) ---
        SOLAR_GRENADE("Solar Grenade", "solar", "grenade", 10, 3, 20, "A burning sun pulses four times over three seconds."),
        THERMITE_GRENADE("Thermite Grenade", "solar", "grenade", 10, 3, 20, "Projects a forward line of Solar fire waves inflicting heavy Scorch."),
        HEALING_GRENADE("Healing Grenade", "solar", "grenade", 8, 2, 18, "Throw a restorative Solar Cure + Restoration burst for nearby allies."),
        SWARM_GRENADE("Swarm Grenade", "solar", "grenade", 9, 3, 19, "Detonates on impact to release seeking Solar micro-drones that Scorch nearby foes."),
        GUNPOWDER_GAMBLE("Gunpowder Gamble", "solar", "grenade", 14, 4, 24, "Hurls an improvised bundle of Solar explosives that triggers a massive Ignition blast."),
        PULSE_GRENADE("Pulse Grenade", "arc", "grenade", 9, 3, 20, "An Arc field pulses Jolt lightning strikes and spawns Ionic/Void Traces."),
        FLASHBANG("Flashbang Grenade", "arc", "grenade", 6, 2, 18, "An Arc flash blinds and disorients enemies within five blocks."),
        LUMINOUS_MOTH_CAGE("Luminous Moth Cage", "arc", "grenade", 13, 3, 21, "[Minor Mothkeeper] Releases twin Lucent Moths: one Jolts & blinds foes, one shields allies."),
        VORTEX_GRENADE("Vortex Grenade", "void", "grenade", 12, 3, 22, "A dark Void well pulls enemies inward and inflicts Weaken."),
        SCATTER_GRENADE("Scatter Grenade", "void", "grenade", 10, 3, 19, "Splits into multiple Void submunitions covering the impact zone in Volatile blasts."),
        SUPPRESSOR_GRENADE("Suppressor Grenade", "void", "grenade", 8, 3, 20, "Silences enemy abilities and leaves targets Weakened."),
        DUSKFIELD_GRENADE("Duskfield Grenade", "stasis", "grenade", 10, 3, 22, "An expanding Stasis dome slows and freezes trapped enemies."),
        COLDSNAP_GRENADE("Coldsnap Grenade", "stasis", "grenade", 9, 3, 19, "Seeking Stasis ice snaps from one nearby enemy to the next, freezing up to three."),
        GLACIER_GRENADE("Glacier Grenade", "stasis", "grenade", 11, 3, 21, "Erupts Stasis crystal pillars that flash-freeze nearby hostiles before shattering."),
        SHACKLE_GRENADE("Shackle Grenade", "strand", "grenade", 10, 3, 22, "Suspends enemies helplessly in Strand weave on impact."),
        THREADLING_GRENADE("Threadling Grenade", "strand", "grenade", 12, 4, 22, "Deploys three homing Strand Threadlings that unravel targets."),
        STRAND_GRAPPLE("Strand Grapple", "strand", "grenade", 12, 3, 22, "Grapple-swing forward with physical momentum and unleash an Unraveling aerial strike."),
        WHIRLING_MAELSTROM("Whirling Maelstrom", "strand", "grenade", 14, 4, 23, "Spins a seeking Strand Tangle dervish that continuously slices and Unravels nearby foes."),
        LARVA("Larva", "strand", "grenade", 12, 3, 22, "Helminth tendril pod yanks enemies within 10 blocks into a tight cluster."),
        ENSNARE("Ensnare", "void", "grenade", 12, 3, 24, "Helminth living metal snare binds a target and reels surrounding enemies inward."),
        FREEZING_SINGULARITY("Freezing Singularity", "prismatic", "grenade", 16, 5, 26, "A Prismatic Void well reels enemies inward before its Stasis core shatters."),
        HAILFIRE_SPIKE("Hailfire Spike", "prismatic", "grenade", 16, 5, 26, "Freezes nearby enemies on impact, then ignites a Solar aftershock."),

        // --- Slot 2: Powered Melee / Aspect Strike (21 Entries, 14s-20s Base CD) ---
        INCINERATOR_SNAP("Incinerator Snap", "solar", "melee", 7, 2, 14, "Snap a 5-spark fan of Solar embers triggering instant Ignition."),
        THROWING_HAMMER("Throwing Hammer", "solar", "melee", 10, 3, 15, "Throw a Radiant Solar hammer; catching its rebound heals and restores charge."),
        CONSECRATION_SLAM("Consecration Slam", "solar", "melee", 14, 4, 18, "Launches a wave of Scorching Solar fire forward, followed by an Igniting ground slam."),
        CHAIN_LIGHTNING("Chain Lightning", "arc", "melee", 8, 2, 14, "Jolting close-range Arc strike that chains across nearby hostiles."),
        THUNDERCLAP("Thunderclap", "arc", "melee", 10, 3, 18, "Charged directional Arc concussive blast with heavy stagger."),
        BALLISTIC_SLAM("Ballistic Slam", "arc", "melee", 11, 3, 16, "Rocket forward and crash downward with a high-voltage Arc seismic shockwave."),
        LIGHTNING_SURGE("Lightning Surge", "arc", "melee", 14, 4, 17, "Blink-teleport forward as pure Arc lightning, Jolting all surrounding foes on arrival."),
        SHIELD_THROW("Shield Throw", "void", "melee", 10, 3, 16, "Ricocheting Void shield granting Void Overshield per hit."),
        POCKET_SINGULARITY("Pocket Singularity", "void", "melee", 8, 2, 15, "Volatile Void bolt that launches and destabilizes targets."),
        SHIVER_STRIKE("Shiver Strike", "stasis", "melee", 9, 3, 16, "Lunges forward and shatters Slowed/Frozen foes along your path."),
        PENUMBRAL_BLAST("Penumbral Blast", "stasis", "melee", 10, 3, 17, "Fires a Stasis staff bolt that flash-freezes targets."),
        WITHERING_BLADE("Withering Blade", "stasis", "melee", 9, 2, 14, "Ricocheting Stasis shuriken that bounces between up to three enemies to Slow and Chill."),
        THREADED_SPIKE("Threaded Spike", "strand", "melee", 9, 3, 16, "Ricocheting Strand dart that Severs up to four targets."),
        ARCANE_NEEDLE("Arcane Needle", "strand", "melee", 10, 3, 15, "Seeking Strand needle inflicting Unravel and -30% outgoing damage Sever."),
        FLECHETTE_STORM("Flechette Storm", "strand", "melee", 14, 4, 18, "Vault upward and hurl a fan of Unraveling Strand storm blades."),
        NECROTIC_WAVE("Necrotic Wave", "strand", "melee", 13, 3, 16, "[Minor Necrotic Grip] Palm blast of Soulfire Toxin that spreads Poison & Necrotic stacks."),
        SLASH_DASH("Slash Dash", "kinetic", "melee", 10, 3, 16, "Invulnerable 4-target Tenno dash building melee combo with guaranteed Slash bleed."),
        TEMPEST_BARRAGE("Tempest Barrage", "arc", "melee", 12, 3, 20, "Corrosive artillery salvo stripping 50% boss armor and defense."),
        VIRAL_PLUME("Viral Plume", "strand", "melee", 12, 3, 18, "Launches a Viral spore wave stripping 50% armor and amplifying ability damage 2.0x."),
        PRISM_CLEAVE("Prism Cleave", "prismatic", "melee", 14, 4, 18, "Slices a cone with Stasis frost, then detonates a Solar fracture."),
        STORM_SNARE("Storm Snare", "prismatic", "melee", 14, 4, 18, "Tethers the primary foe with Strand and chains Arc Jolt."),

        // --- Slot 3: Class Sustain, Elemental Souls & Exotic Tech (16 Entries, 15s-32s Base CD) ---
        MARKSMANS_DODGE("Marksman's Dodge", "arc", "class", 9, 3, 24, "Directional evade that instantly reloads your held weapon from reserves."),
        ACROBATS_DODGE("Acrobat's Dodge", "solar", "class", 10, 3, 26, "Acrobatic vault granting 8s of Radiant shield-piercing weapon empowerment."),
        GAMBLERS_DODGE("Gambler's Dodge", "void", "class", 10, 3, 24, "Evade near hostiles to immediately recharge your Slot 2 Powered Melee."),
        THRUSTER("Thruster", "arc", "class", 8, 2, 15, "Low-cooldown first-person lateral Arc burst evade with brief shock wake."),
        PHOENIX_DIVE("Phoenix Dive", "solar", "class", 11, 3, 22, "Dive rapidly downward, granting Cure healing to allies and Scorching nearby foes."),
        HEALING_RIFT("Healing Rift", "solar", "class", 12, 4, 28, "Conjures an 8s ground sanctuary granting continuous healing and Overshield."),
        EMPOWERING_RIFT("Empowering Rift", "arc", "class", 12, 4, 28, "Conjures an 8s ground zone granting +20% weapon damage."),
        TOWERING_BARRICADE("Towering Barricade", "void", "class", 13, 4, 30, "Projects a tall Void wall intercepting enemy fire for 8s."),
        RALLY_BARRICADE("Rally Barricade", "solar", "class", 11, 3, 25, "Waist-high cover granting +80 Reload, Stability, and flinch resist."),
        BLEAK_WATCHER("Bleak Watcher", "stasis", "class", 15, 4, 30, "Deploys an autonomous Stasis Turret for 12s that fires chilling salvos at hostiles."),
        VOID_SOUL("Child of the Old Gods", "void", "class", 15, 4, 28, "Deploys a sentient Void Soul field that Weakens enemies and siphons Health & energy."),
        HELLION_MORTAR("Hellion", "solar", "class", 15, 4, 28, "Summons an orbiting Solar Soul for 12s that lobs Scorching mortar shells at foes."),
        HAZARDOUS_VOLLEY("Hazardous Volley", "solar", "class", 14, 4, 26, "[Minor Hazardous Propulsion] Evade while firing 4 tracking Exodus micro-rockets."),
        ROAR("Roar", "solar", "class", 14, 4, 32, "20s Helminth battle cry granting universal faction & double-dipping DoT damage."),
        GLOOM("Gloom", "void", "class", 14, 4, 4, "Toggleable radial aura slowing nearby hostiles up to 75% and granting 5% weapon lifesteal."),
        PILLAGE("Pillage", "arc", "class", 14, 4, 28, "Expanding magnetic pulse stripping enemy shields/armor directly into player Overshields."),

        // --- Slot 4: Ultimate / Super (13 Entries, 180s Base CD) ---
        GOLDEN_GUN("Golden Gun", "solar", "super", 20, 5, 180, "Hitscan Solar precision Super; Celestial Nighthawk condenses into 1x 6x precision shot."),
        NOVA_BOMB_CATACLYSM("Nova Bomb: Cataclysm", "void", "super", 20, 5, 180, "Slow-tracking Void singularity imploding into seeking Axion seekers."),
        TWILIGHT_ARSENAL("Twilight Arsenal", "void", "super", 20, 5, 180, "Hurls three massive Void Axes that pull, Weaken, and detonate enemies on impact."),
        THUNDERCRASH("Thundercrash", "arc", "super", 20, 5, 180, "First-person Arc ballistic missile flight culminating in a cataclysmic meteor slam."),
        STORMS_EDGE("Storm's Edge", "arc", "super", 20, 5, 180, "Throws an electrified Arc dagger and blink-strikes to impact in a lethal vortex."),
        WARD_OF_DAWN("Ward of Dawn", "void", "super", 20, 5, 180, "Indestructible Void dome granting Armor & Weapons of Light; pairs with Helm of Saint-14."),
        WELL_OF_RADIANCE("Well of Radiance", "solar", "super", 20, 5, 180, "Plunges a Solar Dawnblade into the ground, creating a Radiant sanctuary zone."),
        SONG_OF_FLAME("Song of Flame", "solar", "super", 20, 5, 180, "14s Solar overdrive: 4.0x ability regeneration, DR, and Scorching weapon rounds."),
        SILENCE_AND_SQUALL("Silence and Squall", "stasis", "super", 20, 5, 180, "Hurls twin Stasis Kamas: flash-freezes foes immediately and summons a roaming blizzard."),
        NEEDLESTORM("Needlestorm", "strand", "super", 20, 5, 180, "Launches a barrage of hardened Strand needles that detonate into 5 seeking Threadlings."),
        EXALTED_BLADE("Exalted Blade", "kinetic", "super", 20, 5, 180, "Launches pure radiant energy blade waves scaling with unlocked Warframe Melee Mods."),
        PEACEMAKER("Peacemaker", "solar", "super", 20, 5, 180, "Unleashes an auto-targeted high-noon Regulator barrage scaling with Warframe Pistol Mods."),
        MOLECULAR_PRIME("Molecular Prime", "void", "super", 20, 5, 180, "Expanding antimatter wave slowing foes, applying 2.0x damage vulnerability, and detonating on death.");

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
