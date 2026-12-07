package com.jax.destiny2mc.subclass;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment stat and ability cooldown delta modifiers (expressed in Destiny +/-10 style points,
 * where +10 reduces cooldown by 10% or adds +5% DR/Super gain, and -10 increases cooldown by 10%).
 */
public record StatDeltas(
        int discipline,   // Grenade recharge (+/-10..20)
        int strength,     // Melee recharge (+/-10..20)
        int recovery,     // Class ability recharge (+/-10..20)
        int resilience,   // Combat damage resistance (+/-10..20)
        int intellect     // Super & Transcendence energy gain (+/-10..20)
) {
    public static final StatDeltas ZERO = new StatDeltas(0, 0, 0, 0, 0);

    public record StatRow(String label, int delta) {}

    public StatDeltas add(StatDeltas other) {
        if (other == null) return this;
        return new StatDeltas(
                this.discipline + other.discipline,
                this.strength + other.strength,
                this.recovery + other.recovery,
                this.resilience + other.resilience,
                this.intellect + other.intellect
        );
    }

    public boolean isEmpty() {
        return discipline == 0 && strength == 0 && recovery == 0 && resilience == 0 && intellect == 0;
    }

    public List<StatRow> nonZeroRows() {
        List<StatRow> rows = new ArrayList<>(5);
        if (discipline != 0) rows.add(new StatRow("Discipline (Grenade)", discipline));
        if (strength != 0) rows.add(new StatRow("Strength (Melee)", strength));
        if (recovery != 0) rows.add(new StatRow("Class Recovery", recovery));
        if (resilience != 0) rows.add(new StatRow("Resilience (DR)", resilience));
        if (intellect != 0) rows.add(new StatRow("Intellect (Super)", intellect));
        return rows;
    }

    public float grenadeCooldownMultiplier() {
        return Math.clamp(1.0f - discipline * 0.0085f, 0.55f, 1.35f);
    }

    public float meleeCooldownMultiplier() {
        return Math.clamp(1.0f - strength * 0.0085f, 0.55f, 1.35f);
    }

    public float classCooldownMultiplier() {
        return Math.clamp(1.0f - recovery * 0.0085f, 0.55f, 1.35f);
    }

    public float damageResistanceBonus() {
        return Math.clamp(resilience * 0.0045f, -0.10f, 0.20f);
    }

    public float superGainMultiplier() {
        return Math.clamp(1.0f + intellect * 0.01f, 0.75f, 1.50f);
    }
}
