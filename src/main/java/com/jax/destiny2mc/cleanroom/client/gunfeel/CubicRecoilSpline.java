package com.jax.destiny2mc.cleanroom.client.gunfeel;

import com.jax.destiny2mc.cleanroom.spec.RecoilEnvelope;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Clean-room piecewise cubic Hermite (Catmull-Rom / monotone-clamped) camera recoil spline.
 * Prepends an anchor knot (t=0, v=0) and offsets authored knots by +30 ms so rapid full-auto
 * shots blend smoothly, returning incremental per-frame deltas (value(t) - prevValue) so player
 * mouse pull-down composes naturally without camera snap-back.
 */
public final class CubicRecoilSpline {
    private final double[] timesMs;
    private final double[] valuesDeg;
    private final double[] tangents;
    private double previousSample = 0.0;

    private CubicRecoilSpline(double[] timesMs, double[] valuesDeg) {
        this.timesMs = timesMs;
        this.valuesDeg = valuesDeg;
        this.tangents = computeCatmullTangents(timesMs, valuesDeg);
    }

    public static CubicRecoilSpline build(RecoilEnvelope.Knot[] knots, float modifier, RandomSource rng) {
        if (knots == null || knots.length == 0) {
            return null;
        }
        int n = knots.length + 1;
        double[] t = new double[n];
        double[] v = new double[n];
        t[0] = 0.0;
        v[0] = 0.0;
        for (int i = 0; i < knots.length; i++) {
            RecoilEnvelope.Knot k = knots[i];
            t[i + 1] = Math.max(t[i] + 5.0, k.timeSeconds() * 1000.0 + 30.0);
            double min = Math.min(k.minDegrees(), k.maxDegrees());
            double max = Math.max(k.minDegrees(), k.maxDegrees());
            v[i + 1] = (min + rng.nextDouble() * (max - min)) * modifier;
        }
        return new CubicRecoilSpline(t, v);
    }

    public boolean isActiveAt(long elapsedMs) {
        return elapsedMs >= 0L && elapsedMs <= timesMs[timesMs.length - 1];
    }

    public float sampleDelta(long elapsedMs) {
        if (!isActiveAt(elapsedMs)) {
            return 0.0f;
        }
        double current = evaluate(elapsedMs);
        double delta = current - previousSample;
        previousSample = current;
        return (float) delta;
    }

    public double evaluate(double tMs) {
        int last = timesMs.length - 1;
        if (tMs <= timesMs[0]) return valuesDeg[0];
        if (tMs >= timesMs[last]) return valuesDeg[last];

        int seg = 0;
        while (seg < last - 1 && tMs > timesMs[seg + 1]) {
            seg++;
        }
        double h = timesMs[seg + 1] - timesMs[seg];
        if (h <= 1.0e-6) {
            return valuesDeg[seg + 1];
        }
        double u = Mth.clamp((tMs - timesMs[seg]) / h, 0.0, 1.0);
        double u2 = u * u;
        double u3 = u2 * u;

        double h00 = 2.0 * u3 - 3.0 * u2 + 1.0;
        double h10 = u3 - 2.0 * u2 + u;
        double h01 = -2.0 * u3 + 3.0 * u2;
        double h11 = u3 - u2;

        return h00 * valuesDeg[seg]
                + h10 * h * tangents[seg]
                + h01 * valuesDeg[seg + 1]
                + h11 * h * tangents[seg + 1];
    }

    private static double[] computeCatmullTangents(double[] t, double[] y) {
        int n = t.length;
        double[] m = new double[n];
        if (n < 2) return m;
        m[0] = (y[1] - y[0]) / Math.max(1.0, t[1] - t[0]);
        m[n - 1] = (y[n - 1] - y[n - 2]) / Math.max(1.0, t[n - 1] - t[n - 2]);
        for (int i = 1; i < n - 1; i++) {
            double dt = Math.max(1.0, t[i + 1] - t[i - 1]);
            m[i] = (y[i + 1] - y[i - 1]) / dt;
        }
        return m;
    }
}
