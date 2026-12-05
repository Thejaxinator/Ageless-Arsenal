package com.jax.destiny2mc.cleanroom.optic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Decoupled scope-only mount payload stored on an ItemStack when OpticMountSlot is enabled.
 * Zero muzzle, grip, stock, laser, or extended-magazine rails are included (Attachment Scope Lock).
 */
public record OpticMountData(
        ResourceLocation opticId,
        float mountOffsetX,
        float mountOffsetY,
        float mountOffsetZ,
        float magnification,
        float adsModelFov,
        int activeZoomIndex
) {
    public static final ResourceLocation EMPTY_ID = ResourceLocation.fromNamespaceAndPath("destiny2mc", "empty_optic");
    public static final OpticMountData NONE = new OpticMountData(EMPTY_ID, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0);

    public static final Codec<OpticMountData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("optic_id").forGetter(OpticMountData::opticId),
            Codec.FLOAT.optionalFieldOf("offset_x", 0.0f).forGetter(OpticMountData::mountOffsetX),
            Codec.FLOAT.optionalFieldOf("offset_y", 0.0f).forGetter(OpticMountData::mountOffsetY),
            Codec.FLOAT.optionalFieldOf("offset_z", 0.0f).forGetter(OpticMountData::mountOffsetZ),
            Codec.FLOAT.optionalFieldOf("magnification", 1.0f).forGetter(OpticMountData::magnification),
            Codec.FLOAT.optionalFieldOf("ads_model_fov", 0.0f).forGetter(OpticMountData::adsModelFov),
            Codec.INT.optionalFieldOf("zoom_index", 0).forGetter(OpticMountData::activeZoomIndex)
    ).apply(instance, OpticMountData::new));

    public static final StreamCodec<ByteBuf, OpticMountData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OpticMountData decode(ByteBuf buf) {
            return new OpticMountData(
                    ResourceLocation.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf)
            );
        }

        @Override
        public void encode(ByteBuf buf, OpticMountData val) {
            ResourceLocation.STREAM_CODEC.encode(buf, val.opticId());
            ByteBufCodecs.FLOAT.encode(buf, val.mountOffsetX());
            ByteBufCodecs.FLOAT.encode(buf, val.mountOffsetY());
            ByteBufCodecs.FLOAT.encode(buf, val.mountOffsetZ());
            ByteBufCodecs.FLOAT.encode(buf, val.magnification());
            ByteBufCodecs.FLOAT.encode(buf, val.adsModelFov());
            ByteBufCodecs.VAR_INT.encode(buf, val.activeZoomIndex());
        }
    };

    public boolean isPresent() {
        return !EMPTY_ID.equals(opticId) && magnification > 1.001f;
    }
}
