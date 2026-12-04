package com.jax.destiny2mc.cleanroom.network;

import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * NeoForge 1.21.1 CustomPacketPayload + StreamCodec protocol for the clean-room weapon engine.
 * Every serverbound handler validates game state strictly on the main server thread via IPayloadContext#enqueueWork.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class CleanroomPayloads {
    public static final byte RELOAD_START = 0;
    public static final byte RELOAD_CANCEL = 1;
    public static final byte RELOAD_HOLD_ALT = 2;

    public static final byte CUE_FIRE_3P = 0;
    public static final byte CUE_SILENCED_3P = 1;
    public static final byte CUE_RELOAD_EMPTY = 2;
    public static final byte CUE_RELOAD_TACTICAL = 3;
    public static final byte CUE_BOLT = 4;
    public static final byte CUE_DRY_FIRE = 5;

    private CleanroomPayloads() {}

    public record ShootIntentPayload(
            long clientRelMs,
            float pitch,
            float yaw,
            float chargeProgress
    ) implements CustomPacketPayload {
        public static final Type<ShootIntentPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_shoot_intent"));
        public static final StreamCodec<ByteBuf, ShootIntentPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, ShootIntentPayload::clientRelMs,
                ByteBufCodecs.FLOAT, ShootIntentPayload::pitch,
                ByteBufCodecs.FLOAT, ShootIntentPayload::yaw,
                ByteBufCodecs.FLOAT, ShootIntentPayload::chargeProgress,
                ShootIntentPayload::new
        );
        @Override public Type<ShootIntentPayload> type() { return TYPE; }
    }

    public record ReloadIntentPayload(byte mode) implements CustomPacketPayload {
        public static final Type<ReloadIntentPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_reload_intent"));
        public static final StreamCodec<ByteBuf, ReloadIntentPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BYTE, ReloadIntentPayload::mode,
                ReloadIntentPayload::new
        );
        @Override public Type<ReloadIntentPayload> type() { return TYPE; }
    }

    public record AimIntentPayload(boolean aiming) implements CustomPacketPayload {
        public static final Type<AimIntentPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_aim_intent"));
        public static final StreamCodec<ByteBuf, AimIntentPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, AimIntentPayload::aiming,
                AimIntentPayload::new
        );
        @Override public Type<AimIntentPayload> type() { return TYPE; }
    }

    public record BoltIntentPayload(byte action) implements CustomPacketPayload {
        public static final Type<BoltIntentPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_bolt_intent"));
        public static final StreamCodec<ByteBuf, BoltIntentPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BYTE, BoltIntentPayload::action,
                BoltIntentPayload::new
        );
        @Override public Type<BoltIntentPayload> type() { return TYPE; }
    }

    public record ClockSyncPayload(long serverEpochMs) implements CustomPacketPayload {
        public static final Type<ClockSyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_clock_sync"));
        public static final StreamCodec<ByteBuf, ClockSyncPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, ClockSyncPayload::serverEpochMs,
                ClockSyncPayload::new
        );
        @Override public Type<ClockSyncPayload> type() { return TYPE; }
    }

    public record RemoteGunCuePayload(
            int shooterEntityId,
            byte cueType,
            ResourceLocation weaponId,
            float volume,
            float pitch,
            int maxDistanceBlocks
    ) implements CustomPacketPayload {
        public static final Type<RemoteGunCuePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_remote_cue"));
        public static final StreamCodec<ByteBuf, RemoteGunCuePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, RemoteGunCuePayload::shooterEntityId,
                ByteBufCodecs.BYTE, RemoteGunCuePayload::cueType,
                ResourceLocation.STREAM_CODEC, RemoteGunCuePayload::weaponId,
                ByteBufCodecs.FLOAT, RemoteGunCuePayload::volume,
                ByteBufCodecs.FLOAT, RemoteGunCuePayload::pitch,
                ByteBufCodecs.VAR_INT, RemoteGunCuePayload::maxDistanceBlocks,
                RemoteGunCuePayload::new
        );
        @Override public Type<RemoteGunCuePayload> type() { return TYPE; }
    }

    public record HitConfirmPayload(
            float damage,
            byte flags,
            float hitX,
            float hitY,
            float hitZ
    ) implements CustomPacketPayload {
        public static final Type<HitConfirmPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "cr_hit_confirm"));
        public static final StreamCodec<ByteBuf, HitConfirmPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, HitConfirmPayload::damage,
                ByteBufCodecs.BYTE, HitConfirmPayload::flags,
                ByteBufCodecs.FLOAT, HitConfirmPayload::hitX,
                ByteBufCodecs.FLOAT, HitConfirmPayload::hitY,
                ByteBufCodecs.FLOAT, HitConfirmPayload::hitZ,
                HitConfirmPayload::new
        );
        @Override public Type<HitConfirmPayload> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar reg = event.registrar("cleanroom-1");

        reg.playToServer(ShootIntentPayload.TYPE, ShootIntentPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        CleanroomServerEngine.handleShootIntent(player, payload);
                    }
                }));

        reg.playToServer(ReloadIntentPayload.TYPE, ReloadIntentPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        CleanroomServerEngine.handleReloadIntent(player, payload);
                    }
                }));

        reg.playToServer(AimIntentPayload.TYPE, AimIntentPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        CleanroomServerEngine.handleAimIntent(player, payload.aiming());
                    }
                }));

        reg.playToServer(BoltIntentPayload.TYPE, BoltIntentPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        CleanroomServerEngine.handleBoltIntent(player);
                    }
                }));

        reg.playToClient(ClockSyncPayload.TYPE, ClockSyncPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> CleanroomClientBridge.client().onClockSync(payload.serverEpochMs())));

        reg.playToClient(RemoteGunCuePayload.TYPE, RemoteGunCuePayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> CleanroomClientBridge.client().onRemoteCue(payload)));

        reg.playToClient(HitConfirmPayload.TYPE, HitConfirmPayload.STREAM_CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> CleanroomClientBridge.client().onHitConfirm(payload)));
    }
}
