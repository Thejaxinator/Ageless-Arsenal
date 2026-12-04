package com.jax.destiny2mc.cleanroom.ballistics;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.cleanroom.api.WeaponCombatHook;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.network.CleanroomPayloads;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.tenno.TennoGunRegistration;
import com.jax.destiny2mc.weapon.BungieBallisticsHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Clean-room stepped ballistic & explosive ordnance projectile entity.
 * Executes swept block/lag-comp entity raycasts, multi-target pierce, and true radial splash
 * detonations on both block and entity impacts when explosionRadius > 0.
 */
public class CleanroomBulletEntity extends Projectile implements IEntityWithComplexSpawn {
    private static final ResourceKey<DamageType> TENNO_ROUND =
            ResourceKey.create(Registries.DAMAGE_TYPE, TennoGunRegistration.id("tenno_round"));

    private static final EntityDataAccessor<Float> DATA_BLAST_RADIUS =
            SynchedEntityData.defineId(CleanroomBulletEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_VISUAL_ELEMENT =
            SynchedEntityData.defineId(CleanroomBulletEntity.class, EntityDataSerializers.INT);

    private ResourceLocation weaponId = ResourceLocation.fromNamespaceAndPath("destiny2mc", "khvostov_7g_0x");
    private ItemStack weaponSnapshot = ItemStack.EMPTY;
    private CleanroomGunProfile serverProfile = null;
    private Vec3 originPos = Vec3.ZERO;
    private float baseDamage = 4.0f;
    private float headshotMult = 1.5f;
    private float effectiveRange = 64.0f;
    private float gravityPerTick = 0.0025f;
    private float airDrag = 0.01f;
    private float explosionRadius = 0.0f;
    private float splashDamageRatio = 0.0f;
    private int visualElement = 0;
    private boolean empoweredHoned = false;
    private int remainingPierce = 1;
    private int maxLifetimeTicks = 80;
    private boolean tracerVisible = true;
    private final Set<UUID> piercedVictims = new HashSet<>();

    public CleanroomBulletEntity(EntityType<? extends CleanroomBulletEntity> type, Level level) {
        super(type, level);
    }

    public static CleanroomBulletEntity spawn(
            ServerLevel level,
            LivingEntity shooter,
            ItemStack sourceStack,
            CleanroomGunProfile profile,
            Vec3 muzzleOrigin,
            Vec3 direction,
            float speedScale,
            float damageScale,
            boolean tracer,
            boolean empoweredHoned
    ) {
        CleanroomBulletEntity bullet = new CleanroomBulletEntity(CleanroomRegistries.KINETIC_BULLET.get(), level);
        bullet.setOwner(shooter);
        bullet.setPos(muzzleOrigin.x, muzzleOrigin.y, muzzleOrigin.z);
        bullet.originPos = muzzleOrigin;
        bullet.weaponId = profile.weaponId();
        bullet.weaponSnapshot = sourceStack.copy();
        bullet.serverProfile = profile;
        bullet.baseDamage = profile.baseDamage() * damageScale / Math.max(1, profile.pelletsPerShot());
        bullet.headshotMult = profile.headshotMultiplier();
        bullet.effectiveRange = profile.effectiveRangeBlocks();
        bullet.gravityPerTick = profile.gravityPerTick();
        bullet.airDrag = profile.airDrag();
        bullet.explosionRadius = profile.explosionRadiusBlocks();
        bullet.splashDamageRatio = profile.splashDamageRatio();
        bullet.visualElement = profile.visualElement();
        bullet.empoweredHoned = empoweredHoned;
        bullet.entityData.set(DATA_BLAST_RADIUS, bullet.explosionRadius);
        bullet.entityData.set(DATA_VISUAL_ELEMENT, bullet.visualElement);
        bullet.remainingPierce = bullet.explosionRadius >= 2.5f ? 1 : Math.max(1, profile.pierceCount());
        bullet.maxLifetimeTicks = Math.clamp(Math.round(profile.effectiveRangeBlocks() / Math.max(0.35f, profile.muzzleVelocityBpt())) + 16, 12, 160);
        bullet.tracerVisible = tracer;

        Vec3 vel = direction.normalize().scale(profile.muzzleVelocityBpt() * speedScale);
        bullet.setDeltaMovement(vel);
        double horiz = vel.horizontalDistance();
        bullet.setYRot((float) (Mth.atan2(vel.x, vel.z) * Mth.RAD_TO_DEG));
        bullet.setXRot((float) (Mth.atan2(vel.y, horiz) * Mth.RAD_TO_DEG));
        bullet.yRotO = bullet.getYRot();
        bullet.xRotO = bullet.getXRot();
        level.addFreshEntity(bullet);
        return bullet;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BLAST_RADIUS, 0.0f);
        builder.define(DATA_VISUAL_ELEMENT, 0);
    }

    public float getBlastRadius() {
        return this.entityData.get(DATA_BLAST_RADIUS);
    }

    public int getVisualElement() {
        return this.entityData.get(DATA_VISUAL_ELEMENT);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 start = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 end = start.add(motion);

        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (stepServerCollision(serverLevel, start, end)) {
                return;
            }
        } else if (this.level().isClientSide() && getBlastRadius() >= 2.0f) {
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    start.x, start.y, start.z, -motion.x * 0.05, 0.01, -motion.z * 0.05);
            this.level().addParticle(ParticleTypes.FLAME,
                    start.x, start.y, start.z, 0.0, 0.0, 0.0);
        }

        Vec3 next = start.add(motion);
        this.setPos(next.x, next.y, next.z);

        double horiz = motion.horizontalDistance();
        this.setYRot(lerpRotation(this.yRotO, (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG)));
        this.setXRot(lerpRotation(this.xRotO, (float) (Mth.atan2(motion.y, horiz) * Mth.RAD_TO_DEG)));

        float drag = this.airDrag;
        float grav = this.gravityPerTick;
        if (this.isInWater()) {
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.BUBBLE,
                        next.x - motion.x * 0.25, next.y - motion.y * 0.25, next.z - motion.z * 0.25,
                        motion.x, motion.y, motion.z);
            }
            drag = 0.40f;
            grav *= 0.60f;
        }
        this.setDeltaMovement(motion.scale(1.0f - drag).subtract(0.0, grav, 0.0));

        if (this.tickCount >= this.maxLifetimeTicks || start.distanceToSqr(this.originPos) > (double) (effectiveRange * effectiveRange * 2.25f)) {
            if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl && explosionRadius >= 2.5f) {
                detonateExplosion(sl, getOwner(), next, Vec3.ZERO, null);
            }
            this.discard();
        }
    }

    private record SweptHit(LivingEntity target, Vec3 point, boolean headshot, double distSqr) {}

    private boolean stepServerCollision(ServerLevel level, Vec3 start, Vec3 intendedEnd) {
        BlockHitResult blockHit = level.clip(new ClipContext(
                start, intendedEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 clippedEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : intendedEnd;

        Entity rawOwner = this.getOwner();
        AABB searchBounds = new AABB(start, clippedEnd).inflate(1.25);
        List<Entity> candidates = level.getEntities(this, searchBounds, e -> e != null && e.isPickable() && !e.isSpectator());

        List<SweptHit> hits = new ArrayList<>();
        for (Entity candidate : candidates) {
            Entity core = candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
            if (!(core instanceof LivingEntity living) || !living.isAlive() || core == rawOwner) {
                continue;
            }
            if (rawOwner != null && !CombatRules.canDamage(rawOwner, living)) {
                continue;
            }
            if (piercedVictims.contains(living.getUUID())) {
                continue;
            }
            AABB lagBox = LagCompHitboxTracker.resolveTargetBounds(living, rawOwner, 0.14);
            Optional<Vec3> hitOpt = lagBox.contains(start) ? Optional.of(start) : lagBox.clip(start, clippedEnd);
            if (hitOpt.isEmpty()) {
                continue;
            }
            Vec3 hitPoint = hitOpt.get();
            double dSq = start.distanceToSqr(hitPoint);
            if (dSq <= start.distanceToSqr(clippedEnd) + 1.0e-5) {
                boolean weak = LagCompHitboxTracker.isWeakPointHit(living, hitPoint, lagBox);
                hits.add(new SweptHit(living, hitPoint, weak, dSq));
            }
        }

        hits.sort(Comparator.comparingDouble(SweptHit::distSqr));
        Vec3 finalVisualEnd = clippedEnd;
        int traceElem = empoweredHoned ? 1 : (explosionRadius >= 2.5f ? Math.max(1, visualElement) : visualElement);

        for (SweptHit hit : hits) {
            piercedVictims.add(hit.target().getUUID());
            applyCleanroomImpact(level, rawOwner, hit.target(), hit.point(), hit.headshot());
            if (explosionRadius > 0.0f) {
                detonateExplosion(level, rawOwner, hit.point(), start.subtract(hit.point()), hit.target());
            } else if (empoweredHoned) {
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.RESONANCE, hit.point(), hit.point(), 1.6f);
            }
            this.remainingPierce--;
            if (this.remainingPierce <= 0) {
                finalVisualEnd = hit.point();
                if (tracerVisible && explosionRadius < 2.5f) {
                    ServerBallisticsEngine.spawnTracerBeam(level, start, finalVisualEnd, traceElem);
                }
                this.discard();
                return true;
            }
        }

        if (tracerVisible && this.tickCount == 1 && explosionRadius < 2.5f) {
            ServerBallisticsEngine.spawnTracerBeam(level, start, finalVisualEnd, traceElem);
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            Vec3 surfaceNormal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
            if (explosionRadius > 0.0f) {
                detonateExplosion(level, rawOwner, clippedEnd, surfaceNormal, null);
            } else if (empoweredHoned) {
                VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.RESONANCE, clippedEnd, clippedEnd, 1.4f);
            }
            if (rawOwner instanceof ServerPlayer sp) {
                BungieBallisticsHelper.onWallBlockHit(level, sp, start, clippedEnd);
                if (serverProfile != null) {
                    WeaponCombatHook.Registry.active().onBlockHit(level, sp, weaponSnapshot, serverProfile, clippedEnd);
                }
            }
            this.discard();
            return true;
        }
        return false;
    }

    private void detonateExplosion(
            ServerLevel level,
            Entity rawOwner,
            Vec3 impactPoint,
            Vec3 backoffDir,
            LivingEntity directVictim
    ) {
        if (explosionRadius <= 0.0f) {
            return;
        }
        Vec3 losOrigin = backoffDir.lengthSqr() > 1.0e-4
                ? impactPoint.add(backoffDir.normalize().scale(0.25)).add(0.0, 0.15, 0.0)
                : impactPoint.add(0.0, 0.20, 0.0);

        EffectProfile fx = EffectProfile.fromElement(visualElement == 0 ? 1 : visualElement);
        VoxelEffects.emit(level, VoxelCue.Kind.BURST, fx, impactPoint, impactPoint, Math.max(0.85f, explosionRadius * 0.72f));
        VoxelEffects.emit(level, VoxelCue.Kind.RING, fx, impactPoint, impactPoint, explosionRadius * 0.92f);

        if (explosionRadius >= 3.2f) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impactPoint.x, impactPoint.y + 0.15, impactPoint.z, 1, 0, 0, 0, 0);
        } else {
            level.sendParticles(ParticleTypes.EXPLOSION, impactPoint.x, impactPoint.y + 0.15, impactPoint.z, 2, 0.25, 0.2, 0.25, 0.02);
        }
        level.sendParticles(ServerBallisticsEngine.getElementParticle(visualElement == 0 ? 1 : visualElement),
                impactPoint.x, impactPoint.y + 0.25, impactPoint.z,
                Math.min(36, Math.round(explosionRadius * 9)), 0.45 * explosionRadius * 0.35, 0.35, 0.45 * explosionRadius * 0.35, 0.12);

        float vol = explosionRadius >= 3.0f ? 1.15f : 0.72f;
        float pitch = explosionRadius >= 3.0f ? 0.82f : 1.28f;
        ServerBallisticsEngine.playSound(level, impactPoint.x, impactPoint.y, impactPoint.z, "entity.generic.explode", vol, pitch);

        if (rawOwner == null) {
            return;
        }

        DamageSource src = buildCleanroomDamageSource(level, rawOwner);
        AABB blastBox = new AABB(impactPoint, impactPoint).inflate(explosionRadius + 0.5);
        List<LivingEntity> areaTargets = level.getEntitiesOfClass(LivingEntity.class, blastBox,
                e -> e != null && e.isAlive() && !e.isSpectator() && e != rawOwner && CombatRules.canDamage(rawOwner, e));

        for (LivingEntity victim : areaTargets) {
            Vec3 victimCenter = victim.getBoundingBox().getCenter();
            double dist = Math.max(0.0, Math.sqrt(victim.getBoundingBox().distanceToSqr(impactPoint)));
            if (dist > explosionRadius) {
                continue;
            }
            if (victim != directVictim && !hasBlastLineOfSight(level, losOrigin, victim)) {
                continue;
            }

            float falloff = Mth.clamp(1.0f - (float) (dist / (explosionRadius * 1.30)), 0.25f, 1.0f);
            float splashDmg;
            if (victim == directVictim) {
                // Direct hit already dealt baseDamage; add explosive payload / warhead concussion bonus
                splashDmg = baseDamage * splashDamageRatio * 0.35f;
            } else {
                splashDmg = baseDamage * splashDamageRatio * falloff;
            }
            if (rawOwner instanceof ServerPlayer sp && serverProfile != null) {
                splashDmg = WeaponCombatHook.Registry.active().modifyDamage(
                        sp, weaponSnapshot, serverProfile, victim, splashDmg, false, dist);
            }
            if (splashDmg <= 0.05f) {
                continue;
            }

            victim.invulnerableTime = 0;
            if (victim.hurt(src, splashDmg)) {
                Vec3 push = victimCenter.subtract(impactPoint);
                if (push.lengthSqr() > 1.0e-4 && explosionRadius >= 2.2f) {
                    Vec3 kb = push.normalize().scale(0.28 * falloff * Math.min(1.8, explosionRadius * 0.45));
                    victim.push(kb.x, 0.14 * falloff, kb.z);
                    victim.hurtMarked = true;
                }
                boolean killed = !victim.isAlive() || victim.isDeadOrDying();
                if (rawOwner instanceof ServerPlayer sp) {
                    if (serverProfile != null) {
                        WeaponCombatHook.Registry.active().onEntityHit(
                                level, sp, weaponSnapshot, serverProfile, victim, victimCenter, splashDmg, false, killed);
                    }
                    byte flags = (byte) (killed ? 2 : 0);
                    PacketDistributor.sendToPlayer(sp, new CleanroomPayloads.HitConfirmPayload(
                            splashDmg, flags, (float) victimCenter.x, (float) victimCenter.y, (float) victimCenter.z));
                }
            }
        }
    }

    private boolean hasBlastLineOfSight(ServerLevel level, Vec3 origin, LivingEntity victim) {
        Vec3 center = victim.getBoundingBox().getCenter();
        if (level.clip(new ClipContext(origin, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
            return true;
        }
        Vec3 eye = victim.getEyePosition();
        return level.clip(new ClipContext(origin, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void applyCleanroomImpact(ServerLevel level, Entity rawOwner, LivingEntity target, Vec3 hitPos, boolean headshot) {
        double travelDist = originPos.distanceTo(hitPos);
        float falloff = explosionRadius >= 2.5f ? 1.0f : computeDistanceFalloff(travelDist, effectiveRange);
        float damage = baseDamage * falloff * (headshot ? headshotMult : 1.0f);

        if (rawOwner instanceof ServerPlayer sp && serverProfile != null) {
            damage = WeaponCombatHook.Registry.active().modifyDamage(
                    sp, weaponSnapshot, serverProfile, target, damage, headshot, travelDist);
        }

        target.invulnerableTime = 0;
        DamageSource src = buildCleanroomDamageSource(level, rawOwner);
        boolean hurtAccepted = target.hurt(src, Math.max(0.05f, damage));
        if (!hurtAccepted) {
            return;
        }

        boolean killed = !target.isAlive() || target.isDeadOrDying();
        if (rawOwner instanceof ServerPlayer sp) {
            if (serverProfile != null) {
                WeaponCombatHook.Registry.active().onEntityHit(
                        level, sp, weaponSnapshot, serverProfile, target, hitPos, damage, headshot, killed);
            }
            byte flags = (byte) ((headshot ? 1 : 0) | (killed ? 2 : 0));
            PacketDistributor.sendToPlayer(sp, new CleanroomPayloads.HitConfirmPayload(
                    damage, flags, (float) hitPos.x, (float) hitPos.y, (float) hitPos.z));
        }
    }

    private DamageSource buildCleanroomDamageSource(ServerLevel level, Entity rawOwner) {
        Optional<Holder.Reference<DamageType>> tennoRound = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(TENNO_ROUND);
        if (tennoRound.isPresent() && rawOwner != null) {
            return new DamageSource(tennoRound.get(), this, rawOwner);
        }
        return this.damageSources().thrown(this, rawOwner);
    }

    public static float computeDistanceFalloff(double distance, float effectiveRange) {
        if (distance <= effectiveRange) {
            return 1.0f;
        }
        double span = Math.max(12.0, effectiveRange * 0.65);
        float t = (float) Math.clamp((distance - effectiveRange) / span, 0.0, 1.0);
        return Mth.lerp(t, 1.0f, 0.45f);
    }

    public boolean isTracerVisible() {
        return tracerVisible;
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buf) {
        buf.writeResourceLocation(weaponId);
        buf.writeFloat(getXRot());
        buf.writeFloat(getYRot());
        Vec3 v = getDeltaMovement();
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
        buf.writeFloat(gravityPerTick);
        buf.writeFloat(airDrag);
        buf.writeFloat(explosionRadius);
        buf.writeInt(visualElement);
        buf.writeInt(maxLifetimeTicks);
        buf.writeBoolean(tracerVisible);
        Entity owner = getOwner();
        buf.writeInt(owner != null ? owner.getId() : -1);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buf) {
        this.weaponId = buf.readResourceLocation();
        setXRot(buf.readFloat());
        setYRot(buf.readFloat());
        setDeltaMovement(buf.readDouble(), buf.readDouble(), buf.readDouble());
        this.gravityPerTick = buf.readFloat();
        this.airDrag = buf.readFloat();
        this.explosionRadius = buf.readFloat();
        this.visualElement = buf.readInt();
        this.entityData.set(DATA_BLAST_RADIUS, this.explosionRadius);
        this.entityData.set(DATA_VISUAL_ELEMENT, this.visualElement);
        this.maxLifetimeTicks = buf.readInt();
        this.tracerVisible = buf.readBoolean();
        int ownerId = buf.readInt();
        if (ownerId >= 0) {
            Entity owner = level().getEntity(ownerId);
            if (owner != null) {
                setOwner(owner);
            }
        }
    }
}
