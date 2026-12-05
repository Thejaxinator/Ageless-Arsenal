package com.jax.destiny2mc.cleanroom.api;

import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Decoupled Service Provider Interface bridging the Phase 2 clean-room mechanical engine
 * to Phase 3 (experimental/arsenal-mechanics) paracausal elements, perks, WeaponPrograms, and 3-tier ammo.
 * On experimental/tacz-cleanroom, ACTIVE defaults to NOOP so mechanics run purely as clean-room ballistics.
 */
public interface WeaponCombatHook {
    WeaponCombatHook NOOP = new WeaponCombatHook() {};

    final class Registry {
        private static volatile WeaponCombatHook active = NOOP;
        private Registry() {}
        public static WeaponCombatHook active() { return active; }
        public static void install(WeaponCombatHook hook) { active = hook == null ? NOOP : hook; }
    }

    default CleanroomGunProfile modifyProfile(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile base) {
        return base;
    }

    default boolean onAlternateAction(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile) {
        return false;
    }

    default float modifyDamage(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile,
                               LivingEntity target, float baseDamage, boolean headshot, double distance) {
        return baseDamage;
    }

    default void onEntityHit(ServerLevel level, ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile,
                             LivingEntity target, Vec3 hitPos, float dealtDamage, boolean headshot, boolean killed) {
    }

    default void onBlockHit(ServerLevel level, ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile,
                            Vec3 hitPos) {
    }

    default void onReloadFinished(ServerPlayer shooter, ItemStack stack, CleanroomGunProfile profile, boolean emptyReload) {
    }
}
