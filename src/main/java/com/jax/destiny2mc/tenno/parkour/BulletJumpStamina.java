package com.jax.destiny2mc.tenno.parkour;

public final class BulletJumpStamina {
    private BulletJumpStamina() {
    }

    public static float cost() {
        return ParkourConfig.bulletJumpStaminaCost();
    }

    public static boolean enabled() {
        return cost() > 0.0f;
    }

    public static float level(float afterSpend, float elapsed) {
        float recharging = elapsed - (float) ParkourConfig.staminaRegenDelay();
        if (recharging <= 0.0f) {
            return afterSpend;
        }
        return Math.min(1.0f, afterSpend + recharging / (float) ParkourConfig.staminaRegenTicks());
    }

    public static float fullAt(float afterSpend) {
        return (float) ParkourConfig.staminaRegenDelay()
                + (1.0f - afterSpend) * (float) ParkourConfig.staminaRegenTicks();
    }

    public static boolean canSpend(float level) {
        return !enabled() || level >= cost() - 1.0E-4f;
    }
}
