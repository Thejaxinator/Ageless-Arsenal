package com.jax.destiny2mc.ageless.fx.api;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Indexed float parameter passed to live multi-track emitters, modeled after AAAParticles DynamicParameter.
 */
public record DynamicParameter(int index, float value) {
    public static final int PARAM_RADIUS = 0;
    public static final int PARAM_INTENSITY = 1;
    public static final int PARAM_DURATION_SCALE = 2;
    public static final int PARAM_WIDTH_SCALE = 3;

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(index);
        buf.writeFloat(value);
    }

    public static DynamicParameter read(FriendlyByteBuf buf) {
        return new DynamicParameter(buf.readVarInt(), buf.readFloat());
    }
}
