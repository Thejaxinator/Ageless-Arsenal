package com.jax.destiny2mc.network;

import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverbound combat input packet for Destiny Subclass abilities:
 * [Z] Super, [X] Tap Grenade, [X] Hold Grenade (>= 9 ticks / 0.45s),
 * [C] Melee (standing or sprint/slide), [V] Class Ability, [B] Transcend, [G] Cycle Preset.
 */
public record SubclassActionPayload(int actionType) implements CustomPacketPayload {
    public static final int ACTION_SUPER = 0;
    public static final int ACTION_GRENADE_TAP = 1;
    public static final int ACTION_GRENADE_HOLD = 2;
    public static final int ACTION_MELEE = 3;
    public static final int ACTION_CLASS = 4;
    public static final int ACTION_TRANSCEND = 5;
    public static final int ACTION_CYCLE_PRESET = 6;

    public static final Type<SubclassActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "subclass_action"));

    public static final StreamCodec<ByteBuf, SubclassActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SubclassActionPayload::actionType,
            SubclassActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(SubclassActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                SubclassCombatEngine.handleActionInput(sp, payload.actionType());
            }
        });
    }
}
