package com.jax.destiny2mc.binder;

/**
 * Immutable metadata descriptor for Destiny Subclass abilities, jumps, aspects, and fragments.
 */
public record BinderAbility(String id, String name, String element, String category, String description,
                            int motes, int levels, int cooldownTicks) {
    public BinderAbility {
        if (!id.matches("[a-z][a-z0-9_]{0,47}") || name.isBlank() || description.isBlank()
                || motes < 0 || levels < 0 || cooldownTicks < 0)
            throw new IllegalArgumentException("Invalid Subclass ability entry " + id);
    }

    public boolean isPassive() {
        return category.equals("movement") || category.equals("jump") || category.equals("passive");
    }
}
