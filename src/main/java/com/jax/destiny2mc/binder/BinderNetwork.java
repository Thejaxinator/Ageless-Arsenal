package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.tenno.parkour.ParkourNetwork;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Request carries intent only. Block position is recorded during genuine server-side block use.
 * Loadout Preset swapping (LOAD_PRESET / CYCLE_PRESET) works anywhere on the fly while preserving cooldown clocks.
 * TOGGLE_CREATIVE_FREE is strictly validated server-side via ServerPlayer#isCreative().
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class BinderNetwork {
    public static final int REFRESH = 0, PURCHASE = 1, EQUIP = 2, CAST = 3, CLOSE = 4,
            UPGRADE = 5, SAVE_PRESET = 6, LOAD_PRESET = 7, CYCLE_PRESET = 8, TOGGLE_CREATIVE_FREE = 9;

    record Request(int op, int slot, String id) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "binder_intent"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
                (b, r) -> {
                    b.writeVarInt(r.op);
                    b.writeVarInt(r.slot);
                    b.writeUtf(r.id, 48);
                },
                b -> new Request(b.readVarInt(), b.readVarInt(), b.readUtf(48)));

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    record Reply(BinderSnapshot data, boolean open) implements CustomPacketPayload {
        static final Type<Reply> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "binder_character"));
        static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.of(
                (b, r) -> {
                    var s = r.data;
                    b.writeBoolean(r.open);
                    b.writeVarInt(s.unlocked().size());
                    for (String id : s.unlocked()) b.writeUtf(id, 48);
                    for (String id : s.active()) b.writeUtf(id, 48);
                    for (String id : s.passive()) b.writeUtf(id, 48);
                    b.writeVarInt(s.readyAt().size());
                    for (var e : s.readyAt().entrySet()) {
                        b.writeUtf(e.getKey(), 48);
                        b.writeVarLong(e.getValue());
                    }
                    b.writeVarInt(s.abilityRanks().size());
                    for (var e : s.abilityRanks().entrySet()) {
                        b.writeUtf(e.getKey(), 48);
                        b.writeVarInt(e.getValue());
                    }
                    b.writeVarInt(s.activePreset());
                    for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                        List<String> preset = s.presets().get(p);
                        for (int k = 0; k < 6; k++) {
                            b.writeUtf(preset.get(k), 48);
                        }
                    }
                    b.writeVarInt(s.careerLevel());
                    b.writeVarInt(s.motes());
                    b.writeVarInt(s.levels());
                    b.writeBoolean(s.creativeNoCost());
                    b.writeUtf(s.message(), 256);
                },
                b -> {
                    boolean open = b.readBoolean();
                    var unlocked = new LinkedHashSet<String>();
                    for (int n = boundedCount(b); n > 0; n--) unlocked.add(b.readUtf(48));
                    var active = new ArrayList<String>();
                    var passive = new ArrayList<String>();
                    for (int i = 0; i < 4; i++) active.add(b.readUtf(48));
                    for (int i = 0; i < 2; i++) passive.add(b.readUtf(48));
                    var ready = new LinkedHashMap<String, Long>();
                    for (int n = boundedCount(b); n > 0; n--) ready.put(b.readUtf(48), b.readVarLong());
                    var ranks = new LinkedHashMap<String, Integer>();
                    for (int n = boundedCount(b); n > 0; n--) ranks.put(b.readUtf(48), b.readVarInt());
                    int activePreset = Math.clamp(b.readVarInt(), 0, AbilityTierSystem.PRESET_COUNT - 1);
                    List<List<String>> presets = new ArrayList<>(AbilityTierSystem.PRESET_COUNT);
                    for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                        List<String> row = new ArrayList<>(6);
                        for (int k = 0; k < 6; k++) row.add(b.readUtf(48));
                        presets.add(List.copyOf(row));
                    }
                    int careerLevel = Math.max(1, b.readVarInt());
                    int motes = b.readVarInt();
                    int levels = b.readVarInt();
                    boolean creativeNoCost = b.readBoolean();
                    String msg = b.readUtf(256);
                    return new Reply(new BinderSnapshot(
                            unlocked, active, passive, ready, ranks, activePreset, presets,
                            careerLevel, motes, levels, creativeNoCost, msg), open);
                });

        private static int boundedCount(RegistryFriendlyByteBuf b) {
            int n = b.readVarInt();
            if (n < 0 || n > 512) throw new IllegalArgumentException("Invalid binder field length");
            return n;
        }

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent e) {
        var registrar = e.registrar("binder-2");
        registrar.playToServer(Request.TYPE, Request.CODEC, (r, ctx) -> {
            if (ctx.player() instanceof ServerPlayer p) BinderState.handle(p, r);
        });
        registrar.playToClient(Reply.TYPE, Reply.CODEC, (r, ctx) -> BinderClientState.receive(r.data(), r.open()));
        ParkourNetwork.register(e);
    }
}
