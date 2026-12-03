package com.jax.destiny2mc.ageless.fx.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Orthonormal local-to-world coordinate frames for oriented rings, impact cones, and entity-bound emitters,
 * mirroring AAAParticles Basis utilities.
 */
@OnlyIn(Dist.CLIENT)
public record Basis(Vec3 right, Vec3 up, Vec3 forward) {
    public static final Basis IDENTITY = new Basis(new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1));

    public static Basis fromForward(Vec3 dir) {
        double lenSqr = dir.lengthSqr();
        Vec3 fwd = lenSqr < 1.0e-8 ? new Vec3(0, 0, 1) : dir.scale(1.0 / Math.sqrt(lenSqr));
        Vec3 ref = Math.abs(fwd.y) > 0.93 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = ref.cross(fwd).normalize();
        Vec3 up = fwd.cross(right).normalize();
        return new Basis(right, up, fwd);
    }

    public static Basis fromEulerYXZ(float pitchRad, float yawRad, float rollRad) {
        float cp = Mth.cos(pitchRad), sp = Mth.sin(pitchRad);
        float cy = Mth.cos(yawRad), sy = Mth.sin(yawRad);
        float cr = Mth.cos(rollRad), sr = Mth.sin(rollRad);

        Vec3 right = new Vec3(cy * cr + sy * sp * sr, cp * sr, -sy * cr + cy * sp * sr);
        Vec3 up = new Vec3(-cy * sr + sy * sp * cr, cp * cr, sy * sr + cy * sp * cr);
        Vec3 forward = new Vec3(sy * cp, -sp, cy * cp);
        return new Basis(right, up, forward);
    }

    public static Basis fromEntityHead(Entity entity, float partialTick) {
        float yawRad = (float) Math.toRadians(-entity.getViewYRot(partialTick));
        float pitchRad = (float) Math.toRadians(entity.getViewXRot(partialTick));
        return fromEulerYXZ(pitchRad, yawRad, 0.0f);
    }

    public static Basis fromEntityBody(Entity entity, float partialTick) {
        float bodyYaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        return fromEulerYXZ(0.0f, (float) Math.toRadians(-bodyYaw), 0.0f);
    }

    public Vec3 toGlobal(Vec3 local) {
        return right.scale(local.x).add(up.scale(local.y)).add(forward.scale(local.z));
    }
}
