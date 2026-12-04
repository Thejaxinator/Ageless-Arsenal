package com.jax.destiny2mc.world.mixin;

import com.jax.destiny2mc.world.FactionBiomes;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers dormant Overworld parameter anchors for the four faction biomes so they appear in
 * MultiNoiseBiomeSource.possibleBiomes() without fragmenting vanilla positive-weirdness ridges.
 */
@Mixin(value = OverworldBiomeBuilder.class, remap = false)
public abstract class OverworldBiomeBuilderMixin {
    @Inject(method = "addBiomes(Ljava/util/function/Consumer;)V", at = @At("TAIL"))
    private void ageless$registerFactionBiomeAnchors(
        Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer,
        CallbackInfo ci
    ) {
        FactionBiomes.registerDormantAnchors(consumer);
    }
}
