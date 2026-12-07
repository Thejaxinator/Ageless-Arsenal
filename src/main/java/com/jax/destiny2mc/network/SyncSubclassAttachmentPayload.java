package com.jax.destiny2mc.network;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.subclass.SubclassClientState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Clientbound synchronization packet transmitting PlayerSubclassData on login, respawn,
 * dimension change, loadout edits, ability casts, and meter thresholds.
 */
public record SyncSubclassAttachmentPayload(PlayerSubclassData data, String notice) implements CustomPacketPayload {
    public static final Type<SyncSubclassAttachmentPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("destiny2mc", "sync_subclass_attachment"));

    public static final StreamCodec<ByteBuf, SyncSubclassAttachmentPayload> STREAM_CODEC = StreamCodec.composite(
            PlayerSubclassData.STREAM_CODEC, SyncSubclassAttachmentPayload::data,
            ByteBufCodecs.STRING_UTF8, SyncSubclassAttachmentPayload::notice,
            SyncSubclassAttachmentPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SyncSubclassAttachmentPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> SubclassClientState.update(payload.data(), payload.notice()));
    }
}
