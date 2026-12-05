package com.jax.destiny2mc.world.mixin;

import com.jax.destiny2mc.world.FactionBiomes;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Routes rare, large-scale Overworld expedition regions (~1,000+ blocks wide) to the four
 * Destiny faction biomes while leaving Nether and custom MultiNoiseBiomeSources untouched.
 */
@Mixin(value = MultiNoiseBiomeSource.class, remap = false)
public abstract class MultiNoiseBiomeSourceMixin {
    @Shadow
    private Climate.ParameterList<Holder<Biome>> parameters() {
        throw new AssertionError();
    }

    @Unique
    private volatile boolean ageless$resolvedHolders;
    @Unique
    private Holder<Biome> ageless$fallen;
    @Unique
    private Holder<Biome> ageless$hive;
    @Unique
    private Holder<Biome> ageless$vex;
    @Unique
    private Holder<Biome> ageless$cabal;

    @Unique
    private void ageless$initHolders() {
        if (this.ageless$resolvedHolders) {
            return;
        }
        synchronized (this) {
            if (this.ageless$resolvedHolders) {
                return;
            }
            Holder<Biome> fallen = null;
            Holder<Biome> hive = null;
            Holder<Biome> vex = null;
            Holder<Biome> cabal = null;
            Climate.ParameterList<Holder<Biome>> list = this.parameters();
            if (list != null) {
                for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : list.values()) {
                    Holder<Biome> holder = entry.getSecond();
                    if (holder == null) continue;
                    if (holder.is(FactionBiomes.FALLEN_TIMBERLAND)) fallen = holder;
                    else if (holder.is(FactionBiomes.HIVE_CRAGS)) hive = holder;
                    else if (holder.is(FactionBiomes.VEX_EXPANSE)) vex = holder;
                    else if (holder.is(FactionBiomes.CABAL_BARRENS)) cabal = holder;
                }
            }
            this.ageless$fallen = fallen;
            this.ageless$hive = hive;
            this.ageless$vex = vex;
            this.ageless$cabal = cabal;
            this.ageless$resolvedHolders = true;
        }
    }

    @Inject(
        method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void ageless$routeMacroFactionBiomes(
        int quartX,
        int quartY,
        int quartZ,
        Climate.Sampler sampler,
        CallbackInfoReturnable<Holder<Biome>> cir
    ) {
        this.ageless$initHolders();
        if (this.ageless$fallen == null) {
            return;
        }
        Holder<Biome> vanilla = cir.getReturnValue();
        Holder<Biome> resolved = FactionBiomes.resolveMacroBiome(
            quartX, quartY, quartZ, sampler, vanilla,
            this.ageless$fallen, this.ageless$hive, this.ageless$vex, this.ageless$cabal
        );
        if (resolved != vanilla && resolved != null) {
            cir.setReturnValue(resolved);
        }
    }
}
