#!/usr/bin/env python3
"""
Applies the 12 new themed faction blocks across:
  1. All 14 Faction Base & Boss Stronghold .nbt structures (via faction_structures_nbt.py)
  2. All 10 Decorative Faction Micro-Structure .nbt files (via generate_faction_decor.py)
  3. All 9 Dungeon & Frontier .nbt structures (binary NBT palette upgrade with property stripping)
  4. All 19 Biome Configured & Placed Features (worldgen/configured_feature & placed_feature)
  5. Normalized 8.0 Chest Loot Tables across all 8 chest caches (zero raw weapon bypasses;
     canonical 1-material-per-race salvage, 3-tier ammo, Foundry parts, and Engram progression).
"""
from __future__ import annotations

import gzip
import json
from pathlib import Path
import struct
import sys

TOOLS_DIR = Path(__file__).resolve().parent
REPO = TOOLS_DIR.parent
DATA = REPO / "src/main/resources/data/destiny2mc"
ASSETS = REPO / "src/main/resources/assets/destiny2mc"

if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

import faction_structures_nbt as fsn
import generate_faction_decor as gfd


def write_json(path: Path, obj: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# ==============================================================================
# 1. FACTION PALETTE MAPPINGS (Strips vanilla directional props on cube_all blocks)
# ==============================================================================

FALLEN_MAP = {
    "minecraft:oxidized_cut_copper": "destiny2mc:fallen_ketch_plating",
    "minecraft:exposed_cut_copper": "destiny2mc:fallen_ketch_plating",
    "minecraft:copper_grate": "destiny2mc:fallen_splice_grate",
    "minecraft:sea_lantern": "destiny2mc:fallen_ether_conduit",
}

HIVE_MAP = {
    "minecraft:bone_block": "destiny2mc:hive_chitin_stone",
    "minecraft:polished_blackstone_bricks": "destiny2mc:hive_runed_basalt",
    "minecraft:verdant_froglight": "destiny2mc:hive_soulfire_brazier",
}

VEX_MAP = {
    "minecraft:smooth_stone": "destiny2mc:vex_machined_stone",
    "minecraft:cut_copper": "destiny2mc:vex_brass_casing",
    "minecraft:gold_block": "destiny2mc:vex_brass_casing",
    "minecraft:sea_lantern": "destiny2mc:vex_optic_core",
}

CABAL_MAP = {
    "minecraft:gray_concrete": "destiny2mc:cabal_imperial_plating",
    "minecraft:black_concrete": "destiny2mc:cabal_bastion_trim",
    "minecraft:shroomlight": "destiny2mc:cabal_thermal_vent",
}


def apply_grid_theme(sb: fsn.StructureBuilder, mapping: dict[str, str]) -> fsn.StructureBuilder:
    for pos, (bname, props) in list(sb.grid.items()):
        if bname in mapping:
            sb.grid[pos] = (mapping[bname], ())
    return sb


def apply_decor_theme(vg: gfd.VoxelGrid, mapping: dict[str, str]) -> gfd.VoxelGrid:
    for pos, (bname, props) in list(vg.blocks.items()):
        if bname in mapping:
            vg.blocks[pos] = (mapping[bname], ())
    return vg


# ==============================================================================
# 2. MINECRAFT GZIP NBT PARSER & WRITER (For existing Dungeon & Frontier NBTs)
# ==============================================================================

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


class NbtNode:
    def __init__(self, tag_type: int, value):
        self.tag_type = tag_type
        self.value = value


def _read_nbt(buf: bytes, pos: int = 0):
    t = buf[pos]
    pos += 1
    if t == TAG_END:
        return TAG_END, "", None, pos
    nlen = struct.unpack_from(">H", buf, pos)[0]
    pos += 2
    name = buf[pos : pos + nlen].decode("utf-8")
    pos += nlen
    val, pos = _read_payload(buf, pos, t)
    return t, name, val, pos


def _read_payload(buf: bytes, pos: int, t: int):
    if t == TAG_BYTE:
        return struct.unpack_from(">b", buf, pos)[0], pos + 1
    if t == TAG_SHORT:
        return struct.unpack_from(">h", buf, pos)[0], pos + 2
    if t == TAG_INT:
        return struct.unpack_from(">i", buf, pos)[0], pos + 4
    if t == TAG_LONG:
        return struct.unpack_from(">q", buf, pos)[0], pos + 8
    if t == TAG_FLOAT:
        return struct.unpack_from(">f", buf, pos)[0], pos + 4
    if t == TAG_DOUBLE:
        return struct.unpack_from(">d", buf, pos)[0], pos + 8
    if t == TAG_BYTE_ARRAY:
        ln = struct.unpack_from(">i", buf, pos)[0]
        pos += 4
        return bytes(buf[pos : pos + ln]), pos + ln
    if t == TAG_STRING:
        ln = struct.unpack_from(">H", buf, pos)[0]
        pos += 2
        return buf[pos : pos + ln].decode("utf-8"), pos + ln
    if t == TAG_LIST:
        et = buf[pos]
        pos += 1
        ln = struct.unpack_from(">i", buf, pos)[0]
        pos += 4
        items = []
        for _ in range(ln):
            v, pos = _read_payload(buf, pos, et)
            items.append(v)
        return (et, items), pos
    if t == TAG_COMPOUND:
        entries: list[tuple[str, NbtNode]] = []
        while True:
            ct, cname, cval, pos = _read_nbt(buf, pos)
            if ct == TAG_END:
                break
            entries.append((cname, NbtNode(ct, cval)))
        return entries, pos
    if t == TAG_INT_ARRAY:
        ln = struct.unpack_from(">i", buf, pos)[0]
        pos += 4
        vals = [struct.unpack_from(">i", buf, pos + 4 * i)[0] for i in range(ln)]
        return vals, pos + 4 * ln
    if t == TAG_LONG_ARRAY:
        ln = struct.unpack_from(">i", buf, pos)[0]
        pos += 4
        vals = [struct.unpack_from(">q", buf, pos + 8 * i)[0] for i in range(ln)]
        return vals, pos + 8 * ln
    raise ValueError(f"Unsupported NBT tag {t}")


def _write_payload(out: bytearray, t: int, val) -> None:
    if t == TAG_BYTE:
        out.extend(struct.pack(">b", val))
    elif t == TAG_SHORT:
        out.extend(struct.pack(">h", val))
    elif t == TAG_INT:
        out.extend(struct.pack(">i", val))
    elif t == TAG_LONG:
        out.extend(struct.pack(">q", val))
    elif t == TAG_FLOAT:
        out.extend(struct.pack(">f", val))
    elif t == TAG_DOUBLE:
        out.extend(struct.pack(">d", val))
    elif t == TAG_BYTE_ARRAY:
        out.extend(struct.pack(">i", len(val)))
        out.extend(val)
    elif t == TAG_STRING:
        b = val.encode("utf-8")
        out.extend(struct.pack(">H", len(b)))
        out.extend(b)
    elif t == TAG_LIST:
        et, items = val
        out.append(et & 0xFF)
        out.extend(struct.pack(">i", len(items)))
        for item in items:
            _write_payload(out, et, item)
    elif t == TAG_COMPOUND:
        for cname, node in val:
            out.append(node.tag_type & 0xFF)
            nb = cname.encode("utf-8")
            out.extend(struct.pack(">H", len(nb)))
            out.extend(nb)
            _write_payload(out, node.tag_type, node.value)
        out.append(TAG_END)
    elif t == TAG_INT_ARRAY:
        out.extend(struct.pack(">i", len(val)))
        for v in val:
            out.extend(struct.pack(">i", v))
    elif t == TAG_LONG_ARRAY:
        out.extend(struct.pack(">i", len(val)))
        for v in val:
            out.extend(struct.pack(">q", v))


def upgrade_existing_nbt_palette(nbt_path: Path, mapping: dict[str, str]) -> int:
    raw = gzip.decompress(nbt_path.read_bytes())
    rt, rname, rval, _ = _read_nbt(raw, 0)
    replaced = 0
    for key, node in rval:
        if key == "palette" and node.tag_type == TAG_LIST:
            et, pal_items = node.value
            if et == TAG_COMPOUND:
                for p_entries in pal_items:
                    name_idx = next((i for i, (k, _) in enumerate(p_entries) if k == "Name"), None)
                    if name_idx is None:
                        continue
                    cur_name = p_entries[name_idx][1].value
                    if cur_name in mapping:
                        p_entries[name_idx] = ("Name", NbtNode(TAG_STRING, mapping[cur_name]))
                        # Strip vanilla directional Properties so cube_all blocks deserialize cleanly!
                        p_entries[:] = [(k, v) for (k, v) in p_entries if k != "Properties"]
                        replaced += 1
    if replaced > 0:
        out = bytearray()
        out.append(rt & 0xFF)
        nb = rname.encode("utf-8")
        out.extend(struct.pack(">H", len(nb)))
        out.extend(nb)
        _write_payload(out, rt, rval)
        with gzip.open(nbt_path, "wb", compresslevel=6) as f:
            f.write(out)
    return replaced


# ==============================================================================
# 3. REBUILD ALL 14 FACTION STRUCTURES + 10 DECOR + 9 DUNGEON/FRONTIER NBTS
# ==============================================================================

def rebuild_all_structures() -> None:
    factions_dir = DATA / "structure/factions"
    themed_builders = [
        ("fallen_outpost.nbt", fsn.build_fallen_outpost(), FALLEN_MAP),
        ("fallen_walker_yard.nbt", fsn.build_fallen_walker_yard(), FALLEN_MAP),
        ("fallen_ketch_bastion.nbt", fsn.build_fallen_ketch_bastion(), FALLEN_MAP),
        ("scorn_fanatic_lair.nbt", fsn.build_scorn_fanatic_lair(), FALLEN_MAP),
        ("hive_citadel.nbt", fsn.build_hive_citadel(), HIVE_MAP),
        ("hive_darkblade_pit.nbt", fsn.build_hive_darkblade_pit(), HIVE_MAP),
        ("hive_scarlet_spire.nbt", fsn.build_hive_scarlet_spire(), HIVE_MAP),
        ("vex_gate_shrine.nbt", fsn.build_vex_gate_shrine(), VEX_MAP),
        ("vex_citadel_conflux.nbt", fsn.build_vex_citadel_conflux(), VEX_MAP),
        ("vex_modular_arena.nbt", fsn.build_vex_modular_arena(), VEX_MAP),
        ("vex_primordial_roost.nbt", fsn.build_vex_primordial_roost(), VEX_MAP),
        ("cabal_firebase.nbt", fsn.build_cabal_firebase(), CABAL_MAP),
        ("cabal_land_tank.nbt", fsn.build_cabal_land_tank(), CABAL_MAP),
        ("cabal_arms_depot.nbt", fsn.build_cabal_arms_depot(), CABAL_MAP),
    ]
    for fname, sb, fmap in themed_builders:
        apply_grid_theme(sb, fmap)
        p_cnt, b_cnt, e_cnt = sb.save(factions_dir / fname)
        print(f"[Stronghold/Base] {fname}: palette={p_cnt}, blocks={b_cnt}, entities={e_cnt}")

    decor_dir = DATA / "structure/factions/decor"
    decor_themes = {
        "fallen_ether_cache": FALLEN_MAP,
        "fallen_pike_wreck": FALLEN_MAP,
        "hive_ritual_altar": HIVE_MAP,
        "hive_rib_arch": HIVE_MAP,
        "vex_conflux_node": VEX_MAP,
        "vex_radiolaria_fountain": VEX_MAP,
        "vex_mini_obelisk": VEX_MAP,
        "cabal_drop_pod": CABAL_MAP,
        "cabal_barricade": CABAL_MAP,
        "cabal_comm_beacon": CABAL_MAP,
    }
    for sid, fn, *_ in gfd.DECOR_SPECS:
        vg = fn()
        apply_decor_theme(vg, decor_themes[sid])
        b_cnt, p_cnt = vg.write_nbt(decor_dir / f"{sid}.nbt")
        print(f"[Decor] {sid}.nbt: palette={p_cnt}, blocks={b_cnt}")

    extra_nbt_themes = [
        (DATA / "structure/dungeons/avarice_vault.nbt", FALLEN_MAP),
        (DATA / "structure/dungeons/heresy_pit.nbt", HIVE_MAP),
        (DATA / "structure/dungeons/petition_court.nbt", HIVE_MAP),
        (DATA / "structure/dungeons/siren_spire.nbt", VEX_MAP),
        (DATA / "structure/frontier/cosmodrome_remnant.nbt", FALLEN_MAP),
        (DATA / "structure/frontier/exodus_bulkhead.nbt", FALLEN_MAP),
        (DATA / "structure/frontier/vex_conduit.nbt", VEX_MAP),
        (DATA / "structure/frontier/creation_annex.nbt", VEX_MAP),
        (DATA / "structure/frontier/warmind_relay.nbt", CABAL_MAP),
    ]
    for nbt_p, fmap in extra_nbt_themes:
        if nbt_p.exists():
            rep = upgrade_existing_nbt_palette(nbt_p, fmap)
            print(f"[Dungeon/Frontier] {nbt_p.name}: upgraded {rep} palette entries")


# ==============================================================================
# 4. UPGRADE ALL BIOME CONFIGURED & PLACED FEATURES WITH THEMED FACTION BLOCKS
# ==============================================================================

def upgrade_worldgen_features() -> None:
    cf = DATA / "worldgen/configured_feature"
    pf = DATA / "worldgen/placed_feature"

    # Helper to append custom surface blocks into block predicates / disk targets
    def extend_block_list(json_path: Path, extra_blocks: list[str]) -> None:
        doc = json.loads(json_path.read_text(encoding="utf-8"))
        text_changed = False

        def walk(node):
            nonlocal text_changed
            if isinstance(node, dict):
                if "blocks" in node and isinstance(node["blocks"], list):
                    for eb in extra_blocks:
                        if eb not in node["blocks"]:
                            node["blocks"].append(eb)
                            text_changed = True
                for v in node.values():
                    walk(v)
            elif isinstance(node, list):
                for item in node:
                    walk(item)

        walk(doc)
        if text_changed:
            write_json(json_path, doc)

    # Vex features
    write_json(cf / "radiolaria_pool.json", {
        "type": "minecraft:lake",
        "config": {
            "fluid": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:radiolaria", "Properties": {"level": "0"}}},
            "barrier": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:vex_machined_stone"}},
        },
    })
    extend_block_list(cf / "radiolaria_basin.json", ["destiny2mc:vex_machined_stone", "destiny2mc:vex_brass_casing"])
    extend_block_list(pf / "vex_nessus_tree.json", ["destiny2mc:vex_machined_stone", "destiny2mc:vex_brass_casing"])

    write_json(cf / "vex_monolith.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 8},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:vex_machined_stone"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:vex_brass_casing"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:vex_optic_core"}}},
            ],
        },
    })

    write_json(cf / "vex_brass_pylon.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:vex_brass_casing"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:vex_optic_core"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:end_rod", "Properties": {"facing": "up"}}}},
            ],
        },
    })

    write_json(cf / "vex_data_cube.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "destiny2mc:vex_machined_stone"}},
    })

    # Hive features
    write_json(cf / "hive_chitin_spike.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 5},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:hive_runed_basalt"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:hive_chitin_stone"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:hive_soulfire_brazier"}}},
            ],
        },
    })

    write_json(cf / "hive_bone_cluster.json", {
        "type": "minecraft:forest_rock",
        "config": {"state": {"Name": "destiny2mc:hive_chitin_stone"}},
    })

    write_json(cf / "hive_soulfire_pit.json", {
        "type": "minecraft:disk",
        "config": {
            "state_provider": {
                "fallback": {
                    "type": "minecraft:weighted_state_provider",
                    "entries": [
                        {"weight": 5, "data": {"Name": "minecraft:soul_soil"}},
                        {"weight": 4, "data": {"Name": "destiny2mc:hive_runed_basalt"}},
                        {"weight": 1, "data": {"Name": "destiny2mc:hive_soulfire_brazier"}},
                    ],
                },
                "rules": [],
            },
            "target": {
                "type": "minecraft:matching_blocks",
                "blocks": [
                    "destiny2mc:hive_chitin_stone",
                    "destiny2mc:hive_runed_basalt",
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

    write_json(cf / "hive_calcified_spire.json", {
        "type": "minecraft:tree",
        "config": {
            "ignore_vines": True,
            "force_dirt": False,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
            "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:hive_runed_basalt"}},
            "trunk_provider": {
                "type": "minecraft:weighted_state_provider",
                "entries": [
                    {"weight": 5, "data": {"Name": "destiny2mc:hive_runed_basalt"}},
                    {"weight": 4, "data": {"Name": "destiny2mc:hive_chitin_stone"}},
                    {"weight": 2, "data": {"Name": "minecraft:red_nether_bricks"}},
                    {"weight": 1, "data": {"Name": "destiny2mc:hive_soulfire_brazier"}},
                ],
            },
            "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:air"}},
            "trunk_placer": {"type": "minecraft:forking_trunk_placer", "base_height": 5, "height_rand_a": 4, "height_rand_b": 2},
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": 0, "offset": 0, "height": 0},
            "decorators": [],
        },
    })
    extend_block_list(pf / "hive_calcified_spire.json", ["destiny2mc:hive_chitin_stone", "destiny2mc:hive_runed_basalt"])

    # Fallen features
    write_json(cf / "fallen_scrap_pillar.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:fallen_ketch_plating"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:fallen_splice_grate"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}}},
            ],
        },
    })

    write_json(cf / "fallen_ether_vent.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:fallen_ketch_plating"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:fallen_ether_conduit"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:fallen_splice_grate"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:lightning_rod", "Properties": {"facing": "up", "waterlogged": "false"}}}},
            ],
        },
    })

    write_json(cf / "fallen_dusk_banner_post.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:fallen_ketch_plating"}}},
                {"height": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:iron_bars"}}},
                {"height": 2,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:purple_wool"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:soul_lantern", "Properties": {"hanging": "false", "waterlogged": "false"}}}},
            ],
        },
    })

    # Cabal features
    write_json(cf / "cabal_iron_debris.json", {
        "type": "minecraft:block_column",
        "config": {
            "direction": "up",
            "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            "prioritize_tip": True,
            "layers": [
                {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:cabal_imperial_plating"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:cabal_bastion_trim"}}},
                {"height": 1,
                 "provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "destiny2mc:cabal_thermal_vent"}}},
            ],
        },
    })

    write_json(cf / "cabal_slag_crater.json", {
        "type": "minecraft:disk",
        "config": {
            "state_provider": {
                "fallback": {
                    "type": "minecraft:weighted_state_provider",
                    "entries": [
                        {"weight": 5, "data": {"Name": "minecraft:blackstone"}},
                        {"weight": 3, "data": {"Name": "destiny2mc:cabal_imperial_plating"}},
                        {"weight": 1, "data": {"Name": "destiny2mc:cabal_thermal_vent"}},
                    ],
                },
                "rules": [],
            },
            "target": {
                "type": "minecraft:matching_blocks",
                "blocks": [
                    "destiny2mc:cabal_imperial_plating",
                    "destiny2mc:cabal_bastion_trim",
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
    extend_block_list(pf / "cabal_dead_tree.json", ["destiny2mc:cabal_imperial_plating", "destiny2mc:cabal_bastion_trim"])
    extend_block_list(pf / "cabal_charred_tree.json", ["destiny2mc:cabal_imperial_plating", "destiny2mc:cabal_bastion_trim"])
    print("[Worldgen] Upgraded all 4 faction biome feature sets to themed faction blocks.")


# ==============================================================================
# 5. NORMALIZE ALL 8 CHEST LOOT TABLES (Canonical Salvage + Ammo + Engram Loop)
# ==============================================================================

def _item(name: str, weight: int, count: tuple[int, int] | None = None) -> dict:
    e: dict = {"type": "minecraft:item", "name": name, "weight": weight}
    if count is not None:
        e["functions"] = [{
            "function": "minecraft:set_count",
            "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]},
        }]
    return e


def normalize_chest_loot_tables() -> None:
    ldir = DATA / "loot_table/chests"

    def make_faction_outpost_cache(salvage: str, vanilla_a: str, vanilla_b: str, mod_pack: str, sigils: list[str], extra_entries: list[dict] | None = None) -> dict:
        pool1 = [
            _item(salvage, 8, (2, 5)),
            _item("destiny2mc:primary_ammo", 6, (6, 14)),
            _item("destiny2mc:special_ammo", 5, (3, 7)),
            _item("destiny2mc:heavy_ammo", 2, (1, 2)),
            _item("destiny2mc:mote_of_light", 4, (1, 3)),
            _item("destiny2mc:maintenance_kit", 3, (1, 2)),
            _item(vanilla_a, 4, (3, 8)),
            _item(vanilla_b, 3, (2, 5)),
            _item("minecraft:diamond", 1, (1, 2)),
            _item("destiny2mc:uncommon_engram", 4, (1, 1)),
            _item("destiny2mc:rare_engram", 3, (1, 1)),
        ]
        if extra_entries:
            pool1.extend(extra_entries)

        pool2 = [
            {"type": "minecraft:empty", "weight": 8},
            _item(mod_pack, 2),
            _item("destiny2mc:foundry_calibration_data", 2, (1, 1)),
            _item("destiny2mc:legendary_engram", 2, (1, 1)),
            _item("destiny2mc:conquest_token", 1, (1, 1)),
        ] + [_item(sig, 1) for sig in sigils]

        return {
            "type": "minecraft:chest",
            "pools": [
                {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6}, "entries": pool1},
                {"rolls": 1, "entries": pool2},
            ],
        }

    write_json(ldir / "fallen_cache.json", make_faction_outpost_cache(
        "destiny2mc:ether_induction_coil", "minecraft:copper_ingot", "minecraft:iron_ingot",
        "destiny2mc:primary_mod_pack", ["destiny2mc:summon_sepiks_prime", "destiny2mc:summon_taniks"],
        extra_entries=[_item("destiny2mc:siva_particulate", 3, (1, 3))],
    ))

    write_json(ldir / "hive_cache.json", make_faction_outpost_cache(
        "destiny2mc:runed_marrow", "minecraft:bone", "minecraft:amethyst_shard",
        "destiny2mc:melee_mod_pack", ["destiny2mc:summon_alak_hul", "destiny2mc:summon_hashladun"],
        extra_entries=[_item("destiny2mc:faction_bio_gel", 3, (1, 2))],
    ))

    write_json(ldir / "vex_cache.json", make_faction_outpost_cache(
        "destiny2mc:conduit_lens", "minecraft:quartz", "minecraft:gold_ingot",
        "destiny2mc:secondary_mod_pack", ["destiny2mc:summon_protheon_boss", "destiny2mc:summon_templar"],
        extra_entries=[_item("destiny2mc:radiolaria_bucket", 1)],
    ))

    write_json(ldir / "cabal_cache.json", make_faction_outpost_cache(
        "destiny2mc:breech_seal", "minecraft:iron_ingot", "minecraft:gold_ingot",
        "destiny2mc:mod_pack", ["destiny2mc:summon_valus_ta_aurc", "destiny2mc:summon_bracus_zahn"],
        extra_entries=[_item("destiny2mc:munition_core", 3, (1, 2))],
    ))

    write_json(ldir / "scorn_cache.json", make_faction_outpost_cache(
        "destiny2mc:dark_ether_bellows", "minecraft:copper_ingot", "minecraft:amethyst_shard",
        "destiny2mc:mod_pack", ["destiny2mc:summon_fikrul"],
        extra_entries=[_item("destiny2mc:faction_bio_gel", 2, (1, 2))],
    ))

    write_json(ldir / "frontier_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item("destiny2mc:ether_induction_coil", 3, (1, 3)),
                    _item("destiny2mc:breech_seal", 3, (1, 3)),
                    _item("destiny2mc:inversion_knot", 2, (1, 2)),
                    _item("destiny2mc:dark_ether_bellows", 2, (1, 2)),
                    _item("destiny2mc:resonant_tine", 2, (1, 2)),
                    _item("destiny2mc:fieldron_cell", 2, (1, 2)),
                    _item("destiny2mc:primary_ammo", 5, (6, 14)),
                    _item("destiny2mc:special_ammo", 4, (3, 6)),
                    _item("destiny2mc:heavy_ammo", 2, (1, 2)),
                    _item("destiny2mc:mote_of_light", 4, (1, 3)),
                    _item("destiny2mc:maintenance_kit", 3, (1, 2)),
                    _item("destiny2mc:uncommon_engram", 4, (1, 1)),
                    _item("destiny2mc:rare_engram", 3, (1, 1)),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 6},
                    _item("destiny2mc:foundry_calibration_data", 2, (1, 1)),
                    _item("destiny2mc:legendary_engram", 2, (1, 1)),
                    _item("destiny2mc:conquest_token", 2, (1, 2)),
                ],
            },
        ],
    })

    write_json(ldir / "dungeon_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
                "entries": [
                    _item("destiny2mc:ether_induction_coil", 2, (2, 4)),
                    _item("destiny2mc:runed_marrow", 2, (2, 4)),
                    _item("destiny2mc:conduit_lens", 2, (2, 4)),
                    _item("destiny2mc:inversion_knot", 3, (2, 4)),
                    _item("destiny2mc:resonant_tine", 2, (2, 4)),
                    _item("destiny2mc:primary_ammo", 5, (8, 16)),
                    _item("destiny2mc:special_ammo", 5, (4, 8)),
                    _item("destiny2mc:heavy_ammo", 3, (2, 4)),
                    _item("destiny2mc:mote_of_light", 4, (2, 5)),
                    _item("destiny2mc:foundry_calibration_data", 3, (1, 2)),
                    _item("destiny2mc:siva_particulate", 3, (2, 5)),
                    _item("destiny2mc:rare_engram", 3, (1, 2)),
                    _item("destiny2mc:legendary_engram", 3, (1, 1)),
                ],
            },
            {
                "rolls": 1,
                "entries": [
                    {"type": "minecraft:empty", "weight": 4},
                    _item("destiny2mc:polarization_core", 3, (1, 1)),
                    _item("destiny2mc:conquest_token", 3, (1, 3)),
                    _item("destiny2mc:mod_pack", 2),
                    _item("destiny2mc:exotic_engram", 1),
                ],
            },
        ],
    })

    write_json(ldir / "boss_stronghold_cache.json", {
        "type": "minecraft:chest",
        "pools": [
            {
                "rolls": {"type": "minecraft:uniform", "min": 5, "max": 7},
                "entries": [
                    _item("destiny2mc:primary_ammo", 4, (10, 20)),
                    _item("destiny2mc:special_ammo", 5, (6, 12)),
                    _item("destiny2mc:heavy_ammo", 4, (2, 5)),
                    _item("destiny2mc:conquest_token", 4, (1, 3)),
                    _item("destiny2mc:mote_of_light", 4, (3, 6)),
                    _item("destiny2mc:ether_induction_coil", 3, (2, 5)),
                    _item("destiny2mc:runed_marrow", 3, (2, 5)),
                    _item("destiny2mc:conduit_lens", 3, (2, 5)),
                    _item("destiny2mc:breech_seal", 3, (2, 5)),
                    _item("destiny2mc:dark_ether_bellows", 2, (1, 3)),
                    _item("destiny2mc:inversion_knot", 2, (1, 3)),
                    _item("destiny2mc:resonant_tine", 2, (1, 3)),
                    _item("destiny2mc:fieldron_cell", 2, (1, 3)),
                    _item("destiny2mc:foundry_calibration_data", 4, (1, 2)),
                    _item("destiny2mc:polarization_core", 2, (1, 2)),
                    _item("destiny2mc:siva_particulate", 4, (4, 8)),
                    _item("destiny2mc:dormant_siva_cluster", 2, (1, 1)),
                    _item("destiny2mc:legendary_engram", 5, (1, 2)),
                    _item("minecraft:diamond", 3, (2, 4)),
                    _item("minecraft:golden_apple", 2, (1, 2)),
                ],
            },
            {
                "rolls": {"type": "minecraft:uniform", "min": 1, "max": 2},
                "entries": [
                    _item("destiny2mc:mod_pack", 3),
                    _item("destiny2mc:primary_mod_pack", 3),
                    _item("destiny2mc:secondary_mod_pack", 3),
                    _item("destiny2mc:melee_mod_pack", 3),
                    _item("destiny2mc:legendary_engram", 3),
                    _item("destiny2mc:exotic_engram", 2),
                ],
            },
        ],
    })
    print("[Loot] Normalized all 8 faction, frontier, dungeon, and stronghold chest loot tables.")


def main() -> None:
    rebuild_all_structures()
    upgrade_worldgen_features()
    normalize_chest_loot_tables()


if __name__ == "__main__":
    main()
