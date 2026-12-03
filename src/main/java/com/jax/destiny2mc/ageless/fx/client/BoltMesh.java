package com.jax.destiny2mc.ageless.fx.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.ProjectileLook;
import com.jax.destiny2mc.entity.HiveSoulfireBoltEntity;
import com.jax.destiny2mc.entity.ScorchRocketEntity;
import com.jax.destiny2mc.entity.ShockBoltEntity;
import com.jax.destiny2mc.entity.ShockGrenadeEntity;
import com.jax.destiny2mc.entity.ShrapnelPelletEntity;
import com.jax.destiny2mc.entity.VexSlapBoltEntity;
import com.jax.destiny2mc.entity.VoidAxiomBoltEntity;
import com.jax.destiny2mc.entity.WireRifleBoltEntity;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Renders replicated projectiles (FrontierProjectile, Telesto mines, Outbreak nanites, Scorch rockets,
 * Hive Soulfire bolts, Fallen Shock bolts/grenades, Vex Slap bolts, Void Axiom bolts) using crisp
 * GL_NEAREST pixel-art orb/shard billboards and camera-crossed plasma tail ribbons.
 */
@OnlyIn(Dist.CLIENT)
public final class BoltMesh {
    private BoltMesh() {}

    public static boolean draw(Entity entity, float partial, PoseStack poses, MultiBufferSource buffers) {
        EffectProfile p;
        boolean stuck = false;
        if (entity instanceof FrontierProjectile && entity instanceof ProjectileLook look) {
            p = look.ageless$profile();
            stuck = look.ageless$stuck();
        } else if (entity instanceof HiveSoulfireBoltEntity) {
            p = EffectProfile.SOULFIRE;
        } else if (entity instanceof ShockBoltEntity || entity instanceof WireRifleBoltEntity || entity instanceof ShockGrenadeEntity) {
            p = EffectProfile.ARC;
        } else if (entity instanceof ScorchRocketEntity || entity instanceof VexSlapBoltEntity) {
            p = EffectProfile.SOLAR;
        } else if (entity instanceof VoidAxiomBoltEntity) {
            p = EffectProfile.VOID;
        } else if (entity instanceof ShrapnelPelletEntity) {
            p = EffectProfile.BLAST;
        } else {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(buffers, poses.last().pose(), camera, 48);

        Vec3 vel = entity.getDeltaMovement();
        Vec3 dir = vel.lengthSqr() > 1.0e-4 ? vel.normalize() : new Vec3(0.0, 0.0, 1.0);
        Basis basis = Basis.fromForward(dir);
        Vec3 center = Vec3.ZERO;

        double time = (entity.tickCount + partial) * 0.45;
        double pulse = 0.5 + 0.5 * Math.sin(time + entity.getId());
        int orbFrame = (int) ((entity.tickCount + entity.getId()) / 2) % FxTextures.ORB.frames();
        int shardFrame = (int) ((entity.tickCount + entity.getId()) / 2) % FxTextures.SHARD.frames();

        // Outbreak Perfected / SIVA Nanite swarm: dark-red pixel core + 3 orbiting SIVA crystal shards + micro-ribbons
        if (p == EffectProfile.NANITE) {
            batcher.flipbookBillboard(FxTextures.ORB, false, center, 0.11, time * 0.4, orbFrame, p.shade, 245);
            batcher.flipbookBillboard(FxTextures.MUZZLE, true, center, 0.09, -time * 0.6, orbFrame % 4, p.core, 220);
            for (int i = 0; i < 3; i++) {
                double ang = time * 0.85 + i * (Curve.TAU / 3.0);
                Vec3 mote = basis.right().scale(Math.cos(ang) * 0.14)
                        .add(basis.up().scale(Math.sin(ang) * 0.14))
                        .add(dir.scale(-0.05 * i));
                batcher.flipbookBillboard(FxTextures.SHARD, false, mote, 0.075, ang, (shardFrame + i) % 4, p.color, 250);
                batcher.flipbookBillboard(FxTextures.SHARD, true, mote, 0.055, ang, (shardFrame + i) % 4, p.core, 225);
                batcher.ribbonSegment(
                        FxTextures.RIBBON_BEAM, true,
                        mote.subtract(dir.scale(0.22)), mote,
                        0.018, 0.032, 0.0f, 1.0f, 3,
                        p.color, 90, p.core, 210
                );
            }
            return true;
        }

        // Airborne energy wake ribbon & rocket exhaust plume
        if (!stuck) {
            double speed = vel.length();
            double tailLen = Math.clamp(speed * 0.95, 0.28, 1.65);
            float uScroll = (float) (-time * 0.75);
            Vec3 tailTip = dir.scale(-tailLen);

            batcher.ribbonSegment(
                    FxTextures.RIBBON_BEAM, false,
                    tailTip, center,
                    0.020, 0.075,
                    uScroll, uScroll + 1.25f, p.ribbonBand(),
                    p.shade, 40, p.color, 220
            );
            batcher.ribbonSegment(
                    FxTextures.RIBBON_BEAM, true,
                    dir.scale(-tailLen * 0.78), center,
                    0.012, 0.048,
                    uScroll, uScroll + 1.0f, p.ribbonBand(),
                    p.color, 60, p.core, 245
            );

            if (entity instanceof ScorchRocketEntity || p == EffectProfile.TAKEN || p == EffectProfile.RESONANCE) {
                int smokeFrame = (entity.tickCount * 2) % FxTextures.SMOKE.frames();
                batcher.flipbookBillboard(FxTextures.SMOKE, false, dir.scale(-tailLen * 0.48), 0.14, time * 0.3, smokeFrame, p.shade, 195);
                batcher.flipbookBillboard(FxTextures.SPARK, true, dir.scale(-tailLen * 0.25), 0.11, -time, smokeFrame % 6, p.core, 235);
            }
        }

        // Core pixel-art bolt orb + additive star corona + orbiting elemental prongs (e.g., Telesto attached mine)
        double coreRadius = (stuck ? 0.165 : 0.135) * (1.0 + 0.14 * pulse);
        batcher.flipbookBillboard(FxTextures.ORB, false, center, coreRadius * 1.15, time * 0.35, orbFrame, p.color, 250);
        batcher.flipbookBillboard(FxTextures.ORB, true, center, coreRadius * 0.88, -time * 0.5, orbFrame, p.core, 245);

        if (stuck) {
            // Planted fusion/shock mine renders a subtle pulsing pixel ground ring
            batcher.planarSprite(
                    FxTextures.RING_TELEGRAPH, true,
                    center, basis.right(), basis.up(),
                    0.26 + 0.06 * pulse, p.color, (int) (145 + 75 * pulse)
            );
        }

        int prongs = (p == EffectProfile.VOID || p == EffectProfile.RESONANCE) ? 3 : 4;
        for (int i = 0; i < prongs; i++) {
            double phase = i * (Curve.TAU / prongs) + time * 0.32;
            Vec3 satellite = basis.right().scale(Math.cos(phase))
                    .add(basis.up().scale(Math.sin(phase)))
                    .scale(coreRadius * (1.28 + 0.18 * pulse));
            FxTextures.Flipbook satBook = p.hasShardDebris() ? FxTextures.SHARD : FxTextures.SPARK;
            batcher.flipbookBillboard(satBook, true, satellite, coreRadius * 0.48, phase, i % satBook.frames(), p.core, 225);
        }

        return true;
    }
}
