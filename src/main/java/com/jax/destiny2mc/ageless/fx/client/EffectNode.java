package com.jax.destiny2mc.ageless.fx.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Composable multi-track emitter nodes (Flipbook Billboards, Camera-Crossed Ribbons, and Pixel Shockwave Rings)
 * inspired by Effekseer / ChloePrime AAAParticles node graphs, rendered with crisp Minecraft pixel-art atlases.
 */
@OnlyIn(Dist.CLIENT)
public sealed interface EffectNode
        permits EffectNode.BillboardTrackNode, EffectNode.RibbonTrackNode, EffectNode.RingTrackNode {

    void render(FxRenderTypes.Batcher batcher, RenderState state);

    record RenderState(
            EffectProfile profile,
            Vec3 start,
            Vec3 end,
            Basis basis,
            double normalizedAge,
            double elapsedTicks,
            float radius,
            float intensity,
            float widthScale,
            int seed,
            boolean continuousActive
    ) {}

    enum EmissionPattern {
        ORIGIN_FLASH,
        ENDPOINT_FLASH,
        SPHERE_BURST,
        HEMISPHERE_PLUME,
        RAY_IMPACT_CONE,
        PATH_MOTES,
        SPIRAL_VORTEX_IN,
        SPIRAL_VORTEX_OUT,
        RING_PERIMETER,
        DRIFTING_CLOUD
    }

    /**
     * Multi-particle flipbook billboard emitter node supporting spherical billboards, velocity-stretched
     * spark streaks, gravity/buoyancy, air drag, and dual-pass body + additive core glow.
     */
    record BillboardTrackNode(
            FxTextures.Flipbook flipbook,
            EmissionPattern pattern,
            int baseCount,
            float startFrac,
            float endFrac,
            float baseSize,
            float endSizeScale,
            float speedMin,
            float speedMax,
            float gravity,
            boolean velocityStretched,
            boolean dualPassGlow,
            boolean additiveOnly,
            boolean shardFilterOnly
    ) implements EffectNode {
        @Override
        public void render(FxRenderTypes.Batcher batcher, RenderState s) {
            if (batcher.full()) {
                return;
            }
            if (shardFilterOnly && !s.profile().hasShardDebris()) {
                return;
            }
            double localT;
            if (s.continuousActive()) {
                localT = (s.elapsedTicks * 0.22) % 1.0;
            } else {
                if (s.normalizedAge() < startFrac || s.normalizedAge() >= endFrac) {
                    return;
                }
                localT = (s.normalizedAge() - startFrac) / Math.max(0.01, endFrac - startFrac);
            }

            EffectProfile p = s.profile();
            double rScale = Math.max(0.35, s.radius());
            int count = baseCount;
            if (pattern == EmissionPattern.SPHERE_BURST || pattern == EmissionPattern.HEMISPHERE_PLUME) {
                count = Math.clamp((int) Math.round(baseCount * (0.65 + 0.30 * Math.min(4.0, rScale))), 3, 36);
            } else if (pattern == EmissionPattern.RING_PERIMETER || pattern == EmissionPattern.DRIFTING_CLOUD) {
                count = Math.clamp((int) Math.round(baseCount * (0.60 + 0.28 * Math.min(5.0, rScale))), 4, 32);
            }

            for (int i = 0; i < count && !batcher.full(); i++) {
                int salt = i * 31 + flipbook.frames() * 7;
                double particleOffset = s.continuousActive() ? Curve.hash01(s.seed(), salt + 1) : Curve.hash01(s.seed(), salt + 1) * 0.18;
                double pt = s.continuousActive()
                        ? ((s.elapsedTicks * 0.25 + particleOffset) % 1.0)
                        : Math.clamp((localT - particleOffset) / (1.0 - particleOffset), 0.0, 1.0);
                if (pt <= 0.0 || pt >= 1.0) {
                    continue;
                }

                double env = pattern == EmissionPattern.DRIFTING_CLOUD
                        ? Curve.envelope(s.normalizedAge(), 0.08, 0.18)
                        : (1.0 - Curve.easeInQuad(pt));
                int alpha = (int) Math.round(255.0 * Math.clamp(env * s.intensity(), 0.0, 1.0));
                if (alpha < 4) {
                    continue;
                }

                int frame = Math.min(flipbook.frames() - 1, (int) (pt * flipbook.frames()));
                double sizeCurve = 1.0 + (endSizeScale - 1.0) * Curve.easeOutCubic(pt);
                double size = baseSize * sizeCurve * (pattern == EmissionPattern.ORIGIN_FLASH || pattern == EmissionPattern.ENDPOINT_FLASH
                        ? (0.75 + 0.35 * Math.min(3.0, rScale))
                        : (0.65 + 0.35 * Math.min(4.5, rScale)));

                Vec3 pos;
                Vec3 velDir = new Vec3(0, 1, 0);
                double roll = Curve.signedHash(s.seed(), salt + 2) * Math.PI + pt * Curve.signedHash(s.seed(), salt + 3) * 1.4;

                switch (pattern) {
                    case ORIGIN_FLASH -> {
                        pos = s.start();
                        velDir = s.basis().forward();
                    }
                    case ENDPOINT_FLASH -> {
                        pos = s.end();
                        velDir = s.basis().forward().scale(-1.0);
                    }
                    case SPHERE_BURST -> {
                        double theta = Curve.hash01(s.seed(), salt + 4) * Curve.TAU;
                        double z = Curve.signedHash(s.seed(), salt + 5);
                        double ringR = Math.sqrt(Math.max(0.0, 1.0 - z * z));
                        Vec3 dir = new Vec3(Math.cos(theta) * ringR, z * 0.85 + 0.15, Math.sin(theta) * ringR).normalize();
                        double spd = (speedMin + (speedMax - speedMin) * Curve.hash01(s.seed(), salt + 6)) * rScale;
                        double travel = p.hasImplosionCore() && pt < 0.24
                                ? (1.0 - pt / 0.24) * 0.45 * spd
                                : Curve.easeOutQuint(pt) * spd;
                        double gravDrop = 0.5 * gravity * pt * pt * (0.6 + 0.4 * rScale);
                        pos = s.start().add(dir.scale(travel)).add(0.0, -gravDrop, 0.0);
                        velDir = dir.add(0.0, -gravity * pt, 0.0);
                    }
                    case HEMISPHERE_PLUME -> {
                        double theta = Curve.hash01(s.seed(), salt + 7) * Curve.TAU;
                        double elev = 0.12 + 0.88 * Curve.hash01(s.seed(), salt + 8);
                        double horiz = Math.sqrt(Math.max(0.0, 1.0 - elev * elev));
                        Vec3 dir = new Vec3(Math.cos(theta) * horiz, elev * 0.72, Math.sin(theta) * horiz);
                        double spd = (speedMin + (speedMax - speedMin) * Curve.hash01(s.seed(), salt + 9)) * rScale;
                        double travel = Curve.easeOutCubic(pt) * spd;
                        double lift = -gravity * pt * (0.4 + 0.3 * rScale);
                        pos = s.start().add(dir.scale(travel)).add(0.0, lift, 0.0);
                        velDir = dir.add(0.0, -gravity * 0.5, 0.0);
                    }
                    case RAY_IMPACT_CONE -> {
                        Vec3 bounce = s.basis().forward().scale(-1.0);
                        double spreadA = Curve.signedHash(s.seed(), salt + 10) * 0.85;
                        double spreadB = Curve.signedHash(s.seed(), salt + 11) * 0.85;
                        Vec3 dir = bounce.add(s.basis().right().scale(spreadA)).add(s.basis().up().scale(spreadB)).normalize();
                        double spd = speedMin + (speedMax - speedMin) * Curve.hash01(s.seed(), salt + 12);
                        pos = s.end().add(dir.scale(Curve.easeOutCubic(pt) * spd)).add(0.0, -0.5 * gravity * pt * pt, 0.0);
                        velDir = dir.add(0.0, -gravity * pt, 0.0);
                    }
                    case PATH_MOTES -> {
                        double along = (i + 0.25 + 0.5 * Curve.hash01(s.seed(), salt + 13)) / Math.max(1, count);
                        Vec3 base = s.start().lerp(s.end(), Math.clamp(along, 0.04, 0.96));
                        double driftR = (0.04 + 0.14 * pt) * s.widthScale();
                        double ang = Curve.hash01(s.seed(), salt + 14) * Curve.TAU + pt * 2.2;
                        pos = base.add(s.basis().right().scale(Math.cos(ang) * driftR))
                                .add(s.basis().up().scale(Math.sin(ang) * driftR - 0.5 * gravity * pt * pt));
                        velDir = s.basis().forward();
                    }
                    case SPIRAL_VORTEX_IN, SPIRAL_VORTEX_OUT -> {
                        boolean inward = pattern == EmissionPattern.SPIRAL_VORTEX_IN;
                        double baseAng = Curve.hash01(s.seed(), salt + 15) * Curve.TAU;
                        double spin = baseAng + (inward ? (1.0 - pt) : pt) * 3.8 * (i % 2 == 0 ? 1.0 : -1.0);
                        double radial = (inward ? (1.0 - Curve.easeOutCubic(pt)) : Curve.easeOutCubic(pt))
                                * (0.28 + 0.62 * Curve.hash01(s.seed(), salt + 16)) * rScale;
                        double y = 0.12 + Curve.hash01(s.seed(), salt + 17) * 1.85
                                + (inward ? (1.0 - pt) * 0.45 : pt * 0.55);
                        pos = s.start().add(Math.cos(spin) * radial, y, Math.sin(spin) * radial);
                        velDir = new Vec3(-Math.sin(spin), 0.35, Math.cos(spin));
                    }
                    case RING_PERIMETER -> {
                        double baseAng = (Curve.TAU * i / count) + Curve.signedHash(s.seed(), salt + 18) * 0.12 + s.elapsedTicks() * 0.03;
                        double rad = s.radius() * (0.92 + 0.10 * Curve.hash01(s.seed(), salt + 19));
                        double rise = 0.08 + Curve.easeOutCubic(pt) * (0.45 + 0.35 * Curve.hash01(s.seed(), salt + 20));
                        pos = s.start().add(Math.cos(baseAng) * rad, rise, Math.sin(baseAng) * rad);
                        velDir = new Vec3(0.0, 1.0, 0.0);
                    }
                    case DRIFTING_CLOUD -> {
                        double ang = Curve.hash01(s.seed(), salt + 21) * Curve.TAU + s.elapsedTicks() * (0.012 * (i % 2 == 0 ? 1 : -1));
                        double dist = s.radius() * Math.sqrt(Curve.hash01(s.seed(), salt + 22)) * 0.88;
                        double bob = 0.22 + 0.22 * Math.sin(ang * 2.0 + s.elapsedTicks() * 0.09)
                                + Curve.hash01(s.seed(), salt + 23) * 0.72;
                        pos = s.start().add(Math.cos(ang) * dist, bob, Math.sin(ang) * dist);
                        frame = (int) ((s.elapsedTicks() * 0.20 + i) % flipbook.frames());
                        size = baseSize * (0.75 + 0.55 * Curve.hash01(s.seed(), salt + 24)) * (0.7 + 0.22 * Math.min(4.0, rScale));
                    }
                    default -> pos = s.start();
                }

                int bodyRgb = Curve.lerpColor(p.color, p.shade, Math.min(1.0, pt * 0.85));
                int glowRgb = Curve.lerpColor(p.core, p.color, Math.min(1.0, pt * 0.70));

                if (velocityStretched) {
                    double stretch = size * (1.65 + 1.45 * (1.0 - pt));
                    if (!additiveOnly) {
                        batcher.stretchedBillboard(flipbook, false, pos, velDir, stretch, size * 0.58, frame, bodyRgb, alpha);
                    }
                    if (dualPassGlow || additiveOnly) {
                        batcher.stretchedBillboard(flipbook, true, pos, velDir, stretch * 0.82, size * 0.42, frame, glowRgb, (int) (alpha * 0.92));
                    }
                } else {
                    if (!additiveOnly) {
                        batcher.flipbookBillboard(flipbook, false, pos, size, roll, frame, bodyRgb, alpha);
                    }
                    if (dualPassGlow || additiveOnly) {
                        double glowSize = additiveOnly ? size : size * 0.76;
                        int glowAlpha = additiveOnly ? alpha : (int) (alpha * 0.88);
                        batcher.flipbookBillboard(flipbook, true, pos, glowSize, roll, frame, glowRgb, glowAlpha);
                    }
                }
            }
        }
    }

    /**
     * Camera-crossed scrolling pixel-art ribbon node for hitscan tracers, elemental beams,
     * jagged Arc lightning filaments, braided Strand weaves, and vertical portal columns.
     */
    record RibbonTrackNode(
            float halfWidth,
            float scrollSpeed,
            float tileLength,
            boolean secondaryFilament,
            boolean verticalColumn
    ) implements EffectNode {
        @Override
        public void render(FxRenderTypes.Batcher batcher, RenderState s) {
            if (batcher.full()) {
                return;
            }
            Vec3 a = s.start();
            Vec3 b = verticalColumn ? s.start().add(0.0, 2.35 * Math.max(0.6, s.radius()), 0.0) : s.end();
            Vec3 delta = b.subtract(a);
            double length = delta.length();
            if (length < 0.025) {
                return;
            }

            EffectProfile p = s.profile();
            double fade = s.continuousActive()
                    ? (0.88 + 0.12 * Math.sin(s.elapsedTicks() * 0.85))
                    : Math.pow(1.0 - s.normalizedAge(), 0.65);
            int baseAlpha = (int) Math.round(255.0 * Math.clamp(fade * s.intensity(), 0.0, 1.0));
            if (baseAlpha < 4) {
                return;
            }

            Basis basis = Basis.fromForward(delta);
            int segments = p.isJaggedArc() || p.isBraidedWeave()
                    ? Math.clamp((int) Math.ceil(length / 0.85), 2, 36)
                    : Math.clamp((int) Math.ceil(length / 2.2), 1, 18);

            double w = halfWidth * s.widthScale() * (s.continuousActive()
                    ? (0.94 + 0.10 * Math.sin(s.elapsedTicks() * 1.15))
                    : (0.55 + 0.55 * fade));
            float uScroll = (float) (-s.elapsedTicks() * scrollSpeed);
            int band = p.ribbonBand();

            // Primary ribbon pass (shaded pixel body + additive hot plasma core)
            Vec3 prev = a;
            for (int i = 1; i <= segments && !batcher.full(); i++) {
                double f0 = (double) (i - 1) / segments;
                double f1 = (double) i / segments;
                Vec3 next = a.lerp(b, f1);

                // Subtle jitter on jagged Arc beams (pinned cleanly at start & end!)
                if (p.isJaggedArc() && i < segments) {
                    int tickBucket = (int) (s.elapsedTicks() * 0.75);
                    double jx = Curve.signedHash(s.seed() + tickBucket * 19, i * 2) * 0.085 * s.widthScale();
                    double jy = Curve.signedHash(s.seed() + tickBucket * 19, i * 2 + 1) * 0.085 * s.widthScale();
                    next = next.add(basis.right().scale(jx)).add(basis.up().scale(jy));
                }

                double taper0 = i == 1 ? 0.42 : 1.0;
                double taper1 = i == segments ? 0.55 : 1.0;
                float u0 = uScroll + (float) ((f0 * length) / Math.max(0.25f, tileLength));
                float u1 = uScroll + (float) ((f1 * length) / Math.max(0.25f, tileLength));

                batcher.ribbonSegment(
                        FxTextures.RIBBON_BEAM, false,
                        prev, next,
                        w * 1.35 * taper0, w * 1.35 * taper1,
                        u0, u1, band,
                        p.color, (int) (baseAlpha * 0.82),
                        p.color, (int) (baseAlpha * 0.82)
                );
                batcher.ribbonSegment(
                        FxTextures.RIBBON_BEAM, true,
                        prev, next,
                        w * 0.72 * taper0, w * 0.72 * taper1,
                        u0, u1, band,
                        p.core, baseAlpha,
                        p.core, baseAlpha
                );
                prev = next;
            }

            // Secondary helical / lightning outer filament for elemental beams
            if (secondaryFilament && p != EffectProfile.KINETIC && !batcher.full()) {
                int filSegs = Math.clamp((int) Math.ceil(length / 0.95), 2, 28);
                Vec3 filPrev = a;
                int filBand = p.isJaggedArc() ? 2 : 3;
                for (int i = 1; i <= filSegs && !batcher.full(); i++) {
                    double f1 = (double) i / filSegs;
                    Vec3 q = a.lerp(b, f1);
                    if (i < filSegs) {
                        if (p.isJaggedArc()) {
                            int bucket = (int) (s.elapsedTicks() * 0.9);
                            double spread = 0.15 * s.widthScale();
                            q = q.add(basis.right().scale(Curve.signedHash(s.seed() ^ 0x5bd1e995 + bucket * 13, i * 3) * spread))
                                    .add(basis.up().scale(Curve.signedHash(s.seed() ^ 0x5bd1e995 + bucket * 13, i * 3 + 1) * spread));
                        } else {
                            double phase = f1 * Math.min(24.0, length * 2.1) - s.elapsedTicks() * 0.55;
                            double rad = 0.105 * s.widthScale() * Math.sin(Math.min(1.0, f1 * 4.0) * Math.PI * 0.5);
                            q = q.add(basis.right().scale(Math.cos(phase) * rad)).add(basis.up().scale(Math.sin(phase) * rad));
                        }
                    }
                    float u0 = uScroll * 1.35f + (float) (((i - 1.0) / filSegs) * length / 1.1);
                    float u1 = uScroll * 1.35f + (float) ((f1 * length) / 1.1);
                    batcher.ribbonSegment(
                            FxTextures.RIBBON_BEAM, true,
                            filPrev, q,
                            w * 0.52, w * 0.52,
                            u0, u1, filBand,
                            p.color, (int) (baseAlpha * 0.78),
                            p.core, (int) (baseAlpha * 0.78)
                    );
                    filPrev = q;
                }
            }
        }
    }

    /**
     * Oriented pixel-art shockwave / tactical telegraph ring node with automatic perimeter ribbon detailing
     * on wide boss/ability radii so both 1m impacts and 14m novas stay razor-sharp.
     */
    record RingTrackNode(
            ResourceLocation ringTexture,
            boolean telegraphStyle,
            boolean tiltedSecondary,
            boolean alignToRayNormal,
            float startScale,
            float endScale,
            float yOffset
    ) implements EffectNode {
        @Override
        public void render(FxRenderTypes.Batcher batcher, RenderState s) {
            if (batcher.full()) {
                return;
            }
            EffectProfile p = s.profile();
            double t = s.normalizedAge();
            double fade = telegraphStyle ? (1.0 - t * 0.74) : Math.pow(1.0 - t, 0.82);
            int alpha = (int) Math.round(255.0 * Math.clamp(fade * s.intensity(), 0.0, 1.0));
            if (alpha < 4) {
                return;
            }

            double progress = telegraphStyle ? Curve.easeOutCubic(Math.min(1.0, t * 2.2)) : Curve.easeOutCubic(t);
            double currentRadius = s.radius() * (startScale + (endScale - startScale) * progress);
            Vec3 center = (alignToRayNormal ? s.end() : s.start()).add(0.0, yOffset, 0.0);

            Vec3 axisA;
            Vec3 axisB;
            if (alignToRayNormal) {
                axisA = s.basis().right();
                axisB = s.basis().up();
            } else if (tiltedSecondary) {
                double tilt = 0.48;
                double yaw = (s.seed() & 0xff) * 0.024 + t * 0.45;
                Basis tilted = Basis.fromEulerYXZ((float) tilt, (float) yaw, 0.25f);
                axisA = tilted.right();
                axisB = tilted.forward();
            } else {
                double spin = ((s.seed() % 11) * 0.14) + t * (telegraphStyle ? 0.18 : 0.32);
                axisA = new Vec3(Math.cos(spin), 0.0, Math.sin(spin));
                axisB = new Vec3(-Math.sin(spin), 0.0, Math.cos(spin));
            }

            // Crisp 32x32 pixel-art ring sprite (radius in UV space sits at ~13.5/16 = 0.844 of halfExtent)
            double quadExtent = currentRadius / 0.84;
            if (currentRadius <= 6.5) {
                batcher.planarSprite(ringTexture, false, center, axisA, axisB, quadExtent, p.color, (int) (alpha * 0.88));
                batcher.planarSprite(ringTexture, true, center, axisA, axisB, quadExtent * 0.98, p.core, (int) (alpha * 0.80));
            }

            // High-radius perimeter ribbon so large 4m..15m rings maintain crisp sub-pixel edge definition
            if (currentRadius >= 2.6 && !batcher.full()) {
                int sides = p == EffectProfile.RESONANCE ? 6 : (p == EffectProfile.TAKEN ? 8 : 20);
                double bandW = Math.clamp(0.055 + currentRadius * 0.012, 0.06, 0.22);
                Vec3 first = null;
                Vec3 prev = null;
                for (int i = 0; i <= sides && !batcher.full(); i++) {
                    double ang = (Curve.TAU * (i % sides)) / sides;
                    Vec3 pt = center.add(axisA.scale(Math.cos(ang) * currentRadius)).add(axisB.scale(Math.sin(ang) * currentRadius));
                    if (i == 0) {
                        first = pt;
                    } else {
                        Vec3 target = (i == sides) ? first : pt;
                        batcher.ribbonSegment(
                                FxTextures.RIBBON_BEAM, false,
                                prev, target, bandW * 1.25, bandW * 1.25,
                                i * 0.5f, (i + 1) * 0.5f, p.ribbonBand(),
                                p.shade, (int) (alpha * 0.85), p.color, (int) (alpha * 0.85)
                        );
                        batcher.ribbonSegment(
                                FxTextures.RIBBON_BEAM, true,
                                prev, target, bandW * 0.65, bandW * 0.65,
                                i * 0.5f, (i + 1) * 0.5f, p.ribbonBand(),
                                p.core, (int) (alpha * 0.92), p.core, (int) (alpha * 0.92)
                        );
                    }
                    prev = pt;
                }
            }
        }
    }
}
