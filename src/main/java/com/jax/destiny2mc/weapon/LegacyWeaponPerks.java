package com.jax.destiny2mc.weapon;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.DestinyCombatEngine;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LegacyWeaponPerks {
    public static final int[] POOLS = new int[832];
    public static boolean jsonLoaded = false;

    private static final int[][] DEFAULT_ARCHETYPE_POOLS = {
            {104, 101, 103, 106, 203, 202, 205, 206, 303, 302, 305, 301, 402, 404, 401, 406},
            {106, 103, 105, 101, 204, 205, 206, 201, 302, 306, 304, 301, 405, 402, 406, 401},
            {101, 102, 104, 105, 201, 204, 202, 203, 305, 306, 304, 302, 405, 401, 403, 404},
            {102, 105, 106, 103, 204, 201, 203, 202, 305, 303, 306, 301, 406, 403, 402, 401}
    };

    private static final String[] LEGACY_JSON_KEYS = {
            "khvostov_7g_0x", "ammit_ar2", "sweet_business", "monte_carlo", "cerberus_plus_1",
            "ace_of_spades", "sunshot", "thorn", "crimson", "the_last_word",
            "izanagis_burden", "cloudstrike", "whisper_of_the_worm", "darci", "ice_breaker",
            "the_chaperone", "ikelos_sg_v103", "conditional_finality", "tractor_cannon", "lord_of_wolves",
            "blood_feud", "brigands_law", "tarnished_mettle", "no_reprieve",
            "wrongful_ingress", "parole", "total_lockdown", "eternal_retribution",
            "necrochasm", "abyss_defiant", "fang_of_ir_yut", "oversoul_edict", "word_of_crota", "swordbreaker", "song_of_ir_yut",
            "vex_mythoclast", "fatebringer", "vision_of_confluence", "praedyths_revenge", "found_verdict",
            "telesto", "jotunn", "merciless", "riptide", "sleeper_simulant", "taipan_4fr",
            "coldheart", "prometheus_lens", "gjallarhorn", "two_tailed_fox", "witherhoard", "le_monarque"
    };

    static {
        for (int w = 0; w < 52; w++) {
            int[] tpl = DEFAULT_ARCHETYPE_POOLS[w % DEFAULT_ARCHETYPE_POOLS.length];
            System.arraycopy(tpl, 0, POOLS, w * 16, 16);
        }
        ensureJsonLoaded();
    }

    public static void ensureJsonLoaded() {
        if (!jsonLoaded) {
            jsonLoaded = true;
            try (InputStream stream = LegacyWeaponPerks.class.getResourceAsStream("/assets/destiny2mc/perks/perk_pools.json")) {
                if (stream != null) {
                    parseJsonOverrides(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                }
            } catch (java.io.IOException failure) {
                throw new java.io.UncheckedIOException("Unable to read bundled weapon perk pools", failure);
            }
        }
    }

    private static void parseJsonOverrides(String json) {
        for (int i = 0; i < LEGACY_JSON_KEYS.length; i++) {
            extract16Ints(json, "\"" + LEGACY_JSON_KEYS[i] + "\"", i * 16);
        }
    }

    private static void extract16Ints(String src, String key, int baseOffset) {
        int idx = src.indexOf(key);
        if (idx < 0) return;
        int len = src.length();
        int pos = idx + key.length();
        int count = 0;
        int cur = 0;
        for (; pos < len && count < 16; pos++) {
            char ch = src.charAt(pos);
            if (ch >= '0' && ch <= '9') {
                cur = cur * 10 + (ch - '0');
            } else {
                if (cur > 100 && cur <= 499) {
                    POOLS[baseOffset + count] = cur;
                    count++;
                }
                cur = 0;
                if (ch == '}' && count >= 16) break;
            }
        }
    }

    public static String getSlotKey(int s) {
        return switch (s) {
            case 0 -> "d2_pk0";
            case 1 -> "d2_pk1";
            case 2 -> "d2_pk2";
            default -> "d2_pk3";
        };
    }

    public static String getSlotTitle(int s) {
        return switch (s) {
            case 0 -> "BARREL";
            case 1 -> "MAGAZINE";
            case 2 -> "TRAIT 1";
            default -> "TRAIT 2";
        };
    }

    public static int getPoolOption(int weaponIdx, int socket, int option) {
        if (weaponIdx >= 0 && weaponIdx < 52) {
            socket &= 3;
            option &= 3;
            return POOLS[weaponIdx * 16 + socket * 4 + option];
        }
        return 101;
    }

    public static boolean isValidPerkForWeapon(int weaponIdx, int socket, int perkId) {
        return WeaponPerkRegistry.isValidPerkForWeapon(weaponIdx, socket, perkId);
    }

    public static int getActivePerk(ItemStack stack, WeaponSpec spec, int socket) {
        return WeaponPerkRegistry.getActivePerk(stack, spec, socket);
    }

    /** Deduplicated set of all active unlocked perks across sockets `0..5` (enables cross-column Creative Perk Forge builds). */
    private static Set<Integer> uniqueActivePerks(ItemStack st, WeaponSpec w) {
        Set<Integer> out = new LinkedHashSet<>(6);
        for (int s = 0; s < WeaponPerkRegistry.SLOT_COUNT; s++) {
            int p = WeaponPerkRegistry.getActivePerk(st, w, s);
            if (p > 0) out.add(p);
        }
        return out;
    }

    public static void setActivePerk(ItemStack stack, WeaponSpec spec, int socket, int perkId) {
        GunDataHelper.setInt(stack, getSlotKey(socket), perkId);
        int cap = WeaponPerkRegistry.getEffectiveMagSize(stack, spec);
        int mag = GunDataHelper.getInt(stack, "d2_mag", spec.magSize);
        if (mag > cap) {
            GunDataHelper.setInt(stack, "d2_mag", cap);
        }
    }

    public static String getPerkName(int id) {
        return switch (id) {
            // Barrels (101-112)
            case 101 -> "Hammer-Forged Rifling";
            case 102 -> "Polygonal Rifling";
            case 103 -> "Corkscrew Rifling";
            case 104 -> "Arrowhead Brake";
            case 105 -> "Full Bore";
            case 106 -> "Smallbore";
            case 107 -> "Fluted Barrel";
            case 108 -> "Extended Barrel";
            case 109 -> "Chambered Compensator";
            case 110 -> "Rifled Barrel";
            case 111 -> "Barrel Shroud";
            case 112 -> "Linear Compensator";

            // Magazines (201-214)
            case 201 -> "Accurized Rounds";
            case 202 -> "Appended Mag";
            case 203 -> "Tactical Mag";
            case 204 -> "Flared Magwell";
            case 205 -> "High-Caliber Rounds";
            case 206 -> "Ricochet Rounds";
            case 207 -> "Light Mag";
            case 208 -> "Alloy Magazine";
            case 209 -> "Armor-Piercing Rounds";
            case 210 -> "Extended Mag";
            case 211 -> "Seraph Rounds";
            case 212 -> "Assault Mag";
            case 213 -> "Phase Magazine";
            case 214 -> "Drop Mag";

            // Trait 1 (301-320)
            case 301 -> "Outlaw";
            case 302 -> "Rapid Hit";
            case 303 -> "Subsistence";
            case 304 -> "Fourth Time's the Charm";
            case 305 -> "Rewind Rounds";
            case 306 -> "Opening Shot";
            case 307 -> "Perpetual Motion";
            case 308 -> "Reconstruction";
            case 309 -> "Envious Assassin";
            case 310 -> "Heal Clip";
            case 311 -> "Demolitionist";
            case 312 -> "Pugilist";
            case 313 -> "Slice";
            case 314 -> "Rimestealer";
            case 315 -> "Keep Away";
            case 316 -> "Shoot to Loot";
            case 317 -> "Triple Tap";
            case 318 -> "Strategist";
            case 319 -> "Scout's Compass";
            case 320 -> "Transmat Siphon";
            case 321 -> "Discord";
            case 322 -> "Attrition Orbs";
            case 323 -> "Repulsor Brace";
            case 324 -> "Loose Change";
            case 325 -> "Eddy Current";
            case 326 -> "Auto-Loading Holster";

            // Trait 2 (401-430)
            case 401 -> "Kill Clip";
            case 402 -> "Rampage";
            case 403 -> "Vorpal Weapon";
            case 404 -> "Frenzy";
            case 405 -> "Explosive Payload";
            case 406 -> "Elemental Detonator";
            case 407 -> "Incandescent";
            case 408 -> "Voltshot";
            case 409 -> "Jolting Feedback";
            case 410 -> "Destabilizing Rounds";
            case 411 -> "Headstone";
            case 412 -> "Hatchling";
            case 413 -> "Kinetic Tremors";
            case 414 -> "Bait and Switch";
            case 415 -> "Desperado";
            case 416 -> "Onslaught";
            case 417 -> "Firefly";
            case 418 -> "Target Lock";
            case 419 -> "Sword Logic";
            case 420 -> "Wolfpack Micro-Darts";
            case 421 -> "Nanite Swarmlet";
            case 422 -> "Necrotic Flechette";
            case 423 -> "Desperate Measures";
            case 424 -> "Golden Tricorn";
            case 425 -> "Cascade Point";
            case 426 -> "Precision Instrument";
            case 427 -> "Surrounded";
            case 428 -> "Killing Tally";
            case 429 -> "Explosive Light";
            case 430 -> "Controlled Burst";

            // Masterworks (500-507)
            case 500 -> "Factory Finish";
            case 501 -> "Range Masterwork";
            case 502 -> "Stability Masterwork";
            case 503 -> "Reload Masterwork";
            case 504 -> "Accuracy Masterwork";
            case 505 -> "Handling Masterwork";
            case 506 -> "Charge / Rate Masterwork";
            case 507 -> "Impact / Blast Masterwork";

            // Weapon Mods (600-608)
            case 600 -> "Empty Mod Socket";
            case 601 -> "Targeting Adjuster";
            case 602 -> "Backup Mag";
            case 603 -> "Counterbalance Stock";
            case 604 -> "Major Spec";
            case 605 -> "Boss Spec";
            case 606 -> "Minor Spec";
            case 607 -> "Adept Big Ones";
            case 608 -> "Quick Access Sling";
            default -> "Standard Frame";
        };
    }

    public static String getPerkDesc(int id) {
        return switch (id) {
            // Barrels
            case 101 -> "+18% Range, -10% Spread.";
            case 102 -> "-22% Recoil Kick (High Stability).";
            case 103 -> "+10% Range, -12% Recoil, -8% Reload Time.";
            case 104 -> "-45% Horizontal Drift, -12% Recoil.";
            case 105 -> "+28% Max Range, +12% Recoil Kick.";
            case 106 -> "+12% Range, -14% Recoil & Spread.";
            case 107 -> "-16% Spread, -14% Reload Time, -8% Recoil.";
            case 108 -> "+22% Range, -25% Horizontal Drift, +6% Reload Time.";
            case 109 -> "-18% Recoil Kick, -30% Horizontal Drift.";
            case 110 -> "+24% Range, -8% ADS Spread, +10% Reload Time.";
            case 111 -> "-18% Recoil Kick, -15% Reload Time.";
            case 112 -> "+8% Range, -12% Recoil Kick, -30% Horizontal Drift.";

            // Magazines
            case 201 -> "+15% Range, -12% ADS Cone.";
            case 202 -> "+25% Magazine Capacity.";
            case 203 -> "+12% Magazine, -12% Reload Time, -8% Recoil.";
            case 204 -> "-25% Reload Time, -6% Recoil.";
            case 205 -> "+6% Impact Damage & Heavy Target Stagger.";
            case 206 -> "+8% Range, -10% Recoil & Wall-Spark Splash.";
            case 207 -> "+10% Range, -18% Reload Time.";
            case 208 -> "-35% Reload Time when Magazine is Empty.";
            case 209 -> "+1 Target Pierce & +12% Damage vs Armored/Shielded Foes.";
            case 210 -> "+35% Magazine Capacity, +15% Reload Time.";
            case 211 -> "Warmind Rounds: +10% Range, +1 Pierce & Solar Wall-Bounce Splash.";
            case 212 -> "+10% Rate of Fire, -10% Recoil Kick.";
            case 213 -> "Omolon Phase Cell: +14% Impact Damage, -15% Magazine Size.";
            case 214 -> "-32% Reload Time, -8% ADS Spread.";

            // Trait 1
            case 301 -> "Precision kills cut next reload time by 40%.";
            case 302 -> "Precision hits stack x1-x5 faster reload & stability.";
            case 303 -> "Kills partially refill the magazine from reserves.";
            case 304 -> "4 rapid precision hits return 2 rounds to the mag.";
            case 305 -> "Emptying the mag refills rounds based on hits landed.";
            case 306 -> "Opening attack has +20% range, -50% spread & +10% crit.";
            case 307 -> "Moving stacks Perpetual Motion x1-x2 (-20% Spread, Recoil & Reload).";
            case 308 -> "Slowly overflows the magazine up to 1.5x capacity while carried.";
            case 309 -> "Rapid kills stack overflow; reloading overfills mag up to 1.8x capacity.";
            case 310 -> "[Minor Exotic] Reloading after a kill grants Cure (+4 HP) to you & nearby allies.";
            case 311 -> "Kills refund Grenade cooldown; casting a Grenade auto-reloads this weapon.";
            case 312 -> "Kills refund Melee energy; melee casts grant -20% recoil & spread for 5s.";
            case 313 -> "After casting an Ability, hits Sever targets (-30% outgoing damage) for 8s.";
            case 314 -> "Precision hits or kills on chilled/frozen foes grant Frost Armor Resistance.";
            case 315 -> "+18% Range, -20% Reload Time & -20% Spread when no hostiles are within 8m.";
            case 316 -> "Hits vacuum nearby Ammo Bricks, Loot & XP Orbs and refill 25% mag.";
            case 317 -> "3 rapid precision hits return 1 round directly from thin air.";
            case 318 -> "Kills accelerate Class Ability cooldowns and grant -15% recoil for 5s.";
            case 319 -> "[Minor MIDA] Grants Speed I while held & highlights targets on precision hits.";
            case 320 -> "[Minor Bad Juju] Kills refund 25% mag from thin air & grant bonus Super/Weapon XP.";
            case 321 -> "Kills with other weapons grant Discord (7s): kills refund 1 round & -25% ADS spread.";
            case 322 -> "Sustained weapon hits synthesize an Orb of Power (+15% Super & Explosive Light).";
            case 323 -> "Defeating any debuffed target grants Void Overshield (+6 Absorption & 45% DR).";
            case 324 -> "Applying any elemental debuff grants +35% reload speed & -25% ADS spread for 6s.";
            case 325 -> "Sprinting or Amplified charges Eddy Current (-35% reload time & -20% recoil).";
            case 326 -> "Stowing this weapon for 2.5s automatically refills its magazine to full capacity.";

            // Trait 2
            case 401 -> "Reloading after a kill grants +25% damage for 5s.";
            case 402 -> "Kills stack Rampage x1-x3 (up to +33% damage).";
            case 403 -> "+20% bonus damage against Bosses, Vehicles & Captains.";
            case 404 -> "Sustained combat grants +15% damage & -25% reload time.";
            case 405 -> "Projectiles detonate on impact for +15% blast damage.";
            case 406 -> "Kills unleash a matching Elemental shockwave.";
            case 407 -> "Kills spread Solar Scorch & ignite enemies within 4.5 blocks.";
            case 408 -> "[Minor Trinity/Riskrunner] Reloading after a kill loads a chain Arc Jolt round.";
            case 409 -> "Every 6th sustained hit discharges chain Arc Jolt lightning automatically.";
            case 410 -> "[Minor Graviton] Kills apply Volatile to nearby foes, priming Void detonation.";
            case 411 -> "Precision kills shatter foes in a freezing Stasis crystal burst.";
            case 412 -> "Precision kills or 3 rapid kills spawn a seeking Strand Threadling.";
            case 413 -> "6 rapid hits on a target emit 2 seismic shockwaves dealing Kinetic AoE.";
            case 414 -> "Dealing damage after striking with another weapon grants +30% damage (8s).";
            case 415 -> "Reloading after a precision kill boosts Rate of Fire by +25% for 6s.";
            case 416 -> "Kills stack Onslaught x1-x3 (+12% / +22% / +32% Rate of Fire).";
            case 417 -> "[Minor Ace of Spades] Precision kills trigger a Solar blast & +30% reload speed.";
            case 418 -> "[Minor Coldheart] Sustained hits on the same target ramp damage up to +28%.";
            case 419 -> "Kills grant +15% damage (7s), scaling to +26% / +35% on Elites & Bosses.";
            case 420 -> "[Minor Gjallarhorn] Kills or heavy hits release 2 mini tracking Wolfpack darts.";
            case 421 -> "[Minor Outbreak] Precision kills or 5 crits release 2 SIVA seeker mites.";
            case 422 -> "[Minor Thorn/Osteo] Precision & rapid hits inflict Soulfire Toxin & Necrotic stacks.";
            case 423 -> "Weapon kills grant +10% dmg; ability & melee kills stack up to +30% dmg (7s).";
            case 424 -> "Kills grant +15% dmg (8s); casting or scoring an ability surges to +50% dmg.";
            case 425 -> "Kills or rapid precision hits with another weapon grant +35% Rate of Fire on swap.";
            case 426 -> "Sustained hits stack Precision Instrument x1-x6 (+5% to +30% precision damage).";
            case 427 -> "+35% weapon damage & -15% reload time when 3 or more hostiles are within 8m.";
            case 428 -> "Kills stack Killing Tally x1-x3 (+10% / +20% / +30% dmg) until stowed or reloaded.";
            case 429 -> "Orbs of Power store up to x6 charges (+25% damage & elemental impact blast).";
            case 430 -> "Landing 3 rapid hits grants +20% damage, +12% ROF & -15% charge time (4s).";

            // Masterworks & Mods
            case 500, 600 -> "No additional modifier.";
            case 501 -> "Increases effective range by 10%.";
            case 502 -> "Reduces vertical and horizontal recoil by 12%.";
            case 503 -> "Reduces reload time by 12%.";
            case 504 -> "Reduces hip-fire and aimed spread by 12%.";
            case 505 -> "Reduces reload time by 8% and spread by 10%.";
            case 506 -> "Increases Rate of Fire by 8% and reduces Charge/Draw time by 10%.";
            case 507 -> "Increases base impact damage by 5% and blast radius by 15%.";
            case 601 -> "Reduces aimed spread by a further 15%.";
            case 602 -> "Adds 15% magazine capacity, rounded up; minimum +1.";
            case 603 -> "Reduces horizontal recoil by a further 20%.";
            case 604 -> "Deals +8% damage to Elites & Majors (>= 40 HP).";
            case 605 -> "Deals +10% damage to Bosses & Ultras (>= 100 HP).";
            case 606 -> "Deals +10% damage to Rank-and-File Hostiles (< 40 HP).";
            case 607 -> "Deals +9% damage to both Majors & Bosses (>= 40 HP).";
            case 608 -> "Reduces reload time by 10% and hip-fire spread by 12%.";
            default -> "Balanced factory tuning.";
        };
    }

    public static int getEffectiveMagSize(ItemStack st, WeaponSpec w) {
        int cur = w.magSize;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 202 -> cur += Math.max(1, w.magSize * 25 / 100);
                case 203 -> cur += Math.max(1, w.magSize * 12 / 100);
                case 210 -> cur += Math.max(2, w.magSize * 35 / 100);
                case 213 -> cur = Math.max(1, cur - Math.max(1, w.magSize * 15 / 100));
                default -> {}
            }
        }
        return Math.max(1, cur);
    }

    public static float getEffectiveRange(ItemStack st, WeaponSpec w, long now) {
        float r = w.range;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 101 -> r *= 1.18f;
                case 103 -> r *= 1.10f;
                case 105 -> r *= 1.28f;
                case 106 -> r *= 1.12f;
                case 108 -> r *= 1.22f;
                case 110 -> r *= 1.24f;
                case 112 -> r *= 1.08f;
                case 201 -> r *= 1.15f;
                case 206 -> r *= 1.08f;
                case 207, 211 -> r *= 1.10f;
                case 306 -> {
                    if (now >= GunDataHelper.getLong(st, "d2_os_cd")) r *= 1.20f;
                }
                case 315 -> {
                    if (GunDataHelper.getLong(st, "d2_ka_close") <= now) r *= 1.18f;
                }
                default -> {}
            }
        }
        return r;
    }

    public static float getEffectiveSpread(ItemStack st, WeaponSpec w, int ads, long now) {
        float sp = ads != 0 ? w.adsSpread : w.hipSpread;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 101 -> sp *= 0.90f;
                case 106 -> sp *= 0.86f;
                case 107 -> sp *= 0.84f;
                case 110 -> { if (ads != 0) sp *= 0.92f; }
                case 201 -> { if (ads != 0) sp *= 0.88f; }
                case 214 -> { if (ads != 0) sp *= 0.92f; }
                case 306 -> {
                    if (now >= GunDataHelper.getLong(st, "d2_os_cd")) sp *= 0.50f;
                }
                case 307 -> {
                    if (GunDataHelper.getLong(st, "d2_pm_exp") > now) {
                        int stk = Math.clamp(GunDataHelper.getInt(st, "d2_pm_stk", 0), 0, 2);
                        sp *= (1.0f - 0.10f * stk);
                    }
                }
                case 312 -> {
                    if (GunDataHelper.getLong(st, "d2_pug_exp") > now) sp *= 0.80f;
                }
                case 315 -> {
                    if (GunDataHelper.getLong(st, "d2_ka_close") <= now) sp *= 0.80f;
                }
                case 321 -> {
                    if (ads != 0 && GunDataHelper.getLong(st, "d2_disc_exp") > now) sp *= 0.75f;
                }
                case 324 -> {
                    if (ads != 0 && GunDataHelper.getLong(st, "d2_lc_exp") > now) sp *= 0.75f;
                }
                default -> {}
            }
        }
        return sp;
    }

    public static float getRecoilPitchMult(ItemStack st, WeaponSpec w) {
        float m = 1.0f;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 102 -> m *= 0.78f;
                case 103, 104, 112 -> m *= 0.88f;
                case 105 -> m *= 1.12f;
                case 106 -> m *= 0.86f;
                case 107 -> m *= 0.92f;
                case 109, 111 -> m *= 0.82f;
                case 203 -> m *= 0.92f;
                case 204 -> m *= 0.94f;
                case 206, 212 -> m *= 0.90f;
                case 302 -> {
                    int stk = GunDataHelper.getInt(st, "d2_rh_stk", 0);
                    if (stk > 0) m *= (1.0f - stk * 0.04f);
                }
                case 307 -> {
                    int stk = Math.clamp(GunDataHelper.getInt(st, "d2_pm_stk", 0), 0, 2);
                    if (stk > 0) m *= (1.0f - stk * 0.08f);
                }
                case 318 -> {
                    if (GunDataHelper.getInt(st, "d2_strat_rdy", 0) > 0) m *= 0.85f;
                }
                case 325 -> {
                    if (GunDataHelper.getInt(st, "d2_ec_chg", 0) >= 3) m *= 0.80f;
                }
                default -> {}
            }
        }
        return m;
    }

    public static float getRecoilYawMult(ItemStack st, WeaponSpec w) {
        float m = 1.0f;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 102 -> m *= 0.80f;
                case 103, 106 -> m *= 0.88f;
                case 104 -> m *= 0.55f;
                case 107 -> m *= 0.92f;
                case 108 -> m *= 0.75f;
                case 109, 112 -> m *= 0.70f;
                case 111 -> m *= 0.85f;
                default -> {}
            }
        }
        return m;
    }

    public static int getEffectiveReloadTicks(ItemStack st, WeaponSpec w, long now) {
        float rel = w.reloadTicks;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 103 -> rel *= 0.92f;
                case 107 -> rel *= 0.86f;
                case 108 -> rel *= 1.06f;
                case 110 -> rel *= 1.10f;
                case 111 -> rel *= 0.85f;
                case 203 -> rel *= 0.88f;
                case 204 -> rel *= 0.75f;
                case 207 -> rel *= 0.82f;
                case 208 -> {
                    if (st != null && GunDataHelper.getMag(st, w) <= 1) rel *= 0.65f;
                }
                case 210 -> rel *= 1.15f;
                case 214 -> rel *= 0.68f;
                case 302 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_rh_exp") > now) {
                        int stk = GunDataHelper.getInt(st, "d2_rh_stk", 0);
                        if (stk > 0) rel *= (1.0f - stk * 0.07f);
                    }
                }
                case 307 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_pm_exp") > now) {
                        int stk = Math.clamp(GunDataHelper.getInt(st, "d2_pm_stk", 0), 0, 2);
                        rel *= (1.0f - 0.10f * stk);
                    }
                }
                case 315 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_ka_close") <= now) rel *= 0.80f;
                }
                case 324 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_lc_exp") > now) rel *= 0.65f;
                }
                case 325 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_ec_exp") > now) rel *= 0.65f;
                }
                case 427 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_surr_exp") > now) rel *= 0.85f;
                }
                case 404 -> {
                    if (st != null && GunDataHelper.getLong(st, "d2_frz_exp") > now
                            && now - GunDataHelper.getLong(st, "d2_frz_st") >= 120L) {
                        rel *= 0.75f;
                    }
                }
                default -> {}
            }
        }
        if (st != null && GunDataHelper.getLong(st, "d2_outlaw") > now) {
            rel *= 0.60f;
        }
        return Math.max(10, Math.round(rel));
    }

    public static float computeSwappableDamageMult(ItemStack st, WeaponSpec w, LivingEntity target, int crit, long now) {
        float mult = 1.0f;
        for (int p : uniqueActivePerks(st, w)) {
            switch (p) {
                case 205 -> mult *= 1.06f;
                case 209 -> {
                    if (target != null && (target.getArmorValue() > 0 || target.getPersistentData().getFloat("VanguardShieldCurrent") > 0f)) {
                        mult *= 1.12f;
                    }
                }
                case 213 -> mult *= 1.14f;
                case 306 -> {
                    if (now >= GunDataHelper.getLong(st, "d2_os_cd")) {
                        GunDataHelper.setLong(st, "d2_os_cd", now + 70L);
                        if (crit != 0) mult *= 1.10f;
                    }
                }
                case 401 -> {
                    if (GunDataHelper.getLong(st, "d2_kc_exp") > now) mult *= 1.25f;
                }
                case 402 -> {
                    if (GunDataHelper.getLong(st, "d2_rmp_exp") > now) {
                        int stk = GunDataHelper.getInt(st, "d2_rmp_stk", 0);
                        if (stk > 0) mult *= (1.0f + stk * 0.11f);
                    }
                }
                case 403 -> {
                    if (target != null && target.getMaxHealth() >= 50.0f) mult *= 1.20f;
                }
                case 404 -> {
                    if (GunDataHelper.getLong(st, "d2_frz_exp") > now
                            && now - GunDataHelper.getLong(st, "d2_frz_st") >= 120L) {
                        mult *= 1.15f;
                    }
                }
                case 408 -> {
                    if (GunDataHelper.getLong(st, "d2_vs_rdy") > now) mult *= 1.20f;
                }
                case 414 -> {
                    if (GunDataHelper.getLong(st, "d2_bns_exp") > now) mult *= 1.30f;
                }
                case 418 -> {
                    if (target != null && GunDataHelper.getInt(st, "d2_tl_eid", -1) == target.getId()
                            && GunDataHelper.getLong(st, "d2_tl_exp") > now) {
                        int stk = Math.clamp(GunDataHelper.getInt(st, "d2_tl_stk", 0), 0, 8);
                        mult *= (1.0f + stk * 0.035f);
                    }
                }
                case 419 -> {
                    if (GunDataHelper.getLong(st, "d2_sl_exp") > now) {
                        int tier = GunDataHelper.getInt(st, "d2_sl_tier", 1);
                        mult *= (tier >= 3 ? 1.35f : (tier == 2 ? 1.26f : 1.15f));
                    }
                }
                case 423 -> {
                    if (GunDataHelper.getLong(st, "d2_dm_exp") > now) {
                        int stk = Math.clamp(GunDataHelper.getInt(st, "d2_dm_stk", 1), 1, 3);
                        mult *= (1.0f + 0.10f * stk);
                    }
                }
                case 424 -> {
                    if (GunDataHelper.getLong(st, "d2_gt_exp") > now) {
                        int tier = GunDataHelper.getInt(st, "d2_gt_tier", 1);
                        mult *= (tier >= 2 ? 1.50f : 1.15f);
                    }
                }
                case 426 -> {
                    if (crit != 0 && GunDataHelper.getLong(st, "d2_pi_exp") > now) {
                        int stk = Math.clamp(GunDataHelper.getInt(st, "d2_pi_stk", 0), 0, 6);
                        mult *= (1.0f + 0.05f * stk);
                    }
                }
                case 427 -> {
                    if (GunDataHelper.getLong(st, "d2_surr_exp") > now) mult *= 1.35f;
                }
                case 428 -> {
                    int stk = Math.clamp(GunDataHelper.getInt(st, "d2_ktally_stk", 0), 0, 3);
                    if (stk > 0) mult *= (1.0f + 0.10f * stk);
                }
                case 429 -> {
                    if (GunDataHelper.getInt(st, "d2_explight_stk", 0) > 0) mult *= 1.25f;
                }
                case 430 -> {
                    if (GunDataHelper.getLong(st, "d2_cb_exp") > now) mult *= 1.20f;
                }
                default -> {}
            }
        }
        return mult;
    }

    public static void onSwappableReloadComplete(ServerPlayer shooter, ItemStack st, WeaponSpec w, long now) {
        GunDataHelper.setInt(st, "d2_rw_hits", 0);
        GunDataHelper.setInt(st, "d2_ktally_stk", 0);
        Set<Integer> active = uniqueActivePerks(st, w);

        if (active.contains(309)) {
            int banked = GunDataHelper.getInt(st, "d2_env_stk", 0);
            if (banked > 0) {
                GunDataHelper.setInt(st, "d2_env_stk", 0);
                int baseCap = WeaponPerkRegistry.getEffectiveMagSize(st, w);
                int maxCap = Math.max(baseCap + 1, Math.round(baseCap * 1.8f));
                int bonus = Math.max(1, Math.round(baseCap * 0.15f * banked));
                WeaponPerkRegistry.topUpMagazine(shooter, st, w, bonus, maxCap);
            }
        }
        if (active.contains(310) && GunDataHelper.getLong(st, "d2_hc_arm") > now && shooter != null) {
            GunDataHelper.setLong(st, "d2_hc_arm", 0L);
            shooter.heal(4.0f);
            com.jax.destiny2mc.status.ActiveStatusEngine.apply(shooter, shooter, com.jax.destiny2mc.status.StatusType.CURE, 1, 50);
            shooter.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
            if (shooter.level() instanceof ServerLevel sl) {
                Vec3 pt = shooter.position().add(0, 0.75, 0);
                VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.SOLAR, pt, pt, 3.2f);
                for (ServerPlayer ally : sl.players()) {
                    if (ally != shooter && ally.isAlive() && !ally.isSpectator() && ally.distanceToSqr(shooter) <= 36.0) {
                        ally.heal(4.0f);
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
                    }
                }
            }
        }
        if (active.contains(401) && GunDataHelper.getLong(st, "d2_kc_arm_exp") > now) {
            GunDataHelper.setLong(st, "d2_kc_arm_exp", 0L);
            GunDataHelper.setLong(st, "d2_kc_exp", now + 100L);
        }
        if (active.contains(408) && GunDataHelper.getLong(st, "d2_vs_arm") > now) {
            GunDataHelper.setLong(st, "d2_vs_arm", 0L);
            GunDataHelper.setLong(st, "d2_vs_rdy", now + 140L);
        }
        if (active.contains(415) && GunDataHelper.getLong(st, "d2_desp_arm") > now) {
            GunDataHelper.setLong(st, "d2_desp_arm", 0L);
            GunDataHelper.setLong(st, "d2_desp_rk", now + 120L);
        }
    }

    public static void onSwappableReloadComplete(ItemStack st, WeaponSpec w, long now) {
        onSwappableReloadComplete(null, st, w, now);
    }

    public static void onSwappableWallHit(ServerLevel level, ServerPlayer player, ItemStack st, WeaponSpec w, Vec3 hitPos) {
        Set<Integer> active = uniqueActivePerks(st, w);
        if (active.contains(206)) {
            ServerBallisticsEngine.triggerAoE(level, player, hitPos.x, hitPos.y, hitPos.z, 2.0, 3.5f, w.element);
        }
        if (active.contains(211)) {
            ServerBallisticsEngine.triggerAoE(level, player, hitPos.x, hitPos.y, hitPos.z, 2.5, 4.4f, 1);
        }
    }

    public static void onSwappablePostHit(
            ServerLevel level, ServerPlayer player, ItemStack st, WeaponSpec w,
            LivingEntity victim, Vec3 hitPos, int crit, int killed, long now
    ) {
        Set<Integer> active = uniqueActivePerks(st, w);
        int cap = WeaponPerkRegistry.getEffectiveMagSize(st, w);

        int prevSlot = player.getPersistentData().getInt("aa_bns_last_slot");
        long prevTick = player.getPersistentData().getLong("aa_bns_last_tick");
        int curSlot = player.getInventory().selected;
        if (active.contains(414) && prevSlot != curSlot && now - prevTick <= 120L && GunDataHelper.getLong(st, "d2_bns_exp") <= now) {
            GunDataHelper.setLong(st, "d2_bns_exp", now + 160L);
        }
        player.getPersistentData().putInt("aa_bns_last_slot", curSlot);
        player.getPersistentData().putLong("aa_bns_last_tick", now);

        if (killed != 0) {
            player.getPersistentData().putLong("aa_discord_until", now + 140L);
            player.getPersistentData().putInt("aa_discord_slot", curSlot);
            player.getPersistentData().putLong("aa_cp_ready_until", now + 100L);
            player.getPersistentData().putInt("aa_cp_source_slot", curSlot);
        } else if (crit != 0) {
            int cpCrits = (player.getPersistentData().getLong("aa_cp_crit_exp") <= now ? 0 : player.getPersistentData().getInt("aa_cp_crits")) + 1;
            player.getPersistentData().putLong("aa_cp_crit_exp", now + 50L);
            if (cpCrits >= 3) {
                player.getPersistentData().putInt("aa_cp_crits", 0);
                player.getPersistentData().putLong("aa_cp_ready_until", now + 100L);
                player.getPersistentData().putInt("aa_cp_source_slot", curSlot);
            } else {
                player.getPersistentData().putInt("aa_cp_crits", cpCrits);
            }
        }

        if (active.contains(205)) {
            victim.knockback(0.32, player.getX() - victim.getX(), player.getZ() - victim.getZ());
        }

        if (active.contains(404)) {
            if (GunDataHelper.getLong(st, "d2_frz_exp") <= now) {
                GunDataHelper.setLong(st, "d2_frz_st", now);
            }
            GunDataHelper.setLong(st, "d2_frz_exp", now + 120L);
        }

        boolean closeHostile = !level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0),
                e -> e != player && e.isAlive() && CombatRules.canDamage(player, e)).isEmpty();
        if (closeHostile) GunDataHelper.setLong(st, "d2_ka_close", now + 30L);

        for (int p : active) {
            switch (p) {
                case 301 -> {
                    if (crit != 0 && killed != 0) GunDataHelper.setLong(st, "d2_outlaw", now + 100L);
                }
                case 302 -> {
                    if (crit != 0) {
                        int stk = GunDataHelper.getLong(st, "d2_rh_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_rh_stk", 0);
                        GunDataHelper.setInt(st, "d2_rh_stk", Math.min(5, stk + 1));
                        GunDataHelper.setLong(st, "d2_rh_exp", now + 80L);
                    }
                }
                case 303 -> {
                    if (killed != 0) {
                        int ref = Math.max(1, cap * 18 / 100);
                        WeaponPerkRegistry.topUpMagazine(player, st, w, ref, cap);
                    }
                }
                case 304 -> {
                    if (crit != 0) {
                        int c = (GunDataHelper.getLong(st, "d2_fttc_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_fttc", 0)) + 1;
                        GunDataHelper.setLong(st, "d2_fttc_exp", now + 60L);
                        if (c >= 4) {
                            GunDataHelper.setInt(st, "d2_fttc", 0);
                            WeaponPerkRegistry.topUpMagazine(player, st, w, 2, cap);
                        } else {
                            GunDataHelper.setInt(st, "d2_fttc", c);
                        }
                    } else {
                        GunDataHelper.setInt(st, "d2_fttc", 0);
                    }
                }
                case 305 -> {
                    int hits = GunDataHelper.getInt(st, "d2_rw_hits", 0) + 1;
                    if (GunDataHelper.getMag(st, w) <= 0 && hits >= 2) {
                        int ref = Math.clamp(hits * 60 / 100, 1, cap);
                        WeaponPerkRegistry.topUpMagazine(player, st, w, ref, cap);
                        GunDataHelper.setInt(st, "d2_rw_hits", 0);
                    } else {
                        GunDataHelper.setInt(st, "d2_rw_hits", hits);
                    }
                }
                case 309 -> {
                    if (killed != 0) {
                        GunDataHelper.setInt(st, "d2_env_stk", Math.min(6, GunDataHelper.getInt(st, "d2_env_stk", 0) + 1));
                    }
                }
                case 310 -> {
                    if (killed != 0) GunDataHelper.setLong(st, "d2_hc_arm", now + 100L);
                }
                case 311, 312 -> {
                    if (killed != 0) DestinyCombatEngine.siphonAbilityCooldowns(player, 40);
                }
                case 313 -> {
                    if (player.getPersistentData().getLong("aa_slice_until") > now) {
                        ElementalPrimerEngine.applyStatus(player, victim, ElementalPrimerEngine.StatusVerb.SEVER, 120);
                        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), player);
                    }
                }
                case 314 -> {
                    boolean chilled = victim.getTicksFrozen() > 0 || victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    if (chilled && (crit != 0 || killed != 0)) {
                        com.jax.destiny2mc.status.ActiveStatusEngine.apply(player, player, com.jax.destiny2mc.status.StatusType.FROST_ARMOR, 1, 160);
                        player.setAbsorptionAmount(Math.min(10.0f, player.getAbsorptionAmount() + 2.0f));
                    }
                }
                case 316 -> {
                    boolean vacuumed = false;
                    for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(hitPos, hitPos).inflate(4.5))) {
                        item.setPos(player.getX(), player.getY() + 0.5, player.getZ());
                        item.setNoPickUpDelay();
                        vacuumed = true;
                    }
                    for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, new AABB(hitPos, hitPos).inflate(4.5))) {
                        orb.setPos(player.getX(), player.getY() + 0.5, player.getZ());
                        vacuumed = true;
                    }
                    if (vacuumed || killed != 0) {
                        WeaponPerkRegistry.topUpMagazine(player, st, w, Math.max(1, cap / 4), cap);
                    }
                }
                case 317 -> {
                    if (crit != 0) {
                        int c = (GunDataHelper.getLong(st, "d2_tt_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_tt_cnt", 0)) + 1;
                        GunDataHelper.setLong(st, "d2_tt_exp", now + 60L);
                        if (c >= 3) {
                            GunDataHelper.setInt(st, "d2_tt_cnt", 0);
                            WeaponPerkRegistry.topUpMagazine(player, st, w, 1, cap);
                        } else {
                            GunDataHelper.setInt(st, "d2_tt_cnt", c);
                        }
                    } else {
                        GunDataHelper.setInt(st, "d2_tt_cnt", 0);
                    }
                }
                case 318 -> {
                    if (killed != 0) {
                        DestinyCombatEngine.siphonAbilityCooldowns(player, 45);
                        GunDataHelper.setInt(st, "d2_strat_rdy", 1);
                    }
                }
                case 319 -> {
                    if (crit != 0) {
                        victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false, true));
                    }
                }
                case 320 -> {
                    if (killed != 0) {
                        WeaponPerkRegistry.topUpMagazine(player, st, w, Math.max(1, cap / 4), cap);
                        GearProgressionEngine.grantWeaponXp(player, st, 12L);
                        DestinyCombatEngine.siphonAbilityCooldowns(player, 25);
                    }
                }
                case 401 -> {
                    if (killed != 0) GunDataHelper.setLong(st, "d2_kc_arm_exp", now + 90L);
                }
                case 402 -> {
                    if (killed != 0) {
                        int stk = GunDataHelper.getLong(st, "d2_rmp_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_rmp_stk", 0);
                        GunDataHelper.setInt(st, "d2_rmp_stk", Math.min(3, stk + 1));
                        GunDataHelper.setLong(st, "d2_rmp_exp", now + 90L);
                    }
                }
                case 405 -> ServerBallisticsEngine.triggerAoE(level, player, hitPos.x, hitPos.y, hitPos.z, 2.4, w.baseDamage * 0.22f, w.element);
                case 406 -> {
                    if (killed != 0) ServerBallisticsEngine.triggerAoE(level, player, victim.getX(), victim.getY(), victim.getZ(), 4.2, 9.0f, w.element);
                }
                case 407 -> {
                    if (killed != 0) {
                        VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.SOLAR, hitPos, hitPos, 4.2f);
                        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(4.5),
                                e -> e != player && e != victim && e.isAlive() && CombatRules.canDamage(player, e))) {
                            near.igniteForSeconds(4);
                            ElementalPrimerEngine.applyStatus(player, near, ElementalPrimerEngine.StatusVerb.SCORCH, 100);
                            near.hurt(player.damageSources().playerAttack(player), 4.5f);
                        }
                    }
                }
                case 408 -> {
                    if (GunDataHelper.getLong(st, "d2_vs_rdy") > now) {
                        GunDataHelper.setLong(st, "d2_vs_rdy", 0L);
                        ElementalPrimerEngine.applyStatus(player, victim, ElementalPrimerEngine.StatusVerb.JOLT, 120);
                        chainArcJolt(level, player, victim, hitPos, 5.5f, 3);
                    }
                    if (killed != 0) GunDataHelper.setLong(st, "d2_vs_arm", now + 100L);
                }
                case 409 -> {
                    int jf = (GunDataHelper.getLong(st, "d2_jf_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_jf_cnt", 0)) + 1;
                    GunDataHelper.setLong(st, "d2_jf_exp", now + 70L);
                    if (jf >= 6) {
                        GunDataHelper.setInt(st, "d2_jf_cnt", 0);
                        ElementalPrimerEngine.applyStatus(player, victim, ElementalPrimerEngine.StatusVerb.JOLT, 120);
                        chainArcJolt(level, player, victim, hitPos, 5.0f, 2);
                    } else {
                        GunDataHelper.setInt(st, "d2_jf_cnt", jf);
                    }
                }
                case 410 -> {
                    if (killed != 0) {
                        VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.VOID, hitPos, hitPos, 4.4f);
                        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(4.5),
                                e -> e != player && e != victim && e.isAlive() && CombatRules.canDamage(player, e))) {
                            ElementalPrimerEngine.applyStatus(player, near, ElementalPrimerEngine.StatusVerb.VOLATILE, 120);
                            near.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 0), player);
                            near.hurt(player.damageSources().playerAttack(player), 5.0f);
                        }
                    }
                }
                case 411 -> {
                    if (crit != 0 && killed != 0) {
                        VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.STASIS, hitPos, hitPos, 3.4f);
                        ServerBallisticsEngine.triggerAoE(level, player, hitPos.x, hitPos.y, hitPos.z, 3.8, 7.0f, 4);
                        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(3.8),
                                e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                            near.setTicksFrozen(220);
                            ElementalPrimerEngine.applyStatus(player, near, ElementalPrimerEngine.StatusVerb.SLOW_FREEZE, 120);
                        }
                    }
                }
                case 412 -> {
                    int hk = killed != 0 ? (GunDataHelper.getInt(st, "d2_htch_k", 0) + 1) : GunDataHelper.getInt(st, "d2_htch_k", 0);
                    if ((crit != 0 && killed != 0) || hk >= 3) {
                        GunDataHelper.setInt(st, "d2_htch_k", 0);
                        spawnSeekingSubmunition(level, player, hitPos, 5, 6.5f);
                    } else if (killed != 0) {
                        GunDataHelper.setInt(st, "d2_htch_k", hk);
                    }
                }
                case 413 -> {
                    int kt = (GunDataHelper.getLong(st, "d2_kt_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_kt_cnt", 0)) + 1;
                    GunDataHelper.setLong(st, "d2_kt_exp", now + 65L);
                    if (kt >= 6) {
                        GunDataHelper.setInt(st, "d2_kt_cnt", 0);
                        VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.KINETIC, hitPos, hitPos, 4.2f);
                        ServerBallisticsEngine.triggerAoE(level, player, hitPos.x, hitPos.y, hitPos.z, 4.2, 8.5f, 0);
                    } else {
                        GunDataHelper.setInt(st, "d2_kt_cnt", kt);
                    }
                }
                case 415 -> {
                    if (crit != 0 && killed != 0) GunDataHelper.setLong(st, "d2_desp_arm", now + 100L);
                }
                case 416 -> {
                    if (killed != 0) {
                        int os = GunDataHelper.getLong(st, "d2_ons_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_ons_stk", 0);
                        GunDataHelper.setInt(st, "d2_ons_stk", Math.min(3, os + 1));
                        GunDataHelper.setLong(st, "d2_ons_exp", now + 100L);
                    }
                }
                case 417 -> {
                    if (crit != 0 && killed != 0) {
                        ServerBallisticsEngine.triggerAoE(level, player, victim.getX(), victim.getY(), victim.getZ(), 3.8, 8.5f, 1);
                        GunDataHelper.setLong(st, "d2_outlaw", now + 100L);
                    }
                }
                case 418 -> {
                    int prevEid = GunDataHelper.getInt(st, "d2_tl_eid", -1);
                    int stk = (prevEid == victim.getId() && GunDataHelper.getLong(st, "d2_tl_exp") > now)
                            ? Math.min(8, GunDataHelper.getInt(st, "d2_tl_stk", 0) + 1) : 1;
                    GunDataHelper.setInt(st, "d2_tl_eid", victim.getId());
                    GunDataHelper.setInt(st, "d2_tl_stk", stk);
                    GunDataHelper.setLong(st, "d2_tl_exp", now + 45L);
                }
                case 419 -> {
                    if (killed != 0) {
                        int tier = victim.getMaxHealth() >= 100f ? 3 : (victim.getMaxHealth() >= 40f ? 2 : 1);
                        int curTier = GunDataHelper.getLong(st, "d2_sl_exp") > now ? GunDataHelper.getInt(st, "d2_sl_tier", 1) : 0;
                        GunDataHelper.setInt(st, "d2_sl_tier", Math.max(curTier, tier));
                        GunDataHelper.setLong(st, "d2_sl_exp", now + 140L);
                    }
                }
                case 420 -> {
                    int wp = GunDataHelper.getInt(st, "d2_wp_cnt", 0) + 1;
                    if (killed != 0 || (w.usesSpecialAmmo && wp >= 3)) {
                        GunDataHelper.setInt(st, "d2_wp_cnt", 0);
                        spawnSeekingSubmunition(level, player, hitPos, 1, 4.5f);
                        spawnSeekingSubmunition(level, player, hitPos.add(0.25, 0.15, -0.25), 1, 4.5f);
                    } else {
                        GunDataHelper.setInt(st, "d2_wp_cnt", wp);
                    }
                }
                case 421 -> {
                    int ns = crit != 0 ? (GunDataHelper.getInt(st, "d2_ns_cnt", 0) + 1) : 0;
                    if ((crit != 0 && killed != 0) || ns >= 5) {
                        GunDataHelper.setInt(st, "d2_ns_cnt", 0);
                        DestinyCombatEngine.spawnSivaNaniteSwarm(level, player, victim, hitPos, 2);
                    } else {
                        GunDataHelper.setInt(st, "d2_ns_cnt", ns);
                    }
                }
                case 422 -> {
                    int nf = GunDataHelper.getInt(st, "d2_nf_cnt", 0) + 1;
                    if (crit != 0 || nf >= 3) {
                        GunDataHelper.setInt(st, "d2_nf_cnt", 0);
                        victim.addEffect(new MobEffectInstance(MobEffects.POISON, 65, 1), player);
                        ElementalPrimerEngine.applyStatus(player, victim, ElementalPrimerEngine.StatusVerb.NECROTIC, 110);
                    } else {
                        GunDataHelper.setInt(st, "d2_nf_cnt", nf);
                    }
                }
                case 321 -> {
                    if (killed != 0 && GunDataHelper.getLong(st, "d2_disc_exp") > now) {
                        WeaponPerkRegistry.topUpMagazine(player, st, w, 1, cap);
                    }
                }
                case 322 -> {
                    int thresh = w.usesSpecialAmmo ? 4 : 8;
                    int hits = (GunDataHelper.getLong(st, "d2_ao_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_ao_cnt", 0)) + 1;
                    GunDataHelper.setLong(st, "d2_ao_exp", now + 80L);
                    if (hits >= thresh) {
                        GunDataHelper.setInt(st, "d2_ao_cnt", 0);
                        com.jax.destiny2mc.subclass.SubclassCombatEngine.addSuperEnergy(player, 150);
                        VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.RESONANCE, hitPos, hitPos, 1.8f);
                        for (int s = 0; s < 9; s++) {
                            ItemStack hs = player.getInventory().getItem(s);
                            if (hs.getItem() instanceof com.jax.destiny2mc.item.DestinyGunItem dg2
                                    && WeaponPerkRegistry.hasActivePerkAnywhere(hs, dg2.spec, 429)) {
                                GunDataHelper.setInt(hs, "d2_explight_stk", Math.min(6, GunDataHelper.getInt(hs, "d2_explight_stk", 0) + 1));
                            }
                        }
                    } else {
                        GunDataHelper.setInt(st, "d2_ao_cnt", hits);
                    }
                }
                case 323 -> {
                    if (killed != 0 && (!victim.getPersistentData().getCompound("aa_primer_verbs").isEmpty()
                            || victim.hasEffect(MobEffects.WEAKNESS) || victim.getTicksFrozen() > 0 || victim.isOnFire())) {
                        com.jax.destiny2mc.status.ActiveStatusEngine.apply(player, player, com.jax.destiny2mc.status.StatusType.VOID_OVERSHIELD, 1, 160);
                        VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.VOID, player.position().add(0, 0.9, 0), player.position().add(0, 0.9, 0), 2.2f);
                    }
                }
                case 423 -> {
                    if (killed != 0) {
                        int cur = GunDataHelper.getLong(st, "d2_dm_exp") > now ? GunDataHelper.getInt(st, "d2_dm_stk", 0) : 0;
                        boolean recentAbility = player.getPersistentData().getLong("aa_slice_until") > now;
                        GunDataHelper.setInt(st, "d2_dm_stk", Math.min(3, Math.max(cur, recentAbility ? 3 : 1)));
                        GunDataHelper.setLong(st, "d2_dm_exp", now + 140L);
                    }
                }
                case 424 -> {
                    if (killed != 0) {
                        boolean recentAbility = player.getPersistentData().getLong("aa_slice_until") > now;
                        int nextTier = (GunDataHelper.getLong(st, "d2_gt_exp") > now && recentAbility) ? 2 : 1;
                        GunDataHelper.setInt(st, "d2_gt_tier", nextTier);
                        GunDataHelper.setLong(st, "d2_gt_exp", now + (nextTier == 2 ? 200L : 160L));
                    }
                }
                case 426 -> {
                    int stk = (GunDataHelper.getLong(st, "d2_pi_exp") <= now ? 0 : GunDataHelper.getInt(st, "d2_pi_stk", 0)) + 1;
                    GunDataHelper.setInt(st, "d2_pi_stk", Math.min(6, stk));
                    GunDataHelper.setLong(st, "d2_pi_exp", now + 70L);
                }
                case 428 -> {
                    if (killed != 0) {
                        GunDataHelper.setInt(st, "d2_ktally_stk", Math.min(3, GunDataHelper.getInt(st, "d2_ktally_stk", 0) + 1));
                    }
                }
                case 429 -> {
                    int el = GunDataHelper.getInt(st, "d2_explight_stk", 0);
                    if (el > 0) {
                        GunDataHelper.setInt(st, "d2_explight_stk", el - 1);
                        VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.RESONANCE, hitPos, hitPos, 2.8f);
                        ServerBallisticsEngine.triggerAoE(level, player, hitPos.x, hitPos.y, hitPos.z, 3.2, w.baseDamage * 0.35f, w.element);
                    }
                }
                case 430 -> {
                    int cb = (GunDataHelper.getLong(st, "d2_cb_win") <= now ? 0 : GunDataHelper.getInt(st, "d2_cb_cnt", 0)) + 1;
                    GunDataHelper.setLong(st, "d2_cb_win", now + 35L);
                    if (cb >= 3) {
                        GunDataHelper.setInt(st, "d2_cb_cnt", 0);
                        GunDataHelper.setLong(st, "d2_cb_exp", now + 80L);
                    } else {
                        GunDataHelper.setInt(st, "d2_cb_cnt", cb);
                    }
                }
                default -> {}
            }
        }
    }

    private static void chainArcJolt(ServerLevel level, ServerPlayer player, LivingEntity origin, Vec3 pos, float dmg, int count) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.0),
                        e -> e != player && e != origin && e.isAlive() && CombatRules.canDamage(player, e))
                .stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(pos)))
                .limit(count)
                .toList();
        Vec3 from = pos;
        for (LivingEntity next : targets) {
            Vec3 to = next.getBoundingBox().getCenter();
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, from, to, 1.0f);
            next.invulnerableTime = 0;
            next.hurt(player.damageSources().playerAttack(player), dmg);
            ElementalPrimerEngine.applyStatus(player, next, ElementalPrimerEngine.StatusVerb.JOLT, 100);
            from = to;
        }
    }

    private static void spawnSeekingSubmunition(ServerLevel level, ServerPlayer player, Vec3 pos, int elem, float dmg) {
        Vec3 start = pos.add(0, 0.35, 0);
        LivingEntity nearest = level.getEntitiesOfClass(LivingEntity.class, new AABB(start, start).inflate(8.0),
                        e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))
                .stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(start)))
                .orElse(null);
        Vec3 dir = nearest != null
                ? nearest.getBoundingBox().getCenter().subtract(start).normalize()
                : new Vec3(player.getRandom().nextDouble() - 0.5, 0.45, player.getRandom().nextDouble() - 0.5).normalize();
        FrontierProjectile dart = FrontierProjectile.launch(level, player, start, dir, 0.72f, dmg, elem, 8, 1.2f);
        if (nearest != null) dart.target(nearest);
    }

    public static void appendPerkTooltips(ItemStack st, WeaponSpec w, List<Component> out) {
        WeaponPerkRegistry.appendPerkTooltips(st, w, out);
    }

    public static void serverTrySocketPerk(ServerPlayer player, int invSlot, int socket, int perkId) {
        WeaponPerkRegistry.serverTrySocketPerk(player, invSlot, socket, perkId);
    }
}
