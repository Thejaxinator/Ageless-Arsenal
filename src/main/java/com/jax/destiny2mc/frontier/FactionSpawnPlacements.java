package com.jax.destiny2mc.frontier;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.world.FactionBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * Registers natural spawn placements across Ageless Arsenals factions with local enemy
 * density caps and throttled daytime patrol rates so encounters stay tactical rather than
 * overwhelming swarms.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class FactionSpawnPlacements {
    public static final TagKey<Biome> HIVE_SURFACE_BIOMES = TagKey.create(
        Registries.BIOME, ResourceLocation.fromNamespaceAndPath("destiny2mc", "has_hive_surface"));
    private static final int SURFACE_Y_THRESHOLD = 56;
    private static final int HIVE_SURFACE_RARITY = 12;
    private static final int HOME_BIOME_SPAWN_RARITY = 3;
    private static final int OUTLAND_SPAWN_RARITY = 3;
    private static final int MAX_NEARBY_FACTION_ENEMIES = 6;
    private static final double DENSITY_CHECK_RADIUS = 44.0;

    private static final String[] CABAL_IDS = {
        "cabal_legionary",
        "cabal_phalanx",
        "cabal_psion",
        "cabal_warbeast",
        "cabal_centurion",
        "cabal_incendior",
        "cabal_colossus"
    };

    private FactionSpawnPlacements() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    @SuppressWarnings("unchecked")
    public static void register(RegisterSpawnPlacementsEvent event) {
        EntityType<Monster>[] fallen = new EntityType[] {
            (EntityType<Monster>) ModRegistries.FALLEN_CAPTAIN_RIFLE.get(),
            (EntityType<Monster>) ModRegistries.FALLEN_CAPTAIN_SCORCH.get(),
            (EntityType<Monster>) ModRegistries.FALLEN_BRUISER.get(),
            (EntityType<Monster>) ModRegistries.DEVILS_SERVITOR.get(),
            (EntityType<Monster>) ModRegistries.HEAVY_SHANK.get(),
            (EntityType<Monster>) ModRegistries.FALLEN_DREG.get(),
            (EntityType<Monster>) ModRegistries.FALLEN_WRETCH.get(),
            (EntityType<Monster>) ModRegistries.FALLEN_VANDAL_SNIPER.get(),
            (EntityType<Monster>) ModRegistries.FALLEN_SHANK.get(),
            (EntityType<Monster>) ModRegistries.TRACER_SHANK.get(),
            (EntityType<Monster>) ModRegistries.EXPLODER_SHANK.get()
        };
        for (EntityType<Monster> type : fallen) {
            event.register(
                type,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FactionSpawnPlacements::checkFallenSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            );
        }

        EntityType<Monster>[] vex = new EntityType[] {
            (EntityType<Monster>) ModRegistries.VEX_MINOTAUR.get(),
            (EntityType<Monster>) ModRegistries.VEX_HYDRA.get(),
            (EntityType<Monster>) ModRegistries.VEX_WYVERN.get(),
            (EntityType<Monster>) ModRegistries.VEX_GOBLIN.get(),
            (EntityType<Monster>) ModRegistries.VEX_HOBGOBLIN.get(),
            (EntityType<Monster>) ModRegistries.VEX_HARPY.get()
        };
        for (EntityType<Monster> type : vex) {
            event.register(
                type,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FactionSpawnPlacements::checkVexSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            );
        }

        EntityType<Monster>[] hive = new EntityType[] {
            (EntityType<Monster>) ModRegistries.HIVE_KNIGHT.get(),
            (EntityType<Monster>) ModRegistries.HIVE_WIZARD.get(),
            (EntityType<Monster>) ModRegistries.HIVE_OGRE.get(),
            (EntityType<Monster>) ModRegistries.LUCENT_KNIGHT.get(),
            (EntityType<Monster>) ModRegistries.HIVE_THRALL.get(),
            (EntityType<Monster>) ModRegistries.HIVE_CURSED_THRALL.get(),
            (EntityType<Monster>) ModRegistries.HIVE_ACOLYTE.get()
        };
        for (EntityType<Monster> type : hive) {
            event.register(
                type,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FactionSpawnPlacements::checkHiveSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            );
        }

        for (String id : CABAL_IDS) {
            ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("destiny2mc", id);
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                continue;
            }
            EntityType<Monster> type = (EntityType<Monster>) BuiltInRegistries.ENTITY_TYPE.get(rl);
            event.register(
                type,
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FactionSpawnPlacements::checkCabalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
            );
        }
    }

    private static boolean underLocalDensityCap(ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos) {
        if (spawnType != MobSpawnType.NATURAL) {
            return true;
        }
        AABB box = new AABB(pos).inflate(DENSITY_CHECK_RADIUS, 22.0, DENSITY_CHECK_RADIUS);
        int nearby = level.getEntitiesOfClass(Mob.class, box, FactionEnemies::isEnemy).size();
        return nearby < MAX_NEARBY_FACTION_ENEMIES;
    }

    public static boolean checkDaytimeFactionSpawnRules(
        EntityType<? extends Mob> type,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (spawnType == MobSpawnType.NATURAL && random.nextInt(HOME_BIOME_SPAWN_RARITY) != 0) {
            return false;
        }
        return Mob.checkMobSpawnRules(type, level, spawnType, pos, random)
            && underLocalDensityCap(level, spawnType, pos);
    }

    public static boolean checkOutlandFactionSpawnRules(
        EntityType<? extends Monster> type,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        if (spawnType == MobSpawnType.NATURAL && random.nextInt(OUTLAND_SPAWN_RARITY) != 0) {
            return false;
        }
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)
            && underLocalDensityCap(level, spawnType, pos);
    }

    public static boolean checkFallenSpawnRules(
        EntityType<? extends Monster> type,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        if (level.getBiome(pos).is(FactionBiomes.FALLEN_TIMBERLAND)) {
            return checkDaytimeFactionSpawnRules(type, level, spawnType, pos, random);
        }
        return checkOutlandFactionSpawnRules(type, level, spawnType, pos, random);
    }

    public static boolean checkVexSpawnRules(
        EntityType<? extends Monster> type,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        if (level.getBiome(pos).is(FactionBiomes.VEX_EXPANSE)) {
            return checkDaytimeFactionSpawnRules(type, level, spawnType, pos, random);
        }
        return checkOutlandFactionSpawnRules(type, level, spawnType, pos, random);
    }

    public static boolean checkCabalSpawnRules(
        EntityType<? extends Monster> type,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        if (level.getBiome(pos).is(FactionBiomes.CABAL_BARRENS)) {
            return checkDaytimeFactionSpawnRules(type, level, spawnType, pos, random);
        }
        return checkOutlandFactionSpawnRules(type, level, spawnType, pos, random);
    }

    public static boolean checkHiveSpawnRules(
        EntityType<? extends Monster> type,
        ServerLevelAccessor level,
        MobSpawnType spawnType,
        BlockPos pos,
        RandomSource random
    ) {
        var biome = level.getBiome(pos);
        if (biome.is(FactionBiomes.HIVE_CRAGS)) {
            return checkDaytimeFactionSpawnRules(type, level, spawnType, pos, random);
        }
        if (!Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)) {
            return false;
        }
        if (spawnType != MobSpawnType.NATURAL) {
            return true;
        }
        if (!underLocalDensityCap(level, spawnType, pos)) {
            return false;
        }
        boolean underground = !level.canSeeSky(pos) || pos.getY() < SURFACE_Y_THRESHOLD;
        if (underground) {
            return random.nextInt(OUTLAND_SPAWN_RARITY) == 0;
        }
        return biome.is(HIVE_SURFACE_BIOMES) && random.nextInt(HIVE_SURFACE_RARITY) == 0;
    }
}
