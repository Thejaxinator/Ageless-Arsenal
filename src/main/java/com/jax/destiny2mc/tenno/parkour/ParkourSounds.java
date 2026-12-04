package com.jax.destiny2mc.tenno.parkour;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class ParkourSounds {
    private ParkourSounds() {
    }

    public static void play(Player player, Maneuver maneuver) {
        switch (maneuver) {
            case BULLET_JUMP -> play(player, SoundEvents.BREEZE_JUMP, 1.0f, 1.1f);
            case DOUBLE_JUMP -> play(player, SoundEvents.BREEZE_JUMP, 0.6f, 1.5f);
            case WALL_JUMP -> play(player, SoundEvents.BREEZE_JUMP, 0.8f, 1.3f);
        }
    }

    public static void play(Player player, ParkourState state) {
        switch (state) {
            case ROLL -> play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 1.4f);
            case SLIDE -> {
                BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
                SoundEvent step = player.level().getBlockState(below).getSoundType(player.level(), below, player).getStepSound();
                play(player, step, 0.8f, 0.7f);
            }
            case WALL_LATCH, MANTLE -> play(player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6f, 1.2f);
            default -> {
            }
        }
    }

    private static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
