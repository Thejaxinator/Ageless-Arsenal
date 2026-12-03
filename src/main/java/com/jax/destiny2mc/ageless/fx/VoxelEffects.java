package com.jax.destiny2mc.ageless.fx;

import static com.jax.destiny2mc.ageless.fx.VoxelCue.Kind;

import com.jax.destiny2mc.ageless.fx.api.AgelessParticleLevel;
import com.jax.destiny2mc.ageless.fx.api.DynamicParameter;
import com.jax.destiny2mc.ageless.fx.api.ParticleEmitterInfo;
import com.jax.destiny2mc.frontier.FrontierMob;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server-side visual dispatch facade. Retains 100% backwards compatibility with all existing VoxelEffects
 * call sites while exposing named continuous beams and multi-layer ordnance explosions via AgelessParticleLevel.
 */
public final class VoxelEffects {
    public static final ResourceLocation EFFEK_KINETIC_TRACER =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "kinetic_tracer");
    public static final ResourceLocation EFFEK_ELEMENTAL_TRACE =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "elemental_trace");
    public static final ResourceLocation EFFEK_CONTINUOUS_BEAM =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "continuous_beam");
    public static final ResourceLocation EFFEK_ORDNANCE_EXPLOSION =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "ordnance_explosion");
    public static final ResourceLocation EFFEK_TACTICAL_RING =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "tactical_ring");
    public static final ResourceLocation EFFEK_WARP_BLINK_IN =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "warp_blink_in");
    public static final ResourceLocation EFFEK_WARP_BLINK_OUT =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "warp_blink_out");
    public static final ResourceLocation EFFEK_MIASMA_CLOUD =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "miasma_cloud");
    public static final ResourceLocation EFFEK_FPV_MUZZLE_FLASH =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "fpv_muzzle_flash");

    private VoxelEffects() {}

    public static void trace(ServerLevel level, Vec3 from, Vec3 to, String profile) {
        emit(level, Kind.TRACE, EffectProfile.named(profile, 0), from, to, 1.0f);
    }

    public static void burst(ServerLevel level, Vec3 at, String profile) {
        emit(level, Kind.BURST, EffectProfile.named(profile, 0), at, at, 1.0f);
    }

    /**
     * Emits a true-radius multi-track ordnance explosion (core flash + ground/tilted shockwave rings +
     * billowing pixel-art fireball flipbooks + velocity shrapnel sparks + elemental crystal/rift debris).
     */
    public static void explosion(ServerLevel level, EffectProfile profile, Vec3 center, float radius) {
        if (level == null || !Double.isFinite(center.lengthSqr()) || !Float.isFinite(radius)) {
            return;
        }
        float clamped = Math.clamp(radius, 0.5f, 16.0f);
        ParticleEmitterInfo info = ParticleEmitterInfo.create(EFFEK_ORDNANCE_EXPLOSION)
                .profile(profile)
                .position(center)
                .scale(clamped)
                .parameter(DynamicParameter.PARAM_RADIUS, clamped)
                .parameter(DynamicParameter.PARAM_INTENSITY, 1.25f)
                .seed(level.random.nextInt());
        AgelessParticleLevel.addParticle(level, 112.0, info);
    }

    /**
     * Emits or smoothly updates a named continuous beam emitter (e.g., Kuva Nukor, Trace Rifles, Ignis)
     * keyed to a stable emitter ResourceLocation so rapid ticks coalesce without choppy beam resets.
     */
    public static void beam(
            ServerLevel level,
            ResourceLocation emitterKey,
            Entity boundShooter,
            EffectProfile profile,
            Vec3 from,
            Vec3 to,
            float widthScale
    ) {
        if (level == null || emitterKey == null || !Double.isFinite(from.lengthSqr()) || !Double.isFinite(to.lengthSqr())) {
            return;
        }
        ParticleEmitterInfo info = ParticleEmitterInfo.create(EFFEK_CONTINUOUS_BEAM, emitterKey)
                .profile(profile)
                .position(from)
                .endpoint(to)
                .parameter(DynamicParameter.PARAM_WIDTH_SCALE, Math.clamp(widthScale, 0.25f, 4.0f))
                .seed(level.random.nextInt());
        if (boundShooter != null) {
            info.bindOnEntity(boundShooter);
        }
        AgelessParticleLevel.addParticle(level, 128.0, info);
    }

    public static EffectProfile faction(Entity owner, int element) {
        if (owner instanceof FrontierMob mob) {
            return switch (mob.unit.faction()) {
                case "scorn" -> EffectProfile.DARK_ETHER;
                case "dread" -> EffectProfile.RESONANCE;
                case "taken" -> EffectProfile.TAKEN;
                case "hive" -> EffectProfile.SOULFIRE;
                default -> EffectProfile.fromElement(element);
            };
        }
        return EffectProfile.fromElement(element);
    }

    public static void emit(ServerLevel level, Kind kind, EffectProfile profile, Vec3 from, Vec3 to, float radius) {
        if (level == null || !Double.isFinite(from.lengthSqr()) || !Double.isFinite(to.lengthSqr()) || !Float.isFinite(radius)) {
            return;
        }
        Vec3 ray = to.subtract(from);
        if (ray.lengthSqr() > 512.0 * 512.0) {
            ray = ray.normalize().scale(512.0);
            to = from.add(ray);
        }
        double length2 = ray.lengthSqr();
        VoxelCue cue = new VoxelCue(
                level.dimension().location(),
                kind,
                profile,
                from,
                to,
                Math.clamp(radius, 0.1f, 16.0f),
                level.random.nextInt()
        );
        for (ServerPlayer player : level.players()) {
            double t = length2 < 1.0e-8 ? 0.0 : Math.clamp(player.getEyePosition().subtract(from).dot(ray) / length2, 0.0, 1.0);
            if (player.getEyePosition().distanceToSqr(from.add(ray.scale(t))) < 96.0 * 96.0) {
                PacketDistributor.sendToPlayer(player, cue);
            }
        }
    }
}
