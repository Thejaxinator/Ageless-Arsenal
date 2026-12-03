package com.jax.destiny2mc.cleanroom.ammo;

/**
 * Strict 3-tier Ageless Arsenal ammunition economy:
 * - PRIMARY: Consumes magazine rounds and runs two-stage reloads, pulling from infinite reserve (∞).
 * - SPECIAL: Consumes magazine rounds and pulls from finite Special Ammo reserves & green Special Ammo bricks.
 * - HEAVY: Completely decoupled Heavy Ammo reserve pool, purple Heavy Ammo bricks, reload rules, and HUD readout.
 */
public enum AmmoTier {
    PRIMARY,
    SPECIAL,
    HEAVY
}
