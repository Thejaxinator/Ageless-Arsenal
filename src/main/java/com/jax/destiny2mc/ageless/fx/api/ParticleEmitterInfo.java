package com.jax.destiny2mc.ageless.fx.api;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Fluent descriptor for spawning or updating a multi-track hybrid sprite/ribbon emitter.
 * Modeled directly on ChloePrime/AAAParticles ParticleEmitterInfo with compact bitflag wire serialization,
 * extended with ray endpoint deltas (for world-border precision) and EffectProfile palette ramps.
 */
public final class ParticleEmitterInfo implements Cloneable {
    private static final int FLAG_HAS_EMITTER = 1;
    private static final int FLAG_HAS_POS = 1 << 1;
    private static final int FLAG_HAS_END = 1 << 2;
    private static final int FLAG_HAS_ROT = 1 << 3;
    private static final int FLAG_HAS_SCALE = 1 << 4;
    private static final int FLAG_BOUND_ENTITY = 1 << 5;
    private static final int FLAG_ENTITY_SPACE_POS = 1 << 6;
    private static final int FLAG_HEAD_SPACE = 1 << 7;
    private static final int FLAG_HAS_PARAMS = 1 << 8;
    private static final int FLAG_HAS_TRIGGERS = 1 << 9;
    private static final int FLAG_HAS_SPACE = 1 << 10;

    private final ResourceLocation effek;
    private final @Nullable ResourceLocation emitter;
    private EffectProfile profile = EffectProfile.KINETIC;
    private EmitterSpace space = EmitterSpace.WORLD;
    private int flags;
    private double x, y, z;
    private float endDx, endDy, endDz;
    private float rotX, rotY, rotZ;
    private float scaleX = 1.0f, scaleY = 1.0f, scaleZ = 1.0f;
    private int boundEntityId = -1;
    private float esX, esY, esZ;
    private int seed;
    private final List<DynamicParameter> parameters = new ArrayList<>(2);
    private final List<Integer> triggers = new ArrayList<>(1);

    public ParticleEmitterInfo(ResourceLocation effek, @Nullable ResourceLocation emitter) {
        this.effek = effek;
        this.emitter = emitter;
        if (emitter != null) {
            this.flags |= FLAG_HAS_EMITTER;
        }
    }

    public static ParticleEmitterInfo create(ResourceLocation effek) {
        return new ParticleEmitterInfo(effek, null);
    }

    public static ParticleEmitterInfo create(ResourceLocation effek, @Nullable ResourceLocation emitterName) {
        return new ParticleEmitterInfo(effek, emitterName);
    }

    public ResourceLocation effek() { return effek; }
    public @Nullable ResourceLocation emitter() { return emitter; }
    public EffectProfile profile() { return profile; }
    public EmitterSpace space() { return space; }
    public int seed() { return seed; }

    public boolean hasEmitter() { return (flags & FLAG_HAS_EMITTER) != 0 && emitter != null; }
    public boolean isPositionSet() { return (flags & FLAG_HAS_POS) != 0; }
    public boolean isEndpointSet() { return (flags & FLAG_HAS_END) != 0; }
    public boolean isRotationSet() { return (flags & FLAG_HAS_ROT) != 0; }
    public boolean isScaleSet() { return (flags & FLAG_HAS_SCALE) != 0; }
    public boolean hasBoundEntity() { return (flags & FLAG_BOUND_ENTITY) != 0; }
    public boolean isEntitySpaceRelativePosSet() { return (flags & FLAG_ENTITY_SPACE_POS) != 0; }
    public boolean usingEntityHeadSpace() { return (flags & FLAG_HEAD_SPACE) != 0; }
    public boolean hasParameters() { return (flags & FLAG_HAS_PARAMS) != 0 && !parameters.isEmpty(); }
    public boolean hasTriggers() { return (flags & FLAG_HAS_TRIGGERS) != 0 && !triggers.isEmpty(); }

    public ParticleEmitterInfo profile(EffectProfile profile) {
        this.profile = profile != null ? profile : EffectProfile.KINETIC;
        return this;
    }

    public ParticleEmitterInfo space(EmitterSpace space) {
        this.space = space != null ? space : EmitterSpace.WORLD;
        if (this.space != EmitterSpace.WORLD) {
            this.flags |= FLAG_HAS_SPACE;
        } else {
            this.flags &= ~FLAG_HAS_SPACE;
        }
        return this;
    }

    public ParticleEmitterInfo position(Vec3 pos) {
        return position(pos.x, pos.y, pos.z);
    }

    public ParticleEmitterInfo position(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.flags |= FLAG_HAS_POS;
        return this;
    }

    public ParticleEmitterInfo endpoint(double ex, double ey, double ez) {
        return endpoint(new Vec3(ex, ey, ez));
    }

    public ParticleEmitterInfo endpoint(Vec3 end) {
        if (!isPositionSet()) {
            position(end);
        }
        Vec3 delta = end.subtract(this.x, this.y, this.z);
        if (delta.lengthSqr() > 512.0 * 512.0) {
            delta = delta.normalize().scale(512.0);
        }
        this.endDx = (float) delta.x;
        this.endDy = (float) delta.y;
        this.endDz = (float) delta.z;
        this.flags |= FLAG_HAS_END;
        return this;
    }

    public ParticleEmitterInfo rotation(float pitchRad, float yawRad, float rollRad) {
        this.rotX = pitchRad;
        this.rotY = yawRad;
        this.rotZ = rollRad;
        this.flags |= FLAG_HAS_ROT;
        return this;
    }

    public ParticleEmitterInfo scale(float uniform) {
        return scale(uniform, uniform, uniform);
    }

    public ParticleEmitterInfo scale(float sx, float sy, float sz) {
        this.scaleX = sx;
        this.scaleY = sy;
        this.scaleZ = sz;
        this.flags |= FLAG_HAS_SCALE;
        return this;
    }

    public ParticleEmitterInfo bindOnEntity(Entity entity) {
        if (entity != null) {
            this.boundEntityId = entity.getId();
            this.flags |= FLAG_BOUND_ENTITY;
        }
        return this;
    }

    public ParticleEmitterInfo bindOnEntityId(int entityId) {
        if (entityId >= 0) {
            this.boundEntityId = entityId;
            this.flags |= FLAG_BOUND_ENTITY;
        }
        return this;
    }

    public ParticleEmitterInfo entitySpaceRelativePosition(double rx, double ry, double rz) {
        this.esX = (float) rx;
        this.esY = (float) ry;
        this.esZ = (float) rz;
        this.flags |= FLAG_ENTITY_SPACE_POS;
        return this;
    }

    public ParticleEmitterInfo useEntityHeadSpace(boolean enabled) {
        if (enabled) {
            this.flags |= FLAG_HEAD_SPACE;
        } else {
            this.flags &= ~FLAG_HEAD_SPACE;
        }
        return this;
    }

    public ParticleEmitterInfo parameter(int index, float value) {
        this.parameters.add(new DynamicParameter(index, value));
        this.flags |= FLAG_HAS_PARAMS;
        return this;
    }

    public ParticleEmitterInfo trigger(int index) {
        this.triggers.add(index);
        this.flags |= FLAG_HAS_TRIGGERS;
        return this;
    }

    public ParticleEmitterInfo seed(int seed) {
        this.seed = seed;
        return this;
    }

    public Vec3 position() {
        return isPositionSet() ? new Vec3(x, y, z) : Vec3.ZERO;
    }

    public Vec3 endpoint() {
        return isEndpointSet() ? new Vec3(x + endDx, y + endDy, z + endDz) : position();
    }

    public Vec3 rotationVec() {
        return isRotationSet() ? new Vec3(rotX, rotY, rotZ) : Vec3.ZERO;
    }

    public Vec3 scaleVec() {
        return isScaleSet() ? new Vec3(scaleX, scaleY, scaleZ) : new Vec3(1.0, 1.0, 1.0);
    }

    public int boundEntityId() { return boundEntityId; }
    public Vec3 entitySpaceOffset() { return new Vec3(esX, esY, esZ); }
    public List<DynamicParameter> parameters() { return parameters; }
    public List<Integer> triggers() { return triggers; }

    public float parameterOrDefault(int index, float fallback) {
        for (int i = parameters.size() - 1; i >= 0; i--) {
            DynamicParameter p = parameters.get(i);
            if (p.index() == index) {
                return p.value();
            }
        }
        return fallback;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(effek);
        buf.writeEnum(profile);
        buf.writeVarInt(flags);
        buf.writeInt(seed);
        if ((flags & FLAG_HAS_SPACE) != 0) {
            buf.writeEnum(space);
        }
        if (hasEmitter()) {
            buf.writeResourceLocation(emitter);
        }
        if (isPositionSet()) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
        }
        if (isEndpointSet()) {
            buf.writeFloat(endDx);
            buf.writeFloat(endDy);
            buf.writeFloat(endDz);
        }
        if (isRotationSet()) {
            buf.writeFloat(rotX);
            buf.writeFloat(rotY);
            buf.writeFloat(rotZ);
        }
        if (isScaleSet()) {
            buf.writeFloat(scaleX);
            buf.writeFloat(scaleY);
            buf.writeFloat(scaleZ);
        }
        if (hasBoundEntity()) {
            buf.writeVarInt(boundEntityId);
        }
        if (isEntitySpaceRelativePosSet()) {
            buf.writeFloat(esX);
            buf.writeFloat(esY);
            buf.writeFloat(esZ);
        }
        if (hasParameters()) {
            int count = Math.min(16, parameters.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                parameters.get(i).write(buf);
            }
        }
        if (hasTriggers()) {
            int count = Math.min(16, triggers.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                buf.writeVarInt(triggers.get(i));
            }
        }
    }

    public static ParticleEmitterInfo decode(FriendlyByteBuf buf) {
        ResourceLocation effek = buf.readResourceLocation();
        EffectProfile profile = buf.readEnum(EffectProfile.class);
        int flags = buf.readVarInt();
        int seed = buf.readInt();
        EmitterSpace space = (flags & FLAG_HAS_SPACE) != 0 ? buf.readEnum(EmitterSpace.class) : EmitterSpace.WORLD;
        ResourceLocation emitter = (flags & FLAG_HAS_EMITTER) != 0 ? buf.readResourceLocation() : null;
        ParticleEmitterInfo info = new ParticleEmitterInfo(effek, emitter);
        info.profile = profile;
        info.flags = flags;
        info.seed = seed;
        info.space = space;
        if ((flags & FLAG_HAS_POS) != 0) {
            info.x = buf.readDouble();
            info.y = buf.readDouble();
            info.z = buf.readDouble();
        }
        if ((flags & FLAG_HAS_END) != 0) {
            info.endDx = buf.readFloat();
            info.endDy = buf.readFloat();
            info.endDz = buf.readFloat();
        }
        if ((flags & FLAG_HAS_ROT) != 0) {
            info.rotX = buf.readFloat();
            info.rotY = buf.readFloat();
            info.rotZ = buf.readFloat();
        }
        if ((flags & FLAG_HAS_SCALE) != 0) {
            info.scaleX = buf.readFloat();
            info.scaleY = buf.readFloat();
            info.scaleZ = buf.readFloat();
        }
        if ((flags & FLAG_BOUND_ENTITY) != 0) {
            info.boundEntityId = buf.readVarInt();
        }
        if ((flags & FLAG_ENTITY_SPACE_POS) != 0) {
            info.esX = buf.readFloat();
            info.esY = buf.readFloat();
            info.esZ = buf.readFloat();
        }
        if ((flags & FLAG_HAS_PARAMS) != 0) {
            int count = Math.clamp(buf.readVarInt(), 0, 16);
            for (int i = 0; i < count; i++) {
                info.parameters.add(DynamicParameter.read(buf));
            }
        }
        if ((flags & FLAG_HAS_TRIGGERS) != 0) {
            int count = Math.clamp(buf.readVarInt(), 0, 16);
            for (int i = 0; i < count; i++) {
                info.triggers.add(buf.readVarInt());
            }
        }
        return info;
    }

    @Override
    public ParticleEmitterInfo clone() {
        ParticleEmitterInfo copy = new ParticleEmitterInfo(this.effek, this.emitter);
        copy.profile = this.profile;
        copy.space = this.space;
        copy.flags = this.flags;
        copy.x = this.x;
        copy.y = this.y;
        copy.z = this.z;
        copy.endDx = this.endDx;
        copy.endDy = this.endDy;
        copy.endDz = this.endDz;
        copy.rotX = this.rotX;
        copy.rotY = this.rotY;
        copy.rotZ = this.rotZ;
        copy.scaleX = this.scaleX;
        copy.scaleY = this.scaleY;
        copy.scaleZ = this.scaleZ;
        copy.boundEntityId = this.boundEntityId;
        copy.esX = this.esX;
        copy.esY = this.esY;
        copy.esZ = this.esZ;
        copy.seed = this.seed;
        copy.parameters.addAll(this.parameters);
        copy.triggers.addAll(this.triggers);
        return copy;
    }
}
