package com.jax.destiny2mc.cleanroom.arsenal;

import com.jax.destiny2mc.ageless.ProgramTraits;
import com.jax.destiny2mc.ageless.WeaponProgram;
import com.jax.destiny2mc.ageless.WeaponPrograms;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.api.WeaponCombatHook;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.cleanroom.spec.SpreadStance;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.cleanroom.state.ShooterRuntimeState;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierHazard;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoFlights;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import com.jax.destiny2mc.tenno.TennoGunStats;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;

/**
 * Phase 3 (experimental/arsenal-mechanics) WeaponCombatHook implementation.
 * Layers the complete 'current weapon system' (Destiny elements, 6-socket Gunsmith perks,
 * Exotic & Raid weapon payloads, WeaponProgram traits, The First Curse & Dual First/Last traits,
 * Warframe WeaponMod combined elements/multishot/status procs, and 3-tier ammo flags) onto
 * the clean-room weapon engine with zero net.minecraft.client.* imports.
 */
public final class ArsenalCombatHook implements WeaponCombatHook {
    public static void install() {
        WeaponCombatHook.Registry.install(new ArsenalCombatHook());
    }

    @Override
    public CleanroomGunProfile modifyProfile(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile base) {
        long now = shooter.level().getGameTime();
        GunStateComponent gs = GunStateAccess.getOrInit(stack, shooter);

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            boolean primaryInfinite = AmmoTierResolver.of(spec) == AmmoTier.PRIMARY
                    && base.feed() == com.jax.destiny2mc.cleanroom.spec.FeedMechanism.MAGAZINE;

            int rpm = base.roundsPerMinute();
            int burstCount = base.burstCount();
            long chargeMs = base.chargeDurationMs();
            FireMechanism fireMech = base.fireMechanism();
            float baseDmg = base.baseDamage();
            float range = base.effectiveRangeBlocks();
            EnumMap<SpreadStance, Float> spread = new EnumMap<>(base.stanceSpreadDeg());

            // 1. Vex Mythoclast (perkId == 36): Hold [R] swaps to Overcharge Linear Fusion Mode
            if (spec.perkId == 36 && gs.altModeFlag() > 0) {
                fireMech = FireMechanism.CHARGE_AUTO;
                chargeMs = 800L;
                baseDmg = spec.baseDamage * 3.25f;
                range = spec.range * 1.45f;
                spread.put(SpreadStance.AIM, 0.01f);
            }
            // 2. Lord of Wolves (perkId == 20): Hold [R] toggles 10-round Release the Wolves salvo
            if (spec.perkId == 20 && gs.altModeFlag() > 0) {
                burstCount = 10;
            }
            // 3. Necrochasm (perkId == 29): Desperation boosts RPM to 900 after precision kill
            if (spec.perkId == 29 && GunDataHelper.getLong(stack, "d2_desp_exp") > now) {
                rpm = 900;
            }
            // 4. The Chaperone (perkId == 7): The Roadborn boosts range & fire rate for 8s
            if (spec.perkId == 7 && GunDataHelper.getLong(stack, "d2_pexp") > now) {
                rpm = Math.round(rpm * 1.28f);
                range *= 1.25f;
            }
            // 5. Merciless (index == 42): Conserve Momentum shortens charge time on non-lethal hits
            if (spec.index == 42) {
                int mom = GunDataHelper.getInt(stack, "frontier_momentum", 0);
                if (mom > 0) {
                    chargeMs = Math.max(420L, chargeMs - mom * 95L);
                }
            }
            // 6. The First Curse: active buff grants +25% range and pinpoint 0.005 deg ADS accuracy until reload
            if ("the_first_curse".equals(spec.id)) {
                boolean curseActive = GunDataHelper.getInt(stack, "d2_fc_active", 0) > 0;
                if (curseActive) {
                    range *= 1.25f;
                    spread.put(SpreadStance.AIM, 0.005f);
                    spread.put(SpreadStance.MOVE, spread.getOrDefault(SpreadStance.STAND, 1.4f) * 0.80f);
                }
            }
            // 7. Dual The Last Word & The First Curse: Twin Curses buff tightens both hip & aimed spread
            if ("first_and_last".equals(spec.id) && GunDataHelper.getLong(stack, "d2_twin_exp") > now) {
                range *= 1.20f;
                spread.put(SpreadStance.STAND, 0.30f);
                spread.put(SpreadStance.AIM, 0.012f);
            }

            return new CleanroomGunProfile(
                    base.weaponId(), base.archetypeCode(), base.tennoWeapon(), base.dualWield(),
                    fireMech, base.bolt(), base.feed(), rpm, base.maxSpinnerRpm(),
                    burstCount, base.burstRpm(), base.burstMinIntervalMs(),
                    base.salvoCount(), base.salvoSpacingMs(), chargeMs, base.chargeFireThreshold(),
                    base.chargeDecayPerTick(), base.magazineCapacity(), base.defaultReserveAmmo(),
                    primaryInfinite, base.capacitorRechargeMs(), base.capacitorDelayMs(),
                    base.tacticalFeedMs(), base.tacticalFinishMs(), base.emptyFeedMs(), base.emptyFinishMs(),
                    base.boltFeedMs(), base.boltActionMs(), base.exitAdsOnReload(), base.exitAdsOnBolt(),
                    base.drawMs(), base.putAwayMs(), base.aimTimeSeconds(), base.sprintRecoverySeconds(),
                    base.opticalMagnification(), baseDmg, base.headshotMultiplier(), range,
                    base.muzzleVelocityBpt(), base.gravityPerTick(), base.airDrag(), base.pierceCount(),
                    base.pelletsPerShot(), base.shotPattern(), base.patternHalfAngleDeg(),
                    base.explosionRadiusBlocks(), base.splashDamageRatio(), base.visualElement(),
                    spread, base.stabilityRating(), base.recoilEnvelope(),
                    base.fireSoundRadiusBlocks(), base.suppressed(), base.supportsHoldRAltMode()
            );
        }

        if (stack.getItem() instanceof TennoGunItem tenno) {
            TennoGunStats stats = TennoGunStats.of(shooter, stack);
            int multishotPellets = base.fireMechanism() == FireMechanism.BEAM_CONTINUOUS
                    ? 1 : stats.projectileCount(base.pelletsPerShot(), shooter.getRandom());
            if (multishotPellets == base.pelletsPerShot()) {
                return base;
            }
            // Preserve per-pellet damage when Warframe Multishot spawns free extra pellets!
            float scaledTotalDamage = base.baseDamage() * ((float) multishotPellets / Math.max(1, base.pelletsPerShot()));
            return new CleanroomGunProfile(
                    base.weaponId(), base.archetypeCode(), base.tennoWeapon(), base.dualWield(),
                    base.fireMechanism(), base.bolt(), base.feed(), base.roundsPerMinute(), base.maxSpinnerRpm(),
                    base.burstCount(), base.burstRpm(), base.burstMinIntervalMs(),
                    base.salvoCount(), base.salvoSpacingMs(), base.chargeDurationMs(), base.chargeFireThreshold(),
                    base.chargeDecayPerTick(), base.magazineCapacity(), base.defaultReserveAmmo(),
                    true, base.capacitorRechargeMs(), base.capacitorDelayMs(),
                    base.tacticalFeedMs(), base.tacticalFinishMs(), base.emptyFeedMs(), base.emptyFinishMs(),
                    base.boltFeedMs(), base.boltActionMs(), base.exitAdsOnReload(), base.exitAdsOnBolt(),
                    base.drawMs(), base.putAwayMs(), base.aimTimeSeconds(), base.sprintRecoverySeconds(),
                    base.opticalMagnification(), scaledTotalDamage, base.headshotMultiplier(), base.effectiveRangeBlocks(),
                    base.muzzleVelocityBpt(), base.gravityPerTick(), base.airDrag(), base.pierceCount(),
                    multishotPellets, base.shotPattern(), base.patternHalfAngleDeg(),
                    base.explosionRadiusBlocks(), base.splashDamageRatio(), base.visualElement(),
                    base.stanceSpreadDeg(), base.stabilityRating(), base.recoilEnvelope(),
                    base.fireSoundRadiusBlocks(), base.suppressed(), base.supportsHoldRAltMode()
            );
        }
        return base;
    }

    @Override
    public boolean onAlternateAction(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile) {
        if (!(stack.getItem() instanceof DestinyGunItem dg)) {
            return false;
        }
        WeaponSpec spec = dg.spec;
        // Let Izanagi's Burden use CleanroomServerEngine#tryLoadIzanagiHonedEdge
        if (spec.perkId == 5) {
            return false;
        }
        if (spec.perkId == 20 || spec.perkId == 36) {
            GunStateComponent next = GunStateAccess.updateHeld(shooter, stack, prev -> prev.withAltMode(1 - prev.altModeFlag()));
            ServerBallisticsEngine.playSound(shooter.level(), shooter.getX(), shooter.getY(), shooter.getZ(),
                    "item.firecharge.use", 0.85f, next.altModeFlag() > 0 ? 1.45f : 0.95f);
            return true;
        }
        return false;
    }

    @Override
    public float modifyDamage(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile,
                              LivingEntity target, float currentDamage, boolean headshot, double distance) {
        long now = shooter.level().getGameTime();
        ShooterRuntimeState st = CleanroomServerEngine.stateOf(shooter);
        float dmg = currentDamage;

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            dmg *= WeaponPerkRegistry.computeSwappableDamageMult(stack, spec, target, headshot ? 1 : 0, now);

            WeaponProgram prog = WeaponPrograms.server(spec);
            if (prog != null) {
                dmg *= ProgramTraits.multiplier(prog.onHit(), shooter, stack, target, headshot, now);
            }

            int shotSeq = GunDataHelper.getInt(stack, "cr_shot_seq", 0) + 1;
            GunDataHelper.setInt(stack, "cr_shot_seq", shotSeq);

            // Signature Exotic Damage Modifiers
            if ("the_first_curse".equals(spec.id)) {
                if (st.aimProgress >= 0.55f) {
                    dmg *= headshot ? 1.22f : 1.10f; // Dead Eye ADS bonus
                }
                if (GunDataHelper.getInt(stack, "d2_fc_active", 0) > 0) {
                    dmg *= headshot ? 1.18f : 1.10f; // The First Curse active buff
                }
            } else if ("first_and_last".equals(spec.id)) {
                // Odd shots = Right Barrel (The Last Word hip fan-fire); Even shots = Left Barrel (The First Curse aimed precision)
                boolean rightWordShot = (shotSeq % 2 != 0);
                if (rightWordShot && st.aimProgress < 0.45f) {
                    dmg *= 1.24f;
                } else if (!rightWordShot && st.aimProgress >= 0.45f && headshot) {
                    dmg *= 1.24f;
                }
                if (GunDataHelper.getLong(stack, "d2_twin_exp") > now) {
                    dmg *= 1.20f;
                }
            } else {
                switch (spec.perkId) {
                    case 1 -> { // Khvostov 7G-0X: every 7th shot deals 1.8x
                        if (shotSeq % 7 == 0) dmg *= 1.8f;
                    }
                    case 3 -> { // Ace of Spades: Memento Mori
                        int mm = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (mm > 0) {
                            dmg *= 1.35f;
                            GunDataHelper.setInt(stack, "d2_pstack", mm - 1);
                        }
                    }
                    case 7 -> { // The Chaperone: Roadborn
                        if (GunDataHelper.getLong(stack, "d2_pexp") > now) dmg *= 1.25f;
                    }
                    case 8, 34 -> { // Trench Barrel / One-Two Punch
                        int stacks = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (stacks > 0 && GunDataHelper.getLong(stack, "d2_pexp") > now) {
                            dmg *= 1.45f;
                            GunDataHelper.setInt(stack, "d2_pstack", stacks - 1);
                        }
                    }
                    case 10 -> { // Monte Carlo: Markov Chain x1..5
                        int mc = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (mc > 0 && GunDataHelper.getLong(stack, "d2_pexp") > now) {
                            dmg *= (1.0f + 0.12f * mc);
                        }
                    }
                    case 14 -> { // The Last Word: Fan Fire hip bonus
                        if (st.aimProgress < 0.40f) dmg *= 1.25f;
                    }
                    case 16 -> { // D.A.R.C.I.: Personal Assistant
                        if (st.aimProgress >= 0.68f) dmg *= 1.30f;
                    }
                    case 22, 23 -> { // Voltshot armed
                        int vs = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (vs > 0) dmg *= 1.25f;
                    }
                    case 25 -> { // Wrongful Ingress: Executioner (<50% HP)
                        if (target.getHealth() < target.getMaxHealth() * 0.5f) dmg *= 1.35f;
                    }
                    case 26 -> { // Parole: Fourth Sentence
                        if (shotSeq % 4 == 0) dmg *= 2.2f;
                    }
                    case 146 -> { // Coldheart: Longest Winter sustained ramp
                        int prevId = GunDataHelper.getInt(stack, "frontier_target", -1);
                        long lastT = GunDataHelper.getLong(stack, "frontier_beam_last");
                        int ramp = (prevId == target.getId() && now - lastT <= 8)
                                ? Math.min(32, GunDataHelper.getInt(stack, "frontier_ramp", 0) + 1) : 0;
                        GunDataHelper.setInt(stack, "frontier_target", target.getId());
                        GunDataHelper.setInt(stack, "frontier_ramp", ramp);
                        GunDataHelper.setLong(stack, "frontier_beam_last", now);
                        dmg *= (1.0f + ramp * 0.025f);
                    }
                    default -> {}
                }
            }
            return dmg;
        }

        if (stack.getItem() instanceof TennoGunItem tenno) {
            TennoGunSpec spec = tenno.profile();
            if (spec.family == TennoGunSpec.Family.CEDO) {
                int statusCount = Math.min(5, target.getActiveEffects().size() + (target.isOnFire() ? 1 : 0));
                dmg *= (1.0f + 0.18f * statusCount);
            }
            if (spec.family == TennoGunSpec.Family.AX && headshot && st.aimProgress >= 0.55f) {
                dmg *= 1.25f;
            }
            // Perigale Gale free-ammo refund & AX-52 hip-fire ammo efficiency
            if (spec.family == TennoGunSpec.Family.PERIGALE && GunDataHelper.getLong(stack, "wf_gale") > now) {
                refundMagazineRounds(shooter, stack, profile, 1);
            } else if (spec.family == TennoGunSpec.Family.AX && st.aimProgress < 0.35f) {
                int seq = GunDataHelper.getInt(stack, "wf_ax_seq", 0) + 1;
                GunDataHelper.setInt(stack, "wf_ax_seq", seq);
                if (seq % 4 != 0) {
                    refundMagazineRounds(shooter, stack, profile, 1);
                }
            }
        }
        return dmg;
    }

    @Override
    public void onEntityHit(ServerLevel level, ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile,
                            LivingEntity target, Vec3 hitPos, float dealtDamage, boolean headshot, boolean killed) {
        long now = level.getGameTime();
        ShooterRuntimeState st = CleanroomServerEngine.stateOf(shooter);

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            WeaponPerkRegistry.onSwappablePostHit(level, shooter, stack, spec, target, hitPos, headshot ? 1 : 0, killed ? 1 : 0, now);

            WeaponProgram prog = WeaponPrograms.server(spec);
            if (prog != null) {
                ProgramTraits.hit(prog, shooter, stack, spec, target, hitPos, headshot);
            }

            // Base Paracausal Elemental Statuses
            applyDestinyElementStatus(level, shooter, spec, target, hitPos, killed);

            // Signature Exotic On-Hit & On-Kill Payloads
            handleDestinyExoticEntityHit(level, shooter, stack, spec, profile, st, target, hitPos, dealtDamage, headshot, killed, now);
            return;
        }

        if (stack.getItem() instanceof TennoGunItem tenno) {
            TennoGunStats stats = TennoGunStats.of(shooter, stack);
            stats.applyModStatuses(shooter, target, dealtDamage);
            TennoGunSpec spec = tenno.profile();
            switch (spec.family) {
                case FLAME -> target.igniteForSeconds(2);
                case MICROWAVE -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0), shooter);
                case AKSONDOL -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), shooter);
                case BUBONICO -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 45, 0), shooter);
                case TORID -> TennoFlights.spawnToxinPool(shooter, stack, stats, hitPos, 3.0, 80);
                case PERIGALE -> {
                    if (headshot) {
                        int crits = GunDataHelper.getInt(stack, "wf_peri_crit", 0) + 1;
                        if (killed || crits >= 4) {
                            GunDataHelper.setLong(stack, "wf_gale", now + 80L);
                            GunDataHelper.setInt(stack, "wf_peri_crit", 0);
                        } else {
                            GunDataHelper.setInt(stack, "wf_peri_crit", crits);
                        }
                    }
                }
                default -> {}
            }
        }
    }

    @Override
    public void onBlockHit(ServerLevel level, ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile, Vec3 hitPos) {
        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            WeaponPerkRegistry.onSwappableWallHit(level, shooter, stack, spec, hitPos);
            if (spec.index == 41) { // Jotunn lingering Solar napalm patch
                FrontierHazard.spawn(level, shooter, hitPos, 2.2f, 60, 2.0f, 1, 0);
            } else if (spec.index == 50) { // Witherhoard Taken Blight pool
                FrontierHazard.spawn(level, shooter, hitPos, 3.4f, 120, 3.0f, 3, 0);
            } else if (spec.index == 48) { // Gjallarhorn Wolfpack seekers on surface impact
                spawnWolfpackRounds(level, shooter, hitPos);
            } else if (spec.index == 44) { // Sleeper Simulant Dornroschen bounce burst
                VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOLAR, hitPos, hitPos, 1.4f);
            }
            return;
        }
        if (stack.getItem() instanceof TennoGunItem tenno && tenno.profile().family == TennoGunSpec.Family.TORID) {
            TennoFlights.spawnToxinPool(shooter, stack, TennoGunStats.of(shooter, stack), hitPos, 3.0, 80);
        }
    }

    @Override
    public void onReloadFinished(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile, boolean emptyReload) {
        long now = shooter.level().getGameTime();
        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            WeaponPerkRegistry.onSwappableReloadComplete(stack, spec, now);

            // Reset The First Curse buff on manual reload (matches Destiny 1 canonical behavior!)
            if ("the_first_curse".equals(spec.id)) {
                GunDataHelper.setInt(stack, "d2_fc_active", 0);
                GunDataHelper.setInt(stack, "d2_pstack", 0);
            }
            // Arm Ace of Spades Memento Mori (6 rounds) or Voltshot (Brigand's Law / Tarnished Mettle)
            if (GunDataHelper.getInt(stack, "d2_kc_arm", 0) > 0) {
                GunDataHelper.setInt(stack, "d2_kc_arm", 0);
                if (spec.perkId == 3) {
                    GunDataHelper.setInt(stack, "d2_pstack", 6);
                } else if (spec.perkId == 22 || spec.perkId == 23) {
                    GunDataHelper.setInt(stack, "d2_pstack", 1);
                }
            }
            return;
        }
        if (stack.getItem() instanceof TennoGunItem tenno) {
            TennoGunSpec spec = tenno.profile();
            if (spec.family == TennoGunSpec.Family.CANTARE) {
                TennoFlights.recallBlades(shooter, stack);
            } else if (spec.family == TennoGunSpec.Family.AKSONDOL) {
                TennoFlights.spawnFrostMist(shooter, shooter.position().add(0, 0.5, 0), 2.8, 60);
            }
        }
    }

    private static void applyDestinyElementStatus(ServerLevel level, ServerPlayer shooter, WeaponSpec spec,
                                                  LivingEntity target, Vec3 hitPos, boolean killed) {
        switch (spec.element) {
            case 1 -> { // Solar: ignite on explosive/heavy/trace or 25% scorch proc
                if (spec.archetype == 6 || spec.archetype == 7 || spec.isExotic && shooter.getRandom().nextFloat() < 0.35f) {
                    target.igniteForSeconds(3);
                }
            }
            case 4 -> { // Stasis: build freeze stacks
                target.setTicksFrozen(Math.min(220, target.getTicksFrozen() + 35));
            }
            case 5 -> { // Soulfire / Toxin
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 55, 0), shooter);
            }
            default -> {}
        }
    }

    private static void handleDestinyExoticEntityHit(
            ServerLevel level,
            ServerPlayer shooter,
            ItemStack stack,
            WeaponSpec spec,
            CleanroomGunProfile profile,
            ShooterRuntimeState st,
            LivingEntity target,
            Vec3 hitPos,
            float dealtDamage,
            boolean headshot,
            boolean killed,
            long now
    ) {
        // 1. The First Curse: first precision kill of the cylinder refills all 8 rounds & activates THE FIRST CURSE!
        if ("the_first_curse".equals(spec.id)) {
            if (killed && headshot && GunDataHelper.getInt(stack, "d2_fc_active", 0) == 0) {
                GunDataHelper.setInt(stack, "d2_fc_active", 1);
                GunDataHelper.setInt(stack, "d2_pstack", 1);
                GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.KINETIC, hitPos, hitPos, 1.5f);
                ServerBallisticsEngine.playSound(level, shooter.getX(), shooter.getY(), shooter.getZ(),
                        "block.beacon.power_select", 0.80f, 1.55f);
            }
            return;
        }

        // 2. Dual The Last Word & The First Curse: precision kill refills all 16 rounds across both cylinders + 8s Twin Curses!
        if ("first_and_last".equals(spec.id)) {
            if (killed && headshot) {
                GunDataHelper.setLong(stack, "d2_twin_exp", now + 160L);
                GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.RESONANCE, hitPos, hitPos, 1.8f);
                ServerBallisticsEngine.playSound(level, shooter.getX(), shooter.getY(), shooter.getZ(),
                        "block.amethyst_block.chime", 0.90f, 1.45f);
            }
            return;
        }

        switch (spec.perkId) {
            case 1 -> { // Khvostov 7th-shot ricochet
                if (GunDataHelper.getInt(stack, "cr_shot_seq", 0) % 7 == 0) {
                    chainToNearest(level, shooter, target, hitPos, 6.5, dealtDamage * 0.65f, EffectProfile.KINETIC);
                }
            }
            case 2, 30 -> { // Ammit AR2 / Abyss Defiant: Incandescent kill scorch burst
                if (killed) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.2, 5.5f, 1);
            }
            case 3, 37, 39 -> { // Ace of Spades / Fatebringer / Praedyth's Revenge: Firefly precision kill blast
                if (killed) GunDataHelper.setInt(stack, "d2_kc_arm", 1);
                if (killed && headshot) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 8.5f, 1);
                    GunDataHelper.setLong(stack, "d2_outlaw", now + 100L);
                }
            }
            case 4, 17 -> { // Sunshot Sun Blast & Ice Breaker Solar ignition on any kill
                if (killed) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 9.0f, 1);
            }
            case 6 -> { // Cloudstrike: precision kill lightning + 3 rapid crits Arc storm
                if (headshot) {
                    int c = (now - GunDataHelper.getLong(stack, "d2_cs_t") <= 50L)
                            ? GunDataHelper.getInt(stack, "d2_cs_n", 0) + 1 : 1;
                    GunDataHelper.setLong(stack, "d2_cs_t", now);
                    if (killed || c >= 3) {
                        GunDataHelper.setInt(stack, "d2_cs_n", 0);
                        strikeLightning(level, shooter, hitPos, c >= 3 ? 4.2 : 2.8, c >= 3 ? 11.0f : 7.0f);
                    } else {
                        GunDataHelper.setInt(stack, "d2_cs_n", c);
                    }
                }
            }
            case 7 -> { // The Chaperone: Roadborn
                if (killed && headshot) GunDataHelper.setLong(stack, "d2_pexp", now + 160L);
            }
            case 10 -> { // Monte Carlo: Markov Chain
                if (killed) {
                    int mc = Math.min(5, GunDataHelper.getInt(stack, "d2_pstack", 0) + 1);
                    GunDataHelper.setInt(stack, "d2_pstack", mc);
                    GunDataHelper.setLong(stack, "d2_pexp", now + 120L);
                }
            }
            case 12 -> { // Thorn: Soulfire poison + 4-round kill return
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1), shooter);
                if (killed) refundMagazineRounds(shooter, stack, profile, 4);
            }
            case 13 -> { // Crimson: heal on kill, full mag refill on precision kill
                if (killed) {
                    shooter.heal(4.0f);
                    if (headshot) {
                        GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                    }
                }
            }
            case 15 -> { // Whisper of the Worm: White Nail (3 rapid precision hits refill all 3 rounds from thin air!)
                if (headshot) {
                    int wn = (now - GunDataHelper.getLong(stack, "d2_wn_t") <= 70L)
                            ? GunDataHelper.getInt(stack, "d2_wn_n", 0) + 1 : 1;
                    GunDataHelper.setLong(stack, "d2_wn_t", now);
                    if (wn >= 3) {
                        GunDataHelper.setInt(stack, "d2_wn_n", 0);
                        GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                        ServerBallisticsEngine.playSound(level, shooter.getX(), shooter.getY(), shooter.getZ(),
                                "block.respawn_anchor.set_spawn", 0.85f, 1.45f);
                    } else {
                        GunDataHelper.setInt(stack, "d2_wn_n", wn);
                    }
                } else {
                    GunDataHelper.setInt(stack, "d2_wn_n", 0);
                }
            }
            case 16 -> { // D.A.R.C.I.: Jolt on aimed precision hit
                if (headshot && st.aimProgress >= 0.68f) {
                    chainToNearest(level, shooter, target, hitPos, 5.5, 5.5f, EffectProfile.ARC);
                }
            }
            case 18 -> { // Conditional Finality: Barrel 1 Stasis Freeze, Barrel 2 Solar Ignition
                GunStateComponent gs = GunStateAccess.getOrInit(stack, shooter);
                if (gs.magazineAmmo() >= 1) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3), shooter);
                    target.setTicksFrozen(220);
                    VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.STASIS, hitPos, hitPos, 1.6f);
                } else {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.4, 8.0f, 1);
                }
            }
            case 19 -> { // Tractor Cannon: Repulsor Void launch + Weaken
                Vec3 knock = target.position().subtract(shooter.position()).normalize().scale(1.45);
                target.push(knock.x, 0.42, knock.z);
                target.hurtMarked = true;
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1), shooter);
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.VOID, hitPos, hitPos, 2.2f);
            }
            case 21, 24 -> { // Headstone Stasis shatter on precision kill
                if (killed && headshot) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.2, 7.5f, 4);
                }
            }
            case 22, 23, 32, 40 -> { // Voltshot / Jolt chain
                int vs = GunDataHelper.getInt(stack, "d2_pstack", 0);
                if (killed) GunDataHelper.setInt(stack, "d2_kc_arm", 1);
                if (vs > 0 || (killed && (spec.perkId == 32 || spec.perkId == 40))) {
                    if (vs > 0) GunDataHelper.setInt(stack, "d2_pstack", 0);
                    chainToNearest(level, shooter, target, hitPos, 6.0, 6.0f, EffectProfile.ARC);
                }
            }
            case 29 -> { // Necrochasm: Cursebringer Soulfire explosion + mag refill + 900 RPM Desperation
                if (killed && headshot) {
                    VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOULFIRE, hitPos, hitPos, 3.2f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 9.5f, 5);
                    GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                    GunDataHelper.setLong(stack, "d2_desp_exp", now + 140L);
                }
            }
            case 35 -> { // Song of Ir Yut (Special Ammo!): Arc shockwave + 8-round auto-load on kill
                if (killed) {
                    VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.ARC, hitPos, hitPos, 2.8f);
                    refundMagazineRounds(shooter, stack, profile, 8);
                }
            }
            case 141 -> FrontierHazard.spawn(level, shooter, hitPos, 2.2f, 60, 2.0f, 1, 0); // Jotunn burn pool
            case 142 -> GunDataHelper.setInt(stack, "frontier_momentum", killed ? 0 : Math.min(5, GunDataHelper.getInt(stack, "frontier_momentum", 0) + 1)); // Merciless
            case 143 -> { // Riptide Chill Clip (top half of mag slows & freezes)
                if (GunStateAccess.getOrInit(stack, shooter).magazineAmmo() >= profile.magazineCapacity() / 2) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), shooter);
                    target.setTicksFrozen(Math.min(220, target.getTicksFrozen() + 55));
                }
            }
            case 145 -> { // Taipan-4fr Triple Tap
                if (headshot) {
                    int tt = (GunDataHelper.getInt(stack, "frontier_precision", 0) + 1);
                    if (tt >= 3) {
                        GunDataHelper.setInt(stack, "frontier_precision", 0);
                        refundMagazineRounds(shooter, stack, profile, 1);
                    } else {
                        GunDataHelper.setInt(stack, "frontier_precision", tt);
                    }
                }
            }
            case 147 -> { // Prometheus Lens expanding heat field
                target.igniteForSeconds(3);
                if (now % 5 == 0) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 2.2, 2.0f, 1);
                }
            }
            case 148 -> spawnWolfpackRounds(level, shooter, hitPos); // Gjallarhorn Wolfpack seekers
            case 149 -> { // Two-Tailed Fox: Void Weaken + Solar Ignite
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), shooter);
                target.igniteForSeconds(4);
            }
            case 150 -> FrontierHazard.spawn(level, shooter, hitPos, 3.4f, 120, 3.0f, 3, 0); // Witherhoard Blight
            case 151 -> { // Le Monarque Poison Arrows
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 90, 1), shooter);
                if (st.validatedCharge >= 0.82f) {
                    VoxelEffects.emit(level, VoxelCue.Kind.CLOUD, EffectProfile.VOID, hitPos, hitPos, 2.6f);
                    for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(3.0),
                            v -> v != shooter && v != target && v.isAlive() && CombatRules.canDamage(shooter, v))) {
                        near.addEffect(new MobEffectInstance(MobEffects.POISON, 70, 0), shooter);
                    }
                }
            }
            default -> {}
        }
    }

    private static void refundMagazineRounds(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile, int amount) {
        GunStateAccess.updateHeld(shooter, stack, prev ->
                prev.withMagazine(Math.min(profile.magazineCapacity(), prev.magazineAmmo() + amount), true));
    }

    private static void chainToNearest(ServerLevel level, ServerPlayer shooter, LivingEntity originVictim,
                                       Vec3 from, double radius, float damage, EffectProfile fx) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(radius),
                e -> e != shooter && e != originVictim && e.isAlive() && CombatRules.canDamage(shooter, e));
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        int chained = 0;
        for (LivingEntity next : candidates) {
            Vec3 to = next.getBoundingBox().getCenter();
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, fx, from, to, 1.0f);
            next.invulnerableTime = 0;
            next.hurt(shooter.damageSources().playerAttack(shooter), damage);
            if (++chained >= 2) break;
        }
    }

    private static void strikeLightning(ServerLevel level, ServerPlayer shooter, Vec3 pos, double radius, float damage) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.ARC, pos, pos, (float) radius * 0.7f);
        for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(radius),
                e -> e != shooter && e.isAlive() && CombatRules.canDamage(shooter, e))) {
            v.invulnerableTime = 0;
            v.hurt(shooter.damageSources().playerAttack(shooter), damage);
        }
    }

    private static void spawnWolfpackRounds(ServerLevel level, ServerPlayer shooter, Vec3 pos) {
        for (int i = 0; i < 4; i++) {
            double ang = i * (Math.PI * 0.5);
            Vec3 dir = new Vec3(Math.cos(ang), 0.65, Math.sin(ang)).normalize();
            FrontierProjectile.launch(level, shooter, pos.add(0, 0.30, 0), dir, 0.72f, 5.5f, 1, 8, 1.6f);
        }
    }
}
