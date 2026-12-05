package com.jax.destiny2mc.ageless.fx.api;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Common dispatch API for spawning and controlling multi-track emitters across logical sides,
 * modeled on ChloePrime/AAAParticles AAALevel with NeoForge 1.21.1 CustomPacketPayloads.
 */
public final class AgelessParticleLevel {
    private AgelessParticleLevel() {}

    public static void addParticle(Level level, ParticleEmitterInfo info) {
        addParticle(level, false, info);
    }

    public static void addParticle(Level level, boolean extendedRange, ParticleEmitterInfo info) {
        addParticle(level, extendedRange ? 160.0 : 96.0, info);
    }

    public static void addParticle(Level level, double maxDistance, ParticleEmitterInfo info) {
        if (level == null || info == null) {
            return;
        }
        Vec3 start = info.position();
        Vec3 end = info.endpoint();
        if (!Double.isFinite(start.lengthSqr()) || !Double.isFinite(end.lengthSqr())) {
            return;
        }
        if (level.isClientSide()) {
            FxClientBridge.sink().spawnEmitter(level.dimension().location(), info);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ParticleEmitterInfo seeded = info.seed() == 0 ? info.clone().seed(serverLevel.random.nextInt()) : info;
        EmitterSpawnPayload payload = new EmitterSpawnPayload(serverLevel.dimension().location(), seeded);
        Vec3 ray = end.subtract(start);
        double rayLenSqr = ray.lengthSqr();
        double maxDistSqr = maxDistance * maxDistance;

        for (ServerPlayer player : serverLevel.players()) {
            if (!seeded.isPositionSet()) {
                PacketDistributor.sendToPlayer(player, payload);
                continue;
            }
            Vec3 eye = player.getEyePosition();
            double t = rayLenSqr < 1.0e-8 ? 0.0 : Math.clamp(eye.subtract(start).dot(ray) / rayLenSqr, 0.0, 1.0);
            if (eye.distanceToSqr(start.add(ray.scale(t))) <= maxDistSqr) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public static void setParameterFor(
            Player player,
            EmitterSpace space,
            ResourceLocation effek,
            ResourceLocation emitterName,
            List<DynamicParameter> parameters
    ) {
        if (player == null || effek == null || emitterName == null || parameters == null || parameters.isEmpty()) {
            return;
        }
        if (player.level().isClientSide()) {
            FxClientBridge.sink().updateParameters(space, effek, emitterName, parameters);
        } else if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new EmitterParamPayload(space, effek, emitterName, List.copyOf(parameters)));
        }
    }

    public static void sendTriggerFor(
            Player player,
            EmitterSpace space,
            ResourceLocation effek,
            ResourceLocation emitterName,
            int... triggers
    ) {
        if (player == null || effek == null || emitterName == null || triggers == null || triggers.length == 0) {
            return;
        }
        if (player.level().isClientSide()) {
            FxClientBridge.sink().sendTriggers(space, effek, emitterName, triggers);
        } else if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new EmitterTriggerPayload(space, effek, emitterName, triggers.clone()));
        }
    }

    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(
                EmitterSpawnPayload.TYPE,
                EmitterSpawnPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> FxClientBridge.sink().spawnEmitter(payload.dimension(), payload.info()))
        );
        registrar.playToClient(
                EmitterParamPayload.TYPE,
                EmitterParamPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        FxClientBridge.sink().updateParameters(payload.space(), payload.effek(), payload.emitterName(), payload.parameters()))
        );
        registrar.playToClient(
                EmitterTriggerPayload.TYPE,
                EmitterTriggerPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        FxClientBridge.sink().sendTriggers(payload.space(), payload.effek(), payload.emitterName(), payload.triggers()))
        );
    }

    public record EmitterSpawnPayload(ResourceLocation dimension, ParticleEmitterInfo info) implements CustomPacketPayload {
        public static final Type<EmitterSpawnPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "fx_emitter_spawn"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EmitterSpawnPayload> CODEC =
                CustomPacketPayload.codec(EmitterSpawnPayload::write, EmitterSpawnPayload::read);

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeResourceLocation(dimension);
            info.encode(buf);
        }

        private static EmitterSpawnPayload read(RegistryFriendlyByteBuf buf) {
            return new EmitterSpawnPayload(buf.readResourceLocation(), ParticleEmitterInfo.decode(buf));
        }

        @Override
        public Type<EmitterSpawnPayload> type() {
            return TYPE;
        }
    }

    public record EmitterParamPayload(
            EmitterSpace space,
            ResourceLocation effek,
            ResourceLocation emitterName,
            List<DynamicParameter> parameters
    ) implements CustomPacketPayload {
        public static final Type<EmitterParamPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "fx_emitter_param"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EmitterParamPayload> CODEC =
                CustomPacketPayload.codec(EmitterParamPayload::write, EmitterParamPayload::read);

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeEnum(space);
            buf.writeResourceLocation(effek);
            buf.writeResourceLocation(emitterName);
            int count = Math.min(16, parameters.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                parameters.get(i).write(buf);
            }
        }

        private static EmitterParamPayload read(RegistryFriendlyByteBuf buf) {
            EmitterSpace sp = buf.readEnum(EmitterSpace.class);
            ResourceLocation ef = buf.readResourceLocation();
            ResourceLocation em = buf.readResourceLocation();
            int count = Math.clamp(buf.readVarInt(), 0, 16);
            List<DynamicParameter> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(DynamicParameter.read(buf));
            }
            return new EmitterParamPayload(sp, ef, em, list);
        }

        @Override
        public Type<EmitterParamPayload> type() {
            return TYPE;
        }
    }

    public record EmitterTriggerPayload(
            EmitterSpace space,
            ResourceLocation effek,
            ResourceLocation emitterName,
            int[] triggers
    ) implements CustomPacketPayload {
        public static final Type<EmitterTriggerPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "fx_emitter_trigger"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EmitterTriggerPayload> CODEC =
                CustomPacketPayload.codec(EmitterTriggerPayload::write, EmitterTriggerPayload::read);

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeEnum(space);
            buf.writeResourceLocation(effek);
            buf.writeResourceLocation(emitterName);
            buf.writeVarIntArray(triggers);
        }

        private static EmitterTriggerPayload read(RegistryFriendlyByteBuf buf) {
            return new EmitterTriggerPayload(
                    buf.readEnum(EmitterSpace.class),
                    buf.readResourceLocation(),
                    buf.readResourceLocation(),
                    buf.readVarIntArray(16)
            );
        }

        @Override
        public Type<EmitterTriggerPayload> type() {
            return TYPE;
        }
    }
}
