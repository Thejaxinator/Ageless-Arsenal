package com.jax.destiny2mc.cleanroom.ammo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Dedicated NeoForge 1.21.1 DataComponentType record for Heavy Weapons.
 * Completely decoupled from GunStateComponent.reserveAmmo() and SpecialAmmoItem bricks.
 */
public record HeavyAmmoComponent(int reserveRounds, int maxCapacity) {
    public static final Codec<HeavyAmmoComponent> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("heavy_res").forGetter(HeavyAmmoComponent::reserveRounds),
            Codec.INT.fieldOf("heavy_cap").forGetter(HeavyAmmoComponent::maxCapacity)
    ).apply(inst, HeavyAmmoComponent::new));

    public static final StreamCodec<ByteBuf, HeavyAmmoComponent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HeavyAmmoComponent::reserveRounds,
            ByteBufCodecs.VAR_INT, HeavyAmmoComponent::maxCapacity,
            HeavyAmmoComponent::new
    );

    public HeavyAmmoComponent withReserve(int next) {
        return new HeavyAmmoComponent(Math.clamp(next, 0, Math.max(1, maxCapacity)), maxCapacity);
    }
}
