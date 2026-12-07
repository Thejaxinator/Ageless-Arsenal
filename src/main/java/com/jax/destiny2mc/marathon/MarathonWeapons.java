package com.jax.destiny2mc.marathon;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.WeaponVisuals;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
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
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Authoritative Marathon (Tau Ceti IV Runner Arsenal) weapon subset & Chip Perk engine.
 * Server-safe Tau Ceti IV weapon registry, chip modifiers, and Prismatic Transcendence routing.
 */
public final class MarathonWeapons {
    private record PerkMeta(String name, String desc) {}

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

    private static final Map<Integer, PerkMeta> PERK_META = Map.ofEntries(
            // Slot 0: Marathon Barrel Mods (701..706)
            Map.entry(701, new PerkMeta("Pinpoint Barrel", "+18% Range, -14% ADS Spread (Tau Ceti precision rifling).")),
            Map.entry(702, new PerkMeta("Steady Barrel", "-22% Vertical and Horizontal Recoil Kick.")),
            Map.entry(703, new PerkMeta("Accu-Point Dampener", "+10% Range, -12% Recoil, -10% Reload Time.")),
            Map.entry(704, new PerkMeta("Weighted Barrel", "-45% Horizontal Drift, -14% Recoil Kick.")),
            Map.entry(705, new PerkMeta("Farshot Barrel", "+28% Max Effective Range, +10% Recoil Kick.")),
            Map.entry(706, new PerkMeta("Tru-Shot Barrel", "+14% Range, -15% Hip-Fire and ADS Spread.")),
            // Slot 1: Marathon Magazine & Chamber Mods (711..716)
            Map.entry(711, new PerkMeta("Hollow-Case Rounds", "+15% Range, +6% Impact Damage & Target Stagger.")),
            Map.entry(712, new PerkMeta("Hi-Cap Chamber", "+25% Magazine / Volt Cell Capacity (min +1).")),
            Map.entry(713, new PerkMeta("Stabilizing Mag", "+12% Capacity, -12% Reload Time, -10% Recoil.")),
            Map.entry(714, new PerkMeta("Feather Mag", "-25% Reload Time, -8% Spread.")),
            Map.entry(715, new PerkMeta("Reloader Mag", "+15% Capacity, -18% Reload Time.")),
            Map.entry(716, new PerkMeta("Overclocked Heatsink", "+10% Range, -15% Recoil, -8% Reload Time.")),
            // Slot 2: Marathon Universal Chips — Handling, Reload & Stance (801..810)
            Map.entry(801, new PerkMeta("Chip: Trigger Discipline", "First 4 shots of a trigger pull or fresh mag gain -55% spread, +20% range & +10% precision dmg.")),
            Map.entry(802, new PerkMeta("Chip: Afterburner", "Sliding auto-loads 25% of the magazine from reserves and grants 4s of -30% spread & recoil.")),
            Map.entry(803, new PerkMeta("Chip: Background Process", "Stowing this weapon automatically reloads its magazine after 2.5 seconds.")),
            Map.entry(804, new PerkMeta("Chip: Circuit Tracers", "Eliminations immediately refill 35% of the active magazine.")),
            Map.entry(805, new PerkMeta("Chip: Bits Per Second", "Rapid precision hits stack up to 5x (-7% reload time & -5% recoil per stack).")),
            Map.entry(806, new PerkMeta("Chip: Stack Overflow", "Reloading when the magazine is completely empty overflows capacity to 135%.")),
            Map.entry(807, new PerkMeta("Chip: Slip Protocol", "While moving or strafing, weapon spread and recoil decrease by 30% (lingers 1s).")),
            Map.entry(808, new PerkMeta("Chip: Ghillie Suit", "Crouching for 0.75s grants +22% effective range and -40% spread & recoil.")),
            Map.entry(809, new PerkMeta("Chip: Five Finger Discount", "Melee hits or melee eliminations immediately reload 50% of this weapon's magazine.")),
            Map.entry(810, new PerkMeta("Chip: Rorschach Test", "Reloading while surrounded by 2+ hostiles within 8 blocks overflows mag to 130% & grants Resistance.")),
            // Slot 3: Marathon Universal Chips — Combat, Sustain & Payload (901..912)
            Map.entry(901, new PerkMeta("Chip: Swarm Directive", "Precision eliminations spawn 3 homing flechette seekers that heal you (+2.0 HP) on hit.")),
            Map.entry(902, new PerkMeta("Chip: Blue Blood", "Eliminating a hostile restores 4.0 HP (2 Hearts) and triggers Regeneration.")),
            Map.entry(903, new PerkMeta("Chip: Torch Bug", "Eliminating a hostile causes them to detonate in a 3.5-block thermal explosion.")),
            Map.entry(904, new PerkMeta("Chip: Brain Freeze", "Precision eliminations unleash a 3.8-block Frost blast that chills and freezes nearby foes.")),
            Map.entry(905, new PerkMeta("Chip: Battle Runner", "Eliminations grant Cardio Kick (Speed II sprint boost) for 6 seconds.")),
            Map.entry(906, new PerkMeta("Chip: See Ya", "Reloading when the magazine is empty cloaks you with Invisibility for 4 seconds.")),
            Map.entry(907, new PerkMeta("Chip: Sucker Punch", "Dealing weapon damage empowers your next melee attack within 5s for +50% bonus damage.")),
            Map.entry(908, new PerkMeta("Chip: Ego Challenge", "Grants up to +28% damage, +15% range, and faster reload during the bottom half of the magazine.")),
            Map.entry(909, new PerkMeta("Chip: Keyboard Warrior", "Eliminations grant stacks (up to 3x) of +10% damage and +12% range for 6 seconds.")),
            Map.entry(910, new PerkMeta("Chip: Bounty Hunter", "Eliminating hostiles awards +35 Glimmer (UESC Bounty Contract payout).")),
            Map.entry(911, new PerkMeta("Chip: Common Enemy", "Damaging a target marks them for 4s to take +18% increased damage from all sources.")),
            Map.entry(912, new PerkMeta("Chip: Pocket Change", "Reloading within 3s of a kill drops a Special Ammo / supply pickup."))
    );

    private MarathonWeapons() {}

    public static Item.Properties buildItemProperties(WeaponSpec spec) {
        return applyItemProperties(spec, new Item.Properties());
    }

    public static Item.Properties applyItemProperties(WeaponSpec spec, Item.Properties props) {
        Rarity rarity = (spec != null && spec.isExotic) ? Rarity.EPIC : Rarity.RARE;
        return props.stacksTo(1)
                .rarity(rarity)
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false));
    }

    public static AmmoTier ammoTierOf(WeaponSpec spec) {
        return AmmoTierResolver.of(spec);
    }

    /**
     * Maps each Marathon weapon to its Prismatic Transcendence energy channel.
     * All 12 ballistic / MIPS weapons (and Impact H-AR ballistic slugs) route as "kinetic"
     * to charge both Light and Darkness Transcendence bars equally.
     */
    public static String transcendenceElement(WeaponSpec spec) {
        if (spec == null) return "kinetic";
        if (spec.element == 0 || "impact_har".equals(spec.id)) {
            return "kinetic";
        }
        return switch (spec.element) {
            case 1 -> "solar";
            case 2 -> "arc";
            case 3 -> "void";
            case 4 -> "stasis";
            case 5 -> "strand";
            default -> "kinetic";
        };
    }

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
        return PERK_META.containsKey(perkId);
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
        PerkMeta meta = PERK_META.get(p);
        return meta != null ? meta.name() : null;
    }

    public static String perkDesc(int p) {
        PerkMeta meta = PERK_META.get(p);
        return meta != null ? meta.desc() : null;
    }

    // -------------------------------------------------------------------------
    // Stat Modifiers (Called via WeaponPerkRegistry)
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
            if (chip1 == 801 && GunDataHelper.getInt(stack, "mr_td_shots", 0) < 4) {
                r *= 1.20f;
            }
            if (chip1 == 808 && GunDataHelper.getLong(stack, "mr_ghillie_until") > now) {
                r *= 1.22f;
            }
            if (chip2 == 908 && isBottomHalfOfMag(stack, spec)) {
                r *= 1.15f;
            }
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
        else if (mag == 716) t *= 0.92f;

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
            if (chip1 == 801 && crit != 0 && GunDataHelper.getInt(stack, "mr_td_shots", 0) < 4) {
                mult *= 1.10f;
            }
            if (chip2 == 908) {
                float emptyFrac = bottomHalfRatio(stack, spec);
                if (emptyFrac > 0.0f) {
                    mult *= (1.0f + 0.28f * emptyFrac);
                }
            }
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
        GunStateComponent gs = stack.get(CleanroomRegistries.GUN_STATE.get());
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

        long lastShot = GunDataHelper.getLong(stack, "mr_td_last");
        int tdCount = (now - lastShot > 18L) ? 1 : GunDataHelper.getInt(stack, "mr_td_shots", 0) + 1;
        GunDataHelper.setInt(stack, "mr_td_shots", tdCount);
        GunDataHelper.setLong(stack, "mr_td_last", now);

        if (chip1 == 805 && crit) {
            int prev = GunDataHelper.getLong(stack, "mr_bps_until") > now ? GunDataHelper.getInt(stack, "mr_bps_stk", 0) : 0;
            GunDataHelper.setInt(stack, "mr_bps_stk", Math.min(5, prev + 1));
            GunDataHelper.setLong(stack, "mr_bps_until", now + 80L);
        }

        if (chip1 == 804 && killed) {
            int cap = WeaponPerkRegistry.getEffectiveMagSize(stack, spec);
            int grant = Math.max(1, Math.round(cap * 0.35f));
            GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(Math.min(cap, prev.magazineAmmo() + grant), true));
        }

        if (chip2 == 907) {
            shooter.getPersistentData().putLong("aa_sucker_punch_until", now + 100L);
        }

        if (chip2 == 911 && target.isAlive()) {
            target.getPersistentData().putLong("aa_marathon_vuln_until", now + 80L);
        }

        if (killed) {
            if (chip2 == 912) {
                GunDataHelper.setLong(stack, "mr_pocket_until", now + 60L);
            }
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
            if (chip2 == 902) {
                shooter.heal(4.0f);
                shooter.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
            }
            if (chip2 == 903) {
                VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOLAR, hitPos, hitPos, 2.5f);
                ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.5, 7.5f, 1);
            }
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
            if (chip2 == 905) {
                shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1, false, false, true));
            }
            if (chip2 == 909) {
                int prev = GunDataHelper.getLong(stack, "mr_kw_until") > now ? GunDataHelper.getInt(stack, "mr_kw_stk", 0) : 0;
                GunDataHelper.setInt(stack, "mr_kw_stk", Math.min(3, prev + 1));
                GunDataHelper.setLong(stack, "mr_kw_until", now + 120L);
            }
            if (chip2 == 910) {
                PlayerWallet.addGlimmer(shooter, 35);
            }
        }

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
                if (crit) {
                    int amp = shooter.hasEffect(MobEffects.ABSORPTION)
                            ? Math.min(1, shooter.getEffect(MobEffects.ABSORPTION).getAmplifier() + 1) : 0;
                    shooter.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, amp, false, false, true));
                }
            }
            case "repeater_hpr" -> {
                int stk = Math.min(3, (GunDataHelper.getLong(stack, "mr_lever_until") > now ? GunDataHelper.getInt(stack, "mr_lever_stk", 0) : 0) + 1);
                GunDataHelper.setInt(stack, "mr_lever_stk", stk);
                GunDataHelper.setLong(stack, "mr_lever_until", now + 75L);
            }
            case "longshot" -> {
                if (crit) {
                    int stk = Math.min(3, (GunDataHelper.getLong(stack, "mr_king_until") > now ? GunDataHelper.getInt(stack, "mr_king_stk", 0) : 0) + 1);
                    GunDataHelper.setInt(stack, "mr_king_stk", stk);
                    GunDataHelper.setLong(stack, "mr_king_until", now + 100L);
                }
            }
            case "conquest_lmg" -> {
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
                float charge = CleanroomServerEngine.stateOf(shooter).validatedCharge;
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
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.NECROTIC, 120);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.UNRAVEL, 120);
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

        if (chip1 == 806 && emptyReload) {
            int overflowCap = Math.max(baseCap + 1, Math.round(baseCap * 1.35f));
            overflowFromReserves(shooter, stack, spec, profile, overflowCap);
        }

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

        if (chip2 == 906 && emptyReload) {
            shooter.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false, true));
            shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0, false, false, true));
        }

        if (chip2 == 912 && GunDataHelper.getLong(stack, "mr_pocket_until") > now) {
            GunDataHelper.setLong(stack, "mr_pocket_until", 0L);
            shooter.serverLevel().addFreshEntity(new ItemEntity(
                    shooter.serverLevel(), shooter.getX(), shooter.getY() + 0.4, shooter.getZ(),
                    new ItemStack((ItemLike) ModRegistries.SPECIAL_AMMO.get(), 1)));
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
