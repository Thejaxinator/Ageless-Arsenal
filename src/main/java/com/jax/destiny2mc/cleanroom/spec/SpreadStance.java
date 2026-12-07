package com.jax.destiny2mc.cleanroom.spec;

import com.jax.destiny2mc.cleanroom.ballistics.LagCompHitboxTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

/**
 * Clean-room stance inaccuracy selector supporting Guardian airborne, crouch, slide, and ADS stances.
 */
public enum SpreadStance {
    STAND,
    MOVE,
    CROUCH,
    PRONE,
    AIM,
    AIRBORNE;

    public static SpreadStance resolve(LivingEntity shooter, float aimProgress) {
        if (!shooter.onGround() && !shooter.isPassenger()) {
            return aimProgress >= 0.98f ? AIM : AIRBORNE;
        }
        if (aimProgress >= 0.98f) {
            return AIM;
        }
        if (!shooter.isSwimming() && shooter.getPose() == Pose.SWIMMING) {
            return PRONE;
        }
        if (shooter.getPose() == Pose.CROUCHING || shooter.isShiftKeyDown()) {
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
