package com.jax.destiny2mc.cleanroom.ballistics;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.cleanroom.api.WeaponCombatHook;
import com.jax.destiny2mc.cleanroom.network.CleanroomPayloads;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.cleanroom.spec.ShotPattern;
import com.jax.destiny2mc.cleanroom.spec.SpreadStance;
import com.jax.destiny2mc.cleanroom.state.ShooterRuntimeState;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.tenno.TennoGunRegistration;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Clean-room shot vector assembly, instantaneous continuous energy beams (Nukor / Kuva Nukor /
 * Coldheart / Prometheus Lens / Ignis), dynamic bloom recovery, and projectile salvo emitter.
 */
public final class CleanroomBallistics {
    private static final ResourceKey<DamageType> TENNO_ROUND =
            ResourceKey.create(Registries.DAMAGE_TYPE, TennoGunRegistration.id("tenno_round"));

    private CleanroomBallistics() {}

    public static float stepDynamicBloomDeg(ShooterRuntimeState state, CleanroomGunProfile profile, float aimProgress, long nowMs) {
        long elapsedMs = Math.clamp(nowMs - state.lastBloomUpdateMs, 0L, 3000L);
        int recovery = (int) ((elapsedMs / 50.0f) * (65 + profile.stabilityRating()));
        int decayed = Math.max(0, state.dynamicBloomUnits - recovery);
        float bloomDeg = decayed * 0.001f * Mth.lerp(Math.clamp(aimProgress, 0.0f, 1.0f), 1.0f, 0.30f);

        int added = Math.max(15, (125 - profile.stabilityRating()) * 4);
        state.dynamicBloomUnits = Math.min(2600, decayed + added);
        state.lastBloomUpdateMs = nowMs;
        return bloomDeg;
    }

    public static void emitRound(
            ServerPlayer shooter,
            ItemStack stack,
            CleanroomGunProfile profile,
            ShooterRuntimeState state,
            float clampedPitch,
            float clampedYaw,
            float chargeRatio,
            float extraDamageMultiplier,
            boolean empoweredHoned
    ) {
        if (profile.fireMechanism() == FireMechanism.BEAM_CONTINUOUS) {
            emitContinuousBeam(shooter, stack, profile, state, clampedPitch, clampedYaw);
            return;
        }

        ServerLevel level = shooter.serverLevel();
        RandomSource rng = shooter.getRandom();
        float aim = state.aimProgress;
        SpreadStance stance = SpreadStance.resolve(shooter, aim);
        float baseSpreadDeg = profile.spreadFor(stance, aim);
        float bloomDeg = stepDynamicBloomDeg(state, profile, aim, System.nanoTime() / 1_000_000L);
        float totalSpreadDeg = Math.max(0.0f, baseSpreadDeg + bloomDeg);

        float jitterPitch = clampedPitch + (rng.nextFloat() - 0.5f) * totalSpreadDeg;
        float jitterYaw = clampedYaw + (rng.nextFloat() - 0.5f) * totalSpreadDeg;
        Vec3 forward = Vec3.directionFromRotation(jitterPitch, jitterYaw).normalize();
        Vec3 right = forward.cross(Math.abs(forward.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(forward).normalize();

        Vec3 eye = shooter.getEyePosition();
        int mainSign = shooter.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        double singleSideShift = mainSign * Mth.lerp(aim, 0.14, 0.0);
        double dualBarrelSpread = Mth.lerp(aim, 0.28, 0.19);
        double downShift = profile.dualWield() ? Mth.lerp(aim, -0.11, -0.075) : Mth.lerp(aim, -0.09, -0.03);

        Vec3 centerMuzzle = eye.add(up.scale(downShift)).add(forward.scale(0.42));
        Vec3 singleMuzzle = centerMuzzle.add(right.scale(singleSideShift));
        if (level.clip(new ClipContext(eye, singleMuzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)).getType() != HitResult.Type.MISS) {
            singleMuzzle = eye;
        }

        int alternatingDualSign = mainSign;
        if (profile.dualWield() && profile.shotPattern() != ShotPattern.TWIN_PARALLEL) {
            alternatingDualSign = state.dualBarrelSide * mainSign;
            state.dualBarrelSide = -state.dualBarrelSide;
        }

        int count = Math.max(1, profile.pelletsPerShot());
        float speedScale = profile.fireMechanism().name().startsWith("CHARGE")
                ? Mth.lerp(Math.clamp(chargeRatio, 0.35f, 1.0f), 0.68f, 1.0f)
                : 1.0f;
        float damageScale = (profile.fireMechanism() == FireMechanism.CHARGE_HOLD_RELEASE
                ? Mth.lerp(Math.clamp(chargeRatio, 0.35f, 1.0f), 0.55f, 1.0f)
                : 1.0f) * extraDamageMultiplier;

        double slope = Math.tan(Math.toRadians(Math.max(0.05f, profile.patternHalfAngleDeg())));
        for (int i = 0; i < count; i++) {
            Vec3 pelletOrigin = singleMuzzle;
            if (profile.dualWield() && profile.shotPattern() != ShotPattern.TWIN_PARALLEL) {
                Vec3 candidate = centerMuzzle.add(right.scale(alternatingDualSign * dualBarrelSpread));
                pelletOrigin = level.clip(new ClipContext(eye, candidate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)).getType() == HitResult.Type.MISS
                        ? candidate : eye;
            }
            Vec3 pelletDir = switch (profile.shotPattern()) {
                case SINGLE -> forward;
                case TWIN_PARALLEL -> {
                    double sign = (i % 2 == 0) ? mainSign : -mainSign;
                    if (profile.dualWield()) {
                        Vec3 candidate = centerMuzzle.add(right.scale(sign * dualBarrelSpread));
                        pelletOrigin = level.clip(new ClipContext(eye, candidate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)).getType() == HitResult.Type.MISS
                                ? candidate : eye;
                    } else {
                        pelletOrigin = singleMuzzle.add(right.scale(sign * 0.14));
                    }
                    yield forward;
                }
                case HORIZONTAL_FAN -> {
                    double frac = count == 1 ? 0.0 : (2.0 * i / (count - 1) - 1.0);
                    yield forward.add(right.scale(slope * frac)).normalize();
                }
                case CENTERED_RING -> {
                    if (i == 0) {
                        yield forward;
                    }
                    double theta = 2.0 * Math.PI * (i - 1) / Math.max(1, count - 1);
                    yield forward.add(right.scale(slope * Math.cos(theta))).add(up.scale(slope * Math.sin(theta))).normalize();
                }
                case DISK_CONE -> {
                    double theta = rng.nextDouble() * Math.PI * 2.0;
                    double rad = (i == 0 ? 0.18 : Math.sqrt(rng.nextDouble())) * Math.tan(Math.toRadians(Math.max(0.25f, totalSpreadDeg)));
                    yield forward.add(right.scale(rad * Math.cos(theta))).add(up.scale(rad * Math.sin(theta))).normalize();
                }
            };
            CleanroomBulletEntity.spawn(level, shooter, stack, profile, pelletOrigin, pelletDir,
                    speedScale, damageScale, i < 4, empoweredHoned);
        }
    }

    /**
     * Authoritative continuous beam solver for Nukor, Kuva Nukor, Ignis, Coldheart, and Prometheus Lens.
     * Never spawns discrete kinetic bullet tracers; local 1P continuous beam renders at full frame rate
     * via CleanroomBeamRenderer while 3P observers receive smooth elemental VoxelCue beams.
     */
    private static void emitContinuousBeam(
            ServerPlayer shooter,
            ItemStack stack,
            CleanroomGunProfile profile,
            ShooterRuntimeState state,
            float clampedPitch,
            float clampedYaw
    ) {
        ServerLevel level = shooter.serverLevel();
        Vec3 eye = shooter.getEyePosition();
        Vec3 forward = Vec3.directionFromRotation(clampedPitch, clampedYaw).normalize();
        Vec3 right = forward.cross(Math.abs(forward.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(forward).normalize();
        double sideShift = (shooter.getMainArm() == HumanoidArm.RIGHT ? 1 : -1) * Mth.lerp(state.aimProgress, 0.11, 0.0);
        Vec3 muzzle = eye.add(right.scale(sideShift)).add(up.scale(Mth.lerp(state.aimProgress, -0.09, -0.03))).add(forward.scale(0.38));

        double range = profile.effectiveRangeBlocks();
        Vec3 maxEnd = eye.add(forward.scale(range));
        BlockHitResult wallHit = level.clip(new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        Vec3 beamStop = wallHit.getType() != HitResult.Type.MISS ? wallHit.getLocation() : maxEnd;

        String path = profile.weaponId().getPath();
        boolean flameStream = path.startsWith("ignis");
        DamageSource src = buildBeamDamageSource(level, shooter);

        if (flameStream) {
            double maxDist = eye.distanceTo(beamStop);
            AABB coneBox = new AABB(eye, beamStop).inflate(2.4);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, coneBox,
                    v -> v != shooter && v.isAlive() && !v.isSpectator() && CombatRules.canDamage(shooter, v))) {
                Vec3 delta = victim.getBoundingBox().getCenter().subtract(eye);
                double along = delta.dot(forward);
                if (along < 0.0 || along > maxDist + 0.5) continue;
                if (delta.subtract(forward.scale(along)).length() > 0.60 + along * 0.18) continue;
                applyBeamDamage(level, shooter, stack, profile, victim, victim.getBoundingBox().getCenter(), profile.baseDamage(), false, src);
            }
            sendBeamCueToRemotePlayers(level, shooter, muzzle, beamStop, EffectProfile.SOLAR);
            return;
        }

        // Precision Microwave / Trace Beam (Nukor, Kuva Nukor, Coldheart, Prometheus Lens)
        LivingEntity hitEntity = null;
        Vec3 hitPoint = beamStop;
        boolean headshot = false;
        double bestDistSqr = eye.distanceToSqr(beamStop) + 1.0e-5;

        AABB sweep = new AABB(eye, beamStop).inflate(0.85);
        for (Entity cand : level.getEntities(shooter, sweep, e -> e != null && e.isPickable() && !e.isSpectator())) {
            Entity core = cand instanceof PartEntity<?> part ? part.getParent() : cand;
            if (!(core instanceof LivingEntity living) || !living.isAlive() || core == shooter) continue;
            if (!CombatRules.canDamage(shooter, living)) continue;
            AABB box = LagCompHitboxTracker.resolveTargetBounds(living, shooter, 0.20);
            Optional<Vec3> clip = box.contains(eye) ? Optional.of(eye) : box.clip(eye, beamStop);
            if (clip.isEmpty()) continue;
            double dSq = eye.distanceToSqr(clip.get());
            if (dSq < bestDistSqr) {
                bestDistSqr = dSq;
                hitEntity = living;
                hitPoint = clip.get();
                headshot = LagCompHitboxTracker.isWeakPointHit(living, hitPoint, box);
            }
        }

        EffectProfile fx = resolveBeamEffectProfile(path, profile.visualElement());
        sendBeamCueToRemotePlayers(level, shooter, muzzle, hitPoint, fx);

        if (hitEntity != null) {
            float dmg = profile.baseDamage() * (headshot ? profile.headshotMultiplier() : 1.0f);
            applyBeamDamage(level, shooter, stack, profile, hitEntity, hitPoint, dmg, headshot, src);

            // Kuva Nukor innate chain-beam: jumps to up to 2 nearby visible enemies
            if ("kuva_nukor".equals(path)) {
                Set<UUID> visited = new HashSet<>();
                visited.add(hitEntity.getUUID());
                LivingEntity prev = hitEntity;
                for (int hop = 1; hop <= 2; hop++) {
                    Vec3 origin = prev.getBoundingBox().getCenter();
                    final LivingEntity fromEnt = prev;
                    List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(origin, origin).inflate(5.5),
                            v -> v != shooter && v.isAlive() && !visited.contains(v.getUUID())
                                    && CombatRules.canDamage(shooter, v)
                                    && CombatRules.visible(fromEnt, origin, v));
                    if (nearby.isEmpty()) break;
                    nearby.sort(Comparator.comparingDouble(v -> v.distanceToSqr(origin)));
                    LivingEntity next = nearby.getFirst();
                    visited.add(next.getUUID());
                    Vec3 nextCenter = next.getBoundingBox().getCenter();
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, fx, origin, nextCenter, 1.0f);
                    float chainDmg = dmg * (hop == 1 ? 0.65f : 0.42f);
                    applyBeamDamage(level, shooter, stack, profile, next, nextCenter, chainDmg, false, src);
                    prev = next;
                }
            }
        }
    }

    private static void applyBeamDamage(
            ServerLevel level,
            ServerPlayer shooter,
            ItemStack stack,
            CleanroomGunProfile profile,
            LivingEntity victim,
            Vec3 point,
            float rawDamage,
            boolean headshot,
            DamageSource src
    ) {
        double dist = shooter.getEyePosition().distanceTo(point);
        float damage = WeaponCombatHook.Registry.active().modifyDamage(
                shooter, stack, profile, victim, rawDamage, headshot, dist);
        victim.invulnerableTime = 0;
        if (!victim.hurt(src, Math.max(0.05f, damage))) {
            return;
        }
        boolean killed = !victim.isAlive() || victim.isDeadOrDying();
        WeaponCombatHook.Registry.active().onEntityHit(level, shooter, stack, profile, victim, point, damage, headshot, killed);
        byte flags = (byte) ((headshot ? 1 : 0) | (killed ? 2 : 0));
        PacketDistributor.sendToPlayer(shooter, new CleanroomPayloads.HitConfirmPayload(
                damage, flags, (float) point.x, (float) point.y, (float) point.z));
    }

    private static EffectProfile resolveBeamEffectProfile(String path, int visualElem) {
        if (path.contains("nukor")) return EffectProfile.RESONANCE;
        return switch (visualElem) {
            case 1 -> EffectProfile.SOLAR;
            case 2 -> EffectProfile.ARC;
            case 3 -> EffectProfile.VOID;
            case 4 -> EffectProfile.STASIS;
            case 5 -> EffectProfile.STRAND;
            default -> EffectProfile.ARC;
        };
    }

    private static void sendBeamCueToRemotePlayers(ServerLevel level, ServerPlayer shooter, Vec3 from, Vec3 to, EffectProfile fx) {
        VoxelCue cue = new VoxelCue(level.dimension().location(), VoxelCue.Kind.TRACE, fx, from, to, 1.0f, level.random.nextInt());
        level.getChunkSource().chunkMap.getPlayers(new ChunkPos(shooter.blockPosition()), false).stream()
                .filter(other -> other.getId() != shooter.getId())
                .filter(other -> other.distanceToSqr(shooter) <= 96.0 * 96.0)
                .forEach(other -> PacketDistributor.sendToPlayer(other, cue));
    }

    private static DamageSource buildBeamDamageSource(ServerLevel level, ServerPlayer shooter) {
        Optional<Holder.Reference<DamageType>> tennoRound = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(TENNO_ROUND);
        if (tennoRound.isPresent()) {
            return new DamageSource(tennoRound.get(), shooter, shooter);
        }
        return shooter.damageSources().playerAttack(shooter);
    }
}
