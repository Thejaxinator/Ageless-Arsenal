package com.jax.destiny2mc.cleanroom.spec;

import com.jax.destiny2mc.cleanroom.ballistics.LagCompHitboxTracker;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

/**
 * Clean-room stance inaccuracy selector with Void-Bound Parkour 2.0 stabilization
 * (Aim Glide / Wall Latch ADS accuracy and Slide crouch dispersion).
 */
public enum SpreadStance {
    STAND,
    MOVE,
    CROUCH,
    PRONE,
    AIM,
    AIRBORNE;

    public static SpreadStance resolve(LivingEntity shooter, float aimProgress) {
        if (shooter instanceof Player player) {
            ParkourState ps = ParkourData.stateOf(player);
            if (ps == ParkourState.AIM_GLIDE || ps == ParkourState.WALL_LATCH) {
                return aimProgress >= 0.65f ? AIM : STAND;
            }
            if (ps == ParkourState.SLIDE) {
                return aimProgress >= 0.85f ? AIM : CROUCH;
            }
        }
        if (!shooter.onGround() && !shooter.isPassenger()) {
            return AIRBORNE;
        }
        if (aimProgress >= 0.98f) {
            return AIM;
        }
        if (!shooter.isSwimming() && shooter.getPose() == Pose.SWIMMING) {
            return PRONE;
        }
        if (shooter.getPose() == Pose.CROUCHING) {
            return CROUCH;
        }
        double speed;
        if (shooter instanceof Player player) {
            speed = LagCompHitboxTracker.estimateVelocity(player).length();
        } else {
            speed = Math.abs(shooter.walkDist - shooter.walkDistO);
        }
        return speed > 0.05 ? MOVE : STAND;
    }
}
