package com.jax.destiny2mc.network;

import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import com.jax.destiny2mc.subclass.SubclassLoadout;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverbound loadout update packet from SubclassSelectorScreen.
 * Supports equipping/switching subclasses & sockets (actionMode = 0),
 * loading preset A..D (actionMode = 1), or saving current loadout to preset A..D (actionMode = 2).
 */
public record UpdateSubclassLoadoutPayload(
        int actionMode,
        int presetSlot,
        ResourceLocation subclassId,
        SubclassLoadout loadout
) implements CustomPacketPayload {
    public static final int MODE_APPLY_LOADOUT = 0;
    public static final int MODE_LOAD_PRESET = 1;
    public static final int MODE_SAVE_PRESET = 2;

    public static final Type<UpdateSubclassLoadoutPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "update_subclass_loadout"));

    public static final StreamCodec<ByteBuf, UpdateSubclassLoadoutPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, UpdateSubclassLoadoutPayload::actionMode,
            ByteBufCodecs.VAR_INT, UpdateSubclassLoadoutPayload::presetSlot,
            ResourceLocation.STREAM_CODEC, UpdateSubclassLoadoutPayload::subclassId,
            SubclassLoadout.STREAM_CODEC, UpdateSubclassLoadoutPayload::loadout,
            UpdateSubclassLoadoutPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(UpdateSubclassLoadoutPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                SubclassCombatEngine.handleLoadoutUpdate(sp, payload);
            }
        });
    }
}
