#!/usr/bin/env python3
"""
Custom 8.0 Sprite & Block Model Generator for Ageless Arsenal:
  1. 9 Destiny 2 custom 32x32 white-on-alpha vector HUD ability icons (supersampled via CairoSVG).
  2. 11 Warframe / Helminth 32x32 white-on-alpha 'REPLACE' placeholder badge sprites
     (marked intentionally for replacement with official Warframe icons later).
  3. 17 multi-tone shaded 16x16 pixel-art item sprites (dodecahedral engrams, isometric ammo
     crates, SIVA clusters/dust, Orokin & telemetry cores, maintenance toolkit, orbs, bio-gel).
  4. Stepped 3-tier Cryptarch Decoder block model + shaded side/top/bottom 16x16 textures.
"""
from __future__ import annotations

import io
import json
from pathlib import Path
import cairosvg
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[1]
ASSETS = REPO_ROOT / "src/main/resources/assets/destiny2mc"
ABILITY_DIR = ASSETS / "textures/gui/sprites/binder/ability"
ITEM_TEX_DIR = ASSETS / "textures/item"
BLOCK_TEX_DIR = ASSETS / "textures/block"
BLOCK_MODEL_DIR = ASSETS / "models/block"

# ==============================================================================
# 1. DESTINY 2 ABILITY & SUPER 32x32 WHITE-ON-ALPHA VECTOR GLYPHS (9)
# ==============================================================================
DESTINY_ABILITY_SVGS: dict[str, str] = {
    "golden_gun": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
      <path fill="#ffffff" d="M22 24 C24 17, 30 18, 29 11 C34 15, 36 20, 35 23 C39 17, 44 15, 43 7 C49 13, 50 19, 48 23 C52 19, 56 17, 56 12 C60 18, 59 25, 55 29 L22 29 Z"/>
      <rect x="33" y="27" width="24" height="7" rx="1.5" fill="#ffffff"/>
      <rect x="33" y="35.5" width="21" height="3.5" rx="1" fill="#ffffff"/>
      <rect x="20" y="26" width="12" height="12" rx="2" fill="none" stroke="#ffffff" stroke-width="3.5"/>
      <line x1="23" y1="30" x2="29" y2="30" stroke="#ffffff" stroke-width="2.5"/>
      <line x1="23" y1="34" x2="29" y2="34" stroke="#ffffff" stroke-width="2.5"/>
      <path fill="#ffffff" d="M14 25 L20 28 L18 32 Z"/>
      <path fill="#ffffff" d="M19 36 L23 38 L17 55 C16 57, 13 58, 9 57 C7 56, 7 54, 8 51 L14 35 Z"/>
      <path fill="none" stroke="#ffffff" stroke-width="2.8" d="M22 38 C22 44, 29 44, 29 38"/>
    </svg>""",
    "nova_bomb_cataclysm": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" fill="none" stroke="#ffffff" stroke-linecap="round">
      <circle cx="32" cy="32" r="7.5" stroke-width="4"/>
      <path stroke-width="4.2" d="M32 24.5 C42 22, 49 30, 46 41"/>
      <path stroke-width="4.2" d="M39.5 32 C42 42, 34 49, 23 46"/>
      <path stroke-width="4.2" d="M32 39.5 C22 42, 15 34, 18 23"/>
      <path stroke-width="4.2" d="M24.5 32 C22 22, 30 15, 41 18"/>
      <path stroke-width="2.8" d="M16 14 A25 25 0 0 1 50 16"/>
      <path stroke-width="2.8" d="M50 50 A25 25 0 0 1 14 48"/>
      <circle cx="52" cy="26" r="2.5" fill="#ffffff" stroke="none"/>
      <circle cx="12" cy="38" r="2.5" fill="#ffffff" stroke="none"/>
    </svg>""",
    "thundercrash": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
      <path fill="#ffffff" d="M57 7 L34 26 L38 28 L25 39 L30 40 L16 51 C12 54, 9 52, 12 47 L23 34 L27 38 L37 25 L41 28 Z"/>
      <path fill="none" stroke="#ffffff" stroke-width="3.6" stroke-linejoin="round" d="M16 37 L10 46 L14 54 L23 51 L31 44"/>
      <polyline fill="none" stroke="#ffffff" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" points="35,11 26,21 30,23 20,33"/>
      <polyline fill="none" stroke="#ffffff" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" points="53,28 43,38 47,40 36,50"/>
    </svg>""",
    "well_of_radiance": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
      <circle cx="32" cy="34" r="13" fill="none" stroke="#ffffff" stroke-width="3.5"/>
      <polygon fill="#ffffff" points="30,7 34,7 34,19 42,21 42,24.5 35,24.5 35,51 32,59 29,51 29,24.5 22,24.5 22,21 30,19"/>
      <g stroke="#ffffff" stroke-width="2.5" stroke-linecap="round">
        <line x1="6" y1="34" x2="15" y2="34"/>
        <line x1="49" y1="34" x2="58" y2="34"/>
        <line x1="12" y1="20" x2="18" y2="25"/>
        <line x1="52" y1="20" x2="46" y2="25"/>
        <line x1="12" y1="48" x2="18" y2="43"/>
        <line x1="52" y1="48" x2="46" y2="43"/>
        <line x1="20" y1="12" x2="24" y2="18"/>
        <line x1="44" y1="12" x2="40" y2="18"/>
      </g>
    </svg>""",
    "strand_grapple": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" fill="none" stroke="#ffffff" stroke-linecap="round" stroke-linejoin="round">
      <path fill="#ffffff" stroke="none" d="M32 7 L45 18 L43 26 L38 20 L35 22 L35 31 L29 31 L29 22 L26 20 L21 26 L19 18 Z"/>
      <circle cx="32" cy="34" r="3.5" stroke-width="3"/>
      <path stroke-width="3.8" d="M32 37.5 C32 46, 18 48, 19 37 C20 27, 46 29, 46 42 C46 53, 25 55, 28 58"/>
      <path stroke-width="2.6" d="M16 32 C12 40, 15 51, 24 54"/>
      <path stroke-width="2.6" d="M48 32 C52 40, 49 51, 40 54"/>
    </svg>""",
    "ward_of_dawn": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" fill="none" stroke="#ffffff" stroke-linecap="round" stroke-linejoin="round">
      <path stroke-width="4.2" d="M9 48 A23 23 0 0 1 55 48 Z"/>
      <path stroke-width="2.6" d="M32 25 L32 48"/>
      <path stroke-width="2.6" d="M32 25 L18 48"/>
      <path stroke-width="2.6" d="M32 25 L46 48"/>
      <path stroke-width="2.6" d="M13 37 L51 37"/>
      <rect x="6" y="52" width="52" height="4.5" rx="2" fill="#ffffff" stroke="none"/>
    </svg>""",
    "song_of_flame": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
      <polygon fill="#ffffff" points="32,12 37,26 50,31 37,36 32,52 27,36 14,31 27,26"/>
      <path fill="#ffffff" d="M22 47 C11 41, 7 28, 12 15 C14 24, 19 28, 23 31 C17 34, 18 41, 22 47 Z"/>
      <path fill="#ffffff" d="M42 47 C53 41, 57 28, 52 15 C50 24, 45 28, 41 31 C47 34, 46 41, 42 47 Z"/>
      <circle cx="32" cy="8" r="2.5" fill="#ffffff"/>
    </svg>""",
    "thermite_grenade": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" fill="#ffffff">
      <rect x="8" y="49" width="48" height="6" rx="2.5"/>
      <path d="M13 45 C12 32, 20 27, 18 16 C26 22, 28 32, 24 45 Z"/>
      <path d="M27 45 C26 27, 37 20, 34 7 C45 17, 46 29, 39 45 Z"/>
      <path d="M41 45 C42 33, 50 28, 49 18 C56 24, 57 34, 52 45 Z"/>
    </svg>""",
    "acrobats_dodge": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" fill="none" stroke="#ffffff" stroke-linecap="round" stroke-linejoin="round">
      <path d="M10 46 A22 22 0 1 1 52 37" stroke-width="5.2"/>
      <polygon points="52,48 60,33 43,35" fill="#ffffff" stroke="none"/>
      <polygon points="32,16 36,26 46,30 36,34 32,44 28,34 18,30 28,26" fill="#ffffff" stroke="none"/>
      <rect x="16" y="53" width="32" height="4" rx="2" fill="#ffffff" stroke="none"/>
    </svg>""",
}

# ==============================================================================
# 2. WARFRAME / HELMINTH 8.0 ABILITIES -> INTENTIONAL 'REPLACE' BADGE (11)
# ==============================================================================
WARFRAME_REPLACE_IDS: list[str] = [
    "larva",
    "ensnare",
    "slash_dash",
    "tempest_barrage",
    "viral_plume",
    "roar",
    "gloom",
    "pillage",
    "exalted_blade",
    "peacemaker",
    "molecular_prime",
]

FONT_3X5: dict[str, list[str]] = {
    "R": ["110", "101", "110", "101", "101"],
    "E": ["111", "100", "110", "100", "111"],
    "P": ["110", "101", "110", "100", "100"],
    "L": ["100", "100", "100", "100", "111"],
    "A": ["010", "101", "111", "101", "101"],
    "C": ["011", "100", "100", "100", "011"],
}


def build_replace_badge_sprite() -> Image.Image:
    """Crisp 32x32 pure-white-on-alpha 'REPLACE' placeholder badge for 8.0 Warframe abilities."""
    im = Image.new("RGBA", (32, 32), (255, 255, 255, 0))
    px = im.load()
    W_FULL = (255, 255, 255, 255)
    W_SOFT = (255, 255, 255, 190)

    # Even-aligned 2px corner brackets so 16x16 nearest-neighbor sampling stays razor-sharp
    for d in range(8):
        for t in range(2):
            for cx, cy, sx, sy in ((2, 2, 1, 1), (29, 2, -1, 1), (2, 29, 1, -1), (29, 29, -1, -1)):
                px[cx + sx * d, cy + sy * t] = W_FULL
                px[cx + sx * t, cy + sy * d] = W_FULL

    # Dashed top/bottom frame ticks
    for x in (13, 14, 17, 18):
        for y in (2, 3, 28, 29):
            px[x, y] = W_SOFT

    # Upper centered swap-placeholder diamond + opposing arrows (y=6..14)
    swap_art = [
        "....####....",
        "..##....##..",
        ".######...#.",
        "....##....#.",
        ".#....##....",
        ".#...######.",
        "..##....##..",
        "....####....",
    ]
    for ry, row in enumerate(swap_art):
        for rx, ch in enumerate(row):
            if ch == "#":
                px[10 + rx, 6 + ry] = W_FULL

    # Thin divider rule at y=16
    for x in range(4, 28):
        if x % 2 == 0:
            px[x, 16] = W_SOFT

    # Crisp 3x5 pixel-perfect 'REPLACE' label across y=19..23 (27px wide -> x=3..29)
    word = "REPLACE"
    cx = 3
    for ch in word:
        glyph = FONT_3X5[ch]
        for gy, grow in enumerate(glyph):
            for gx, bit in enumerate(grow):
                if bit == "1":
                    px[cx + gx, 19 + gy] = W_FULL
        cx += 4
    return im


def rasterize_svg_white_32(svg_text: str, size: int = 32, pad: int = 2) -> Image.Image:
    png_bytes = cairosvg.svg2png(bytestring=svg_text.encode("utf-8"), output_width=128, output_height=128)
    img = Image.open(io.BytesIO(png_bytes)).convert("RGBA")
    _, _, _, alpha = img.split()
    bbox = alpha.getbbox()
    if bbox:
        alpha = alpha.crop(bbox)
    inner = size - 2 * pad
    scale = min(inner / max(1, alpha.width), inner / max(1, alpha.height))
    nw, nh = max(1, round(alpha.width * scale)), max(1, round(alpha.height * scale))
    resized = alpha.resize((nw, nh), Image.Resampling.LANCZOS)

    rpx = resized.load()
    for y in range(nh):
        for x in range(nw):
            rpx[x, y] = 0 if rpx[x, y] < 22 else min(255, int(rpx[x, y] * 1.18))

    out = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    patch = Image.new("RGBA", (nw, nh), (255, 255, 255, 255))
    patch.putalpha(resized)
    out.paste(patch, ((size - nw) // 2, (size - nh) // 2), patch)
    return out


# ==============================================================================
# 3. 16x16 MULTI-TONE SHADED PIXEL-ART PROGRESSION & SIVA ITEM SPRITES (17)
# ==============================================================================
OUTLINE = (16, 20, 30, 255)

ENGRAM_16 = [
    ".....aOOOOa.....",
    "...aOOHHHHOOa...",
    "..aOHHRRRRMMOa..",
    ".aOLRGGGGGGMROa.",
    "aOLRGCCCCCCGRMOa",
    "aOLGCWWWWWWCGMOa",
    "OLRGCWWWWWWCGMMO",
    "ORRRCCWWWWCCMRRO",
    "OSSSRCCCCCCMDDDO",
    "OLSSSRGGGGMDDDDO",
    "aOSSSSRGGMDDDDOa",
    "aOSSSSSRMDDDDDOa",
    ".aOSSSSRMDDDDOa.",
    "..aOOSSRMDDOOa..",
    "....aOOOOOOa....",
    "......aaaa......",
]

PRIMARY_AMMO_16 = [
    ".....OOOOOO.....",
    "...OOBBHHBBOO...",
    ".OOBBHHHHHHBBOO.",
    "OBKHHHHHHHHHHKBO",
    "OBBHHLLLLLLHHBBO",
    "OKOOOOOOOOOOOOKO",
    "OSMMLLLLLLLLMMDO",
    "OTTTLLOOOOLLTTTO",
    "OtttTTWWWWTTtttO",
    "OTTTLLOOOOLLTTTO",
    "OSSSLLLLLLLLMMDO",
    "OBKSSSSMMMMMMKBO",
    ".OOBBSSSSMMBBOO.",
    "...OOBBSSBBOO...",
    ".....OOOOOO.....",
    "................",
]

SPECIAL_AMMO_16 = [
    ".....OOOOOO.....",
    "...OOBBHHBBOO...",
    ".OOBbHHHHHHbBOO.",
    "OBbHHHHHHHHHHbBO",
    "OBBHHLLLLLLHHBBO",
    "ObOOOOOOOOOOOObO",
    "OSLLLMMMMMMMMMDO",
    "OSLLOOOOOOOOOMDO",
    "OSLLOGGGWWGGOMDO",
    "OSLLOGGWWGGGOMDO",
    "OSLLOOOOOOOOOMDO",
    "OBbSSSMMMMMMMbBO",
    ".OOBbSSSSMMbBOO.",
    "...OOBBSSBBOO...",
    ".....OOOOOO.....",
    "................",
]

HEAVY_AMMO_16 = [
    ".....OOOOOO.....",
    "...OOHHRRHHOO...",
    ".OOHHRRLLRRHHOO.",
    "OHHHHRRLLRRHHHHO",
    "OLLLLRRLLRRLLLLO",
    "OOOOOOOOOOOOOOOO",
    "ORRRRRRRRRRRRRRO",
    "OrrOOOOOOOOOOrrO",
    "OSMRrMMYYMMrRMDO",
    "OSMRrMYYyYMrRMDO",
    "OSMRrMMyyMMrRMDO",
    "OSSRrSSSSMMrRDDO",
    ".OORrSSSSMMrROO.",
    "...OORRSSMROO...",
    ".....OOOOOO.....",
    "................",
]

DORMANT_SIVA_CLUSTER_16 = [
    ".......OO.......",
    "..o...OHMO...o..",
    ".....OHHMMO.....",
    "....OHHWWMMO....",
    ".o.OHHHWMMKDO.o.",
    "..OHHHOOOOKKDO..",
    ".OHHOKKKKKKODDO.",
    "OHHWOKKWWKKODDDO",
    "OMMMOOOOOOOOODDO",
    ".OOKMMHHHHMMDDO.",
    "..OKKMMHHMMDDO..",
    ".o.OOKKMMDDKO.o.",
    "....OOKMMDDO....",
    ".....OOKDDO.....",
    "..o...OOOO...o..",
    ".......OO.......",
]

SIVA_PARTICULATE_16 = [
    "......OO........",
    "..o..OHMO.......",
    "....OHWMMO..o...",
    "....OKKDDO......",
    ".....OOOO..OO...",
    "..........OHMO..",
    "..OO.....OHWMMO.",
    ".OHMO....OKKDDO.",
    "OHWMMO....OOOO..",
    "OKKDDO..........",
    ".OOOO...OO...o..",
    ".......OHMO.....",
    "..o...OHWMMO....",
    "......OKKDDO....",
    ".......OOOO.....",
    "................",
]

DIAMOND_CORE_16 = [
    ".......OO.......",
    "......OHMO......",
    ".....OHHLMO.....",
    "....OHHOOLMO....",
    "...OHHOKKOLMO...",
    "..OHHOKGGKOLMO..",
    ".OHHOKGWWGKOLMO.",
    "OHHLKGCWWCGKMDDO",
    "OSSLKGCWWCGKMDDO",
    ".OSSOOKWWKOODDO.",
    "..OSSOKGGKODDO..",
    "...OSSOKKODDO...",
    "....OSSOODDO....",
    ".....OSSDDO.....",
    "......OSDO......",
    ".......OO.......",
]

FOUNDRY_CALIBRATION_16 = [
    "..OOOOOOOOOOOO..",
    ".OHHHHHHHHHHHHO.",
    "OHLLLLLLLLLLLLMO",
    "OHLOOOOOOOOOOMDO",
    "OHLOGGCCCCGGOMDO",
    "OMLOGCWGGWCGOMDO",
    "OMLOGGWWWWGGOMDO",
    "OMLOGCWGGWCGOMDO",
    "OMLOGGGCCGGGOMDO",
    "OSSOOOOOOOOOODDO",
    "OSSMMMMMMMMMMDDO",
    ".OOOOOOOOOOOOOO.",
    "..OPpOPpOPpOPp..",
    "..OOOOOOOOOOOO..",
    "................",
    "................",
]

MUNITION_CORE_16 = [
    "....OOOOOOOO....",
    "...OHHLLLLMMO...",
    "..OHBBBBBBBBMO..",
    "..OOOOOOOOOOOO..",
    ".OSMMGGGGGGMMDO.",
    ".OSMGCWWWWCGMDO.",
    ".OSMGWWWWWWGMDO.",
    ".OSOOOOOOOOOODO.",
    ".OSMGWWWWWWGMDO.",
    ".OSMGCWWWWCGMDO.",
    ".OSMMGGGGGGMMDO.",
    "..OOOOOOOOOOOO..",
    "..OSbbbbbbbbDO..",
    "...OSSSSDDDDO...",
    "....OOOOOOOO....",
    "................",
]

MAINTENANCE_KIT_16 = [
    "................",
    ".....OOOOOO.....",
    "....OHLLLLHO....",
    "....OMO..OMO....",
    ".OOOOOOOOOOOOOO.",
    "OHHRHHHHHHHHHRHO",
    "OLLRLLLLLLLLRLLO",
    "OOOOOOOOOOOOOOOO",
    "OMMrWWMMMMWWrMDO",
    "OMMrOOMMMMOOrMDO",
    "OSSRCCCCCCCCrDDO",
    "OSSRCCOOOOCCrDDO",
    "OSSRSSSSSSSSrDDO",
    "OBBSSSSSSSSSSDDO",
    ".OOOOOOOOOOOOOO.",
    "................",
]

VOID_TRACE_16 = [
    ".......aa.......",
    "......aOOa..a...",
    ".....aOHMO......",
    "....aOHHGMOa....",
    "...aOHGGCGGMO...",
    "..aOHGCWWCCGMO..",
    "..OHGCWWWWCGDMO.",
    ".aOMGCWWWWCGDDO.",
    ".aOMGCCWWCCGDDOa",
    "..OMMGGGGGGDDDOa",
    "..aOMMMMMDDDDDO.",
    "...aOODDDDDDOOa.",
    "..a...OOOOOO....",
    ".......aOOa.....",
    "........aa......",
    "................",
]

ENERGY_ORB_16 = [
    ".....aaaaaa.....",
    "...aaOOOOOOaa...",
    "..aOOHHHHHHOOa..",
    ".aOHHGGWWGGHHOa.",
    ".OHGGCCWWCCGGMO.",
    "aOHGCWWWWWWCGMOa",
    "OHGWWWWWWWWWWGMO",
    "OHGWWWWWWWWWWGMO",
    "OMGCWWWWWWWWCDMO",
    "aOMGCWWWWWWCDDOa",
    ".OMGGCCWWCCDDDO.",
    ".aOMMGGWWGGDDOa.",
    "..aOOMMMMMDOOa..",
    "...aaOOOOOOaa...",
    ".....aaaaaa.....",
    "................",
]

FACTION_BIO_GEL_16 = [
    ".....OOOOOO.....",
    "....OBLLLLBO....",
    "...OOOOOOOOOO...",
    "...OLWGGGGMMO...",
    "..OOLWGCWWGMMO..",
    "..OLWWGCCCGMMO..",
    "..OLWGGCCWWGMO..",
    "..OLWGGGGCCGMO..",
    "..OLWWGCWWCGDO..",
    "..OLWGGCCCCGDO..",
    "..OOLGGGGGGDDO..",
    "...OOOOOOOOOO...",
    "...OBSSSSSSBO...",
    "....OOOOOOOO....",
    "................",
    "................",
]


def rgba(hex_code: str, alpha: int = 255) -> tuple[int, int, int, int]:
    return (int(hex_code[0:2], 16), int(hex_code[2:4], 16), int(hex_code[4:6], 16), alpha)


ITEM_ART_SPECS: dict[str, tuple[list[str], dict[str, tuple[int, int, int, int]]]] = {
    "uncommon_engram": (ENGRAM_16, {
        "a": rgba("2ee675", 72), "H": rgba("3ef081"), "R": rgba("b0ffd0"), "L": rgba("24bf60"),
        "M": rgba("188c44"), "S": rgba("126632"), "D": rgba("0b4220"),
        "G": rgba("29db6e"), "C": rgba("6effa3"), "W": rgba("dcffe8"),
    }),
    "rare_engram": (ENGRAM_16, {
        "a": rgba("38a8ff", 72), "H": rgba("47b5ff"), "R": rgba("bae6ff"), "L": rgba("2685e6"),
        "M": rgba("195eb8"), "S": rgba("124185"), "D": rgba("0b2859"),
        "G": rgba("2ea3ff"), "C": rgba("75dcff"), "W": rgba("e6fbff"),
    }),
    "legendary_engram": (ENGRAM_16, {
        "a": rgba("b547ff", 76), "H": rgba("bf52ff"), "R": rgba("edbfff"), "L": rgba("8f2ed9"),
        "M": rgba("681ca8"), "S": rgba("49127a"), "D": rgba("2d0a4f"),
        "G": rgba("b842ff"), "C": rgba("eb8cff"), "W": rgba("fcebff"),
    }),
    "exotic_engram": (ENGRAM_16, {
        "a": rgba("ffbe2e", 82), "H": rgba("ffd247"), "R": rgba("fff5bf"), "L": rgba("eb9e1e"),
        "M": rgba("bf7313"), "S": rgba("8f500d"), "D": rgba("5c3007"),
        "G": rgba("ffbf29"), "C": rgba("ffe875"), "W": rgba("ffffff"),
    }),
    "primary_ammo": (PRIMARY_AMMO_16, {
        "H": rgba("e2e8f0"), "L": rgba("bdcad9"), "M": rgba("8c9bb0"), "S": rgba("64748b"),
        "D": rgba("475569"), "B": rgba("4b5563"), "K": rgba("27303d"),
        "T": rgba("786c58"), "t": rgba("574d3d"), "W": rgba("f8fafc"),
    }),
    "special_ammo": (SPECIAL_AMMO_16, {
        "H": rgba("3ce680"), "L": rgba("24bf62"), "M": rgba("18944a"), "S": rgba("116e36"),
        "D": rgba("0b4a24"), "B": rgba("dea03c"), "b": rgba("96651b"),
        "G": rgba("145930"), "W": rgba("d6ffe6"),
    }),
    "heavy_ammo": (HEAVY_AMMO_16, {
        "H": rgba("a663ff"), "L": rgba("843de0"), "M": rgba("6426ba"), "S": rgba("48198c"),
        "D": rgba("2e0f5e"), "R": rgba("6e6794"), "r": rgba("453f63"),
        "Y": rgba("ffb72b"), "y": rgba("b85d14"),
    }),
    "dormant_siva_cluster": (DORMANT_SIVA_CLUSTER_16, {
        "o": rgba("eb2838"), "H": rgba("ff3b4b"), "W": rgba("ff8c96"), "M": rgba("c91829"),
        "D": rgba("7a0d18"), "K": rgba("24161c"),
    }),
    "siva_particulate": (SIVA_PARTICULATE_16, {
        "o": rgba("f02e3e"), "H": rgba("ff4554"), "W": rgba("ff9ea6"), "M": rgba("c4192a"),
        "D": rgba("750e18"), "K": rgba("26171d"),
    }),
    "polarization_core": (DIAMOND_CORE_16, {
        "H": rgba("ffe57f"), "L": rgba("f2bf49"), "M": rgba("c98f24"), "S": rgba("9e6b17"),
        "D": rgba("6e460d"), "K": rgba("2e2318"),
        "G": rgba("42d9f5"), "C": rgba("a6f7ff"), "W": rgba("ffffff"),
    }),
    "telemetry_core": (DIAMOND_CORE_16, {
        "H": rgba("eef4fc"), "L": rgba("c5d4e8"), "M": rgba("8ea2bd"), "S": rgba("647894"),
        "D": rgba("425269"), "K": rgba("222c3b"),
        "G": rgba("38ccf0"), "C": rgba("9ef5ff"), "W": rgba("ffffff"),
    }),
    "foundry_calibration_data": (FOUNDRY_CALIBRATION_16, {
        "H": rgba("738aa6"), "L": rgba("4f647d"), "M": rgba("374759"), "S": rgba("273342"),
        "D": rgba("1c2530"), "P": rgba("f5c249"), "p": rgba("ad7c1d"),
        "G": rgba("1d5e7a"), "C": rgba("38d6f5"), "W": rgba("c4fbff"),
    }),
    "munition_core": (MUNITION_CORE_16, {
        "H": rgba("ffd975"), "L": rgba("e0a438"), "B": rgba("b87b1e"), "b": rgba("855411"),
        "M": rgba("4a5261"), "S": rgba("343b47"), "D": rgba("222730"),
        "G": rgba("d94814"), "C": rgba("ff9429"), "W": rgba("fff3b8"),
    }),
    "maintenance_kit": (MAINTENANCE_KIT_16, {
        "H": rgba("9aa8ba"), "L": rgba("738296"), "M": rgba("526073"), "S": rgba("3b4654"),
        "D": rgba("28303b"), "B": rgba("64748b"),
        "R": rgba("e03838"), "r": rgba("9e2020"), "W": rgba("e2e8f0"), "C": rgba("cbd5e1"),
    }),
    "void_trace": (VOID_TRACE_16, {
        "a": rgba("9d4edd", 78), "H": rgba("c77dff"), "M": rgba("8b2fc9"), "D": rgba("481273"),
        "G": rgba("a84cff"), "C": rgba("e5b3ff"), "W": rgba("ffffff"),
    }),
    "energy_orb": (ENERGY_ORB_16, {
        "a": rgba("5ce1ff", 85), "H": rgba("99f0ff"), "M": rgba("3bb4f2"), "D": rgba("1d5e96"),
        "G": rgba("5cd6ff"), "C": rgba("ccf9ff"), "W": rgba("ffffff"),
    }),
    "faction_bio_gel": (FACTION_BIO_GEL_16, {
        "L": rgba("94a3b8"), "B": rgba("64748b"), "S": rgba("475569"),
        "M": rgba("1b8546"), "D": rgba("10542c"),
        "G": rgba("2dd46f"), "C": rgba("7affad"), "W": rgba("e6ffef"),
    }),
}


def paint_grid_16(name: str, grid: list[str], palette: dict[str, tuple[int, int, int, int]]) -> Image.Image:
    assert len(grid) == 16 and all(len(r) == 16 for r in grid), f"Invalid 16x16 grid for {name}"
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    cmap = {"O": OUTLINE, **palette}
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = cmap[ch]
    return im


# ==============================================================================
# 4. STEPPED 3-TIER CRYPTARCH DECODER BLOCK TEXTURES & MODEL
# ==============================================================================
CRYPTARCH_SIDE_16 = [
    "OOOOOOOOOOOOOOOO",
    "OPPPPPPPPPPPPPPO",
    "OHHHHHLLLLMMMMDO",
    "OHLOOOOOOOOOOMDO",
    "OHLOGGGGGGGGOMDO",
    "OMLOGpCCCCpGOMDO",
    "OMLOGCWGGWCGOMDO",
    "OMLOGCWWWWCGOMDO",
    "OMLOGCWGGWCGOMDO",
    "OMLOGpCCCCpGOMDO",
    "OSSOGGGGGGGGODDO",
    "OSSOOOOOOOOOODDO",
    "OSSSSSMMMMMMDDDO",
    "OOOOOOOOOOOOOOOO",
    "OPpppPPPPPPpppPO",
    "OOOOOOOOOOOOOOOO",
]

CRYPTARCH_TOP_16 = [
    "OOOOOOOOOOOOOOOO",
    "OPPPPPPPPPPPPPPO",
    "OPHLLLLLLLLLLMPO",
    "OPLOOOOOOOOOOMPO",
    "OPLOOGGGGGGOOMPO",
    "OPLOGCCCCCCGOMPO",
    "OPLOGCWWWWCGOMPO",
    "OPLOGCWWWWCGOMPO",
    "OPLOGCWWWWCGOMPO",
    "OPLOGCWWWWCGOMPO",
    "OPSOGCCCCCCGODPO",
    "OPSOOGGGGGGOODPO",
    "OPSOOOOOOOOOODPO",
    "OPSSSSMMMMMMMDPO",
    "OPppppppppppppPO",
    "OOOOOOOOOOOOOOOO",
]

CRYPTARCH_BOTTOM_16 = [
    "OOOOOOOOOOOOOOOO",
    "OSSSSSSSSSSSSSDO",
    "OSMMMMMMMMMMMMDO",
    "OSMOOPPPPPPOOMDO",
    "OSMOPSSSSSSPOMDO",
    "OSMOPSMMMMSPOMDO",
    "OSMOPSMDDMSPOMDO",
    "OSMOPSMDDMSPOMDO",
    "OSMOPSMDDMSPOMDO",
    "OSMOPSMDDMSPOMDO",
    "OSMOPSMMMMSPOMDO",
    "OSMOPSSSSSSPOMDO",
    "OSMOOPPPPPPOOMDO",
    "OSDDDDDDDDDDDDDO",
    "ODDDDDDDDDDDDDDO",
    "OOOOOOOOOOOOOOOO",
]

CRYPTARCH_PALETTE = {
    "P": rgba("eab308"), "p": rgba("a16207"),
    "H": rgba("5b4b7a"), "L": rgba("453861"), "M": rgba("33294a"),
    "S": rgba("241d36"), "D": rgba("171224"),
    "G": rgba("6d28d9"), "C": rgba("a855f7"), "W": rgba("fef08a"),
}

CRYPTARCH_BLOCK_MODEL = {
    "parent": "minecraft:block/block",
    "textures": {
        "particle": "destiny2mc:block/cryptarch_decoder",
        "side": "destiny2mc:block/cryptarch_decoder",
        "top": "destiny2mc:block/cryptarch_decoder_top",
        "bottom": "destiny2mc:block/cryptarch_decoder_bottom",
    },
    "elements": [
        {
            "from": [1, 0, 1],
            "to": [15, 3, 15],
            "faces": {
                "down": {"texture": "#bottom", "cullface": "down"},
                "up": {"texture": "#top"},
                "north": {"texture": "#side"},
                "south": {"texture": "#side"},
                "west": {"texture": "#side"},
                "east": {"texture": "#side"},
            },
        },
        {
            "from": [2, 3, 2],
            "to": [14, 11, 14],
            "faces": {
                "north": {"texture": "#side"},
                "south": {"texture": "#side"},
                "west": {"texture": "#side"},
                "east": {"texture": "#side"},
            },
        },
        {
            "from": [0, 11, 0],
            "to": [16, 15, 16],
            "faces": {
                "down": {"texture": "#bottom"},
                "up": {"texture": "#top"},
                "north": {"texture": "#side"},
                "south": {"texture": "#side"},
                "west": {"texture": "#side"},
                "east": {"texture": "#side"},
            },
        },
    ],
}


def main() -> None:
    ABILITY_DIR.mkdir(parents=True, exist_ok=True)
    ITEM_TEX_DIR.mkdir(parents=True, exist_ok=True)
    BLOCK_TEX_DIR.mkdir(parents=True, exist_ok=True)
    BLOCK_MODEL_DIR.mkdir(parents=True, exist_ok=True)

    # 1. Destiny 2 custom 32x32 white-on-alpha vector ability sprites
    for aid, svg in DESTINY_ABILITY_SVGS.items():
        rasterize_svg_white_32(svg).save(ABILITY_DIR / f"{aid}.png", optimize=True)
        print(f"[Destiny Ability]  Wrote {aid}.png")

    # 2. Warframe / Helminth 8.0 'REPLACE' placeholder badge sprites
    replace_badge = build_replace_badge_sprite()
    for wid in WARFRAME_REPLACE_IDS:
        replace_badge.save(ABILITY_DIR / f"{wid}.png", optimize=True)
        print(f"[Warframe REPLACE] Marked {wid}.png as REPLACE")

    # 3. 17 multi-tone shaded 16x16 item sprites
    for item_id, (grid, pal) in ITEM_ART_SPECS.items():
        paint_grid_16(item_id, grid, pal).save(ITEM_TEX_DIR / f"{item_id}.png", optimize=True)
        print(f"[Item Sprite]      Wrote {item_id}.png")

    # 4. Stepped Cryptarch Decoder block textures & 3-tier model
    paint_grid_16("cryptarch_decoder", CRYPTARCH_SIDE_16, CRYPTARCH_PALETTE).save(
        BLOCK_TEX_DIR / "cryptarch_decoder.png", optimize=True
    )
    paint_grid_16("cryptarch_decoder_top", CRYPTARCH_TOP_16, CRYPTARCH_PALETTE).save(
        BLOCK_TEX_DIR / "cryptarch_decoder_top.png", optimize=True
    )
    paint_grid_16("cryptarch_decoder_bottom", CRYPTARCH_BOTTOM_16, CRYPTARCH_PALETTE).save(
        BLOCK_TEX_DIR / "cryptarch_decoder_bottom.png", optimize=True
    )
    (BLOCK_MODEL_DIR / "cryptarch_decoder.json").write_text(
        json.dumps(CRYPTARCH_BLOCK_MODEL, indent=2) + "\n", encoding="utf-8"
    )
    print("[Block Assets]     Wrote stepped cryptarch_decoder model & textures")


if __name__ == "__main__":
    main()
