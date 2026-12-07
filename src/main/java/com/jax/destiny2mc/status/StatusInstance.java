package com.jax.destiny2mc.status;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Mutable server-side runtime state and immutable wire snapshot for a single active StatusType.
 */
public final class StatusInstance {
    private final StatusType type;
    private int stacks;
    private long expiresAtTick;
    private int maxDurationTicks;
    private float potency;
    @Nullable
    private UUID sourceUuid;

    public StatusInstance(StatusType type, int stacks, long expiresAtTick, int maxDurationTicks,
                          float potency, @Nullable UUID sourceUuid) {
        this.type = type;
        this.stacks = Math.max(1, Math.min(type.maxStacks(), stacks));
        this.expiresAtTick = expiresAtTick;
        this.maxDurationTicks = Math.max(1, maxDurationTicks);
        this.potency = potency;
        this.sourceUuid = sourceUuid;
    }

    public StatusType type() { return type; }
    public int stacks() { return stacks; }
    public long expiresAtTick() { return expiresAtTick; }
    public int maxDurationTicks() { return maxDurationTicks; }
    public float potency() { return potency; }
    @Nullable public UUID sourceUuid() { return sourceUuid; }

    public void setStacks(int nextStacks) {
        this.stacks = Math.max(1, Math.min(type.maxStacks(), nextStacks));
    }

    public void setExpiresAtTick(long tick, int maxDuration) {
        this.expiresAtTick = tick;
        this.maxDurationTicks = Math.max(1, maxDuration);
    }

    public void setPotency(float potency) {
        this.potency = potency;
    }

    public void setSourceUuid(@Nullable UUID sourceUuid) {
        this.sourceUuid = sourceUuid;
    }

    public int remainingTicks(long now) {
        return (int) Math.max(0L, expiresAtTick - now);
    }

    public record WireEntry(StatusType type, int stacks, int remainingTicks, int maxTicks) {
        public float durationRatio() {
            if (maxTicks <= 0) return 0.0f;
            return Math.clamp(remainingTicks / (float) maxTicks, 0.0f, 1.0f);
        }
    }
}
