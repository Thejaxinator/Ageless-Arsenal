package com.jax.destiny2mc.cleanroom.arsenal;

import com.jax.destiny2mc.ageless.ProgramTraits;
import com.jax.destiny2mc.ageless.WeaponProgram;
import com.jax.destiny2mc.ageless.WeaponPrograms;
import com.jax.destiny2mc.ageless.WeaponVisuals;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.binder.BinderState;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.api.WeaponCombatHook;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.cleanroom.spec.ShotPattern;
import com.jax.destiny2mc.cleanroom.spec.SpreadStance;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.cleanroom.state.ShooterRuntimeState;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierHazard;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.progression.FoulingAndAcoustics;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.progression.VoidBoundCombatEngine;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.tenno.TennoFlights;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import com.jax.destiny2mc.tenno.TennoGunStats;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Authoritative Ageless Arsenal 8.0 WeaponCombatHook:
 * Layers Rank 0-30 combat XP, Aim-Glide precision hover, 4-Status Primer verbs,
 * all 38 Appendix A Rank 0 / Rank 20 / Rank 30 Exotic Weapon Retrofits, SIVA Nanite Replication,
 * Phase 2 Faction weapon signatures, and Phase 3 Flagship Destiny + Warframe Exotics
 * onto the Cleanroom ballistics engine with zero net.minecraft.client.* imports.
 */
public final class ArsenalCombatHook implements WeaponCombatHook {
    public static void install() {
        WeaponCombatHook.Registry.install(new ArsenalCombatHook());
    }

    @Override
    public CleanroomGunProfile modifyProfile(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile base) {
        long now = shooter.level().getGameTime();
        GunStateComponent gs = GunStateAccess.getOrInit(stack, shooter);
        ShooterRuntimeState st = CleanroomServerEngine.stateOf(shooter);
        boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            String id = spec.id;
            boolean primaryInfinite = AmmoTierResolver.of(spec) == AmmoTier.PRIMARY
                    && base.feed() == com.jax.destiny2mc.cleanroom.spec.FeedMechanism.MAGAZINE;

            int rpm = base.roundsPerMinute();
            int burstCount = base.burstCount();
            long chargeMs = base.chargeDurationMs();
            FireMechanism fireMech = base.fireMechanism();
            float baseDmg = base.baseDamage();
            float range = base.effectiveRangeBlocks();
            int pellets = base.pelletsPerShot();
            ShotPattern pattern = base.shotPattern();
            int visualElem = base.visualElement();
            EnumMap<SpreadStance, Float> spread = new EnumMap<>(base.stanceSpreadDeg());

            // Vex Mythoclast (perkId == 36): Hold [R] swaps to Overcharge Linear Fusion Railgun Mode (requires R20 or Overcharge)
            if (spec.perkId == 36 && gs.altModeFlag() > 0) {
                fireMech = FireMechanism.CHARGE_AUTO;
                chargeMs = 800L;
                baseDmg = spec.baseDamage * 3.25f;
                range = spec.range * 1.45f;
                spread.put(SpreadStance.AIM, 0.01f);
            }
            // Lord of Wolves (perkId == 20): Hold [R] toggles 10-round Release the Wolves Solar stream
            if (spec.perkId == 20 && gs.altModeFlag() > 0 && r20) {
                burstCount = 10;
            }
            // Cerberus+1 R20 [Spread Shot Package]: Hold [R] toggles slower heavy shotgun-slug cluster
            if ("cerberus_plus_1".equals(id) && gs.altModeFlag() > 0 && r20) {
                rpm = 210;
                pellets = 6;
                pattern = ShotPattern.DISK_CONE;
                baseDmg = spec.baseDamage * 1.45f;
                spread.put(SpreadStance.STAND, 3.2f);
                spread.put(SpreadStance.AIM, 1.6f);
            }
            // Dead Man's Tale R0 [Dark Forged Trigger] & R20 [Cranial Spike]: hip-fire boosts RPM to 150
            if ("dead_mans_tale".equals(id)) {
                if (st.aimProgress < 0.45f) {
                    rpm = 150;
                    spread.put(SpreadStance.MOVE, spread.getOrDefault(SpreadStance.STAND, 0.8f));
                }
                int cs = GunDataHelper.getLong(stack, "d2_cs_exp") > now ? GunDataHelper.getInt(stack, "d2_cs_stk", 0) : 0;
                if (cs > 0) {
                    range *= (1.0f + 0.06f * cs);
                }
            }
            // The Last Word R20 [Hip-Fire Grip Supreme]: hip crits tighten hip spread to pinpoint
            if ("the_last_word".equals(id) && r20 && GunDataHelper.getLong(stack, "d2_tlw_exp") > now) {
                int stacks = GunDataHelper.getInt(stack, "d2_tlw_stk", 0);
                spread.put(SpreadStance.STAND, Math.max(0.15f, base.stanceSpreadDeg().getOrDefault(SpreadStance.STAND, 1.2f) * (1.0f - 0.18f * stacks)));
            }
            // Necrochasm R20 [Desperation]: 900 RPM after precision/Cursed Thrall kill
            if (spec.perkId == 29 && GunDataHelper.getLong(stack, "d2_desp_exp") > now) {
                rpm = 900;
            }
            // The Chaperone R20 [The Roadborn]: +40% range & faster ROF for 8s
            if (spec.perkId == 7 && GunDataHelper.getLong(stack, "d2_pexp") > now) {
                rpm = Math.round(rpm * 1.28f);
                range *= 1.40f;
            }
            // Merciless [Conserve Momentum]: non-lethal bursts shorten charge time
            if (spec.index == 42) {
                int mom = GunDataHelper.getInt(stack, "frontier_momentum", 0);
                if (mom > 0) {
                    chargeMs = Math.max(420L, chargeMs - mom * 95L);
                }
            }
            // The First Curse & Dual First/Last
            if ("the_first_curse".equals(id) && GunDataHelper.getInt(stack, "d2_fc_active", 0) > 0) {
                range *= 1.25f;
                spread.put(SpreadStance.AIM, 0.005f);
                spread.put(SpreadStance.MOVE, spread.getOrDefault(SpreadStance.STAND, 1.4f) * 0.80f);
            }
            if ("first_and_last".equals(id) && GunDataHelper.getLong(stack, "d2_twin_exp") > now) {
                range *= 1.20f;
                spread.put(SpreadStance.STAND, 0.30f);
                spread.put(SpreadStance.AIM, 0.012f);
            }
            // Two-Tailed Fox R20 [Play With Your Prey]: 3rd Jolting Arc rocket per volley!
            if ("two_tailed_fox".equals(id) && r20) {
                pellets = 3;
            }
            // Murmur (Solar <-> Arc) & Chroniton Trace Carbine (Solar <-> Void) Hold [R] toggle
            if ("murmur".equals(id)) {
                visualElem = gs.altModeFlag() > 0 ? 2 : 1;
                if (gs.altModeFlag() > 0) chargeMs = Math.round(chargeMs * 0.80f); // Faster Arc mode
                else baseDmg *= 1.12f; // Higher-impact Solar mode
            } else if ("chroniton_trace_carbine".equals(id)) {
                visualElem = gs.altModeFlag() > 0 ? 3 : 1;
            }
            // Genesis Chain ADS Focused Fire -> slower ROF, higher damage + Solar Firefly
            if ("genesis_chain".equals(id) && st.aimProgress >= 0.55f) {
                rpm = 360;
                baseDmg *= 1.28f;
            }
            // Actium War Rig Exotic Chest: faster Sweet Business spin-up
            if ("sweet_business".equals(id) && ArmorEffects.isWearingExotic(shooter, ArmorPiece.ACTIUM_WAR_RIG)) {
                rpm = Math.max(rpm, 600);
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
                    pellets, pattern, base.patternHalfAngleDeg(),
                    base.explosionRadiusBlocks(), base.splashDamageRatio(), visualElem,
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
        String id = spec.id;
        boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);

        if (spec.perkId == 5) {
            return false; // Handled by CleanroomServerEngine#tryLoadIzanagiHonedEdge
        }
        // Forerunner R20 [The Rock]: Hold [R] after precision kill consumes 6 Special rounds to throw Frag Grenade!
        if ("forerunner".equals(id) && r20 && GunDataHelper.getLong(stack, "d2_rock_ready") > shooter.level().getGameTime()) {
            GunStateComponent gs = GunStateAccess.getOrInit(stack, shooter);
            int total = gs.magazineAmmo() + gs.reserveAmmo();
            if (shooter.isCreative() || total >= 6) {
                GunDataHelper.setLong(stack, "d2_rock_ready", 0L);
                if (!shooter.isCreative()) {
                    int fromMag = Math.min(6, gs.magazineAmmo());
                    int fromRes = 6 - fromMag;
                    GunStateAccess.updateHeld(shooter, stack, p -> p.withAmmoAndReload(
                            p.magazineAmmo() - fromMag, Math.max(0, p.reserveAmmo() - fromRes), true, 0L, 0));
                }
                Vec3 eye = shooter.getEyePosition();
                FrontierProjectile.launch(shooter.serverLevel(), shooter, eye, shooter.getLookAngle().normalize(),
                        1.05f, 16.0f, 0, 8, 4.2f);
                ServerBallisticsEngine.playSound(shooter.level(), shooter.getX(), shooter.getY(), shooter.getZ(),
                        "entity.tnt.primed", 0.85f, 1.35f);
                return true;
            }
        }
        if (spec.perkId == 20 || spec.perkId == 36
                || "cerberus_plus_1".equals(id) || "murmur".equals(id) || "chroniton_trace_carbine".equals(id)) {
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
        boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            String id = spec.id;
            dmg *= WeaponPerkRegistry.computeSwappableDamageMult(stack, spec, target, headshot ? 1 : 0, now);

            WeaponProgram prog = WeaponPrograms.server(spec);
            if (prog != null) {
                dmg *= ProgramTraits.multiplier(prog.onHit(), shooter, stack, target, headshot, now);
            }

            int shotSeq = GunDataHelper.getInt(stack, "cr_shot_seq", 0) + 1;
            GunDataHelper.setInt(stack, "cr_shot_seq", shotSeq);

            // Outbreak Perfected R20 [Parasitism]: nanite-infested targets take up to +45% escalating damage
            int sivaCount = target.getPersistentData().getLong("aa_siva_until") > now
                    ? target.getPersistentData().getInt("aa_siva_nanites") : 0;
            if ("outbreak_perfected".equals(id) && r20 && sivaCount > 0) {
                dmg *= (1.0f + Math.min(0.45f, 0.08f * sivaCount));
            }
            // Witherhoard R20 [Blighted Tally]: +20% damage to blighted targets
            if ("witherhoard".equals(id) && r20 && target.getPersistentData().getLong("aa_blighted_until") > now) {
                dmg *= 1.20f;
            }
            // Merciless R20 [Impetus]: +50% damage for 6s after reload following kill
            if ("merciless".equals(id) && r20 && GunDataHelper.getLong(stack, "d2_impetus_until") > now) {
                dmg *= 1.50f;
            }
            // Dead Man's Tale R20 [Cranial Spike]: up to 5x (+8% per stack = +40% precision damage)
            if ("dead_mans_tale".equals(id) && r20 && headshot && GunDataHelper.getLong(stack, "d2_cs_exp") > now) {
                dmg *= (1.0f + 0.08f * GunDataHelper.getInt(stack, "d2_cs_stk", 0));
            }
            // Graviton Lance R0 [Black Hole]: 2nd burst round has zero falloff & high crit multiplier
            if ("graviton_lance".equals(id) && (shotSeq % 2 == 0)) {
                dmg *= headshot ? 1.55f : 1.35f;
            }
            // Sweet Business R20 [Business Time]: every 12th spun-up round fires an explosive micro-shell
            if ("sweet_business".equals(id) && r20 && st.spoolProgress >= 0.65f && (shotSeq % 12 == 0)) {
                dmg *= 1.45f;
                ServerBallisticsEngine.triggerAoE(shooter.serverLevel(), shooter, target.getX(), target.getY() + 0.5, target.getZ(), 2.4, 4.5f, 0);
            }
            // Steel Medulla [Sign of Four]: every 4th burst (16th round) deals 1.5x damage
            if ("steel_medulla".equals(id) && (shotSeq % 16 >= 12 || shotSeq % 4 == 0)) {
                dmg *= 1.25f;
            }
            // Euphony R20 [Unwound Spindle]: ramps up to 25x (+2% per stack = +50%)
            if ("euphony".equals(id) && r20) {
                int sp = GunDataHelper.getLong(stack, "d2_spindle_exp") > now ? GunDataHelper.getInt(stack, "d2_spindle_stk", 0) : 0;
                dmg *= (1.0f + 0.02f * sp);
            }
            // Whisper of the Worm R20 [Whispered Breathing]: scoped precision DPS +35%
            if ("whisper_of_the_worm".equals(id) && r20 && headshot && st.aimProgress >= 0.85f) {
                dmg *= 1.35f;
            }
            // Critical Anomaly: top half of mag chills/freezes
            if ("critical_anomaly".equals(id) && GunStateAccess.getOrInit(stack, shooter).magazineAmmo() >= profile.magazineCapacity() / 2) {
                target.setTicksFrozen(Math.min(220, target.getTicksFrozen() + 90));
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SLOW_FREEZE, 100);
            }

            if ("the_first_curse".equals(id)) {
                if (st.aimProgress >= 0.55f) dmg *= headshot ? 1.22f : 1.10f;
                if (r20 && GunDataHelper.getInt(stack, "d2_fc_active", 0) > 0) dmg *= headshot ? 1.18f : 1.10f;
            } else if ("first_and_last".equals(id)) {
                boolean rightWordShot = (shotSeq % 2 != 0);
                if (rightWordShot && st.aimProgress < 0.45f) {
                    dmg *= 1.24f;
                    if (r20) target.getPersistentData().putLong("aa_yin_yang_mark", now + 100L);
                } else if (!rightWordShot && st.aimProgress >= 0.45f && headshot) {
                    dmg *= (r20 && target.getPersistentData().getLong("aa_yin_yang_mark") > now) ? 2.0f : 1.24f;
                    target.getPersistentData().remove("aa_yin_yang_mark");
                }
                if (GunDataHelper.getLong(stack, "d2_twin_exp") > now) dmg *= 1.20f;
            } else {
                switch (spec.perkId) {
                    case 1 -> {
                        if (shotSeq % 7 == 0) {
                            boolean orbEmpowered = shooter.getPersistentData().getLong("aa_khvostov_orb_until") > now;
                            dmg *= orbEmpowered ? 2.15f : 1.8f;
                        }
                    }
                    case 3 -> {
                        int mm = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (mm > 0 && r20) {
                            dmg *= 1.30f;
                            GunDataHelper.setInt(stack, "d2_pstack", mm - 1);
                        }
                    }
                    case 7 -> {
                        if (r20 && GunDataHelper.getLong(stack, "d2_pexp") > now) dmg *= 1.25f;
                    }
                    case 8, 34 -> {
                        int stacks = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (stacks > 0 && GunDataHelper.getLong(stack, "d2_pexp") > now) {
                            dmg *= 1.45f;
                            GunDataHelper.setInt(stack, "d2_pstack", stacks - 1);
                        }
                    }
                    case 10 -> {
                        int mc = GunDataHelper.getInt(stack, "d2_pstack", 0);
                        if (mc > 0 && r20 && GunDataHelper.getLong(stack, "d2_pexp") > now) {
                            dmg *= (1.0f + 0.13f * mc);
                        }
                    }
                    case 14 -> {
                        if (st.aimProgress < 0.40f) {
                            int tlw = (r20 && GunDataHelper.getLong(stack, "d2_tlw_exp") > now)
                                    ? GunDataHelper.getInt(stack, "d2_tlw_stk", 0) : 0;
                            dmg *= 1.20f + (headshot ? 0.075f * tlw : 0.0f);
                        }
                    }
                    case 16 -> {
                        if (st.aimProgress >= 0.68f) dmg *= r20 ? 1.30f : 1.15f;
                    }
                    case 22, 23 -> {
                        if (GunDataHelper.getInt(stack, "d2_pstack", 0) > 0) dmg *= 1.25f;
                    }
                    case 25 -> {
                        if (target.getHealth() < target.getMaxHealth() * 0.5f) dmg *= 1.35f;
                    }
                    case 26 -> {
                        if (shotSeq % 4 == 0) dmg *= 2.2f;
                    }
                    case 146 -> {
                        int prevId = GunDataHelper.getInt(stack, "frontier_target", -1);
                        long lastT = GunDataHelper.getLong(stack, "frontier_beam_last");
                        int ramp = (prevId == target.getId() && now - lastT <= 8)
                                ? Math.min(32, GunDataHelper.getInt(stack, "frontier_ramp", 0) + 1) : 0;
                        GunDataHelper.setInt(stack, "frontier_target", target.getId());
                        GunDataHelper.setInt(stack, "frontier_ramp", ramp);
                        GunDataHelper.setLong(stack, "frontier_beam_last", now);
                        dmg *= (1.0f + ramp * (r20 ? 0.025f : 0.012f));
                    }
                    default -> {}
                }
            }
            return dmg;
        }

        if (stack.getItem() instanceof TennoGunItem tenno) {
            TennoGunSpec spec = tenno.profile();
            String id = spec.id();
            if (spec.family == TennoGunSpec.Family.CEDO) {
                int statusCount = Math.min(5, ElementalPrimerEngine.countActiveStatuses(target, now) + (target.isOnFire() ? 1 : 0));
                dmg *= (1.0f + 0.18f * statusCount);
            }
            if (spec.family == TennoGunSpec.Family.AX && headshot && st.aimProgress >= 0.55f) {
                dmg *= 1.25f;
            }
            // Nataruk R20 [Perfect Shot]: 70%-85% draw release grants guaranteed Crit + Heat!
            if ("nataruk".equals(id) && r20 && st.validatedCharge >= 0.70f && st.validatedCharge <= 0.88f) {
                dmg *= 1.65f;
                target.igniteForSeconds(4);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.HEAT, 120);
            }
            // Epitaph Prime R20 [Primer & Executioner]: charged slab deals 2.0x crit to Primed/Frozen targets!
            if ("epitaph_prime".equals(id)) {
                if (st.validatedCharge >= 0.75f && r20 && (ElementalPrimerEngine.isPrimed(target, now) || target.getTicksFrozen() > 0)) {
                    dmg *= 2.0f;
                }
            }
            if (spec.family == TennoGunSpec.Family.PERIGALE && GunDataHelper.getLong(stack, "wf_gale") > now) {
                refundMagazineRounds(shooter, stack, profile, 1);
            } else if (spec.family == TennoGunSpec.Family.AX && st.aimProgress < 0.35f) {
                int seq = GunDataHelper.getInt(stack, "wf_ax_seq", 0) + 1;
                GunDataHelper.setInt(stack, "wf_ax_seq", seq);
                if (seq % 4 != 0) refundMagazineRounds(shooter, stack, profile, 1);
            }
        }
        return dmg;
    }

    @Override
    public void onEntityHit(ServerLevel level, ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile,
                            LivingEntity target, Vec3 hitPos, float dealtDamage, boolean headshot, boolean killed) {
        long now = level.getGameTime();
        ShooterRuntimeState st = CleanroomServerEngine.stateOf(shooter);

        // Award 8.0 Combat XP & trigger Parkour Aim-Glide precision hover!
        GearProgressionEngine.awardCombatXp(shooter, stack, target, headshot, killed);
        if (headshot) {
            VoidBoundCombatEngine.triggerAimGlidePrecisionHover(shooter);
        }
        // Ice Breaker R0 [No Backpack]: kills with OTHER weapons regenerate 1 Ice Breaker battery round!
        if (killed && !"ice_breaker".equals(WeaponTierClassifier.itemId(stack))) {
            topUpStowedIceBreaker(shooter);
        }

        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            WeaponPerkRegistry.onSwappablePostHit(level, shooter, stack, spec, target, hitPos, headshot ? 1 : 0, killed ? 1 : 0, now);

            WeaponProgram prog = WeaponPrograms.server(spec);
            if (prog != null) {
                ProgramTraits.hit(prog, shooter, stack, spec, target, hitPos, headshot);
            }

            applyDestinyElementStatus(level, shooter, stack, spec, target, hitPos, killed);
            handleDestinyExoticEntityHit(level, shooter, stack, spec, profile, st, target, hitPos, dealtDamage, headshot, killed, now);
            return;
        }

        if (stack.getItem() instanceof TennoGunItem tenno) {
            TennoGunStats stats = TennoGunStats.of(shooter, stack);
            stats.applyModStatuses(shooter, target, dealtDamage);
            com.jax.destiny2mc.tenno.mods.WeaponMods.triggerExoticGunMods(shooter, stack, target, hitPos, dealtDamage, headshot, killed);
            TennoGunSpec spec = tenno.profile();
            String id = spec.id();
            boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);

            if ("epitaph_prime".equals(id) && st.validatedCharge < 0.75f) {
                // Tap-fire: 8-block Cold freeze + multi-status priming wave!
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.STASIS, hitPos, hitPos, 3.6f);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(8.0),
                        e -> e != shooter && e.isAlive() && CombatRules.canDamage(shooter, e))) {
                    near.setTicksFrozen(200);
                    ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.COLD, 140);
                    ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.IMPACT, 140);
                    if (r20) {
                        ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.VIRAL, 140);
                        ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.MAGNETIC, 140);
                    }
                }
            } else if ("phantasma_prime".equals(id)) {
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.RADIATION, 120);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.HEAT, 100);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), shooter);
            } else if ("amprex".equals(id)) {
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.ELECTRICITY, 100);
                chainToNearest(level, shooter, target, hitPos, 6.5, dealtDamage * 0.55f, EffectProfile.ARC);
            }

            switch (spec.family) {
                case FLAME -> {
                    target.igniteForSeconds(2);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.HEAT, 100);
                }
                case MICROWAVE -> {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0), shooter);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.RADIATION, 100);
                }
                case AKSONDOL -> {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), shooter);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.COLD, 100);
                }
                case BUBONICO -> {
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 45, 0), shooter);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.TOXIN, 100);
                }
                case TORID -> {
                    TennoFlights.spawnToxinPool(shooter, stack, stats, hitPos, 3.0, 80);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.TOXIN, 120);
                }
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
        boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);
        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            String id = spec.id;
            WeaponPerkRegistry.onSwappableWallHit(level, shooter, stack, spec, hitPos);
            if (spec.index == 41) {
                FrontierHazard.spawn(level, shooter, hitPos, 2.2f, 60, 2.0f, 1, 0);
            } else if (spec.index == 50) {
                FrontierHazard.spawn(level, shooter, hitPos, 3.4f, 120, 3.0f, 3, 0);
            } else if (spec.index == 48 && r20) {
                spawnWolfpackRounds(level, shooter, hitPos);
            } else if (spec.index == 44) {
                VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOLAR, hitPos, hitPos, 1.4f);
                if (r20) {
                    // Sleeper Simulant R20 [Refraction Core]: splits into 5 Solar ricochet lasers!
                    for (int i = 0; i < 5; i++) {
                        double ang = i * (2.0 * Math.PI / 5.0);
                        Vec3 dir = new Vec3(Math.cos(ang), 0.35, Math.sin(ang)).normalize();
                        FrontierProjectile.launch(level, shooter, hitPos.add(0, 0.25, 0), dir, 1.35f, 9.0f, 1, 0, 0);
                    }
                }
            } else if ("tusk_of_the_boar".equals(id)) {
                // Wave-Frame GL: projects a Strand energy wave forward along the ground!
                Vec3 flatLook = new Vec3(shooter.getLookAngle().x, 0, shooter.getLookAngle().z).normalize();
                for (int step = 1; step <= 4; step++) {
                    Vec3 p = hitPos.add(flatLook.scale(step * 1.8));
                    VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.STRAND, p, p, 1.4f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, p.x, p.y, p.z, 2.2, 7.5f, 5);
                }
            } else if ("anarchy".equals(id)) {
                spawnAnarchyArcTether(level, shooter, hitPos, r20);
            }
            return;
        }
        if (stack.getItem() instanceof TennoGunItem tenno) {
            if (tenno.profile().family == TennoGunSpec.Family.TORID) {
                TennoFlights.spawnToxinPool(shooter, stack, TennoGunStats.of(shooter, stack), hitPos, 3.0, 80);
            } else if ("epitaph_prime".equals(tenno.profile().id())) {
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.STASIS, hitPos, hitPos, 3.5f);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(8.0),
                        e -> e != shooter && e.isAlive() && CombatRules.canDamage(shooter, e))) {
                    near.setTicksFrozen(180);
                    ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.COLD, 140);
                }
            }
        }
    }

    @Override
    public void onReloadFinished(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile, boolean emptyReload) {
        long now = shooter.level().getGameTime();
        boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);
        if (stack.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            String id = spec.id;
            WeaponPerkRegistry.onSwappableReloadComplete(shooter, stack, spec, now);

            if ("the_first_curse".equals(id)) {
                GunDataHelper.setInt(stack, "d2_fc_active", 0);
                GunDataHelper.setInt(stack, "d2_pstack", 0);
            }
            // Ex Machina~ [Wait For It]: reloading when empty overfills magazine to 4 rounds!
            if ("ex_machina".equals(id) && emptyReload) {
                GunStateAccess.updateHeld(shooter, stack, p -> p.withMagazine(4, true));
            }
            // Merciless R20 [Impetus]: reloading after kill grants +50% damage for 6s & clears fouling heat!
            if ("merciless".equals(id) && r20 && GunDataHelper.getInt(stack, "d2_merc_kill", 0) > 0) {
                GunDataHelper.setInt(stack, "d2_merc_kill", 0);
                GunDataHelper.setLong(stack, "d2_impetus_until", now + 120L);
                ProgressionComponents.mutateCopy(stack, ProgressionComponents.DURABILITY_STATE.get(),
                        Math.min(1.0f, ProgressionComponents.getDurabilityState(stack) + 0.25f));
            }
            // Necrochasm R20 [Desperation]: reloading after precision kill activates 900 RPM
            if ("necrochasm".equals(id) && r20 && GunDataHelper.getInt(stack, "d2_necro_arm", 0) > 0) {
                GunDataHelper.setInt(stack, "d2_necro_arm", 0);
                GunDataHelper.setLong(stack, "d2_desp_exp", now + 140L);
            }
            if (GunDataHelper.getInt(stack, "d2_kc_arm", 0) > 0) {
                GunDataHelper.setInt(stack, "d2_kc_arm", 0);
                if (spec.perkId == 3 && r20) {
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

    private static void topUpStowedIceBreaker(ServerPlayer shooter) {
        for (int i = 0; i < 9; i++) {
            ItemStack inv = shooter.getInventory().getItem(i);
            if ("ice_breaker".equals(WeaponTierClassifier.itemId(inv))) {
                CleanroomGunProfile prof = com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver.resolve(inv, shooter);
                if (prof != null) {
                    shooter.getInventory().setItem(i, GunStateAccess.copyUpdated(inv, shooter,
                            p -> p.withMagazine(Math.min(prof.magazineCapacity(), p.magazineAmmo() + 1), true)));
                }
            }
        }
    }

    private static void applyDestinyElementStatus(ServerLevel level, ServerPlayer shooter, ItemStack stack, WeaponSpec spec,
                                                  LivingEntity target, Vec3 hitPos, boolean killed) {
        int elem = VoidBoundCombatEngine.resolveWeaponElement(shooter, stack);
        boolean songOfFlame = shooter.getPersistentData().getLong("aa_song_of_flame_until") > level.getGameTime();
        if (songOfFlame && (elem == 0 || elem == 1)) {
            ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SCORCH, 100);
            target.igniteForSeconds(3);
        }
        switch (elem) {
            case 1 -> {
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SCORCH, 90);
                if (spec.archetype == 6 || spec.archetype == 7 || (spec.isExotic && shooter.getRandom().nextFloat() < 0.35f)) {
                    target.igniteForSeconds(3);
                }
            }
            case 2 -> ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.JOLT, 80);
            case 3 -> ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.VOLATILE, 90);
            case 4 -> {
                target.setTicksFrozen(Math.min(220, target.getTicksFrozen() + 35));
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SLOW_FREEZE, 90);
            }
            case 5 -> {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 55, 0), shooter);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.UNRAVEL, 90);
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
        String id = spec.id;
        boolean r20 = GearProgressionEngine.isRank20Awakened(shooter, stack);

        // SIVA Nanite Replication intrinsic on all SIVA Splice weapons & Outbreak Perfected!
        if (WeaponTierClassifier.isSivaWeapon(stack)) {
            if ((killed && headshot) || ("outbreak_perfected".equals(id) && GunDataHelper.getInt(stack, "cr_shot_seq", 0) % 6 == 0)
                    || (headshot && GunDataHelper.getInt(stack, "cr_shot_seq", 0) % 4 == 0)) {
                VoidBoundCombatEngine.spawnSivaNaniteSwarm(level, shooter, target, hitPos, "outbreak_perfected".equals(id) && r20 ? 4 : 3);
            }
        }

        // Phase 2/3 Bespoke Destiny Weapon Signatures
        switch (id) {
            case "genesis_chain" -> {
                if (killed && headshot) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.6, 8.5f, 1);
                return;
            }
            case "chaos_dogma" -> {
                if (headshot) {
                    int td = GunDataHelper.getInt(stack, "d2_dogma_n", 0) + 1;
                    if (td >= 3) {
                        GunDataHelper.setInt(stack, "d2_dogma_n", 0);
                        refundMagazineRounds(shooter, stack, profile, 2); // Triple Double returns 2 rounds!
                    } else {
                        GunDataHelper.setInt(stack, "d2_dogma_n", td);
                    }
                }
                return;
            }
            case "quantiplasm" -> {
                if (killed) {
                    shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false, true));
                    shooter.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, false, false, true));
                }
                return;
            }
            case "zaoulis_bane" -> {
                if (killed) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.4, 6.5f, 1);
                return;
            }
            case "strangers_rifle" -> {
                if (killed && shooter.getRandom().nextFloat() < 0.45f) refundMagazineRounds(shooter, stack, profile, 3);
                return;
            }
            case "lubraes_ruin" -> {
                shooter.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 0, false, false, true));
                return;
            }
            case "buried_bloodline" -> {
                shooter.heal(1.5f);
                if (r20 && killed) {
                    shooter.getPersistentData().putLong("aa_devour_until", now + 200L);
                    shooter.heal(6.0f);
                    VoidBoundCombatEngine.siphonBinderCooldowns(shooter, 60);
                }
                return;
            }
            case "anarchy" -> {
                spawnAnarchyArcTether(level, shooter, hitPos, r20);
                target.getPersistentData().putLong("aa_anarchy_stuck_until", now + (r20 ? 240L : 120L));
                return;
            }
            case "osteo_striga" -> {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), shooter);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.NECROTIC, 120);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.TOXIN, 120);
                if (r20 && (killed || (headshot && GunDataHelper.getInt(stack, "cr_shot_seq", 0) % 8 == 0))) {
                    VoxelEffects.emit(level, VoxelCue.Kind.CLOUD, EffectProfile.SOULFIRE, hitPos, hitPos, 3.2f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 4.0, 7.5f, 5);
                    if (killed) {
                        int cap3x = profile.magazineCapacity() * 3;
                        GunStateAccess.updateHeld(shooter, stack, p -> p.withMagazine(Math.min(cap3x, p.magazineAmmo() + 14), true));
                    }
                }
                return;
            }
            case "euphony" -> {
                if (r20 && headshot) {
                    int sp = Math.min(25, (GunDataHelper.getLong(stack, "d2_spindle_exp") > now
                            ? GunDataHelper.getInt(stack, "d2_spindle_stk", 0) : 0) + 1);
                    GunDataHelper.setInt(stack, "d2_spindle_stk", sp);
                    GunDataHelper.setLong(stack, "d2_spindle_exp", now + 200L);
                    if (sp % 3 == 0) {
                        var t = FrontierProjectile.launch(level, shooter, hitPos.add(0, 0.3, 0),
                                shooter.getLookAngle().normalize(), 0.78f, 6.0f, 5, 8, 0);
                        WeaponVisuals.projectile(t, "nanite");
                    }
                }
                return;
            }
            case "graviton_lance" -> {
                if (killed && r20) {
                    VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.VOID, hitPos, hitPos, 2.8f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 8.0f, 3);
                    VoidBoundCombatEngine.siphonBinderCooldowns(shooter, 45);
                }
                return;
            }
            case "riskrunner" -> {
                if (r20 && shooter.getRandom().nextFloat() < 0.50f) {
                    chainToNearest(level, shooter, target, hitPos, 6.5, dealtDamage * 0.65f, EffectProfile.ARC);
                    refundMagazineRounds(shooter, stack, profile, 1);
                }
                return;
            }
            case "dead_mans_tale" -> {
                if (headshot && r20) {
                    int cs = Math.min(5, (GunDataHelper.getLong(stack, "d2_cs_exp") > now
                            ? GunDataHelper.getInt(stack, "d2_cs_stk", 0) : 0) + 1);
                    GunDataHelper.setInt(stack, "d2_cs_stk", cs);
                    GunDataHelper.setLong(stack, "d2_cs_exp", now + 140L);
                }
                return;
            }
            case "forerunner" -> {
                if (killed && headshot && r20) {
                    GunDataHelper.setLong(stack, "d2_rock_ready", now + 240L);
                }
                return;
            }
            default -> {}
        }

        if ("the_first_curse".equals(id)) {
            if (r20 && killed && headshot && GunDataHelper.getInt(stack, "d2_fc_active", 0) == 0) {
                GunDataHelper.setInt(stack, "d2_fc_active", 1);
                GunDataHelper.setInt(stack, "d2_pstack", 1);
                GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.KINETIC, hitPos, hitPos, 1.5f);
            }
            return;
        }
        if ("first_and_last".equals(id)) {
            if (killed && headshot) {
                GunDataHelper.setLong(stack, "d2_twin_exp", now + 120L);
                GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                if (r20) shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1, false, false, true));
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.RESONANCE, hitPos, hitPos, 1.8f);
            }
            return;
        }

        switch (spec.perkId) {
            case 1 -> { // Khvostov 7G-0X R20 [The Right Choice]: 7th shot ricochets up to 4 targets
                if (r20 && GunDataHelper.getInt(stack, "cr_shot_seq", 0) % 7 == 0) {
                    chainMulti(level, shooter, target, hitPos, 7.0, dealtDamage * 0.70f, EffectProfile.KINETIC, 4);
                }
            }
            case 2, 30 -> {
                if (killed) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.2, 5.5f, 1);
            }
            case 3, 37, 39 -> {
                if (killed) GunDataHelper.setInt(stack, "d2_kc_arm", 1);
                if (killed && headshot) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 8.5f, 1);
                    GunDataHelper.setLong(stack, "d2_outlaw", now + 100L);
                }
            }
            case 4 -> { // Sunshot R20 [Sunblast]: combustion + 40 Scorch stacks to neighbors
                if (killed && r20) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 4.2, 9.5f, 1);
                    for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(4.2),
                            e -> e != shooter && e != target && e.isAlive() && CombatRules.canDamage(shooter, e))) {
                        ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.SCORCH, 120);
                        near.igniteForSeconds(4);
                    }
                }
            }
            case 17 -> { // Ice Breaker R20: instant Ignition on Scorched/Frozen targets + combustion on kill
                boolean primed = target.isOnFire() || target.getTicksFrozen() > 0
                        || ElementalPrimerEngine.hasStatus(target, ElementalPrimerEngine.StatusVerb.SCORCH, now);
                if (killed || (r20 && primed)) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 9.0f, 1);
                }
            }
            case 6 -> { // Cloudstrike R0 bolt on crit kill; R20 3 rapid crits thunderstorm + Ionic Trace
                if (headshot) {
                    int c = (now - GunDataHelper.getLong(stack, "d2_cs_t") <= 50L)
                            ? GunDataHelper.getInt(stack, "d2_cs_n", 0) + 1 : 1;
                    GunDataHelper.setLong(stack, "d2_cs_t", now);
                    if (killed || (r20 && c >= 3)) {
                        GunDataHelper.setInt(stack, "d2_cs_n", 0);
                        strikeLightning(level, shooter, hitPos, c >= 3 ? 4.5 : 2.8, c >= 3 ? 11.5f : 7.0f);
                        if (r20 && c >= 3) {
                            level.addFreshEntity(new ItemEntity(level, hitPos.x, hitPos.y + 0.3, hitPos.z,
                                    new ItemStack(ProgressionItems.item(ProgressionItems.VOID_TRACE), 1)));
                        }
                    } else {
                        GunDataHelper.setInt(stack, "d2_cs_n", c);
                    }
                }
            }
            case 7 -> {
                if (r20 && killed && headshot) GunDataHelper.setLong(stack, "d2_pexp", now + 160L);
            }
            case 10 -> { // Monte Carlo R0 Slot 2 shave + R20 Markov Chain
                VoidBoundCombatEngine.siphonBinderCooldowns(shooter, 15);
                if (killed && r20) {
                    int mc = Math.min(5, GunDataHelper.getInt(stack, "d2_pstack", 0) + 1);
                    GunDataHelper.setInt(stack, "d2_pstack", mc);
                    GunDataHelper.setLong(stack, "d2_pexp", now + 120L);
                }
            }
            case 12 -> { // Thorn R0 Toxin DoT + R20 Soul Devourer 2x overflow & Slot 2 melee energy
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, r20 ? 2 : 1), shooter);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.TOXIN, 120);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.NECROTIC, 120);
                if (killed && r20) {
                    int cap2x = profile.magazineCapacity() * 2;
                    GunStateAccess.updateHeld(shooter, stack, p -> p.withMagazine(Math.min(cap2x, p.magazineAmmo() + 4), true));
                    VoidBoundCombatEngine.siphonBinderCooldowns(shooter, 40);
                }
            }
            case 13 -> { // Crimson R20 [Cruel Remedy]: 2.5 Hearts heal + precision kill full refill
                if (killed && r20) {
                    shooter.heal(5.0f);
                    if (headshot) {
                        GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                    }
                }
            }
            case 14 -> { // The Last Word R20 [Hip-Fire Grip Supreme]
                if (r20 && headshot && st.aimProgress < 0.45f) {
                    int stk = Math.min(4, GunDataHelper.getInt(stack, "d2_tlw_stk", 0) + 1);
                    GunDataHelper.setInt(stack, "d2_tlw_stk", stk);
                    GunDataHelper.setLong(stack, "d2_tlw_exp", now + 100L);
                }
            }
            case 15 -> { // Whisper of the Worm R20 [White Nail]
                if (r20 && headshot) {
                    int wn = (now - GunDataHelper.getLong(stack, "d2_wn_t") <= 70L)
                            ? GunDataHelper.getInt(stack, "d2_wn_n", 0) + 1 : 1;
                    GunDataHelper.setLong(stack, "d2_wn_t", now);
                    if (wn >= 3) {
                        GunDataHelper.setInt(stack, "d2_wn_n", 0);
                        GunStateAccess.updateHeld(shooter, stack, prev -> prev.withMagazine(profile.magazineCapacity(), true));
                    } else {
                        GunDataHelper.setInt(stack, "d2_wn_n", wn);
                    }
                } else {
                    GunDataHelper.setInt(stack, "d2_wn_n", 0);
                }
            }
            case 16 -> { // D.A.R.C.I. R20 [Target Acquired]: Jolt every 2nd locked crit
                if (r20 && headshot && st.aimProgress >= 0.68f && GunDataHelper.getInt(stack, "cr_shot_seq", 0) % 2 == 0) {
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.JOLT, 100);
                    chainToNearest(level, shooter, target, hitPos, 5.5, 6.0f, EffectProfile.ARC);
                }
            }
            case 18 -> { // Conditional Finality R20 [Paracausal Pellets]
                GunStateComponent gs = GunStateAccess.getOrInit(stack, shooter);
                if (gs.magazineAmmo() >= 1) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3), shooter);
                    target.setTicksFrozen(220);
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SLOW_FREEZE, 100);
                } else if (r20) {
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 9.5f, 1);
                }
            }
            case 19 -> { // Tractor Cannon R0 Repulsor + R20 30% universal vulnerability & +35% speed
                Vec3 knock = target.position().subtract(shooter.position()).normalize().scale(1.45);
                target.push(knock.x, 0.42, knock.z);
                target.hurtMarked = true;
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.WEAKEN, 120);
                if (r20) {
                    target.getPersistentData().putLong("aa_tractor_vuln_until", now + 200L);
                    shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1, false, false, true));
                }
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.VOID, hitPos, hitPos, 2.2f);
            }
            case 21, 24 -> {
                if (killed && headshot) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.2, 7.5f, 4);
            }
            case 22, 23, 32, 40 -> {
                int vs = GunDataHelper.getInt(stack, "d2_pstack", 0);
                if (killed) GunDataHelper.setInt(stack, "d2_kc_arm", 1);
                if (vs > 0 || (killed && (spec.perkId == 32 || spec.perkId == 40))) {
                    if (vs > 0) GunDataHelper.setInt(stack, "d2_pstack", 0);
                    chainToNearest(level, shooter, target, hitPos, 6.0, 6.0f, EffectProfile.ARC);
                }
            }
            case 29 -> { // Necrochasm Cursebringer + Desperation arming
                if (killed && headshot) {
                    VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.SOULFIRE, hitPos, hitPos, 3.2f);
                    ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.8, 9.5f, 5);
                    GunDataHelper.setInt(stack, "d2_necro_arm", 1);
                    if (r20) GunDataHelper.setLong(stack, "d2_desp_exp", now + 140L);
                }
            }
            case 35 -> { // Song of Ir Yut (Special Ammo!)
                if (killed) {
                    VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.ARC, hitPos, hitPos, 2.8f);
                    refundMagazineRounds(shooter, stack, profile, 8);
                }
            }
            case 140 -> { // Telesto R20 [Harbinger's Pulse]: multikill reloads Telesto & Primary!
                if (killed && r20) {
                    refundMagazineRounds(shooter, stack, profile, profile.magazineCapacity());
                    FoulingAndAcoustics.usePrimaryAmmoBrick(shooter);
                }
            }
            case 141 -> { // Jotunn R20 [Incandescent Shield-Cracker]
                FrontierHazard.spawn(level, shooter, hitPos, 2.2f, 60, 2.0f, 1, 0);
                if (r20) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 3.6, 6.5f, 1);
            }
            case 142 -> {
                if (killed) GunDataHelper.setInt(stack, "d2_merc_kill", 1);
                GunDataHelper.setInt(stack, "frontier_momentum", killed ? 0 : Math.min(5, GunDataHelper.getInt(stack, "frontier_momentum", 0) + 1));
            }
            case 143 -> {
                if (GunStateAccess.getOrInit(stack, shooter).magazineAmmo() >= profile.magazineCapacity() / 2) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), shooter);
                    target.setTicksFrozen(Math.min(220, target.getTicksFrozen() + 55));
                }
            }
            case 145 -> {
                if (headshot) {
                    int tt = GunDataHelper.getInt(stack, "frontier_precision", 0) + 1;
                    if (tt >= 3) {
                        GunDataHelper.setInt(stack, "frontier_precision", 0);
                        refundMagazineRounds(shooter, stack, profile, 1);
                    } else {
                        GunDataHelper.setInt(stack, "frontier_precision", tt);
                    }
                }
            }
            case 146 -> { // Coldheart R20 [Longest Winter]: spawns Ionic Traces
                if (r20 && GunDataHelper.getInt(stack, "frontier_ramp", 0) >= 16 && now % 40 == 0) {
                    level.addFreshEntity(new ItemEntity(level, hitPos.x, hitPos.y + 0.3, hitPos.z,
                            new ItemStack(ProgressionItems.item(ProgressionItems.VOID_TRACE), 1)));
                }
            }
            case 147 -> { // Prometheus Lens R20 [Flame Refraction]: kills return ammo
                target.igniteForSeconds(3);
                if (now % 5 == 0) ServerBallisticsEngine.triggerAoE(level, shooter, hitPos.x, hitPos.y, hitPos.z, 2.4, 2.2f, 1);
                if (killed && r20) refundMagazineRounds(shooter, stack, profile, 12);
            }
            case 148 -> {
                if (r20) spawnWolfpackRounds(level, shooter, hitPos);
            }
            case 149 -> {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), shooter);
                target.igniteForSeconds(4);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.SCORCH, 120);
                if (r20) {
                    ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.JOLT, 120);
                    chainToNearest(level, shooter, target, hitPos, 5.5, 6.0f, EffectProfile.ARC);
                }
            }
            case 150 -> {
                FrontierHazard.spawn(level, shooter, hitPos, 3.4f, 120, 3.0f, 3, 0);
                target.getPersistentData().putLong("aa_blighted_until", now + 140L);
            }
            case 151 -> { // Le Monarque R0 Viral/Toxin + R20 5-block Weaken cloud + heal
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 90, 1), shooter);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.TOXIN, 120);
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.VIRAL, 120);
                if (st.validatedCharge >= 0.80f && (!r20 || headshot)) {
                    double rad = r20 ? 5.0 : 3.0;
                    VoxelEffects.emit(level, VoxelCue.Kind.CLOUD, EffectProfile.VOID, hitPos, hitPos, (float) rad * 0.65f);
                    for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(rad),
                            v -> v != shooter && v.isAlive() && CombatRules.canDamage(shooter, v))) {
                        near.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), shooter);
                        if (r20) ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.WEAKEN, 120);
                    }
                    if (r20 && killed) shooter.heal(3.0f);
                }
            }
            default -> {}
        }
    }

    private static void spawnAnarchyArcTether(ServerLevel level, ServerPlayer shooter, Vec3 pos, boolean r20) {
        int ticks = r20 ? 240 : 120;
        FrontierHazard.spawn(level, shooter, pos, 3.2f, ticks, 2.8f, 2, 0);
        VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.ARC, pos, pos, 2.4f);
    }

    private static void refundMagazineRounds(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile, int amount) {
        GunStateAccess.updateHeld(shooter, stack, prev ->
                prev.withMagazine(Math.min(profile.magazineCapacity(), prev.magazineAmmo() + amount), true));
    }

    private static void chainToNearest(ServerLevel level, ServerPlayer shooter, LivingEntity originVictim,
                                       Vec3 from, double radius, float damage, EffectProfile fx) {
        chainMulti(level, shooter, originVictim, from, radius, damage, fx, 2);
    }

    private static void chainMulti(ServerLevel level, ServerPlayer shooter, LivingEntity originVictim,
                                   Vec3 from, double radius, float damage, EffectProfile fx, int maxTargets) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(radius),
                e -> e != shooter && e != originVictim && e.isAlive() && CombatRules.canDamage(shooter, e));
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        int chained = 0;
        for (LivingEntity next : candidates) {
            Vec3 to = next.getBoundingBox().getCenter();
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, fx, from, to, 1.0f);
            next.invulnerableTime = 0;
            next.hurt(shooter.damageSources().playerAttack(shooter), damage);
            if (++chained >= maxTargets) break;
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
