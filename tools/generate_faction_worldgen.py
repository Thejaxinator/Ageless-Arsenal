#!/usr/bin/env python3
"""
Generates all faction worldgen data for Ageless Arsenals (Minecraft 1.21.1 NeoForge):
  - 18 custom configured & placed features across Fallen Timberland, Hive Crags,
    Vex Radiolarian Expanse (with Nessus red-canopy trees & real Radiolaria), and Cabal Barrens
  - 4 large, feature-rich faction biome JSONs with spawn_costs energy budgets
  - 10 rebalanced NeoForge spawn biome_modifiers
  - 6 faction & boss-stronghold chest loot tables
  - Faction-bound structure routing (bases, frontier ruins, and dungeons matched to biomes)
  - 5 upgraded main faction base .nbt templates with populated loot chests & barrels
  - 9 non-mechanic boss-guarded stronghold .nbt templates with persistent Boss entities & vaults
"""
import gzip
import json
import math
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
DATA = RES / "data" / "destiny2mc"
ASSETS = RES / "assets" / "destiny2mc"
MC_DATA = RES / "data" / "minecraft"

def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


from faction_structures_nbt import (
    RADIOLARIA_PROPS,
    build_fallen_outpost, build_hive_citadel, build_vex_gate_shrine,
    build_vex_citadel_conflux, build_cabal_firebase,
    build_fallen_walker_yard, build_fallen_ketch_bastion,
    build_hive_darkblade_pit, build_hive_scarlet_spire,
    build_vex_modular_arena, build_vex_primordial_roost,
    build_cabal_land_tank, build_cabal_arms_depot,
    build_scorn_fanatic_lair,
)

def item_entry(name: str, weight: int, lo: int = 1, hi: int = 1):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    if lo != 1 or hi != 1:
        e["functions"] = [{
            "function": "minecraft:set_count",
            "count": {"type": "minecraft:uniform", "min": lo, "max": hi}
        }]
    return e


def generate_loot_tables():
    cdir = DATA / "loot_table" / "chests"

    write_json(cdir / "fallen_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    item_entry("destiny2mc:ether_induction_coil", 7, 2, 5),
                    item_entry("destiny2mc:special_ammo", 5, 3, 7),
                    item_entry("minecraft:copper_ingot", 5, 4, 10),
                    item_entry("minecraft:iron_ingot", 4, 3, 7),
                    item_entry("minecraft:gold_ingot", 3, 2, 5),
                    item_entry("minecraft:emerald", 2, 1, 3),
                    item_entry("minecraft:diamond", 1, 1, 2),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    item_entry("destiny2mc:primary_mod_pack", 2, 1, 1),
                    item_entry("destiny2mc:conquest_token", 1, 1, 1),
                    item_entry("destiny2mc:summon_sepiks_prime", 1, 1, 1),
                    item_entry("destiny2mc:summon_taniks", 1, 1, 1),
                ],
            },
        ],
    })

    write_json(cdir / "hive_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    item_entry("destiny2mc:runed_marrow", 7, 2, 5),
                    item_entry("destiny2mc:special_ammo", 5, 3, 7),
                    item_entry("minecraft:bone", 4, 3, 8),
                    item_entry("minecraft:soul_lantern", 3, 1, 3),
                    item_entry("minecraft:gold_ingot", 4, 2, 6),
                    item_entry("minecraft:amethyst_shard", 3, 2, 5),
                    item_entry("minecraft:diamond", 2, 1, 2),
                    item_entry("minecraft:experience_bottle", 2, 2, 4),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    item_entry("destiny2mc:melee_mod_pack", 2, 1, 1),
                    item_entry("destiny2mc:conquest_token", 1, 1, 1),
                    item_entry("destiny2mc:summon_alak_hul", 1, 1, 1),
                    item_entry("destiny2mc:summon_hashladun", 1, 1, 1),
                ],
            },
        ],
    })

    write_json(cdir / "vex_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    item_entry("destiny2mc:conduit_lens", 7, 2, 5),
                    item_entry("destiny2mc:special_ammo", 5, 3, 7),
                    item_entry("minecraft:redstone", 5, 5, 12),
                    item_entry("minecraft:quartz", 4, 4, 9),
                    item_entry("minecraft:gold_ingot", 4, 2, 6),
                    item_entry("minecraft:ender_pearl", 2, 1, 3),
                    item_entry("minecraft:diamond", 2, 1, 2),
                    item_entry("destiny2mc:radiolaria_bucket", 1, 1, 1),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    item_entry("destiny2mc:secondary_mod_pack", 2, 1, 1),
                    item_entry("destiny2mc:conquest_token", 1, 1, 1),
                    item_entry("destiny2mc:summon_protheon_boss", 2, 1, 1),
                ],
            },
        ],
    })

    write_json(cdir / "cabal_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    item_entry("destiny2mc:breech_seal", 7, 2, 5),
                    item_entry("destiny2mc:special_ammo", 5, 4, 8),
                    item_entry("minecraft:iron_ingot", 5, 4, 9),
                    item_entry("minecraft:gold_ingot", 4, 3, 6),
                    item_entry("minecraft:gunpowder", 4, 3, 8),
                    item_entry("minecraft:blaze_powder", 3, 1, 3),
                    item_entry("minecraft:diamond", 2, 1, 2),
                    item_entry("minecraft:netherite_scrap", 1, 1, 1),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    item_entry("destiny2mc:mod_pack", 2, 1, 1),
                    item_entry("destiny2mc:conquest_token", 1, 1, 1),
                    item_entry("destiny2mc:summon_valus_ta_aurc", 1, 1, 1),
                    item_entry("destiny2mc:summon_bracus_zahn", 1, 1, 1),
                ],
            },
        ],
    })

    write_json(cdir / "scorn_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    item_entry("destiny2mc:dark_ether_bellows", 7, 2, 5),
                    item_entry("destiny2mc:special_ammo", 5, 3, 7),
                    item_entry("minecraft:copper_ingot", 4, 4, 9),
                    item_entry("minecraft:iron_ingot", 4, 3, 7),
                    item_entry("minecraft:amethyst_shard", 3, 2, 5),
                    item_entry("minecraft:gold_ingot", 3, 2, 5),
                    item_entry("minecraft:diamond", 2, 1, 2),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 7},
                    item_entry("destiny2mc:mod_pack", 2, 1, 1),
                    item_entry("destiny2mc:summon_fikrul", 2, 1, 1),
                ],
            },
        ],
    })

    write_json(cdir / "boss_stronghold_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 5, "max": 7},
                "entries": [
                    item_entry("destiny2mc:special_ammo", 5, 6, 12),
                    item_entry("destiny2mc:conquest_token", 4, 1, 3),
                    item_entry("destiny2mc:ether_induction_coil", 3, 2, 5),
                    item_entry("destiny2mc:runed_marrow", 3, 2, 5),
                    item_entry("destiny2mc:conduit_lens", 3, 2, 5),
                    item_entry("destiny2mc:breech_seal", 3, 2, 5),
                    item_entry("destiny2mc:dark_ether_bellows", 2, 1, 3),
                    item_entry("destiny2mc:inversion_knot", 2, 1, 3),
                    item_entry("destiny2mc:resonant_tine", 2, 1, 3),
                    item_entry("destiny2mc:fieldron_cell", 2, 1, 3),
                    item_entry("minecraft:diamond", 4, 2, 4),
                    item_entry("minecraft:gold_ingot", 4, 4, 9),
                    item_entry("minecraft:golden_apple", 2, 1, 2),
                    item_entry("minecraft:netherite_scrap", 1, 1, 2),
                ],
            },
            {
                "rolls": {"type": "minecraft:uniform", "min": 1, "max": 2},
                "entries": [
                    item_entry("destiny2mc:mod_pack", 3, 1, 1),
                    item_entry("destiny2mc:primary_mod_pack", 3, 1, 1),
                    item_entry("destiny2mc:secondary_mod_pack", 3, 1, 1),
                    item_entry("destiny2mc:melee_mod_pack", 3, 1, 1),
                    item_entry("destiny2mc:exotic_engram", 2, 1, 1),
                ],
            },
        ],
    })


# ---------------------------------------------------------------------------
# 4. Rich Biome Features (18 Configured + Placed Features, Zero fake_radiolaria)
# ---------------------------------------------------------------------------
def generate_features():
    cf_dir = DATA / "worldgen" / "configured_feature"
    pf_dir = DATA / "worldgen" / "placed_feature"

    def heightmap_placed(feat: str, count=None, chance=None, extra_filters=None):
        placement = []
        if count is not None:
            placement.append({"type": "minecraft:count", "count": count})
        elif chance is not None:
            placement.append({"type": "minecraft:rarity_filter", "chance": chance})
        placement.extend([
            {"type": "minecraft:in_square"},
            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
            {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
        ])
        if extra_filters:
            placement.extend(extra_filters)
        placement.append({"type": "minecraft:biome"})
        return {"feature": f"destiny2mc:{feat}", "placement": placement}

    # --- VEX FEATURES ---
    write_json(cf_dir / "radiolaria_pool.json", {
        "type": "minecraft:lake",
        "config": {
            "fluid": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:radiolaria", "Properties": {"level": "0"}}},
            "barrier": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}},
        },
    })
    write_json(pf_dir / "radiolaria_pool.json", {
        "feature": "destiny2mc:radiolaria_pool",
        "placement": [
            {"type": "minecraft:rarity_filter", "chance": 4},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
            {"type": "minecraft:biome"},
        ],
    })

    write_json(cf_dir / "radiolaria_basin.json", {
        "type": "minecraft:disk",
        "config": {
            "state_provider": {
                "fallback": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:radiolaria", "Properties": {"level": "0"}}},
                "rules": [],
            },
            "target": {
                "type": "minecraft:matching_blocks",
                "blocks": [
                    "minecraft:stone", "minecraft:smooth_stone", "minecraft:polished_andesite",
                    "minecraft:calcite", "minecraft:red_terracotta", "minecraft:terracotta",
                    "minecraft:deepslate", "minecraft:grass_block", "minecraft:dirt",
                ],
            },
            "radius": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 7},
            "half_height": 1,
        },
    })
    write_json(pf_dir / "radiolaria_basin.json", heightmap_placed("radiolaria_basin", count=2))

    write_json(cf_dir / "vex_monolith.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 8},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:smooth_stone"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:cut_copper"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:sea_lantern"}}},
            ],
        },
    })
    write_json(pf_dir / "vex_monolith.json", heightmap_placed("vex_monolith", count=2))

    write_json(cf_dir / "vex_brass_pylon.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:cut_copper"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:gold_block"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:end_rod", "Properties": {"facing": "up"}}}},
            ],
        },
    })
    write_json(pf_dir / "vex_brass_pylon.json", heightmap_placed("vex_brass_pylon", chance=2))

    write_json(cf_dir / "vex_data_cube.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:polished_deepslate"}},
    })
    write_json(pf_dir / "vex_data_cube.json", heightmap_placed("vex_data_cube", count=2))

    # Iconic Nessus Pale-Trunked Crimson Canopy Alien Trees!
    write_json(cf_dir / "vex_nessus_tree.json", {
        "type": "minecraft:tree",
        "config": {
            "ignore_vines": True,
            "force_dirt": False,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 2},
            "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:smooth_stone"}},
            "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:quartz_pillar", "Properties": {"axis": "y"}}},
            "foliage_provider": {
                "type": "minecraft:weighted_state_provider",
                "entries": [
                    {"weight": 12, "data": {"Name": "minecraft:nether_wart_block"}},
                    {"weight": 1, "data": {"Name": "minecraft:shroomlight"}},
                ],
            },
            "trunk_placer": {"type": "minecraft:forking_trunk_placer", "base_height": 5, "height_rand_a": 3, "height_rand_b": 2},
            "foliage_placer": {"type": "minecraft:acacia_foliage_placer", "radius": 2, "offset": 0},
            "decorators": [],
        },
    })
    write_json(pf_dir / "vex_nessus_tree.json", heightmap_placed(
        "vex_nessus_tree",
        count=3,
        extra_filters=[{
            "type": "minecraft:block_predicate_filter",
            "predicate": {
                "type": "minecraft:matching_blocks",
                "offset": [0, -1, 0],
                "blocks": [
                    "minecraft:red_terracotta", "minecraft:terracotta", "minecraft:smooth_stone",
                    "minecraft:polished_andesite", "minecraft:calcite", "minecraft:grass_block", "minecraft:dirt",
                ],
            },
        }],
    ))

    # --- FALLEN FEATURES ---
    write_json(cf_dir / "fallen_scrap_pillar.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 5},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:oxidized_cut_copper"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:exposed_cut_copper"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}}},
            ],
        },
    })
    write_json(pf_dir / "fallen_scrap_pillar.json", heightmap_placed("fallen_scrap_pillar", chance=3))

    write_json(cf_dir / "fallen_ether_vent.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": 1, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:deepslate_bricks"}}},
                {"height": 1, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:sea_lantern"}}},
                {"height": 1, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:cyan_stained_glass"}}},
                {"height": 1, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:lightning_rod", "Properties": {"facing": "up", "waterlogged": "false"}}}},
            ],
        },
    })
    write_json(pf_dir / "fallen_ether_vent.json", heightmap_placed("fallen_ether_vent", chance=4))

    write_json(cf_dir / "fallen_dusk_banner_post.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": 1, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}}},
                {"height": 2, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:purple_wool"}}},
                {"height": 1, "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:soul_lantern", "Properties": {"hanging": "false", "waterlogged": "false"}}}},
            ],
        },
    })
    write_json(pf_dir / "fallen_dusk_banner_post.json", heightmap_placed("fallen_dusk_banner_post", chance=5))

    write_json(cf_dir / "fallen_mossy_boulder.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:mossy_cobblestone"}},
    })
    write_json(pf_dir / "fallen_mossy_boulder.json", heightmap_placed("fallen_mossy_boulder", count=2))

    # --- HIVE FEATURES ---
    write_json(cf_dir / "hive_chitin_spike.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 6},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:blackstone"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:bone_block", "Properties": {"axis": "y"}}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:verdant_froglight"}}},
            ],
        },
    })
    write_json(pf_dir / "hive_chitin_spike.json", heightmap_placed("hive_chitin_spike", count=2))

    write_json(cf_dir / "hive_calcified_spire.json", {
        "type": "minecraft:tree",
        "config": {
            "ignore_vines": True,
            "force_dirt": False,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
            "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:blackstone"}},
            "trunk_provider": {
                "type": "minecraft:weighted_state_provider",
                "entries": [
                    {"weight": 5, "data": {"Name": "minecraft:polished_blackstone_bricks"}},
                    {"weight": 3, "data": {"Name": "minecraft:red_nether_bricks"}},
                    {"weight": 3, "data": {"Name": "minecraft:bone_block", "Properties": {"axis": "y"}}},
                    {"weight": 1, "data": {"Name": "minecraft:verdant_froglight"}},
                ],
            },
            "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:air"}},
            "trunk_placer": {"type": "minecraft:forking_trunk_placer", "base_height": 5, "height_rand_a": 4, "height_rand_b": 2},
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": 0, "offset": 0, "height": 0},
            "decorators": [],
        },
    })
    write_json(pf_dir / "hive_calcified_spire.json", heightmap_placed(
        "hive_calcified_spire",
        count=2,
        extra_filters=[{
            "type": "minecraft:block_predicate_filter",
            "predicate": {
                "type": "minecraft:matching_blocks",
                "offset": [0, -1, 0],
                "blocks": [
                    "minecraft:blackstone", "minecraft:deepslate", "minecraft:basalt",
                    "minecraft:bone_block", "minecraft:red_nether_bricks", "minecraft:soul_soil", "minecraft:tuff",
                ],
            },
        }],
    ))

    write_json(cf_dir / "hive_bone_cluster.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:blackstone"}},
    })
    write_json(pf_dir / "hive_bone_cluster.json", heightmap_placed("hive_bone_cluster", count=2))

    write_json(cf_dir / "hive_soulfire_pit.json", {
        "type": "minecraft:disk",
        "config": {
            "state_provider": {
                "fallback": {
                    "type": "minecraft:weighted_state_provider",
                    "entries": [
                        {"weight": 6, "data": {"Name": "minecraft:soul_soil"}},
                        {"weight": 3, "data": {"Name": "minecraft:polished_blackstone_bricks"}},
                        {"weight": 1, "data": {"Name": "minecraft:verdant_froglight"}},
                    ],
                },
                "rules": [],
            },
            "target": {
                "type": "minecraft:matching_blocks",
                "blocks": [
                    "minecraft:blackstone", "minecraft:deepslate", "minecraft:basalt",
                    "minecraft:bone_block", "minecraft:red_nether_bricks", "minecraft:soul_soil", "minecraft:tuff",
                ],
            },
            "radius": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
            "half_height": 1,
        },
    })
    write_json(pf_dir / "hive_soulfire_pit.json", heightmap_placed("hive_soulfire_pit", count=2))

    # --- CABAL FEATURES ---
    write_json(cf_dir / "cabal_dead_tree.json", {
        "type": "minecraft:tree",
        "config": {
            "ignore_vines": True,
            "force_dirt": False,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
            "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:coarse_dirt"}},
            "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:stripped_dark_oak_log", "Properties": {"axis": "y"}}},
            "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:air"}},
            "trunk_placer": {"type": "minecraft:forking_trunk_placer", "base_height": 4, "height_rand_a": 3, "height_rand_b": 2},
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": 0, "offset": 0, "height": 0},
            "decorators": [],
        },
    })
    write_json(pf_dir / "cabal_dead_tree.json", heightmap_placed(
        "cabal_dead_tree",
        count=3,
        extra_filters=[{
            "type": "minecraft:block_predicate_filter",
            "predicate": {
                "type": "minecraft:matching_blocks",
                "offset": [0, -1, 0],
                "blocks": [
                    "minecraft:coarse_dirt", "minecraft:red_sand", "minecraft:orange_terracotta",
                    "minecraft:terracotta", "minecraft:basalt", "minecraft:blackstone", "minecraft:grass_block",
                ],
            },
        }],
    ))

    write_json(cf_dir / "cabal_charred_tree.json", {
        "type": "minecraft:tree",
        "config": {
            "ignore_vines": True,
            "force_dirt": False,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
            "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:coarse_dirt"}},
            "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:basalt", "Properties": {"axis": "y"}}},
            "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:air"}},
            "trunk_placer": {"type": "minecraft:forking_trunk_placer", "base_height": 3, "height_rand_a": 3, "height_rand_b": 1},
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": 0, "offset": 0, "height": 0},
            "decorators": [],
        },
    })
    write_json(pf_dir / "cabal_charred_tree.json", heightmap_placed(
        "cabal_charred_tree",
        count=2,
        extra_filters=[{
            "type": "minecraft:block_predicate_filter",
            "predicate": {
                "type": "minecraft:matching_blocks",
                "offset": [0, -1, 0],
                "blocks": [
                    "minecraft:coarse_dirt", "minecraft:red_sand", "minecraft:orange_terracotta",
                    "minecraft:terracotta", "minecraft:basalt", "minecraft:blackstone", "minecraft:grass_block",
                ],
            },
        }],
    ))

    write_json(cf_dir / "cabal_slag_crater.json", {
        "type": "minecraft:disk",
        "config": {
            "state_provider": {
                "fallback": {
                    "type": "minecraft:weighted_state_provider",
                    "entries": [
                        {"weight": 6, "data": {"Name": "minecraft:blackstone"}},
                        {"weight": 3, "data": {"Name": "minecraft:basalt", "Properties": {"axis": "y"}}},
                        {"weight": 2, "data": {"Name": "minecraft:magma_block"}},
                    ],
                },
                "rules": [],
            },
            "target": {
                "type": "minecraft:matching_blocks",
                "blocks": [
                    "minecraft:coarse_dirt", "minecraft:red_sand", "minecraft:orange_terracotta",
                    "minecraft:terracotta", "minecraft:basalt", "minecraft:blackstone", "minecraft:red_sandstone",
                ],
            },
            "radius": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 5},
            "half_height": 1,
        },
    })
    write_json(pf_dir / "cabal_slag_crater.json", heightmap_placed("cabal_slag_crater", count=2))

    write_json(cf_dir / "cabal_sandstone_butte.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:red_sandstone"}},
    })
    write_json(pf_dir / "cabal_sandstone_butte.json", heightmap_placed("cabal_sandstone_butte", count=2))

    write_json(cf_dir / "cabal_iron_debris.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:red_concrete"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}}},
            ],
        },
    })
    write_json(pf_dir / "cabal_iron_debris.json", heightmap_placed("cabal_iron_debris", chance=3))


# ---------------------------------------------------------------------------
# 5. Four Feature-Full Biomes + Spawn Costs + Rebalanced Biome Modifiers
# ---------------------------------------------------------------------------
def base_overworld_features(lakes_extra=None, local_extra=None, surface_extra=None, vegetal_extra=None):
    return [
        [],
        ["minecraft:lake_lava_underground", "minecraft:lake_lava_surface"] + (lakes_extra or []),
        ["minecraft:amethyst_geode"] + (local_extra or []),
        ["minecraft:monster_room", "minecraft:monster_room_deep"],
        surface_extra or [],
        [],
        [
            "minecraft:ore_dirt", "minecraft:ore_gravel",
            "minecraft:ore_granite_upper", "minecraft:ore_granite_lower",
            "minecraft:ore_diorite_upper", "minecraft:ore_diorite_lower",
            "minecraft:ore_andesite_upper", "minecraft:ore_andesite_lower",
            "minecraft:ore_tuff",
            "minecraft:ore_coal_upper", "minecraft:ore_coal_lower",
            "minecraft:ore_iron_upper", "minecraft:ore_iron_middle", "minecraft:ore_iron_small",
            "minecraft:ore_gold", "minecraft:ore_gold_lower",
            "minecraft:ore_redstone", "minecraft:ore_redstone_lower",
            "minecraft:ore_diamond", "minecraft:ore_diamond_medium", "minecraft:ore_diamond_large", "minecraft:ore_diamond_buried",
            "minecraft:ore_lapis", "minecraft:ore_lapis_buried",
            "minecraft:ore_copper",
            "minecraft:underwater_magma",
            "minecraft:disk_sand", "minecraft:disk_clay", "minecraft:disk_gravel",
        ],
        [],
        ["minecraft:spring_water", "minecraft:spring_lava"],
        ["minecraft:glow_lichen"] + (vegetal_extra or []),
        ["minecraft:freeze_top_layer"],
    ]


def base_carvers():
    return {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]}


def make_spawn_costs(entity_ids, budget: float = 0.14, charge: float = 0.85):
    return {eid: {"energy_budget": budget, "charge": charge} for eid in entity_ids}


def generate_biomes():
    bdir = DATA / "worldgen" / "biome"

    fallen_mobs = [
        {"type": "destiny2mc:fallen_dreg", "weight": 12, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:fallen_wretch", "weight": 8, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:fallen_vandal_sniper", "weight": 7, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:fallen_shank", "weight": 8, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:fallen_captain_rifle", "weight": 4, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:fallen_captain_scorch", "weight": 3, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:devils_servitor", "weight": 2, "minCount": 1, "maxCount": 1},
    ]
    write_json(bdir / "fallen_timberland.json", {
        "has_precipitation": True,
        "temperature": 0.45,
        "downfall": 0.75,
        "effects": {
            "sky_color": 0x8EA8B5,
            "fog_color": 0xA6BDC4,
            "water_color": 0x3D6E78,
            "water_fog_color": 0x1E3A42,
            "grass_color": 0x5D7A4E,
            "foliage_color": 0x4B6842,
            "particle": {"options": {"type": "minecraft:spore_blossom_air"}, "probability": 0.003},
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
        },
        "carvers": base_carvers(),
        "features": base_overworld_features(
            local_extra=["minecraft:forest_rock", "destiny2mc:fallen_mossy_boulder"],
            surface_extra=[
                "destiny2mc:fallen_scrap_pillar",
                "destiny2mc:fallen_ether_vent",
                "destiny2mc:fallen_dusk_banner_post",
            ],
            vegetal_extra=[
                "minecraft:trees_old_growth_pine_taiga",
                "minecraft:trees_taiga",
                "minecraft:flower_default",
                "minecraft:patch_large_fern",
                "minecraft:patch_grass_taiga_2",
                "minecraft:brown_mushroom_taiga",
                "minecraft:red_mushroom_taiga",
                "minecraft:patch_berry_common",
            ],
        ),
        "spawners": {
            "monster": fallen_mobs,
            "creature": [
                {"type": "minecraft:wolf", "weight": 6, "minCount": 2, "maxCount": 4},
                {"type": "minecraft:fox", "weight": 6, "minCount": 2, "maxCount": 3},
            ],
            "ambient": [{"type": "minecraft:bat", "weight": 8, "minCount": 2, "maxCount": 5}],
            "axolotls": [], "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": [],
        },
        "spawn_costs": make_spawn_costs([m["type"] for m in fallen_mobs]),
    })

    hive_mobs = [
        {"type": "destiny2mc:hive_thrall", "weight": 14, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:hive_acolyte", "weight": 11, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:hive_cursed_thrall", "weight": 5, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:hive_knight", "weight": 5, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:hive_wizard", "weight": 3, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:hive_ogre", "weight": 2, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:lucent_knight", "weight": 1, "minCount": 1, "maxCount": 1},
    ]
    write_json(bdir / "hive_crags.json", {
        "has_precipitation": False,
        "temperature": 0.35,
        "downfall": 0.1,
        "effects": {
            "sky_color": 0x4A5244,
            "fog_color": 0x3B4436,
            "water_color": 0x3A5442,
            "water_fog_color": 0x1A2920,
            "grass_color": 0x4C5440,
            "foliage_color": 0x3E4635,
            "particle": {"options": {"type": "minecraft:ash"}, "probability": 0.015},
            "mood_sound": {"sound": "minecraft:ambient.soul_sand_valley.mood", "tick_delay": 4800, "block_search_extent": 8, "offset": 2.0},
        },
        "carvers": base_carvers(),
        "features": base_overworld_features(
            local_extra=["destiny2mc:hive_bone_cluster", "destiny2mc:hive_soulfire_pit"],
            surface_extra=["destiny2mc:hive_chitin_spike"],
            vegetal_extra=[
                "destiny2mc:hive_calcified_spire",
                "minecraft:patch_dead_bush",
                "minecraft:brown_mushroom_normal",
                "minecraft:red_mushroom_normal",
            ],
        ),
        "spawners": {
            "monster": hive_mobs,
            "creature": [],
            "ambient": [{"type": "minecraft:bat", "weight": 8, "minCount": 2, "maxCount": 5}],
            "axolotls": [], "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": [],
        },
        "spawn_costs": make_spawn_costs([m["type"] for m in hive_mobs]),
    })

    vex_mobs = [
        {"type": "destiny2mc:vex_goblin", "weight": 14, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:vex_hobgoblin", "weight": 8, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:vex_harpy", "weight": 9, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:vex_minotaur", "weight": 4, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:vex_hydra", "weight": 2, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:vex_wyvern", "weight": 2, "minCount": 1, "maxCount": 1},
    ]
    write_json(bdir / "vex_expanse.json", {
        "has_precipitation": False,
        "temperature": 0.8,
        "downfall": 0.1,
        "effects": {
            "sky_color": 0xB8D6DE,
            "fog_color": 0xCFE6EC,
            "water_color": 0xE8F7FA,
            "water_fog_color": 0xB8DDE6,
            "grass_color": 0xA63838,
            "foliage_color": 0xB83B3B,
            "particle": {"options": {"type": "minecraft:end_rod"}, "probability": 0.0025},
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
        },
        "carvers": base_carvers(),
        "features": base_overworld_features(
            lakes_extra=["destiny2mc:radiolaria_pool"],
            local_extra=["destiny2mc:radiolaria_basin", "destiny2mc:vex_data_cube"],
            surface_extra=["destiny2mc:vex_monolith", "destiny2mc:vex_brass_pylon"],
            vegetal_extra=[
                "destiny2mc:vex_nessus_tree",
                "minecraft:patch_grass_savanna",
            ],
        ),
        "spawners": {
            "monster": vex_mobs,
            "creature": [], "ambient": [],
            "axolotls": [], "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": [],
        },
        "spawn_costs": make_spawn_costs([m["type"] for m in vex_mobs]),
    })

    cabal_mobs = [
        {"type": "destiny2mc:cabal_legionary", "weight": 13, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:cabal_phalanx", "weight": 8, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:cabal_psion", "weight": 8, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:cabal_warbeast", "weight": 7, "minCount": 1, "maxCount": 2},
        {"type": "destiny2mc:cabal_centurion", "weight": 4, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:cabal_incendior", "weight": 3, "minCount": 1, "maxCount": 1},
        {"type": "destiny2mc:cabal_colossus", "weight": 2, "minCount": 1, "maxCount": 1},
    ]
    write_json(bdir / "cabal_barrens.json", {
        "has_precipitation": False,
        "temperature": 1.4,
        "downfall": 0.0,
        "effects": {
            "sky_color": 0xC97A53,
            "fog_color": 0xB56846,
            "water_color": 0x5C4D42,
            "water_fog_color": 0x2F2620,
            "grass_color": 0x7A5B3E,
            "foliage_color": 0x5C4A38,
            "particle": {"options": {"type": "minecraft:ash"}, "probability": 0.01},
            "mood_sound": {"sound": "minecraft:ambient.basalt_deltas.mood", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
        },
        "carvers": base_carvers(),
        "features": base_overworld_features(
            local_extra=["destiny2mc:cabal_slag_crater", "destiny2mc:cabal_sandstone_butte"],
            surface_extra=["destiny2mc:cabal_iron_debris"],
            vegetal_extra=[
                "minecraft:patch_dead_bush_badlands",
                "destiny2mc:cabal_dead_tree",
                "destiny2mc:cabal_charred_tree",
            ],
        ),
        "spawners": {
            "monster": cabal_mobs,
            "creature": [], "ambient": [],
            "axolotls": [], "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": [],
        },
        "spawn_costs": make_spawn_costs([m["type"] for m in cabal_mobs]),
    })


def generate_biome_modifiers():
    mdir = DATA / "neoforge" / "biome_modifier"

    write_json(mdir / "frontier_fallen.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:taiga", "minecraft:snowy_taiga", "minecraft:windswept_hills", "minecraft:forest", "minecraft:stony_shore"],
        "spawners": [
            {"type": "destiny2mc:fallen_dreg", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:fallen_captain_rifle", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_hive.json", {
        "type": "neoforge:add_spawns",
        "biomes": "#destiny2mc:has_hive_surface",
        "spawners": [
            {"type": "destiny2mc:hive_acolyte", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:hive_knight", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_hive_caves.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:dripstone_caves", "minecraft:lush_caves", "minecraft:deep_dark"],
        "spawners": [
            {"type": "destiny2mc:hive_thrall", "weight": 3, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:hive_knight", "weight": 2, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:hive_wizard", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_vex.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:desert", "minecraft:jungle", "minecraft:stony_peaks", "minecraft:end_midlands"],
        "spawners": [
            {"type": "destiny2mc:vex_goblin", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:vex_minotaur", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_cabal.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:desert", "minecraft:badlands", "minecraft:wooded_badlands", "minecraft:savanna"],
        "spawners": [
            {"type": "destiny2mc:cabal_legionary", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:cabal_centurion", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_scorn.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:dark_forest"],
        "spawners": [
            {"type": "destiny2mc:scorn_raider", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:scorn_chieftain", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_taken.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:dark_forest", "minecraft:old_growth_pine_taiga", "minecraft:the_end", "minecraft:end_highlands", "minecraft:end_midlands"],
        "spawners": [
            {"type": "destiny2mc:taken_acolyte", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:taken_captain", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:taken_knight", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_taken_rare.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:soul_sand_valley", "minecraft:warped_forest"],
        "spawners": [
            {"type": "destiny2mc:taken_captain", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_dread.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:end_highlands", "minecraft:end_midlands", "minecraft:stony_peaks", "minecraft:nether_wastes", "minecraft:basalt_deltas"],
        "spawners": [
            {"type": "destiny2mc:dread_attendant", "weight": 2, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:dread_omen", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:dread_tormentor", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })
    write_json(mdir / "frontier_corpus.json", {
        "type": "neoforge:add_spawns",
        "biomes": ["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_slopes", "minecraft:frozen_peaks"],
        "spawners": [
            {"type": "destiny2mc:corpus_crewman", "weight": 3, "minCount": 1, "maxCount": 2},
            {"type": "destiny2mc:corpus_prod_crewman", "weight": 2, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_moa", "weight": 2, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_shield_osprey", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_shockwave_moa", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_tech", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_nullifier", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_bursa", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_hyena", "weight": 1, "minCount": 1, "maxCount": 1},
            {"type": "destiny2mc:corpus_raknoid", "weight": 1, "minCount": 1, "maxCount": 1},
        ],
    })


# ---------------------------------------------------------------------------
# 6. Structure Routing, Template Pools, Boss Strongholds, and Structure Sets
# ---------------------------------------------------------------------------
def generate_structure_worldgen():
    sdir = DATA / "worldgen" / "structure"
    pdir = DATA / "worldgen" / "template_pool" / "factions"
    ssdir = DATA / "worldgen" / "structure_set"
    tdir = DATA / "tags" / "worldgen" / "biome"

    write_json(tdir / "has_fallen_base.json", {"replace": False, "values": ["destiny2mc:fallen_timberland"]})
    write_json(tdir / "has_hive_citadel.json", {"replace": False, "values": ["destiny2mc:hive_crags"]})
    write_json(tdir / "has_vex_structures.json", {"replace": False, "values": ["destiny2mc:vex_expanse"]})
    write_json(tdir / "has_cabal_base.json", {"replace": False, "values": ["destiny2mc:cabal_barrens"]})
    write_json(tdir / "has_scorn_structures.json", {"replace": False, "values": ["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:dark_forest"]})
    write_json(tdir / "has_dread_structures.json", {"replace": False, "values": ["minecraft:stony_peaks", "minecraft:windswept_gravelly_hills", "minecraft:dark_forest"]})
    write_json(MC_DATA / "tags" / "worldgen" / "biome" / "is_overworld.json", {
        "replace": False,
        "values": [
            "destiny2mc:fallen_timberland",
            "destiny2mc:hive_crags",
            "destiny2mc:vex_expanse",
            "destiny2mc:cabal_barrens",
        ],
    })

    # Route existing Frontier Ruins & Dungeons strictly to their faction biomes!
    write_json(sdir / "cosmodrome_remnant.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_fallen_base",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:frontier/cosmodrome_remnant",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 32,
        "use_expansion_hack": False,
        "spawn_overrides": {
            "monster": {"bounding_box": "piece", "spawns": [{"type": "destiny2mc:fallen_dreg", "weight": 2, "minCount": 1, "maxCount": 2}]}
        },
    })
    write_json(sdir / "vex_conduit.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_vex_structures",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:frontier/vex_conduit",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 32,
        "use_expansion_hack": False,
        "spawn_overrides": {
            "monster": {"bounding_box": "piece", "spawns": [{"type": "destiny2mc:vex_goblin", "weight": 2, "minCount": 1, "maxCount": 2}]}
        },
    })
    write_json(sdir / "warmind_relay.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_cabal_base",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:frontier/warmind_relay",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 32,
        "use_expansion_hack": False,
        "spawn_overrides": {
            "monster": {"bounding_box": "piece", "spawns": [{"type": "destiny2mc:cabal_legionary", "weight": 2, "minCount": 1, "maxCount": 2}]}
        },
    })
    write_json(sdir / "exodus_bulkhead.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_scorn_structures",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:frontier/exodus_bulkhead",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 32,
        "use_expansion_hack": False,
        "spawn_overrides": {
            "monster": {"bounding_box": "piece", "spawns": [{"type": "destiny2mc:scorn_raider", "weight": 2, "minCount": 1, "maxCount": 2}]}
        },
    })
    write_json(sdir / "creation_annex.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_dread_structures",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:frontier/creation_annex",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 32,
        "use_expansion_hack": False,
        "spawn_overrides": {
            "monster": {"bounding_box": "piece", "spawns": [{"type": "destiny2mc:dread_attendant", "weight": 2, "minCount": 1, "maxCount": 2}]}
        },
    })

    # Dungeons matched to faction biomes
    write_json(sdir / "heresy_pit.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_hive_citadel",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:dungeons/heresy_pit",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 40,
        "use_expansion_hack": False,
        "spawn_overrides": {},
    })
    write_json(sdir / "siren_spire.json", {
        "type": "minecraft:jigsaw",
        "biomes": "#destiny2mc:has_vex_structures",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:dungeons/siren_spire",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 40,
        "use_expansion_hack": False,
        "spawn_overrides": {},
    })
    write_json(sdir / "avarice_vault.json", {
        "type": "minecraft:jigsaw",
        "biomes": ["destiny2mc:fallen_timberland", "destiny2mc:hive_crags"],
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:dungeons/avarice_vault",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 40,
        "use_expansion_hack": False,
        "spawn_overrides": {},
    })
    write_json(sdir / "petition_court.json", {
        "type": "minecraft:jigsaw",
        "biomes": ["minecraft:dark_forest", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga"],
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "start_pool": "destiny2mc:dungeons/petition_court",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 40,
        "use_expansion_hack": False,
        "spawn_overrides": {},
    })

    # Template pools for all 5 main faction bases + 9 boss strongholds
    all_faction_templates = (
        "fallen_outpost", "hive_citadel", "vex_gate_shrine", "vex_citadel_conflux", "cabal_firebase",
        "fallen_walker_yard", "fallen_ketch_bastion",
        "hive_darkblade_pit", "hive_scarlet_spire",
        "vex_modular_arena", "vex_primordial_roost",
        "cabal_land_tank", "cabal_arms_depot",
        "scorn_fanatic_lair",
    )
    for name in all_faction_templates:
        write_json(pdir / f"{name}.json", {
            "name": f"destiny2mc:factions/{name}",
            "fallback": "minecraft:empty",
            "elements": [{
                "weight": 1,
                "element": {
                    "element_type": "minecraft:single_pool_element",
                    "location": f"destiny2mc:factions/{name}",
                    "processors": {"processors": []},
                    "projection": "rigid",
                },
            }],
        })

    fallen_garrison = {
        "monster": {
            "bounding_box": "piece",
            "spawns": [
                {"type": "destiny2mc:fallen_dreg", "weight": 4, "minCount": 1, "maxCount": 2},
                {"type": "destiny2mc:fallen_vandal_sniper", "weight": 2, "minCount": 1, "maxCount": 1},
                {"type": "destiny2mc:fallen_captain_rifle", "weight": 1, "minCount": 1, "maxCount": 1},
            ],
        }
    }
    hive_garrison = {
        "monster": {
            "bounding_box": "piece",
            "spawns": [
                {"type": "destiny2mc:hive_thrall", "weight": 4, "minCount": 1, "maxCount": 2},
                {"type": "destiny2mc:hive_acolyte", "weight": 3, "minCount": 1, "maxCount": 2},
                {"type": "destiny2mc:hive_knight", "weight": 1, "minCount": 1, "maxCount": 1},
            ],
        }
    }
    vex_garrison = {
        "monster": {
            "bounding_box": "piece",
            "spawns": [
                {"type": "destiny2mc:vex_goblin", "weight": 4, "minCount": 1, "maxCount": 2},
                {"type": "destiny2mc:vex_hobgoblin", "weight": 2, "minCount": 1, "maxCount": 1},
                {"type": "destiny2mc:vex_harpy", "weight": 2, "minCount": 1, "maxCount": 1},
            ],
        }
    }
    cabal_garrison = {
        "monster": {
            "bounding_box": "piece",
            "spawns": [
                {"type": "destiny2mc:cabal_legionary", "weight": 4, "minCount": 1, "maxCount": 2},
                {"type": "destiny2mc:cabal_phalanx", "weight": 2, "minCount": 1, "maxCount": 1},
                {"type": "destiny2mc:cabal_psion", "weight": 2, "minCount": 1, "maxCount": 1},
            ],
        }
    }
    scorn_garrison = {
        "monster": {
            "bounding_box": "piece",
            "spawns": [
                {"type": "destiny2mc:scorn_stalker", "weight": 4, "minCount": 1, "maxCount": 2},
                {"type": "destiny2mc:scorn_raider", "weight": 2, "minCount": 1, "maxCount": 1},
            ],
        }
    }

    struct_specs = [
        ("fallen_outpost", "#destiny2mc:has_fallen_base", "beard_thin", 0, 40, fallen_garrison),
        ("fallen_walker_yard", "#destiny2mc:has_fallen_base", "beard_thin", 0, 44, fallen_garrison),
        ("fallen_ketch_bastion", "#destiny2mc:has_fallen_base", "beard_thin", 0, 42, fallen_garrison),
        ("hive_citadel", "#destiny2mc:has_hive_citadel", "none", -26, 48, hive_garrison),
        ("hive_darkblade_pit", "#destiny2mc:has_hive_citadel", "beard_thin", 0, 42, hive_garrison),
        ("hive_scarlet_spire", "#destiny2mc:has_hive_citadel", "beard_thin", 0, 40, hive_garrison),
        ("vex_gate_shrine", "#destiny2mc:has_vex_structures", "beard_thin", 0, 40, vex_garrison),
        ("vex_citadel_conflux", "#destiny2mc:has_vex_structures", "beard_thin", 0, 44, vex_garrison),
        ("vex_modular_arena", "#destiny2mc:has_vex_structures", "beard_thin", 0, 42, vex_garrison),
        ("vex_primordial_roost", "#destiny2mc:has_vex_structures", "beard_thin", 0, 40, vex_garrison),
        ("cabal_firebase", "#destiny2mc:has_cabal_base", "beard_thin", 0, 52, cabal_garrison),
        ("cabal_land_tank", "#destiny2mc:has_cabal_base", "beard_thin", 0, 48, cabal_garrison),
        ("cabal_arms_depot", "#destiny2mc:has_cabal_base", "beard_thin", 0, 42, cabal_garrison),
        ("scorn_fanatic_lair", "#destiny2mc:has_scorn_structures", "beard_thin", 0, 40, scorn_garrison),
    ]
    for sid, btag, adapt, sy, max_d, spawns in struct_specs:
        write_json(sdir / f"{sid}.json", {
            "type": "minecraft:jigsaw",
            "biomes": btag,
            "step": "surface_structures",
            "terrain_adaptation": adapt,
            "start_pool": f"destiny2mc:factions/{sid}",
            "size": 1,
            "start_height": {"absolute": sy},
            "project_start_to_heightmap": "WORLD_SURFACE_WG",
            "max_distance_from_center": max_d,
            "use_expansion_hack": False,
            "spawn_overrides": spawns,
        })

    # Structure sets tuned for large ~1,000-block biomes:
    write_json(ssdir / "fallen_bases.json", {
        "structures": [
            {"structure": "destiny2mc:fallen_outpost", "weight": 3},
            {"structure": "destiny2mc:cosmodrome_remnant", "weight": 2},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 15, "separation": 6, "salt": 410928371},
    })
    write_json(ssdir / "fallen_boss_strongholds.json", {
        "structures": [
            {"structure": "destiny2mc:fallen_walker_yard", "weight": 1},
            {"structure": "destiny2mc:fallen_ketch_bastion", "weight": 1},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 21, "separation": 9, "salt": 410928991},
    })

    write_json(ssdir / "hive_citadels.json", {
        "structures": [{"structure": "destiny2mc:hive_citadel", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 16, "separation": 7, "salt": 520193847},
    })
    write_json(ssdir / "hive_boss_strongholds.json", {
        "structures": [
            {"structure": "destiny2mc:hive_darkblade_pit", "weight": 1},
            {"structure": "destiny2mc:hive_scarlet_spire", "weight": 1},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 21, "separation": 9, "salt": 520193993},
    })

    write_json(ssdir / "vex_structures.json", {
        "structures": [
            {"structure": "destiny2mc:vex_gate_shrine", "weight": 3},
            {"structure": "destiny2mc:vex_citadel_conflux", "weight": 2},
            {"structure": "destiny2mc:vex_conduit", "weight": 2},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 15, "separation": 6, "salt": 630918274},
    })
    write_json(ssdir / "vex_boss_strongholds.json", {
        "structures": [
            {"structure": "destiny2mc:vex_modular_arena", "weight": 1},
            {"structure": "destiny2mc:vex_primordial_roost", "weight": 1},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 21, "separation": 9, "salt": 630918995},
    })

    write_json(ssdir / "cabal_bases.json", {
        "structures": [
            {"structure": "destiny2mc:cabal_firebase", "weight": 3},
            {"structure": "destiny2mc:warmind_relay", "weight": 2},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 16, "separation": 7, "salt": 740182936},
    })
    write_json(ssdir / "cabal_boss_strongholds.json", {
        "structures": [
            {"structure": "destiny2mc:cabal_land_tank", "weight": 1},
            {"structure": "destiny2mc:cabal_arms_depot", "weight": 1},
        ],
        "placement": {"type": "minecraft:random_spread", "spacing": 21, "separation": 9, "salt": 740182997},
    })

    write_json(ssdir / "frontier_ruins.json", {
        "structures": [
            {"structure": "destiny2mc:exodus_bulkhead", "weight": 2},
            {"structure": "destiny2mc:creation_annex", "weight": 2},
            {"structure": "destiny2mc:scorn_fanatic_lair", "weight": 1},
        ],
        "placement": {
            "type": "minecraft:random_spread",
            "spacing": 28,
            "separation": 11,
            "salt": 126417892,
            "exclusion_zone": {"other_set": "minecraft:villages", "chunk_count": 3},
        },
    })

    write_json(ssdir / "atlas_dungeons.json", {
        "structures": [
            {"structure": "destiny2mc:petition_court", "weight": 1},
            {"structure": "destiny2mc:heresy_pit", "weight": 1},
            {"structure": "destiny2mc:avarice_vault", "weight": 1},
            {"structure": "destiny2mc:siren_spire", "weight": 1},
        ],
        "placement": {
            "type": "minecraft:random_spread",
            "spacing": 24,
            "separation": 9,
            "salt": 194718339,
            "exclusion_zone": {"other_set": "minecraft:villages", "chunk_count": 3},
        },
    })


def update_lang():
    lang_path = ASSETS / "lang" / "en_us.json"
    lang = json.loads(lang_path.read_text(encoding="utf-8"))
    lang.pop("block.destiny2mc.fake_radiolaria", None)
    lang.update({
        "block.destiny2mc.radiolaria": "Radiolaria",
        "item.destiny2mc.radiolaria_bucket": "Radiolaria Bucket",
        "death.attack.radiolaria": "%1$s was dissolved by Vex Radiolaria",
        "biome.destiny2mc.fallen_timberland": "Fallen Timberland",
        "biome.destiny2mc.hive_crags": "Hive Crags",
        "biome.destiny2mc.vex_expanse": "Radiolarian Expanse",
        "biome.destiny2mc.cabal_barrens": "Cabal Barrens",
        "item.destiny2mc.fieldron_cell": "Corpus Fieldron Cell",
        "salvage.destiny2mc.corpus": "A pressurized Corpus containment cell glowing with supercooled plasma.",
    })
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def generate_fieldron_texture():
    import base64
    tex = ASSETS / "textures" / "item" / "fieldron_cell.png"
    tex.parent.mkdir(parents=True, exist_ok=True)
    tex.write_bytes(base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAACC0lEQVR4nO2WwUsbQRSHv5YcS1xQMaWXrPQWhdBCC4I2VBAqWnBz8CCFhhZ6N5Cr5FjB9i8ogfZYbA9KLBZ7qF7qQTzo1fUiVlpBQ4+B7SHMkExmktndQHvI77ZvZuf7vfdmZwf66usf60avFnJS6aD5+ernqdXaPTHw9GUxmJl9oh3brm7xfXPdaOhmXLiauU5Tc3njvNgGANTsL2amjWOqYrXASaWDqbl8m5nt6pZ2vq4VkSvgpNLBrQEHgP2zCxk3wU2KZKAZ/tqr466stpgwSbcXIrVAGBgYGpGx5FoFv1ziwZ0R43s9aYGA10fHSK5VZLxWLMhK6Kph+hRDGRDwr28f4a6s8u7hbT7ufWkzAa374mB3x7imdQt0ZRfwFz/OqRULMn6ZHCZxcsS9yWkOdnf4c31lPIhCG6iPjjFY+yXjahuErn83KtAJDpYtaIZ/q35oKzuAXy5xmRwOBbcyoMKFdJknTo4k3FYdDQi4m8myvLTI49lnQKPnqonmtoBd9l0NjE/kcDNZ5r08G5/WWV5a5FW+0DJHLXsYOHTYhJPe8wCQcKF5r3H2f757H79cAhqljwIHSOiC4rhU4YB8XvDgjQKPIqNTJ5UOxidyVov4x4dA+OzB8jPMva8Yx+LAoctBZFMF//gwMhxi3ohE9nHU1bX6/xb3ADeTjZ29lYFuhuLA+/ov9Bf+1AFPSjO33AAAAABJRU5ErkJggg=="))


def main():
    generate_fieldron_texture()
    generate_loot_tables()
    generate_features()
    generate_biomes()
    generate_biome_modifiers()
    generate_structure_worldgen()
    update_lang()

    nbt_dir = DATA / "structure" / "factions"
    builders = {
        "fallen_outpost.nbt": build_fallen_outpost(),
        "hive_citadel.nbt": build_hive_citadel(),
        "vex_gate_shrine.nbt": build_vex_gate_shrine(),
        "vex_citadel_conflux.nbt": build_vex_citadel_conflux(),
        "cabal_firebase.nbt": build_cabal_firebase(),
        "fallen_walker_yard.nbt": build_fallen_walker_yard(),
        "fallen_ketch_bastion.nbt": build_fallen_ketch_bastion(),
        "hive_darkblade_pit.nbt": build_hive_darkblade_pit(),
        "hive_scarlet_spire.nbt": build_hive_scarlet_spire(),
        "vex_modular_arena.nbt": build_vex_modular_arena(),
        "vex_primordial_roost.nbt": build_vex_primordial_roost(),
        "cabal_land_tank.nbt": build_cabal_land_tank(),
        "cabal_arms_depot.nbt": build_cabal_arms_depot(),
        "scorn_fanatic_lair.nbt": build_scorn_fanatic_lair(),
    }
    for fname, sb in builders.items():
        p_cnt, b_cnt, e_cnt = sb.save(nbt_dir / fname)
        print(f"Wrote {fname}: size={sb.sx}x{sb.sy}x{sb.sz}, palette={p_cnt}, blocks={b_cnt}, entities={e_cnt}")


if __name__ == "__main__":
    main()
