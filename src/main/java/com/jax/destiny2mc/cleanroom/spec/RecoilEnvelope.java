package com.jax.destiny2mc.cleanroom.spec;

/**
 * Clean-room camera recoil spline knot definition.
 * Times are in seconds from shot discharge; minDeg/maxDeg define the stochastic range per knot.
 */
public record RecoilEnvelope(
        Knot[] pitchKnots,
        Knot[] yawKnots,
        float crawlMultiplier
) {
    public record Knot(float timeSeconds, float minDegrees, float maxDegrees) {}

    public static RecoilEnvelope fromPitchYaw(float pitchKick, float yawKick, float yawTendency, float stabilityDamp) {
        float p = Math.max(0.08f, pitchKick * stabilityDamp);
        float y = Math.max(0.03f, yawKick * stabilityDamp);
        float bias = yawTendency * y * 0.55f;
        Knot[] pitch = new Knot[]{
                new Knot(0.035f, p * 0.72f, p * 0.90f),
                new Knot(0.095f, p * 0.92f, p * 1.08f),
                new Knot(0.220f, p * 0.28f, p * 0.42f),
                new Knot(0.380f, p * 0.16f, p * 0.24f)
        };
        Knot[] yaw = new Knot[]{
                new Knot(0.045f, bias - y * 0.55f, bias + y * 0.55f),
                new Knot(0.120f, bias - y * 0.80f, bias + y * 0.80f),
                new Knot(0.300f, bias * 0.35f - y * 0.25f, bias * 0.35f + y * 0.25f)
        };
        return new RecoilEnvelope(pitch, yaw, 0.50f);
    }
}
