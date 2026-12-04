package com.jax.destiny2mc.tenno.parkour;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

public enum ParkourState {
    NONE,
    SLIDE,
    JUMP_KICK,
    ROLL,
    AIM_GLIDE,
    WALL_DASH,
    WALL_LATCH,
    MANTLE;

    private static final IntFunction<ParkourState> BY_ID = ByIdMap.continuous(
            Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO
    );
    public static final StreamCodec<ByteBuf, ParkourState> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);

    public boolean airborne() {
        return this == JUMP_KICK || this == AIM_GLIDE || this == WALL_DASH || this == WALL_LATCH || this == MANTLE;
    }
}
