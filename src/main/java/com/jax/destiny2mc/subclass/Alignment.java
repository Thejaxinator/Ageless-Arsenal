package com.jax.destiny2mc.subclass;

/**
 * Paracausal alignment governing Subclass categorization and Prismatic Transcendence routing.
 * Any future 7th subclass routes its combat damage automatically via this enum.
 */
public enum Alignment {
    LIGHT("Light", 0xFF77D4FC),
    DARKNESS("Darkness", 0xFFD9822B),
    SYNTHESIS("Synthesis", 0xFFE582B2);

    private final String label;
    private final int barColor;

    Alignment(String label, int barColor) {
        this.label = label;
        this.barColor = barColor;
    }

    public String label() {
        return label;
    }

    public int barColor() {
        return barColor;
    }
}
