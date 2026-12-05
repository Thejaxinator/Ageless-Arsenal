package com.jax.destiny2mc.cleanroom.optic;

import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.config.CleanroomConfig;
import net.minecraft.world.item.ItemStack;

/**
 * Dormant scope-only rail extension hook.
 * Disabled by default via CleanroomConfig#isOpticMountEnabled() so existing SightFit iron sights,
 * SniperScopeOverlay exotics, Warframe WeaponMods, and Destiny 6-socket perks operate untouched.
 */
public interface OpticMountSlot {
    default boolean supportsOpticMount(ItemStack stack) {
        return CleanroomConfig.isOpticMountEnabled();
    }

    static OpticMountData resolve(ItemStack stack) {
        if (!CleanroomConfig.isOpticMountEnabled() || stack == null || stack.isEmpty()) {
            return OpticMountData.NONE;
        }
        if (stack.getItem() instanceof OpticMountSlot slot && !slot.supportsOpticMount(stack)) {
            return OpticMountData.NONE;
        }
        return stack.getOrDefault(CleanroomRegistries.OPTIC_MOUNT.get(), OpticMountData.NONE);
    }

    static ItemStack copyWithOptic(ItemStack stack, OpticMountData data) {
        ItemStack copy = stack.copy();
        if (data == null || !data.isPresent()) {
            copy.remove(CleanroomRegistries.OPTIC_MOUNT.get());
        } else {
            copy.set(CleanroomRegistries.OPTIC_MOUNT.get(), data);
        }
        return copy;
    }
}
