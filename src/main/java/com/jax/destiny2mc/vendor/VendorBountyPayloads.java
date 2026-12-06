package com.jax.destiny2mc.vendor;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class VendorBountyPayloads {
    public static final byte ACT_ACCEPT_BOUNTY = 1;
    public static final byte ACT_CLAIM_BOUNTY = 2;
    public static final byte ACT_ABANDON_BOUNTY = 3;
    public static final byte ACT_BUY_OFFER = 4;
    public static final byte ACT_REFRESH_DAILY = 5;

    private VendorBountyPayloads() {}

    public record VendorSyncPayload(
            int vanguardRep,
            long boardDay,
            int refreshSalt,
            List<String> activeIds,
            Map<String, Integer> progress,
            List<String> claimedIds
    ) implements CustomPacketPayload {
        public static final Type<VendorSyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "vendor_sync_80"));

        public static final StreamCodec<ByteBuf, VendorSyncPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public VendorSyncPayload decode(ByteBuf buf) {
                int rep = ByteBufCodecs.VAR_INT.decode(buf);
                long day = ByteBufCodecs.VAR_LONG.decode(buf);
                int salt = ByteBufCodecs.VAR_INT.decode(buf);
                int actLen = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 32);
                List<String> active = new ArrayList<>(actLen);
                for (int i = 0; i < actLen; i++) active.add(ByteBufCodecs.STRING_UTF8.decode(buf));
                int progLen = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 32);
                Map<String, Integer> prog = new LinkedHashMap<>(progLen);
                for (int i = 0; i < progLen; i++) {
                    prog.put(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf));
                }
                int clmLen = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 64);
                List<String> claimed = new ArrayList<>(clmLen);
                for (int i = 0; i < clmLen; i++) claimed.add(ByteBufCodecs.STRING_UTF8.decode(buf));
                return new VendorSyncPayload(rep, day, salt, List.copyOf(active), Map.copyOf(prog), List.copyOf(claimed));
            }

            @Override
            public void encode(ByteBuf buf, VendorSyncPayload val) {
                ByteBufCodecs.VAR_INT.encode(buf, val.vanguardRep());
                ByteBufCodecs.VAR_LONG.encode(buf, val.boardDay());
                ByteBufCodecs.VAR_INT.encode(buf, val.refreshSalt());
                ByteBufCodecs.VAR_INT.encode(buf, val.activeIds().size());
                for (String s : val.activeIds()) ByteBufCodecs.STRING_UTF8.encode(buf, s);
                ByteBufCodecs.VAR_INT.encode(buf, val.progress().size());
                for (var e : val.progress().entrySet()) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, e.getKey());
                    ByteBufCodecs.VAR_INT.encode(buf, e.getValue());
                }
                ByteBufCodecs.VAR_INT.encode(buf, val.claimedIds().size());
                for (String s : val.claimedIds()) ByteBufCodecs.STRING_UTF8.encode(buf, s);
            }
        };

        @Override
        public Type<VendorSyncPayload> type() {
            return TYPE;
        }
    }

    public record VendorActionPayload(
            byte action,
            int offerId,
            String bountyId
    ) implements CustomPacketPayload {
        public static final Type<VendorActionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "vendor_action_80"));

        public static final StreamCodec<ByteBuf, VendorActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BYTE, VendorActionPayload::action,
                ByteBufCodecs.VAR_INT, VendorActionPayload::offerId,
                ByteBufCodecs.STRING_UTF8, VendorActionPayload::bountyId,
                VendorActionPayload::new
        );

        @Override
        public Type<VendorActionPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("ageless-vendor-1").optional();
        registrar.playToClient(VendorSyncPayload.TYPE, VendorSyncPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> VendorBountyState.applyClientSync(
                        payload.vanguardRep(),
                        payload.boardDay(),
                        payload.refreshSalt(),
                        payload.activeIds(),
                        payload.progress(),
                        payload.claimedIds()
                )));
        registrar.playToServer(VendorActionPayload.TYPE, VendorActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        VendorBountyState.handleAction(sp, payload);
                    }
                }));
    }
}
