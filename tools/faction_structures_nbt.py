"""NBT StructureTemplate builders for Ageless Arsenals faction bases & boss strongholds."""
import gzip
import json
import math
import struct
from pathlib import Path

DATA_VERSION = 3955  # Minecraft 1.21.1


def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# ---------------------------------------------------------------------------
# Full NBT Binary Writer (Big-Endian Java Edition StructureTemplate)
# Supports block-entity NBT (LootTable chests/barrels) and persistent entities!
# ---------------------------------------------------------------------------
TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10


class NbtWriter:
    def __init__(self):
        self.buf = bytearray()

    def u8(self, v: int):
        self.buf.append(v & 0xFF)

    def i8(self, v: int):
        self.buf.extend(struct.pack(">b", v))

    def u16(self, v: int):
        self.buf.extend(struct.pack(">H", v))

    def i32(self, v: int):
        self.buf.extend(struct.pack(">i", v))

    def f64(self, v: float):
        self.buf.extend(struct.pack(">d", v))

    def string(self, s: str):
        b = s.encode("utf-8")
        self.u16(len(b))
        self.buf.extend(b)

    def tag_header(self, tag_type: int, name: str):
        self.u8(tag_type)
        self.string(name)

    def write_byte(self, name: str, val: int):
        self.tag_header(TAG_BYTE, name)
        self.i8(val)

    def write_int(self, name: str, val: int):
        self.tag_header(TAG_INT, name)
        self.i32(val)

    def write_string(self, name: str, val: str):
        self.tag_header(TAG_STRING, name)
        self.string(val)

    def write_int_list(self, name: str, vals):
        self.tag_header(TAG_LIST, name)
        self.u8(TAG_INT)
        self.i32(len(vals))
        for v in vals:
            self.i32(v)

    def write_double_list(self, name: str, vals):
        self.tag_header(TAG_LIST, name)
        self.u8(TAG_DOUBLE)
        self.i32(len(vals))
        for v in vals:
            self.f64(v)

    def write_compound_dict(self, d: dict):
        for k, v in d.items():
            if isinstance(v, bool):
                self.write_byte(k, 1 if v else 0)
            elif isinstance(v, int):
                self.write_int(k, v)
            elif isinstance(v, str):
                self.write_string(k, v)
            elif isinstance(v, dict):
                self.tag_header(TAG_COMPOUND, k)
                self.write_compound_dict(v)
                self.u8(TAG_END)
            else:
                raise TypeError(f"Unsupported NBT dict value for {k}: {type(v)}")

    def write_compound_list(self, name: str, items, writer_fn):
        self.tag_header(TAG_LIST, name)
        self.u8(TAG_COMPOUND if items else TAG_END)
        self.i32(len(items))
        for item in items:
            writer_fn(self, item)
            self.u8(TAG_END)


class StructureBuilder:
    """Voxel builder that emits valid Minecraft 1.21.1 gzipped .nbt StructureTemplate files."""

    def __init__(self, sx: int, sy: int, sz: int):
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.grid = {}       # (x, y, z) -> (block_name, tuple_of_sorted_props)
        self.block_nbt = {}  # (x, y, z) -> dict
        self.entities = []   # list of (pos_xyz_float, block_pos_xyz_int, entity_nbt_dict)

    def set(self, x: int, y: int, z: int, block: str, props=None, nbt: dict = None):
        if 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz:
            if props:
                key = (block, tuple(sorted((str(k), str(v)) for k, v in props.items())))
            else:
                key = (block, ())
            self.grid[(x, y, z)] = key
            if nbt is not None:
                self.block_nbt[(x, y, z)] = nbt
            else:
                self.block_nbt.pop((x, y, z), None)

    def loot_chest(self, x: int, y: int, z: int, loot_table: str, facing: str = "north"):
        self.set(
            x, y, z,
            "minecraft:chest",
            {"facing": facing},
            nbt={"id": "minecraft:chest", "LootTable": loot_table}
        )

    def loot_barrel(self, x: int, y: int, z: int, loot_table: str, facing: str = "up"):
        self.set(
            x, y, z,
            "minecraft:barrel",
            {"facing": facing},
            nbt={"id": "minecraft:barrel", "LootTable": loot_table}
        )

    def add_boss(self, x: int, y: int, z: int, entity_id: str):
        self.entities.append((
            [x + 0.5, y + 0.05, z + 0.5],
            [x, y, z],
            {
                "id": entity_id,
                "PersistenceRequired": True,
                "NeoForgeData": {
                    "frontier_encounter": True,
                    "AgelessBossStronghold": True,
                },
            },
        ))

    def clear(self, x: int, y: int, z: int):
        self.set(x, y, z, "minecraft:air")

    def fill(self, x0, y0, z0, x1, y1, z1, block: str, props=None):
        xa, xb = min(x0, x1), max(x0, x1)
        ya, yb = min(y0, y1), max(y0, y1)
        za, zb = min(z0, z1), max(z0, z1)
        for x in range(xa, xb + 1):
            for y in range(ya, yb + 1):
                for z in range(za, zb + 1):
                    self.set(x, y, z, block, props)

    def hollow_box(self, x0, y0, z0, x1, y1, z1, wall: str, floor: str = None, roof: str = None, interior: str = "minecraft:air"):
        xa, xb = min(x0, x1), max(x0, x1)
        ya, yb = min(y0, y1), max(y0, y1)
        za, zb = min(z0, z1), max(z0, z1)
        for x in range(xa, xb + 1):
            for y in range(ya, yb + 1):
                for z in range(za, zb + 1):
                    if y == ya and floor is not None:
                        self.set(x, y, z, floor)
                    elif y == yb and roof is not None:
                        self.set(x, y, z, roof)
                    elif x in (xa, xb) or z in (za, zb) or y in (ya, yb):
                        self.set(x, y, z, wall)
                    elif interior is not None:
                        self.set(x, y, z, interior)

    def save(self, path: Path):
        palette_index = {}
        palette = []
        blocks = []

        for (x, y, z), state in sorted(self.grid.items()):
            idx = palette_index.get(state)
            if idx is None:
                idx = len(palette)
                palette_index[state] = idx
                palette.append(state)
            blocks.append((x, y, z, idx, self.block_nbt.get((x, y, z))))

        w = NbtWriter()
        w.tag_header(TAG_COMPOUND, "")
        w.write_int("DataVersion", DATA_VERSION)
        w.write_int_list("size", [self.sx, self.sy, self.sz])

        def write_palette_entry(nw: NbtWriter, entry):
            name, props = entry
            nw.write_string("Name", name)
            if props:
                nw.tag_header(TAG_COMPOUND, "Properties")
                for k, v in props:
                    nw.write_string(k, v)
                nw.u8(TAG_END)

        w.write_compound_list("palette", palette, write_palette_entry)

        def write_block_entry(nw: NbtWriter, b):
            x, y, z, state_idx, nbt_data = b
            nw.write_int_list("pos", [x, y, z])
            nw.write_int("state", state_idx)
            if nbt_data:
                nw.tag_header(TAG_COMPOUND, "nbt")
                nw.write_compound_dict(nbt_data)
                nw.u8(TAG_END)

        w.write_compound_list("blocks", blocks, write_block_entry)

        def write_entity_entry(nw: NbtWriter, ent):
            fpos, bpos, enbt = ent
            nw.write_double_list("pos", fpos)
            nw.write_int_list("blockPos", bpos)
            nw.tag_header(TAG_COMPOUND, "nbt")
            nw.write_compound_dict(enbt)
            nw.u8(TAG_END)

        w.write_compound_list("entities", self.entities, write_entity_entry)
        w.u8(TAG_END)

        path.parent.mkdir(parents=True, exist_ok=True)
        with gzip.open(path, "wb", compresslevel=6) as f:
            f.write(w.buf)
        return len(palette), len(blocks), len(self.entities)


RADIOLARIA_PROPS = {"level": "0"}


# ---------------------------------------------------------------------------
# 1. Faction & Boss Stronghold Loot Tables
# ---------------------------------------------------------------------------

def build_fallen_outpost() -> StructureBuilder:
    s = StructureBuilder(31, 19, 31)
    s.fill(1, 0, 1, 29, 0, 29, "minecraft:mossy_cobblestone")
    s.fill(2, 1, 2, 28, 1, 28, "minecraft:coarse_dirt")
    s.fill(5, 1, 5, 25, 1, 25, "minecraft:polished_deepslate")
    s.fill(1, 2, 1, 29, 18, 29, "minecraft:air")

    for i in range(2, 29):
        if 12 <= i <= 18:
            continue
        wall_mat = "minecraft:oxidized_cut_copper" if (i % 3 != 0) else "minecraft:exposed_cut_copper"
        for (x, z) in [(i, 2), (i, 28), (2, i), (28, i)]:
            s.set(x, 2, z, "minecraft:deepslate_bricks")
            s.set(x, 3, z, wall_mat)
            if i % 2 == 0:
                s.set(x, 4, z, "minecraft:iron_bars")

    for gz in (2, 28):
        for gx in (12, 18):
            s.fill(gx, 2, gz, gx, 6, gz, "minecraft:polished_deepslate")
            s.set(gx, 7, gz, "minecraft:soul_lantern")
        s.fill(12, 6, gz, 18, 6, gz, "minecraft:oxidized_cut_copper")
        s.set(15, 7, gz, "minecraft:purple_wool")
        s.set(14, 7, gz, "minecraft:red_wool")
        s.set(16, 7, gz, "minecraft:red_wool")

    for (tx, tz) in [(3, 3), (23, 23)]:
        s.hollow_box(tx, 2, tz, tx + 4, 10, tz + 4, "minecraft:deepslate_bricks", floor="minecraft:polished_deepslate", roof="minecraft:oxidized_cut_copper")
        s.fill(tx + 1, 11, tz + 1, tx + 3, 14, tz + 3, "minecraft:air")
        for dx in range(5):
            for dz in range(5):
                if dx in (0, 4) or dz in (0, 4):
                    s.set(tx + dx, 11, tz + dz, "minecraft:exposed_cut_copper")
                    if (dx in (0, 4)) and (dz in (0, 4)):
                        s.fill(tx + dx, 12, tz + dz, tx + dx, 14, tz + dz, "minecraft:iron_bars")
        s.fill(tx, 15, tz, tx + 4, 15, tz + 4, "minecraft:oxidized_cut_copper")
        s.set(tx + 2, 14, tz + 2, "minecraft:soul_lantern", {"hanging": "true"})
        s.fill(tx + 2, 2, tz + 4 if tz < 15 else tz, tx + 2, 4, tz + 4 if tz < 15 else tz, "minecraft:air")
        for ly in range(2, 11):
            s.set(tx + 1, ly, tz + 1, "minecraft:ladder", {"facing": "east"})
        s.loot_chest(tx + 3, 2, tz + 2, "destiny2mc:chests/fallen_cache", "west")

    s.hollow_box(10, 2, 10, 20, 6, 20, "minecraft:deepslate_tiles", floor="minecraft:polished_deepslate", roof="minecraft:copper_grate")
    for ax in (10, 20):
        s.fill(ax, 2, 14, ax, 4, 16, "minecraft:air")
    s.set(15, 2, 15, "destiny2mc:fallen_chest", {"facing": "north"})
    s.loot_chest(15, 2, 12, "destiny2mc:chests/fallen_cache", "south")
    s.loot_barrel(12, 2, 12, "destiny2mc:chests/fallen_cache")
    s.loot_barrel(18, 2, 12, "destiny2mc:chests/fallen_cache")
    s.set(12, 2, 18, "minecraft:anvil")
    s.set(18, 2, 18, "minecraft:blast_furnace", {"facing": "north"})
    s.set(15, 5, 15, "minecraft:sea_lantern")

    s.fill(8, 7, 8, 22, 7, 22, "minecraft:polished_deepslate")
    s.fill(10, 7, 10, 20, 7, 20, "minecraft:gray_concrete")
    for p in range(11, 20):
        s.set(p, 7, 11, "minecraft:light_blue_concrete")
        s.set(p, 7, 19, "minecraft:light_blue_concrete")
        s.set(11, 7, p, "minecraft:light_blue_concrete")
        s.set(19, 7, p, "minecraft:light_blue_concrete")
    s.set(15, 7, 15, "minecraft:sea_lantern")
    for cx in (8, 22):
        for cz in (8, 22):
            s.fill(cx, 2, cz, cx, 6, cz, "minecraft:iron_block")
    for step in range(6):
        s.fill(14, 2 + step, 27 - step, 16, 2 + step, 27 - step, "minecraft:polished_deepslate_stairs", {"facing": "north"})
        s.fill(14, 2, 27 - step, 16, 1 + step, 27 - step, "minecraft:deepslate_bricks")

    for x in range(10, 21):
        s.fill(x, 8, 8, x, 11, 8, "minecraft:oxidized_cut_copper")
        s.fill(x, 12, 8, x, 12, 12, "minecraft:exposed_cut_copper")
    s.loot_chest(15, 8, 10, "destiny2mc:chests/fallen_cache", "south")
    s.fill(15, 8, 8, 15, 17, 8, "minecraft:iron_bars")
    s.fill(14, 14, 7, 16, 16, 7, "minecraft:purple_wool")
    s.set(15, 18, 8, "minecraft:sea_lantern")

    for (ex, ez) in [(24, 6), (6, 24)]:
        s.fill(ex - 1, 2, ez - 1, ex + 1, 2, ez + 1, "minecraft:polished_deepslate")
        s.fill(ex - 1, 8, ez - 1, ex + 1, 8, ez + 1, "minecraft:oxidized_cut_copper")
        for ty in range(3, 8):
            s.set(ex, ty, ez, "minecraft:sea_lantern")
            for dx, dz in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                s.set(ex + dx, ty, ez + dz, "minecraft:light_blue_stained_glass")
            for dx, dz in [(-1, -1), (-1, 1), (1, -1), (1, 1)]:
                s.set(ex + dx, ty, ez + dz, "minecraft:iron_bars")
        s.set(ex, 9, ez, "minecraft:lightning_rod")
    return s


def build_hive_citadel() -> StructureBuilder:
    s = StructureBuilder(31, 48, 31)
    GROUND = 26

    s.hollow_box(2, 0, 2, 28, 12, 28, "minecraft:deepslate_tiles", floor="minecraft:polished_blackstone_bricks", roof="minecraft:blackstone")
    s.fill(3, 1, 3, 27, 11, 27, "minecraft:air")
    s.fill(11, 1, 11, 19, 1, 19, "minecraft:red_nether_bricks")
    s.fill(13, 2, 13, 17, 2, 17, "minecraft:polished_blackstone_bricks")
    s.set(15, 3, 15, "minecraft:verdant_froglight")
    for bx in (10, 20):
        for bz in (10, 20):
            s.fill(bx, 1, bz, bx, 2, bz, "minecraft:chiseled_polished_blackstone")
            s.set(bx, 3, bz, "minecraft:soul_soil")
            s.set(bx, 4, bz, "minecraft:soul_fire")
    for px in (5, 11, 19, 25):
        for pz in (5, 25):
            s.fill(px, 1, pz, px, 10, pz, "minecraft:polished_blackstone_bricks")
            s.set(px, 6, pz, "minecraft:verdant_froglight")
            step_z = 1 if pz == 5 else -1
            s.set(px, 9, pz + step_z, "minecraft:bone_block", {"axis": "z"})
            s.set(px, 10, pz + 2 * step_z, "minecraft:bone_block", {"axis": "z"})
            s.set(px, 11, pz + 3 * step_z, "minecraft:bone_block", {"axis": "z"})
    s.fill(13, 1, 4, 17, 2, 6, "minecraft:red_nether_bricks")
    s.set(15, 3, 5, "destiny2mc:awoken_chest", {"facing": "south"})
    s.loot_chest(13, 3, 5, "destiny2mc:chests/hive_cache", "south")
    s.loot_chest(17, 3, 5, "destiny2mc:chests/hive_cache", "south")
    s.set(12, 3, 5, "minecraft:soul_lantern")
    s.set(18, 3, 5, "minecraft:soul_lantern")

    s.hollow_box(6, 13, 6, 24, 23, 24, "minecraft:blackstone", floor="minecraft:deepslate_tiles", roof="minecraft:polished_blackstone_bricks")
    s.fill(7, 14, 7, 23, 22, 23, "minecraft:air")
    s.fill(12, 12, 12, 18, GROUND, 18, "minecraft:air")
    for i in range(11, 20):
        for (rx, rz) in [(i, 11), (i, 19), (11, i), (19, i)]:
            s.set(rx, 13, rz, "minecraft:red_nether_bricks")
            if i % 2 == 0:
                s.set(rx, 14, rz, "minecraft:blackstone_wall")
    for cx, cz in [(13, 13), (17, 17), (13, 17), (17, 13)]:
        s.fill(cx, 16, cz, cx, 23, cz, "minecraft:chain")
        s.set(cx, 15, cz, "minecraft:verdant_froglight")
    for mx, mz in [(8, 8), (22, 8), (8, 22), (22, 22)]:
        s.fill(mx, 14, mz, mx, 21, mz, "minecraft:bone_block", {"axis": "y"})
        s.set(mx, 17, mz, "minecraft:verdant_froglight")
    s.loot_chest(15, 14, 8, "destiny2mc:chests/hive_cache", "south")

    for i in range(12):
        sy = GROUND - i
        sz = 9 + i
        s.fill(21, sy, sz, 22, sy, sz, "minecraft:polished_blackstone_brick_stairs", {"facing": "north"})
        s.fill(21, sy + 1, sz, 22, sy + 4, sz, "minecraft:air")
        s.fill(21, sy - 1, sz, 22, sy - 1, sz, "minecraft:blackstone")
    for i in range(12):
        sy = 14 - i
        sz = 20 - i
        s.fill(8, sy, sz, 9, sy, sz, "minecraft:polished_blackstone_brick_stairs", {"facing": "south"})
        s.fill(8, sy + 1, sz, 9, sy + 4, sz, "minecraft:air")
        s.fill(8, sy - 1, sz, 9, sy - 1, sz, "minecraft:blackstone")

    s.fill(3, GROUND - 2, 3, 27, GROUND, 27, "minecraft:deepslate")
    s.fill(5, GROUND, 5, 25, GROUND, 25, "minecraft:polished_blackstone_bricks")
    s.fill(12, GROUND - 2, 12, 18, GROUND, 18, "minecraft:air")
    s.fill(21, GROUND - 2, 9, 22, GROUND, 12, "minecraft:air")
    s.fill(1, GROUND + 1, 1, 29, 47, 29, "minecraft:air")

    s.hollow_box(6, GROUND + 1, 6, 24, GROUND + 9, 24, "minecraft:polished_blackstone_bricks", floor=None, roof="minecraft:blackstone", interior=None)
    for (gx0, gz0, gx1, gz1) in [(13, 6, 17, 6), (13, 24, 17, 24), (6, 13, 6, 17), (24, 13, 24, 17)]:
        s.fill(gx0, GROUND + 1, gz0, gx1, GROUND + 5, gz1, "minecraft:air")
        midx, midz = (gx0 + gx1) // 2, (gz0 + gz1) // 2
        s.set(midx, GROUND + 6, midz, "minecraft:air")
        s.set(midx, GROUND + 7, midz, "minecraft:verdant_froglight")
    s.loot_chest(8, GROUND + 1, 8, "destiny2mc:chests/hive_cache", "south")

    for (cx, cz) in [(5, 5), (23, 5), (5, 23), (23, 23)]:
        s.fill(cx, GROUND + 1, cz, cx + 2, GROUND + 13, cz + 2, "minecraft:blackstone")
        s.fill(cx + 1, GROUND + 2, cz + 1, cx + 1, GROUND + 12, cz + 1, "minecraft:red_nether_bricks")
        s.fill(cx + 1, GROUND + 14, cz + 1, cx + 1, GROUND + 17, cz + 1, "minecraft:bone_block", {"axis": "y"})
        s.set(cx + 1, GROUND + 18, cz + 1, "minecraft:verdant_froglight")

    for offset in (-5, 0, 5):
        for step in range(6):
            rx_l = 8 + step
            rx_r = 22 - step
            ry = GROUND + 8 + int(step * 1.4)
            s.set(rx_l, ry, 15 + offset, "minecraft:bone_block", {"axis": "y"})
            s.set(rx_r, ry, 15 + offset, "minecraft:bone_block", {"axis": "y"})

    s.hollow_box(10, GROUND + 10, 10, 20, GROUND + 15, 20, "minecraft:red_nether_bricks", floor=None, roof=None, interior="minecraft:air")
    for sx in (10, 20):
        for sz in (10, 20):
            s.fill(sx, GROUND + 10, sz, sx, GROUND + 20, sz, "minecraft:polished_blackstone_bricks")
            s.set(sx, GROUND + 21, sz, "minecraft:bone_block", {"axis": "y"})
    s.fill(13, GROUND + 16, 13, 17, GROUND + 16, 17, "minecraft:blackstone")
    s.set(15, GROUND + 17, 15, "minecraft:soul_soil")
    s.set(15, GROUND + 18, 15, "minecraft:soul_fire")
    for dx, dz in [(-2, 0), (2, 0), (0, -2), (0, 2)]:
        s.set(15 + dx, GROUND + 17, 15 + dz, "minecraft:verdant_froglight")
    return s


def build_vex_gate(s: StructureBuilder, cx: int, base_y: int, cz: int, radius: int = 6, along_x: bool = True):
    for d in range(-radius - 1, radius + 2):
        for w in (-1, 0, 1):
            x = cx + d if along_x else cx + w
            z = cz + w if along_x else cz + d
            s.set(x, base_y, z, "minecraft:polished_deepslate")
            if abs(d) <= radius - 2 and w == 0:
                s.set(x, base_y, z, "destiny2mc:radiolaria", RADIOLARIA_PROPS)

    center_y = base_y + radius + 1
    for dy in range(-radius - 1, radius + 2):
        for dd in range(-radius - 1, radius + 2):
            dist = math.hypot(dd, dy)
            x = cx + dd if along_x else cx
            z = cz if along_x else cz + dd
            y = center_y + dy
            if y <= base_y:
                continue
            if radius - 0.6 <= dist <= radius + 0.9:
                mat = "minecraft:cut_copper" if ((abs(dd) + abs(dy)) % 3 == 0) else "minecraft:polished_deepslate"
                s.set(x, y, z, mat)
                if (abs(dd) + abs(dy)) % 2 == 0:
                    if along_x:
                        s.set(x, y, z - 1, "minecraft:stone_bricks")
                        s.set(x, y, z + 1, "minecraft:stone_bricks")
                    else:
                        s.set(x - 1, y, z, "minecraft:stone_bricks")
                        s.set(x + 1, y, z, "minecraft:stone_bricks")
            elif dist < radius - 0.6:
                if dist < 1.6:
                    s.set(x, y, z, "minecraft:sea_lantern")
                else:
                    s.set(x, y, z, "minecraft:white_stained_glass")
    for fin_y in range(center_y + radius + 1, center_y + radius + 4):
        s.set(cx, fin_y, cz, "minecraft:smooth_stone")
    s.set(cx, center_y + radius + 4, cz, "minecraft:end_rod", {"facing": "up"})


def build_vex_gate_shrine() -> StructureBuilder:
    s = StructureBuilder(29, 21, 29)
    s.fill(1, 0, 1, 27, 0, 27, "minecraft:polished_deepslate")
    s.fill(2, 1, 2, 26, 1, 26, "minecraft:smooth_stone")
    s.fill(1, 2, 1, 27, 20, 27, "minecraft:air")

    for i in range(4, 25):
        s.set(i, 1, 5, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
        s.set(i, 1, 23, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
        s.set(5, 1, i, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
        s.set(23, 1, i, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
    for b in range(12, 17):
        s.set(b, 1, 5, "minecraft:chiseled_stone_bricks")
        s.set(b, 1, 23, "minecraft:chiseled_stone_bricks")
        s.set(5, 1, b, "minecraft:chiseled_stone_bricks")
        s.set(23, 1, b, "minecraft:chiseled_stone_bricks")

    s.fill(8, 2, 8, 20, 2, 20, "minecraft:stone_bricks")
    s.fill(10, 3, 10, 18, 3, 18, "minecraft:smooth_stone")
    s.fill(9, 2, 10, 9, 2, 18, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
    s.fill(19, 2, 10, 19, 2, 18, "destiny2mc:radiolaria", RADIOLARIA_PROPS)

    build_vex_gate(s, 14, 3, 14, radius=6, along_x=True)

    for (mx, mz) in [(3, 3), (23, 3), (3, 23), (23, 23)]:
        s.fill(mx, 2, mz, mx + 2, 9, mz + 2, "minecraft:polished_deepslate")
        s.fill(mx + 1, 10, mz + 1, mx + 1, 13, mz + 1, "minecraft:smooth_stone")
        s.set(mx + 1, 14, mz + 1, "minecraft:sea_lantern")
        ix = mx + 2 if mx < 14 else mx
        iz = mz + 2 if mz < 14 else mz
        s.fill(ix, 2, iz, ix, 8, iz, "destiny2mc:radiolaria", RADIOLARIA_PROPS)

    for fx in (6, 22):
        s.fill(fx - 1, 12, 13, fx + 1, 14, 15, "minecraft:polished_deepslate")
        s.set(fx, 13, 14, "minecraft:sea_lantern")
        s.set(fx, 15, 14, "minecraft:cut_copper")

    s.set(14, 4, 20, "minecraft:chiseled_stone_bricks")
    s.set(14, 5, 20, "minecraft:end_rod", {"facing": "up"})
    s.set(14, 4, 9, "destiny2mc:cosmodrome_chest", {"facing": "south"})
    s.loot_chest(11, 4, 18, "destiny2mc:chests/vex_cache", "east")
    s.loot_chest(17, 4, 18, "destiny2mc:chests/vex_cache", "west")
    return s


def build_vex_citadel_conflux() -> StructureBuilder:
    s = StructureBuilder(33, 24, 33)
    s.fill(1, 0, 1, 31, 0, 31, "minecraft:deepslate")
    s.fill(2, 1, 2, 30, 1, 30, "minecraft:polished_deepslate")
    s.fill(1, 2, 1, 31, 23, 31, "minecraft:air")

    s.hollow_box(4, 2, 4, 28, 9, 24, "minecraft:stone_bricks", floor="minecraft:smooth_stone", roof="minecraft:polished_deepslate", interior="minecraft:air")
    s.fill(12, 2, 24, 20, 7, 24, "minecraft:air")
    for sz in (8, 12, 16, 20):
        s.fill(4, 4, sz, 4, 7, sz, "minecraft:white_stained_glass")
        s.fill(28, 4, sz, 28, 7, sz, "minecraft:white_stained_glass")

    s.fill(9, 1, 8, 23, 1, 20, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
    s.fill(15, 2, 8, 17, 2, 24, "minecraft:smooth_stone")
    s.fill(9, 2, 13, 23, 2, 15, "minecraft:smooth_stone")
    s.fill(15, 3, 13, 17, 5, 15, "minecraft:polished_deepslate")
    s.set(16, 6, 14, "minecraft:sea_lantern")
    s.fill(16, 7, 14, 16, 12, 14, "minecraft:end_rod", {"facing": "up"})
    s.set(16, 3, 9, "destiny2mc:cosmodrome_chest", {"facing": "south"})
    s.loot_chest(6, 3, 6, "destiny2mc:chests/vex_cache", "south")
    s.loot_chest(26, 3, 6, "destiny2mc:chests/vex_cache", "south")

    s.hollow_box(8, 10, 6, 24, 15, 22, "minecraft:smooth_stone", floor="minecraft:polished_deepslate", roof="minecraft:polished_deepslate", interior="minecraft:air")
    s.fill(13, 10, 11, 19, 15, 17, "minecraft:air")
    s.loot_chest(16, 11, 8, "destiny2mc:chests/vex_cache", "south")
    for bx in (10, 20):
        s.fill(bx, 16, 11, bx + 2, 21, 17, "minecraft:polished_deepslate")
        s.fill(bx + 1, 22, 13, bx + 1, 23, 15, "minecraft:cut_copper")
    for ax in (6, 26):
        s.fill(ax, 2, 14, ax, 14, 14, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
        s.fill(ax - 1, 1, 13, ax + 1, 1, 15, "destiny2mc:radiolaria", RADIOLARIA_PROPS)

    s.fill(9, 1, 25, 23, 1, 30, "minecraft:smooth_stone")
    build_vex_gate(s, 16, 1, 28, radius=5, along_x=True)
    return s


def build_cabal_firebase() -> StructureBuilder:
    s = StructureBuilder(41, 22, 41)
    s.fill(1, 0, 1, 39, 0, 39, "minecraft:deepslate")
    s.fill(2, 1, 2, 38, 1, 38, "minecraft:gray_concrete")
    s.fill(1, 2, 1, 39, 21, 39, "minecraft:air")

    for y in range(2, 9):
        for i in range(3, 38):
            if 16 <= i <= 24 and y <= 7:
                pass
            else:
                mat = "minecraft:red_concrete" if y == 6 else ("minecraft:deepslate_tiles" if y < 6 else "minecraft:polished_deepslate")
                s.set(i, y, 38, mat)
                if y <= 4:
                    s.set(i, y, 39, "minecraft:blackstone")
            mat = "minecraft:red_concrete" if y == 6 else ("minecraft:deepslate_tiles" if y < 6 else "minecraft:polished_deepslate")
            s.set(i, y, 2, mat)
            s.set(2, y, i, mat)
            s.set(38, y, i, mat)
            if y <= 4:
                s.set(i, y, 1, "minecraft:blackstone")
                s.set(1, y, i, "minecraft:blackstone")
                s.set(39, y, i, "minecraft:blackstone")
        if y == 7:
            for i in range(4, 37):
                s.set(i, 7, 3, "minecraft:polished_deepslate")
                s.set(3, 7, i, "minecraft:polished_deepslate")
                s.set(37, 7, i, "minecraft:polished_deepslate")
                if not (16 <= i <= 24):
                    s.set(i, 7, 37, "minecraft:polished_deepslate")

    for gx in (15, 25):
        s.fill(gx, 2, 36, gx, 10, 39, "minecraft:polished_deepslate")
        s.set(gx, 6, 39, "minecraft:red_stained_glass")
        s.set(gx, 6, 38, "minecraft:shroomlight")
    s.fill(15, 8, 36, 25, 10, 39, "minecraft:polished_deepslate")
    s.fill(16, 9, 39, 24, 9, 39, "minecraft:red_concrete")
    s.set(20, 9, 39, "minecraft:gold_block")
    for gx in range(16, 25):
        s.set(gx, 1, 37, "minecraft:yellow_concrete" if gx % 2 == 0 else "minecraft:black_concrete")

    for (tx, tz) in [(2, 2), (33, 2), (2, 33), (33, 33)]:
        s.hollow_box(tx, 2, tz, tx + 5, 12, tz + 5, "minecraft:polished_deepslate", floor="minecraft:gray_concrete", roof="minecraft:deepslate_tiles")
        for d in range(6):
            for (rx, rz) in [(tx + d, tz), (tx + d, tz + 5), (tx, tz + d), (tx + 5, tz + d)]:
                s.set(rx, 8, rz, "minecraft:red_concrete")
        s.fill(tx + 2, 10, tz, tx + 3, 10, tz, "minecraft:red_stained_glass")
        s.fill(tx + 2, 10, tz + 5, tx + 3, 10, tz + 5, "minecraft:red_stained_glass")
        s.fill(tx, 10, tz + 2, tx, 10, tz + 3, "minecraft:red_stained_glass")
        s.fill(tx + 5, 10, tz + 2, tx + 5, 10, tz + 3, "minecraft:red_stained_glass")
        s.set(tx + 2, 11, tz + 2, "minecraft:shroomlight")
        s.fill(tx + 1, 13, tz + 1, tx + 4, 13, tz + 4, "minecraft:blackstone")

    for (ax, az) in [(4, 35), (35, 35)]:
        s.fill(ax, 14, az, ax + 1, 15, az + 1, "minecraft:iron_block")
        s.set(ax, 15, az, "minecraft:red_concrete")
        for step in range(4):
            s.set(ax, 15 + (step // 2), az + 1 + step, "minecraft:polished_deepslate")
            s.set(ax + 1, 15 + (step // 2), az + 1 + step, "minecraft:polished_deepslate")

    s.fill(13, 1, 18, 27, 1, 32, "minecraft:black_concrete")
    for p in range(14, 27):
        s.set(p, 1, 19, "minecraft:yellow_concrete")
        s.set(p, 1, 31, "minecraft:yellow_concrete")
        s.set(14, 1, p + 5 if p + 5 <= 31 else 31, "minecraft:yellow_concrete")
        s.set(26, 1, p + 5 if p + 5 <= 31 else 31, "minecraft:yellow_concrete")
    s.fill(18, 1, 22, 18, 1, 28, "minecraft:red_concrete")
    s.fill(22, 1, 22, 22, 1, 28, "minecraft:red_concrete")
    s.fill(18, 1, 25, 22, 1, 25, "minecraft:red_concrete")
    s.set(20, 1, 25, "minecraft:gold_block")
    for (cx, cz) in [(8, 24), (8, 28), (31, 24), (31, 28)]:
        s.fill(cx, 2, cz, cx + 1, 3, cz + 1, "minecraft:red_terracotta")
        s.loot_barrel(cx, 4, cz, "destiny2mc:chests/cabal_cache")

    s.hollow_box(8, 2, 4, 32, 10, 16, "minecraft:polished_deepslate", floor="minecraft:deepslate_tiles", roof="minecraft:deepslate_tiles")
    s.hollow_box(11, 11, 5, 29, 16, 14, "minecraft:polished_deepslate", floor="minecraft:gray_concrete", roof="minecraft:blackstone")
    s.fill(14, 13, 14, 26, 14, 14, "minecraft:red_stained_glass")
    s.fill(11, 15, 14, 29, 15, 14, "minecraft:red_concrete")
    s.fill(19, 15, 14, 21, 15, 14, "minecraft:gold_block")
    s.fill(19, 17, 9, 21, 17, 11, "minecraft:iron_block")
    s.fill(20, 18, 10, 20, 21, 10, "minecraft:iron_bars")
    s.set(20, 21, 11, "minecraft:shroomlight")

    s.fill(17, 2, 16, 23, 6, 16, "minecraft:air")
    s.fill(18, 2, 9, 22, 2, 11, "minecraft:polished_deepslate")
    s.fill(19, 3, 10, 21, 3, 10, "minecraft:sea_lantern")
    s.fill(19, 4, 10, 21, 4, 10, "minecraft:cyan_stained_glass")
    s.set(11, 2, 7, "destiny2mc:leviathan_chest", {"facing": "south"})
    s.loot_chest(13, 2, 6, "destiny2mc:chests/cabal_cache", "south")
    s.loot_chest(27, 2, 6, "destiny2mc:chests/cabal_cache", "south")
    s.loot_chest(20, 12, 7, "destiny2mc:chests/cabal_cache", "south")
    for step in range(9):
        s.fill(10, 2 + step, 14 - step, 11, 2 + step, 14 - step, "minecraft:polished_deepslate_stairs", {"facing": "north"})
        s.fill(10, 3 + step, 14 - step, 11, 5 + step, 14 - step, "minecraft:air")
    for lx in (13, 20, 27):
        s.set(lx, 9, 10, "minecraft:shroomlight")
        s.set(lx, 15, 9, "minecraft:shroomlight")
    return s


# ---------------------------------------------------------------------------
# 3. NINE Non-Mechanic Boss-Guarded Stronghold Structures!
#    Pure combat arenas—bosses stand ready inside, no puzzle gates!
# ---------------------------------------------------------------------------
def build_fallen_walker_yard() -> StructureBuilder:
    """35x18x35 EDZ Devil Walker Siege Yard guarded by destiny2mc:devil_walker."""
    s = StructureBuilder(35, 18, 35)
    s.fill(1, 0, 1, 33, 0, 33, "minecraft:cobbled_deepslate")
    s.fill(2, 1, 2, 32, 1, 32, "minecraft:coarse_dirt")
    s.fill(6, 1, 6, 28, 1, 28, "minecraft:deepslate_tiles")
    s.fill(1, 2, 1, 33, 17, 33, "minecraft:air")

    # Blast-scarred perimeter barricades with wide N/S/E/W approaches
    for i in range(3, 32):
        if 13 <= i <= 21:
            continue
        mat = "minecraft:oxidized_cut_copper" if i % 2 == 0 else "minecraft:exposed_cut_copper"
        for x, z in [(i, 3), (i, 31), (3, i), (31, i)]:
            s.set(x, 2, z, "minecraft:polished_deepslate")
            s.set(x, 3, z, mat)
            if i % 3 == 0:
                s.set(x, 4, z, "minecraft:iron_bars")

    # Overhead maintenance gantry truss spanning across X at z=9
    for gx in (7, 27):
        s.fill(gx, 2, 7, gx + 1, 13, 10, "minecraft:deepslate_bricks")
        s.fill(gx, 10, 7, gx + 1, 10, 10, "minecraft:oxidized_cut_copper")
    s.fill(7, 13, 8, 28, 14, 9, "minecraft:iron_block")
    for cx in (12, 17, 22):
        s.fill(cx, 10, 8, cx, 12, 8, "minecraft:chain")
        s.set(cx, 9, 8, "minecraft:soul_lantern", {"hanging": "true"})

    # Four corner Ether fuel silos & cover bunkers
    for bx, bz in [(5, 5), (27, 5), (5, 27), (27, 27)]:
        s.fill(bx, 2, bz, bx + 2, 2, bz + 2, "minecraft:polished_deepslate")
        s.fill(bx + 1, 3, bz + 1, bx + 1, 6, bz + 1, "minecraft:sea_lantern")
        for dx, dz in [(1, 0), (1, 2), (0, 1), (2, 1)]:
            s.fill(bx + dx, 3, bz + dz, bx + dx, 6, bz + dz, "minecraft:cyan_stained_glass")
        s.fill(bx, 7, bz, bx + 2, 7, bz + 2, "minecraft:oxidized_cut_copper")
        s.set(bx + 1, 8, bz + 1, "minecraft:purple_wool")

    # Rear Salvage Vault alcove (North side, z=4..7)
    s.hollow_box(13, 2, 4, 21, 6, 8, "minecraft:deepslate_tiles", floor="minecraft:polished_deepslate", roof="minecraft:oxidized_cut_copper")
    s.fill(15, 2, 8, 19, 4, 8, "minecraft:air")
    s.loot_chest(17, 2, 5, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(14, 2, 5, "destiny2mc:chests/fallen_cache", "south")
    s.set(20, 2, 5, "destiny2mc:fallen_chest", {"facing": "south"})
    s.loot_barrel(14, 2, 7, "destiny2mc:chests/fallen_cache")

    # Spawn standing Devil Walker boss at center of yard
    s.add_boss(17, 2, 18, "destiny2mc:devil_walker")
    return s


def build_fallen_ketch_bastion() -> StructureBuilder:
    """33x21x33 Beached Ketch Mercenary Bastion guarded by Taniks, the Scarred."""
    s = StructureBuilder(33, 21, 33)
    s.fill(1, 0, 1, 31, 0, 31, "minecraft:mossy_cobblestone")
    s.fill(2, 1, 2, 30, 1, 30, "minecraft:polished_deepslate")
    s.fill(1, 2, 1, 31, 20, 31, "minecraft:air")

    # Angled Ketch hull prow ribs along East & West flanks
    for z in range(4, 28):
        inset = abs(z - 16) // 4
        lx = 3 + inset
        rx = 29 - inset
        s.fill(lx, 2, z, lx + 1, 8, z, "minecraft:deepslate_bricks")
        s.fill(rx - 1, 2, z, rx, 8, z, "minecraft:deepslate_bricks")
        s.set(lx, 9, z, "minecraft:exposed_cut_copper")
        s.set(rx, 9, z, "minecraft:exposed_cut_copper")
        if z % 4 == 0:
            s.fill(lx + 1, 9, z, lx + 3, 12, z, "minecraft:oxidized_cut_copper")
            s.fill(rx - 3, 9, z, rx - 1, 12, z, "minecraft:oxidized_cut_copper")

    # Scorched mercenary duel deck in center
    s.fill(8, 1, 8, 24, 1, 24, "minecraft:deepslate_tiles")
    for p in range(11, 22):
        s.set(p, 1, 11, "minecraft:orange_terracotta")
        s.set(p, 1, 21, "minecraft:orange_terracotta")
        s.set(11, 1, p, "minecraft:orange_terracotta")
        s.set(21, 1, p, "minecraft:orange_terracotta")
    s.set(16, 1, 16, "minecraft:sea_lantern")

    # Elevated Ketch Captain Bridge at North end (z=3..9)
    s.hollow_box(9, 2, 3, 23, 8, 9, "minecraft:polished_deepslate", floor="minecraft:deepslate_tiles", roof="minecraft:oxidized_cut_copper")
    s.fill(13, 2, 9, 19, 5, 9, "minecraft:air")
    # Twin crimson/purple mercenary banners
    for bx in (11, 21):
        s.fill(bx, 9, 4, bx, 18, 4, "minecraft:iron_bars")
        s.fill(bx - 1, 13, 3, bx + 1, 17, 3, "minecraft:red_wool")
        s.set(bx, 15, 3, "minecraft:yellow_wool")
        s.set(bx, 19, 4, "minecraft:sea_lantern")

    # Vault chests inside Ketch Bridge
    s.loot_chest(16, 2, 5, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(11, 2, 5, "destiny2mc:chests/fallen_cache", "south")
    s.set(21, 2, 5, "destiny2mc:fallen_chest", {"facing": "south"})
    s.loot_barrel(11, 2, 7, "destiny2mc:chests/fallen_cache")
    s.loot_barrel(21, 2, 7, "destiny2mc:chests/fallen_cache")

    s.add_boss(16, 2, 16, "destiny2mc:taniks")
    return s


def build_hive_darkblade_pit() -> StructureBuilder:
    """33x22x33 Sunless Darkblade Coliseum guarded by Alak-Hul, the Darkblade."""
    s = StructureBuilder(33, 22, 33)
    s.fill(1, 0, 1, 31, 0, 31, "minecraft:deepslate_tiles")
    s.fill(2, 1, 2, 30, 1, 30, "minecraft:polished_blackstone_bricks")
    s.fill(1, 2, 1, 31, 21, 31, "minecraft:air")

    # Ring of 8 jagged Hive blackstone & bone rib pillars around the arena
    ring_pts = [(16, 3), (25, 6), (29, 16), (25, 26), (16, 29), (7, 26), (3, 16), (7, 6)]
    for px, pz in ring_pts:
        s.fill(px - 1, 2, pz - 1, px + 1, 13, pz + 1, "minecraft:blackstone")
        s.fill(px, 3, pz, px, 12, pz, "minecraft:red_nether_bricks")
        s.fill(px, 14, pz, px, 18, pz, "minecraft:bone_block", {"axis": "y"})
        s.set(px, 19, pz, "minecraft:verdant_froglight")
        # Soulfire brazier on inner base
        ix = px + (1 if px < 16 else -1 if px > 16 else 0)
        iz = pz + (1 if pz < 16 else -1 if pz > 16 else 0)
        s.set(ix, 2, iz, "minecraft:soul_soil")
        s.set(ix, 3, iz, "minecraft:soul_fire")

    # Overhead bone-and-chain canopy crown so the pit feels dark and atmospheric
    for x in range(11, 22, 2):
        s.set(x, 18, 16, "minecraft:bone_block", {"axis": "x"})
        s.set(16, 18, x, "minecraft:bone_block", {"axis": "z"})
    for cx, cz in [(12, 12), (20, 12), (12, 20), (20, 20)]:
        s.fill(cx, 12, cz, cx, 17, cz, "minecraft:chain")
        s.set(cx, 11, cz, "minecraft:soul_lantern", {"hanging": "true"})

    # North Darkblade Reliquary shrine
    s.hollow_box(12, 2, 4, 20, 7, 9, "minecraft:polished_blackstone_bricks", floor="minecraft:red_nether_bricks", roof="minecraft:blackstone")
    s.fill(14, 2, 9, 18, 5, 9, "minecraft:air")
    s.loot_chest(16, 2, 5, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(13, 2, 5, "destiny2mc:chests/hive_cache", "south")
    s.set(19, 2, 5, "destiny2mc:awoken_chest", {"facing": "south"})

    s.add_boss(16, 2, 17, "destiny2mc:alak_hul")
    return s


def build_hive_scarlet_spire() -> StructureBuilder:
    """29x28x29 Scarlet Coven Ritual Spire guarded by Hashladun."""
    s = StructureBuilder(29, 28, 29)
    s.fill(1, 0, 1, 27, 0, 27, "minecraft:blackstone")
    s.fill(2, 1, 2, 26, 1, 26, "minecraft:red_nether_bricks")
    s.fill(5, 1, 5, 23, 1, 23, "minecraft:polished_blackstone_bricks")
    s.fill(1, 2, 1, 27, 27, 27, "minecraft:air")

    # Four towering Scarlet Keep crimson buttress spires at corners (open sky center for flying boss)
    for cx, cz in [(3, 3), (22, 3), (3, 22), (22, 22)]:
        s.fill(cx, 2, cz, cx + 3, 18, cz + 3, "minecraft:red_nether_bricks")
        s.fill(cx + 1, 2, cz + 1, cx + 2, 17, cz + 2, "minecraft:blackstone")
        s.fill(cx + 1, 19, cz + 1, cx + 2, 24, cz + 2, "minecraft:bone_block", {"axis": "y"})
        s.set(cx + 1, 25, cz + 1, "minecraft:verdant_froglight")
        s.set(cx + 2, 25, cz + 2, "minecraft:shroomlight")

    # Central ritual hexagram dais
    s.fill(10, 2, 10, 18, 2, 18, "minecraft:chiseled_polished_blackstone")
    s.fill(12, 2, 12, 16, 2, 16, "minecraft:red_nether_bricks")
    s.set(14, 2, 14, "minecraft:verdant_froglight")
    for sx, sz in [(9, 9), (19, 9), (9, 19), (19, 19)]:
        s.set(sx, 2, sz, "minecraft:soul_soil")
        s.set(sx, 3, sz, "minecraft:soul_fire")

    # Coven Crypt alcove at North end
    s.hollow_box(10, 2, 3, 18, 7, 8, "minecraft:red_nether_bricks", floor="minecraft:polished_blackstone_bricks", roof="minecraft:blackstone")
    s.fill(12, 2, 8, 16, 5, 8, "minecraft:air")
    s.loot_chest(14, 2, 4, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(11, 2, 4, "destiny2mc:chests/hive_cache", "south")
    s.set(17, 2, 4, "destiny2mc:awoken_chest", {"facing": "south"})

    s.add_boss(14, 4, 14, "destiny2mc:hashladun")
    return s


def build_vex_modular_arena() -> StructureBuilder:
    """33x22x33 Modular Mind Nexus guarded by Protheon, Modular Mind."""
    s = StructureBuilder(33, 22, 33)
    s.fill(1, 0, 1, 31, 0, 31, "minecraft:deepslate_tiles")
    s.fill(2, 1, 2, 30, 1, 30, "minecraft:smooth_stone")
    s.fill(1, 2, 1, 31, 21, 31, "minecraft:air")

    # Radiolaria ring moat with 4 wide stone causeways
    for i in range(4, 29):
        for r in (4, 5, 27, 28):
            s.set(i, 1, r, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
            s.set(r, 1, i, "destiny2mc:radiolaria", RADIOLARIA_PROPS)
    for b in range(13, 20):
        for r in (4, 5, 27, 28):
            s.set(b, 1, r, "minecraft:polished_deepslate")
            s.set(r, 1, b, "minecraft:polished_deepslate")

    # Three elemental-themed Vex data pylons flanking the arena (Arc/Solar/Void nods to Protheon)
    for px, pz, core in [(8, 8, "minecraft:sea_lantern"), (24, 8, "minecraft:shroomlight"), (16, 6, "minecraft:amethyst_block")]:
        s.fill(px - 1, 2, pz - 1, px + 1, 14, pz + 1, "minecraft:polished_deepslate")
        s.fill(px, 3, pz, px, 15, pz, "minecraft:cut_copper")
        s.set(px, 16, pz, core)
        s.set(px, 17, pz, "minecraft:gold_block")
        s.set(px, 18, pz, "minecraft:end_rod", {"facing": "up"})

    # North Conflux Vault
    s.hollow_box(12, 2, 7, 20, 7, 11, "minecraft:polished_deepslate", floor="minecraft:smooth_stone", roof="minecraft:cut_copper")
    s.fill(14, 2, 11, 18, 5, 11, "minecraft:air")
    s.loot_chest(16, 2, 8, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(13, 2, 8, "destiny2mc:chests/vex_cache", "south")
    s.set(19, 2, 8, "destiny2mc:cosmodrome_chest", {"facing": "south"})

    s.add_boss(16, 2, 18, "destiny2mc:protheon_boss")
    return s


def build_vex_primordial_roost() -> StructureBuilder:
    """29x21x29 Primordial Spire Roost guarded by Persys, Primordial Ruin."""
    s = StructureBuilder(29, 21, 29)
    s.fill(1, 0, 1, 27, 0, 27, "minecraft:polished_deepslate")
    s.fill(2, 1, 2, 26, 1, 26, "minecraft:calcite")
    s.fill(5, 1, 5, 23, 1, 23, "minecraft:smooth_stone")
    s.fill(1, 2, 1, 27, 20, 27, "minecraft:air")

    # Stepped corner Vex monolith cascades with real Radiolaria waterfalls
    for cx, cz in [(3, 3), (23, 3), (3, 23), (23, 23)]:
        s.fill(cx, 2, cz, cx + 2, 13, cz + 2, "minecraft:deepslate_tiles")
        s.fill(cx + 1, 14, cz + 1, cx + 1, 17, cz + 1, "minecraft:gold_block")
        s.set(cx + 1, 18, cz + 1, "minecraft:sea_lantern")
        rx = cx + 2 if cx < 14 else cx
        rz = cz + 2 if cz < 14 else cz
        s.fill(rx, 1, rz, rx, 11, rz, "destiny2mc:radiolaria", RADIOLARIA_PROPS)

    # Central geometric brass & calcite platform + rear cache vault
    s.fill(10, 2, 10, 18, 2, 18, "minecraft:polished_deepslate")
    s.set(14, 2, 14, "minecraft:gold_block")
    s.hollow_box(10, 2, 3, 18, 6, 7, "minecraft:stone_bricks", floor="minecraft:smooth_stone", roof="minecraft:polished_deepslate")
    s.fill(12, 2, 7, 16, 4, 7, "minecraft:air")
    s.loot_chest(14, 2, 4, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(11, 2, 4, "destiny2mc:chests/vex_cache", "south")
    s.set(17, 2, 4, "destiny2mc:cosmodrome_chest", {"facing": "south"})

    s.add_boss(14, 3, 15, "destiny2mc:persys_boss")
    return s


def build_cabal_land_tank() -> StructureBuilder:
    """39x21x31 Cerberus Vae Imperial Land Tank Deck guarded by Valus Ta'aurc."""
    s = StructureBuilder(39, 21, 31)
    s.fill(1, 0, 1, 37, 0, 29, "minecraft:coarse_dirt")
    s.fill(1, 1, 1, 37, 20, 29, "minecraft:air")

    # Massive armored crawler treads on North & South flanks (z=2..5 and z=25..28)
    for tz in (2, 25):
        s.fill(4, 1, tz, 34, 5, tz + 3, "minecraft:black_concrete")
        for tx in range(5, 34, 3):
            s.fill(tx, 2, tz, tx + 1, 4, tz + 3, "minecraft:polished_deepslate")

    # Main armored crawler hull & open siege deck (x=5..33, y=1..6, z=6..24)
    s.fill(5, 1, 6, 33, 3, 24, "minecraft:deepslate_tiles")
    s.fill(6, 4, 7, 32, 4, 23, "minecraft:gray_concrete")
    # Red Legion hull stripe & gold imperial crest
    s.fill(5, 3, 6, 33, 3, 6, "minecraft:red_concrete")
    s.fill(5, 3, 24, 33, 3, 24, "minecraft:red_concrete")
    # Wide boarding ramp on East front (+X, x=33..37, z=12..18)
    for step in range(4):
        s.fill(34 + step, 4 - step, 12, 34 + step, 4 - step, 18, "minecraft:polished_deepslate_stairs", {"facing": "west"})
        s.fill(34 + step, 1, 12, 34 + step, 3 - step, 18, "minecraft:polished_deepslate")

    # Rear Command Superstructure (West end, x=6..15, y=5..15, z=8..22)
    s.hollow_box(6, 5, 8, 15, 13, 22, "minecraft:polished_deepslate", floor="minecraft:deepslate_tiles", roof="minecraft:blackstone")
    s.fill(15, 5, 13, 15, 9, 17, "minecraft:air")
    s.fill(6, 11, 8, 15, 11, 22, "minecraft:red_concrete")
    s.set(15, 11, 15, "minecraft:gold_block")
    # Twin main cannon barrels extending East from turret roof
    s.fill(9, 14, 12, 14, 16, 18, "minecraft:deepslate_tiles")
    for cz in (13, 17):
        s.fill(15, 15, cz, 22, 15, cz, "minecraft:iron_block")

    # Vault chests inside Command Superstructure
    s.loot_chest(8, 5, 15, "destiny2mc:chests/boss_stronghold_cache", "east")
    s.loot_chest(8, 5, 11, "destiny2mc:chests/cabal_cache", "east")
    s.set(8, 5, 19, "destiny2mc:leviathan_chest", {"facing": "east"})
    s.loot_barrel(12, 5, 10, "destiny2mc:chests/cabal_cache")
    s.loot_barrel(12, 5, 20, "destiny2mc:chests/cabal_cache")

    # Valus Ta'aurc commands the open siege deck
    s.add_boss(23, 5, 15, "destiny2mc:valus_ta_aurc")
    return s


def build_cabal_arms_depot() -> StructureBuilder:
    """33x20x33 Arms Dealer Hangar guarded by Bracus Zahn."""
    s = StructureBuilder(33, 20, 33)
    s.fill(1, 0, 1, 31, 0, 31, "minecraft:deepslate")
    s.fill(2, 1, 2, 30, 1, 30, "minecraft:black_concrete")
    s.fill(1, 2, 1, 31, 19, 31, "minecraft:air")

    # Airfield hazard markings (lime/green + yellow Bracus Zahn Arms Dealer palette!)
    for p in range(8, 25):
        s.set(p, 1, 8, "minecraft:yellow_concrete")
        s.set(p, 1, 24, "minecraft:yellow_concrete")
        s.set(8, 1, p, "minecraft:yellow_concrete")
        s.set(24, 1, p, "minecraft:yellow_concrete")
    s.fill(14, 1, 14, 18, 1, 18, "minecraft:lime_terracotta")
    s.set(16, 1, 16, "minecraft:shroomlight")

    # Twin Flame-Turret & Fuel Silo Towers (East & West)
    for sx in (3, 26):
        s.hollow_box(sx, 2, 12, sx + 3, 12, 20, "minecraft:polished_deepslate", floor="minecraft:gray_concrete", roof="minecraft:blackstone")
        s.fill(sx, 9, 12, sx + 3, 9, 20, "minecraft:lime_terracotta")
        s.set(sx + 1, 13, 16, "minecraft:shroomlight")
        s.loot_barrel(sx + 1, 2, 16, "destiny2mc:chests/cabal_cache")
        s.fill(sx + (3 if sx < 16 else 0), 2, 15, sx + (3 if sx < 16 else 0), 4, 17, "minecraft:air")

    # North Munitions Hangar & Sniper Catwalk
    s.hollow_box(8, 2, 3, 24, 9, 9, "minecraft:deepslate_tiles", floor="minecraft:gray_concrete", roof="minecraft:polished_deepslate")
    s.fill(12, 2, 9, 20, 6, 9, "minecraft:air")
    s.fill(9, 7, 3, 23, 7, 9, "minecraft:lime_terracotta")
    s.loot_chest(16, 2, 5, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(11, 2, 5, "destiny2mc:chests/cabal_cache", "south")
    s.set(21, 2, 5, "destiny2mc:leviathan_chest", {"facing": "south"})

    s.add_boss(16, 2, 16, "destiny2mc:bracus_zahn")
    return s


def build_scorn_fanatic_lair() -> StructureBuilder:
    """29x19x29 Corrupted Dark Ether Sanctum guarded by Fikrul, the Fanatic."""
    s = StructureBuilder(29, 19, 29)
    s.fill(1, 0, 1, 27, 0, 27, "minecraft:mud_bricks")
    s.fill(2, 1, 2, 26, 1, 26, "minecraft:deepslate_tiles")
    s.fill(1, 2, 1, 27, 18, 27, "minecraft:air")

    # Four rusted copper Scorn Totem braziers around arena
    for tx, tz in [(5, 5), (23, 5), (5, 23), (23, 23)]:
        s.fill(tx - 1, 2, tz - 1, tx + 1, 3, tz + 1, "minecraft:exposed_cut_copper")
        s.fill(tx, 4, tz, tx, 9, tz, "minecraft:iron_bars")
        s.set(tx, 10, tz, "minecraft:netherrack")
        s.set(tx, 11, tz, "minecraft:soul_fire")
        s.set(tx, 6, tz, "minecraft:amethyst_block")

    # Tattered purple/yellow Baron canopy & Dark Ether Vault at North end
    s.hollow_box(9, 2, 3, 19, 7, 8, "minecraft:deepslate_bricks", floor="minecraft:polished_deepslate", roof="minecraft:purple_wool")
    s.fill(12, 2, 8, 16, 5, 8, "minecraft:air")
    s.fill(10, 8, 4, 18, 8, 7, "minecraft:yellow_terracotta")
    s.loot_chest(14, 2, 4, "destiny2mc:chests/boss_stronghold_cache", "south")
    s.loot_chest(11, 2, 4, "destiny2mc:chests/scorn_cache", "south")
    s.set(17, 2, 4, "destiny2mc:fallen_chest", {"facing": "south"})
    s.loot_barrel(11, 2, 6, "destiny2mc:chests/scorn_cache")

    s.add_boss(14, 2, 15, "destiny2mc:fikrul")
    return s
