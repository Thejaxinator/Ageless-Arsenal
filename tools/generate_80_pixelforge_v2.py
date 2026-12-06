#!/usr/bin/env python3
"""
PixelForge v1.0.0 — Ageless Arsenal 8.0 GUI & Inventory Sprites V2 Generator (Pass 2 Refined)
=============================================================================================
Builds Version 2 (V2) of all 8.0 2D GUI & Inventory sprites using the PixelForge
engine (`SpriteDocument`, hue-shifted `ColorRamp` / `hue_ramp`, multi-layer rigs,
composite-aware silhouette masking, `rim_light()`, `selout()` hue-shifted
selective outlines, `pixel_perfect=True` Bresenham strokes, native `.aseprite`
binary export, and `engine.qa.audit_image` verification).

Surfaces covered (NO .jar build):
  1. 18 Progression / Engram / Ammo / SIVA / Gunsmith / Corpus GUI Item Sprites (32x32)
  2.  9 Flagship 8.0 Exotic Armor Bespoke GUI Item Sprites (32x32)
  3. 36 Generic & Raid 8.0 Set Armor Enhanced GUI Item Sprites (32x32 rim_light + selout)
  4. 23 Energy Binder Screen & HUD Ability GUI Sprites (32x32 pure #FFFFFF binary alpha:
        12 authentic Destiny 2 ability/Super glyphs + 11 crisp Warframe REPLACE badges)
  5.  3 Cryptarch Decoder 32x32 textures (side, top, bottom)
"""
from __future__ import annotations

import os
import sys
from pathlib import Path
from PIL import Image

SKILL_ROOT = Path("/working_dir/c_c8444e5bb06c1fe6/skills/user/pixel-art")
sys.path.insert(0, str(SKILL_ROOT))

from engine import SpriteDocument, hue_ramp
from engine.qa import audit_image
from engine.exporters import export_aseprite

REPO = Path("/working_dir/c_c8444e5bb06c1fe6/repo_feat_main")
ASSETS = REPO / "src/main/resources/assets/destiny2mc"
ITEM_DIR = ASSETS / "textures/item"
ABILITY_DIR = ASSETS / "textures/gui/sprites/binder/ability"
BLOCK_DIR = ASSETS / "textures/block"

V1_SNAP = Path("/tmp/v1_sprites")
ASE_OUT = Path("/working_dir/c_c8444e5bb06c1fe6/artifacts/file_generation/ttl=63d/intermediate/aseprite_v2")
ASE_OUT.mkdir(parents=True, exist_ok=True)


def make_item_doc(w: int = 32, h: int = 32) -> SpriteDocument:
    doc = SpriteDocument(w, h)
    doc.ensure_rig_layers([
        "00_silhouette",
        "01_body",
        "02_facets",
        "03_emissive",
        "04_highlights",
        "05_outline",
    ])
    return doc


def clip_layers_to_silhouette(
    doc: SpriteDocument,
    layers: tuple[str, ...] = ("01_body", "02_facets", "03_emissive", "04_highlights"),
    sil_layer: str = "00_silhouette",
) -> None:
    """Clip detail layers cleanly to the alpha mask of `00_silhouette` while preserving multi-layer separation."""
    fr = doc.frames[0]
    sil_px = fr.cels[sil_layer].load()
    for lname in layers:
        cel_px = fr.cels[lname].load()
        for y in range(doc.height):
            for x in range(doc.width):
                if sil_px[x, y][3] == 0 and cel_px[x, y][3] > 0:
                    cel_px[x, y] = (0, 0, 0, 0)


def finalize_item_doc(
    doc: SpriteDocument,
    dark_outline: str = "#121024",
    tint_strength: float = 0.44,
    rim_brighten: float = 0.22,
    clip_emissive: bool = True,
) -> SpriteDocument:
    clip_targets = ("01_body", "02_facets", "03_emissive", "04_highlights") if clip_emissive else ("01_body", "02_facets")
    clip_layers_to_silhouette(doc, clip_targets)
    # Apply subtle top-left rim light on body & facets BEFORE selout
    doc.use(layer="01_body").rim_light(light_dir=(-1, -1), brighten=rim_brighten * 0.75)
    doc.use(layer="02_facets").rim_light(light_dir=(-1, -1), brighten=rim_brighten)
    # Selective hue-shifted outline on dedicated top layer reading full composite
    doc.use(layer="05_outline").clear()
    doc.use(layer="05_outline").selout(
        dark_color=dark_outline,
        light_dir=(-1, -1),
        tint_strength=tint_strength,
        diagonals=False,
        composite_mode=True,
    )
    doc.harden_alpha(128)
    doc.despeckle(min_cluster=2)
    return doc


def save_doc(doc: SpriteDocument, png_path: Path, ase_subdir: str) -> dict:
    png_path.parent.mkdir(parents=True, exist_ok=True)
    comp = doc.composite()
    comp.save(png_path, optimize=True)
    ase_dir = ASE_OUT / ase_subdir
    ase_dir.mkdir(parents=True, exist_ok=True)
    export_aseprite(doc, ase_dir / f"{png_path.stem}.aseprite")
    return audit_image(comp, max_colors=64)


# ==============================================================================
# PART 1: 18 PROGRESSION, ENGRAM, AMMO, SIVA & TECH GUI ITEM SPRITES (32x32)
# ==============================================================================

def build_engram_v2(tier: str) -> SpriteDocument:
    """Authentic flat-faced pentagonal dodecahedron Destiny 2 Engram (zero bottom stem)."""
    ramps = {
        "uncommon": (
            hue_ramp("#28C76F", steps=7, hue_shift=22, dark=0.62, light=0.62, cool_target=210, warm_target=72),
            "#B8FFDA", "#ECFFF5", "#0B241E"
        ),
        "rare": (
            hue_ramp("#2B86FF", steps=7, hue_shift=22, dark=0.62, light=0.62, cool_target=252, warm_target=185),
            "#A6ECFF", "#EEFCFF", "#0D1833"
        ),
        "legendary": (
            hue_ramp("#9B38EE", steps=7, hue_shift=24, dark=0.62, light=0.62, cool_target=258, warm_target=320),
            "#F0A8FF", "#FFF0FF", "#1B0D30"
        ),
        "exotic": (
            hue_ramp("#F2AE24", steps=7, hue_shift=20, dark=0.60, light=0.64, cool_target=18, warm_target=58),
            "#FFF099", "#FFFFEB", "#29160A"
        ),
    }
    ramp, seam_glow, core_white, dark_ink = ramps[tier]
    outer = [
        (16, 5), (22, 7), (26, 12), (26, 18), (23, 24),
        (16, 26), (9, 24), (6, 18), (6, 12), (10, 7),
    ]
    inner = [(16, 10), (21, 14), (19, 20), (13, 20), (11, 14)]

    doc = make_item_doc()
    doc.use(layer="00_silhouette").polygon(outer, ramp[2], fill=True)

    # 5 surrounding trapezoidal facets shaded by normal wrt top-left (-1, -1) light
    doc.use(layer="01_body")
    doc.polygon([outer[8], outer[9], outer[0], inner[0], inner[4]], ramp[5], fill=True)
    doc.polygon([outer[0], outer[1], outer[2], inner[1], inner[0]], ramp[4], fill=True)
    doc.polygon([outer[6], outer[7], outer[8], inner[4], inner[3]], ramp[3], fill=True)
    doc.polygon([outer[2], outer[3], outer[4], inner[2], inner[1]], ramp[2], fill=True)
    doc.polygon([outer[4], outer[5], outer[6], inner[3], inner[2]], ramp[1], fill=True)

    # Central flat pentagon face
    doc.use(layer="02_facets")
    doc.polygon(inner, ramp[4], fill=True)
    doc.polygon([inner[0], inner[1], (16, 16), inner[4]], ramp[5], fill=True)
    doc.polygon([(16, 14), (19, 16), (18, 19), (14, 19), (13, 16)], ramp[6], fill=True)

    # Paracausal glowing inner lattice seams (clipped cleanly to decagon silhouette!)
    doc.use(layer="03_emissive")
    spokes = [
        (inner[0], (16, 6)),
        (inner[1], (25, 12)),
        (inner[2], (22, 23)),
        (inner[3], (10, 23)),
        (inner[4], (7, 12)),
    ]
    for (x0, y0), (x1, y1) in spokes:
        doc.line(x0, y0, x1, y1, seam_glow, pixel_perfect=True)
    for i in range(5):
        a, b = inner[i], inner[(i + 1) % 5]
        doc.line(a[0], a[1], b[0], b[1], seam_glow, pixel_perfect=True)

    doc.use(layer="04_highlights")
    doc.line(11, 14, 16, 10, core_white, pixel_perfect=True)
    doc.line(16, 10, 20, 13, core_white, pixel_perfect=True)
    doc.rect(15, 14, 17, 16, core_white)
    doc.px(14, 15, core_white).px(16, 13, core_white)
    if tier == "exotic":
        filigree = "#FFF8D2"
        gold_deep = "#A65A0E"
        for vx, vy in [(16, 6), (25, 12), (22, 23), (10, 23), (7, 12)]:
            doc.px(vx, vy, filigree)
        doc.px(12, 9, filigree).px(20, 9, filigree)
        doc.line(13, 21, 19, 21, gold_deep)

    return finalize_item_doc(doc, dark_outline=dark_ink, tint_strength=0.48, rim_brighten=0.20)


def build_ammo_brick_v2(kind: str) -> SpriteDocument:
    """Authentic in-game Destiny 2 3/4-isometric chamfered dark-gunmetal ammo brick
    with recessed glowing translucent top window + recessed glowing side window."""
    # Casing is dark brushed gunmetal/titanium (slightly lighter silver-titanium on Primary)
    if kind == "primary":
        metal = [
            "#1E2430",  # 0 deep underside shadow
            "#313A4D",  # 1 dark gunmetal side
            "#4A566E",  # 2 mid titanium body
            "#6C7B96",  # 3 lit top deck metal
            "#98A8C4",  # 4 chamfered front-left alloy cap
            "#C8D6EB",  # 5 bright bevel highlight
        ]
        win = ["#6CA6D9", "#B2E0FF", "#EAF8FF", "#FFFFFF"]
        bounce = "#5E8BB8"
        outline = "#101521"
    elif kind == "special":
        metal = [
            "#191F26",  # 0 deep underside shadow
            "#28313D",  # 1 dark charcoal-gunmetal side
            "#3C4859",  # 2 mid gunmetal deck
            "#56657A",  # 3 lit gunmetal chamfer
            "#7989A1",  # 4 brushed front-left end-cap
            "#A8B8CF",  # 5 bright metallic edge glint
        ]
        win = ["#0B8A38", "#18E663", "#6BFF9E", "#DCFFE8"]
        bounce = "#1E7A46"
        outline = "#0C1714"
    else:  # heavy
        metal = [
            "#1B1926",  # 0 deep underside shadow
            "#2B283B",  # 1 dark charcoal-gunmetal side
            "#403C57",  # 2 mid gunmetal deck
            "#5B5678",  # 3 lit gunmetal chamfer
            "#807A9E",  # 4 brushed front-left end-cap
            "#B0A9CC",  # 5 bright metallic edge glint
        ]
        win = ["#7A12CC", "#C838FF", "#EE8CFF", "#FFE3FF"]
        bounce = "#6E289E"
        outline = "#140B24"

    doc = make_item_doc()
    # 3/4 isometric chamfered rectangular D2 crate oriented from front-left (5,19) to back-right (27,12)
    # Matching reference photo: rounded-chamfered front-left end-cap, angled top deck, angled right-lower side wall!
    sil = [
        (16, 6), (23, 7), (27, 11), (27, 17),
        (17, 25), (10, 25), (5, 21), (5, 14),
    ]
    doc.use(layer="00_silhouette").polygon(sil, metal[1], fill=True)

    doc.use(layer="01_body")
    # 1. Angled top deck plane: (5,14) -> (16,6) -> (27,11) -> (16,19)
    doc.polygon([(5, 14), (16, 6), (27, 11), (16, 19)], metal[2], fill=True)
    # Lit left-upper rail of top deck
    doc.polygon([(5, 14), (16, 6), (19, 8), (8, 16)], metal[3], fill=True)
    # 2. Front-left chamfered metallic nose cap & mechanical latch housing: (5,14)..(16,19)..(16,25)..(5,21)
    doc.polygon([(5, 14), (15, 18), (15, 25), (10, 25), (5, 21)], metal[3], fill=True)
    # Bright brushed silver-alloy upper nose bevel (just like the D2 3D brick photo!)
    doc.polygon([(6, 14), (14, 17), (13, 20), (6, 17)], metal[4], fill=True)
    # Dark mechanical latch slot on front-left end-cap
    doc.polygon([(7, 19), (12, 21), (12, 23), (7, 21)], metal[0], fill=True)
    doc.line(8, 20, 11, 21, metal[2], pixel_perfect=True)
    # 3. Right-front long side wall: (15,18) -> (27,11) -> (27,17) -> (16,25)
    doc.polygon([(15, 18), (27, 11), (27, 17), (16, 25)], metal[1], fill=True)
    # Dark bottom base trim seam
    doc.line(10, 25, 17, 25, metal[0]).line(17, 25, 27, 17, metal[0], pixel_perfect=True)

    doc.use(layer="02_facets")
    # Recessed dark window bezels on BOTH top deck and right-front side wall + colored inner bounce
    top_bezel = [(11, 13), (18, 8), (23, 10), (16, 15)]
    side_bezel = [(17, 19), (25, 14), (25, 17), (17, 23)]
    doc.polygon(top_bezel, metal[0], fill=True)
    doc.polygon(side_bezel, metal[0], fill=True)
    # Colored ambient bounce along metal lip around windows
    doc.line(10, 13, 17, 8, bounce, pixel_perfect=True)
    doc.line(16, 19, 25, 13, bounce, pixel_perfect=True)
    # Cross-rib mechanical notch between nose-cap and top window
    doc.line(9, 14, 14, 16, metal[0], pixel_perfect=True)

    doc.use(layer="03_emissive")
    # 1. Blazing translucent rectangular TOP ENERGY WINDOW
    top_win = [(12, 13), (18, 9), (22, 11), (16, 15)]
    doc.polygon(top_win, win[1], fill=True)
    doc.polygon([(13, 13), (18, 10), (20, 11), (16, 14)], win[2], fill=True)
    # 2. Blazing translucent rectangular SIDE ENERGY WINDOW
    side_win = [(18, 19), (24, 15), (24, 17), (18, 22)]
    doc.polygon(side_win, win[0], fill=True)
    doc.line(18, 20, 24, 16, win[1], pixel_perfect=True)
    doc.line(19, 20, 23, 17, win[2], pixel_perfect=True)

    doc.use(layer="04_highlights")
    # Specular white-hot core inside top window + brushed metal nose glint
    doc.line(15, 12, 18, 10, win[3], pixel_perfect=True)
    doc.px(16, 12, win[3]).px(21, 17, win[3])
    doc.line(7, 14, 12, 16, metal[5], pixel_perfect=True)
    doc.line(7, 13, 15, 7, metal[4], pixel_perfect=True)

    return finalize_item_doc(doc, dark_outline=outline, tint_strength=0.44, rim_brighten=0.14)


def build_energy_orb_v2() -> SpriteDocument:
    """Destiny 2 Orb of Power — brilliant white-silver sphere of Traveler Light (soft shimmer, no long crosshair)."""
    silver_ramp = [
        "#3A4B78",  # 0 deep indigo-slate rim shadow
        "#5E78AD",  # 1 cool periwinkle shadow
        "#8EB2E3",  # 2 sky-silver midtone
        "#C4E2FC",  # 3 luminous ice-silver
        "#EDF8FF",  # 4 radiant white-blue
        "#FFFDF2",  # 5 warm Traveler cream-white
        "#FFFFFF",  # 6 pure Light core
    ]
    doc = make_item_doc()
    doc.use(layer="00_silhouette").circle(16, 16, 9, silver_ramp[1], fill=True)
    # Subtle 1px paracausal shimmer crown at top/left/right/bottom (r=10 cardinal glints, not long crosshairs!)
    doc.rect(15, 6, 17, 7, silver_ramp[3])
    doc.rect(15, 25, 17, 26, silver_ramp[2])
    doc.rect(6, 15, 7, 17, silver_ramp[3])
    doc.rect(25, 15, 26, 17, silver_ramp[2])

    doc.use(layer="01_body")
    doc.circle(16, 16, 9, silver_ramp[1], fill=True)
    doc.circle(15, 15, 8, silver_ramp[2], fill=True)
    doc.dither(9, 9, 23, 23, silver_ramp[2], silver_ramp[3], mix=0.55, pattern="bayer4")
    doc.circle(15, 15, 6, silver_ramp[3], fill=True)
    doc.circle(14, 14, 5, silver_ramp[4], fill=True)

    doc.use(layer="02_facets")
    doc.circle(14, 14, 4, silver_ramp[5], fill=True)
    doc.circle(13, 13, 2, silver_ramp[6], fill=True)

    doc.use(layer="03_emissive")
    # Delicate inner Light ring arc on bottom-right crescent
    doc.line(19, 21, 21, 19, silver_ramp[4], pixel_perfect=True)
    doc.px(16, 6, silver_ramp[6]).px(6, 16, silver_ramp[6])

    doc.use(layer="04_highlights")
    doc.rect(12, 12, 15, 15, "#FFFFFF")
    doc.px(18, 11, "#FFFFFF").px(11, 18, silver_ramp[5])

    return finalize_item_doc(doc, dark_outline="#1B2547", tint_strength=0.54, rim_brighten=0.16)


def build_void_trace_v2() -> SpriteDocument:
    """Void Trace / Void Breach — sharp diagonal crystalline Void rift tear with gold motes."""
    vr = hue_ramp("#7E30E8", steps=7, hue_shift=22, dark=0.65, light=0.65, cool_target=255, warm_target=325)
    doc = make_item_doc()
    shard = [(17, 4), (22, 9), (25, 15), (22, 22), (15, 27), (10, 23), (7, 16), (10, 9)]
    doc.use(layer="00_silhouette").polygon(shard, vr[1], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(17, 4), (16, 15), (7, 16), (10, 9)], vr[4], fill=True)
    doc.polygon([(7, 16), (16, 15), (15, 27), (10, 23)], vr[2], fill=True)
    doc.polygon([(17, 4), (22, 9), (25, 15), (16, 15)], vr[3], fill=True)
    doc.polygon([(16, 15), (25, 15), (22, 22), (15, 27)], vr[1], fill=True)

    doc.use(layer="02_facets")
    doc.polygon([(16, 8), (20, 14), (16, 23), (12, 15)], vr[5], fill=True)

    doc.use(layer="03_emissive")
    doc.polygon([(16, 10), (18, 15), (16, 20), (14, 15)], vr[6], fill=True)
    doc.line(16, 11, 16, 19, "#FFFFFF")
    doc.line(14, 15, 18, 15, "#FFFFFF")

    doc.use(layer="04_highlights")
    doc.rect(19, 10, 20, 10, "#FFD86B")
    doc.rect(11, 20, 12, 20, "#FFD86B")
    doc.line(11, 9, 16, 5, vr[6], pixel_perfect=True)

    return finalize_item_doc(doc, dark_outline="#130826", tint_strength=0.46, rim_brighten=0.20)


def build_dormant_siva_cluster_v2() -> SpriteDocument:
    """Authentic Destiny: Rise of Iron Dormant SIVA Cluster / SIVA Key Fragment:
    Floating matte-obsidian top pyramid cap lifted above an inverted obsidian base pyramid,
    exposing a blazing crimson SIVA diamond slab & curved red SIVA tendrils bridging the gap!"""
    obs = ["#12131C", "#1E2130", "#30364D", "#4A5373", "#6E7BA3"]
    red_bounce = ["#4D1222", "#7D192E"]
    siva = ["#8F0B1E", "#D9162E", "#FF2A3C", "#FF7A66", "#FFF2EB"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    # 1. Floating top pyramid cap (y=4..12)
    top_cap = [(16, 4), (22, 11), (16, 12), (10, 11)]
    doc.polygon(top_cap, obs[1], fill=True)
    # 2. Tendril columns bridging the open gap (y=11..16)
    doc.polygon([(11, 11), (21, 11), (24, 16), (8, 16)], siva[0], fill=True)
    # Carve central & outer air pockets in tendril gap so individual tendrils read!
    doc.rect(15, 13, 17, 14, (0, 0, 0, 0))
    # 3. Glowing exposed crimson SIVA core slab + wide inverted bottom obsidian pyramid (y=15..27)
    doc.polygon([(6, 17), (16, 14), (26, 17), (26, 19), (16, 27), (6, 19)], obs[1], fill=True)

    doc.use(layer="01_body")
    # Top floating matte-obsidian pyramid (left face lit gunmetal, right face dark + red underside glow!)
    doc.polygon([(16, 4), (16, 12), (10, 11)], obs[3], fill=True)
    doc.polygon([(16, 4), (22, 11), (16, 12)], obs[2], fill=True)
    doc.line(11, 11, 16, 12, red_bounce[1]).line(16, 12, 21, 11, red_bounce[0])
    # Wide inverted bottom matte-obsidian pyramid (y=19..27)
    doc.polygon([(6, 19), (16, 21), (16, 27)], obs[2], fill=True)
    doc.polygon([(16, 21), (26, 19), (16, 27)], obs[0], fill=True)
    # Subtle crimson reflection along upper lip of bottom obsidian pyramid
    doc.line(7, 19, 16, 21, red_bounce[1], pixel_perfect=True)
    doc.line(16, 21, 25, 19, red_bounce[0], pixel_perfect=True)

    doc.use(layer="02_facets")
    # Crisp obsidian ridge bevels + dark gap behind tendrils
    doc.polygon([(9, 11), (23, 11), (24, 15), (8, 15)], "#1A0810", fill=True)
    doc.line(16, 5, 11, 10, obs[4], pixel_perfect=True)
    doc.line(7, 19, 16, 26, obs[3], pixel_perfect=True)

    doc.use(layer="03_emissive")
    # Glowing crimson apex tip on top pyramid (exact detail from Rise of Iron icon!)
    doc.polygon([(16, 4), (17, 6), (15, 6)], siva[2], fill=True)
    # Blazing incandescent crimson SIVA core slab sitting on the lower pyramid (y=14..20)!
    doc.polygon([(7, 17), (16, 14), (25, 17), (16, 20)], siva[2], fill=True)
    doc.polygon([(10, 17), (16, 15), (22, 17), (16, 19)], siva[3], fill=True)
    # Curved crimson SIVA tendrils stretching across the open gap between slab and lifted top cap!
    for x0, y0, x1, y1 in [
        (10, 16, 12, 11), (12, 16, 14, 12), (14, 15, 15, 12),
        (18, 15, 17, 12), (20, 16, 18, 12), (22, 16, 20, 11),
    ]:
        doc.line(x0, y0, x1, y1, siva[2], pixel_perfect=True)

    doc.use(layer="04_highlights")
    # White-hot SIVA corner glints on slab + apex
    doc.px(16, 4, siva[4])
    doc.rect(15, 16, 17, 17, siva[4])
    doc.px(9, 17, siva[4]).px(23, 17, siva[4]).px(16, 19, siva[4])

    return finalize_item_doc(doc, dark_outline="#0D0812", tint_strength=0.45, rim_brighten=0.14)


def build_siva_particulate_v2() -> SpriteDocument:
    """Authentic Destiny SIVA Particulate — modeled after the iconic fractured 4-shard SIVA
    diamond logogram (~consume enhance replicate~) with matte-carbon & crimson nanite shards!"""
    obs = ["#141722", "#252B3D", "#3F4866", "#647299"]
    siva = ["#7D0B1B", "#C9142B", "#FF263B", "#FF7D66", "#FFF2EB"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    # Iconic asymmetric fractured SIVA diamond silhouette:
    # 1. Top-left matte-black chevron shard
    tl_shard = [(15, 5), (15, 10), (10, 15), (6, 15)]
    # 2. Bottom-left black-to-crimson shard
    bl_shard = [(11, 16), (11, 21), (7, 25), (7, 20)]
    # 3. Large right crimson & obsidian replicate wing (upper-right + lower-right chevron)
    r_wing = [(17, 5), (26, 14), (16, 24), (16, 18), (20, 14), (17, 11)]
    # Thin dark-red nanite bridge across hollow diamond core so cluster is 100% cohesive (0 orphans)
    doc.polygon([(10, 13), (20, 13), (17, 19), (9, 19)], siva[0], fill=True)
    doc.polygon(tl_shard, obs[1], fill=True)
    doc.polygon(bl_shard, siva[1], fill=True)
    doc.polygon(r_wing, siva[2], fill=True)

    doc.use(layer="01_body")
    # Top-left matte-obsidian HOST shard with crisp gunmetal bevel
    doc.polygon(tl_shard, obs[1], fill=True)
    doc.line(7, 14, 15, 6, obs[3], pixel_perfect=True)
    # Bottom-left gradient CONSUME shard (obsidian top -> crimson bottom)
    doc.polygon(bl_shard, siva[1], fill=True)
    doc.polygon([(11, 16), (11, 18), (7, 21), (7, 20)], obs[1], fill=True)
    # Right ENHANCE / REPLICATE wing (dark crimson-obsidian upper half -> blazing crimson lower half)
    doc.polygon([(17, 5), (26, 14), (20, 14), (17, 11)], siva[1], fill=True)
    doc.polygon([(17, 5), (21, 9), (18, 11), (17, 9)], obs[1], fill=True)
    doc.polygon([(20, 14), (26, 14), (16, 24), (16, 18)], siva[2], fill=True)

    doc.use(layer="02_facets")
    # Hollow negative-space inner SIVA diamond channel with crimson nanite lattice threads
    doc.polygon([(11, 14), (18, 14), (15, 18), (11, 18)], "#170912", fill=True)

    doc.use(layer="03_emissive")
    # Glowing SIVA replication filaments across the inner diamond + radiant crimson edges
    doc.line(11, 14, 19, 14, siva[2])
    doc.line(15, 11, 15, 18, siva[2])
    doc.line(17, 22, 25, 14, siva[3], pixel_perfect=True)
    doc.line(8, 24, 11, 21, siva[3], pixel_perfect=True)

    doc.use(layer="04_highlights")
    doc.rect(14, 14, 15, 15, siva[4])
    doc.px(24, 14, siva[4]).px(17, 22, siva[4]).px(14, 6, obs[3])

    return finalize_item_doc(doc, dark_outline="#0D0814", tint_strength=0.45, rim_brighten=0.16)


def build_polarization_core_v2() -> SpriteDocument:
    """Polarization Core — gleaming golden Orokin Forma interlocking puzzle-cross with cyan Void core."""
    gold = hue_ramp("#E6A428", steps=7, hue_shift=18, dark=0.60, light=0.62, cool_target=18, warm_target=58)
    cyan = ["#1B5C8C", "#32B5E8", "#8CF2FF", "#F0FFFF"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.rounded_rect(11, 5, 20, 26, gold[2], radius=2, fill=True)
    doc.rounded_rect(5, 11, 26, 20, gold[2], radius=2, fill=True)
    for x, y in [(15, 5), (16, 5), (15, 26), (16, 26), (5, 15), (5, 16), (26, 15), (26, 16)]:
        doc.px(x, y, (0, 0, 0, 0))

    # Shade 4 golden Orokin wings + beveled ridges (clipped cleanly to 00_silhouette!)
    doc.use(layer="01_body")
    doc.rect(5, 5, 26, 26, gold[3])
    doc.rect(11, 5, 20, 13, gold[4])    # Top wing bright
    doc.rect(5, 11, 13, 20, gold[4])    # Left wing bright
    doc.rect(18, 11, 26, 20, gold[2])   # Right wing warm bronze
    doc.rect(11, 18, 20, 26, gold[1])   # Bottom wing deep bronze

    doc.use(layer="02_facets")
    # Raised inner Orokin gold plates on each wing
    doc.rect(12, 7, 14, 10, gold[5]).rect(17, 7, 19, 10, gold[4])
    doc.rect(7, 12, 10, 14, gold[5]).rect(7, 17, 10, 19, gold[4])
    doc.rect(21, 12, 24, 14, gold[3]).rect(21, 17, 24, 19, gold[2])
    doc.rect(12, 21, 14, 24, gold[3]).rect(17, 21, 19, 24, gold[1])
    # Dark bronze interlocking puzzle seams framing center Void jewel
    doc.rect(11, 11, 20, 20, gold[0], fill=False)
    doc.line(15, 6, 15, 10, gold[0]).line(16, 21, 16, 25, gold[0])
    doc.line(6, 15, 10, 15, gold[0]).line(21, 16, 25, 16, gold[0])

    doc.use(layer="03_emissive")
    doc.polygon([(16, 12), (19, 15), (16, 19), (12, 15)], cyan[1], fill=True)
    doc.polygon([(16, 13), (18, 15), (16, 18), (14, 15)], cyan[2], fill=True)

    doc.use(layer="04_highlights")
    doc.rect(15, 14, 16, 16, cyan[3])
    doc.line(12, 6, 14, 6, gold[6]).line(6, 12, 6, 14, gold[6])

    return finalize_item_doc(doc, dark_outline="#261408", tint_strength=0.46, rim_brighten=0.22)


def build_telemetry_core_v2() -> SpriteDocument:
    """Banshee-44 Weapon Telemetry Core — angled gunmetal/teal Gunsmith module with cyan reticle lens."""
    steel = hue_ramp("#52627A", steps=6, hue_shift=16, dark=0.55, light=0.52)
    cyan = ["#114B6E", "#1FA2D6", "#66ECFF", "#E8FFFF"]
    brass = ["#7A4E1D", "#DBA038", "#FFE89C"]

    doc = make_item_doc()
    hex_pts = [(11, 5), (20, 5), (26, 11), (26, 20), (20, 26), (11, 26), (5, 20), (5, 11)]
    doc.use(layer="00_silhouette").polygon(hex_pts, steel[1], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(11, 5), (20, 5), (26, 11), (16, 16), (5, 11)], steel[4], fill=True)
    doc.polygon([(5, 11), (16, 16), (11, 26), (5, 20)], steel[3], fill=True)
    doc.polygon([(26, 11), (26, 20), (20, 26), (11, 26), (16, 16)], steel[1], fill=True)
    doc.circle(16, 16, 7, steel[0], fill=True)

    doc.use(layer="02_facets")
    for rx0, ry0, rx1, ry1 in [(7, 9, 9, 10), (22, 9, 24, 10), (7, 21, 9, 22), (22, 21, 24, 22)]:
        doc.rect(rx0, ry0, rx1, ry1, brass[1])
    doc.px(7, 9, brass[2]).px(22, 9, brass[2])

    doc.use(layer="03_emissive")
    doc.circle(16, 16, 6, cyan[0], fill=True)
    doc.circle(16, 16, 5, cyan[1], fill=False)
    doc.line(16, 9, 16, 12, cyan[2]).line(16, 20, 16, 23, cyan[2])
    doc.line(9, 16, 12, 16, cyan[2]).line(20, 16, 23, 16, cyan[2])
    doc.rect(15, 15, 17, 17, cyan[2])

    doc.use(layer="04_highlights")
    doc.px(16, 16, cyan[3]).px(13, 13, cyan[3])
    doc.line(12, 6, 19, 6, steel[5])

    return finalize_item_doc(doc, dark_outline="#0F1726", tint_strength=0.45, rim_brighten=0.20)


def build_foundry_calibration_v2() -> SpriteDocument:
    """City Foundry / Black Armory Calibration Cartridge — notched ROM slate with gold pins & waveform."""
    slate = hue_ramp("#434D66", steps=6, hue_shift=16, dark=0.55, light=0.52)
    gold = ["#80531A", "#E6AC3C", "#FFF4B2"]
    orange = ["#A8381B", "#F26430", "#FFB27A"]
    cyan = ["#0D2A3D", "#1E8AC2", "#66F0FF", "#EAFFFF"]

    doc = make_item_doc()
    card = [(7, 5), (20, 5), (25, 10), (25, 26), (7, 26)]
    doc.use(layer="00_silhouette").polygon(card, slate[1], fill=True)

    doc.use(layer="01_body")
    doc.rect(7, 5, 25, 26, slate[2])
    doc.rect(7, 5, 17, 15, slate[3])
    # Vanguard/Foundry diagonal accent stripe at top-left
    doc.polygon([(7, 5), (14, 5), (7, 12)], orange[1], fill=True)
    doc.line(7, 5, 12, 5, orange[2])

    doc.use(layer="02_facets")
    # Recessed dark screen bezel + bottom gold-pin connector housing
    doc.rect(9, 10, 23, 19, cyan[0], fill=True)
    doc.rect(8, 21, 24, 26, slate[0], fill=True)
    for px_x in (9, 12, 15, 18, 21):
        doc.rect(px_x, 22, px_x + 1, 25, gold[1])
        doc.px(px_x, 22, gold[2])

    doc.use(layer="03_emissive")
    doc.line(10, 17, 13, 14, cyan[2], pixel_perfect=True)
    doc.line(13, 14, 15, 16, cyan[2], pixel_perfect=True)
    doc.line(15, 16, 19, 11, cyan[2], pixel_perfect=True)
    doc.line(19, 11, 22, 13, cyan[3], pixel_perfect=True)
    doc.line(10, 18, 22, 18, cyan[1])

    doc.use(layer="04_highlights")
    doc.px(19, 11, "#FFFFFF").px(22, 13, "#FFFFFF")
    doc.line(15, 6, 19, 6, slate[4])

    return finalize_item_doc(doc, dark_outline="#111421", tint_strength=0.44, rim_brighten=0.18)


def build_munition_core_v2() -> SpriteDocument:
    """Pressurized Ordnance Munition Core — brass-capped heavy plasma fuel cylinder."""
    iron = hue_ramp("#464D5E", steps=6, hue_shift=16, dark=0.55, light=0.50)
    brass = hue_ramp("#C9882C", steps=6, hue_shift=18, dark=0.55, light=0.58)
    solar = ["#7A1F0E", "#D94E1F", "#FF9429", "#FFE169", "#FFFFE8"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.rounded_rect(8, 5, 23, 26, iron[1], radius=2, fill=True)
    doc.rect(12, 4, 19, 5, brass[2])

    doc.use(layer="01_body")
    doc.band_dither(8, 8, 23, 23, [iron[3], iron[4], iron[2], iron[1], iron[0]], axis="h", strip=0.18)
    doc.band_dither(8, 5, 23, 8, [brass[3], brass[5], brass[3], brass[1]], axis="h", strip=0.15)
    doc.band_dither(8, 23, 23, 26, [brass[3], brass[4], brass[2], brass[1]], axis="h", strip=0.15)
    doc.rect(12, 4, 19, 5, brass[4])

    doc.use(layer="02_facets")
    doc.rect(11, 10, 20, 21, iron[0])
    doc.line(8, 13, 11, 13, iron[0]).line(20, 13, 23, 13, iron[0])
    doc.line(8, 18, 11, 18, iron[0]).line(20, 18, 23, 18, iron[0])

    doc.use(layer="03_emissive")
    doc.rect(12, 11, 19, 20, solar[1])
    doc.rect(13, 12, 18, 19, solar[2])
    doc.rect(14, 13, 17, 18, solar[3])
    doc.line(12, 15, 19, 15, iron[1])

    doc.use(layer="04_highlights")
    doc.line(15, 13, 15, 14, solar[4]).line(15, 16, 15, 18, solar[4])
    doc.line(10, 6, 10, 7, brass[5])

    return finalize_item_doc(doc, dark_outline="#18121E", tint_strength=0.44, rim_brighten=0.18)


def build_faction_bio_gel_v2() -> SpriteDocument:
    """Faction Bio-Gel — glass-and-titanium containment cylinder with luminous emerald specimen gel."""
    alloy = hue_ramp("#5A687D", steps=6, hue_shift=16, dark=0.55, light=0.55)
    gel = hue_ramp("#2BE868", steps=6, hue_shift=22, dark=0.58, light=0.62, cool_target=190, warm_target=72)
    glass_dark = "#132E36"

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.rounded_rect(9, 6, 22, 26, alloy[1], radius=2, fill=True)
    doc.rect(13, 4, 18, 6, alloy[2])

    doc.use(layer="01_body")
    doc.band_dither(9, 6, 22, 9, [alloy[3], alloy[5], alloy[3], alloy[1]], axis="h", strip=0.15)
    doc.band_dither(9, 23, 22, 26, [alloy[3], alloy[4], alloy[2], alloy[1]], axis="h", strip=0.15)
    doc.rect(13, 4, 18, 5, alloy[4])
    doc.rect(10, 10, 21, 22, glass_dark)

    doc.use(layer="03_emissive")
    doc.band_dither(10, 13, 21, 22, [gel[3], gel[4], gel[2], gel[1]], axis="h", strip=0.20)
    doc.line(11, 12, 20, 12, gel[5])
    doc.rect(15, 18, 16, 19, gel[5])
    doc.rect(17, 15, 18, 16, gel[4])

    doc.use(layer="02_facets")
    doc.line(9, 10, 9, 22, alloy[3]).line(22, 10, 22, 22, alloy[1])

    doc.use(layer="04_highlights")
    doc.line(11, 10, 11, 21, "#E8FFF8")
    doc.px(11, 12, "#FFFFFF").px(15, 18, "#FFFFFF")

    return finalize_item_doc(doc, dark_outline="#0D1C22", tint_strength=0.45, rim_brighten=0.18)


def build_maintenance_kit_v2() -> SpriteDocument:
    """Banshee-44 / Vanguard Field Maintenance Kit — tactical gun-cleaning case with wrench & bore-rod."""
    case_r = hue_ramp("#4C5870", steps=6, hue_shift=16, dark=0.55, light=0.52)
    vang_orange = hue_ramp("#F06E28", steps=5, hue_shift=16, dark=0.52, light=0.55)
    steel = ["#8D9BB5", "#C8D6EB", "#F2F7FF"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.rounded_rect(5, 9, 26, 25, case_r[1], radius=2, fill=True)
    doc.rect(12, 6, 19, 9, case_r[2], fill=False)
    doc.line(12, 7, 19, 7, case_r[3])

    doc.use(layer="01_body")
    doc.rect(5, 9, 26, 25, case_r[2])
    doc.rect(5, 9, 26, 13, case_r[3])
    doc.rect(12, 6, 19, 8, case_r[3])
    # Bold Vanguard orange identification stripes across lid shoulders
    doc.rect(6, 10, 11, 13, vang_orange[2])
    doc.rect(20, 10, 25, 13, vang_orange[2])
    doc.line(5, 14, 26, 14, case_r[0])

    doc.use(layer="02_facets")
    for lx in (9, 21):
        doc.rect(lx, 13, lx + 1, 16, steel[1])
        doc.px(lx, 13, steel[2])
    doc.rounded_rect(11, 15, 20, 23, case_r[0], radius=1, fill=True)

    doc.use(layer="03_emissive")
    # Crisp Gunsmith crossed Wrench & Bore-Cleaning Rod emblem
    doc.line(13, 21, 18, 16, steel[1], pixel_perfect=True)
    doc.px(18, 17, steel[2]).px(17, 16, steel[2])
    doc.line(13, 16, 18, 21, vang_orange[3], pixel_perfect=True)
    doc.px(12, 16, vang_orange[4]).px(13, 17, vang_orange[3])

    doc.use(layer="04_highlights")
    doc.line(7, 9, 24, 9, case_r[4])
    doc.line(13, 6, 18, 6, case_r[5])

    return finalize_item_doc(doc, dark_outline="#111522", tint_strength=0.44, rim_brighten=0.18)


def build_fieldron_cell_v2() -> SpriteDocument:
    """Corpus Fieldron Containment Cell — angled blue-pewter magnetic bottle with electric-cyan coil."""
    pewter = hue_ramp("#5E728C", steps=6, hue_shift=16, dark=0.55, light=0.52)
    cyan = ["#0E3B59", "#1EB6F2", "#7CF4FF", "#F0FFFF"]
    brass = ["#8C6223", "#E6B245", "#FFF2A6"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.capsule(9, 22, 22, 9, 5.2, 5.2, pewter[1])

    doc.use(layer="01_body")
    doc.capsule(9, 22, 22, 9, 5.2, 5.2, pewter[2])
    # Stepped Corpus end-caps (bottom-left and top-right)
    doc.polygon([(4, 19), (12, 27), (15, 24), (7, 16)], pewter[3], fill=True)
    doc.polygon([(16, 7), (24, 15), (27, 12), (19, 4)], pewter[4], fill=True)

    doc.use(layer="02_facets")
    # Dark magnetic coil chamber in middle + gold Corpus bus contacts
    doc.polygon([(9, 17), (14, 22), (22, 14), (17, 9)], cyan[0], fill=True)
    doc.rect(7, 21, 9, 22, brass[1])
    doc.rect(21, 8, 23, 9, brass[1])
    doc.px(7, 21, brass[2]).px(21, 8, brass[2])

    doc.use(layer="03_emissive")
    doc.capsule(12, 19, 19, 12, 2.0, 2.0, cyan[1])
    doc.line(11, 18, 18, 11, cyan[2], pixel_perfect=True)
    doc.line(13, 18, 18, 13, cyan[3], pixel_perfect=True)
    # Dark magnetic ring separators across plasma beam
    doc.line(12, 15, 16, 19, pewter[0], pixel_perfect=True)
    doc.line(15, 12, 19, 16, pewter[0], pixel_perfect=True)

    doc.use(layer="04_highlights")
    doc.line(8, 17, 18, 7, pewter[5], pixel_perfect=True)
    doc.px(15, 15, "#FFFFFF")

    return finalize_item_doc(doc, dark_outline="#0E1726", tint_strength=0.45, rim_brighten=0.20)


# ==============================================================================
# PART 2: 9 BESPOKE 8.0 EXOTIC ARMOR GUI ITEM SPRITES (32x32)
# ==============================================================================

def build_celestial_nighthawk_v2() -> SpriteDocument:
    """Celestial Nighthawk — sculpted ivory-and-gold Hunter raptor helmet with curved hawk beak & Solar eyes."""
    ivory = hue_ramp("#E6DCC8", steps=6, hue_shift=16, dark=0.52, light=0.50, cool_target=235, warm_target=52)
    crimson = hue_ramp("#C23B2E", steps=5, hue_shift=16, dark=0.50, light=0.48)
    gold = ["#7D5218", "#D99B2E", "#FFE88A"]
    solar = ["#9E2A0B", "#FF6E1A", "#FFD24D", "#FFFFEB"]

    doc = make_item_doc()
    helm = [
        (16, 5), (23, 7), (25, 13), (24, 20), (20, 23),
        (16, 27), (12, 23), (7, 20), (6, 13), (9, 7),
    ]
    doc.use(layer="00_silhouette").polygon(helm, ivory[2], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(16, 5), (16, 24), (12, 23), (7, 20), (6, 13), (9, 7)], ivory[4], fill=True)
    doc.polygon([(16, 5), (23, 7), (25, 13), (24, 20), (20, 23), (16, 24)], ivory[2], fill=True)
    # Crimson raptor forehead plumage & lower cheek plates
    doc.polygon([(14, 5), (18, 5), (17, 12), (15, 12)], crimson[2], fill=True)
    doc.polygon([(7, 17), (12, 18), (12, 23), (7, 20)], crimson[1], fill=True)
    doc.polygon([(24, 17), (19, 18), (19, 23), (24, 20)], crimson[0], fill=True)

    doc.use(layer="02_facets")
    # Dark eye recesses + golden V-shaped raptor brow + sharp central hawk beak plunging to (16, 27)
    doc.rect(9, 14, 22, 17, "#1F1412")
    doc.polygon([(8, 12), (16, 15), (23, 12), (22, 14), (16, 16), (9, 14)], gold[1], fill=True)
    doc.polygon([(14, 15), (18, 15), (19, 21), (16, 27), (13, 21)], ivory[5], fill=True)
    doc.polygon([(16, 15), (18, 15), (19, 21), (16, 27)], ivory[3], fill=True)
    doc.line(16, 14, 16, 26, gold[2])

    doc.use(layer="03_emissive")
    # Blazing Solar-orange predatory raptor eyes
    doc.line(10, 15, 13, 16, solar[1]).px(11, 15, solar[2]).px(12, 15, solar[3])
    doc.line(21, 15, 18, 16, solar[1]).px(20, 15, solar[2]).px(19, 15, solar[3])

    doc.use(layer="04_highlights")
    doc.line(10, 7, 13, 6, "#FFFFFF", pixel_perfect=True)

    return finalize_item_doc(doc, dark_outline="#1A1114", tint_strength=0.45, rim_brighten=0.18)


def build_nezarecs_sin_v2() -> SpriteDocument:
    """Nezarec's Sin — iconic Abyssal Warlock helmet with twin tall sweeping curved horns & Void visor."""
    plum = hue_ramp("#663378", steps=6, hue_shift=20, dark=0.58, light=0.55, cool_target=255, warm_target=330)
    horn = hue_ramp("#CFAD80", steps=6, hue_shift=16, dark=0.52, light=0.55)
    void_g = ["#681EE0", "#C46BFF", "#F6D9FF"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.capsule(10, 14, 5, 8, 2.5, 1.5, horn[2])
    doc.capsule(5, 8, 7, 4, 1.5, 1.0, horn[3])
    doc.capsule(21, 14, 26, 8, 2.5, 1.5, horn[1])
    doc.capsule(26, 8, 24, 4, 1.5, 1.0, horn[2])
    doc.polygon([(11, 10), (20, 10), (22, 17), (19, 25), (16, 27), (12, 25), (9, 17)], plum[2], fill=True)

    doc.use(layer="01_body")
    doc.capsule(10, 14, 5, 8, 2.5, 1.5, horn[3])
    doc.capsule(5, 8, 7, 4, 1.5, 1.0, horn[4])
    doc.capsule(21, 14, 26, 8, 2.5, 1.5, horn[2])
    doc.capsule(26, 8, 24, 4, 1.5, 1.0, horn[3])
    doc.polygon([(11, 10), (16, 10), (16, 27), (12, 25), (9, 17)], plum[3], fill=True)
    doc.polygon([(16, 10), (20, 10), (22, 17), (19, 25), (16, 27)], plum[1], fill=True)

    doc.use(layer="02_facets")
    doc.line(6, 5, 5, 8, horn[5], pixel_perfect=True)
    doc.line(5, 8, 9, 13, horn[4], pixel_perfect=True)
    doc.line(13, 11, 13, 24, plum[4]).line(18, 11, 18, 24, plum[2])

    doc.use(layer="03_emissive")
    doc.line(15, 12, 15, 23, void_g[1]).line(16, 12, 16, 23, void_g[0])
    doc.rect(14, 15, 17, 16, void_g[1])
    doc.px(15, 15, void_g[2]).px(16, 15, void_g[2])

    doc.use(layer="04_highlights")
    doc.px(7, 4, horn[5]).px(24, 4, horn[4])

    return finalize_item_doc(doc, dark_outline="#140A1F", tint_strength=0.45, rim_brighten=0.18)


def build_actium_war_rig_v2() -> SpriteDocument:
    """Actium War Rig — olive-drab Titan assault chestplate crossed by dual brass Auto Rifle ammo belts."""
    olive = hue_ramp("#576B50", steps=6, hue_shift=16, dark=0.55, light=0.52)
    gunm = hue_ramp("#3E4652", steps=5, hue_shift=14, dark=0.52, light=0.45)
    brass = ["#6E4A16", "#C98B28", "#FFD066", "#FFF7C2"]

    doc = make_item_doc()
    chest = [
        (7, 6), (12, 6), (14, 8), (17, 8), (19, 6), (24, 6),
        (27, 10), (26, 17), (23, 26), (8, 26), (5, 17), (4, 10),
    ]
    doc.use(layer="00_silhouette").polygon(chest, olive[1], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(4, 10), (12, 6), (12, 16), (5, 17)], olive[4], fill=True)
    doc.polygon([(19, 6), (27, 10), (26, 17), (19, 16)], olive[2], fill=True)
    doc.rect(8, 8, 23, 26, olive[2])
    doc.rect(8, 8, 15, 21, olive[3])
    # Tactical lower mag pouches
    for px_x in (9, 14, 19):
        doc.rect(px_x, 20, px_x + 3, 25, gunm[1])
        doc.line(px_x, 20, px_x + 3, 20, gunm[3])

    doc.use(layer="02_facets")
    # Dark feed chutes for dual X-crossed Auto Rifle ammunition belts
    doc.capsule(8, 8, 22, 19, 1.8, 1.8, gunm[0])
    doc.capsule(23, 8, 9, 19, 1.8, 1.8, gunm[0])

    doc.use(layer="03_emissive")
    # Gleaming brass-linked rifle cartridges along both bandoliers!
    for t in range(7):
        x1 = 9 + t * 2
        y1 = 8 + int(t * 1.6)
        doc.line(x1 - 1, y1 + 1, x1 + 1, y1 - 1, brass[2])
        x2 = 22 - t * 2
        y2 = 8 + int(t * 1.6)
        doc.line(x2 - 1, y2 - 1, x2 + 1, y2 + 1, brass[1])

    doc.use(layer="04_highlights")
    doc.px(11, 10, brass[3]).px(15, 13, brass[3]).px(19, 10, brass[3])
    doc.line(8, 6, 11, 6, olive[5])

    return finalize_item_doc(doc, dark_outline="#131A14", tint_strength=0.44, rim_brighten=0.18)


def build_heart_of_inmost_light_v2() -> SpriteDocument:
    """Heart of Inmost Light — silver-slate Titan cuirass fractured with blazing blue-white Light fissures."""
    plate = hue_ramp("#7A8A9E", steps=6, hue_shift=16, dark=0.55, light=0.52)
    gold = ["#786138", "#C9AC6E"]
    light = ["#1F8CE0", "#7CE8FF", "#E8FFFF", "#FFFFFF"]

    doc = make_item_doc()
    cuirass = [
        (6, 7), (12, 6), (14, 8), (17, 8), (19, 6), (25, 7),
        (27, 12), (24, 20), (21, 26), (10, 26), (7, 20), (4, 12),
    ]
    doc.use(layer="00_silhouette").polygon(cuirass, plate[1], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(4, 12), (12, 6), (16, 9), (16, 26), (10, 26), (7, 20)], plate[4], fill=True)
    doc.polygon([(16, 9), (19, 6), (25, 7), (27, 12), (24, 20), (21, 26), (16, 26)], plate[2], fill=True)
    doc.line(11, 7, 14, 9, gold[1]).line(20, 7, 17, 9, gold[0])

    doc.use(layer="02_facets")
    doc.polygon([(12, 10), (20, 10), (19, 19), (13, 21)], plate[0], fill=True)

    doc.use(layer="03_emissive")
    doc.polygon([(14, 11), (18, 11), (17, 17), (15, 18)], light[1], fill=True)
    doc.line(16, 14, 9, 9, light[1], pixel_perfect=True)
    doc.line(16, 14, 23, 10, light[1], pixel_perfect=True)
    doc.line(16, 16, 11, 23, light[1], pixel_perfect=True)
    doc.line(16, 16, 20, 23, light[0], pixel_perfect=True)

    doc.use(layer="04_highlights")
    doc.rect(15, 12, 17, 15, light[3])
    doc.px(12, 11, light[2]).px(19, 12, light[2]).px(14, 19, light[2])

    return finalize_item_doc(doc, dark_outline="#111826", tint_strength=0.46, rim_brighten=0.20)


def build_synthoceps_v2() -> SpriteDocument:
    """Synthoceps — biotic dark-plum Titan plate/pauldrons pulsing with glowing magenta-violet muscle veins."""
    shell = hue_ramp("#524363", steps=6, hue_shift=18, dark=0.55, light=0.52)
    vein = ["#A626C2", "#F55EFF", "#FFC4FF", "#FFFFFF"]

    doc = make_item_doc()
    sil = [
        (4, 10), (9, 5), (13, 8), (18, 8), (22, 5), (27, 10),
        (27, 18), (22, 25), (9, 25), (4, 18),
    ]
    doc.use(layer="00_silhouette").polygon(sil, shell[1], fill=True)

    doc.use(layer="01_body")
    doc.rect(10, 8, 21, 25, shell[1])
    doc.rect(10, 8, 15, 24, shell[2])
    doc.ellipse(4, 6, 13, 19, shell[3], fill=True)
    doc.ellipse(18, 6, 27, 19, shell[2], fill=True)

    doc.use(layer="02_facets")
    doc.line(8, 7, 9, 17, shell[0], pixel_perfect=True)
    doc.line(23, 7, 22, 17, shell[0], pixel_perfect=True)
    doc.polygon([(13, 12), (18, 12), (17, 22), (14, 22)], shell[0], fill=True)

    doc.use(layer="03_emissive")
    # Glowing bioluminescent purple-magenta neural muscle veins!
    for x0, y0, x1, y1 in [
        (8, 7, 10, 16), (6, 11, 9, 14), (10, 12, 15, 16),
        (23, 7, 21, 16), (25, 11, 22, 14), (21, 12, 16, 16),
        (15, 16, 14, 23), (16, 16, 18, 23),
    ]:
        doc.line(x0, y0, x1, y1, vein[1], pixel_perfect=True)

    doc.use(layer="04_highlights")
    for px_x, px_y in [(8, 9), (9, 13), (15, 16), (23, 9), (22, 13), (16, 19)]:
        doc.px(px_x, px_y, vein[2])
    doc.px(15, 15, vein[3])

    return finalize_item_doc(doc, dark_outline="#160E21", tint_strength=0.45, rim_brighten=0.18)


def build_necrotic_grip_v2() -> SpriteDocument:
    """Necrotic Grip — chitinous Weapons-of-Sorrow Warlock rig wreathed in emerald soulfire & bone talons."""
    chitin = hue_ramp("#2E3B33", steps=6, hue_shift=18, dark=0.55, light=0.48)
    bone = hue_ramp("#C7BFA4", steps=5, hue_shift=14, dark=0.48, light=0.52)
    poison = ["#137A3E", "#2CE874", "#9EFFBE", "#EEFFF4"]

    doc = make_item_doc()
    sil = [
        (6, 7), (12, 5), (19, 5), (25, 7), (27, 14),
        (24, 23), (20, 26), (11, 26), (7, 23), (4, 14),
    ]
    doc.use(layer="00_silhouette").polygon(sil, chitin[1], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(4, 14), (6, 7), (16, 5), (16, 26), (11, 26), (7, 23)], chitin[3], fill=True)
    doc.polygon([(16, 5), (25, 7), (27, 14), (24, 23), (20, 26), (16, 26)], chitin[1], fill=True)

    doc.use(layer="02_facets")
    for ry in (9, 13, 17):
        doc.line(7, ry, 13, ry + 2, bone[3], pixel_perfect=True)
        doc.line(24, ry, 18, ry + 2, bone[2], pixel_perfect=True)

    doc.use(layer="03_emissive")
    doc.polygon([(14, 11), (18, 11), (17, 20), (14, 20)], poison[0], fill=True)
    doc.line(15, 8, 16, 23, poison[1], pixel_perfect=True)
    doc.line(9, 15, 14, 13, poison[1], pixel_perfect=True)
    doc.line(22, 15, 17, 13, poison[1], pixel_perfect=True)
    doc.line(11, 22, 15, 18, poison[2], pixel_perfect=True)

    doc.use(layer="04_highlights")
    doc.rect(15, 13, 16, 15, poison[3])
    doc.px(10, 14, poison[2]).px(21, 14, poison[2])

    return finalize_item_doc(doc, dark_outline="#0B1A12", tint_strength=0.45, rim_brighten=0.18)


def build_lucky_pants_v2() -> SpriteDocument:
    """Lucky Pants — twin-leg Gunslinger leather chaps, brass cartridge belt, spurs, & holstered Hand Cannon!"""
    leather = hue_ramp("#875636", steps=6, hue_shift=16, dark=0.55, light=0.52)
    cloth = hue_ramp("#384052", steps=5, hue_shift=14, dark=0.50, light=0.45)
    brass = ["#7D5318", "#E6AC38", "#FFF099"]
    steel = ["#556070", "#A6B6CC", "#F0F6FF"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    # Distinct separated left leg (8..13) & right leg (17..22) + thigh holster (22..26)!
    doc.rect(8, 5, 22, 12, cloth[1])
    doc.rect(8, 11, 13, 26, leather[2])
    doc.rect(17, 11, 22, 26, leather[1])
    doc.polygon([(21, 11), (26, 13), (25, 20), (21, 19)], leather[0], fill=True)

    doc.use(layer="01_body")
    doc.rect(8, 8, 22, 13, cloth[2])
    # Warm chestnut leather chaps down left & right legs
    doc.rect(8, 12, 13, 26, leather[3])
    doc.rect(17, 12, 22, 26, leather[2])
    # Slanted frontier gunbelt across waist
    doc.polygon([(8, 5), (22, 6), (22, 9), (8, 8)], leather[0], fill=True)

    doc.use(layer="02_facets")
    # Brass belt buckle + individual brass revolver cartridges along belt!
    doc.rect(14, 6, 16, 8, brass[1]).px(15, 6, brass[2])
    for bx in (9, 11, 18, 20):
        doc.line(bx, 6, bx, 7, brass[2])
    # Right-thigh holster + horizontal leather thigh strap
    doc.polygon([(21, 12), (26, 14), (25, 20), (21, 19)], leather[0], fill=True)
    doc.line(17, 15, 24, 15, leather[4])

    doc.use(layer="03_emissive")
    # Gleaming Hand Cannon grip & frame peeking from right-thigh holster + gold boot spurs!
    doc.line(22, 10, 25, 12, steel[1], pixel_perfect=True)
    doc.rect(23, 12, 24, 17, steel[2])
    doc.rect(8, 24, 9, 25, brass[2]).rect(21, 24, 22, 25, brass[1])

    doc.use(layer="04_highlights")
    doc.line(9, 13, 9, 23, leather[4])
    doc.px(23, 12, "#FFFFFF")

    return finalize_item_doc(doc, dark_outline="#1F120C", tint_strength=0.45, rim_brighten=0.18)


def build_lion_rampant_v2() -> SpriteDocument:
    """Lion Rampant — white-enamel & crimson Knight jump-jet greaves with glowing rocket vernier nozzles."""
    enamel = hue_ramp("#DCE3ED", steps=6, hue_shift=14, dark=0.50, light=0.50)
    crimson = hue_ramp("#D9382E", steps=5, hue_shift=16, dark=0.52, light=0.50)
    jet = ["#3E4657", "#8896AD"]
    flame = ["#FF591F", "#FFC43D", "#FFFFE0"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.rounded_rect(7, 7, 13, 25, enamel[2], radius=1, fill=True)
    doc.rounded_rect(18, 7, 24, 25, enamel[1], radius=1, fill=True)
    doc.rect(5, 22, 13, 26, enamel[2])
    doc.rect(18, 22, 26, 26, enamel[1])
    doc.rect(4, 12, 7, 21, jet[0])
    doc.rect(24, 12, 27, 21, jet[0])

    doc.use(layer="01_body")
    doc.rect(7, 7, 13, 25, enamel[4])
    doc.rect(18, 7, 24, 25, enamel[3])
    doc.rect(5, 22, 13, 25, enamel[3])
    doc.rect(18, 22, 26, 25, enamel[2])
    # Bold crimson heraldic stripes down both Knight shins!
    doc.rect(10, 8, 12, 23, crimson[2])
    doc.rect(19, 8, 21, 23, crimson[1])
    doc.line(5, 26, 13, 26, jet[0]).line(18, 26, 26, 26, jet[0])

    doc.use(layer="02_facets")
    doc.polygon([(7, 7), (13, 7), (12, 11), (8, 11)], enamel[5], fill=True)
    doc.polygon([(18, 7), (24, 7), (23, 11), (19, 11)], enamel[4], fill=True)
    doc.rect(4, 12, 6, 19, jet[1])
    doc.rect(25, 12, 27, 19, jet[0])

    doc.use(layer="03_emissive")
    doc.rect(4, 19, 6, 21, flame[0]).px(5, 20, flame[2]).px(5, 19, flame[1])
    doc.rect(25, 19, 27, 21, flame[0]).px(26, 20, flame[2]).px(26, 19, flame[1])

    doc.use(layer="04_highlights")
    doc.line(8, 8, 8, 21, "#FFFFFF")

    return finalize_item_doc(doc, dark_outline="#141824", tint_strength=0.45, rim_brighten=0.16)


def build_gauss_redline_plating_v2() -> SpriteDocument:
    """Gauss Redline Plating — aerodynamic chrome-and-gold Warframe kinetic greaves with open cyan Redline fins."""
    chrome = hue_ramp("#B8C7DB", steps=6, hue_shift=16, dark=0.55, light=0.52)
    gold = ["#8C6422", "#E6B245", "#FFF4B2"]
    cyan = ["#1478B8", "#38E4FF", "#B8FFFF", "#FFFFFF"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    doc.polygon([(8, 6), (13, 6), (13, 26), (6, 26), (7, 16)], chrome[2], fill=True)
    doc.polygon([(18, 6), (23, 6), (24, 16), (25, 26), (18, 26)], chrome[1], fill=True)
    doc.polygon([(3, 10), (8, 12), (8, 19), (4, 16)], cyan[0], fill=True)
    doc.polygon([(28, 10), (23, 12), (23, 19), (27, 16)], cyan[0], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(8, 6), (13, 6), (13, 26), (6, 26)], chrome[4], fill=True)
    doc.polygon([(18, 6), (23, 6), (25, 26), (18, 26)], chrome[2], fill=True)
    doc.rect(8, 14, 13, 16, chrome[0])
    doc.rect(18, 14, 23, 16, chrome[0])

    doc.use(layer="02_facets")
    doc.line(8, 7, 13, 9, gold[1], pixel_perfect=True)
    doc.line(23, 7, 18, 9, gold[1], pixel_perfect=True)
    doc.px(9, 7, gold[2]).px(22, 7, gold[2])

    doc.use(layer="03_emissive")
    doc.line(4, 11, 7, 14, cyan[1], pixel_perfect=True)
    doc.line(4, 14, 7, 17, cyan[2], pixel_perfect=True)
    doc.line(27, 11, 24, 14, cyan[1], pixel_perfect=True)
    doc.line(27, 14, 24, 17, cyan[2], pixel_perfect=True)
    doc.line(10, 17, 10, 24, cyan[1]).line(21, 17, 21, 24, cyan[1])

    doc.use(layer="04_highlights")
    doc.px(5, 12, cyan[3]).px(26, 12, cyan[3])
    doc.line(9, 8, 9, 13, "#FFFFFF")

    return finalize_item_doc(doc, dark_outline="#101826", tint_strength=0.45, rim_brighten=0.18)


def enhance_set_armor_gui_icons_v2() -> list[tuple[str, dict]]:
    """Upgrade the 36 8.0 Set Armor 32x32 GUI icons via PixelForge rim_light + selout + contrast boost."""
    set_ids = [
        "scavengers_hood", "patched_field_vest", "drifters_cargo_pants", "worn_frontier_boots",
        "militia_visor", "riveted_chestplate", "tactical_greaves", "ironshod_sabatons",
        "outrider_cowl", "transference_cuirass", "agile_tassets", "mag_latch_spurs",
        "knight_errant_helm", "vanguard_field_plate", "rangers_braced_legs", "pathfinder_boots",
        "solaris_rebreather", "coolant_exo_harness", "rig_jockey_trousers", "magnetic_workboots",
        "iron_companion_helm", "iron_companion_vestments", "ironbreed_greaves", "wolfswood_boots",
        "dex_vanguard_neuroptics", "orokin_alloy_carapace", "gilded_cuisses", "prime_parkour_greaves",
        "cosmoclast_helm", "cosmoclast_plate", "nanomania_cuisses", "splicers_stride",
        "crown_of_the_first_disciple", "vestments_of_the_upended", "subjugators_greaves", "treads_of_finality",
    ]
    results = []
    for aid in set_ids:
        src_path = Path("/tmp/new_armor_projected_icons") / f"{aid}.png"
        if not src_path.exists():
            src_path = ITEM_DIR / f"{aid}.png"
        base_im = Image.open(src_path).convert("RGBA")
        bbox = base_im.getbbox()
        doc = SpriteDocument(32, 32)
        doc.ensure_rig_layers(["01_body", "05_outline"])
        if bbox:
            bw, bh = bbox[2] - bbox[0], bbox[3] - bbox[1]
            cropped = base_im.crop(bbox)
            px = cropped.load()
            for yy in range(bh):
                for xx in range(bw):
                    r, g, b, a = px[xx, yy]
                    if a > 0:
                        t = ((bw - xx) + (bh - yy)) / max(1, bw + bh)
                        gain = 0.86 + 0.34 * t
                        nr = min(255, max(0, int(r * gain)))
                        ng = min(255, max(0, int(g * gain)))
                        nb = min(255, max(0, int(b * gain)))
                        px[xx, yy] = (nr, ng, nb, 255)
            ox = (32 - bw) // 2
            oy = (32 - bh) // 2
            doc.use(layer="01_body").paste_image(cropped, ox, oy)
            doc.rim_light(light_dir=(-1, -1), brighten=0.26)
            doc.use(layer="05_outline").selout(
                dark_color="#121320",
                light_dir=(-1, -1),
                tint_strength=0.45,
                composite_mode=True,
            )
            doc.harden_alpha(128)
            rep = save_doc(doc, ITEM_DIR / f"{aid}.png", "armor_sets")
            results.append((aid, rep))
    return results


# ==============================================================================
# PART 3: 23 ENERGY BINDER ABILITY GUI SPRITES (32x32 PURE #FFFFFF BINARY ALPHA)
# ==============================================================================

W = (255, 255, 255, 255)
E = (0, 0, 0, 0)


def make_glyph_doc() -> SpriteDocument:
    doc = SpriteDocument(32, 32)
    doc.ensure_rig_layers(["00_primary_form", "01_secondary_energy"])
    return doc


def clean_glyph(doc: SpriteDocument) -> SpriteDocument:
    """Enforce pure #FFFFFF binary alpha and remove any accidental 1px orphans."""
    doc.harden_alpha(128)
    doc.despeckle(min_cluster=2)
    for fr in doc.frames:
        for _, im in fr.cels.items():
            px = im.load()
            for y in range(doc.height):
                for x in range(doc.width):
                    if px[x, y][3] > 0:
                        px[x, y] = W
    return doc


def glyph_golden_gun() -> SpriteDocument:
    """45°-angled Last Word Hand Cannon silhouette wreathed in swept Solar flame trails (with clean negative space)."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    # 45° angled Hand Cannon barrel + heavy underbarrel lug (bottom-left grip -> top-right muzzle)
    doc.capsule(12, 18, 26, 6, 1.8, 1.4, W)
    doc.capsule(15, 19, 24, 11, 1.1, 0.9, W)
    # Revolver cylinder + curved western grip + fanned hammer
    doc.circle(13, 18, 3, W, fill=True)
    doc.capsule(10, 21, 7, 27, 2.1, 1.6, W)
    doc.line(9, 16, 7, 15, W).line(9, 17, 7, 16, W)  # fanned hammer spur
    # Trigger guard loop with crisp 2x2 negative-space cutout!
    doc.rect(12, 21, 16, 24, W, fill=False)
    doc.rect(13, 22, 15, 23, E)
    # Cylinder flutes & front sight blade
    doc.px(13, 17, E).px(14, 19, E)
    doc.rect(25, 4, 26, 5, W)

    doc.use(layer="01_secondary_energy")
    # 3 swept Solar flame plumes separated from barrel by crisp negative space so silhouette reads at 16x16!
    doc.polygon([(19, 8), (14, 5), (8, 6), (12, 8), (16, 8)], W, fill=True)
    doc.polygon([(14, 12), (9, 10), (4, 11), (8, 13), (12, 13)], W, fill=True)
    doc.polygon([(23, 5), (19, 2), (14, 3), (18, 4), (21, 5)], W, fill=True)
    # Ensure 1px clean air gap between flame plumes and upper barrel edge
    doc.line(13, 14, 21, 7, E, pixel_perfect=True)
    return clean_glyph(doc)


def glyph_nova_bomb_cataclysm() -> SpriteDocument:
    """Fracturing central Void singularity sphere with clean air collar hurling 5 radial Axion seeker orbs."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.circle(16, 16, 5, W, fill=True)
    doc.polygon([(16, 12), (18, 16), (16, 20), (14, 16)], E, fill=True)
    doc.rect(15, 15, 17, 17, W)

    doc.use(layer="01_secondary_energy")
    # 5 distinct radial Axion seeker orbs with curved comet tails (separated cleanly from central core!)
    seekers = [
        (16, 4, 13, 7),
        (27, 11, 24, 8),
        (24, 25, 25, 21),
        (8, 25, 7, 21),
        (5, 11, 8, 8),
    ]
    for sx, sy, tx, ty in seekers:
        doc.circle(sx, sy, 2, W, fill=True)
        doc.line(sx, sy, tx, ty, W, pixel_perfect=True)
    return clean_glyph(doc)


def glyph_thundercrash() -> SpriteDocument:
    """Missile Titan diving headfirst diagonally with 2px air gap behind a supersonic Arc shockwave cone."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    # Diving Titan body (shifted 2px up-left so shockwave cone ahead has crisp separation!)
    doc.circle(20, 20, 2, W, fill=True)
    doc.capsule(18, 18, 11, 11, 2.8, 1.6, W)
    doc.capsule(15, 18, 8, 15, 1.1, 0.9, W)   # swept left arm
    doc.capsule(18, 15, 15, 8, 1.1, 0.9, W)   # swept right arm
    doc.capsule(11, 11, 5, 6, 1.3, 0.9, W)    # trailing legs

    doc.use(layer="01_secondary_energy")
    # Crisp 2px-thick parabolic supersonic Arc shockwave bow-wave ahead of Titan at (26, 26)!
    doc.capsule(26, 16, 27, 25, 1.0, 1.2, W)
    doc.capsule(27, 25, 25, 27, 1.2, 1.2, W)
    doc.capsule(25, 27, 16, 26, 1.2, 1.0, W)
    # Trailing Arc lightning bolts in wake
    doc.line(11, 4, 8, 7, W, pixel_perfect=True).line(8, 7, 10, 8, W).line(10, 8, 6, 11, W, pixel_perfect=True)
    doc.line(4, 11, 7, 13, W, pixel_perfect=True)
    return clean_glyph(doc)


def glyph_well_of_radiance() -> SpriteDocument:
    """Vertical Dawnblade greatsword plunged point-down into an elliptical ground Rift ring."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.rect(15, 4, 17, 5, W)
    doc.rect(15, 6, 17, 9, W)
    doc.polygon([(10, 9), (16, 11), (22, 9), (20, 12), (16, 13), (12, 12)], W, fill=True)
    doc.polygon([(15, 12), (17, 12), (17, 23), (16, 25), (15, 23)], W, fill=True)

    doc.use(layer="01_secondary_energy")
    doc.ellipse(5, 20, 27, 27, W, fill=False)
    doc.ellipse(6, 21, 26, 26, W, fill=False)
    doc.rect(14, 19, 18, 22, E)
    doc.rect(15, 19, 17, 23, W)
    for rx, ry0, ry1 in [(8, 14, 18), (11, 15, 18), (21, 15, 18), (24, 14, 18)]:
        doc.line(rx, ry0, rx, ry1, W)
        doc.px(rx + (1 if rx < 16 else -1), ry0 + 1, W)
    return clean_glyph(doc)


def glyph_strand_grapple() -> SpriteDocument:
    """Dynamic S-curved Strand whip tether shooting diagonally into a 3-talon grapple claw knot."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.circle(21, 10, 2, W, fill=True)
    doc.polygon([(21, 9), (27, 5), (23, 11)], W, fill=True)
    doc.polygon([(20, 8), (19, 4), (15, 5), (18, 7), (19, 9)], W, fill=True)
    doc.polygon([(22, 11), (27, 13), (26, 17), (24, 14), (21, 12)], W, fill=True)

    doc.use(layer="01_secondary_energy")
    pts = [(5, 27), (7, 22), (12, 20), (15, 17), (16, 13), (20, 11)]
    for i in range(len(pts) - 1):
        doc.capsule(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], 1.1, 1.1, W)
    doc.line(8, 26, 11, 23, W, pixel_perfect=True)
    doc.line(11, 17, 14, 14, W, pixel_perfect=True)
    return clean_glyph(doc)


def glyph_ward_of_dawn() -> SpriteDocument:
    """Smooth hemispherical Void Bastion dome over horizon sheltering a central Sentinel crest."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.circle(16, 22, 11, W, fill=True)
    doc.circle(16, 22, 9, E, fill=True)
    doc.rect(0, 24, 31, 31, E)
    doc.rect(4, 23, 28, 24, W)

    doc.use(layer="01_secondary_energy")
    doc.ellipse(11, 12, 21, 24, W, fill=False)
    doc.rect(0, 25, 31, 31, E)
    doc.polygon([(16, 15), (19, 18), (16, 22), (13, 18)], W, fill=True)
    doc.px(16, 18, E)
    doc.rect(15, 7, 17, 8, W)
    doc.rect(7, 10, 8, 11, W).rect(24, 10, 25, 11, W)
    return clean_glyph(doc)


def glyph_song_of_flame() -> SpriteDocument:
    """Radiant Warlock/Phoenix torso & head with sweeping multi-feathered Solar wings unfurled."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.circle(16, 11, 2, W, fill=True)
    doc.line(16, 6, 16, 9, W).px(15, 7, W).px(17, 7, W)
    doc.polygon([(14, 14), (18, 14), (19, 22), (16, 27), (13, 22)], W, fill=True)

    doc.use(layer="01_secondary_energy")
    doc.polygon([(13, 15), (9, 10), (4, 7), (6, 12), (11, 16)], W, fill=True)
    doc.polygon([(13, 17), (7, 14), (3, 14), (6, 17), (12, 18)], W, fill=True)
    doc.polygon([(13, 19), (8, 19), (5, 21), (9, 22), (13, 21)], W, fill=True)
    for y in range(32):
        for x in range(16):
            if doc.get(x, y, composite=True):
                doc.px(31 - x, y, W)
    return clean_glyph(doc)


def glyph_thermite_grenade() -> SpriteDocument:
    """Angled cylindrical Thermite grenade canister + 3 separated roaring forward Solar fire waves."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    # Distinct cylindrical Thermite canister at bottom-left with pin/cap & dark body bands!
    doc.capsule(5, 24, 10, 19, 2.5, 2.5, W)
    doc.rect(10, 16, 12, 18, W)  # grenade fuse lever/cap
    doc.line(6, 21, 9, 24, E, pixel_perfect=True)  # cylindrical band seam

    doc.use(layer="01_secondary_energy")
    # 3 separated S-curved roaring flame walls marching rightward (1px gaps between waves so it never looks like a comb!)
    wave1 = [(13, 26), (13, 20), (16, 15), (15, 19), (17, 22), (16, 26)]
    wave2 = [(18, 26), (18, 18), (22, 11), (21, 16), (23, 20), (21, 26)]
    wave3 = [(23, 26), (24, 15), (28, 6), (27, 13), (29, 18), (27, 26)]
    for wpts in (wave1, wave2, wave3):
        doc.polygon(wpts, W, fill=True)
    return clean_glyph(doc)


def glyph_acrobats_dodge() -> SpriteDocument:
    """Mid-air vaulting Hunter silhouette arcing over a radiant Solar ground empowerment burst."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.circle(22, 11, 2, W, fill=True)
    doc.capsule(20, 10, 14, 9, 1.8, 1.5, W)
    doc.capsule(20, 12, 24, 17, 1.1, 0.9, W)
    doc.capsule(14, 9, 9, 12, 1.2, 0.9, W)
    doc.capsule(15, 8, 11, 5, 1.2, 0.9, W)
    doc.line(6, 17, 8, 12, W, pixel_perfect=True).line(8, 12, 12, 7, W, pixel_perfect=True)

    doc.use(layer="01_secondary_energy")
    doc.polygon([(16, 19), (20, 24), (27, 25), (20, 26), (16, 28), (12, 26), (5, 25), (12, 24)], W, fill=True)
    doc.rect(15, 24, 17, 25, E)
    return clean_glyph(doc)


def glyph_thunderclap() -> SpriteDocument:
    """Upgraded 32x32 Arc Melee: Armored Titan fist with knuckle & thumb detail + separated radial Arc shockbolts."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    # Angled armored Titan gauntlet punching toward upper-right (16, 15)
    doc.polygon([(5, 26), (9, 18), (18, 22), (13, 28)], W, fill=True)  # heavy gauntlet cuff
    doc.rounded_rect(9, 11, 20, 20, W, radius=2, fill=True)             # clenched fist block
    # Carve thumb fold & 3 finger knuckle grooves so it reads instantly as a fist!
    doc.line(10, 16, 18, 16, E)
    doc.line(18, 16, 18, 19, E)
    doc.px(12, 12, E).px(15, 12, E).px(18, 12, E)
    doc.line(9, 19, 17, 21, E, pixel_perfect=True)  # wrist joint seam

    doc.use(layer="01_secondary_energy")
    # 4 jagged Arc shockbolts blasting radially outward (separated by 2px air gap from knuckles!)
    doc.line(12, 8, 10, 4, W, pixel_perfect=True).line(10, 4, 13, 5, W)
    doc.line(18, 8, 22, 3, W, pixel_perfect=True).line(22, 3, 21, 7, W).line(21, 7, 25, 4, W, pixel_perfect=True)
    doc.line(23, 13, 28, 10, W, pixel_perfect=True).line(28, 10, 26, 14, W).line(26, 14, 29, 14, W)
    doc.line(23, 19, 28, 22, W, pixel_perfect=True).line(28, 22, 25, 23, W)
    return clean_glyph(doc)


def glyph_pocket_singularity() -> SpriteDocument:
    """Upgraded 32x32 Void Melee: Unstable Void singularity orb wrapped in 3 spiraling gravitic arms."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.circle(16, 16, 5, W, fill=True)
    doc.circle(16, 16, 2, E, fill=True)
    doc.px(16, 16, W).px(15, 16, W)

    doc.use(layer="01_secondary_energy")
    arms = [
        [(16, 9), (21, 6), (26, 8), (27, 13)],
        [(22, 19), (24, 24), (19, 27), (14, 26)],
        [(10, 18), (6, 15), (5, 10), (9, 6)],
    ]
    for apts in arms:
        for i in range(len(apts) - 1):
            doc.capsule(apts[i][0], apts[i][1], apts[i + 1][0], apts[i + 1][1], 1.1, 0.8, W)
    return clean_glyph(doc)


def glyph_arcane_needle() -> SpriteDocument:
    """Upgraded 32x32 Strand Melee: Razor-sharp woven Strand needle dart with 3 unraveling thread wakes."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.polygon([(27, 5), (19, 16), (16, 13)], W, fill=True)
    doc.capsule(17, 15, 9, 23, 1.3, 0.9, W)
    doc.px(18, 14, E)

    doc.use(layer="01_secondary_energy")
    doc.line(14, 12, 5, 16, W, pixel_perfect=True).px(6, 16, W)
    doc.line(20, 18, 16, 27, W, pixel_perfect=True).px(16, 26, W)
    doc.line(9, 23, 4, 27, W, pixel_perfect=True).px(5, 27, W)
    return clean_glyph(doc)


def glyph_warframe_replace_badge() -> SpriteDocument:
    """100% Binary-Alpha (#FFFFFF) Warframe [REPLACE] placeholder badge (0 semi-transparent pixels)."""
    doc = make_glyph_doc()
    doc.use(layer="00_primary_form")
    doc.line(3, 8, 3, 5, W).line(3, 5, 5, 3, W, pixel_perfect=True).line(5, 3, 10, 3, W)
    doc.line(28, 8, 28, 5, W).line(28, 5, 26, 3, W, pixel_perfect=True).line(26, 3, 21, 3, W)
    doc.line(3, 23, 3, 26, W).line(3, 26, 5, 28, W, pixel_perfect=True).line(5, 28, 10, 28, W)
    doc.line(28, 23, 28, 26, W).line(28, 26, 26, 28, W, pixel_perfect=True).line(26, 28, 21, 28, W)
    doc.polygon([(15, 6), (18, 8), (15, 10), (13, 8)], W, fill=False)
    doc.rect(15, 8, 16, 8, W)

    font_3x5 = {
        "R": ["110", "101", "110", "101", "101"],
        "E": ["111", "100", "110", "100", "111"],
        "P": ["110", "101", "110", "100", "100"],
        "L": ["100", "100", "100", "100", "111"],
        "A": ["010", "101", "111", "101", "101"],
        "C": ["111", "100", "100", "100", "111"],
    }
    doc.use(layer="01_secondary_energy")
    cursor_x = 3
    for ch in "REPLACE":
        for ry, rstr in enumerate(font_3x5[ch]):
            for rx, bit in enumerate(rstr):
                if bit == "1":
                    doc.px(cursor_x + rx, 13 + ry, W)
        cursor_x += 4

    for sx in (6, 12, 18, 24):
        doc.rect(sx, 21, sx + 2, 22, W)

    doc.harden_alpha(128)
    return doc


# ==============================================================================
# PART 4: CRYPTARCH DECODER 32x32 BLOCK/ITEM TEXTURES
# ==============================================================================

def build_cryptarch_textures_v2() -> list[tuple[str, dict]]:
    slate = hue_ramp("#363E52", steps=6, hue_shift=16, dark=0.55, light=0.48)
    brass = hue_ramp("#C9963B", steps=6, hue_shift=16, dark=0.52, light=0.55)
    holo = ["#241445", "#5E2BC2", "#B56BFF", "#F3D9FF"]
    gold_glow = ["#D99326", "#FFE380", "#FFFFEB"]

    out = []

    side = SpriteDocument(32, 32)
    side.ensure_rig_layers(["00_base", "01_trim", "02_holo"])
    side.use(layer="00_base").rect(0, 0, 31, 31, slate[1])
    side.band_dither(2, 3, 29, 28, [slate[3], slate[2], slate[1], slate[0]], axis="v", strip=0.20)
    side.use(layer="01_trim")
    side.rect(0, 0, 31, 2, brass[2]).line(0, 0, 31, 0, brass[4])
    side.rect(0, 29, 31, 31, brass[1]).line(0, 31, 31, 31, brass[0])
    side.rect(0, 3, 2, 28, slate[3]).rect(29, 3, 31, 28, slate[0])
    side.polygon([(11, 7), (20, 7), (24, 11), (24, 20), (20, 24), (11, 24), (7, 20), (7, 11)], brass[1], fill=True)
    side.polygon([(12, 8), (19, 8), (23, 12), (23, 19), (19, 23), (12, 23), (8, 19), (8, 12)], holo[0], fill=True)
    side.use(layer="02_holo")
    side.polygon([(16, 10), (21, 14), (19, 20), (13, 20), (11, 14)], holo[1], fill=True)
    side.polygon([(16, 12), (19, 15), (18, 19), (14, 19), (13, 15)], holo[2], fill=True)
    side.rect(15, 15, 17, 17, gold_glow[1]).px(16, 16, gold_glow[2])
    out.append(("cryptarch_decoder", save_doc(side, BLOCK_DIR / "cryptarch_decoder.png", "blocks")))

    top = SpriteDocument(32, 32)
    top.ensure_rig_layers(["00_base", "01_trim", "02_holo"])
    top.use(layer="00_base").rect(0, 0, 31, 31, slate[2])
    top.use(layer="01_trim")
    top.rect(0, 0, 31, 31, brass[2], fill=False)
    top.rect(1, 1, 30, 30, brass[3], fill=False)
    top.circle(16, 16, 11, brass[1], fill=True)
    top.circle(16, 16, 9, holo[0], fill=True)
    top.use(layer="02_holo")
    top.circle(16, 16, 7, holo[1], fill=False)
    top.polygon([(16, 10), (21, 14), (19, 20), (13, 20), (11, 14)], holo[2], fill=False)
    top.rect(15, 15, 17, 17, gold_glow[1]).px(16, 16, gold_glow[2])
    out.append(("cryptarch_decoder_top", save_doc(top, BLOCK_DIR / "cryptarch_decoder_top.png", "blocks")))

    bot = SpriteDocument(32, 32)
    bot.ensure_rig_layers(["00_base", "01_trim"])
    bot.use(layer="00_base").rect(0, 0, 31, 31, slate[0])
    bot.use(layer="01_trim")
    bot.rect(2, 2, 29, 29, slate[1], fill=False)
    bot.rect(6, 6, 25, 25, brass[0], fill=False)
    for cx, cy in [(4, 4), (26, 4), (4, 26), (26, 26)]:
        bot.rect(cx, cy, cx + 1, cy + 1, brass[2])
    out.append(("cryptarch_decoder_bottom", save_doc(bot, BLOCK_DIR / "cryptarch_decoder_bottom.png", "blocks")))

    return out


# ==============================================================================
# MASTER BUILD & PIXELFORGE QA AUDIT
# ==============================================================================

def main() -> None:
    qa_summary = {"total": 0, "semi_alpha_violations": [], "orphan_warnings": [], "details": {}}

    item_builders = {
        "uncommon_engram": lambda: build_engram_v2("uncommon"),
        "rare_engram": lambda: build_engram_v2("rare"),
        "legendary_engram": lambda: build_engram_v2("legendary"),
        "exotic_engram": lambda: build_engram_v2("exotic"),
        "primary_ammo": lambda: build_ammo_brick_v2("primary"),
        "special_ammo": lambda: build_ammo_brick_v2("special"),
        "heavy_ammo": lambda: build_ammo_brick_v2("heavy"),
        "energy_orb": build_energy_orb_v2,
        "void_trace": build_void_trace_v2,
        "dormant_siva_cluster": build_dormant_siva_cluster_v2,
        "siva_particulate": build_siva_particulate_v2,
        "polarization_core": build_polarization_core_v2,
        "telemetry_core": build_telemetry_core_v2,
        "foundry_calibration_data": build_foundry_calibration_v2,
        "munition_core": build_munition_core_v2,
        "faction_bio_gel": build_faction_bio_gel_v2,
        "maintenance_kit": build_maintenance_kit_v2,
        "fieldron_cell": build_fieldron_cell_v2,
    }
    for name, fn in item_builders.items():
        doc = fn()
        rep = save_doc(doc, ITEM_DIR / f"{name}.png", "items_80")
        qa_summary["total"] += 1
        qa_summary["details"][f"item/{name}"] = rep

    exotic_armor_builders = {
        "celestial_nighthawk": build_celestial_nighthawk_v2,
        "nezarecs_sin": build_nezarecs_sin_v2,
        "actium_war_rig": build_actium_war_rig_v2,
        "heart_of_inmost_light": build_heart_of_inmost_light_v2,
        "synthoceps": build_synthoceps_v2,
        "necrotic_grip": build_necrotic_grip_v2,
        "lucky_pants": build_lucky_pants_v2,
        "lion_rampant": build_lion_rampant_v2,
        "gauss_redline_plating": build_gauss_redline_plating_v2,
    }
    for name, fn in exotic_armor_builders.items():
        doc = fn()
        rep = save_doc(doc, ITEM_DIR / f"{name}.png", "exotic_armor_80")
        qa_summary["total"] += 1
        qa_summary["details"][f"item/{name}"] = rep

    for name, rep in enhance_set_armor_gui_icons_v2():
        qa_summary["total"] += 1
        qa_summary["details"][f"armor_set/{name}"] = rep

    d2_glyphs = {
        "golden_gun": glyph_golden_gun,
        "nova_bomb_cataclysm": glyph_nova_bomb_cataclysm,
        "thundercrash": glyph_thundercrash,
        "well_of_radiance": glyph_well_of_radiance,
        "strand_grapple": glyph_strand_grapple,
        "ward_of_dawn": glyph_ward_of_dawn,
        "song_of_flame": glyph_song_of_flame,
        "thermite_grenade": glyph_thermite_grenade,
        "acrobats_dodge": glyph_acrobats_dodge,
        "thunderclap": glyph_thunderclap,
        "pocket_singularity": glyph_pocket_singularity,
        "arcane_needle": glyph_arcane_needle,
    }
    for name, fn in d2_glyphs.items():
        doc = fn()
        rep = save_doc(doc, ABILITY_DIR / f"{name}.png", "binder_destiny")
        qa_summary["total"] += 1
        qa_summary["details"][f"gui/ability/{name}"] = rep

    wf_replace_ids = [
        "larva", "ensnare", "slash_dash", "tempest_barrage", "viral_plume", "roar",
        "gloom", "pillage", "exalted_blade", "peacemaker", "molecular_prime",
    ]
    replace_doc = glyph_warframe_replace_badge()
    for wid in wf_replace_ids:
        rep = save_doc(replace_doc, ABILITY_DIR / f"{wid}.png", "binder_warframe")
        qa_summary["total"] += 1
        qa_summary["details"][f"gui/ability/{wid}"] = rep

    for name, rep in build_cryptarch_textures_v2():
        qa_summary["total"] += 1
        qa_summary["details"][f"block/{name}"] = rep

    for key, rep in qa_summary["details"].items():
        semi = rep["antialiasing"]["semi_transparent_pixels"]
        orph = rep["orphan_pixels"]["orphan_pixels"]
        if semi > 0:
            qa_summary["semi_alpha_violations"].append((key, semi))
        if orph > 0:
            qa_summary["orphan_warnings"].append((key, orph))

    print(f"[PixelForge V2 Pass 2] Generated & audited {qa_summary['total']} GUI/inventory sprites + .aseprite rigs.")
    print(f"  Semi-transparent AA violations: {len(qa_summary['semi_alpha_violations'])} {qa_summary['semi_alpha_violations']}")
    print(f"  Alpha orphan warnings:          {len(qa_summary['orphan_warnings'])} {qa_summary['orphan_warnings']}")


if __name__ == "__main__":
    main()
