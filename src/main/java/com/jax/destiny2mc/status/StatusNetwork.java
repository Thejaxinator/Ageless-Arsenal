package com.jax.destiny2mc.status;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Network payloads synchronizing active StatusType buffs/debuffs, Super Charge (0..1000),
 * Overguard pool, and nearby enemy status stacks to clients for HUD, Inventory, and Vanguard Bars rendering.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class StatusNetwork {
    private StatusNetwork() {}

    public record SyncPlayerStatuses(
            List<StatusInstance.WireEntry> entries,
            int superEnergy,
            float overguard
    ) implements CustomPacketPayload {
        public static final Type<SyncPlayerStatuses> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "sync_player_statuses"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SyncPlayerStatuses> CODEC = StreamCodec.of(
                (buf, msg) -> {
                    List<StatusInstance.WireEntry> list = msg.entries();
                    int n = Math.min(32, list.size());
                    buf.writeVarInt(n);
                    for (int i = 0; i < n; i++) {
                        StatusInstance.WireEntry e = list.get(i);
                        buf.writeVarInt(e.type().ordinal());
                        buf.writeVarInt(e.stacks());
                        buf.writeVarInt(e.remainingTicks());
                        buf.writeVarInt(e.maxTicks());
                    }
                    buf.writeVarInt(msg.superEnergy());
                    buf.writeFloat(msg.overguard());
                },
                buf -> {
                    int n = Math.clamp(buf.readVarInt(), 0, 32);
                    StatusType[] vals = StatusType.values();
                    List<StatusInstance.WireEntry> out = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        int ord = buf.readVarInt();
                        int stacks = buf.readVarInt();
                        int rem = buf.readVarInt();
                        int max = buf.readVarInt();
                        if (ord >= 0 && ord < vals.length) {
                            out.add(new StatusInstance.WireEntry(vals[ord], stacks, rem, max));
                        }
                    }
                    int superE = Math.clamp(buf.readVarInt(), 0, 1000);
                    float og = Math.max(0f, buf.readFloat());
                    return new SyncPlayerStatuses(List.copyOf(out), superE, og);
                }
        );

        @Override
        public Type<SyncPlayerStatuses> type() {
            return TYPE;
        }
    }

    public record SyncEntityStatuses(
            int entityId,
            List<StatusInstance.WireEntry> entries
    ) implements CustomPacketPayload {
        public static final Type<SyncEntityStatuses> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "sync_entity_statuses"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SyncEntityStatuses> CODEC = StreamCodec.of(
                (buf, msg) -> {
                    buf.writeVarInt(msg.entityId());
                    List<StatusInstance.WireEntry> list = msg.entries();
                    int n = Math.min(16, list.size());
                    buf.writeVarInt(n);
                    for (int i = 0; i < n; i++) {
                        StatusInstance.WireEntry e = list.get(i);
                        buf.writeVarInt(e.type().ordinal());
                        buf.writeVarInt(e.stacks());
                        buf.writeVarInt(e.remainingTicks());
                        buf.writeVarInt(e.maxTicks());
                    }
                },
                buf -> {
                    int eid = buf.readVarInt();
                    int n = Math.clamp(buf.readVarInt(), 0, 16);
                    StatusType[] vals = StatusType.values();
                    List<StatusInstance.WireEntry> out = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        int ord = buf.readVarInt();
                        int stacks = buf.readVarInt();
                        int rem = buf.readVarInt();
                        int max = buf.readVarInt();
                        if (ord >= 0 && ord < vals.length) {
                            out.add(new StatusInstance.WireEntry(vals[ord], stacks, rem, max));
                        }
                    }
                    return new SyncEntityStatuses(eid, List.copyOf(out));
                }
        );

        @Override
        public Type<SyncEntityStatuses> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("status-1").optional();
        registrar.playToClient(SyncPlayerStatuses.TYPE, SyncPlayerStatuses.CODEC, (msg, ctx) ->
                ctx.enqueueWork(() -> StatusClientBridge.get().onPlayerStatuses(msg.entries(), msg.superEnergy(), msg.overguard())));
        registrar.playToClient(SyncEntityStatuses.TYPE, SyncEntityStatuses.CODEC, (msg, ctx) ->
                ctx.enqueueWork(() -> StatusClientBridge.get().onEntityStatuses(msg.entityId(), msg.entries())));
    }

    public static void sendPlayerSnapshot(ServerPlayer player, List<StatusInstance.WireEntry> entries,
                                          int superEnergy, float overguard) {
        if (player == null || player instanceof FakePlayer) return;
        PacketDistributor.sendToPlayer(player, new SyncPlayerStatuses(entries, superEnergy, overguard));
    }

    public static void broadcastEntitySnapshot(LivingEntity entity, List<StatusInstance.WireEntry> entries) {
        if (entity == null || entity.level().isClientSide()) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new SyncEntityStatuses(entity.getId(), entries));
    }
}
