package com.jax.destiny2mc.world;

import com.mojang.datafixers.util.Pair;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * World-seeded macro-region Overworld biome router for the four main Destiny factions.
 *
 * Design goals:
 * 1. LARGE CONTIGUOUS TERRITORIES: Instead of slicing high-frequency positive weirdness
 *    (which fragmented biomes into ~90-150 block ridge slivers), each active expedition
 *    zone spans ~920-1,320 blocks across valleys, plains, hills, and peaks as one unified
 *    faction territory with organic domain-warped borders.
 * 2. GENUINELY RARE EXPEDITIONS: Macro-cells are spaced every 2,880 blocks with a 52%
 *    activation rate and a 640-block safe buffer around world origin, covering ~6% of
 *    Overworld land (down from ~28%).
 * 3. CLIMATE-MATCHED & CAVE/OCEAN SAFE: Faction selection is evaluated once at each
 *    macro-cell center using world climate so territories never split internally, while
 *    oceans, mushroom islands, and deep 3D cave biomes (Deep Dark, Lush/Dripstone Caves)
 *    remain completely untouched.
 */
public final class FactionBiomes {
    public static final ResourceKey<Biome> FALLEN_TIMBERLAND = key("fallen_timberland");
    public static final ResourceKey<Biome> HIVE_CRAGS = key("hive_crags");
    public static final ResourceKey<Biome> VEX_EXPANSE = key("vex_expanse");
    public static final ResourceKey<Biome> CABAL_BARRENS = key("cabal_barrens");

    /** Macro-grid spacing in blocks (~2,880 blocks per candidate territory cell). */
    public static final int CELL_SIZE_BLOCKS = 2880;
    /** Safe buffer around (0, 0) so players do not spawn directly inside a faction warzone. */
    public static final double SPAWN_SAFE_RADIUS_SQ = 640.0 * 640.0;
    /** Fraction of macro-cells that generate an expedition biome (~6.2% total land coverage). */
    public static final double ACTIVE_CELL_CHANCE = 0.52;
    /** Territory radius range in blocks (diameter ~960 to ~1,320 blocks before organic warp). */
    public static final double MIN_RADIUS_BLOCKS = 480.0;
    public static final double MAX_RADIUS_BLOCKS = 660.0;

    private static final Set<ResourceKey<Biome>> PRESERVED_BIOMES = Set.of(
        Biomes.OCEAN,
        Biomes.DEEP_OCEAN,
        Biomes.WARM_OCEAN,
        Biomes.LUKEWARM_OCEAN,
        Biomes.DEEP_LUKEWARM_OCEAN,
        Biomes.COLD_OCEAN,
        Biomes.DEEP_COLD_OCEAN,
        Biomes.FROZEN_OCEAN,
        Biomes.DEEP_FROZEN_OCEAN,
        Biomes.MUSHROOM_FIELDS,
        Biomes.DEEP_DARK,
        Biomes.LUSH_CAVES,
        Biomes.DRIPSTONE_CAVES
    );

    private static final Map<Climate.Sampler, Long> SAMPLER_SEEDS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private FactionBiomes() {}

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("destiny2mc", path));
    }

    /**
     * Registers dormant parameter anchors in OverworldBiomeBuilder so MultiNoiseBiomeSource,
     * /locate biome, structure placement, and NeoForge biome modifiers include all four
     * faction biomes in possibleBiomes() without claiming vanilla Voronoi slices directly.
     */
    public static void registerDormantAnchors(
        Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer
    ) {
        // Large offset (1.95f -> quantized offset^2 penalty) prevents findValue() from picking
        // these anchors directly; MultiNoiseBiomeSourceMixin routes macro-regions explicitly.
        float dormantOffset = 1.95F;
        Climate.Parameter zero = Climate.Parameter.point(0.0F);
        Climate.Parameter surfaceDepth = Climate.Parameter.point(0.0F);
        consumer.accept(Pair.of(Climate.parameters(
            Climate.Parameter.point(-0.15F), Climate.Parameter.point(0.30F),
            Climate.Parameter.point(0.30F), zero, surfaceDepth, zero, dormantOffset
        ), FALLEN_TIMBERLAND));
        consumer.accept(Pair.of(Climate.parameters(
            Climate.Parameter.point(-0.35F), Climate.Parameter.point(-0.10F),
            Climate.Parameter.point(0.45F), Climate.Parameter.point(-0.45F), surfaceDepth, zero, dormantOffset
        ), HIVE_CRAGS));
        consumer.accept(Pair.of(Climate.parameters(
            Climate.Parameter.point(0.25F), Climate.Parameter.point(-0.15F),
            Climate.Parameter.point(0.30F), Climate.Parameter.point(0.20F), surfaceDepth, zero, dormantOffset
        ), VEX_EXPANSE));
        consumer.accept(Pair.of(Climate.parameters(
            Climate.Parameter.point(0.75F), Climate.Parameter.point(-0.55F),
            Climate.Parameter.point(0.35F), zero, surfaceDepth, zero, dormantOffset
        ), CABAL_BARRENS));
    }

    public static Holder<Biome> resolveMacroBiome(
        int quartX,
        int quartY,
        int quartZ,
        Climate.Sampler sampler,
        Holder<Biome> vanillaBiome,
        Holder<Biome> fallen,
        Holder<Biome> hive,
        Holder<Biome> vex,
        Holder<Biome> cabal
    ) {
        if (vanillaBiome == null || sampler == null
            || fallen == null || hive == null || vex == null || cabal == null) {
            return vanillaBiome;
        }

        // Keep oceans, mushroom islands, and 3D underground cave biomes untouched.
        var optKey = vanillaBiome.unwrapKey();
        if (optKey.isPresent() && PRESERVED_BIOMES.contains(optKey.get())) {
            return vanillaBiome;
        }

        int blockX = quartX << 2;
        int blockY = quartY << 2;
        int blockZ = quartZ << 2;

        // Keep spawn area clear of high-threat faction territories.
        double distOriginSq = (double) blockX * (double) blockX + (double) blockZ * (double) blockZ;
        if (distOriginSq < SPAWN_SAFE_RADIUS_SQ) {
            return vanillaBiome;
        }

        // Avoid overwriting deep underground strata below Y=-8 or high depth values.
        if (blockY < -8) {
            return vanillaBiome;
        }

        long worldSeed = seedForSampler(sampler);

        // Identify the nearest jittered macro-cell center in the 3x3 neighborhood.
        int baseCellX = Math.floorDiv(blockX, CELL_SIZE_BLOCKS);
        int baseCellZ = Math.floorDiv(blockZ, CELL_SIZE_BLOCKS);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = baseCellX + dx;
                int cz = baseCellZ + dz;
                long cellHash = mixCell(worldSeed, cx, cz);

                // Check if this macro-cell hosts an expedition territory.
                if (unitDouble(cellHash) >= ACTIVE_CELL_CHANCE) {
                    continue;
                }

                // Jitter center inside the inner [560 .. CELL_SIZE - 560] margin so adjacent cells never merge.
                int margin = 560;
                int span = CELL_SIZE_BLOCKS - margin * 2;
                double centerX = cx * (double) CELL_SIZE_BLOCKS + margin + unitDouble(mix64(cellHash + 0x9E3779B97F4A7C15L)) * span;
                double centerZ = cz * (double) CELL_SIZE_BLOCKS + margin + unitDouble(mix64(cellHash + 0xBF58476D1CE4E5B9L)) * span;

                // Ensure the territory center itself is outside the spawn safe zone.
                if (centerX * centerX + centerZ * centerZ < (960.0 * 960.0)) {
                    continue;
                }

                double baseRadius = MIN_RADIUS_BLOCKS
                    + unitDouble(mix64(cellHash + 0x94D049BB133111EBL)) * (MAX_RADIUS_BLOCKS - MIN_RADIUS_BLOCKS);

                // Quick bounding rejection before computing organic border noise (max warp = 155 blocks).
                double relX = blockX - centerX;
                double relZ = blockZ - centerZ;
                double maxR = baseRadius + 160.0;
                if (relX * relX + relZ * relZ > maxR * maxR) {
                    continue;
                }

                // Multi-octave smooth 2D value noise warps the boundary organically (+-150 blocks).
                double warpLarge = valueNoise2D(worldSeed ^ 0x517CC1B727220A95L, blockX / 420.0, blockZ / 420.0) * 115.0;
                double warpSmall = valueNoise2D(worldSeed ^ 0x2545F4914F6CDD1DL, blockX / 150.0, blockZ / 150.0) * 38.0;
                double effectiveRadius = baseRadius + warpLarge + warpSmall;

                if (relX * relX + relZ * relZ <= effectiveRadius * effectiveRadius) {
                    // Preserve deep underground 3D biomes while keeping surface, cliffs, and shallow caves unified.
                    double depth = sampler.depth().compute(new DensityFunction.SinglePointContext(blockX, blockY, blockZ));
                    if (depth >= 0.85D) {
                        return vanillaBiome;
                    }
                    int factionIdx = pickFactionForCell(sampler, (int) Math.round(centerX), (int) Math.round(centerZ), cellHash);
                    return switch (factionIdx) {
                        case 0 -> fallen;
                        case 1 -> hive;
                        case 2 -> vex;
                        default -> cabal;
                    };
                }
            }
        }

        return vanillaBiome;
    }

    /**
     * Selects a single unified faction for an entire macro-region based on the coarse climate
     * at its center, with deterministic hash jitter so all four factions appear reliably.
     *   0 = Fallen Timberland (temperate/cool woodlands & humid basins)
     *   1 = Hive Crags        (cold, rugged, or low-erosion highlands)
     *   2 = Vex Expanse       (warm/temperate plains, plateaus, & savannas)
     *   3 = Cabal Barrens     (hot/arid deserts, badlands, & scorched flats)
     */
    private static int pickFactionForCell(Climate.Sampler sampler, int centerX, int centerZ, long cellHash) {
        var ctx = new DensityFunction.SinglePointContext(centerX, 64, centerZ);
        double temp = sampler.temperature().compute(ctx);
        double hum = sampler.humidity().compute(ctx);
        double ero = sampler.erosion().compute(ctx);
        double jitter = (unitDouble(mix64(cellHash ^ 0xD6E8FEB86659FD93L)) - 0.5) * 0.28;

        double cabalScore = temp * 1.35 - hum * 0.85 + jitter;
        double hiveScore = -temp * 0.75 - ero * 0.95 - hum * 0.15 - jitter * 0.6;
        double fallenScore = hum * 0.95 - Math.abs(temp + 0.12) * 0.65 + jitter * 0.4;
        double vexScore = (0.35 - Math.abs(temp - 0.22)) * 0.9 + ero * 0.45 - Math.abs(hum) * 0.35 - jitter * 0.3;

        int best = 0;
        double bestScore = fallenScore;
        if (hiveScore > bestScore) {
            best = 1;
            bestScore = hiveScore;
        }
        if (vexScore > bestScore) {
            best = 2;
            bestScore = vexScore;
        }
        if (cabalScore > bestScore) {
            best = 3;
        }
        return best;
    }

    private static long seedForSampler(Climate.Sampler sampler) {
        Long cached = SAMPLER_SEEDS.get(sampler);
        if (cached != null) {
            return cached;
        }
        long h = 0x6A09E667F3BCC908L;
        int[][] probes = {{128, 64, 128}, {-512, 64, 768}, {1024, 64, -384}, {-896, 64, -896}};
        for (int[] p : probes) {
            var ctx = new DensityFunction.SinglePointContext(p[0], p[1], p[2]);
            h = mix64(h ^ Double.doubleToRawLongBits(sampler.temperature().compute(ctx)));
            h = mix64(h ^ Double.doubleToRawLongBits(sampler.humidity().compute(ctx)));
            h = mix64(h ^ Double.doubleToRawLongBits(sampler.continentalness().compute(ctx)));
            h = mix64(h ^ Double.doubleToRawLongBits(sampler.erosion().compute(ctx)));
        }
        SAMPLER_SEEDS.put(sampler, h);
        return h;
    }

    private static double valueNoise2D(long seed, double x, double z) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        double ux = fx * fx * (3.0 - 2.0 * fx);
        double uz = fz * fz * (3.0 - 2.0 * fz);

        double v00 = unitDouble(mixCell(seed, x0, z0)) * 2.0 - 1.0;
        double v10 = unitDouble(mixCell(seed, x0 + 1, z0)) * 2.0 - 1.0;
        double v01 = unitDouble(mixCell(seed, x0, z0 + 1)) * 2.0 - 1.0;
        double v11 = unitDouble(mixCell(seed, x0 + 1, z0 + 1)) * 2.0 - 1.0;

        double nx0 = v00 + (v10 - v00) * ux;
        double nx1 = v01 + (v11 - v01) * ux;
        return nx0 + (nx1 - nx0) * uz;
    }

    private static long mixCell(long seed, int x, int z) {
        long h = seed;
        h ^= (long) x * 0x9E3779B97F4A7C15L;
        h = mix64(h);
        h ^= (long) z * 0xC2B2AE3D27D4EB4FL;
        return mix64(h);
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static double unitDouble(long hash) {
        return ((hash >>> 11) * 0x1.0p-53);
    }
}
