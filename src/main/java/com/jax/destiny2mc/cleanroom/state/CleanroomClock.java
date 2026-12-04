package com.jax.destiny2mc.cleanroom.state;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Monotonic, epoch-guarded millisecond clock shared by sub-tick weapon schedulers.
 */
public final class CleanroomClock {
    private static final long ORIGIN_NANOS = System.nanoTime();
    private static final AtomicLong EPOCH = new AtomicLong(1L);

    private CleanroomClock() {}

    public static long nowMillis() {
        return (System.nanoTime() - ORIGIN_NANOS) / 1_000_000L;
    }

    public static long epoch() {
        return EPOCH.get();
    }

    public static void bumpEpoch() {
        EPOCH.incrementAndGet();
    }
}
