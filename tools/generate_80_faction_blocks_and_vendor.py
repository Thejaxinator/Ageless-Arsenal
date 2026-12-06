#!/usr/bin/env python3
"""
PixelForge v1.0.0 — Ageless Arsenal 8.0 Themed Faction Blocks & Vanguard Bounty Terminal Generator
==================================================================================================
Generates:
  1. 12 Seamless 32x32 Faction Architecture & Biome Blocks (3 per faction: Fallen, Hive, Vex, Cabal)
  2. 3 Seamless/Directional 32x32 Vanguard Bounty Terminal Textures (side, top, bottom)
  3. Native .aseprite multi-layer source files in aseprite_sources/aseprite_v5/blocks_v5/
  4. Blockstates, Block Models, Item Models, Pickaxe Mineable Tags, Crafting Recipes,
     and Normalized Block Loot Tables (including cryptarch_decoder & Silk Touch emissive salvage drops).
  5. 2x2 Seamless Tile Contact Sheet for visual inspection & QA verification.
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

REPO = Path(__file__).resolve().parent.parent
SKILL_ROOT = Path("/working_dir/c_e18804fde0b18081/skills/user/pixel-art")
if SKILL_ROOT.exists():
    sys.path.insert(0, str(SKILL_ROOT))

from engine import SpriteDocument, hue_ramp, mix_color, hex_to_rgba
from engine.tileset import toroidal_value_noise, toroidal_voronoi
from engine.qa import audit_image
from engine.exporters import export_aseprite

ASSETS = REPO / "src/main/resources/assets/destiny2mc"
DATA = REPO / "src/main/resources/data/destiny2mc"
MC_DATA = REPO / "src/main/resources/data/minecraft"
BLOCK_TEX_DIR = ASSETS / "textures/block"
BLOCKSTATE_DIR = ASSETS / "blockstates"
BLOCK_MODEL_DIR = ASSETS / "models/block"
ITEM_MODEL_DIR = ASSETS / "models/item"
LOOT_BLOCK_DIR = DATA / "loot_table/blocks"
RECIPE_DIR = DATA / "recipe"
ASE_DIR = REPO / "aseprite_sources/aseprite_v5/blocks_v5"

for d in (BLOCK_TEX_DIR, BLOCKSTATE_DIR, BLOCK_MODEL_DIR, ITEM_MODEL_DIR, LOOT_BLOCK_DIR, RECIPE_DIR, ASE_DIR):
    d.mkdir(parents=True, exist_ok=True)


def write_json(path: Path, obj: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def new_block_doc() -> SpriteDocument:
    doc = SpriteDocument(32, 32, snap=False)
    doc.ensure_rig_layers(["00_base", "01_structure", "02_detail", "03_emissive"])
    return doc


# ==============================================================================
# 1. FALLEN BLOCKS (fallen_ketch_plating, fallen_splice_grate, fallen_ether_conduit)
# ==============================================================================

def build_fallen_ketch_plating() -> SpriteDocument:
    doc = new_block_doc()
    steel = hue_ramp("#3A4256", steps=5, hue_shift=16.0)
    dusk = hue_ramp("#59416B", steps=5, hue_shift=14.0)
    copper = hue_ramp("#9E6240", steps=4, hue_shift=14.0)
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=101)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            v = noise[y][x]
            c = steel[1] if v < 0.28 else (steel[2] if v < 0.76 else steel[3])
            doc.px(x, y, c)

    # Staggered riveted Ketch hull plates (seamless 16px rows with 16px horizontal offset)
    doc.use(layer="01_structure")
    for row in (0, 16):
        off = 0 if row == 0 else 8
        for y in range(row, row + 16):
            local_y = y - row
            for x in range(32):
                bx = (x + off) % 16
                if local_y == 0 or bx == 0:
                    doc.px(x, y, steel[0])
                elif local_y == 1 or bx == 1:
                    doc.px(x, y, steel[3] if noise[y][x] > 0.35 else steel[2])
                elif local_y == 15 or bx == 15:
                    doc.px(x, y, steel[1])
                elif 5 <= local_y <= 10 and 4 <= bx <= 11:
                    # House Dusk indigo inset stripe
                    doc.px(x, y, dusk[1] if local_y == 10 else (dusk[3] if local_y == 5 else dusk[2]))

    doc.use(layer="02_detail")
    for row in (0, 16):
        off = 0 if row == 0 else 8
        for base_x in (0, 16):
            for rx, ry in ((3, 3), (13, 3), (3, 13), (13, 13)):
                px_x = (base_x - off + rx) % 32
                px_y = (row + ry) % 32
                doc.px(px_x, px_y, copper[2])
                doc.px((px_x + 1) % 32, px_y, copper[0])
    return doc


def build_fallen_splice_grate() -> SpriteDocument:
    doc = new_block_doc()
    void_bg = hue_ramp("#1E2330", steps=4, hue_shift=14.0)
    iron = hue_ramp("#505A6E", steps=5, hue_shift=14.0)
    wire = hue_ramp("#B56A3B", steps=4, hue_shift=12.0)
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=102)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            doc.px(x, y, void_bg[0] if noise[y][x] < 0.5 else void_bg[1])

    # Underlying copper splice cables
    doc.use(layer="01_structure")
    for x in range(32):
        wy1 = (8 + int(round(math.sin(x * math.pi / 8.0) * 2))) % 32
        wy2 = (24 + int(round(math.cos(x * math.pi / 8.0) * 2))) % 32
        for dy, col in ((-1, wire[1]), (0, wire[2]), (1, wire[0])):
            doc.px(x, (wy1 + dy) % 32, col)
            doc.px(x, (wy2 + dy) % 32, col)

    # Seamless industrial diamond/orthogonal grate mesh + outer frame ribs
    doc.use(layer="02_detail")
    for y in range(32):
        for x in range(32):
            on_rib = (x in (7, 8, 23, 24)) or (y in (7, 8, 23, 24))
            on_mesh = ((x + y) % 8 in (0, 1)) or ((x - y) % 8 in (0, 1))
            if on_rib:
                is_hi = (x in (8, 24) and y not in (7, 23)) or (y in (8, 24) and x not in (7, 23))
                doc.px(x, y, iron[3] if is_hi else iron[1])
            elif on_mesh:
                doc.px(x, y, iron[2] if (x + y) % 2 == 0 else iron[1])
    return doc


def build_fallen_ether_conduit() -> SpriteDocument:
    doc = new_block_doc()
    hull = hue_ramp("#2E3548", steps=5, hue_shift=16.0)
    brass = hue_ramp("#9A6B42", steps=4, hue_shift=12.0)
    ether = ["#264B78", "#3B85B8", "#6CE0F5", "#DDFBFF"]
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=103)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            doc.px(x, y, hull[1] if noise[y][x] < 0.45 else hull[2])

    # Seamless top/bottom/left/right conduit housing + central pressurized Ether core
    doc.use(layer="01_structure")
    for y in range(32):
        for x in range(32):
            if x in (0, 31) or y in (0, 31):
                doc.px(x, y, hull[0])
            elif x in (1, 30) or y in (1, 30):
                doc.px(x, y, hull[3] if (x == 1 or y == 1) else hull[1])
            elif x in (6, 25) or y in (6, 25):
                doc.px(x, y, brass[2] if (x == 6 or y == 6) else brass[0])

    # Connecting 4-edge seamless Ether channels + glowing central core
    doc.use(layer="03_emissive")
    for y in range(32):
        for x in range(32):
            dist = math.hypot(x - 15.5, y - 15.5)
            in_channel = (13 <= x <= 18) or (13 <= y <= 18)
            if dist <= 7.2:
                if dist <= 2.6:
                    doc.px(x, y, ether[3])
                elif dist <= 4.8:
                    doc.px(x, y, ether[2])
                else:
                    doc.px(x, y, ether[1])
            elif in_channel:
                edge = (x in (13, 18)) or (y in (13, 18))
                doc.px(x, y, ether[0] if edge else ether[1])

    # Protective clasp bars over the channels
    doc.use(layer="02_detail")
    for c in (4, 27):
        doc.rect(12, c, 19, c + 1, brass[1])
        doc.rect(c, 12, c + 1, 19, brass[1])
    return doc


# ==============================================================================
# 2. HIVE BLOCKS (hive_chitin_stone, hive_runed_basalt, hive_soulfire_brazier)
# ==============================================================================

def build_hive_chitin_stone() -> SpriteDocument:
    doc = new_block_doc()
    bone = hue_ramp("#7D7766", steps=5, hue_shift=14.0, cool_target=210.0, warm_target=52.0)
    crevice = "#22241F"
    ed, cids = toroidal_voronoi(32, 32, cells=11, seed=201)
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=202)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            if ed[y][x] < 1.15:
                doc.px(x, y, crevice)
            elif ed[y][x] < 2.1:
                up = ed[(y - 1) % 32][x] < 1.15
                left = ed[y][(x - 1) % 32] < 1.15
                doc.px(x, y, bone[3] if (up or left) else bone[1])
            else:
                v = noise[y][x] + ((cids[y][x] % 3) - 1) * 0.12
                # Subtle horizontal calcified striation ribs inside Hive chitin
                if y % 4 == 0 and v > 0.42:
                    doc.px(x, y, bone[3])
                elif v < 0.34:
                    doc.px(x, y, bone[1])
                elif v < 0.74:
                    doc.px(x, y, bone[2])
                else:
                    doc.px(x, y, bone[3])
    return doc


def build_hive_runed_basalt() -> SpriteDocument:
    doc = new_block_doc()
    basalt = ["#151816", "#212522", "#2C312D", "#3B423D", "#4A524C"]
    scarlet = hue_ramp("#5E2B2E", steps=4, hue_shift=10.0)
    moss_glow = "#3C6E47"
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=203)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            v = noise[y][x]
            doc.px(x, y, basalt[1] if v < 0.35 else (basalt[2] if v < 0.78 else basalt[3]))

    # Seamless Gothic Hive masonry courses (16px tall blocks)
    doc.use(layer="01_structure")
    for row in (0, 16):
        off = 0 if row == 0 else 16
        for y in range(row, row + 16):
            ly = y - row
            for x in range(32):
                lx = (x + off) % 32
                if ly == 0 or lx in (0, 16):
                    doc.px(x, y, basalt[0])
                elif ly == 1 or lx in (1, 17):
                    doc.px(x, y, basalt[3])
                elif ly == 15 or lx in (15, 31):
                    doc.px(x, y, basalt[0])
                elif ly in (3, 12) and (3 <= (lx % 16) <= 13):
                    doc.px(x, y, scarlet[1])

    # Recessed arcane Hive glyphs inside each stone course
    doc.use(layer="02_detail")
    glyph_coords = [
        (6, 6), (7, 6), (8, 6), (9, 6), (7, 7), (8, 8), (6, 9), (9, 9), (7, 10), (8, 10),
    ]
    for row in (0, 16):
        off = 0 if row == 0 else 8
        for block_x in (0, 16):
            for gx, gy in glyph_coords:
                px_x = (block_x + off + gx) % 32
                px_y = (row + gy) % 32
                doc.px(px_x, px_y, moss_glow if (gx + gy) % 3 == 0 else basalt[0])
    return doc


def build_hive_soulfire_brazier() -> SpriteDocument:
    doc = new_block_doc()
    stone = hue_ramp("#262926", steps=5, hue_shift=12.0)
    bone = hue_ramp("#827B68", steps=4, hue_shift=12.0)
    soul = ["#1E5C3A", "#37A85A", "#7CF27E", "#E3FFD8"]
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=204)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            doc.px(x, y, stone[1] if noise[y][x] < 0.5 else stone[2])

    # Outer ossuary frame + 4 bone rib talons pointing inward
    doc.use(layer="01_structure")
    for y in range(32):
        for x in range(32):
            if x in (0, 31) or y in (0, 31):
                doc.px(x, y, stone[0])
            elif x in (1, 2, 29, 30) or y in (1, 2, 29, 30):
                doc.px(x, y, stone[3] if (x <= 2 and y <= 2) else stone[1])

    # Radiant Soulfire sigil well
    doc.use(layer="03_emissive")
    for y in range(5, 27):
        for x in range(5, 27):
            dist = math.hypot(x - 15.5, y - 15.5)
            diag = abs(x - 15.5) + abs(y - 15.5)
            if dist <= 9.5 or diag <= 12.0:
                if dist <= 3.2:
                    doc.px(x, y, soul[3])
                elif dist <= 6.2:
                    doc.px(x, y, soul[2])
                elif dist <= 8.4:
                    doc.px(x, y, soul[1])
                else:
                    doc.px(x, y, soul[0])

    # Chitinous rib cage bars clasping the soulfire core
    doc.use(layer="02_detail")
    for i in range(4, 11):
        for sx, sy in ((i, i), (31 - i, i), (i, 31 - i), (31 - i, 31 - i)):
            doc.px(sx, sy, bone[2])
            doc.px(sx, min(31, sy + 1), bone[0])
    # Three-eye Hive sigil dots in center
    doc.px(15, 13, stone[0])
    doc.px(13, 17, stone[0])
    doc.px(18, 17, stone[0])
    return doc


# ==============================================================================
# 3. VEX BLOCKS (vex_machined_stone, vex_brass_casing, vex_optic_core)
# ==============================================================================

def build_vex_machined_stone() -> SpriteDocument:
    doc = new_block_doc()
    obsidian = hue_ramp("#2A333D", steps=5, hue_shift=14.0, cool_target=215.0, warm_target=180.0)
    trace = "#49708A"
    trace_hi = "#7CC5DB"
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=301)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            v = noise[y][x]
            doc.px(x, y, obsidian[1] if v < 0.32 else (obsidian[2] if v < 0.78 else obsidian[3]))

    # Orthogonal Vex monolithic rectilinear subdivisions (guaranteed 4-edge wrap)
    doc.use(layer="01_structure")
    cuts_x = {0, 10, 22}
    cuts_y = {0, 12, 20}
    for y in range(32):
        for x in range(32):
            if x in cuts_x or y in cuts_y:
                doc.px(x, y, obsidian[0])
            elif ((x - 1) % 32) in cuts_x or ((y - 1) % 32) in cuts_y:
                doc.px(x, y, obsidian[3])

    # Crisp angular Vex circuit traces wrapping across edges
    doc.use(layer="02_detail")
    for x in range(32):
        y_line = 6 if x < 16 else 26
        doc.px(x, y_line, trace_hi if x % 8 == 4 else trace)
    for y in range(6, 27):
        doc.px(16, y, trace)
    for y in range(32):
        x_line = 5 if y < 12 else (27 if y < 24 else 5)
        doc.px(x_line, y, trace)
    doc.rect(4, 11, 6, 13, trace_hi, fill=False)
    doc.rect(26, 23, 28, 25, trace_hi, fill=False)
    return doc


def build_vex_brass_casing() -> SpriteDocument:
    doc = new_block_doc()
    brass = hue_ramp("#9E7B42", steps=5, hue_shift=16.0, cool_target=25.0, warm_target=55.0)
    patina = "#3D5E58"
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=302)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            # Brushed vertical Vex metallic sheen
            v = 0.65 * noise[y][x] + 0.35 * ((x * 3 + y) % 7) / 7.0
            doc.px(x, y, brass[1] if v < 0.32 else (brass[2] if v < 0.72 else brass[3]))

    doc.use(layer="01_structure")
    for y in range(32):
        for x in range(32):
            if x in (0, 16) or y in (0, 16):
                doc.px(x, y, brass[0])
            elif x in (1, 17) or y in (1, 17):
                doc.px(x, y, brass[4] if (x in (1, 17) and y in (1, 17)) else brass[3])
            elif x in (15, 31) or y in (15, 31):
                doc.px(x, y, brass[1])

    # Stepped geometric Vex inlays inside each 16x16 quadrant
    doc.use(layer="02_detail")
    for qy in (0, 16):
        for qx in (0, 16):
            doc.rect(qx + 4, qy + 4, qx + 11, qy + 11, brass[1], fill=False)
            doc.rect(qx + 5, qy + 5, qx + 10, qy + 10, patina, fill=False)
            doc.px(qx + 7, qy + 7, brass[4])
            doc.px(qx + 8, qy + 8, brass[4])
    return doc


def build_vex_optic_core() -> SpriteDocument:
    doc = new_block_doc()
    slate = hue_ramp("#242C36", steps=4, hue_shift=12.0)
    brass = hue_ramp("#A88346", steps=5, hue_shift=14.0)
    milk = ["#2E7A9E", "#63D2F2", "#BFF7FF", "#FFFFFF"]
    crimson = "#D9383A"

    doc.use(layer="00_base")
    doc.rect(0, 0, 31, 31, slate[1])
    doc.rect(0, 0, 31, 31, slate[0], fill=False)
    doc.rect(1, 1, 30, 30, slate[2], fill=False)

    # Octagonal Vex Brass aperture housing + 4 seamless edge conduits
    doc.use(layer="01_structure")
    for c in range(13, 19):
        doc.rect(c, 0, c, 31, brass[1])
        doc.rect(0, c, 31, c, brass[1])
    doc.polygon([(10, 4), (21, 4), (27, 10), (27, 21), (21, 27), (10, 27), (4, 21), (4, 10)], brass[2], fill=True)
    doc.polygon([(10, 4), (21, 4), (27, 10), (27, 21), (21, 27), (10, 27), (4, 21), (4, 10)], brass[0], fill=False)
    doc.polygon([(11, 6), (20, 6), (25, 11), (25, 20), (20, 25), (11, 25), (6, 20), (6, 11)], slate[0], fill=True)

    # Radiant Radiolarian / Goblin Optic Core
    doc.use(layer="03_emissive")
    for y in range(7, 25):
        for x in range(7, 25):
            dist = math.hypot(x - 15.5, y - 15.5)
            if dist <= 7.6:
                if dist <= 2.2:
                    doc.px(x, y, milk[3])
                elif dist <= 4.5:
                    doc.px(x, y, milk[2])
                elif dist <= 6.3:
                    doc.px(x, y, milk[1])
                else:
                    doc.px(x, y, milk[0])
    # Tiny crimson Vex reticle ticks
    for rx, ry in ((15, 8), (16, 8), (15, 23), (16, 23), (8, 15), (8, 16), (23, 15), (23, 16)):
        doc.px(rx, ry, crimson)
    return doc


# ==============================================================================
# 4. CABAL BLOCKS (cabal_imperial_plating, cabal_bastion_trim, cabal_thermal_vent)
# ==============================================================================

def build_cabal_imperial_plating() -> SpriteDocument:
    doc = new_block_doc()
    iron = hue_ramp("#363A42", steps=5, hue_shift=12.0)
    legion_red = hue_ramp("#9E2B2B", steps=4, hue_shift=12.0)
    gold = "#C99E44"
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=401)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            v = noise[y][x]
            doc.px(x, y, iron[1] if v < 0.35 else (iron[2] if v < 0.78 else iron[3]))

    # Heavy interlocking Cabal bunker armor slabs + Red Legion chevron band
    doc.use(layer="01_structure")
    for y in range(32):
        for x in range(32):
            if y in (0, 16) or x in (0, 31):
                doc.px(x, y, iron[0])
            elif y in (1, 17):
                doc.px(x, y, iron[3])
            elif y in (15, 31):
                doc.px(x, y, iron[0])
            # Diagonal Red Legion armor stripe across middle band
            chevron_y = 10 + (abs((x % 16) - 8) // 2)
            if chevron_y <= y <= chevron_y + 3:
                doc.px(x, y, legion_red[2] if y == chevron_y else legion_red[1])

    doc.use(layer="02_detail")
    for ry in (3, 13, 19, 29):
        for rx in (3, 11, 20, 28):
            doc.px(rx, ry, gold if ry == 3 else iron[4])
            doc.px(rx + 1, ry, iron[0])
    return doc


def build_cabal_bastion_trim() -> SpriteDocument:
    doc = new_block_doc()
    steel = hue_ramp("#474C56", steps=5, hue_shift=12.0)
    gold = hue_ramp("#B88E3D", steps=4, hue_shift=14.0)
    noise = toroidal_value_noise(32, 32, period_x=4, period_y=4, octaves=2, seed=402)

    doc.use(layer="00_base")
    for y in range(32):
        for x in range(32):
            doc.px(x, y, steel[1] if noise[y][x] < 0.4 else steel[2])

    # Fluted vertical Imperial pilasters + top/bottom gilded legion trim bands
    doc.use(layer="01_structure")
    for y in range(32):
        for x in range(32):
            if y in (0, 31):
                doc.px(x, y, steel[0])
            elif y in (1, 2, 29, 30):
                doc.px(x, y, gold[2] if y in (1, 29) else gold[1])
            elif y in (3, 28):
                doc.px(x, y, steel[0])
            else:
                col = x % 8
                if col == 0:
                    doc.px(x, y, steel[0])
                elif col in (1, 2):
                    doc.px(x, y, steel[3])
                elif col in (6, 7):
                    doc.px(x, y, steel[1])

    doc.use(layer="02_detail")
    for x in range(4, 32, 8):
        doc.rect(x - 1, 14, x + 1, 17, gold[2], fill=True)
        doc.px(x - 1, 14, gold[3])
    return doc


def build_cabal_thermal_vent() -> SpriteDocument:
    doc = new_block_doc()
    iron = hue_ramp("#2B2E36", steps=5, hue_shift=12.0)
    brass = hue_ramp("#9E7438", steps=4, hue_shift=12.0)
    heat = ["#6E1D1B", "#BD431E", "#F58B2A", "#FFE478"]

    doc.use(layer="00_base")
    doc.rect(0, 0, 31, 31, iron[1])

    # Heavy outer armored louver bezel
    doc.use(layer="01_structure")
    for i, c in ((0, iron[0]), (1, iron[3]), (2, iron[2]), (3, brass[1]), (4, iron[0])):
        doc.rect(i, i, 31 - i, 31 - i, c, fill=False)

    # Incandescent Cabal thruster/furnace louvers inside [5..26]
    doc.use(layer="03_emissive")
    for y in range(5, 27):
        slat = (y - 5) % 4
        for x in range(5, 27):
            dist_x = abs(x - 15.5) / 11.0
            if slat == 0:
                doc.px(x, y, iron[0])
            elif slat == 1:
                doc.px(x, y, iron[2])
            elif slat == 2:
                doc.px(x, y, heat[3] if dist_x < 0.45 else (heat[2] if dist_x < 0.8 else heat[1]))
            else:
                doc.px(x, y, heat[2] if dist_x < 0.5 else heat[0])

    # Vertical center & side structural support bars
    doc.use(layer="02_detail")
    for bx in (5, 15, 16, 26):
        doc.rect(bx, 4, bx, 27, iron[1] if bx in (15, 16) else brass[0])
    return doc


# ==============================================================================
# 5. VANGUARD BOUNTY BOARD / VENDOR TERMINAL (side, top, bottom)
# ==============================================================================

def build_vanguard_bounty_side() -> SpriteDocument:
    doc = new_block_doc()
    navy = hue_ramp("#212D3F", steps=5, hue_shift=14.0)
    orange = hue_ramp("#D96B27", steps=4, hue_shift=12.0)
    holo = ["#1A4D6E", "#3498C9", "#7EE8FF", "#E8FFFF"]

    doc.use(layer="00_base")
    doc.rect(0, 0, 31, 31, navy[1])
    doc.rect(0, 0, 31, 31, navy[0], fill=False)
    doc.rect(1, 1, 30, 30, navy[3], fill=False)

    # Top & bottom Vanguard orange-gold header/plinth + side chassis
    doc.use(layer="01_structure")
    doc.rect(2, 2, 29, 5, orange[2])
    doc.rect(2, 5, 29, 5, orange[0])
    doc.rect(2, 26, 29, 29, navy[2])
    doc.rect(3, 7, 28, 24, "#0E1621")

    # Illuminated Bounty Holo-Cards (2x2 grid of bounty contracts!)
    doc.use(layer="03_emissive")
    cards = [(5, 9, orange[2]), (17, 9, holo[2]), (5, 17, holo[2]), (17, 17, "#E5C247")]
    for cx, cy, badge in cards:
        doc.rect(cx, cy, cx + 9, cy + 5, holo[0])
        doc.rect(cx, cy, cx + 9, cy + 5, holo[1], fill=False)
        doc.rect(cx + 1, cy + 1, cx + 2, cy + 2, badge)
        doc.line(cx + 4, cy + 1, cx + 8, cy + 1, holo[3])
        doc.line(cx + 4, cy + 3, cx + 7, cy + 3, holo[2])

    # Vanguard V-chevron emblem at top header
    doc.use(layer="02_detail")
    for dy in range(3):
        doc.px(13 + dy, 2 + dy, "#FFF4E0")
        doc.px(18 - dy, 2 + dy, "#FFF4E0")
    return doc


def build_vanguard_bounty_top() -> SpriteDocument:
    doc = new_block_doc()
    navy = hue_ramp("#212D3F", steps=5, hue_shift=14.0)
    orange = hue_ramp("#D96B27", steps=4, hue_shift=12.0)
    holo = ["#24698F", "#6CE0F5", "#E6FFFF"]

    doc.use(layer="00_base")
    doc.rect(0, 0, 31, 31, navy[2])
    doc.rect(0, 0, 31, 31, navy[0], fill=False)
    doc.rect(2, 2, 29, 29, orange[1], fill=False)
    doc.rect(5, 5, 26, 26, navy[1])

    doc.use(layer="03_emissive")
    doc.circle(15, 15, 7, holo[0], fill=True)
    doc.circle(15, 15, 5, holo[1], fill=False)
    doc.circle(15, 15, 2, holo[2], fill=True)
    return doc


def build_vanguard_bounty_bottom() -> SpriteDocument:
    doc = new_block_doc()
    navy = hue_ramp("#1B2433", steps=4, hue_shift=10.0)
    doc.use(layer="00_base")
    doc.rect(0, 0, 31, 31, navy[1])
    doc.rect(0, 0, 31, 31, navy[0], fill=False)
    doc.rect(4, 4, 27, 27, navy[2], fill=False)
    return doc


# ==============================================================================
# BLOCK DEFINITIONS, LOOT TABLES, RECIPES, MODELS & CONTACT SHEET
# ==============================================================================

FACTION_BLOCKS = [
    # (block_id, display_name, builder_fn, emissive_salvage_or_none, craft_salvage, craft_base_item)
    ("fallen_ketch_plating", "Fallen Ketch Plating", build_fallen_ketch_plating, None, "destiny2mc:ether_induction_coil", "minecraft:COPPER_INGOT"),
    ("fallen_splice_grate", "Fallen Splice Grate", build_fallen_splice_grate, None, "destiny2mc:ether_induction_coil", "minecraft:IRON_INGOT"),
    ("fallen_ether_conduit", "Fallen Ether Conduit", build_fallen_ether_conduit, "destiny2mc:ether_induction_coil", "destiny2mc:ether_induction_coil", "minecraft:AMETHYST_SHARD"),

    ("hive_chitin_stone", "Hive Chitin Stone", build_hive_chitin_stone, None, "destiny2mc:runed_marrow", "minecraft:BONE_BLOCK"),
    ("hive_runed_basalt", "Hive Runed Basalt", build_hive_runed_basalt, None, "destiny2mc:runed_marrow", "minecraft:BLACKSTONE"),
    ("hive_soulfire_brazier", "Hive Soulfire Brazier", build_hive_soulfire_brazier, "destiny2mc:runed_marrow", "destiny2mc:runed_marrow", "minecraft:SOUL_LANTERN"),

    ("vex_machined_stone", "Vex Machined Stone", build_vex_machined_stone, None, "destiny2mc:conduit_lens", "minecraft:SMOOTH_STONE"),
    ("vex_brass_casing", "Vex Brass Casing", build_vex_brass_casing, None, "destiny2mc:conduit_lens", "minecraft:GOLD_INGOT"),
    ("vex_optic_core", "Vex Optic Core", build_vex_optic_core, "destiny2mc:conduit_lens", "destiny2mc:conduit_lens", "minecraft:QUARTZ"),

    ("cabal_imperial_plating", "Cabal Imperial Plating", build_cabal_imperial_plating, None, "destiny2mc:breech_seal", "minecraft:IRON_INGOT"),
    ("cabal_bastion_trim", "Cabal Bastion Trim", build_cabal_bastion_trim, None, "destiny2mc:breech_seal", "minecraft:GOLD_INGOT"),
    ("cabal_thermal_vent", "Cabal Thermal Vent", build_cabal_thermal_vent, "destiny2mc:breech_seal", "destiny2mc:breech_seal", "minecraft:MAGMA_BLOCK"),
]


def make_self_drop_loot(block_id: str) -> dict:
    return {
        "type": "minecraft:block",
        "pools": [
            {
                "rolls": 1.0,
                "bonus_rolls": 0.0,
                "entries": [{"type": "minecraft:item", "name": f"destiny2mc:{block_id}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }
        ],
    }


def make_emissive_salvage_loot(block_id: str, salvage_item: str) -> dict:
    """Drops the block itself with Silk Touch, or 1-2 normalized Faction Salvage when mined in the field!"""
    return {
        "type": "minecraft:block",
        "pools": [
            {
                "rolls": 1.0,
                "bonus_rolls": 0.0,
                "entries": [
                    {
                        "type": "minecraft:alternatives",
                        "children": [
                            {
                                "type": "minecraft:item",
                                "name": f"destiny2mc:{block_id}",
                                "conditions": [
                                    {
                                        "condition": "minecraft:match_tool",
                                        "predicate": {
                                            "predicates": {
                                                "minecraft:enchantments": [
                                                    {
                                                        "enchantments": "minecraft:silk_touch",
                                                        "levels": {"min": 1},
                                                    }
                                                ]
                                            }
                                        },
                                    }
                                ],
                            },
                            {
                                "type": "minecraft:item",
                                "name": salvage_item,
                                "functions": [
                                    {
                                        "function": "minecraft:set_count",
                                        "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0},
                                    },
                                    {"function": "minecraft:explosion_decay"},
                                ],
                            },
                        ],
                    }
                ],
            }
        ],
    }


def main() -> None:
    rendered_tiles: list[tuple[str, Image.Image]] = []

    # 1. Build 12 Faction Blocks
    for bid, dname, builder, emissive_salvage, craft_salvage, craft_base in FACTION_BLOCKS:
        doc = builder()
        comp = doc.composite()
        out_png = BLOCK_TEX_DIR / f"{bid}.png"
        comp.save(out_png, optimize=True)
        export_aseprite(doc, ASE_DIR / f"{bid}.aseprite")
        qa = audit_image(comp, max_colors=64, check_seamless=True)
        if qa["status"] != "pass":
            raise RuntimeError(f"PixelForge QA failed for {bid}: {qa}")
        rendered_tiles.append((bid, comp))

        # Blockstate, Block Model, Item Model
        write_json(BLOCKSTATE_DIR / f"{bid}.json", {
            "variants": {"": {"model": f"destiny2mc:block/{bid}"}}
        })
        write_json(BLOCK_MODEL_DIR / f"{bid}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"destiny2mc:block/{bid}"},
        })
        write_json(ITEM_MODEL_DIR / f"{bid}.json", {
            "parent": f"destiny2mc:block/{bid}"
        })

        # Normalized Block Loot Table
        if emissive_salvage is None:
            write_json(LOOT_BLOCK_DIR / f"{bid}.json", make_self_drop_loot(bid))
        else:
            write_json(LOOT_BLOCK_DIR / f"{bid}.json", make_emissive_salvage_loot(bid, emissive_salvage))

        # Clean Architecture Crafting Recipe (8 blocks per craft, zero Netherite!)
        base_id = craft_base.lower()
        write_json(RECIPE_DIR / f"{bid}.json", {
            "type": "minecraft:crafting_shaped",
            "category": "building",
            "pattern": [
                "BSB",
                "SFS",
                "BSB",
            ],
            "key": {
                "B": {"item": base_id},
                "S": {"item": "minecraft:stone" if "stone" in bid or "basalt" in bid else "minecraft: cobbled_deepslate".replace(" ", "")},
                "F": {"item": craft_salvage},
            },
            "result": {"id": f"destiny2mc:{bid}", "count": 8},
        })

    # 2. Build Vanguard Bounty Terminal (vanguard_bounty_board)
    for tex_name, fn in (
        ("vanguard_bounty_board", build_vanguard_bounty_side),
        ("vanguard_bounty_board_top", build_vanguard_bounty_top),
        ("vanguard_bounty_board_bottom", build_vanguard_bounty_bottom),
    ):
        doc = fn()
        comp = doc.composite()
        comp.save(BLOCK_TEX_DIR / f"{tex_name}.png", optimize=True)
        export_aseprite(doc, ASE_DIR / f"{tex_name}.aseprite")
        qa = audit_image(comp, max_colors=64)
        if qa["status"] != "pass":
            raise RuntimeError(f"PixelForge QA failed for {tex_name}: {qa}")
        if tex_name == "vanguard_bounty_board":
            rendered_tiles.append((tex_name, comp))

    write_json(BLOCKSTATE_DIR / "vanguard_bounty_board.json", {
        "variants": {"": {"model": "destiny2mc:block/vanguard_bounty_board"}}
    })
    write_json(BLOCK_MODEL_DIR / "vanguard_bounty_board.json", {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {
            "top": "destiny2mc:block/vanguard_bounty_board_top",
            "bottom": "destiny2mc:block/vanguard_bounty_board_bottom",
            "side": "destiny2mc:block/vanguard_bounty_board",
        },
    })
    write_json(ITEM_MODEL_DIR / "vanguard_bounty_board.json", {
        "parent": "destiny2mc:block/vanguard_bounty_board"
    })
    write_json(LOOT_BLOCK_DIR / "vanguard_bounty_board.json", make_self_drop_loot("vanguard_bounty_board"))
    write_json(LOOT_BLOCK_DIR / "cryptarch_decoder.json", make_self_drop_loot("cryptarch_decoder"))

    write_json(RECIPE_DIR / "vanguard_bounty_board.json", {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": [
            "ICI",
            "GAG",
            "III",
        ],
        "key": {
            "I": {"item": "minecraft:iron_ingot"},
            "C": {"item": "minecraft:copper_ingot"},
            "G": {"item": "minecraft:gold_ingot"},
            "A": {"item": "minecraft:amethyst_shard"},
        },
        "result": {"id": "destiny2mc:vanguard_bounty_board", "count": 1},
    })

    # 3. Update minecraft:mineable/pickaxe block tag
    pickaxe_path = MC_DATA / "tags/block/mineable/pickaxe.json"
    pickaxe_doc = json.loads(pickaxe_path.read_text(encoding="utf-8")) if pickaxe_path.exists() else {"replace": False, "values": []}
    vals = list(dict.fromkeys(pickaxe_doc.get("values", [])))
    for extra in [f"destiny2mc:{b[0]}" for b in FACTION_BLOCKS] + [
        "destiny2mc:cryptarch_decoder",
        "destiny2mc:vanguard_bounty_board",
    ]:
        if extra not in vals:
            vals.append(extra)
    pickaxe_doc["values"] = vals
    write_json(pickaxe_path, pickaxe_doc)

    # 4. Render 2x2 Seamless Tile Contact Sheet for Visual Inspection
    cols = 4
    rows = math.ceil(len(rendered_tiles) / cols)
    scale = 3  # 2x2 of 32x32 = 64x64 -> *3 = 192x192 per card!
    cell_px = 64 * scale
    pad = 16
    label_h = 22
    sheet_w = cols * cell_px + (cols + 1) * pad
    sheet_h = rows * (cell_px + label_h) + (rows + 1) * pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (20, 24, 32))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()

    for idx, (name, tile) in enumerate(rendered_tiles):
        r, c = divmod(idx, cols)
        ox = pad + c * (cell_px + pad)
        oy = pad + r * (cell_px + label_h + pad)
        draw.text((ox, oy + 4), f"{name} (2x2)", fill=(230, 236, 245), font=font)
        tiled = Image.new("RGBA", (64, 64))
        for ty in (0, 32):
            for tx in (0, 32):
                tiled.paste(tile, (tx, ty))
        up = tiled.resize((cell_px, cell_px), Image.Resampling.NEAREST)
        sheet.paste(up.convert("RGB"), (ox, oy + label_h))

    preview_out = Path("/working_dir/c_e18804fde0b18081/artifacts/file_generation/ttl=63d/intermediate/faction_blocks_preview.png")
    preview_out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(preview_out)
    print(f"Generated {len(FACTION_BLOCKS)} faction blocks + vanguard_bounty_board -> {preview_out.resolve()}")


if __name__ == "__main__":
    main()
