package com.jax.destiny2mc.cleanroom.ballistics;

import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.ShotPattern;
import com.jax.destiny2mc.cleanroom.spec.SpreadStance;
import com.jax.destiny2mc.cleanroom.state.ShooterRuntimeState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Clean-room shot vector assembly, dynamic bloom recovery, and multi-pellet formationemitter.
 */
public final class CleanroomBallistics {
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
            float chargeRatio
    ) {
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
        double sideShift = (shooter.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1)
                * Mth.lerp(aim, 0.11, 0.0);
        double downShift = Mth.lerp(aim, -0.09, -0.03);
        Vec3 muzzle = eye.add(right.scale(sideShift)).add(up.scale(downShift)).add(forward.scale(0.38));
        if (level.clip(new ClipContext(eye, muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)).getType() != HitResult.Type.MISS) {
            muzzle = eye;
        }

        int count = Math.max(1, profile.pelletsPerShot());
        float speedScale = profile.fireMechanism().name().startsWith("CHARGE")
                ? Mth.lerp(Math.clamp(chargeRatio, 0.35f, 1.0f), 0.68f, 1.0f)
                : 1.0f;
        float damageScale = profile.fireMechanism() == com.jax.destiny2mc.cleanroom.spec.FireMechanism.CHARGE_HOLD_RELEASE
                ? Mth.lerp(Math.clamp(chargeRatio, 0.35f, 1.0f), 0.55f, 1.0f)
                : 1.0f;

        double slope = Math.tan(Math.toRadians(Math.max(0.05f, profile.patternHalfAngleDeg())));
        for (int i = 0; i < count; i++) {
            Vec3 pelletOrigin = muzzle;
            Vec3 pelletDir = switch (profile.shotPattern()) {
                case SINGLE -> forward;
                case TWIN_PARALLEL -> {
                    double sign = (i % 2 == 0) ? 1.0 : -1.0;
                    pelletOrigin = muzzle.add(right.scale(sign * 0.14));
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
            CleanroomBulletEntity.spawn(level, shooter, stack, profile, pelletOrigin, pelletDir, speedScale, damageScale, i < 4);
        }
    }
}
