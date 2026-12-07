package com.jax.destiny2mc.cleanroom.spec;

import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;

/**
 * Side-safe, immutable mechanical specification driving both client prediction and server validation.
 */
public record CleanroomGunProfile(
        ResourceLocation weaponId,
        int archetypeCode,
        boolean secondaryFrame,
        boolean dualWield,
        FireMechanism fireMechanism,
        BoltMechanism bolt,
        FeedMechanism feed,
        int roundsPerMinute,
        int maxSpinnerRpm,
        int burstCount,
        int burstRpm,
        long burstMinIntervalMs,
        int salvoCount,
        long salvoSpacingMs,
        long chargeDurationMs,
        float chargeFireThreshold,
        float chargeDecayPerTick,
        int magazineCapacity,
        int defaultReserveAmmo,
        boolean infiniteReserve,
        long capacitorRechargeMs,
        long capacitorDelayMs,
        long tacticalFeedMs,
        long tacticalFinishMs,
        long emptyFeedMs,
        long emptyFinishMs,
        long boltFeedMs,
        long boltActionMs,
        boolean exitAdsOnReload,
        boolean exitAdsOnBolt,
        long drawMs,
        long putAwayMs,
        float aimTimeSeconds,
        float sprintRecoverySeconds,
        float opticalMagnification,
        float baseDamage,
        float headshotMultiplier,
        float effectiveRangeBlocks,
        float muzzleVelocityBpt,
        float gravityPerTick,
        float airDrag,
        int pierceCount,
        int pelletsPerShot,
        ShotPattern shotPattern,
        float patternHalfAngleDeg,
        float explosionRadiusBlocks,
        float splashDamageRatio,
        int visualElement,
        EnumMap<SpreadStance, Float> stanceSpreadDeg,
        int stabilityRating,
        RecoilEnvelope recoilEnvelope,
        int fireSoundRadiusBlocks,
        boolean suppressed,
        boolean supportsHoldRAltMode
) {
    public long interShotIntervalMs(float spoolRatio) {
        int rpm = roundsPerMinute;
        if (fireMechanism == FireMechanism.SPINNER_AUTO && maxSpinnerRpm > rpm) {
            rpm = Math.round(rpm + (maxSpinnerRpm - rpm) * Math.clamp(spoolRatio, 0.0f, 1.0f));
        }
        rpm = Math.clamp(rpm, 15, 1200);
        return Math.max(25L, Math.round(60_000.0 / rpm));
    }

    public long burstStepIntervalMs() {
        int bpm = Math.clamp(burstRpm, 60, 1800);
        return Math.max(20L, Math.round(60_000.0 / bpm));
    }

    public float spreadFor(SpreadStance stance, float aimProgress) {
        float hip = stanceSpreadDeg.getOrDefault(stance == SpreadStance.AIM ? SpreadStance.STAND : stance, 1.5f);
        float ads = stanceSpreadDeg.getOrDefault(SpreadStance.AIM, 0.12f);
        float clampedAim = Math.clamp(aimProgress, 0.0f, 1.0f);
        return hip + (ads - hip) * clampedAim;
    }
}
