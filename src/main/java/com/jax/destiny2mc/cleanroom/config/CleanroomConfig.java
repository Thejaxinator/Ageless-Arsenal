package com.jax.destiny2mc.cleanroom.config;

/**
 * Common, side-safe configuration flags and timing constants for the clean-room weapon engine.
 * Contains zero client imports so dedicated servers load this class safely.
 */
public final class CleanroomConfig {
    /**
     * Attachment Scope Lock: disabled by default on experimental/tacz-cleanroom and
     * experimental/arsenal-mechanics. Can be toggled or branched in experimental/scope-rails.
     */
    private static volatile boolean enableOpticMountSlot =
            Boolean.getBoolean("ageless.cleanroom.enableOpticMountSlot");

    /** Allowed client-to-server relative shot clock drift window in milliseconds. */
    public static final long CLOCK_DRIFT_TOLERANCE_MS = 300L;

    /** Jitter forgiveness subtracted from server inter-shot and draw cooldowns (ms). */
    public static final long COOLDOWN_JITTER_MARGIN_MS = 5L;

    /** Maximum historical player hitbox window retained for PvP lag compensation (ms). */
    public static final int MAX_LAG_COMPENSATION_MS = 250;

    /** Default 3P audible radius (blocks) for unsuppressed and suppressed gunfire. */
    public static final int DEFAULT_FIRE_SOUND_DISTANCE = 80;
    public static final int SUPPRESSED_FIRE_SOUND_DISTANCE = 18;
    public static final int FOLEY_SOUND_DISTANCE = 16;

    private CleanroomConfig() {}

    public static boolean isOpticMountEnabled() {
        return enableOpticMountSlot;
    }

    public static void setOpticMountEnabled(boolean enabled) {
        enableOpticMountSlot = enabled;
    }
}
