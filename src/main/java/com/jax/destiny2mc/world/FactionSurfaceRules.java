package com.jax.destiny2mc.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;

/**
 * Rich custom surface rules for the four large Destiny faction biomes, weaving each faction's
 * custom themed architectural blocks into steep cliffs and surface ruin veins above vanilla rules.
 */
public final class FactionSurfaceRules {
    private static volatile SurfaceRules.RuleSource cachedOriginal;
    private static volatile SurfaceRules.RuleSource cachedWrapped;
    private static SurfaceRules.RuleSource factionRules;

    private FactionSurfaceRules() {}

    public static SurfaceRules.RuleSource wrap(SurfaceRules.RuleSource original) {
        if (original == null) {
            return null;
        }
        if (original == cachedOriginal && cachedWrapped != null) {
            return cachedWrapped;
        }
        SurfaceRules.RuleSource rules = getOrBuildRules();
        SurfaceRules.RuleSource wrapped = SurfaceRules.sequence(rules, original);
        cachedOriginal = original;
        cachedWrapped = wrapped;
        return wrapped;
    }

    private static SurfaceRules.RuleSource state(Block block) {
        return SurfaceRules.state(block.defaultBlockState());
    }

    private static SurfaceRules.RuleSource factionState(String id, Block fallback) {
        return state(FactionWorldContent.blockOrFallback(id, fallback));
    }

    private static SurfaceRules.RuleSource getOrBuildRules() {
        if (factionRules != null) {
            return factionRules;
        }

        // Fallen Timberland: overgrown EDZ forest floor with buried Ketch plating & splice grates along high ridges
        SurfaceRules.RuleSource fallenSurface = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(FactionBiomes.FALLEN_TIMBERLAND),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.steep(),
                                SurfaceRules.sequence(
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.35D, 1.0D),
                                                factionState("fallen_ketch_plating", Blocks.MOSSY_COBBLESTONE)),
                                        state(Blocks.MOSSY_COBBLESTONE)
                                )),
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(
                                        SurfaceRules.waterBlockCheck(-1, 0),
                                        SurfaceRules.sequence(
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.72D, 1.0D),
                                                        factionState("fallen_ketch_plating", Blocks.MOSS_BLOCK)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.64D, 0.72D),
                                                        factionState("fallen_splice_grate", Blocks.PODZOL)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.42D, 0.64D), state(Blocks.MOSS_BLOCK)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.16D, 0.42D), state(Blocks.PODZOL)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.42D, -0.18D), state(Blocks.COARSE_DIRT)),
                                                state(Blocks.GRASS_BLOCK)
                                        )
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(Blocks.DIRT))
                )
        );

        // Hive Crags: Hive Chitin Stone & Runed Basalt ridges, calcified bone veins, scarlet streaks, and soul soil hollows
        SurfaceRules.RuleSource hiveSurface = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(FactionBiomes.HIVE_CRAGS),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.steep(),
                                factionState("hive_runed_basalt", Blocks.BLACKSTONE)),
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.sequence(
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.56D, 1.0D),
                                                factionState("hive_chitin_stone", Blocks.BONE_BLOCK)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.34D, 0.56D),
                                                factionState("hive_runed_basalt", Blocks.RED_NETHER_BRICKS)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.08D, 0.34D), state(Blocks.BLACKSTONE)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.22D, 0.08D), state(Blocks.DEEPSLATE)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.46D, -0.22D), state(Blocks.BASALT)),
                                        state(Blocks.SOUL_SOIL)
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR,
                                factionState("hive_chitin_stone", Blocks.COBBLED_DEEPSLATE))
                )
        );

        // Vex Expanse: Machined Vex Stone & Brass Casing terraces across Nessus crimson plateaus and white calcite
        SurfaceRules.RuleSource vexSurface = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(FactionBiomes.VEX_EXPANSE),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.steep(),
                                factionState("vex_machined_stone", Blocks.DEEPSLATE_TILES)),
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.ifTrue(
                                        SurfaceRules.waterBlockCheck(-1, 0),
                                        SurfaceRules.sequence(
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.68D, 1.0D),
                                                        factionState("vex_brass_casing", Blocks.CALCITE)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.44D, 0.68D), state(Blocks.CALCITE)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.16D, 0.44D), state(Blocks.RED_TERRACOTTA)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.18D, 0.16D),
                                                        factionState("vex_machined_stone", Blocks.SMOOTH_STONE)),
                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.42D, -0.18D), state(Blocks.POLISHED_ANDESITE)),
                                                state(Blocks.TERRACOTTA)
                                        )
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR,
                                factionState("vex_machined_stone", Blocks.STONE))
                )
        );

        // Cabal Barrens: Imperial Plating & Bastion Trim fortifications across scorched Mars rust flats
        SurfaceRules.RuleSource cabalSurface = SurfaceRules.ifTrue(
                SurfaceRules.isBiome(FactionBiomes.CABAL_BARRENS),
                SurfaceRules.sequence(
                        SurfaceRules.ifTrue(SurfaceRules.steep(),
                                factionState("cabal_bastion_trim", Blocks.TERRACOTTA)),
                        SurfaceRules.ifTrue(
                                SurfaceRules.ON_FLOOR,
                                SurfaceRules.sequence(
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.62D, 1.0D),
                                                factionState("cabal_imperial_plating", Blocks.BLACKSTONE)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.46D, 0.62D),
                                                factionState("cabal_bastion_trim", Blocks.BLACKSTONE)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, 0.24D, 0.46D), state(Blocks.BASALT)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.04D, 0.24D), state(Blocks.ORANGE_TERRACOTTA)),
                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SURFACE, -0.34D, -0.04D), state(Blocks.RED_SAND)),
                                        state(Blocks.COARSE_DIRT)
                                )
                        ),
                        SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(Blocks.RED_SANDSTONE))
                )
        );

        factionRules = SurfaceRules.ifTrue(
                SurfaceRules.abovePreliminarySurface(),
                SurfaceRules.sequence(fallenSurface, hiveSurface, vexSurface, cabalSurface)
        );
        return factionRules;
    }
}
