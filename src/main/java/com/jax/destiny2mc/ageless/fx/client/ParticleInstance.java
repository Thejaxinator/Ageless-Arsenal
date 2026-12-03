package com.jax.destiny2mc.ageless.fx.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.api.DynamicParameter;
import com.jax.destiny2mc.ageless.fx.api.EmitterSpace;
import com.jax.destiny2mc.ageless.fx.api.ParticleEmitterInfo;
import java.lang.ref.WeakReference;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

/**
 * Live runtime state for an active one-shot or named continuous emitter, handling entity/head-space binding,
 * dynamic parameter updates, stage triggers, and frame-rate-independent smooth beam endpoint tracking.
 */
@OnlyIn(Dist.CLIENT)
public final class ParticleInstance {
    private final EffectDefinition definition;
    private final @Nullable ResourceLocation emitterName;
    private final EmitterSpace space;
    private EffectProfile profile;
    private final long birthTick;
    private long lastKeepAliveTick;
    private int lifetimeTicks;
    private int seed;
    private boolean presented;
    private boolean stopped;

    private Vec3 targetStart;
    private Vec3 targetEnd;
    private Vec3 smoothStart;
    private Vec3 smoothEnd;
    private double lastRenderNow = -1.0;

    private final @Nullable WeakReference<Entity> boundEntity;
    private final boolean useHeadSpace;
    private final boolean hasEntitySpaceOffset;
    private final Vec3 entitySpaceOffset;
    private final Vec3 explicitRotation;
    private final boolean hasExplicitRotation;

    private float radius = 1.0f;
    private float intensity = 1.0f;
    private float widthScale = 1.0f;

    public ParticleInstance(EffectDefinition definition, ParticleEmitterInfo info, ClientLevel level, long nowTick) {
        this.definition = definition;
        this.emitterName = info.emitter();
        this.space = info.space();
        this.profile = info.profile();
        this.birthTick = nowTick;
        this.lastKeepAliveTick = nowTick;
        this.seed = info.seed();

        this.targetStart = info.position();
        this.targetEnd = info.isEndpointSet() ? info.endpoint() : this.targetStart;
        this.smoothStart = this.targetStart;
        this.smoothEnd = this.targetEnd;

        this.radius = info.parameterOrDefault(DynamicParameter.PARAM_RADIUS, (float) info.scaleVec().x);
        this.intensity = info.parameterOrDefault(DynamicParameter.PARAM_INTENSITY, 1.0f);
        this.widthScale = info.parameterOrDefault(DynamicParameter.PARAM_WIDTH_SCALE, 1.0f);
        float durScale = Math.clamp(info.parameterOrDefault(DynamicParameter.PARAM_DURATION_SCALE, 1.0f), 0.25f, 4.0f);
        this.lifetimeTicks = Math.max(2, Math.round(definition.baseLifetimeTicks() * durScale));

        if (info.hasBoundEntity() && level != null) {
            Entity e = level.getEntity(info.boundEntityId());
            this.boundEntity = e != null ? new WeakReference<>(e) : null;
        } else {
            this.boundEntity = null;
        }
        this.useHeadSpace = info.usingEntityHeadSpace();
        this.hasEntitySpaceOffset = info.isEntitySpaceRelativePosSet();
        this.entitySpaceOffset = info.entitySpaceOffset();
        this.hasExplicitRotation = info.isRotationSet();
        this.explicitRotation = info.rotationVec();
    }

    public EffectDefinition definition() { return definition; }
    public @Nullable ResourceLocation emitterName() { return emitterName; }
    public EmitterSpace space() { return space; }
    public EffectProfile profile() { return profile; }
    public Vec3 peekTargetStart() { return targetStart; }
    public Vec3 peekTargetEnd() { return targetEnd; }

    /** Refreshes a named continuous emitter (e.g., Nukor / Trace beam) with new ray targets without resetting phase. */
    public void refreshFrom(ParticleEmitterInfo update, long nowTick) {
        this.profile = update.profile();
        this.lastKeepAliveTick = nowTick;
        if (update.isPositionSet()) {
            this.targetStart = update.position();
        }
        if (update.isEndpointSet()) {
            this.targetEnd = update.endpoint();
        }
        applyParameters(update.parameters());
        for (int trig : update.triggers()) {
            onTrigger(trig);
        }
    }

    public void refreshBeamEndpoints(Vec3 from, Vec3 to, long nowTick) {
        this.lastKeepAliveTick = nowTick;
        this.targetStart = from;
        this.targetEnd = to;
    }

    public void applyParameters(List<DynamicParameter> params) {
        for (int i = 0; i < params.size(); i++) {
            DynamicParameter p = params.get(i);
            switch (p.index()) {
                case DynamicParameter.PARAM_RADIUS -> this.radius = Math.clamp(p.value(), 0.1f, 24.0f);
                case DynamicParameter.PARAM_INTENSITY -> this.intensity = Math.clamp(p.value(), 0.05f, 3.0f);
                case DynamicParameter.PARAM_WIDTH_SCALE -> this.widthScale = Math.clamp(p.value(), 0.2f, 4.0f);
                default -> {}
            }
        }
    }

    public void onTrigger(int triggerId) {
        if (triggerId == 1) {
            this.stopped = true;
        }
    }

    public boolean isExpired(long gameTime) {
        if (stopped) {
            return true;
        }
        if (definition.continuousKeepAlive()) {
            return (gameTime - lastKeepAliveTick) > definition.baseLifetimeTicks();
        }
        int grace = presented ? 0 : 6;
        return (gameTime - birthTick) >= (lifetimeTicks + grace);
    }

    public void render(
            FxRenderTypes.Batcher batcher,
            Vec3 cameraEye,
            double nowTicks,
            float partialTick,
            @Nullable Vec3 fpvMuzzleOverride
    ) {
        double dt = lastRenderNow < 0.0 ? 1.0 : Math.max(0.0, nowTicks - lastRenderNow);
        lastRenderNow = nowTicks;

        double elapsed = Math.max(0.0, nowTicks - birthTick);
        if (!presented && !definition.continuousKeepAlive() && lifetimeTicks <= 18) {
            elapsed = Math.min(elapsed, lifetimeTicks * 0.22);
        }
        presented = true;

        boolean continuousLive = false;
        double normAge;
        if (definition.continuousKeepAlive()) {
            double sinceRefresh = Math.max(0.0, nowTicks - lastKeepAliveTick);
            if (sinceRefresh <= 2.2) {
                continuousLive = true;
                normAge = 0.25;
            } else {
                normAge = Math.clamp((sinceRefresh - 2.2) / Math.max(1.0, definition.baseLifetimeTicks() - 2.0), 0.0, 1.0);
                if (normAge >= 1.0) {
                    return;
                }
            }
        } else {
            normAge = elapsed / Math.max(1, lifetimeTicks);
            if (normAge >= 1.0) {
                return;
            }
        }

        // Smooth sub-tick exponential pursuit for continuous beam endpoints
        if (definition.continuousKeepAlive()) {
            double alpha = 1.0 - Math.exp(-dt * 1.85);
            this.smoothStart = this.smoothStart.lerp(this.targetStart, alpha);
            this.smoothEnd = this.smoothEnd.lerp(this.targetEnd, alpha);
        } else {
            this.smoothStart = this.targetStart;
            this.smoothEnd = this.targetEnd;
        }

        Vec3 resolvedStart = this.smoothStart;
        Vec3 resolvedEnd = this.smoothEnd;
        Basis basis;

        // Entity-space / head-space live binding (mirrors AAAParticles PreDrawCallback)
        Entity entity = boundEntity != null ? boundEntity.get() : null;
        if (entity != null && entity.isAlive() && (useHeadSpace || hasEntitySpaceOffset) && !definition.continuousKeepAlive()) {
            double ex = Mth.lerp(partialTick, entity.xOld, entity.getX());
            double ey = Mth.lerp(partialTick, entity.yOld, entity.getY()) + (useHeadSpace ? entity.getEyeHeight() : 0.0);
            double ez = Mth.lerp(partialTick, entity.zOld, entity.getZ());
            basis = useHeadSpace ? Basis.fromEntityHead(entity, partialTick) : Basis.fromEntityBody(entity, partialTick);
            resolvedStart = new Vec3(ex, ey, ez).add(basis.toGlobal(entitySpaceOffset));
            resolvedEnd = resolvedStart;
        } else if (hasExplicitRotation) {
            basis = Basis.fromEulerYXZ((float) explicitRotation.x, (float) explicitRotation.y, (float) explicitRotation.z);
        } else {
            Vec3 ray = resolvedEnd.subtract(resolvedStart);
            basis = ray.lengthSqr() > 1.0e-5 ? Basis.fromForward(ray) : Basis.IDENTITY;
        }

        Vec3 camRelStart = space == EmitterSpace.WORLD ? resolvedStart.subtract(cameraEye) : resolvedStart;
        Vec3 camRelEnd = space == EmitterSpace.WORLD ? resolvedEnd.subtract(cameraEye) : resolvedEnd;

        if (fpvMuzzleOverride != null) {
            camRelStart = fpvMuzzleOverride;
            Vec3 newRay = camRelEnd.subtract(camRelStart);
            if (newRay.lengthSqr() > 1.0e-5) {
                basis = Basis.fromForward(newRay);
            }
        }

        EffectNode.RenderState renderState = new EffectNode.RenderState(
                profile,
                camRelStart,
                camRelEnd,
                basis,
                normAge,
                elapsed,
                radius,
                intensity * (definition.continuousKeepAlive() && !continuousLive ? (float) (1.0 - normAge) : 1.0f),
                widthScale,
                seed,
                continuousLive
        );
        definition.render(batcher, renderState);
    }
}
