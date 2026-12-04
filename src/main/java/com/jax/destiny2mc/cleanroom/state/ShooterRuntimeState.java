package com.jax.destiny2mc.cleanroom.state;

import net.minecraft.resources.ResourceLocation;

/**
 * Per-shooter transient state holder tracked on the authoritative server.
 */
public final class ShooterRuntimeState {
    public long baseClockMs = CleanroomClock.nowMillis();
    public long lastAcceptedRelShotMs = -10_000L;
    public long lastFireWallMs = -10_000L;
    public long lastCapacitorTickMs = -1L;

    public ResourceLocation activeWeaponId = null;
    public int activeHotbarSlot = -1;
    public long drawStartedMs = -1L;
    public long drawDurationMs = 0L;
    public long lastPutAwayMs = 250L;

    public long reloadStartedMs = -1L;
    public ReloadPhase reloadPhase = ReloadPhase.IDLE;

    public boolean bolting = false;
    public long boltStartedMs = -1L;
    public boolean boltFed = false;

    public boolean aiming = false;
    public float aimProgress = 0.0f;
    public long aimUpdatedMs = CleanroomClock.nowMillis();

    public float sprintLockSeconds = 0.0f;
    public long sprintUpdatedMs = CleanroomClock.nowMillis();

    public float validatedCharge = 0.0f;
    public float spoolProgress = 0.0f;
    public int dualBarrelSide = 1;
    public int dynamicBloomUnits = 0;
    public long lastBloomUpdateMs = CleanroomClock.nowMillis();

    public void resetOnWeaponChange(ResourceLocation nextWeaponId, int slot, long newDrawDurationMs, long nextPutAwayMs) {
        long now = CleanroomClock.nowMillis();
        long carryMs = Math.min(lastPutAwayMs, Math.max(0L, now - drawStartedMs));
        this.activeWeaponId = nextWeaponId;
        this.activeHotbarSlot = slot;
        this.drawStartedMs = now;
        this.drawDurationMs = newDrawDurationMs + (activeWeaponId == null ? 0L : carryMs / 2L);
        this.lastPutAwayMs = nextPutAwayMs;

        this.reloadStartedMs = -1L;
        this.reloadPhase = ReloadPhase.IDLE;
        this.bolting = false;
        this.boltStartedMs = -1L;
        this.boltFed = false;
        this.aiming = false;
        this.aimProgress = 0.0f;
        this.validatedCharge = 0.0f;
        this.spoolProgress = 0.0f;
        this.dualBarrelSide = 1;
        this.dynamicBloomUnits = 0;
    }
}
