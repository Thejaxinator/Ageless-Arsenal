package com.jax.destiny2mc.marathon;

import com.jax.destiny2mc.ageless.WeaponVisuals;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Authoritative Marathon (Tau Ceti IV Runner Arsenal) weapon subset & Chip Perk engine for Ageless Arsenal 8.0.
 * Zero net.minecraft.client.* references — 100% dedicated-server safe.
 */
public final class MarathonWeapons {
    public static final List<String> ORDERED_IDS = List.of(
            // 4 Rare Basic Workhorses
            "ce_tactical_sidearm",
            "overrun_ar",
            "copperhead_rf",
            "misriah_2442",
            // 11 Legendary Runner Specialists
            "m77_assault_rifle",
            "impact_har",
            "bully_smg",
            "magnum_mc",
            "wstr_combat_shotgun",
            "repeater_hpr",
            "longshot",
            "conquest_lmg",
            "stryder_m1t",
            "v00_zeus_rg",
            "v85_circuit_breaker",
            // 1 Exotic Tau Ceti Beam Flagship
            "biotoxic_disinjector"
    );

    public static final Set<String> ID_SET = Set.copyOf(ORDERED_IDS);

    public static final Set<String> HOLD_R_IDS = Set.of(
            "overrun_ar",
            "copperhead_rf",
            "misriah_2442",
            "m77_assault_rifle",
            "wstr_combat_shotgun",
            "biotoxic_disinjector"
    );

    private static final String[] MARATHON_SOCKET_TITLES = {
            "BARREL MOD", "MAGAZINE MOD", "CHIP SLOT 1", "CHIP SLOT 2", "OPTIC / GEN", "CORE MOD"
    };

    private MarathonWeapons() {}

    public static boolean isMarathon(String id) {
        return id != null && ID_SET.contains(id);
    }

    public static boolean isMarathon(WeaponSpec spec) {
        return spec != null && ID_SET.contains(spec.id);
    }

    public static boolean isMarathon(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && stack.getItem() instanceof DestinyGunItem dg
                && isMarathon(dg.spec);
    }

    public static String socketTitle(WeaponSpec spec, int slot) {
        if (isMarathon(spec) && slot >= 0 && slot < MARATHON_SOCKET_TITLES.length) {
            return MARATHON_SOCKET_TITLES[slot];
        }
        return WeaponPerkRegistry.getSlotTitle(slot);
    }

    public static String[] socketTitlesFor(WeaponSpec spec) {
        if (isMarathon(spec)) {
            return MARATHON_SOCKET_TITLES.clone();
        }
        return new String[]{"BARREL", "MAGAZINE", "TRAIT 1", "TRAIT 2", "MASTERWORK", "MOD"};
    }

    public static boolean isValidMarathonSocketRoll(int socket, int perkId) {
        return switch (socket) {
            case 0 -> perkId >= 701 && perkId <= 706;
            case 1 -> perkId >= 711 && perkId <= 716;
            case 2 -> perkId >= 801 && perkId <= 810;
            case 3 -> perkId >= 901 && perkId <= 912;
            default -> false;
        };
    }

    public static boolean isMarathonPerkId(int perkId) {
        return (perkId >= 701 && perkId <= 706)
                || (perkId >= 711 && perkId <= 716)
                || (perkId >= 801 && perkId <= 810)
                || (perkId >= 901 && perkId <= 912);
    }

    public static String perkName(WeaponSpec spec, int p) {
        if (isMarathon(spec)) {
            switch (p) {
                case 500 -> { return "Factory Optic"; }
                case 501 -> { return "Rangefinder Optic"; }
                case 502 -> { return "Stabilizer Gyro"; }
                case 503 -> { return "Quick-Cycle Actuator"; }
                case 504 -> { return "Neuro-Optic Lens"; }
                case 600 -> { return "Empty Core Slot"; }
                case 601 -> { return "Accu-Sight Core"; }
                case 602 -> { return "Interval Cap Core"; }
                case 603 -> { return "Counter-Mass Stock"; }
                case 604 -> { return "Exterminator Core"; }
                default -> {}
            }
        }
        return perkName(p);
    }

    public static String perkName(int p) {
        return switch (p) {
            // Slot 0: Marathon Barrel Mods (701..706)
            case 701 -> "Pinpoint Barrel";
            case 702 -> "Steady Barrel";
            case 703 -> "Accu-Point Dampener";
            case 704 -> "Weighted Barrel";
            case 705 -> "Farshot Barrel";
            case 706 -> "Tru-Shot Barrel";
            // Slot 1: Marathon Magazine & Chamber Mods (711..716)
            case 711 -> "Hollow-Case Rounds";
            case 712 -> "Hi-Cap Chamber";
            case 713 -> "Stabilizing Mag";
            case 714 -> "Feather Mag";
            case 715 -> "Reloader Mag";
            case 716 -> "Overclocked Heatsink";
            // Slot 2: Marathon Universal Chips — Handling, Reload & Stance (801..810)
            case 801 -> "Chip: Trigger Discipline";
            case 802 -> "Chip: Afterburner";
            case 803 -> "Chip: Background Process";
            case 804 -> "Chip: Circuit Tracers";
            case 805 -> "Chip: Bits Per Second";
            case 806 -> "Chip: Stack Overflow";
            case 807 -> "Chip: Slip Protocol";
            case 808 -> "Chip: Ghillie Suit";
            case 809 -> "Chip: Five Finger Discount";
            case 810 -> "Chip: Rorschach Test";
            // Slot 3: Marathon Universal Chips — Combat, Sustain & Payload (901..912)
            case 901 -> "Chip: Swarm Directive";
            case 902 -> "Chip: Blue Blood";
            case 903 -> "Chip: Torch Bug";
            case 904 -> "Chip: Brain Freeze";
            case 905 -> "Chip: Battle Runner";
            case 906 -> "Chip: See Ya";
            case 907 -> "Chip: Sucker Punch";
            case 908 -> "Chip: Ego Challenge";
            case 909 -> "Chip: Keyboard Warrior";
            case 910 -> "Chip: Bounty Hunter";
            case 911 -> "Chip: Common Enemy";
            case 912 -> "Chip: Pocket Change";
            default -> null;
        };
    }

    public static String perkDesc(int p) {
        return switch (p) {
            case 701 -> "+18% Range, -14% ADS Spread (Tau Ceti precision rifling).";
            case 702 -> "-22% Vertical and Horizontal Recoil Kick.";
            case 703 -> "+10% Range, -12% Recoil, -10% Reload Time.";
            case 704 -> "-45% Horizontal Drift, -14% Recoil Kick.";
            case 705 -> "+28% Max Effective Range, +10% Recoil Kick.";
            case 706 -> "+14% Range, -15% Hip-Fire and ADS Spread.";
            case 711 -> "+15% Range, +6% Impact Damage & Target Stagger.";
            case 712 -> "+25% Magazine / Volt Cell Capacity (min +1).";
            case 713 -> "+12% Capacity, -12% Reload Time, -10% Recoil.";
            case 714 -> "-25% Reload Time, -8% Spread.";
            case 715 -> "+15% Capacity, -18% Reload Time.";
            case 716 -> "+10% Range, -15% Recoil, and vents bore fouling faster.";
            case 801 -> "First 4 shots of a trigger pull or fresh mag gain -55% spread, +20% range & +10% precision dmg.";
            case 802 -> "Sliding auto-loads 25% of the magazine from reserves and grants 4s of -30% spread & recoil.";
            case 803 -> "Stowing this weapon automatically reloads its magazine after 2.5 seconds.";
            case 804 -> "Eliminations immediately refill 35% of the active magazine.";
            case 805 -> "Rapid precision hits stack up to 5x (-7% reload time & -5% recoil per stack).";
            case 806 -> "Reloading when the magazine is completely empty overflows capacity to 135%.";
            case 807 -> "While moving or strafing, weapon spread and recoil decrease by 30% (lingers 1s).";
            case 808 -> "Crouching for 0.75s grants +22% effective range and -40% spread & recoil.";
            case 809 -> "Melee hits or melee eliminations immediately reload 50% of this weapon's magazine.";
            case 810 -> "Reloading while surrounded by 2+ hostiles within 8 blocks overflows mag to 130% & grants Resistance.";
            case 901 -> "Precision eliminations spawn 3 homing flechette seekers that heal you (+2.0 HP) on hit.";
            case 902 -> "Eliminating a hostile restores 4.0 HP (2 Hearts) and triggers Regeneration.";
            case 903 -> "Eliminating a hostile causes them to detonate in a 3.5-block thermal explosion.";
            case 904 -> "Precision eliminations unleash a 3.8-block Frost blast that chills and freezes nearby foes.";
            case 905 -> "Eliminations grant Cardio Kick (Speed II sprint boost) for 6 seconds.";
            case 906 -> "Reloading when the magazine is empty cloaks you with Invisibility for 4 seconds.";
            case 907 -> "Dealing weapon damage empowers your next melee attack within 5s for +50% bonus damage.";
            case 908 -> "Grants up to +28% damage, +15% range, and faster reload during the bottom half of the magazine.";
            case 909 -> "Eliminations grant stacks (up to 3x) of +10% damage and +12% range for 6 seconds.";
            case 910 -> "Eliminating hostiles awards +35 Glimmer (UESC Bounty Contract payout).";
            case 911 -> "Damaging a target marks them for 4s to take +18% increased damage from all sources.";
            case 912 -> "Reloading within 3s of a kill drops a Special Ammo / supply pickup and vents 15% bore fouling.";
            default -> null;
        };
    }

    // -------------------------------------------------------------------------
    // Stat Modifiers (Called via LegacyWeaponPerks / WeaponPerkRegistry)
    // -------------------------------------------------------------------------
    public static int modifyMagSize(ItemStack stack, WeaponSpec spec, int baseMag, int magPerk) {
        int out = baseMag;
        if (magPerk == 712) {
            out += Math.max(1, (baseMag * 25) / 100);
        } else if (magPerk == 713) {
            out += Math.max(1, (baseMag * 12) / 100);
        } else if (magPerk == 715) {
            out += Math.max(1, (baseMag * 15) / 100);
        }
        return out;
    }

    public static float modifyRange(ItemStack stack, WeaponSpec spec, float range, int barrel, int mag, int chip1, int chip2, long now) {
        float r = range;
        if (barrel == 701) r *= 1.18f;
        else if (barrel == 703) r *= 1.10f;
        else if (barrel == 705) r *= 1.28f;
        else if (barrel == 706) r *= 1.14f;

        if (mag == 711) r *= 1.15f;
        else if (mag == 716) r *= 1.10f;

        if (stack != null) {
            // Trigger Discipline (801): first 4 shots of trigger pull / top of mag
            if (chip1 == 801 && GunDataHelper.getInt(stack, "mr_td_shots", 0) < 4) {
                r *= 1.20f;
            }
            // Ghillie Suit (808): crouched >= 0.75s
            if (chip1 == 808 && GunDataHelper.getLong(stack, "mr_ghillie_until") > now) {
                r *= 1.22f;
            }
            // Ego Challenge (908): bottom half of mag
            if (chip2 == 908 && isBottomHalfOfMag(stack, spec)) {
                r *= 1.15f;
            }
            // Keyboard Warrior (909): up to 3x kill stacks (+12% range/stack)
            if (chip2 == 909 && GunDataHelper.getLong(stack, "mr_kw_until") > now) {
                int stk = Math.min(3, GunDataHelper.getInt(stack, "mr_kw_stk", 0));
                r *= (1.0f + 0.12f * stk);
            }
        }
        return r;
    }

    public static float modifySpread(ItemStack stack, WeaponSpec spec, float spread, int ads, int barrel, int mag, int chip1, long now) {
        float s = spread;
        if (barrel == 701 && ads != 0) s *= 0.86f;
        else if (barrel == 706) s *= 0.85f;

        if (mag == 714) s *= 0.92f;

        if (stack != null) {
            if (chip1 == 801 && GunDataHelper.getInt(stack, "mr_td_shots", 0) < 4) {
                s *= 0.45f;
            }
            if (chip1 == 802 && GunDataHelper.getLong(stack, "mr_afterburner_until") > now) {
                s *= 0.70f;
            }
            if (chip1 == 807 && GunDataHelper.getLong(stack, "mr_slip_until") > now) {
                s *= 0.70f;
            }
            if (chip1 == 808 && GunDataHelper.getLong(stack, "mr_ghillie_until") > now) {
                s *= 0.60f;
            }
            if ("ce_tactical_sidearm".equals(spec.id) && GunDataHelper.getLong(stack, "mr_ce_tap_until") > now) {
                s *= 0.75f;
            }
        }
        return s;
    }

    public static float modifyRecoilPitch(ItemStack stack, int barrel, int mag, int chip1) {
        float m = 1.0f;
        if (barrel == 702) m *= 0.78f;
        else if (barrel == 703) m *= 0.88f;
        else if (barrel == 704) m *= 0.86f;
        else if (barrel == 705) m *= 1.10f;

        if (mag == 713) m *= 0.90f;
        else if (mag == 716) m *= 0.85f;

        if (stack != null) {
            if (chip1 == 805) {
                int stk = Math.min(5, GunDataHelper.getInt(stack, "mr_bps_stk", 0));
                if (stk > 0) m *= (1.0f - 0.05f * stk);
            }
            if (chip1 == 802 && GunDataHelper.getInt(stack, "mr_ab_flag", 0) > 0) m *= 0.70f;
            if (chip1 == 807 && GunDataHelper.getInt(stack, "mr_slip_flag", 0) > 0) m *= 0.70f;
            if (chip1 == 808 && GunDataHelper.getInt(stack, "mr_ghillie_flag", 0) > 0) m *= 0.60f;
        }
        return m;
    }

    public static float modifyRecoilYaw(int barrel, int mag) {
        float m = 1.0f;
        if (barrel == 702) m *= 0.78f;
        else if (barrel == 703) m *= 0.88f;
        else if (barrel == 704) m *= 0.55f;
        if (mag == 713 || mag == 716) m *= 0.90f;
        return m;
    }

    public static float modifyReloadTicks(ItemStack stack, WeaponSpec spec, float ticks, int barrel, int mag, int chip1, int chip2, long now) {
        float t = ticks;
        if (barrel == 703) t *= 0.90f;
        if (mag == 713) t *= 0.88f;
        else if (mag == 714) t *= 0.75f;
        else if (mag == 715) t *= 0.82f;

        if (stack != null) {
            if (chip1 == 805 && GunDataHelper.getLong(stack, "mr_bps_until") > now) {
                int stk = Math.min(5, GunDataHelper.getInt(stack, "mr_bps_stk", 0));
                t *= (1.0f - 0.07f * stk);
            }
            if (chip2 == 908 && isBottomHalfOfMag(stack, spec)) {
                t *= 0.80f;
            }
        }
        return t;
    }

    public static float modifyDamage(ItemStack stack, WeaponSpec spec, LivingEntity target, int crit, int mag, int chip1, int chip2, long now) {
        float mult = 1.0f;
        if (mag == 711) mult *= 1.06f;

        if (stack != null) {
            // Trigger Discipline (801): +10% precision damage on opening 4 shots
            if (chip1 == 801 && crit != 0 && GunDataHelper.getInt(stack, "mr_td_shots", 0) < 4) {
                mult *= 1.10f;
            }
            // Ego Challenge (908): up to +28% damage as mag empties below 50%
            if (chip2 == 908) {
                float emptyFrac = bottomHalfRatio(stack, spec);
                if (emptyFrac > 0.0f) {
                    mult *= (1.0f + 0.28f * emptyFrac);
                }
            }
            // Keyboard Warrior (909): up to 3x (+10% damage per stack)
            if (chip2 == 909 && GunDataHelper.getLong(stack, "mr_kw_until") > now) {
                int stk = Math.min(3, GunDataHelper.getInt(stack, "mr_kw_stk", 0));
                mult *= (1.0f + 0.10f * stk);
            }
        }
        return mult;
    }

    private static boolean isBottomHalfOfMag(ItemStack stack, WeaponSpec spec) {
        return bottomHalfRatio(stack, spec) > 0.0f;
    }

    private static float bottomHalfRatio(ItemStack stack, WeaponSpec spec) {
        GunStateComponent gs = stack.get( com.jax.destiny2mc.cleanroom.component.CleanroomRegistries.GUN_STATE.get() );
        int cur = gs != null ? gs.magazineAmmo() : GunDataHelper.getInt(stack, "d2_mag", spec.magSize);
        int cap = Math.max(2, spec.magSize);
        int half = cap / 2;
        if (cur > half) return 0.0f;
        return Math.clamp(1.0f - ((float) cur / Math.max(1, half)), 0.0f, 1.0f);
    }

    // -------------------------------------------------------------------------
    // Combat & Reload Callbacks
    // -------------------------------------------------------------------------
    public static void onPostHit(
            ServerLevel level,
            ServerPlayer shooter,
            ItemStack stack,
            WeaponSpec spec,
            LivingEntity target,
            Vec3 hitPos,
            boolean crit,
            boolean killed,
            int mag,
            int chip1,
            int chip2,
            long now
    ) {
        if (mag == 711) {
            target.knockback(0.30, shooter.getX() - target.getX(), shooter.getZ() - target.getZ());
        }
        if (mag == 716 && shooter.getRandom().nextFloat() < 0.35f) {
            ProgressionComponents.mutateCopy(stack, ProgressionComponents.DURABILITY_STATE.get(),
                    Math.min(1.0f, ProgressionComponents.getDurabilityState(stack) + 0.02f));
        }

        // Track Trigger Discipline shot count (resets if idle >= 18 ticks or on reload)
        long lastShot = GunDataHelper.getLong(stack, "mr_td_last");
        int tdCount = (now - lastShot > 18L) ? 1 : GunDataHelper.getInt(stack, "mr_td_shots", 0) + 1;
        GunDataHelper.setInt(stack, "mr_td_shots", tdCount);
        GunDataHelper.setLong(stack, "mr_td_last", now);

        // Bits Per Second (805): rapid precision hits stack x1..x5
        if (chip1 == 805 && crit) {
            int prev = GunDataHelper.getLong(stack, "mr_bps_until") > now ? GunDataHelper.getInt(stack, "mr_bps_stk", 0) : 0;
            GunDataHelper.setInt(stack, "mr_bps_stk", Math.min(5, prev + 1));
            GunDataHelper.setLong(stack, "mr_bps_until", now + 80L);
        }

        // Circuit Tracers (804): eliminations immediately refill 35% of active magazine
        if (chip1 == 804 && killed) {
            int cap = WeaponPerkRegistry.getEffectiveMagSize(stack, spec);
            int grant = Math.max(1, Math.round(cap * 0.35f));
            GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(Math.min(cap, prev.magazineAmmo() + grant), true));
        }

        // Sucker Punch (907): empowers next melee attack within 5s for +50% damage
        if (chip2 == 907) {
            shooter.getPersistentData().putLong("aa_sucker_punch_until", now + 100L);
        }

        // Common Enemy (911): marks target for 4s (+18% incoming damage from all sources)
        if (chip2 == 911 && target.isAlive()) {
            target.getPersistentData().putLong("aa_marathon_vuln_until", now + 80L);
        }

        if (killed) {
            // Arm Pocket Change (912) 3s reload window
            if (chip2 == 912) {
                GunDataHelper.setLong(stack, "mr_pocket_until", now + 60L);
            }
            // Swarm Directive (901): precision eliminations spawn 3 healing flechette seekers
            if (chip2 == 901 && crit) {
                List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(9.0),
                        e -> e != shooter && e != target && e.isAlive() && CombatRules.canDamage(shooter, e));
                foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(hitPos)));
                for (int i = 0; i < 3; i++) {
                    LivingEntity seek = foes.isEmpty() ? null : foes.get(i % foes.size());
                    Vec3 dir = seek != null
                            ? seek.getBoundingBox().getCenter().subtract(hitPos).normalize()
                            : new Vec3(Math.cos(i * 2.09), 0.45, Math.sin(i * 2.09)).normalize();
                    FrontierProjectile bolt = FrontierProjectile.launch(level, shooter, hitPos.add(0, 0.35, 0), dir, 0.90f, 4.5f, 2, 2, 0);
                    if (seek != null) bolt.target(seek);
                    bolt.getPersistentData().putBoolean("aa_flechette_heal", true);
                    WeaponVisuals.projectile(bolt, "arc");
                }
                shooter.heal(2.0f);
            }
            // Blue Blood (902): downing/eliminating hostile restores 4.0 HP + Regeneration
            if (chip2 == 902) {
                shooter.heal(4.0f);
                shooter.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
            }
            // Torch Bug (903): eliminating hostile detonates 3.5-block thermal blast
            if (chip2 == 903) {
                VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOLAR, hitPos, hitPos, 2.5f);
                ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.5, 7.5f, 1);
            }
            // Brain Freeze (904): precision elimination unleashes Frost slow/freeze blast
            if (chip2 == 904 && crit) {
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.STASIS, hitPos, hitPos, 2.8f);
                ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 6.0f, 4);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(3.8),
                        e -> e != shooter && e != target && e.isAlive() && CombatRules.canDamage(shooter, e))) {
                    near.setTicksFrozen(Math.min(220, near.getTicksFrozen() + 130));
                    near.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), shooter);
                    ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.SLOW_FREEZE, 100);
                }
            }
            // Battle Runner (905): eliminations grant Cardio Kick (Speed II for 6s)
            if (chip2 == 905) {
                shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1, false, false, true));
            }
            // Keyboard Warrior (909): eliminations stack up to 3x accuracy/range/damage
            if (chip2 == 909) {
                int prev = GunDataHelper.getLong(stack, "mr_kw_until") > now ? GunDataHelper.getInt(stack, "mr_kw_stk", 0) : 0;
                GunDataHelper.setInt(stack, "mr_kw_stk", Math.min(3, prev + 1));
                GunDataHelper.setLong(stack, "mr_kw_until", now + 120L);
            }
            // Bounty Hunter (910): UESC contract Glimmer payout (+35 Glimmer)
            if (chip2 == 910) {
                PlayerWallet.addGlimmer(shooter, 35);
            }
        }

        // --- Marathon Weapon Intrinsic & Prestige Mechanics ---
        handleMarathonWeaponHit(level, shooter, stack, spec, target, hitPos, crit, killed, now);
    }

    private static void handleMarathonWeaponHit(
            ServerLevel level,
            ServerPlayer shooter,
            ItemStack stack,
            WeaponSpec spec,
            LivingEntity target,
            Vec3 hitPos,
            boolean crit,
            boolean killed,
            long now
    ) {
        boolean r20 = ProgressionComponents.isExoticAwakened(stack);
        switch (spec.id) {
            case "ce_tactical_sidearm" -> {
                int taps = GunDataHelper.getLong(stack, "mr_ce_tap_until") > now ? GunDataHelper.getInt(stack, "mr_ce_taps", 0) + 1 : 1;
                GunDataHelper.setInt(stack, "mr_ce_taps", taps);
                if (taps >= 2) GunDataHelper.setLong(stack, "mr_ce_tap_until", now + 45L);
            }
            case "overrun_ar" -> {
                // Adaptive Mag: body hits boost precision crit multiplier for 2.5s
                if (!crit) {
                    GunDataHelper.setLong(stack, "mr_overrun_aim_until", now + 50L);
                }
            }
            case "m77_assault_rifle" -> {
                if (crit) {
                    int iv = Math.min(4, (GunDataHelper.getLong(stack, "mr_m77_until") > now ? GunDataHelper.getInt(stack, "mr_m77_stk", 0) : 0) + 1);
                    GunDataHelper.setInt(stack, "mr_m77_stk", iv);
                    GunDataHelper.setLong(stack, "mr_m77_until", now + 90L);
                }
            }
            case "impact_har" -> {
                // Stopping Mag: every 4th hit triggers a scorching thermal overload pop
                int hits = GunDataHelper.getInt(stack, "mr_impact_seq", 0) + 1;
                GunDataHelper.setInt(stack, "mr_impact_seq", hits);
                target.knockback(0.22, shooter.getX() - target.getX(), shooter.getZ() - target.getZ());
                if (hits % 4 == 0) {
                    target.igniteForSeconds(3);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SCORCH, 80);
                    VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOLAR, hitPos, hitPos, 1.4f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 2.2, 4.0f, 1);
                }
            }
            case "magnum_mc" -> {
                // Duelist Scope: precision hits replenish shield / grant stacking Absorption
                if (crit) {
                    int amp = shooter.hasEffect(MobEffects.ABSORPTION)
                            ? Math.min(1, shooter.getEffect(MobEffects.ABSORPTION).getAmplifier() + 1) : 0;
                    shooter.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, amp, false, false, true));
                }
            }
            case "repeater_hpr" -> {
                // Lever Overhaul Interface: consecutive hits ramp lever cycling speed up to 3x (100 -> 150 RPM)
                int stk = Math.min(3, (GunDataHelper.getLong(stack, "mr_lever_until") > now ? GunDataHelper.getInt(stack, "mr_lever_stk", 0) : 0) + 1);
                GunDataHelper.setInt(stack, "mr_lever_stk", stk);
                GunDataHelper.setLong(stack, "mr_lever_until", now + 75L);
            }
            case "longshot" -> {
                // Kingmaker Mag: precision headshots increase fire rate up to 3x
                if (crit) {
                    int stk = Math.min(3, (GunDataHelper.getLong(stack, "mr_king_until") > now ? GunDataHelper.getInt(stack, "mr_king_stk", 0) : 0) + 1);
                    GunDataHelper.setInt(stack, "mr_king_stk", stk);
                    GunDataHelper.setLong(stack, "mr_king_until", now + 100L);
                }
            }
            case "conquest_lmg" -> {
                // Infinity Belt: eliminations feed 10 rounds directly into the active belt
                if (killed) {
                    int cap = WeaponPerkRegistry.getEffectiveMagSize(stack, spec);
                    GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(Math.min(cap, prev.magazineAmmo() + 10), true));
                }
            }
            case "v00_zeus_rg" -> {
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.JOLT, 100);
                if (killed && crit) {
                    VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.ARC, hitPos, hitPos, 2.8f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.6, 9.5f, 2);
                }
            }
            case "v85_circuit_breaker" -> {
                float charge = com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine.stateOf(shooter).validatedCharge;
                if (charge >= 0.70f) {
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.JOLT, 100);
                    Vec3 push = target.position().subtract(shooter.position()).normalize().scale(0.65);
                    target.push(push.x, 0.25, push.z);
                    target.hurtMarked = true;
                }
                if (charge >= 0.96f) {
                    VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.ARC, hitPos, hitPos, 2.6f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.6, 8.0f, 2);
                }
            }
            case "biotoxic_disinjector" -> {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), shooter);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.TOXIN, 120);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.VIRAL, 120);
                if (r20 && killed) {
                    VoxelEffects.emit(level, VoxelCue.Kind.CLOUD, EffectProfile.STRAND, hitPos, hitPos, 3.0f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 7.5f, 5);
                    int cap = WeaponPerkRegistry.getEffectiveMagSize(stack, spec);
                    GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(Math.min(cap, prev.magazineAmmo() + 8), true));
                    shooter.heal(3.0f);
                }
            }
            default -> {}
        }
    }

    public static void onReloadFinished(
            ServerPlayer shooter,
            ItemStack stack,
            WeaponSpec spec,
            CleanroomGunProfile profile,
            boolean emptyReload,
            long now
    ) {
        GunDataHelper.setInt(stack, "mr_td_shots", 0);
        GunDataHelper.setInt(stack, "mr_lever_stk", 0);

        int chip1 = WeaponPerkRegistry.getActivePerk(stack, spec, 2);
        int chip2 = WeaponPerkRegistry.getActivePerk(stack, spec, 3);
        int baseCap = profile.magazineCapacity();

        // Stack Overflow (806): reloading when empty overflows magazine to 135%
        if (chip1 == 806 && emptyReload) {
            int overflowCap = Math.max(baseCap + 1, Math.round(baseCap * 1.35f));
            overflowFromReserves(shooter, stack, spec, profile, overflowCap);
        }

        // Rorschach Test (810): reloading while surrounded by 2+ hostiles within 8 blocks overflows to 130% + Resistance
        if (chip1 == 810) {
            int nearby = shooter.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    shooter.getBoundingBox().inflate(8.0),
                    e -> e != shooter && e.isAlive() && CombatRules.canDamage(shooter, e)).size();
            if (nearby >= 2) {
                int overflowCap = Math.max(baseCap + 1, Math.round(baseCap * 1.30f));
                overflowFromReserves(shooter, stack, spec, profile, overflowCap);
                shooter.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false, true));
            }
        }

        // See Ya (906): reloading when empty grants 4s Invisibility
        if (chip2 == 906 && emptyReload) {
            shooter.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false, true));
            shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0, false, false, true));
        }

        // Pocket Change (912): reloading within 3s of kill drops Special Ammo & clears 15% bore fouling
        if (chip2 == 912 && GunDataHelper.getLong(stack, "mr_pocket_until") > now) {
            GunDataHelper.setLong(stack, "mr_pocket_until", 0L);
            ProgressionComponents.mutateCopy(stack, ProgressionComponents.DURABILITY_STATE.get(),
                    Math.min(1.0f, ProgressionComponents.getDurabilityState(stack) + 0.15f));
            shooter.serverLevel().addFreshEntity(new ItemEntity(
                    shooter.serverLevel(), shooter.getX(), shooter.getY() + 0.4, shooter.getZ(),
                    new ItemStack((net.minecraft.world.level.ItemLike) ModRegistries.SPECIAL_AMMO.get(), 1)));
        }
    }

    private static void overflowFromReserves(ServerPlayer shooter, ItemStack stack, WeaponSpec spec,
                                             CleanroomGunProfile profile, int targetMag) {
        GunStateComponent gs = GunStateAccess.getOrInit(stack, shooter);
        int extraNeeded = Math.max(0, targetMag - gs.magazineAmmo());
        if (extraNeeded <= 0) return;
        if (shooter.isCreative() || AmmoTierResolver.of(spec) == AmmoTier.PRIMARY || profile.infiniteReserve()) {
            GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(targetMag, true));
        } else {
            int take = Math.min(extraNeeded, gs.reserveAmmo());
            if (take > 0) {
                GunStateAccess.updateHeld(shooter, stack, prev -> prev.withAmmoAndReload(
                        prev.magazineAmmo() + take, prev.reserveAmmo() - take, true, 0L, 0));
            }
        }
    }

    public static boolean toggleHoldRMode(ServerPlayer shooter, ItemStack stack, WeaponSpec spec) {
        if (!HOLD_R_IDS.contains(spec.id)) return false;
        GunStateComponent next = GunStateAccess.updateHeld(shooter, stack, prev -> prev.withAltMode(1 - prev.altModeFlag()));
        boolean alt = next.altModeFlag() > 0;
        String label = switch (spec.id) {
            case "overrun_ar" -> alt ? "Overrun Adaptive Mag: 3-Round Burst Mode" : "Overrun Adaptive Mag: 720 RPM Full-Auto";
            case "copperhead_rf" -> alt ? "Copperhead Triple Barrel: 3-Pellet Fan Mode" : "Copperhead RF: 900 RPM Rapid Stream";
            case "misriah_2442" -> alt ? "Misriah 2442: Full-Auto Slam-Fire Engaged" : "Misriah 2442: Tight-Choke Pump Mode";
            case "m77_assault_rifle" -> alt ? "M77 Flip-Scope: 2.4x Precision Mode (360 RPM)" : "M77 Reflex Sight: 1.2x Assault Mode (540 RPM)";
            case "wstr_combat_shotgun" -> alt ? "WSTR MIPS Converter: High-Crit Single Slug" : "WSTR M5: Twin-Choke Buckshot Spread";
            case "biotoxic_disinjector" -> alt ? "Biotoxic Disinjector: Hyphatic Bio-Grenade Mortar" : "Biotoxic Disinjector: Corrosive Gel Beam";
            default -> "Alternate Fire Engaged";
        };
        ServerBallisticsEngine.playSound(shooter.level(), shooter.getX(), shooter.getY(), shooter.getZ(),
                "block.iron_trapdoor.open", 0.75f, alt ? 1.55f : 1.15f);
        shooter.displayClientMessage(Component.literal(label).withStyle(alt ? ChatFormatting.AQUA : ChatFormatting.GREEN), true);
        return true;
    }

    public static float computeIntrinsicDamageMult(
            ServerPlayer shooter,
            ItemStack stack,
            WeaponSpec spec,
            LivingEntity target,
            boolean headshot,
            float validatedCharge,
            float aimProgress,
            long now
    ) {
        return switch (spec.id) {
            case "overrun_ar" -> (headshot && GunDataHelper.getLong(stack, "mr_overrun_aim_until") > now) ? 1.14f : 1.0f;
            case "m77_assault_rifle" -> {
                int iv = GunDataHelper.getLong(stack, "mr_m77_until") > now ? GunDataHelper.getInt(stack, "mr_m77_stk", 0) : 0;
                yield 1.0f + 0.05f * iv;
            }
            case "stryder_m1t" -> (headshot && (aimProgress >= 0.65f || target.hasEffect(MobEffects.GLOWING))) ? 1.15f : 1.0f;
            case "v85_circuit_breaker" -> {
                if (validatedCharge >= 0.96f) yield 2.35f;
                if (validatedCharge >= 0.75f) yield 1.85f;
                if (validatedCharge >= 0.45f) yield 1.40f;
                yield 1.0f;
            }
            default -> 1.0f;
        };
    }

    public static ChatFormatting rarityColor(WeaponSpec spec) {
        if (spec.isExotic || WeaponTierClassifier.EXOTIC_SPECS.containsKey(spec.id)) {
            return ChatFormatting.GOLD;
        }
        if (WeaponTierClassifier.isRareWeaponId(spec.id)) {
            return ChatFormatting.BLUE;
        }
        return ChatFormatting.LIGHT_PURPLE;
    }
}
