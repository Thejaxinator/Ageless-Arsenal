package com.jax.destiny2mc.cleanroom.state;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Main-thread sub-tick burst and Fusion Rifle micro-salvo scheduler using fractional millisecond
 * accumulation so multi-round bursts and 7-bolt fusion volleys maintain exact cadence on a 20 Hz server.
 */
public final class SubTickSalvoScheduler {
    private static final List<SalvoTask> ACTIVE = new ArrayList<>();

    private SubTickSalvoScheduler() {}

    public static void schedule(UUID shooterUuid, long periodMs, int totalRounds, BooleanSupplier stepAction) {
        cancelFor(shooterUuid);
        if (totalRounds <= 0) {
            return;
        }
        // Round 1 fires immediately on trigger acceptance; remaining rounds step via fractional compensation.
        if (!stepAction.getAsBoolean() || totalRounds == 1) {
            return;
        }
        ACTIVE.add(new SalvoTask(shooterUuid, Math.max(10L, periodMs), totalRounds - 1, CleanroomClock.nowMillis(), stepAction));
    }

    public static void cancelFor(UUID shooterUuid) {
        ACTIVE.removeIf(t -> t.shooterUuid.equals(shooterUuid));
    }

    public static void tickServer() {
        if (ACTIVE.isEmpty()) {
            return;
        }
        long now = CleanroomClock.nowMillis();
        Iterator<SalvoTask> it = ACTIVE.iterator();
        while (it.hasNext()) {
            SalvoTask task = it.next();
            long dt = Math.max(0L, now - task.lastTickMs);
            task.lastTickMs = now;
            task.accumulatedMs += dt;
            while (task.accumulatedMs >= task.periodMs && task.remaining > 0) {
                task.accumulatedMs -= task.periodMs;
                task.remaining--;
                if (!task.stepAction.getAsBoolean() || task.remaining <= 0) {
                    task.remaining = 0;
                    break;
                }
            }
            if (task.remaining <= 0) {
                it.remove();
            }
        }
    }

    private static final class SalvoTask {
        final UUID shooterUuid;
        final long periodMs;
        int remaining;
        long lastTickMs;
        long accumulatedMs;
        final BooleanSupplier stepAction;

        SalvoTask(UUID shooterUuid, long periodMs, int remaining, long lastTickMs, BooleanSupplier stepAction) {
            this.shooterUuid = shooterUuid;
            this.periodMs = periodMs;
            this.remaining = remaining;
            this.lastTickMs = lastTickMs;
            this.stepAction = stepAction;
        }
    }
}
