package com.jax.destiny2mc.cleanroom.spec;

import com.jax.destiny2mc.ageless.WeaponProgram;
import com.jax.destiny2mc.ageless.WeaponPrograms;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.marathon.MarathonWeapons;
import com.jax.destiny2mc.progression.FoulingAndAcoustics;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import com.jax.destiny2mc.tenno.TennoGunStats;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;

/**
 * Pure common-side adapter mapping DestinyGunItem (Destiny + Marathon weapons + WeaponPrograms + 6-socket perks)
 * and TennoGunItem (27 weapons + Warframe WeaponMods) into CleanroomGunProfile without touching
 * any net.minecraft.client.* classes.
 */
public final class CleanroomProfileResolver {
    private CleanroomProfileResolver() {}

    public static boolean isCleanroomGun(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof DestinyGunItem || stack.getItem() instanceof TennoGunItem);
    }

    public static CleanroomGunProfile resolve(ItemStack stack, Player holder) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof DestinyGunItem destinyGun) {
            long gameTick = holder != null ? holder.level().getGameTime() : 0L;
            boolean clientSide = holder != null && holder.level().isClientSide();
            return fromDestiny(stack, destinyGun.spec, gameTick, clientSide);
        }
        if (stack.getItem() instanceof TennoGunItem tennoGun) {
            return fromTenno(stack, tennoGun.profile(), holder);
        }
        return null;
    }

    public static CleanroomGunProfile fromDestiny(ItemStack stack, WeaponSpec spec, long gameTick, boolean clientSide) {
        WeaponProgram prog = MarathonWeapons.isMarathon(spec) ? null : (clientSide ? WeaponPrograms.client(spec) : WeaponPrograms.server(spec));

        int magCap = WeaponPerkRegistry.getEffectiveMagSize(stack, spec);
        int reloadTicks = WeaponPerkRegistry.getEffectiveReloadTicks(stack, spec, gameTick);
        float effRange = WeaponPerkRegistry.getEffectiveRange(stack, spec, gameTick);
        float hipSpread = WeaponPerkRegistry.getEffectiveSpread(stack, spec, 0, gameTick);
        float adsSpread = WeaponPerkRegistry.getEffectiveSpread(stack, spec, 1, gameTick);
        float pitchMult = WeaponPerkRegistry.getRecoilPitchMult(stack, spec);
        float yawMult = WeaponPerkRegistry.getRecoilYawMult(stack, spec);

        FireMechanism fireMech;
        int rpm = Math.max(30, spec.rpm);
        int maxSpinnerRpm = rpm;
        int burstCount = Math.max(1, spec.burstCount);
        int burstRpm = Math.max(rpm, 540);
        long burstMinMs = Math.max(120L, Math.round(spec.fireDelayTicks * 50.0f));
        int salvoCount = 1;
        long salvoSpacingMs = 0L;
        long chargeMs = 0L;
        float chargeThreshold = 1.0f;
        float chargeDecay = 0.08f;

        FeedMechanism feed = (spec.perkId == 17) ? FeedMechanism.CAPACITOR : FeedMechanism.MAGAZINE;
        long capRechargeMs = (spec.perkId == 17) ? 4000L : 0L;
        long capDelayMs = (spec.perkId == 17) ? 4000L : 0L;

        int pellets = Math.max(1, spec.pellets);
        ShotPattern pattern = pellets > 1 ? ShotPattern.DISK_CONE : ShotPattern.SINGLE;
        float patternAngle = hipSpread;
        int pierce = (spec.perkId == 12 || spec.perkId == 27 || spec.index == 44) ? 3 : 1;
        float speedBpt = switch (spec.archetype) {
            case 2, 5 -> 7.5f;
            case 3 -> 4.8f;
            case 4 -> 3.6f;
            case 7 -> 2.15f;
            case 8 -> 1.75f;
            case 9 -> 3.8f;
            default -> 5.8f;
        };
        float gravity = switch (spec.archetype) {
            case 8 -> 0.042f;
            case 9 -> 0.015f;
            case 7 -> 0.0025f;
            default -> 0.0025f;
        };

        float explosionRadius = resolveDestinyExplosionRadius(stack, spec);
        float splashRatio = resolveDestinySplashRatio(spec, explosionRadius);
        float baseDmg = spec.baseDamage * (prog != null ? prog.damageScale() : 1.0f);
        float critMult = spec.critMult;

        if (prog != null) {
            if (prog.feed() == WeaponProgram.Feed.CAPACITOR) {
                feed = FeedMechanism.CAPACITOR;
                capRechargeMs = prog.rechargeTicks() * 50L;
                capDelayMs = capRechargeMs;
            }
            burstCount = prog.burst();
            burstRpm = burstCount > 1 ? Math.max(120, Math.round(60_000.0f / (prog.interval() * 50.0f))) : rpm;
            burstMinMs = prog.cooldown() * 50L;
            rpm = Math.max(30, Math.round(60_000.0f / (prog.cooldown() * 50.0f)));
            pellets = prog.count();
            pierce = prog.pierce();
            patternAngle = prog.angle() > 0.0f ? prog.angle() : hipSpread;
            pattern = switch (prog.pattern()) {
                case FAN -> ShotPattern.HORIZONTAL_FAN;
                case RING -> ShotPattern.CENTERED_RING;
                case CONE -> pellets > 1 ? ShotPattern.DISK_CONE : ShotPattern.SINGLE;
            };
            if (prog.delivery() == WeaponProgram.Delivery.PROJECTILE) {
                speedBpt = Math.max(0.6f, prog.speed() * 1.35f);
                gravity = (prog.flight() == WeaponProgram.Flight.LOB || prog.flight() == WeaponProgram.Flight.BLIGHT)
                        ? 0.042f
                        : (prog.flight() == WeaponProgram.Flight.ARROW ? 0.015f : 0.002f);
            }
            if (prog.radius() > 0.0f) {
                explosionRadius = Math.max(explosionRadius, prog.radius() * 1.15f);
                if (splashRatio <= 0.0f) {
                    splashRatio = 0.75f;
                }
            }
            fireMech = switch (prog.trigger()) {
                case CHARGE -> {
                    chargeMs = prog.chargeTicks() * 50L;
                    if (spec.id.equals("telesto")) {
                        salvoCount = 1;
                    }
                    yield FireMechanism.CHARGE_AUTO;
                }
                case RELEASE -> {
                    chargeMs = prog.chargeTicks() * 50L;
                    chargeThreshold = 0.45f;
                    yield FireMechanism.CHARGE_HOLD_RELEASE;
                }
                case AUTOMATIC -> burstCount > 1 ? FireMechanism.BURST : FireMechanism.AUTO;
                case PRESS -> burstCount > 1 ? FireMechanism.BURST : FireMechanism.SEMI;
            };
        } else if (spec.archetype == 4) {
            fireMech = FireMechanism.CHARGE_AUTO;
            chargeMs = switch (spec.index) {
                case 40 -> 900L;
                case 41 -> 1000L;
                case 42 -> 900L;
                case 43 -> 500L;
                default -> 800L;
            };
            salvoCount = (spec.index == 41) ? 1 : 7;
            salvoSpacingMs = 18L;
            burstMinMs = 400L;
        } else if (spec.archetype == 5) {
            fireMech = FireMechanism.CHARGE_AUTO;
            chargeMs = (spec.index == 44) ? 1100L : 600L;
            burstMinMs = 450L;
        } else if (spec.archetype == 6) {
            fireMech = FireMechanism.BEAM_CONTINUOUS;
            rpm = 600;
        } else if (spec.archetype == 9) {
            fireMech = FireMechanism.CHARGE_HOLD_RELEASE;
            chargeMs = 800L;
            chargeThreshold = 0.375f;
            chargeDecay = 0.14f;
        } else if (spec.perkId == 9) {
            fireMech = FireMechanism.SPINNER_AUTO;
            maxSpinnerRpm = 900;
        } else if (burstCount > 1) {
            fireMech = FireMechanism.BURST;
            burstRpm = 900;
            burstMinMs = Math.max(160L, Math.round(spec.fireDelayTicks * 50.0f));
        } else {
            fireMech = spec.fullAuto ? FireMechanism.AUTO : FireMechanism.SEMI;
        }

        if (spec.index == 49) {
            pellets = 2;
            pattern = ShotPattern.TWIN_PARALLEL;
        }

        boolean sniperOptic = isDestinyScopedSniper(spec);
        float opticalMag = resolveDestinyMagnification(spec);

        // =====================================================================
        // MARATHON (TAU CETI IV) GAME-ACCURATE FIRING MECHANICS & DUAL MODES
        // Evaluated identically on Client & Server via synced ItemStack state.
        // =====================================================================
        if (MarathonWeapons.isMarathon(spec)) {
            GunStateComponent gs = stack != null ? stack.get(CleanroomRegistries.GUN_STATE.get()) : null;
            boolean alt = gs != null && gs.altModeFlag() > 0;
            boolean r20 = stack != null && ProgressionComponents.isExoticAwakened(stack);

            switch (spec.id) {
                case "ce_tactical_sidearm" -> {
                    fireMech = FireMechanism.SEMI;
                    rpm = 300;
                    opticalMag = 1.15f;
                }
                case "overrun_ar" -> {
                    // Adaptive Mag: Hold [R] toggles 720 RPM Full-Auto <-> 3-Round Precision Burst
                    if (alt) {
                        fireMech = FireMechanism.BURST;
                        burstCount = 3;
                        burstRpm = 840;
                        burstMinMs = 210L;
                        rpm = 480;
                        adsSpread *= 0.72f;
                    } else {
                        fireMech = FireMechanism.AUTO;
                        burstCount = 1;
                        rpm = 720;
                    }
                    opticalMag = 1.20f;
                }
                case "copperhead_rf" -> {
                    // Triple Barrel: Hold [R] toggles 900 RPM Rapid Stream <-> 3-Pellet Horizontal Fan
                    if (alt) {
                        fireMech = FireMechanism.AUTO;
                        rpm = 480;
                        pellets = 3;
                        pattern = ShotPattern.HORIZONTAL_FAN;
                        patternAngle = 2.6f;
                        baseDmg *= 0.48f; // 1.44x total when all 3 fan rounds connect
                    } else {
                        fireMech = FireMechanism.AUTO;
                        rpm = 900;
                        pellets = 1;
                        pattern = ShotPattern.SINGLE;
                    }
                    opticalMag = 1.15f;
                }
                case "misriah_2442" -> {
                    // Full-Auto Selector: Hold [R] toggles 68 RPM Tight-Choke Pump <-> 120 RPM Full-Auto Slam-Fire
                    pellets = 8;
                    pattern = ShotPattern.DISK_CONE;
                    if (alt) {
                        fireMech = FireMechanism.AUTO;
                        rpm = 120;
                        hipSpread = Math.max(hipSpread, 3.6f);
                        adsSpread = Math.max(adsSpread, 2.2f);
                        patternAngle = 3.6f;
                        baseDmg *= 0.85f;
                    } else {
                        fireMech = FireMechanism.SEMI;
                        rpm = 68;
                        patternAngle = 2.4f;
                    }
                    opticalMag = 1.12f;
                }
                case "m77_assault_rifle" -> {
                    // Built-in Flip Scope: Hold [R] toggles 1.2x Assault (540 RPM) <-> 2.4x Scoped Precision (360 RPM, +28% dmg)
                    fireMech = FireMechanism.AUTO;
                    if (alt) {
                        rpm = 360;
                        opticalMag = 2.40f;
                        baseDmg *= 1.28f;
                        effRange *= 1.22f;
                        adsSpread *= 0.40f;
                    } else {
                        rpm = 540;
                        opticalMag = 1.22f;
                    }
                }
                case "impact_har" -> {
                    fireMech = FireMechanism.AUTO;
                    rpm = 360;
                    opticalMag = 1.25f;
                }
                case "bully_smg" -> {
                    // Rodeo Mag: sustained trigger hold ramps fire rate from 540 -> 780 RPM
                    fireMech = FireMechanism.SPINNER_AUTO;
                    rpm = 540;
                    maxSpinnerRpm = 780;
                    opticalMag = 1.15f;
                }
                case "magnum_mc" -> {
                    fireMech = FireMechanism.SEMI;
                    rpm = 150;
                    opticalMag = 1.45f;
                }
                case "wstr_combat_shotgun" -> {
                    // MIPS Slug Converter: Hold [R] toggles 9-pellet Buckshot <-> High-Crit Mid-Range Single Slug
                    fireMech = FireMechanism.SEMI;
                    rpm = 120;
                    if (alt) {
                        pellets = 1;
                        pattern = ShotPattern.SINGLE;
                        baseDmg = 16.5f;
                        critMult = 1.85f;
                        effRange = Math.max(effRange, 34.0f);
                        hipSpread = 1.15f;
                        adsSpread = 0.05f;
                        patternAngle = 0.05f;
                    } else {
                        pellets = 9;
                        pattern = ShotPattern.DISK_CONE;
                        patternAngle = 4.2f;
                    }
                    opticalMag = 1.12f;
                }
                case "repeater_hpr" -> {
                    // Lever Overhaul Interface: consecutive hits accelerate lever cycling 100 -> 150 RPM
                    fireMech = FireMechanism.SEMI;
                    int stk = (stack != null && GunDataHelper.getLong(stack, "mr_lever_until") > gameTick)
                            ? Math.min(3, GunDataHelper.getInt(stack, "mr_lever_stk", 0)) : 0;
                    rpm = 100 + stk * 17;
                    opticalMag = 1.28f;
                }
                case "longshot" -> {
                    // Kingmaker Mag: precision headshots stack RoF up to 3x (72 -> 115 RPM) + 4.0x Sniper Optic
                    fireMech = FireMechanism.SEMI;
                    int stk = (stack != null && GunDataHelper.getLong(stack, "mr_king_until") > gameTick)
                            ? Math.min(3, GunDataHelper.getInt(stack, "mr_king_stk", 0)) : 0;
                    rpm = 72 + stk * 14;
                    sniperOptic = true;
                    opticalMag = 4.0f;
                    pierce = 2;
                    speedBpt = 8.8f;
                }
                case "conquest_lmg" -> {
                    // Ramping belt-fed LMG: 450 -> 680 RPM + Foundation Bracing crouch accuracy
                    fireMech = FireMechanism.SPINNER_AUTO;
                    rpm = 450;
                    maxSpinnerRpm = 680;
                    opticalMag = 1.22f;
                }
                case "stryder_m1t" -> {
                    fireMech = FireMechanism.SEMI;
                    rpm = 200;
                    opticalMag = 1.45f;
                }
                case "v00_zeus_rg" -> {
                    // Twin-Rail Auto-Discharge: charges twin coils and auto-fires piercing Arc rail slug
                    fireMech = FireMechanism.CHARGE_AUTO;
                    chargeMs = 820L;
                    burstMinMs = 380L;
                    pierce = 4;
                    speedBpt = 9.5f;
                    gravity = 0.0f;
                    opticalMag = 2.05f;
                }
                case "v85_circuit_breaker" -> {
                    // 3-Stage Charged Heavy Volt Shotgun: fixed 8-pellet ring, tap or hold-and-release
                    fireMech = FireMechanism.CHARGE_HOLD_RELEASE;
                    chargeMs = 850L;
                    chargeThreshold = 0.05f;
                    chargeDecay = 0.12f;
                    pellets = 8;
                    pattern = ShotPattern.CENTERED_RING;
                    patternAngle = 1.7f;
                    hipSpread = 1.7f;
                    adsSpread = 1.15f;
                    opticalMag = 1.15f;
                }
                case "biotoxic_disinjector" -> {
                    // Self-recharging 30-unit Hyphatic Gel Bio-Sac; Hold [R] toggles Corrosive Beam <-> Bio-Grenade Mortar
                    feed = FeedMechanism.CAPACITOR;
                    capRechargeMs = 140L;
                    capDelayMs = 1400L;
                    if (alt) {
                        fireMech = FireMechanism.SEMI;
                        rpm = 90;
                        baseDmg = spec.baseDamage * 4.6f;
                        speedBpt = 1.65f;
                        gravity = 0.042f;
                        explosionRadius = 3.4f;
                        splashRatio = 0.85f;
                        hipSpread = 0.9f;
                        adsSpread = 0.15f;
                    } else {
                        fireMech = FireMechanism.BEAM_CONTINUOUS;
                        rpm = 600;
                        hipSpread = 0.25f;
                        adsSpread = 0.02f;
                    }
                    opticalMag = 1.20f;
                }
                default -> {}
            }
        }

        BoltMechanism bolt = resolveDestinyBolt(spec, feed);
        if (fireMech == FireMechanism.BEAM_CONTINUOUS) {
            bolt = BoltMechanism.OPEN_BOLT;
        }

        float foulReload = FoulingAndAcoustics.reloadDurationMultiplier(stack);
        long emptyFinishMs = Math.round(Math.max(350L, reloadTicks * 50L) * foulReload);
        long emptyFeedMs = Math.round(emptyFinishMs * 0.76f);
        long tacticalFinishMs = Math.max(280L, Math.round(emptyFinishMs * 0.82f));
        long tacticalFeedMs = Math.round(tacticalFinishMs * 0.76f);

        float aimTimeS = switch (spec.archetype) {
            case 1 -> spec.rpm >= 200 ? 0.15f : 0.19f;
            case 2, 5 -> sniperOptic ? 0.28f : 0.22f;
            case 7, 8 -> 0.30f;
            default -> spec.magSize >= 48 ? 0.27f : (spec.range <= 48.0f ? 0.16f : 0.21f);
        };
        long drawMs = switch (spec.archetype) {
            case 1 -> 240L;
            case 2, 5, 7 -> 460L;
            case 3, 4, 8 -> 380L;
            default -> spec.magSize >= 48 ? 480L : 320L;
        };
        long putAwayMs = Math.round(drawMs * 0.85f);
        float sprintRecS = (spec.archetype == 1 || spec.range <= 48.0f) ? 0.14f : 0.20f;

        EnumMap<SpreadStance, Float> spread = new EnumMap<>(SpreadStance.class);
        spread.put(SpreadStance.STAND, hipSpread);
        spread.put(SpreadStance.MOVE, hipSpread * 1.28f);
        spread.put(SpreadStance.CROUCH, "conquest_lmg".equals(spec.id) ? hipSpread * 0.38f : hipSpread * 0.76f);
        spread.put(SpreadStance.PRONE, hipSpread * 0.58f);
        spread.put(SpreadStance.AIM, adsSpread);
        spread.put(SpreadStance.AIRBORNE, hipSpread * 1.65f);

        RecoilEnvelope recoil = RecoilEnvelope.fromPitchYaw(
                spec.recoilPitch * pitchMult,
                spec.recoilYaw * yawMult,
                WeaponSpec.getRecoilYawTendency(spec),
                WeaponSpec.getStabilityDamping(spec)
        );

        boolean infiniteRes = !spec.usesSpecialAmmo && feed == FeedMechanism.MAGAZINE;
        int defaultRes = !spec.usesSpecialAmmo ? 999 : (spec.archetype == 6 ? 300 : spec.archetype == 7 ? 6 : 24);
        boolean holdR = MarathonWeapons.HOLD_R_IDS.contains(spec.id)
                || (spec.perkId == 5 || spec.perkId == 20 || spec.perkId == 36
                || "cerberus_plus_1".equals(spec.id) || "forerunner".equals(spec.id)
                || "murmur".equals(spec.id) || "chroniton_trace_carbine".equals(spec.id));
        boolean silentDestiny = WeaponTierClassifier.SILENT_ZERO_ACOUSTIC_IDS.contains(spec.id);

        boolean destinyDual = "first_and_last".equals(spec.id);
        if ("buried_bloodline".equals(spec.id)) { pellets = 2; pattern = ShotPattern.TWIN_PARALLEL; }
        if ("dera".equals(spec.id)) { recoil = RecoilEnvelope.fromPitchYaw(0.15f, 0.05f, 0.0f, 0.92f); }
        return new CleanroomGunProfile(
                ResourceLocation.fromNamespaceAndPath("destiny2mc", spec.id),
                spec.archetype,
                false,
                destinyDual,
                fireMech,
                bolt,
                feed,
                rpm,
                maxSpinnerRpm,
                burstCount,
                burstRpm,
                burstMinMs,
                salvoCount,
                salvoSpacingMs,
                chargeMs,
                chargeThreshold,
                chargeDecay,
                magCap,
                defaultRes,
                infiniteRes,
                capRechargeMs,
                capDelayMs,
                tacticalFeedMs,
                tacticalFinishMs,
                emptyFeedMs,
                emptyFinishMs,
                0L,
                0L,
                sniperOptic,
                false,
                drawMs,
                putAwayMs,
                aimTimeS,
                sprintRecS,
                opticalMag,
                baseDmg,
                critMult,
                effRange,
                speedBpt,
                gravity,
                0.01f,
                pierce,
                pellets,
                pattern,
                patternAngle,
                explosionRadius,
                splashRatio,
                spec.element,
                spread,
                spec.stability,
                recoil,
                silentDestiny ? 0 : (sniperOptic || spec.archetype == 7 ? 112 : WeaponTierClassifier.baseAcousticRadius(stack)),
                silentDestiny,
                holdR
        );
    }

    public static CleanroomGunProfile fromTenno(ItemStack stack, TennoGunSpec spec, Player holder) {
        TennoGunStats stats = holder != null ? TennoGunStats.of(holder, stack) : null;
        int magCap = stats != null ? stats.magazine() : spec.magazine();
        int delayTicks = Math.max(1, spec.delay());
        double rateFactor = stats != null ? stats.rateFactor() : 1.0;
        int rpm = Math.clamp((int) Math.round((1200.0 / delayTicks) * rateFactor), 30, 1200);
        int maxSpinRpm = spec.family == TennoGunSpec.Family.SOMA
                ? Math.clamp((int) Math.round(600.0 * rateFactor), rpm, 1200)
                : rpm;
        if (spec.family == TennoGunSpec.Family.SOMA) {
            rpm = Math.max(150, (int) Math.round(200.0 * rateFactor));
        }

        FireMechanism fireMech = switch (spec.family) {
            case BURST, PERIGALE -> FireMechanism.BURST;
            case FLAME, MICROWAVE, AMPREX, PHANTASMA -> FireMechanism.BEAM_CONTINUOUS;
            case BOW, EPITAPH -> FireMechanism.CHARGE_HOLD_RELEASE;
            case SOMA -> FireMechanism.SPINNER_AUTO;
            default -> spec.automatic() ? FireMechanism.AUTO : FireMechanism.SEMI;
        };
        int burstCount = spec.family == TennoGunSpec.Family.BURST ? 3
                : (spec.family == TennoGunSpec.Family.PERIGALE ? 4 : 1);
        int burstRpm = Math.max(rpm, (int) Math.round(600.0 * rateFactor));
        long burstMinMs = Math.max(120L, Math.round((delayTicks / rateFactor) * 50.0));

        FeedMechanism feed = (spec.family == TennoGunSpec.Family.BUBONICO || spec == TennoGunSpec.NATARUK)
                ? FeedMechanism.CAPACITOR : FeedMechanism.MAGAZINE;
        long capRechargeMs = spec == TennoGunSpec.CODA_BUBONICO ? 100L : 150L;
        long capDelayMs = stats != null ? stats.rechargeTicks(30) * 50L : 1500L;

        int reloadTicks = stats != null ? stats.reloadTicks() : Math.max(10, spec.reloadTicks());
        float foulReloadTenno = FoulingAndAcoustics.reloadDurationMultiplier(stack);
        long emptyFinishMs = Math.round(Math.max(250L, reloadTicks * 50L) * foulReloadTenno);
        long emptyFeedMs = Math.round(emptyFinishMs * 0.75f);
        long tacFinishMs = Math.max(220L, Math.round(emptyFinishMs * 0.84f));
        long tacFeedMs = Math.round(tacFinishMs * 0.75f);

        int pellets = switch (spec.family) {
            case BRAKK -> 10;
            case STRUN -> 8;
            case CEDO, PHANTASMA -> 6;
            case BUBONICO -> 7;
            case TWINS -> 2;
            default -> 1;
        };
        ShotPattern pattern = spec.family == TennoGunSpec.Family.TWINS
                ? ShotPattern.TWIN_PARALLEL
                : (pellets > 1 ? ShotPattern.DISK_CONE : ShotPattern.SINGLE);
        float hipSpread = fireMech == FireMechanism.BEAM_CONTINUOUS ? 0.0f
                : (pellets > 1 ? 4.4f : (spec.dual() || spec.family == TennoGunSpec.Family.GRAKATA ? 2.2f : 1.0f));
        float adsSpread = fireMech == FireMechanism.BEAM_CONTINUOUS ? 0.0f
                : (pellets > 1 ? 2.4f : 0.08f);

        EnumMap<SpreadStance, Float> spread = new EnumMap<>(SpreadStance.class);
        spread.put(SpreadStance.STAND, hipSpread);
        spread.put(SpreadStance.MOVE, hipSpread * 1.25f);
        spread.put(SpreadStance.CROUCH, hipSpread * 0.75f);
        spread.put(SpreadStance.PRONE, hipSpread * 0.55f);
        spread.put(SpreadStance.AIM, adsSpread);
        spread.put(SpreadStance.AIRBORNE, hipSpread * 1.55f);

        boolean sniper = spec.family == TennoGunSpec.Family.PERIGALE;
        float mag = sniper ? 4.4f : 1.32f;
        float dmg = stats != null ? stats.damage() : spec.damage();
        float critMult = switch (spec.family) {
            case AX, VESPER -> 2.0f;
            case SOMA -> 1.9f;
            default -> 1.4f;
        };
        boolean suppressed = spec.family == TennoGunSpec.Family.VESPER || WeaponTierClassifier.SILENT_ZERO_ACOUSTIC_IDS.contains(spec.id());

        float explosionRadius = spec.family == TennoGunSpec.Family.TORID ? 3.2f : 0.0f;
        float splashRatio = explosionRadius > 0.0f ? 0.80f : 0.0f;
        int visualElem = switch (spec.family) {
            case FLAME, MICROWAVE -> 1;
            case AKSONDOL -> 4;
            case BUBONICO, TORID -> 5;
            default -> 0;
        };

        RecoilEnvelope recoil = RecoilEnvelope.fromPitchYaw(
                fireMech == FireMechanism.BEAM_CONTINUOUS ? 0.12f : (sniper ? 3.2f : (pellets > 1 ? 2.6f : 1.35f)),
                fireMech == FireMechanism.BEAM_CONTINUOUS ? 0.06f : (spec.dual() ? 0.55f : 0.36f),
                0.0f,
                0.78f
        );

        return new CleanroomGunProfile(
                ResourceLocation.fromNamespaceAndPath("destiny2mc", spec.id()),
                sniper ? 2 : (spec.family == TennoGunSpec.Family.TORID ? 8 : (fireMech == FireMechanism.BEAM_CONTINUOUS ? 6 : (pellets > 1 ? 3 : 0))),
                true,
                spec.dual(),
                fireMech,
                (feed == FeedMechanism.CAPACITOR || fireMech == FireMechanism.BEAM_CONTINUOUS)
                        ? BoltMechanism.OPEN_BOLT : BoltMechanism.CLOSED_BOLT,
                feed,
                rpm,
                maxSpinRpm,
                burstCount,
                burstRpm,
                burstMinMs,
                1,
                0L,
                (spec.family == TennoGunSpec.Family.BOW ? 750L : (spec.family == TennoGunSpec.Family.EPITAPH ? 600L : 0L)),
                (spec.family == TennoGunSpec.Family.EPITAPH ? 0.12f : 0.35f),
                0.10f,
                magCap,
                999,
                true,
                capRechargeMs,
                capDelayMs,
                tacFeedMs,
                tacFinishMs,
                emptyFeedMs,
                emptyFinishMs,
                0L,
                0L,
                sniper,
                false,
                spec.dual() ? 220L : 300L,
                250L,
                sniper ? 0.26f : 0.18f,
                0.15f,
                mag,
                dmg,
                critMult,
                spec.range(),
                spec.family == TennoGunSpec.Family.TORID ? 1.6f : (spec.family == TennoGunSpec.Family.KUNAI ? 3.2f : (spec == TennoGunSpec.NATARUK ? 8.5f : 5.8f)),
                spec.family == TennoGunSpec.Family.TORID ? 0.042f : (spec.family == TennoGunSpec.Family.KUNAI ? 0.022f : (spec == TennoGunSpec.MK1_PARIS ? 0.014f : (spec == TennoGunSpec.NATARUK ? 0.0f : 0.002f))),
                0.01f,
                (spec == TennoGunSpec.NATARUK ? 8 : 1),
                pellets,
                pattern,
                hipSpread,
                explosionRadius,
                splashRatio,
                visualElem,
                spread,
                72,
                recoil,
                WeaponTierClassifier.SILENT_ZERO_ACOUSTIC_IDS.contains(spec.id()) ? 0 : (suppressed ? 16 : WeaponTierClassifier.baseAcousticRadius(stack)),
                suppressed,
                false
        );
    }

    private static float resolveDestinyExplosionRadius(ItemStack stack, WeaponSpec spec) {
        if (spec.index == 48) return 4.5f; // Gjallarhorn
        if (spec.index == 49) return 3.6f; // Two-Tailed Fox
        if (spec.archetype == 7) return 4.0f; // Rocket Launchers
        if (spec.index == 50 || spec.index == 54 || spec.archetype == 8) return 2.8f; // Witherhoard, Hive Boomer, Grenade Launchers
        if (spec.index == 41) return 3.2f; // Jotunn
        if (spec.index == 40) return 1.8f; // Telesto bolts
        boolean innateExplosiveRounds = (spec.perkId == 4 || spec.perkId == 23 || spec.perkId == 37);
        boolean socketExplosive = stack != null && (WeaponPerkRegistry.getActivePerk(stack, spec, 1) == 206
                || WeaponPerkRegistry.getActivePerk(stack, spec, 3) == 405);
        if (innateExplosiveRounds || socketExplosive) {
            return 2.4f;
        }
        return 0.0f;
    }

    private static float resolveDestinySplashRatio(WeaponSpec spec, float radius) {
        if (radius <= 0.0f) return 0.0f;
        if (spec.archetype == 7) return 0.85f;
        if (spec.archetype == 8 || spec.index == 41) return 0.78f;
        if (spec.index == 40) return 0.65f;
        return 0.45f;
    }

    private static BoltMechanism resolveDestinyBolt(WeaponSpec spec, FeedMechanism feed) {
        if (feed == FeedMechanism.CAPACITOR || spec.archetype == 4 || spec.archetype == 6
                || spec.archetype == 7 || spec.archetype == 9 || spec.magSize >= 48) {
            return BoltMechanism.OPEN_BOLT;
        }
        return BoltMechanism.CLOSED_BOLT;
    }

    private static boolean isDestinyScopedSniper(WeaponSpec spec) {
        return switch (spec.id) {
            case "izanagis_burden", "cloudstrike", "whisper_of_the_worm",
                 "darci", "ice_breaker", "praedyths_revenge", "wire_rifle",
                 "ex_machina", "critical_anomaly", "longshot" -> true;
            default -> false;
        };
    }

    private static float resolveDestinyMagnification(WeaponSpec spec) {
        return switch (spec.id) {
            case "whisper_of_the_worm" -> 5.8f;
            case "izanagis_burden" -> 5.0f;
            case "ice_breaker" -> 4.8f;
            case "darci" -> 4.6f;
            case "cloudstrike" -> 4.5f;
            case "praedyths_revenge" -> 4.2f;
            case "longshot" -> 4.0f;
            case "wire_rifle" -> 3.6f;
            default -> 1.0f / Math.clamp(spec.fovZoom, 0.25f, 0.95f);
        };
    }
}
