package com.jax.destiny2mc.progression;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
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
 * NeoForge 1.21.1 CustomPacketPayload + StreamCodec network bridge for 8.0 Progression,
 * Multi-Row Perk Swapping, Item Locking, Foundry Engram Crafting & Single-Column Reroll,
 * Wallet sync, Polarization, Exotic Awakening/Catalysts, Dismantling, Double-Tap Jam Clear,
 * and Server-Validated Creative Perk Forge Testing Actions (`14`, `15`).
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class ProgressionPayloads {
    public static final byte ACTION_CLEAR_JAM = 1;
    public static final byte ACTION_DISMANTLE_SLOT = 2;
    public static final byte ACTION_DESTINY_POLARIZE = 3;
    public static final byte ACTION_WARFRAME_FORMA = 4;
    public static final byte ACTION_EXOTIC_AWAKEN = 5;
    public static final byte ACTION_INSTALL_CATALYST = 6;
    public static final byte ACTION_ARMOR_POLARIZE = 7;
    public static final byte ACTION_EVOLVE_KHVOSTOV = 8;
    public static final byte ACTION_PIN_NODE = 9;
    public static final byte ACTION_SELECT_PERK_ROW = 10;
    public static final byte ACTION_TOGGLE_LOCK = 11;
    public static final byte ACTION_FOUNDRY_REFACTOR = 12;
    public static final byte ACTION_FOUNDRY_ENGRAM_CRAFT = 13;
    public static final byte ACTION_CREATIVE_SET_PERK = 14;
    public static final byte ACTION_CREATIVE_SANDBOX_OP = 15;

    private ProgressionPayloads() {}

    public record WalletSyncPayload(
            int glimmer,
            int modComponents,
            int legendaryShards,
            int enhancementCores,
            int telemetryTicks,
            int gunsmithRank,
            int unlockedExotics,
            List<String> unlockedExoticIds
    ) implements CustomPacketPayload {
        public static final Type<WalletSyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "wallet_sync_80"));

        public static final StreamCodec<ByteBuf, WalletSyncPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public WalletSyncPayload decode(ByteBuf buf) {
                int glimmer = ByteBufCodecs.VAR_INT.decode(buf);
                int modComp = ByteBufCodecs.VAR_INT.decode(buf);
                int shards = ByteBufCodecs.VAR_INT.decode(buf);
                int cores = ByteBufCodecs.VAR_INT.decode(buf);
                int telemetry = ByteBufCodecs.VAR_INT.decode(buf);
                int gsRank = ByteBufCodecs.VAR_INT.decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                int listLen = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 256);
                List<String> ids = new ArrayList<>(listLen);
                for (int i = 0; i < listLen; i++) {
                    ids.add(ByteBufCodecs.STRING_UTF8.decode(buf));
                }
                return new WalletSyncPayload(glimmer, modComp, shards, cores, telemetry, gsRank, count, List.copyOf(ids));
            }

            @Override
            public void encode(ByteBuf buf, WalletSyncPayload val) {
                ByteBufCodecs.VAR_INT.encode(buf, val.glimmer());
                ByteBufCodecs.VAR_INT.encode(buf, val.modComponents());
                ByteBufCodecs.VAR_INT.encode(buf, val.legendaryShards());
                ByteBufCodecs.VAR_INT.encode(buf, val.enhancementCores());
                ByteBufCodecs.VAR_INT.encode(buf, val.telemetryTicks());
                ByteBufCodecs.VAR_INT.encode(buf, val.gunsmithRank());
                ByteBufCodecs.VAR_INT.encode(buf, val.unlockedExotics());
                List<String> ids = val.unlockedExoticIds() != null ? val.unlockedExoticIds() : List.of();
                ByteBufCodecs.VAR_INT.encode(buf, ids.size());
                for (String id : ids) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, id);
                }
            }
        };

        @Override
        public Type<WalletSyncPayload> type() {
            return TYPE;
        }
    }

    public record ProgressionActionPayload(
            byte action,
            int inventorySlot,
            int paramA,
            int paramB,
            String nodeOrStat
    ) implements CustomPacketPayload {
        public static final Type<ProgressionActionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "progression_action_80"));

        public static final StreamCodec<ByteBuf, ProgressionActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BYTE, ProgressionActionPayload::action,
                ByteBufCodecs.VAR_INT, ProgressionActionPayload::inventorySlot,
                ByteBufCodecs.VAR_INT, ProgressionActionPayload::paramA,
                ByteBufCodecs.VAR_INT, ProgressionActionPayload::paramB,
                ByteBufCodecs.STRING_UTF8, ProgressionActionPayload::nodeOrStat,
                ProgressionActionPayload::new
        );

        @Override
        public Type<ProgressionActionPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("ageless-80-1").optional();
        registrar.playToClient(WalletSyncPayload.TYPE, WalletSyncPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> PlayerWallet.applyClientSync(
                        payload.glimmer(),
                        payload.modComponents(),
                        payload.legendaryShards(),
                        payload.enhancementCores(),
                        payload.telemetryTicks(),
                        payload.gunsmithRank(),
                        payload.unlockedExotics(),
                        payload.unlockedExoticIds()
                )));
        registrar.playToServer(ProgressionActionPayload.TYPE, ProgressionActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        GearProgressionEngine.handleServerAction(sp, payload);
                    }
                }));
    }
}
