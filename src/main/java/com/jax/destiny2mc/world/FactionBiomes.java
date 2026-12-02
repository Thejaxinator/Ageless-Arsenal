package com.jax.destiny2mc.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/**
 * Biome keys and Overworld climate-slice routing for the four main Destiny factions.
 * Each biome claims positive-weirdness sub-bands of matching vanilla host climates,
 * keeping all negative-weirdness vanilla biomes intact while making faction biomes
 * reliably discoverable during normal Overworld exploration.
 */
public final class FactionBiomes {
    public static final ResourceKey<Biome> FALLEN_TIMBERLAND = key("fallen_timberland");
    public static final ResourceKey<Biome> HIVE_CRAGS = key("hive_crags");
    public static final ResourceKey<Biome> VEX_EXPANSE = key("vex_expanse");
    public static final ResourceKey<Biome> CABAL_BARRENS = key("cabal_barrens");

    private static final long WEIRDNESS_LOW_POSITIVE = Climate.quantizeCoord(0.05F);
    private static final long WEIRDNESS_HIGH_POSITIVE = Climate.quantizeCoord(0.4F);
    private static final long WEIRDNESS_PEAK_POSITIVE = Climate.quantizeCoord(0.5666F);

    private FactionBiomes() {}

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("destiny2mc", path));
    }

    /**
     * Returns a faction biome key to substitute into OverworldBiomeBuilder.addSurfaceBiome,
     * or null to keep the vanilla biome unchanged.
     */
    public static ResourceKey<Biome> pickReplacement(
        Climate.Parameter temperature,
        Climate.Parameter humidity,
        Climate.Parameter continentalness,
        Climate.Parameter erosion,
        Climate.Parameter weirdness,
        ResourceKey<Biome> vanillaBiome
    ) {
        if (vanillaBiome == null) {
            return null;
        }
        long weirdMin = weirdness.min();

        // Fallen: overcast pine/forest EDZ timberland on positive-weirdness taiga slices + high-weirdness forest slices
        if ((vanillaBiome.equals(Biomes.TAIGA)
                || vanillaBiome.equals(Biomes.OLD_GROWTH_PINE_TAIGA)
                || vanillaBiome.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA))
            && weirdMin >= WEIRDNESS_LOW_POSITIVE) {
            return FALLEN_TIMBERLAND;
        }
        if (vanillaBiome.equals(Biomes.FOREST) && weirdMin >= WEIRDNESS_HIGH_POSITIVE) {
            return FALLEN_TIMBERLAND;
        }

        // Hive: craggy rocky Hellmouth highlands carved from positive-weirdness windswept hills/peaks
        if ((vanillaBiome.equals(Biomes.WINDSWEPT_HILLS)
                || vanillaBiome.equals(Biomes.WINDSWEPT_GRAVELLY_HILLS)
                || vanillaBiome.equals(Biomes.WINDSWEPT_FOREST)
                || vanillaBiome.equals(Biomes.STONY_PEAKS))
            && weirdMin >= WEIRDNESS_LOW_POSITIVE) {
            return HIVE_CRAGS;
        }

        // Vex: Nessus/Pyramidion radiolaria expanse on positive-weirdness savanna slices + peak plains slices
        if ((vanillaBiome.equals(Biomes.SAVANNA)
                || vanillaBiome.equals(Biomes.SAVANNA_PLATEAU)
                || vanillaBiome.equals(Biomes.WINDSWEPT_SAVANNA))
            && weirdMin >= WEIRDNESS_LOW_POSITIVE) {
            return VEX_EXPANSE;
        }
        if (vanillaBiome.equals(Biomes.PLAINS) && weirdMin >= WEIRDNESS_PEAK_POSITIVE) {
            return VEX_EXPANSE;
        }

        // Cabal: scorched dead-tree barrens on positive-weirdness badlands and desert slices
        if ((vanillaBiome.equals(Biomes.BADLANDS)
                || vanillaBiome.equals(Biomes.WOODED_BADLANDS)
                || vanillaBiome.equals(Biomes.ERODED_BADLANDS)
                || vanillaBiome.equals(Biomes.DESERT))
            && weirdMin >= WEIRDNESS_LOW_POSITIVE) {
            return CABAL_BARRENS;
        }

        return null;
    }
}
