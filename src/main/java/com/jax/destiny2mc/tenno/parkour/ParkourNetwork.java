package com.jax.destiny2mc.tenno.parkour;

import com.jax.destiny2mc.tenno.abilities.WarframeAbilityId;
import com.jax.destiny2mc.tenno.abilities.WarframeActiveAbilities;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ParkourNetwork {
    private static final String MOD_ID = "destiny2mc";
    public static final String PROTOCOL_VERSION = "2";

    public static final StreamCodec<ByteBuf, Vec3> VEC3_CODEC = StreamCodec.of(
            (buf, v) -> buf.writeFloat((float) v.x).writeFloat((float) v.y).writeFloat((float) v.z),
            buf -> new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat())
    );

    private ParkourNetwork() {
    }

    public record ManeuverPayload(Maneuver maneuver, Vec3 velocity) implements CustomPacketPayload {
        public static final Type<ManeuverPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "parkour_maneuver")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, ManeuverPayload> STREAM_CODEC = StreamCodec.composite(
                Maneuver.STREAM_CODEC, ManeuverPayload::maneuver,
                VEC3_CODEC, ManeuverPayload::velocity,
                ManeuverPayload::new
        );

        @Override
        public Type<ManeuverPayload> type() {
            return TYPE;
        }
    }

    public record StatePayload(ParkourState state, Vec3 direction) implements CustomPacketPayload {
        public static final Type<StatePayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "parkour_state")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> STREAM_CODEC = StreamCodec.composite(
                ParkourState.STREAM_CODEC, StatePayload::state,
                VEC3_CODEC, StatePayload::direction,
                StatePayload::new
        );

        @Override
        public Type<StatePayload> type() {
            return TYPE;
        }
    }

    public record RemoteManeuverPayload(int entityId, Maneuver maneuver, Vec3 velocity) implements CustomPacketPayload {
        public static final Type<RemoteManeuverPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "parkour_remote_maneuver")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, RemoteManeuverPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, RemoteManeuverPayload::entityId,
                Maneuver.STREAM_CODEC, RemoteManeuverPayload::maneuver,
                VEC3_CODEC, RemoteManeuverPayload::velocity,
                RemoteManeuverPayload::new
        );

        @Override
        public Type<RemoteManeuverPayload> type() {
            return TYPE;
        }
    }

    public record RemoteStatePayload(int entityId, ParkourState state, Vec3 direction) implements CustomPacketPayload {
        public static final Type<RemoteStatePayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "parkour_remote_state")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, RemoteStatePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, RemoteStatePayload::entityId,
                ParkourState.STREAM_CODEC, RemoteStatePayload::state,
                VEC3_CODEC, RemoteStatePayload::direction,
                RemoteStatePayload::new
        );

        @Override
        public Type<RemoteStatePayload> type() {
            return TYPE;
        }
    }

    /** Retained for Void-Bound active ability network compatibility. */
    public record WarframeCastPayload(WarframeAbilityId ability) implements CustomPacketPayload {
        public static final Type<WarframeCastPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "warframe_cast")
        );
        public static final StreamCodec<FriendlyByteBuf, WarframeCastPayload> STREAM_CODEC = StreamCodec.composite(
                WarframeAbilityId.STREAM_CODEC, WarframeCastPayload::ability,
                WarframeCastPayload::new
        );

        @Override
        public Type<WarframeCastPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION).optional();
        registrar.playToServer(ManeuverPayload.TYPE, ManeuverPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ServerParkour.onManeuver(payload, ctx)));
        registrar.playToServer(StatePayload.TYPE, StatePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ServerParkour.onState(payload, ctx)));
        registrar.playToClient(RemoteManeuverPayload.TYPE, RemoteManeuverPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ParkourClientBridge.handleRemoteManeuver(payload)));
        registrar.playToClient(RemoteStatePayload.TYPE, RemoteStatePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ParkourClientBridge.handleRemoteState(payload)));

        PayloadRegistrar castRegistrar = event.registrar("1");
        castRegistrar.playToServer(WarframeCastPayload.TYPE, WarframeCastPayload.STREAM_CODEC, ParkourNetwork::handleWarframeCast);
    }

    private static void handleWarframeCast(WarframeCastPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                WarframeActiveAbilities.tryCast(serverPlayer, payload.ability());
            }
        });
    }
}
