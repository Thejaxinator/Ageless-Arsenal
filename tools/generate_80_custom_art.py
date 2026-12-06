#!/usr/bin/env python3
"""
Custom 8.0 Sprite & Block Model Generator for Ageless Arsenal (Scale-Matched 32x32 Refresh):
  1. 9 Destiny 2 custom 32x32 white-on-alpha vector HUD ability icons (supersampled via CairoSVG when available).
  2. 11 Warframe / Helminth 32x32 white-on-alpha 'REPLACE' placeholder badge sprites.
  3. 17 scale-matched 32x32 multi-plane shaded item sprites (2-3px outer margin, ~78-86% canvas occupancy,
     matching tools/salvage/paint_components.py, armor_art.py, and mod_pack sprites across the rest of the mod).
  4. Stepped 7-element Cryptarch Decoder Archive Console block model + 32x32 gilded amethyst/brass textures.
"""
from __future__ import annotations

import io
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw

try:
    import cairosvg  # type: ignore
except ImportError:
    cairosvg = None

REPO_ROOT = Path(__file__).resolve().parents[1]
ASSETS = REPO_ROOT / "src/main/resources/assets/destiny2mc"
ABILITY_DIR = ASSETS / "textures/gui/sprites/binder/ability"
ITEM_TEX_DIR = ASSETS / "textures/item"
ITEM_MODEL_DIR = ASSETS / "models/item"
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

WARFRAME_REPLACE_IDS: list[str] = [
    "larva", "ensnare", "slash_dash", "tempest_barrage", "viral_plume",
    "roar", "gloom", "pillage", "exalted_blade", "peacemaker", "molecular_prime",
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
    im = Image.new("RGBA", (32, 32), (255, 255, 255, 0))
    px = im.load()
    W_FULL = (255, 255, 255, 255)
    W_SOFT = (255, 255, 255, 190)
    for d in range(8):
        for t in range(2):
            for cx, cy, sx, sy in ((2, 2, 1, 1), (29, 2, -1, 1), (2, 29, 1, -1), (29, 29, -1, -1)):
                px[cx + sx * d, cy + sy * t] = W_FULL
                px[cx + sx * t, cy + sy * d] = W_FULL
    for x in (13, 14, 17, 18):
        for y in (2, 3, 28, 29):
            px[x, y] = W_SOFT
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
    for x in range(4, 28):
        if x % 2 == 0:
            px[x, 16] = W_SOFT
    cx = 3
    for ch in "REPLACE":
        for gy, grow in enumerate(FONT_3X5[ch]):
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
# 2. 32x32 SCALE-CALIBRATED POLYGON/PIXEL ITEM SPRITES (17 ITEMS)
#    Matches tools/salvage/paint_components.py: 32x32 canvas, 2-3px clean margin
#    (~78-86% occupancy), dark silhouette border, multi-plane facet shading.
# ==============================================================================
def new32() -> tuple[Image.Image, ImageDraw.ImageDraw]:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im)


def pts(spec: str) -> list[tuple[int, int]]:
    return [tuple(int(v) for v in tok.split(",")) for tok in spec.split()]


def poly(d: ImageDraw.ImageDraw, spec: str, fill: str | tuple, outline: str | tuple | None = None):
    d.polygon(pts(spec), fill=fill, outline=outline)


def stroke(d: ImageDraw.ImageDraw, spec: str, fill: str | tuple, w: int = 1):
    d.line(pts(spec), fill=fill, width=w)


def paint_engram_32(tier: str) -> Image.Image:
    """True 12-facet tilted dodecahedron on 32x32 grid with 3px margin (bbox 3..28 -> 26x26, 81% occupancy)."""
    pal = {
        "uncommon": ("#0c2618", "#145732", "#1f8f4e", "#2fd974", "#7effb3", "#dcffe9", "#246e42"),
        "rare":     ("#0b1f3b", "#14427a", "#1e6ec4", "#3bb0ff", "#8ce0ff", "#e8fbff", "#245799"),
        "legendary":("#1e0b36", "#451473", "#7624bd", "#b84dff", "#eeb5ff", "#fdf0ff", "#5c1f99"),
        "exotic":   ("#2b1908", "#6e400c", "#b87414", "#ffc229", "#fff099", "#ffffff", "#ffd86b"),
    }[tier]
    edge, deep, mid, bright, glow, core, seam = pal
    im, d = new32()
    # Soft outer aura pixels at vertices (subtle, stays within 3..28)
    # Outer dodecahedron silhouette (x=3..28, y=3..28)
    poly(d, "11,3 20,3 27,8 28,17 24,25 16,28 8,25 3,17 4,8", edge)
    # Top-left bright facet
    poly(d, "11,4 19,4 16,10 9,11 5,8", bright)
    # Top-right mid-lit facet
    poly(d, "20,4 26,9 23,14 16,10", mid)
    # Left upper-mid facet
    poly(d, "5,9 9,11 10,18 4,17", mid)
    # Right lower-mid shadow facet
    poly(d, "23,14 27,17 23,24 18,20", deep)
    # Bottom-left shaded facet
    poly(d, "4,18 10,18 14,23 9,24", deep)
    # Bottom keel facet
    poly(d, "14,23 18,20 22,24 16,27 9,24", edge)
    poly(d, "14,23 18,21 21,24 16,26 10,24", deep)
    # Central pentagonal refractive core window
    poly(d, "16,9 22,13 20,20 12,20 9,13", seam, outline=edge)
    poly(d, "16,11 20,14 19,19 13,19 11,14", glow)
    poly(d, "16,12 19,14 18,18 14,18 13,14", core)
    # Crisp facet ridge highlights
    stroke(d, "11,4 19,4 25,9", glow)
    stroke(d, "9,11 16,9 22,13", glow)
    stroke(d, "5,9 9,12 11,19", bright)
    if tier == "exotic":
        # Gilded filigree corner clasps on Exotic engram
        for cx, cy in ((11, 4), (20, 4), (26, 9), (5, 9), (16, 26)):
            d.rectangle((cx - 1, cy - 1, cx + 1, cy + 1), fill="#e6a82e")
            d.point((cx, cy), fill="#ffffff")
    return im


def paint_ammo_brick_32(kind: str) -> Image.Image:
    """Angled isometric Destiny 2 munition brick (bbox x=3..28, y=5..27 -> 26x23, 81%x72% occupancy)."""
    im, d = new32()
    if kind == "primary":
        # Kinetic white/tungsten isometric field case with dark slate bumpers & twin chevron
        poly(d, "4,12 15,6 27,11 27,20 16,26 4,21", "#18202c")
        # Top lid plane
        poly(d, "5,12 15,7 26,11 16,16", "#e5ebf2")
        poly(d, "8,12 15,8 23,11 16,15", "#cbd5e1")
        # Left front illuminated face
        poly(d, "5,13 16,17 16,25 5,20", "#b8c4d4")
        # Right front shaded face
        poly(d, "17,17 26,12 26,19 17,25", "#64748b")
        # Dark rubberized corner bumpers
        stroke(d, "4,12 7,10", "#334155", 2)
        stroke(d, "24,10 27,12", "#334155", 2)
        stroke(d, "14,25 18,25", "#1e293b", 2)
        # Glowing white Kinetic chevron badge on left face + top stripe
        stroke(d, "8,17 11,16 13,19", "#ffffff", 2)
        stroke(d, "12,11 18,9", "#ffffff", 2)
        stroke(d, "5,13 16,17 26,12", "#f8fafc", 1)
    elif kind == "special":
        # Emerald Special energy battery pack with brass end-caps & glowing green twin cells
        poly(d, "3,12 15,6 28,11 28,20 16,26 3,21", "#0c291a")
        poly(d, "4,12 15,7 27,11 16,16", "#3ce682")
        poly(d, "7,12 15,8 24,11 16,15", "#1fa855")
        # Left face with recessed dark bay & glowing emerald energy cells
        poly(d, "4,13 16,17 16,25 4,20", "#188c46")
        poly(d, "6,15 14,18 14,23 6,20", "#0d3820")
        stroke(d, "7,17 13,19", "#80ffaa", 2)
        stroke(d, "7,19 13,21", "#dcffe8", 1)
        # Right face with brass latch hardware
        poly(d, "17,17 27,12 27,19 17,25", "#115e30")
        poly(d, "20,15 24,13 24,18 20,20", "#d49b35")
        d.point((22, 16), fill="#fff3b0")
        stroke(d, "4,12 16,16 27,11", "#a6ffcb", 1)
    else:
        # Heavy Ammo: Armored royal-violet ordnance crate with reinforced ribs & solar warhead icon
        poly(d, "3,11 15,5 28,10 28,21 16,27 3,22", "#1c0d36")
        poly(d, "4,11 15,6 27,10 16,15", "#b36bff")
        poly(d, "7,11 15,7 24,10 16,14", "#7c3aed")
        # Left face: armored violet wall + golden explosive diamond
        poly(d, "4,12 16,16 16,26 4,21", "#6d28d9")
        poly(d, "8,16 12,18 10,22 6,20", "#fbbf24")
        d.point((9, 18), fill="#ffffff")
        # Right face: ribbed steel latches
        poly(d, "17,16 27,11 27,20 17,26", "#4c1d95")
        for dx in (19, 23):
            stroke(d, f"{dx},15 {dx},21", "#eab308", 2)
            d.point((dx, 15), fill="#fef08a")
        stroke(d, "4,11 16,15 27,10", "#e9d5ff", 1)
    return im


def paint_siva_cluster_32() -> Image.Image:
    """Matte-obsidian octahedral SIVA node bound in crimson vascular tendrils (bbox 3..29)."""
    im, d = new32()
    # Crimson nanite tendrils radiating behind & around the black diamond core
    for path in (
        "4,9 9,12 14,11", "27,8 22,11 18,11", "5,23 10,20 13,21",
        "26,24 21,20 18,21", "15,3 16,8", "16,24 15,28",
    ):
        stroke(d, path, "#450a11", 3)
        stroke(d, path, "#dc2626", 1)
    # Octahedral black-carbon SIVA containment polyhedron
    poly(d, "16,4 26,15 16,27 6,15", "#141115")
    poly(d, "16,5 25,15 16,16", "#3b3338")
    poly(d, "16,5 7,15 16,16", "#574c52")
    poly(d, "7,15 16,16 16,26", "#292327")
    poly(d, "25,15 16,16 16,26", "#1c171a")
    # Glowing scarlet SIVA core chamber + nanite mites
    poly(d, "16,10 21,15 16,21 11,15", "#7f1d1d")
    poly(d, "16,12 19,15 16,19 13,15", "#ff2e3d")
    poly(d, "16,14 17,15 16,17 15,15", "#ffd6d9")
    stroke(d, "7,15 16,5 25,15", "#ef4444", 1)
    for mx, my in ((5, 8), (27, 8), (4, 19), (27, 23), (12, 4), (21, 27)):
        d.rectangle((mx - 1, my - 1, mx + 1, my + 1), fill="#991b1b")
        d.point((mx, my), fill="#ff6b75")
    return im


def paint_siva_particulate_32() -> Image.Image:
    """Swarm of 4 faceted obsidian-and-crimson SIVA nanite shards (bbox 3..28)."""
    im, d = new32()
    shards = [(10, 9, 5), (21, 11, 6), (12, 21, 6), (22, 22, 4)]
    stroke(d, "10,9 21,11 12,21 22,22", "#7f1d1d", 1)
    for cx, cy, r in shards:
        poly(d, f"{cx},{cy-r} {cx+r},{cy} {cx},{cy+r} {cx-r},{cy}", "#1a1417")
        poly(d, f"{cx},{cy-r+1} {cx-r+1},{cy} {cx},{cy}", "#52474c")
        poly(d, f"{cx},{cy-r+1} {cx+r-1},{cy} {cx},{cy}", "#b91c1c")
        poly(d, f"{cx},{cy-2} {cx+2},{cy} {cx},{cy+2} {cx-2},{cy}", "#ff3b4b")
        d.point((cx, cy - 1), fill="#ffe4e6")
    for px, py in ((5, 14), (16, 5), (27, 16), (6, 26), (17, 27)):
        d.rectangle((px, py, px + 1, py + 1), fill="#ef4444")
    return im


def paint_polarization_core_32() -> Image.Image:
    """Authentic Warframe golden Orokin Forma interlocking puzzle-cross silhouette (bbox 3..28)."""
    im, d = new32()
    # Sculpted golden puzzle cross silhouette
    poly(d, "11,3 20,3 22,8 28,11 28,20 22,23 20,28 11,28 9,23 3,20 3,11 9,8", "#2b1d0c")
    poly(d, "12,4 19,4 21,9 27,12 27,19 21,22 19,27 12,27 10,22 4,19 4,12 10,9", "#c98f24")
    # Upper & left bright gilded bevels
    poly(d, "12,4 19,4 18,10 13,10", "#ffe580")
    poly(d, "4,12 10,9 11,14 4,16", "#f5c542")
    poly(d, "21,9 27,12 27,16 20,14", "#e0a82e")
    # Lower shaded gold arms
    poly(d, "13,21 18,21 19,27 12,27", "#8f5e14")
    # Recessed Orokin dark-bronze channels & glowing cyan void core
    stroke(d, "10,10 21,21", "#4a3214", 2)
    stroke(d, "21,10 10,21", "#4a3214", 2)
    poly(d, "16,10 21,15 16,21 10,15", "#241c18")
    poly(d, "16,12 19,15 16,19 12,15", "#38d9f5")
    poly(d, "16,14 17,15 16,17 14,15", "#ffffff")
    stroke(d, "12,4 19,4", "#fffbeb", 1)
    return im


def paint_telemetry_core_32() -> Image.Image:
    """Brushed titanium Banshee-44 ballistic telemetry lens module (bbox 3..28)."""
    im, d = new32()
    poly(d, "8,3 23,3 28,8 28,23 23,28 8,28 3,23 3,8", "#182230")
    poly(d, "9,4 22,4 27,9 27,22 22,27 9,27 4,22 4,9", "#647894")
    poly(d, "9,4 22,4 25,8 6,8", "#cbd5e1")
    poly(d, "4,9 8,9 8,22 4,22", "#94a3b8")
    # Circular dark optic aperture + glowing cyan targeting reticle
    d.ellipse((7, 7, 24, 24), fill="#1e293b", outline="#e2e8f0")
    d.ellipse((9, 9, 22, 22), fill="#0f4c66", outline="#38ccf0")
    d.ellipse((12, 12, 19, 19), fill="#67e8f9")
    d.ellipse((14, 14, 17, 17), fill="#ffffff")
    # Target crosshairs + brass telemetry pins
    stroke(d, "16,8 16,11", "#a5f3fc", 1)
    stroke(d, "16,20 16,23", "#a5f3fc", 1)
    stroke(d, "8,16 11,16", "#a5f3fc", 1)
    stroke(d, "20,16 23,16", "#a5f3fc", 1)
    for cx, cy in ((7, 6), (24, 6), (7, 25), (24, 25)):
        d.rectangle((cx - 1, cy - 1, cx + 1, cy + 1), fill="#f59e0b")
    return im


def paint_foundry_calibration_32() -> Image.Image:
    """Angled Gunsmith Foundry solid-state calibration cartridge with gold contact fingers (bbox 3..28)."""
    im, d = new32()
    poly(d, "4,7 22,4 28,9 26,25 8,28 3,23", "#16202b")
    poly(d, "5,8 21,5 27,10 25,24 9,27 4,22", "#3b4f66")
    poly(d, "5,8 21,5 25,9 8,12", "#7c93b0")
    # Illuminated holographic schematic window
    poly(d, "8,11 22,9 21,19 7,21", "#12384a", outline="#1e293b")
    stroke(d, "9,16 13,13 16,15 20,11", "#38e8ff", 2)
    stroke(d, "9,18 19,17", "#a5f3fc", 1)
    # Gold PCI-style edge contact pins along bottom bevel
    for x in (8, 11, 14, 17, 20, 23):
        y = 25 - (x - 8) // 5
        d.rectangle((x, y - 3, x + 1, y), fill="#fbbf24")
        d.point((x, y - 3), fill="#fef9c3")
    return im


def paint_munition_core_32() -> Image.Image:
    """Pressurized brass-and-gunmetal thermal munition cylinder (bbox 5..26, 3..28)."""
    im, d = new32()
    poly(d, "9,3 22,3 26,7 26,24 22,28 9,28 5,24 5,7", "#1c1917")
    # Top & bottom machined brass caps
    poly(d, "10,4 21,4 25,7 6,7", "#fcd34d")
    d.rectangle((6, 7, 25, 9), fill="#d97706")
    d.rectangle((6, 22, 25, 24), fill="#b45309")
    poly(d, "6,24 25,24 21,27 10,27", "#78350f")
    # Gunmetal armored sleeve + glowing solar core slit
    d.rectangle((6, 10, 25, 21), fill="#334155")
    d.rectangle((7, 10, 11, 21), fill="#64748b")
    d.rectangle((12, 11, 19, 20), fill="#7c2d12", outline="#1e293b")
    d.rectangle((14, 12, 17, 19), fill="#fb923c")
    d.rectangle((15, 13, 16, 18), fill="#fffbeb")
    stroke(d, "6,15 25,15", "#1e293b", 1)
    return im


def paint_maintenance_kit_32() -> Image.Image:
    """Weathered Banshee-44 Gunsmith field maintenance case with handle, clasps & wrench emblem (bbox 3..28)."""
    im, d = new32()
    # Top carrying handle
    d.rounded_rectangle((11, 4, 20, 9), radius=2, fill="#1e293b", outline="#0f172a")
    d.rectangle((13, 6, 18, 9), fill=(0, 0, 0, 0))
    # Armored case body
    d.rounded_rectangle((3, 8, 28, 27), radius=3, fill="#1e2530")
    d.rounded_rectangle((4, 9, 27, 26), radius=2, fill="#475569")
    d.rectangle((4, 9, 27, 14), fill="#64748b")
    stroke(d, "5,10 26,10", "#cbd5e1", 1)
    # Crimson Vanguard stripe & twin steel clasps
    d.rectangle((4, 14, 27, 16), fill="#b91c1c")
    for cx in (8, 22):
        d.rectangle((cx, 13, cx + 2, 17), fill="#e2e8f0", outline="#1e293b")
    # Crossed bright cyan/silver Gunsmith wrench icon on front plate
    stroke(d, "12,23 19,18", "#e2e8f0", 2)
    stroke(d, "12,18 19,23", "#5eead4", 2)
    d.point((19, 18), fill="#ffffff")
    return im


def paint_void_trace_32() -> Image.Image:
    """Swirling Warframe/Destiny Void fissure tear with amethyst-gold luminous filaments (bbox 4..27)."""
    im, d = new32()
    poly(d, "17,3 23,8 27,15 24,23 16,28 8,24 5,16 9,8", "#240a3d")
    poly(d, "17,5 22,9 25,15 22,22 16,26 10,22 7,16 11,9", "#6d28d9")
    poly(d, "16,7 21,11 22,17 17,23 11,20 10,13", "#a855f7")
    poly(d, "16,10 19,13 19,18 15,20 12,16", "#e9d5ff")
    poly(d, "15,13 17,15 16,18 14,16", "#ffffff")
    # Swirling golden-violet Relic trace arcs
    stroke(d, "8,12 13,7 19,6", "#f5d0fe", 1)
    stroke(d, "23,18 19,24 12,25", "#fbbf24", 1)
    for px, py in ((6, 10), (25, 9), (26, 21), (7, 23)):
        d.point((px, py), fill="#e879f9")
    return im


def paint_energy_orb_32() -> Image.Image:
    """Luminous Traveler Orb of Power sphere with corona ring & star-flare center (bbox 4..27)."""
    im, d = new32()
    d.ellipse((4, 4, 27, 27), fill="#164e63")
    d.ellipse((5, 5, 26, 26), fill="#0284c7")
    d.ellipse((7, 6, 24, 23), fill="#38bdf8")
    d.ellipse((9, 8, 22, 21), fill="#bae6fd")
    d.ellipse((11, 10, 19, 18), fill="#ffffff")
    # Star-flare cross highlight
    stroke(d, "15,6 15,23", "#ffffff", 1)
    stroke(d, "7,14 23,14", "#ffffff", 1)
    stroke(d, "8,22 15,25 22,21", "#7dd3fc", 1)
    return im


def paint_bio_gel_32() -> Image.Image:
    """Ribbed alloy containment canister filled with luminescent emerald bio-gel & bubbles (bbox 6..25, 3..28)."""
    im, d = new32()
    d.rounded_rectangle((7, 3, 24, 28), radius=4, fill="#14261c")
    # Top & bottom steel canister collars
    d.rounded_rectangle((9, 4, 22, 8), radius=1, fill="#94a3b8", outline="#1e293b")
    d.rounded_rectangle((8, 23, 23, 27), radius=1, fill="#64748b", outline="#1e293b")
    # Glowing bio-culture chamber
    d.rectangle((8, 8, 23, 23), fill="#15803d")
    d.rectangle((10, 9, 20, 22), fill="#22c55e")
    d.rectangle((11, 10, 16, 21), fill="#86efac")
    # Rising culture bubbles + glass specular reflection
    for bx, by, br in ((14, 18, 2), (18, 14, 1), (13, 12, 1)):
        d.ellipse((bx - br, by - br, bx + br, by + br), fill="#ecfdf5")
    stroke(d, "9,9 9,21", "#ffffff", 1)
    return im


def build_all_item_sprites_32() -> dict[str, Image.Image]:
    return {
        "uncommon_engram": paint_engram_32("uncommon"),
        "rare_engram": paint_engram_32("rare"),
        "legendary_engram": paint_engram_32("legendary"),
        "exotic_engram": paint_engram_32("exotic"),
        "primary_ammo": paint_ammo_brick_32("primary"),
        "special_ammo": paint_ammo_brick_32("special"),
        "heavy_ammo": paint_ammo_brick_32("heavy"),
        "dormant_siva_cluster": paint_siva_cluster_32(),
        "siva_particulate": paint_siva_particulate_32(),
        "polarization_core": paint_polarization_core_32(),
        "telemetry_core": paint_telemetry_core_32(),
        "foundry_calibration_data": paint_foundry_calibration_32(),
        "munition_core": paint_munition_core_32(),
        "maintenance_kit": paint_maintenance_kit_32(),
        "void_trace": paint_void_trace_32(),
        "energy_orb": paint_energy_orb_32(),
        "faction_bio_gel": paint_bio_gel_32(),
    }


# ==============================================================================
# 3. CRYPTARCH DECODER 32x32 TEXTURES & 7-ELEMENT ARCHIVE CONSOLE MODEL
# ==============================================================================
def build_cryptarch_assets() -> None:
    # Side texture (32x32): Gilded Reef/Tower Archive pedestal with glowing amethyst engram aperture
    side, d = new32()
    d.rectangle((0, 0, 31, 31), fill="#1c162b")
    d.rectangle((1, 1, 30, 30), fill="#2d2342", outline="#eab308")
    d.rectangle((2, 2, 29, 5), fill="#ca8a04")
    d.rectangle((2, 26, 29, 29), fill="#a16207")
    d.rectangle((5, 7, 26, 24), fill="#191326", outline="#eab308")
    poly(d, "16,9 23,16 16,23 9,16", "#6d28d9", outline="#facc15")
    poly(d, "16,12 20,16 16,20 12,16", "#c084fc")
    poly(d, "16,14 18,16 16,18 14,16", "#fef08a")
    side.save(BLOCK_TEX_DIR / "cryptarch_decoder.png", optimize=True)

    # Top texture (32x32): Illuminated Cryptarch holo-projector emitter ring
    top, dt = new32()
    dt.rectangle((0, 0, 31, 31), fill="#241c38")
    dt.rectangle((1, 1, 30, 30), outline="#eab308", width=2)
    dt.ellipse((5, 5, 26, 26), fill="#171126", outline="#facc15", width=2)
    dt.ellipse((8, 8, 23, 23), fill="#581c87", outline="#c084fc", width=1)
    poly(dt, "16,9 22,16 16,23 10,16", "#a855f7")
    poly(dt, "16,12 19,16 16,20 13,16", "#fef9c3")
    top.save(BLOCK_TEX_DIR / "cryptarch_decoder_top.png", optimize=True)

    # Bottom texture (32x32): Heavy stone/brass baseplate
    bot, db = new32()
    db.rectangle((0, 0, 31, 31), fill="#171224")
    db.rectangle((2, 2, 29, 29), fill="#29213d", outline="#854d0e", width=2)
    db.rectangle((8, 8, 23, 23), fill="#1c162b", outline="#ca8a04", width=1)
    bot.save(BLOCK_TEX_DIR / "cryptarch_decoder_bottom.png", optimize=True)

    model = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "destiny2mc:block/cryptarch_decoder",
            "side": "destiny2mc:block/cryptarch_decoder",
            "top": "destiny2mc:block/cryptarch_decoder_top",
            "bottom": "destiny2mc:block/cryptarch_decoder_bottom",
        },
        "elements": [
            {"name": "base_plinth", "from": [0, 0, 0], "to": [16, 3, 16],
             "faces": {s: {"texture": "#bottom" if s == "down" else ("#top" if s == "up" else "#side")} for s in ("down", "up", "north", "south", "west", "east")}},
            {"name": "pedestal_waist", "from": [2, 3, 2], "to": [14, 10, 14],
             "faces": {s: {"texture": "#side"} for s in ("north", "south", "west", "east")}},
            {"name": "projector_table", "from": [0, 10, 0], "to": [16, 13, 16],
             "faces": {s: {"texture": "#bottom" if s == "down" else ("#top" if s == "up" else "#side")} for s in ("down", "up", "north", "south", "west", "east")}},
            {"name": "holo_collar_n", "from": [2, 13, 1], "to": [14, 15, 3],
             "faces": {s: {"texture": "#side"} for s in ("up", "north", "south", "west", "east")}},
            {"name": "holo_collar_s", "from": [2, 13, 13], "to": [14, 15, 15],
             "faces": {s: {"texture": "#side"} for s in ("up", "north", "south", "west", "east")}},
            {"name": "floating_engram_core", "from": [6, 13.5, 6], "to": [10, 16, 10],
             "rotation": {"origin": [8, 14.75, 8], "axis": "y", "angle": 45, "rescale": False},
             "faces": {s: {"texture": "#top"} for s in ("down", "up", "north", "south", "west", "east")}},
        ],
    }
    (BLOCK_MODEL_DIR / "cryptarch_decoder.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


def main() -> None:
    ABILITY_DIR.mkdir(parents=True, exist_ok=True)
    ITEM_TEX_DIR.mkdir(parents=True, exist_ok=True)
    ITEM_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    BLOCK_TEX_DIR.mkdir(parents=True, exist_ok=True)
    BLOCK_MODEL_DIR.mkdir(parents=True, exist_ok=True)

    if cairosvg is not None:
        for aid, svg in DESTINY_ABILITY_SVGS.items():
            rasterize_svg_white_32(svg).save(ABILITY_DIR / f"{aid}.png", optimize=True)
    replace_badge = build_replace_badge_sprite()
    for wid in WARFRAME_REPLACE_IDS:
        replace_badge.save(ABILITY_DIR / f"{wid}.png", optimize=True)

    sprites = build_all_item_sprites_32()
    for item_id, img in sprites.items():
        img.save(ITEM_TEX_DIR / f"{item_id}.png", optimize=True)
        model_path = ITEM_MODEL_DIR / f"{item_id}.json"
        if not model_path.exists():
            model_path.write_text(json.dumps({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"destiny2mc:item/{item_id}"},
            }, indent=2) + "\n", encoding="utf-8")

    build_cryptarch_assets()
    print(f"[Section 1] Wrote {len(sprites)} scale-calibrated 32x32 item sprites & stepped Cryptarch Decoder.")


if __name__ == "__main__":
    main()
