package com.jax.destiny2mc.ageless.fx.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Deterministic stateless hash & analytical easing curves for 60-240 Hz smooth particle motion.
 */
@OnlyIn(Dist.CLIENT)
public final class Curve {
    public static final double TAU = Math.PI * 2.0;

    private Curve() {}

    /** Stateless Murmur-style hash returning [0.0, 1.0) without touching shared RNG state. */
    public static double hash01(int seed, int salt) {
        int h = seed + salt * 0x1b873593;
        h ^= h >>> 16;
        h *= 0x7feb352d;
        h ^= h >>> 15;
        h *= 0x846ca68b;
        h ^= h >>> 16;
        return (h & 0xffffff) / (double) 0x1000000;
    }

    public static double signedHash(int seed, int salt) {
        return hash01(seed, salt) * 2.0 - 1.0;
    }

    public static double easeOutCubic(double t) {
        double u = 1.0 - Math.clamp(t, 0.0, 1.0);
        return 1.0 - u * u * u;
    }

    public static double easeOutQuint(double t) {
        double u = 1.0 - Math.clamp(t, 0.0, 1.0);
        return 1.0 - u * u * u * u * u;
    }

    public static double easeInQuad(double t) {
        double c = Math.clamp(t, 0.0, 1.0);
        return c * c;
    }

    /** Smooth fade-in over [0, attack] and fade-out over [1 - release, 1]. */
    public static double envelope(double t, double attack, double release) {
        if (t <= 0.0 || t >= 1.0) {
            return 0.0;
        }
        double in = attack <= 1.0e-5 ? 1.0 : Math.clamp(t / attack, 0.0, 1.0);
        double out = release <= 1.0e-5 ? 1.0 : Math.clamp((1.0 - t) / release, 0.0, 1.0);
        return Math.min(in, out);
    }

    public static int lerpColor(int rgbA, int rgbB, double t) {
        double u = Math.clamp(t, 0.0, 1.0);
        int ar = (rgbA >> 16) & 255, ag = (rgbA >> 8) & 255, ab = rgbA & 255;
        int br = (rgbB >> 16) & 255, bg = (rgbB >> 8) & 255, bb = rgbB & 255;
        int r = (int) (ar + (br - ar) * u);
        int g = (int) (ag + (bg - ag) * u);
        int b = (int) (ab + (bb - ab) * u);
        return (r << 16) | (g << 8) | b;
    }
}
