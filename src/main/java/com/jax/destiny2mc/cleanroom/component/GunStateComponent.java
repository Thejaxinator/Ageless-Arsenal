package com.jax.destiny2mc.cleanroom.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Immutable NeoForge 1.21.1 DataComponent record storing authoritative per-stack weapon state.
 * Replaces legacy 1.20.1 CompoundTag mutations for runtime ammo, chamber, fire-mode, heat, and reload clocks.
 */
public record GunStateComponent(
        int magazineAmmo,
        int reserveAmmo,
        boolean chambered,
        int fireModeIndex,
        int altModeFlag,
        float heat,
        boolean overheated,
        long lastShotGameTick,
        long reloadEndGameTick,
        int reloadDurationTicks
) {
    public static final GunStateComponent UNINITIALIZED = new GunStateComponent(
            -1, -1, true, 0, 0, 0.0f, false, 0L, 0L, 0
    );

    public static final Codec<GunStateComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("mag").forGetter(GunStateComponent::magazineAmmo),
            Codec.INT.fieldOf("res").forGetter(GunStateComponent::reserveAmmo),
            Codec.BOOL.fieldOf("chambered").forGetter(GunStateComponent::chambered),
            Codec.INT.optionalFieldOf("fire_mode", 0).forGetter(GunStateComponent::fireModeIndex),
            Codec.INT.optionalFieldOf("alt_mode", 0).forGetter(GunStateComponent::altModeFlag),
            Codec.FLOAT.optionalFieldOf("heat", 0.0f).forGetter(GunStateComponent::heat),
            Codec.BOOL.optionalFieldOf("overheated", false).forGetter(GunStateComponent::overheated),
            Codec.LONG.optionalFieldOf("shot_tick", 0L).forGetter(GunStateComponent::lastShotGameTick),
            Codec.LONG.optionalFieldOf("reload_end", 0L).forGetter(GunStateComponent::reloadEndGameTick),
            Codec.INT.optionalFieldOf("reload_dur", 0).forGetter(GunStateComponent::reloadDurationTicks)
    ).apply(instance, GunStateComponent::new));

    public static final StreamCodec<ByteBuf, GunStateComponent> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public GunStateComponent decode(ByteBuf buf) {
            int mag = ByteBufCodecs.VAR_INT.decode(buf);
            int res = ByteBufCodecs.VAR_INT.decode(buf);
            boolean chambered = ByteBufCodecs.BOOL.decode(buf);
            int fireMode = ByteBufCodecs.VAR_INT.decode(buf);
            int altMode = ByteBufCodecs.VAR_INT.decode(buf);
            float heat = ByteBufCodecs.FLOAT.decode(buf);
            boolean overheated = ByteBufCodecs.BOOL.decode(buf);
            long shotTick = ByteBufCodecs.VAR_LONG.decode(buf);
            long reloadEnd = ByteBufCodecs.VAR_LONG.decode(buf);
            int reloadDur = ByteBufCodecs.VAR_INT.decode(buf);
            return new GunStateComponent(mag, res, chambered, fireMode, altMode, heat, overheated, shotTick, reloadEnd, reloadDur);
        }

        @Override
        public void encode(ByteBuf buf, GunStateComponent val) {
            ByteBufCodecs.VAR_INT.encode(buf, val.magazineAmmo());
            ByteBufCodecs.VAR_INT.encode(buf, val.reserveAmmo());
            ByteBufCodecs.BOOL.encode(buf, val.chambered());
            ByteBufCodecs.VAR_INT.encode(buf, val.fireModeIndex());
            ByteBufCodecs.VAR_INT.encode(buf, val.altModeFlag());
            ByteBufCodecs.FLOAT.encode(buf, val.heat());
            ByteBufCodecs.BOOL.encode(buf, val.overheated());
            ByteBufCodecs.VAR_LONG.encode(buf, val.lastShotGameTick());
            ByteBufCodecs.VAR_LONG.encode(buf, val.reloadEndGameTick());
            ByteBufCodecs.VAR_INT.encode(buf, val.reloadDurationTicks());
        }
    };

    public GunStateComponent withMagazine(int newMag, boolean newChambered) {
        return new GunStateComponent(Math.max(0, newMag), reserveAmmo, newChambered,
                fireModeIndex, altModeFlag, heat, overheated, lastShotGameTick, reloadEndGameTick, reloadDurationTicks);
    }

    public GunStateComponent withAmmoAndReload(int newMag, int newReserve, boolean newChambered, long endTick, int durTicks) {
        return new GunStateComponent(Math.max(0, newMag), newReserve, newChambered,
                fireModeIndex, altModeFlag, heat, overheated, lastShotGameTick, endTick, durTicks);
    }

    public GunStateComponent withReloadWindow(long endTick, int durTicks) {
        return new GunStateComponent(magazineAmmo, reserveAmmo, chambered,
                fireModeIndex, altModeFlag, heat, overheated, lastShotGameTick, endTick, durTicks);
    }

    public GunStateComponent withShotRecorded(int newMag, boolean newChambered, float newHeat, boolean newOverheated, long gameTick) {
        return new GunStateComponent(Math.max(0, newMag), reserveAmmo, newChambered,
                fireModeIndex, altModeFlag, Math.max(0.0f, newHeat), newOverheated, gameTick, 0L, 0);
    }

    public GunStateComponent withFireMode(int nextFireMode) {
        return new GunStateComponent(magazineAmmo, reserveAmmo, chambered,
                nextFireMode, altModeFlag, heat, overheated, lastShotGameTick, reloadEndGameTick, reloadDurationTicks);
    }

    public GunStateComponent withAltMode(int nextAlt) {
        return new GunStateComponent(magazineAmmo, reserveAmmo, chambered,
                fireModeIndex, nextAlt, heat, overheated, lastShotGameTick, reloadEndGameTick, reloadDurationTicks);
    }

    public GunStateComponent withHeat(float newHeat, boolean newOverheated) {
        return new GunStateComponent(magazineAmmo, reserveAmmo, chambered,
                fireModeIndex, altModeFlag, Math.max(0.0f, newHeat), newOverheated, lastShotGameTick, reloadEndGameTick, reloadDurationTicks);
    }

    public GunStateComponent withReserve(int newReserve) {
        return new GunStateComponent(magazineAmmo, Math.max(0, newReserve), chambered,
                fireModeIndex, altModeFlag, heat, overheated, lastShotGameTick, reloadEndGameTick, reloadDurationTicks);
    }
}
