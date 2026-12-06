#!/usr/bin/env python3
"""
Generates faction worldgen JSONs, biome modifiers, loot caches (preserving 7.0 Heavy Ammo rolls),
stronghold/outpost .nbt structures, and Corpus Fieldron Cell assets for Ageless Arsenal 7.0.
"""
from __future__ import annotations

import json
from pathlib import Path
import struct
import sys
import zlib

TOOLS_DIR = Path(__file__).resolve().parent
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

from faction_structures_nbt import (
    build_cabal_arms_depot,
    build_cabal_firebase,
    build_cabal_land_tank,
    build_fallen_ketch_bastion,
    build_fallen_outpost,
    build_fallen_walker_yard,
    build_hive_citadel,
    build_hive_darkblade_pit,
    build_hive_scarlet_spire,
    build_scorn_fanatic_lair,
    build_vex_citadel_conflux,
    build_vex_gate_shrine,
    build_vex_modular_arena,
    build_vex_primordial_roost,
    write_json,
)

ROOT = TOOLS_DIR.parent
RES = ROOT / "src" / "main" / "resources"
DATA = RES / "data" / "destiny2mc"
ASSETS = RES / "assets" / "destiny2mc"
MC_DATA = RES / "data" / "minecraft"


# ---------------------------------------------------------------------------
# 1. Corpus Fieldron Cell 16x16 Item Texture (preserves existing PNG if present)
# ---------------------------------------------------------------------------
def write_png_rgba(path: Path, width: int, height: int, pixels: list[list[tuple[int, int, int, int]]]) -> None:
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for r, g, b, a in pixels[y]:
            raw.extend((r & 255, g & 255, b & 255, a & 255))

    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def ensure_fieldron_texture(overwrite: bool = False) -> None:
    out = ASSETS / "textures" / "item" / "fieldron_cell.png"
    if out.exists() and not overwrite:
        return
    cmap = {
        ".": (0, 0, 0, 0),
        "K": (26, 32, 42, 255),
        "S": (74, 86, 104, 255),
        "M": (132, 148, 168, 255),
        "B": (56, 168, 224, 255),
        "C": (124, 228, 255, 255),
        "W": (236, 252, 255, 255),
    }
    grid = [
        "................",
        ".....KKKKKK.....",
        "....KSMMMMSK....",
        "....KSKKKKKSK...",
        "...KSKBBBBKSK...",
        "...KSMBCCBMSK...",
        "...KSKCWWCKSK...",
        "...KSMCWWMMSK...",
        "...KSKCWWCKSK...",
        "...KSMBCCBMSK...",
        "...KSKBBBBKSK...",
        "....KSKKKKKSK...",
        "....KSMMMMSK....",
        ".....KKKKKK.....",
        "................",
        "................",
    ]
    write_png_rgba(out, 16, 16, [[cmap[ch] for ch in row] for row in grid])


# ---------------------------------------------------------------------------
# 2. Faction & Boss Stronghold Chest Loot Tables (with 7.0 Heavy Ammo Bricks)
# ---------------------------------------------------------------------------
def _item_entry(name: str, weight: int, count_range: tuple[int, int] | None = None) -> dict:
    entry: dict = {"type": "minecraft:item", "name": name, "weight": weight}
    if count_range is not None:
        lo, hi = count_range
        entry["functions"] = [
            {
                "function": "minecraft:set_count",
                "count": {"type": "minecraft:uniform", "min": lo, "max": hi},
            }
        ]
    return entry


def _write_loot_preserving_heavy_ammo(path: Path, table: dict) -> None:
    """Writes chest loot table while preserving any extra custom heavy_ammo entries/pools added on disk."""
    if path.exists():
        try:
            existing = json.loads(path.read_text(encoding="utf-8"))
            new_raw = json.dumps(table)
            if "destiny2mc:heavy_ammo" in json.dumps(existing) and "destiny2mc:heavy_ammo" not in new_raw:
                for pool in existing.get("pools", []):
                    for ent in pool.get("entries", []):
                        if ent.get("name") == "destiny2mc:heavy_ammo":
                            table.setdefault("pools", [{}])[0].setdefault("entries", []).insert(2, ent)
                            break
        except Exception:
            pass
    write_json(path, table)


def generate_loot_tables() -> None:
    ldir = DATA / "loot_table" / "chests"

    # 1. Boss Stronghold Cache (includes destiny2mc:heavy_ammo 2..5 roll)
    _write_loot_preserving_heavy_ammo(ldir / "boss_stronghold_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 5, "max": 7},
                "entries": [
                    _item_entry("destiny2mc:special_ammo", 5, (6, 12)),
                    _item_entry("destiny2mc:heavy_ammo", 4, (2, 5)),
                    _item_entry("destiny2mc:conquest_token", 4, (1, 3)),
                    _item_entry("destiny2mc:ether_induction_coil", 3, (2, 5)),
                    _item_entry("destiny2mc:runed_marrow", 3, (2, 5)),
                    _item_entry("destiny2mc:conduit_lens", 3, (2, 5)),
                    _item_entry("destiny2mc:breech_seal", 3, (2, 5)),
                    _item_entry("destiny2mc:dark_ether_bellows", 2, (1, 3)),
                    _item_entry("destiny2mc:inversion_knot", 2, (1, 3)),
                    _item_entry("destiny2mc:resonant_tine", 2, (1, 3)),
                    _item_entry("destiny2mc:fieldron_cell", 2, (1, 3)),
                    _item_entry("minecraft:diamond", 4, (2, 4)),
                    _item_entry("minecraft:gold_ingot", 4, (4, 9)),
                    _item_entry("minecraft:golden_apple", 2, (1, 2)),
                    _item_entry("destiny2mc:polarization_core", 1, (1, 2)),
                ],
            },
            {
                "rolls": {"type": "minecraft:uniform", "min": 1, "max": 2},
                "entries": [
                    _item_entry("destiny2mc:mod_pack", 3),
                    _item_entry("destiny2mc:primary_mod_pack", 3),
                    _item_entry("destiny2mc:secondary_mod_pack", 3),
                    _item_entry("destiny2mc:melee_mod_pack", 3),
                    _item_entry("destiny2mc:exotic_engram", 2),
                ],
            },
        ],
    })

    # 2. Cabal Munitions Cache (includes destiny2mc:heavy_ammo 1..3 roll)
    _write_loot_preserving_heavy_ammo(ldir / "cabal_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item_entry("destiny2mc:breech_seal", 7, (2, 5)),
                    _item_entry("destiny2mc:special_ammo", 5, (4, 8)),
                    _item_entry("destiny2mc:heavy_ammo", 4, (1, 3)),
                    _item_entry("minecraft:iron_ingot", 5, (4, 9)),
                    _item_entry("minecraft:gold_ingot", 4, (3, 6)),
                    _item_entry("minecraft:gunpowder", 4, (3, 8)),
                    _item_entry("minecraft:blaze_powder", 3, (1, 3)),
                    _item_entry("minecraft:diamond", 2, (1, 2)),
                    _item_entry("destiny2mc:polarization_core", 1),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    _item_entry("destiny2mc:mod_pack", 2),
                    _item_entry("destiny2mc:conquest_token", 1),
                    _item_entry("destiny2mc:summon_valus_ta_aurc", 1),
                    _item_entry("destiny2mc:summon_bracus_zahn", 1),
                ],
            },
        ],
    })

    # 3. Fallen Cache
    _write_loot_preserving_heavy_ammo(ldir / "fallen_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item_entry("destiny2mc:ether_induction_coil", 7, (2, 5)),
                    _item_entry("destiny2mc:special_ammo", 5, (3, 7)),
                    _item_entry("minecraft:copper_ingot", 5, (4, 10)),
                    _item_entry("minecraft:iron_ingot", 4, (3, 7)),
                    _item_entry("minecraft:gold_ingot", 3, (2, 5)),
                    _item_entry("minecraft:emerald", 2, (1, 3)),
                    _item_entry("minecraft:diamond", 1, (1, 2)),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    _item_entry("destiny2mc:primary_mod_pack", 2),
                    _item_entry("destiny2mc:conquest_token", 1),
                    _item_entry("destiny2mc:summon_sepiks_prime", 1),
                    _item_entry("destiny2mc:summon_taniks", 1),
                ],
            },
        ],
    })

    # 4. Hive Cache
    _write_loot_preserving_heavy_ammo(ldir / "hive_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item_entry("destiny2mc:runed_marrow", 7, (2, 5)),
                    _item_entry("destiny2mc:special_ammo", 5, (3, 7)),
                    _item_entry("minecraft:bone", 4, (3, 8)),
                    _item_entry("minecraft:soul_lantern", 3, (1, 3)),
                    _item_entry("minecraft:gold_ingot", 4, (2, 6)),
                    _item_entry("minecraft:amethyst_shard", 3, (2, 5)),
                    _item_entry("minecraft:diamond", 2, (1, 2)),
                    _item_entry("minecraft:experience_bottle", 2, (2, 4)),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    _item_entry("destiny2mc:melee_mod_pack", 2),
                    _item_entry("destiny2mc:conquest_token", 1),
                    _item_entry("destiny2mc:summon_alak_hul", 1),
                    _item_entry("destiny2mc:summon_hashladun", 1),
                ],
            },
        ],
    })

    # 5. Scorn Cache
    _write_loot_preserving_heavy_ammo(ldir / "scorn_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item_entry("destiny2mc:dark_ether_bellows", 7, (2, 5)),
                    _item_entry("destiny2mc:special_ammo", 5, (3, 7)),
                    _item_entry("minecraft:copper_ingot", 4, (4, 9)),
                    _item_entry("minecraft:iron_ingot", 4, (3, 7)),
                    _item_entry("minecraft:amethyst_shard", 3, (2, 5)),
                    _item_entry("minecraft:gold_ingot", 3, (2, 5)),
                    _item_entry("minecraft:diamond", 2, (1, 2)),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 7},
                    _item_entry("destiny2mc:mod_pack", 2),
                    _item_entry("destiny2mc:summon_fikrul", 2),
                ],
            },
        ],
    })

    # 6. Vex Cache
    _write_loot_preserving_heavy_ammo(ldir / "vex_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item_entry("destiny2mc:conduit_lens", 7, (2, 5)),
                    _item_entry("destiny2mc:special_ammo", 5, (3, 7)),
                    _item_entry("minecraft:redstone", 5, (5, 12)),
                    _item_entry("minecraft:quartz", 4, (4, 9)),
                    _item_entry("minecraft:gold_ingot", 4, (2, 6)),
                    _item_entry("minecraft:ender_pearl", 2, (1, 3)),
                    _item_entry("minecraft:diamond", 2, (1, 2)),
                    _item_entry("destiny2mc:radiolaria_bucket", 1),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 8},
                    _item_entry("destiny2mc:secondary_mod_pack", 2),
                    _item_entry("destiny2mc:conquest_token", 1),
                    _item_entry("destiny2mc:summon_protheon_boss", 2),
                ],
            },
        ],
    })


# ---------------------------------------------------------------------------
# 3. Frontier Biome Modifiers (neoforge/biome_modifier/frontier_*.json)
# ---------------------------------------------------------------------------
def _spawner(entity_id: str, weight: int, min_c: int, max_c: int) -> dict:
    return {"type": entity_id, "weight": weight, "minCount": min_c, "maxCount": max_c}


def generate_biome_modifiers() -> None:
    mdir = DATA / "neoforge" / "biome_modifier"

    write_json(mdir / "frontier_fallen.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:taiga",
            "minecraft:snowy_taiga",
            "minecraft:windswept_hills",
            "minecraft:forest",
            "minecraft:stony_shore",
        ],
        "spawners": [
            _spawner("destiny2mc:fallen_dreg", 2, 1, 2),
            _spawner("destiny2mc:fallen_captain_rifle", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_hive.json", {
        "type": "neoforge:add_spawns",
        "biomes": "#destiny2mc:has_hive_surface",
        "spawners": [
            _spawner("destiny2mc:hive_acolyte", 2, 1, 2),
            _spawner("destiny2mc:hive_knight", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_hive_caves.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:dripstone_caves",
            "minecraft:deep_dark",
            "minecraft:lush_caves",
        ],
        "spawners": [
            _spawner("destiny2mc:hive_thrall", 3, 1, 2),
            _spawner("destiny2mc:hive_knight", 2, 1, 1),
            _spawner("destiny2mc:hive_wizard", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_vex.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:desert",
            "minecraft:jungle",
            "minecraft:stony_peaks",
            "minecraft:end_midlands",
        ],
        "spawners": [
            _spawner("destiny2mc:vex_goblin", 2, 1, 2),
            _spawner("destiny2mc:vex_minotaur", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_cabal.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:desert",
            "minecraft:badlands",
            "minecraft:wooded_badlands",
            "minecraft:savanna",
        ],
        "spawners": [
            _spawner("destiny2mc:cabal_legionary", 2, 1, 2),
            _spawner("destiny2mc:cabal_centurion", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_taken.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:dark_forest",
            "minecraft:old_growth_pine_taiga",
            "minecraft:the_end",
            "minecraft:end_highlands",
            "minecraft:end_midlands",
        ],
        "spawners": [
            _spawner("destiny2mc:taken_acolyte", 2, 1, 2),
            _spawner("destiny2mc:taken_captain", 1, 1, 1),
            _spawner("destiny2mc:taken_knight", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_taken_rare.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:soul_sand_valley",
            "minecraft:warped_forest",
        ],
        "spawners": [
            _spawner("destiny2mc:taken_captain", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_scorn.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:swamp",
            "minecraft:mangrove_swamp",
            "minecraft:dark_forest",
            "minecraft:eroded_badlands",
        ],
        "spawners": [
            _spawner("destiny2mc:scorn_raider", 2, 1, 2),
            _spawner("destiny2mc:scorn_chieftain", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_dread.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:end_highlands",
            "minecraft:end_midlands",
            "minecraft:stony_peaks",
            "minecraft:nether_wastes",
            "minecraft:basalt_deltas",
        ],
        "spawners": [
            _spawner("destiny2mc:dread_attendant", 2, 1, 2),
            _spawner("destiny2mc:dread_omen", 1, 1, 1),
            _spawner("destiny2mc:dread_tormentor", 1, 1, 1),
        ],
    })

    write_json(mdir / "frontier_corpus.json", {
        "type": "neoforge:add_spawns",
        "biomes": [
            "minecraft:snowy_plains",
            "minecraft:ice_spikes",
            "minecraft:snowy_slopes",
            "minecraft:frozen_peaks",
        ],
        "spawners": [
            _spawner("destiny2mc:corpus_crewman", 3, 1, 2),
            _spawner("destiny2mc:corpus_prod_crewman", 2, 1, 1),
            _spawner("destiny2mc:corpus_moa", 2, 1, 1),
            _spawner("destiny2mc:corpus_shield_osprey", 1, 1, 1),
            _spawner("destiny2mc:corpus_shockwave_moa", 1, 1, 1),
            _spawner("destiny2mc:corpus_tech", 1, 1, 1),
            _spawner("destiny2mc:corpus_nullifier", 1, 1, 1),
            _spawner("destiny2mc:corpus_bursa", 1, 1, 1),
            _spawner("destiny2mc:corpus_hyena", 1, 1, 1),
            _spawner("destiny2mc:corpus_raknoid", 1, 1, 1),
        ],
    })


# ---------------------------------------------------------------------------
# 4. Configured & Placed Features (Real Vex Radiolaria Fluid + Faction Props)
# ---------------------------------------------------------------------------
def _surface_placed(feature_id: str, first_mod: dict, extra_mods: list[dict] | None = None) -> dict:
    mods = [
        first_mod,
        {"type": "minecraft:in_square"},
        {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
    ]
    if extra_mods:
        mods.extend(extra_mods)
    mods.append({"type": "minecraft:biome"})
    return {"feature": feature_id, "placement": mods}


def generate_features() -> None:
    cf_dir = DATA / "worldgen" / "configured_feature"
    pf_dir = DATA / "worldgen" / "placed_feature"

    # Vex Radiolaria Pool & Basin (uses real destiny2mc:radiolaria fluid block)
    write_json(cf_dir / "radiolaria_pool.json", {
        "type": "minecraft:lake",
        "config": {
            "fluid": {
                "type": "minecraft:simple_state_provider",
                "state": {"Name": "destiny2mc:radiolaria", "Properties": {"level": "0"}},
            },
            "barrier": {
                "type": "minecraft:simple_state_provider",
                "state": {"Name": "minecraft:polished_deepslate"},
            },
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
                "fallback": {
                    "type": "minecraft:simple_state_provider",
                    "state": {"Name": "destiny2mc:radiolaria", "Properties": {"level": "0"}},
                },
                "rules": [],
            },
            "target": {
                "type": "minecraft:matching_blocks",
                "blocks": [
                    "minecraft:stone",
                    "minecraft:smooth_stone",
                    "minecraft:polished_andesite",
                    "minecraft:calcite",
                    "minecraft:red_terracotta",
                    "minecraft:terracotta",
                    "minecraft:deepslate",
                    "minecraft:grass_block",
                    "minecraft:dirt",
                ],
            },
            "radius": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 7},
            "half_height": 1,
        },
    })
    write_json(pf_dir / "radiolaria_basin.json", _surface_placed("destiny2mc:radiolaria_basin", {"type": "minecraft:count", "count": 2}))

    # Vex Monolith, Brass Pylon, Data Cube, and Crimson Nessus Tree
    write_json(cf_dir / "vex_monolith.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 8},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}},
                },
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:smooth_stone"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:cut_copper"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:sea_lantern"}},
                },
            ],
        },
    })
    write_json(pf_dir / "vex_monolith.json", _surface_placed("destiny2mc:vex_monolith", {"type": "minecraft:count", "count": 2}))

    write_json(cf_dir / "vex_brass_pylon.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:cut_copper"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:gold_block"}},
                },
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:end_rod", "Properties": {"facing": "up"}}},
                },
            ],
        },
    })
    write_json(pf_dir / "vex_brass_pylon.json", _surface_placed("destiny2mc:vex_brass_pylon", {"type": "minecraft:rarity_filter", "chance": 2}))

    write_json(cf_dir / "vex_data_cube.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:polished_deepslate"}},
    })
    write_json(pf_dir / "vex_data_cube.json", _surface_placed("destiny2mc:vex_data_cube", {"type": "minecraft:count", "count": 2}))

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
    write_json(pf_dir / "vex_nessus_tree.json", _surface_placed(
        "destiny2mc:vex_nessus_tree",
        {"type": "minecraft:count", "count": 3},
        [{
            "type": "minecraft:block_predicate_filter",
            "predicate": {
                "type": "minecraft:matching_blocks",
                "offset": [0, -1, 0],
                "blocks": [
                    "minecraft:red_terracotta",
                    "minecraft:terracotta",
                    "minecraft:smooth_stone",
                    "minecraft:polished_andesite",
                    "minecraft:calcite",
                    "minecraft:grass_block",
                    "minecraft:dirt",
                ],
            },
        }],
    ))

    # Cabal Dead/Charred Trees, Slag Craters, Sandstone Buttes, and Iron Debris
    cabal_ground_pred = [{
        "type": "minecraft:block_predicate_filter",
        "predicate": {
            "type": "minecraft:matching_blocks",
            "offset": [0, -1, 0],
            "blocks": [
                "minecraft:coarse_dirt",
                "minecraft:red_sand",
                "minecraft:orange_terracotta",
                "minecraft:terracotta",
                "minecraft:basalt",
                "minecraft:blackstone",
                "minecraft:grass_block",
            ],
        },
    }]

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
    write_json(pf_dir / "cabal_dead_tree.json", _surface_placed("destiny2mc:cabal_dead_tree", {"type": "minecraft:count", "count": 3}, cabal_ground_pred))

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
    write_json(pf_dir / "cabal_charred_tree.json", _surface_placed("destiny2mc:cabal_charred_tree", {"type": "minecraft:count", "count": 2}, cabal_ground_pred))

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
                    "minecraft:coarse_dirt",
                    "minecraft:red_sand",
                    "minecraft:orange_terracotta",
                    "minecraft:terracotta",
                    "minecraft:basalt",
                    "minecraft:blackstone",
                    "minecraft:red_sandstone",
                ],
            },
            "radius": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 5},
            "half_height": 1,
        },
    })
    write_json(pf_dir / "cabal_slag_crater.json", _surface_placed("destiny2mc:cabal_slag_crater", {"type": "minecraft:count", "count": 2}))

    write_json(cf_dir / "cabal_sandstone_butte.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:red_sandstone"}},
    })
    write_json(pf_dir / "cabal_sandstone_butte.json", _surface_placed("destiny2mc:cabal_sandstone_butte", {"type": "minecraft:count", "count": 2}))

    write_json(cf_dir / "cabal_iron_debris.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:red_concrete"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}},
                },
            ],
        },
    })
    write_json(pf_dir / "cabal_iron_debris.json", _surface_placed("destiny2mc:cabal_iron_debris", {"type": "minecraft:rarity_filter", "chance": 3}))

    # Hive Chitin Spikes, Bone Clusters, Soulfire Pits, and Calcified Spires
    write_json(cf_dir / "hive_chitin_spike.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 6},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:blackstone"}},
                },
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:bone_block", "Properties": {"axis": "y"}}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:verdant_froglight"}},
                },
            ],
        },
    })
    write_json(pf_dir / "hive_chitin_spike.json", _surface_placed("destiny2mc:hive_chitin_spike", {"type": "minecraft:count", "count": 2}))

    write_json(cf_dir / "hive_bone_cluster.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:blackstone"}},
    })
    write_json(pf_dir / "hive_bone_cluster.json", _surface_placed("destiny2mc:hive_bone_cluster", {"type": "minecraft:count", "count": 2}))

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
                    "minecraft:blackstone",
                    "minecraft:deepslate",
                    "minecraft:basalt",
                    "minecraft:bone_block",
                    "minecraft:red_nether_bricks",
                    "minecraft:soul_soil",
                    "minecraft:tuff",
                ],
            },
            "radius": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
            "half_height": 1,
        },
    })
    write_json(pf_dir / "hive_soulfire_pit.json", _surface_placed("destiny2mc:hive_soulfire_pit", {"type": "minecraft:count", "count": 2}))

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
    write_json(pf_dir / "hive_calcified_spire.json", _surface_placed(
        "destiny2mc:hive_calcified_spire",
        {"type": "minecraft:count", "count": 2},
        [{
            "type": "minecraft:block_predicate_filter",
            "predicate": {
                "type": "minecraft:matching_blocks",
                "offset": [0, -1, 0],
                "blocks": [
                    "minecraft:blackstone",
                    "minecraft:deepslate",
                    "minecraft:basalt",
                    "minecraft:bone_block",
                    "minecraft:red_nether_bricks",
                    "minecraft:soul_soil",
                    "minecraft:tuff",
                ],
            },
        }],
    ))

    # Fallen Scrap Pillars, Mossy Boulders, Ether Vents, and Dusk Banner Posts
    write_json(cf_dir / "fallen_scrap_pillar.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 5},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:oxidized_cut_copper"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:exposed_cut_copper"}},
                },
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}},
                },
            ],
        },
    })
    write_json(pf_dir / "fallen_scrap_pillar.json", _surface_placed("destiny2mc:fallen_scrap_pillar", {"type": "minecraft:rarity_filter", "chance": 3}))

    write_json(cf_dir / "fallen_mossy_boulder.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "minecraft:mossy_cobblestone"}},
    })
    write_json(pf_dir / "fallen_mossy_boulder.json", _surface_placed("destiny2mc:fallen_mossy_boulder", {"type": "minecraft:count", "count": 2}))

    write_json(cf_dir / "fallen_ether_vent.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:deepslate_bricks"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:sea_lantern"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:cyan_stained_glass"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:lightning_rod", "Properties": {"facing": "up", "waterlogged": "false"}}},
                },
            ],
        },
    })
    write_json(pf_dir / "fallen_ether_vent.json", _surface_placed("destiny2mc:fallen_ether_vent", {"type": "minecraft:rarity_filter", "chance": 4}))

    write_json(cf_dir / "fallen_dusk_banner_post.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:polished_deepslate"}},
                },
                {
                    "height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3},
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}},
                },
                {
                    "height": 2,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:purple_wool"}},
                },
                {
                    "height": 1,
                    "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:soul_lantern", "Properties": {"hanging": "false", "waterlogged": "false"}}},
                },
            ],
        },
    })
    write_json(pf_dir / "fallen_dusk_banner_post.json", _surface_placed("destiny2mc:fallen_dusk_banner_post", {"type": "minecraft:rarity_filter", "chance": 5}))


# ---------------------------------------------------------------------------
# 5. Four Destiny Faction Biomes (Strict Vanilla 1.21.1 FeatureSorter DAG Order)
# ---------------------------------------------------------------------------
def base_overworld_features(lakes_extra=None, local_extra=None, surface_extra=None, vegetal_extra=None) -> list[list[str]]:
    return [
        [],
        ["minecraft:lake_lava_underground", "minecraft:lake_lava_surface"] + (lakes_extra or []),
        ["minecraft:amethyst_geode"] + (local_extra or []),
        ["minecraft:monster_room", "minecraft:monster_room_deep"],
        surface_extra or [],
        [],
        [
            "minecraft:ore_dirt",
            "minecraft:ore_gravel",
            "minecraft:ore_granite_upper",
            "minecraft:ore_granite_lower",
            "minecraft:ore_diorite_upper",
            "minecraft:ore_diorite_lower",
            "minecraft:ore_andesite_upper",
            "minecraft:ore_andesite_lower",
            "minecraft:ore_tuff",
            "minecraft:ore_coal_upper",
            "minecraft:ore_coal_lower",
            "minecraft:ore_iron_upper",
            "minecraft:ore_iron_middle",
            "minecraft:ore_iron_small",
            "minecraft:ore_gold",
            "minecraft:ore_gold_lower",
            "minecraft:ore_redstone",
            "minecraft:ore_redstone_lower",
            "minecraft:ore_diamond",
            "minecraft:ore_diamond_medium",
            "minecraft:ore_diamond_large",
            "minecraft:ore_diamond_buried",
            "minecraft:ore_lapis",
            "minecraft:ore_lapis_buried",
            "minecraft:ore_copper",
            "minecraft:underwater_magma",
            "minecraft:disk_sand",
            "minecraft:disk_clay",
            "minecraft:disk_gravel",
        ],
        [],
        ["minecraft:spring_water", "minecraft:spring_lava"],
        ["minecraft:glow_lichen"] + (vegetal_extra or []),
        ["minecraft:freeze_top_layer"],
    ]


def base_carvers() -> dict:
    return {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]}


def _spawn_costs(monsters: list[dict]) -> dict:
    return {m["type"]: {"energy_budget": 0.14, "charge": 0.85} for m in monsters}


def generate_biomes() -> None:
    bdir = DATA / "worldgen" / "biome"

    # 1. Fallen Timberland — CRITICAL: patch_large_fern MUST precede taiga trees & flower_default
    #    to match vanilla old_growth_pine_taiga / taiga FeatureSorter topological ordering!
    fallen_monsters = [
        _spawner("destiny2mc:fallen_dreg", 12, 1, 2),
        _spawner("destiny2mc:fallen_wretch", 8, 1, 2),
        _spawner("destiny2mc:fallen_vandal_sniper", 7, 1, 1),
        _spawner("destiny2mc:fallen_shank", 8, 1, 2),
        _spawner("destiny2mc:fallen_captain_rifle", 4, 1, 1),
        _spawner("destiny2mc:fallen_captain_scorch", 3, 1, 1),
        _spawner("destiny2mc:devils_servitor", 2, 1, 1),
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
                "minecraft:patch_large_fern",
                "minecraft:trees_old_growth_pine_taiga",
                "minecraft:trees_taiga",
                "minecraft:flower_default",
                "minecraft:patch_grass_taiga_2",
                "minecraft:brown_mushroom_taiga",
                "minecraft:red_mushroom_taiga",
                "minecraft:patch_berry_common",
            ],
        ),
        "spawners": {
            "monster": fallen_monsters,
            "creature": [
                _spawner("minecraft:wolf", 6, 2, 4),
                _spawner("minecraft:fox", 6, 2, 3),
            ],
            "ambient": [_spawner("minecraft:bat", 8, 2, 5)],
            "axolotls": [],
            "underground_water_creature": [],
            "water_creature": [],
            "water_ambient": [],
            "misc": [],
        },
        "spawn_costs": _spawn_costs(fallen_monsters),
    })

    # 2. Hive Crags
    hive_monsters = [
        _spawner("destiny2mc:hive_thrall", 14, 1, 2),
        _spawner("destiny2mc:hive_acolyte", 11, 1, 2),
        _spawner("destiny2mc:hive_cursed_thrall", 5, 1, 1),
        _spawner("destiny2mc:hive_knight", 5, 1, 1),
        _spawner("destiny2mc:hive_wizard", 3, 1, 1),
        _spawner("destiny2mc:hive_ogre", 2, 1, 1),
        _spawner("destiny2mc:lucent_knight", 1, 1, 1),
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
            "monster": hive_monsters,
            "creature": [],
            "ambient": [_spawner("minecraft:bat", 8, 2, 5)],
            "axolotls": [],
            "underground_water_creature": [],
            "water_creature": [],
            "water_ambient": [],
            "misc": [],
        },
        "spawn_costs": _spawn_costs(hive_monsters),
    })

    # 3. Vex Radiolarian Expanse
    vex_monsters = [
        _spawner("destiny2mc:vex_goblin", 14, 1, 2),
        _spawner("destiny2mc:vex_hobgoblin", 8, 1, 1),
        _spawner("destiny2mc:vex_harpy", 9, 1, 2),
        _spawner("destiny2mc:vex_minotaur", 4, 1, 1),
        _spawner("destiny2mc:vex_hydra", 2, 1, 1),
        _spawner("destiny2mc:vex_wyvern", 2, 1, 1),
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
            vegetal_extra=["destiny2mc:vex_nessus_tree", "minecraft:patch_grass_savanna"],
        ),
        "spawners": {
            "monster": vex_monsters,
            "creature": [],
            "ambient": [],
            "axolotls": [],
            "underground_water_creature": [],
            "water_creature": [],
            "water_ambient": [],
            "misc": [],
        },
        "spawn_costs": _spawn_costs(vex_monsters),
    })

    # 4. Cabal Barrens
    cabal_monsters = [
        _spawner("destiny2mc:cabal_legionary", 13, 1, 2),
        _spawner("destiny2mc:cabal_phalanx", 8, 1, 1),
        _spawner("destiny2mc:cabal_psion", 8, 1, 2),
        _spawner("destiny2mc:cabal_warbeast", 7, 1, 2),
        _spawner("destiny2mc:cabal_centurion", 4, 1, 1),
        _spawner("destiny2mc:cabal_incendior", 3, 1, 1),
        _spawner("destiny2mc:cabal_colossus", 2, 1, 1),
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
            "monster": cabal_monsters,
            "creature": [],
            "ambient": [],
            "axolotls": [],
            "underground_water_creature": [],
            "water_creature": [],
            "water_ambient": [],
            "misc": [],
        },
        "spawn_costs": _spawn_costs(cabal_monsters),
    })


# ---------------------------------------------------------------------------
# 6. Structures, Template Pools, Structure Sets & Biome Tags
# ---------------------------------------------------------------------------
def _jigsaw_structure(
    biomes,
    start_pool: str,
    max_dist: int,
    spawns: list[dict] | None = None,
    start_y: int = 0,
    adaptation: str = "beard_thin",
) -> dict:
    overrides = {}
    if spawns:
        overrides["monster"] = {"bounding_box": "piece", "spawns": spawns}
    return {
        "type": "minecraft:jigsaw",
        "biomes": biomes,
        "step": "surface_structures",
        "terrain_adaptation": adaptation,
        "start_pool": start_pool,
        "size": 1,
        "start_height": {"absolute": start_y},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": max_dist,
        "use_expansion_hack": False,
        "spawn_overrides": overrides,
    }


def generate_structure_worldgen() -> None:
    sdir = DATA / "worldgen" / "structure"
    pdir = DATA / "worldgen" / "template_pool" / "factions"
    ssdir = DATA / "worldgen" / "structure_set"
    tdir = DATA / "tags" / "worldgen" / "biome"

    # Biome tags
    write_json(tdir / "has_fallen_base.json", {"replace": False, "values": ["destiny2mc:fallen_timberland"]})
    write_json(tdir / "has_hive_citadel.json", {"replace": False, "values": ["destiny2mc:hive_crags"]})
    write_json(tdir / "has_vex_structures.json", {"replace": False, "values": ["destiny2mc:vex_expanse"]})
    write_json(tdir / "has_cabal_base.json", {"replace": False, "values": ["destiny2mc:cabal_barrens"]})
    write_json(tdir / "has_scorn_structures.json", {
        "replace": False,
        "values": ["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:dark_forest"],
    })
    write_json(tdir / "has_dread_structures.json", {
        "replace": False,
        "values": ["minecraft:stony_peaks", "minecraft:windswept_gravelly_hills", "minecraft:dark_forest"],
    })
    write_json(MC_DATA / "tags" / "worldgen" / "biome" / "is_overworld.json", {
        "replace": False,
        "values": [
            "destiny2mc:fallen_timberland",
            "destiny2mc:hive_crags",
            "destiny2mc:vex_expanse",
            "destiny2mc:cabal_barrens",
        ],
    })

    # Template pools for all 14 faction bases & boss strongholds
    pool_names = (
        "fallen_outpost",
        "fallen_walker_yard",
        "fallen_ketch_bastion",
        "hive_citadel",
        "hive_darkblade_pit",
        "hive_scarlet_spire",
        "vex_gate_shrine",
        "vex_citadel_conflux",
        "vex_modular_arena",
        "vex_primordial_roost",
        "cabal_firebase",
        "cabal_land_tank",
        "cabal_arms_depot",
        "scorn_fanatic_lair",
    )
    for name in pool_names:
        write_json(pdir / f"{name}.json", {
            "name": f"destiny2mc:factions/{name}",
            "fallback": "minecraft:empty",
            "elements": [
                {
                    "weight": 1,
                    "element": {
                        "element_type": "minecraft:single_pool_element",
                        "location": f"destiny2mc:factions/{name}",
                        "processors": {"processors": []},
                        "projection": "rigid",
                    },
                }
            ],
        })

    fallen_guard = [
        _spawner("destiny2mc:fallen_dreg", 4, 1, 2),
        _spawner("destiny2mc:fallen_vandal_sniper", 2, 1, 1),
        _spawner("destiny2mc:fallen_captain_rifle", 1, 1, 1),
    ]
    hive_guard = [
        _spawner("destiny2mc:hive_thrall", 4, 1, 2),
        _spawner("destiny2mc:hive_acolyte", 3, 1, 2),
        _spawner("destiny2mc:hive_knight", 1, 1, 1),
    ]
    vex_guard = [
        _spawner("destiny2mc:vex_goblin", 4, 1, 2),
        _spawner("destiny2mc:vex_hobgoblin", 2, 1, 1),
        _spawner("destiny2mc:vex_harpy", 2, 1, 1),
    ]
    cabal_guard = [
        _spawner("destiny2mc:cabal_legionary", 4, 1, 2),
        _spawner("destiny2mc:cabal_phalanx", 2, 1, 1),
        _spawner("destiny2mc:cabal_psion", 2, 1, 1),
    ]
    scorn_guard = [
        _spawner("destiny2mc:scorn_stalker", 4, 1, 2),
        _spawner("destiny2mc:scorn_raider", 2, 1, 1),
    ]

    # Faction bases & Boss strongholds
    write_json(sdir / "fallen_outpost.json", _jigsaw_structure("#destiny2mc:has_fallen_base", "destiny2mc:factions/fallen_outpost", 40, fallen_guard))
    write_json(sdir / "fallen_walker_yard.json", _jigsaw_structure("#destiny2mc:has_fallen_base", "destiny2mc:factions/fallen_walker_yard", 44, fallen_guard))
    write_json(sdir / "fallen_ketch_bastion.json", _jigsaw_structure("#destiny2mc:has_fallen_base", "destiny2mc:factions/fallen_ketch_bastion", 42, fallen_guard))

    write_json(sdir / "hive_citadel.json", _jigsaw_structure("#destiny2mc:has_hive_citadel", "destiny2mc:factions/hive_citadel", 48, hive_guard, start_y=-26, adaptation="none"))
    write_json(sdir / "hive_darkblade_pit.json", _jigsaw_structure("#destiny2mc:has_hive_citadel", "destiny2mc:factions/hive_darkblade_pit", 42, hive_guard))
    write_json(sdir / "hive_scarlet_spire.json", _jigsaw_structure("#destiny2mc:has_hive_citadel", "destiny2mc:factions/hive_scarlet_spire", 40, hive_guard))

    write_json(sdir / "vex_gate_shrine.json", _jigsaw_structure("#destiny2mc:has_vex_structures", "destiny2mc:factions/vex_gate_shrine", 40, vex_guard))
    write_json(sdir / "vex_citadel_conflux.json", _jigsaw_structure("#destiny2mc:has_vex_structures", "destiny2mc:factions/vex_citadel_conflux", 44, vex_guard))
    write_json(sdir / "vex_modular_arena.json", _jigsaw_structure("#destiny2mc:has_vex_structures", "destiny2mc:factions/vex_modular_arena", 42, vex_guard))
    write_json(sdir / "vex_primordial_roost.json", _jigsaw_structure("#destiny2mc:has_vex_structures", "destiny2mc:factions/vex_primordial_roost", 40, vex_guard))

    write_json(sdir / "cabal_firebase.json", _jigsaw_structure("#destiny2mc:has_cabal_base", "destiny2mc:factions/cabal_firebase", 52, cabal_guard))
    write_json(sdir / "cabal_land_tank.json", _jigsaw_structure("#destiny2mc:has_cabal_base", "destiny2mc:factions/cabal_land_tank", 48, cabal_guard))
    write_json(sdir / "cabal_arms_depot.json", _jigsaw_structure("#destiny2mc:has_cabal_base", "destiny2mc:factions/cabal_arms_depot", 42, cabal_guard))

    write_json(sdir / "scorn_fanatic_lair.json", _jigsaw_structure("#destiny2mc:has_scorn_structures", "destiny2mc:factions/scorn_fanatic_lair", 40, scorn_guard))

    # Frontier ruins & Atlas dungeons aligned to faction territories
    write_json(sdir / "cosmodrome_remnant.json", _jigsaw_structure("#destiny2mc:has_fallen_base", "destiny2mc:frontier/cosmodrome_remnant", 32, [_spawner("destiny2mc:fallen_dreg", 2, 1, 2)]))
    write_json(sdir / "vex_conduit.json", _jigsaw_structure("#destiny2mc:has_vex_structures", "destiny2mc:frontier/vex_conduit", 32, [_spawner("destiny2mc:vex_goblin", 2, 1, 2)]))
    write_json(sdir / "warmind_relay.json", _jigsaw_structure("#destiny2mc:has_cabal_base", "destiny2mc:frontier/warmind_relay", 32, [_spawner("destiny2mc:cabal_legionary", 2, 1, 2)]))
    write_json(sdir / "exodus_bulkhead.json", _jigsaw_structure("#destiny2mc:has_scorn_structures", "destiny2mc:frontier/exodus_bulkhead", 32, [_spawner("destiny2mc:scorn_raider", 2, 1, 2)]))
    write_json(sdir / "creation_annex.json", _jigsaw_structure("#destiny2mc:has_dread_structures", "destiny2mc:frontier/creation_annex", 32, [_spawner("destiny2mc:dread_attendant", 2, 1, 2)]))

    write_json(sdir / "avarice_vault.json", _jigsaw_structure(["destiny2mc:fallen_timberland", "destiny2mc:hive_crags"], "destiny2mc:dungeons/avarice_vault", 40))
    write_json(sdir / "heresy_pit.json", _jigsaw_structure("#destiny2mc:has_hive_citadel", "destiny2mc:dungeons/heresy_pit", 40))
    write_json(sdir / "siren_spire.json", _jigsaw_structure("#destiny2mc:has_vex_structures", "destiny2mc:dungeons/siren_spire", 40))
    write_json(sdir / "petition_court.json", _jigsaw_structure(["minecraft:dark_forest", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga"], "destiny2mc:dungeons/petition_court", 40))

    # Structure Sets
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


# ---------------------------------------------------------------------------
# 7. Idempotent Metadata & Localization Updates (Preserves 7.0 + All Branches)
# ---------------------------------------------------------------------------
def update_mods_toml() -> None:
    toml_path = RES / "META-INF" / "neoforge.mods.toml"
    if not toml_path.exists():
        return
    text = toml_path.read_text(encoding="utf-8")
    if "ageless.world.mixins.json" not in text:
        text = text.rstrip() + '\n\n[[mixins]]\nconfig="ageless.world.mixins.json"\n'
        toml_path.write_text(text, encoding="utf-8")


def update_lang() -> None:
    lang_path = ASSETS / "lang" / "en_us.json"
    if not lang_path.exists():
        return
    lang = json.loads(lang_path.read_text(encoding="utf-8"))
    required = {
        "block.destiny2mc.radiolaria": "Radiolaria",
        "item.destiny2mc.radiolaria_bucket": "Radiolaria Bucket",
        "death.attack.radiolaria": "%1$s was dissolved by Vex Radiolaria",
        "biome.destiny2mc.fallen_timberland": "Fallen Timberland",
        "biome.destiny2mc.hive_crags": "Hive Crags",
        "biome.destiny2mc.vex_expanse": "Radiolarian Expanse",
        "biome.destiny2mc.cabal_barrens": "Cabal Barrens",
        "item.destiny2mc.fieldron_cell": "Corpus Fieldron Cell",
        "salvage.destiny2mc.corpus": "A pressurized Corpus containment cell glowing with supercooled plasma.",
    }
    changed = False
    if "block.destiny2mc.fake_radiolaria" in lang:
        del lang["block.destiny2mc.fake_radiolaria"]
        changed = True
    for k, v in required.items():
        if lang.get(k) != v:
            lang[k] = v
            changed = True
    if changed:
        lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def generate_nbt_structures() -> None:
    nbt_dir = DATA / "structure" / "factions"
    builders = {
        "fallen_outpost.nbt": build_fallen_outpost(),
        "fallen_walker_yard.nbt": build_fallen_walker_yard(),
        "fallen_ketch_bastion.nbt": build_fallen_ketch_bastion(),
        "hive_citadel.nbt": build_hive_citadel(),
        "hive_darkblade_pit.nbt": build_hive_darkblade_pit(),
        "hive_scarlet_spire.nbt": build_hive_scarlet_spire(),
        "vex_gate_shrine.nbt": build_vex_gate_shrine(),
        "vex_citadel_conflux.nbt": build_vex_citadel_conflux(),
        "vex_modular_arena.nbt": build_vex_modular_arena(),
        "vex_primordial_roost.nbt": build_vex_primordial_roost(),
        "cabal_firebase.nbt": build_cabal_firebase(),
        "cabal_land_tank.nbt": build_cabal_land_tank(),
        "cabal_arms_depot.nbt": build_cabal_arms_depot(),
        "scorn_fanatic_lair.nbt": build_scorn_fanatic_lair(),
    }
    for fname, sb in builders.items():
        p_cnt, b_cnt, e_cnt = sb.save(nbt_dir / fname)
        print(f"Wrote {fname}: size={sb.sx}x{sb.sy}x{sb.sz}, palette={p_cnt}, blocks={b_cnt}, entities={e_cnt}")


def main() -> None:
    force_tex = "--force-textures" in sys.argv
    ensure_fieldron_texture(overwrite=force_tex)
    generate_loot_tables()
    generate_biome_modifiers()
    generate_features()
    generate_biomes()
    generate_structure_worldgen()
    update_mods_toml()
    update_lang()
    generate_nbt_structures()
    import apply_80_worldgen_and_loot_normalization as _norm80
    _norm80.main()


if __name__ == "__main__":
    main()
