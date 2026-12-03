package com.jax.destiny2mc.ageless.fx.api;

/**
 * Pluggable first-person camera-space muzzle offset resolver.
 * On main, backed by ClientWeaponState + WeaponSwayController; on WeaponREVAMP, CleanroomClientController
 * can register its AdsChannelCurve muzzle offset without merge conflicts.
 */
@FunctionalInterface
public interface MuzzleAnchorHook {
    /**
     * Populates {@code outForwardRightUp} (length 3: forward, rightOffset, upOffset in meters)
     * for the local player's active held weapon in first-person view.
     *
     * @param partialTick render interpolation fraction [0..1]
     * @param handSign    +1 for right-handed main arm, -1 for left-handed main arm
     * @param outForwardRightUp 3-element output array: [0]=forward, [1]=right, [2]=up
     * @return true if custom weapon muzzle coordinates were written
     */
    boolean resolveFirstPersonMuzzle(float partialTick, int handSign, double[] outForwardRightUp);

    final class Registry {
        private static volatile MuzzleAnchorHook active = (pt, hand, out) -> false;

        private Registry() {}

        public static MuzzleAnchorHook active() {
            return active;
        }

        public static void register(MuzzleAnchorHook hook) {
            if (hook != null) {
                active = hook;
            }
        }
    }
}
