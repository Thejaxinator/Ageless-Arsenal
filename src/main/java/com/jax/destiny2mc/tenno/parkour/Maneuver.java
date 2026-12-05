package com.jax.destiny2mc.tenno.parkour;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

public enum Maneuver {
    BULLET_JUMP,
    DOUBLE_JUMP,
    WALL_JUMP;

    private static final IntFunction<Maneuver> BY_ID = ByIdMap.continuous(
            Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO
    );
    public static final StreamCodec<ByteBuf, Maneuver> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);
}
