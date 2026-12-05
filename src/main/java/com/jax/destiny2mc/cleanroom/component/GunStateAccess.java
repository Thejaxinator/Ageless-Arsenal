package com.jax.destiny2mc.cleanroom.component;

import com.jax.destiny2mc.cleanroom.spec.BoltMechanism;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.UnaryOperator;

/**
 * Safe accessor and mutator for GunStateComponent.
 * Enforces stack.copy() before returning mutated copies and provides atomic slot updates.
 */
public final class GunStateAccess {
    private GunStateAccess() {}

    public static GunStateComponent getOrInit(ItemStack stack, Player holder) {
        if (stack == null || stack.isEmpty()) {
            return GunStateComponent.UNINITIALIZED;
        }
        GunStateComponent current = stack.get(CleanroomRegistries.GUN_STATE.get());
        if (current != null && current.magazineAmmo() >= 0) {
            return current;
        }
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(stack, holder);
        if (profile == null) {
            return GunStateComponent.UNINITIALIZED;
        }
        boolean startsChambered = profile.bolt() != BoltMechanism.OPEN_BOLT && profile.magazineCapacity() > 0;
        int initMag = profile.magazineCapacity();
        int initRes = profile.defaultReserveAmmo();
        return new GunStateComponent(initMag, initRes, startsChambered, 0, 0, 0.0f, false, 0L, 0L, 0);
    }

    /**
     * Clones the stack via ItemStack#copy() before applying the component transformation,
     * guaranteeing callers holding shared/immutable stack references never suffer aliasing bugs.
     */
    public static ItemStack copyUpdated(ItemStack stack, Player holder, UnaryOperator<GunStateComponent> mutator) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        GunStateComponent base = getOrInit(copy, holder);
        copy.set(CleanroomRegistries.GUN_STATE.get(), mutator.apply(base));
        return copy;
    }

    /**
     * Updates an authoritative server inventory slot stack by copying, mutating, and writing back,
     * or updating the live held stack component atomically.
     */
    public static GunStateComponent updateHeld(Player player, ItemStack liveStack, UnaryOperator<GunStateComponent> mutator) {
        GunStateComponent next = mutator.apply(getOrInit(liveStack, player));
        ItemStack copy = liveStack.copy();
        copy.set(CleanroomRegistries.GUN_STATE.get(), next);
        liveStack.applyComponents(copy.getComponentsPatch());
        return next;
    }

    public static int totalReadyRounds(GunStateComponent state, CleanroomGunProfile profile) {
        if (state.magazineAmmo() < 0) {
            return profile.magazineCapacity();
        }
        int chamber = (profile.bolt() != BoltMechanism.OPEN_BOLT && state.chambered()) ? 1 : 0;
        // On tactical closed-bolt weapons, magazineAmmo tracks magazine rounds; initial full mag includes chambered 1st shot.
        return Math.max(0, state.magazineAmmo() + (state.magazineAmmo() == 0 && chamber > 0 ? 1 : 0));
    }
}
