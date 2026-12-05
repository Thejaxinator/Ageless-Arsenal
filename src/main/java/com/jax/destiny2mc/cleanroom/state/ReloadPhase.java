package com.jax.destiny2mc.cleanroom.state;

/**
 * Two-stage reload state machine phases:
 * - *_FEEDING: magazine swap in progress; sprinting is suppressed and cancelling transfers zero ammo.
 * - *_FINISHING: ammo has committed to the magazine/chamber; bolt/slide recovery finishes before firing resumes.
 */
public enum ReloadPhase {
    IDLE,
    EMPTY_FEEDING,
    EMPTY_FINISHING,
    TACTICAL_FEEDING,
    TACTICAL_FINISHING;

    public boolean isReloading() {
        return this != IDLE;
    }

    public boolean isEmptyReload() {
        return this == EMPTY_FEEDING || this == EMPTY_FINISHING;
    }

    public boolean isTacticalReload() {
        return this == TACTICAL_FEEDING || this == TACTICAL_FINISHING;
    }

    public boolean isFeeding() {
        return this == EMPTY_FEEDING || this == TACTICAL_FEEDING;
    }

    public boolean isFinishing() {
        return this == EMPTY_FINISHING || this == TACTICAL_FINISHING;
    }
}
