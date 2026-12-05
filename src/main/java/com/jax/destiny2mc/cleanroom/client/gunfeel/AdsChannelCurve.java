package com.jax.destiny2mc.cleanroom.client.gunfeel;

import com.jax.destiny2mc.client.gunfeel.SpringDamper;
import net.minecraft.util.Mth;

/**
 * Windowed split-axis ADS interpolation curves so horizontal centering (X) and sight elevation (Y)
 * lock onto the optical axis ahead of eye-relief depth (Z) and FOV zoom.
 */
public record AdsChannelCurve(float start, float end, CurveEase ease) {
    public enum CurveEase {
        LINEAR,
        SMOOTHSTEP,
        EASE_OUT_CUBIC,
        EASE_IN_OUT_CUBIC,
        EASE_IN_EXPO,
        EASE_OUT_SINE,
        EASE_OUT_BACK
    }

    public static final AdsChannelCurve DEFAULT_X = new AdsChannelCurve(0.00f, 0.82f, CurveEase.EASE_OUT_CUBIC);
    public static final AdsChannelCurve DEFAULT_Y = new AdsChannelCurve(0.05f, 0.88f, CurveEase.SMOOTHSTEP);
    public static final AdsChannelCurve DEFAULT_Z = new AdsChannelCurve(0.12f, 1.00f, CurveEase.EASE_IN_OUT_CUBIC);
    public static final AdsChannelCurve DEFAULT_ROT = new AdsChannelCurve(0.00f, 0.85f, CurveEase.EASE_OUT_SINE);
    public static final AdsChannelCurve DEFAULT_WORLD_FOV = new AdsChannelCurve(0.08f, 1.00f, CurveEase.EASE_IN_EXPO);
    public static final AdsChannelCurve DEFAULT_HAND_FOV = new AdsChannelCurve(0.15f, 1.00f, CurveEase.EASE_IN_OUT_CUBIC);

    public float evaluate(float rawProgress) {
        float t = SpringDamper.window(rawProgress, start, end);
        return switch (ease) {
            case LINEAR -> t;
            case SMOOTHSTEP -> SpringDamper.smoothstep(t);
            case EASE_OUT_CUBIC -> SpringDamper.easeOutCubic(t);
            case EASE_IN_OUT_CUBIC -> SpringDamper.easeInOutCubic(t);
            case EASE_IN_EXPO -> t <= 0.0f ? 0.0f : (t >= 1.0f ? 1.0f : (float) Math.pow(2.0, 10.0 * t - 10.0));
            case EASE_OUT_SINE -> SpringDamper.easeOutSine(t);
            case EASE_OUT_BACK -> {
                float u = Mth.clamp(t, 0.0f, 1.0f) - 1.0f;
                yield 1.0f + 2.70158f * u * u * u + 1.70158f * u * u;
            }
        };
    }
}
