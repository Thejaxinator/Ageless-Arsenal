package com.jax.destiny2mc.tenno.parkour;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ParkourPhysics {
    public static final EntityDimensions SLIDE_DIMENSIONS = EntityDimensions.scalable(0.6f, 0.9f).withEyeHeight(0.7f);
    public static final double SLIDE_CARRY = 0.5;
    public static final double WALL_JUMP_PUSH = 0.25;
    public static final double WALL_JUMP_MIN_VERTICAL = 0.4;
    private static final double VALIDATION_SLACK = 0.1;
    private static final double WALL_MIN_HEIGHT = 0.6;
    private static final double WALL_PROBE = 0.1;

    private ParkourPhysics() {
    }

    public static Vec3 launchVelocity(float yRot, float xRot, double speed, double minVertical) {
        float pitch = xRot > 0.0f ? -xRot * 0.9f : xRot;
        Vec3 velocity = Vec3.directionFromRotation(pitch, yRot).scale(speed);
        return velocity.y < minVertical ? new Vec3(velocity.x, minVertical, velocity.z) : velocity;
    }

    public static boolean canManeuver(Player player) {
        return !player.isSpectator()
                && !player.getAbilities().flying
                && !player.isFallFlying()
                && !player.isPassenger()
                && !player.isInWater()
                && !player.isInLava()
                && !player.isSleeping();
    }

    public static double maxReportedSpeed(Maneuver maneuver) {
        double launch = ParkourConfig.launchSpeed() + ParkourConfig.minVerticalSpeed();
        return VALIDATION_SLACK + switch (maneuver) {
            case BULLET_JUMP -> launch + ParkourConfig.slideSpeed() * SLIDE_CARRY;
            case DOUBLE_JUMP -> ParkourConfig.doubleJumpSpeed() + launch;
            case WALL_JUMP -> ParkourConfig.wallJumpSpeed() + WALL_JUMP_PUSH + WALL_JUMP_MIN_VERTICAL;
        };
    }

    @Nullable
    public static Vec3 wallNormal(Player player, Vec3 facing) {
        AABB box = player.getBoundingBox();
        AABB body = new AABB(box.minX, box.minY + WALL_MIN_HEIGHT, box.minZ, box.maxX, box.maxY, box.maxZ);
        Vec3 best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (player.level().noCollision(player, body.move(side.getStepX() * WALL_PROBE, 0.0, side.getStepZ() * WALL_PROBE))) {
                continue;
            }
            Vec3 normal = new Vec3(-side.getStepX(), 0.0, -side.getStepZ());
            double score = -normal.dot(facing);
            if (score > bestScore) {
                bestScore = score;
                best = normal;
            }
        }
        return best;
    }

    public static double ledgeHeight(Player player, Vec3 into, double reach) {
        AABB box = player.getBoundingBox();
        for (double h = WALL_MIN_HEIGHT; h <= reach; h += 0.1) {
            AABB raised = box.move(0.0, h, 0.0);
            if (!player.level().noCollision(player, raised)) {
                return Double.NaN;
            }
            AABB onLedge = raised.move(into.x * 0.5, 0.0, into.z * 0.5);
            if (!player.level().noCollision(player, onLedge)
                    || player.level().noCollision(player, onLedge.move(0.0, -0.15, 0.0))) {
                continue;
            }
            return h;
        }
        return Double.NaN;
    }

    public static Vec3 horizontalFacing(float yRot) {
        return Vec3.directionFromRotation(0.0f, yRot);
    }

    public static Vec3 horizontalDirection(Vec3 v, Vec3 fallback) {
        Vec3 flat = new Vec3(v.x, 0.0, v.z);
        return flat.lengthSqr() < 1.0E-6 ? fallback : flat.normalize();
    }

    public static double horizontalSpeed(Vec3 v) {
        return Math.sqrt(v.x * v.x + v.z * v.z);
    }
}
