#!/usr/bin/env python3
"""
PixelForge v1.0.0 — Ageless Arsenal 8.0 V4 Complete Block & Remaining Item Sprite Overhaul
==========================================================================================
Upgrades:
  PART A — ALL BLOCK TEXTURES & ALTAR BLOCK MODELS (`textures/block/*.png`, `models/block/*_altar.json`):
    - 4 Dungeon/Raid Boss Altars (`avarice_vault_altar`, `heresy_pit_altar`, `petition_court_altar`,
      `siren_spire_altar`) upgraded from 2-color flat `cube_all` placeholders to `cube_bottom_top`
      with dedicated 32x32 carved Side Frieze, Top Ritual Brazier/Receptacle, and Bottom Plinth!
    - 4 Faction Reward Chest 64x64 3D UV Atlases (`fallen_chest`, `cosmodrome_chest`,
      `awoken_chest`, `leviathan_chest`) upgraded from 8-color flat blocks to rich shaded faction art!
    - 2 Gunsmith Workbench 64x64 3D UV Atlases (`gunsmith_fui_workbench`, `gunsmith_mc_workbench`)
      upgraded with Banshee-44 FUI holo schematics, tool drawers, disassembly mat, and timber/steel grain!
    - 6 Energy Binder 32x32 Seamless Block Materials (`binder_hull`, `binder_edge`, `binder_recess`,
      `binder_copper`, `binder_signal`, `binder_glass`) upgraded from 16x16 noisy squares!
    - `strike_barrier.png` (32x32 translucent hexagonal Destiny 2 energy forcefield) +
      `radiolaria_still.png` & `radiolaria_flow.png` (rich 8-frame shimmering Vex Milk, .mcmeta kept).

  PART B — ALL REMAINING NEW & PLACEHOLDER 2D ITEM SPRITES (`textures/item/*.png`):
    - 7 Core 8.0 In-Game Reference Upgrades (`fieldron_cell` boxy 3/4 Warframe Fieldron,
      `polarization_core` 3/4 extruded Warframe Forma, `void_trace` vertical D2 Void Breach slit,
      4 `*_engram` metallic-ribbed concentric pentagon dodecahedrons, `telemetry_core` Banshee crest).
    - 7 Canonical 8.0 Faction Salvage Items (`ether_induction_coil`, `runed_marrow`, `conduit_lens`,
      `breech_seal`, `inversion_knot`, `dark_ether_bellows`, `resonant_tine`).
    - 5 Equipment & Fluid Items (`radiolaria_bucket` 32x32 + `proto_shield_mk1..prime` 32x32).
    - 12 Legacy 2-to-7 Color Faction Relics/Tokens (`mote_of_light`, `cabal_plating`, `conquest_token`,
      `dark_ether`, `resonant_shard`, `taken_residue`, `eclipse_monolith_cipher`, `vanguard_communicator`,
      `hive_chitin_fragment`, `plundered_ether_alloy`, `scorch_ether_core`, `vex_radiolarian_core`).
    - 15 Faction-Distinct Boss Summon Relics (`summon_*`, replacing the 15 identical 2-color diamonds).
    - 6 Weapon Projectile Bolts + 28 Shaded Faction Spawn Eggs (eliminating the last 2-color sprites).
"""
from __future__ import annotations

import json
import math
import os
import sys
from pathlib import Path
from PIL import Image

SKILL_ROOT = Path("/working_dir/c_c8444e5bb06c1fe6/skills/user/pixel-art")
sys.path.insert(0, str(SKILL_ROOT))

from engine import SpriteDocument, hue_ramp, mix_color, hex_to_rgba
from engine.qa import audit_image, audit_seamless
from engine.exporters import export_aseprite

REPO = Path("/working_dir/c_c8444e5bb06c1fe6/repo_feat_main")
ASSETS = REPO / "src/main/resources/assets/destiny2mc"
ITEM_DIR = ASSETS / "textures/item"
BLOCK_DIR = ASSETS / "textures/block"
BLOCK_MODEL_DIR = ASSETS / "models/block"
ASE_OUT = Path("/working_dir/c_c8444e5bb06c1fe6/artifacts/file_generation/ttl=63d/intermediate/aseprite_v4")
ASE_OUT.mkdir(parents=True, exist_ok=True)


# ==============================================================================
# SHARED PIXELFORGE HELPERS
# ==============================================================================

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


def clip_to_sil(doc: SpriteDocument) -> None:
    fr = doc.frames[0]
    sil_px = fr.cels["00_silhouette"].load()
    for lname in ("01_body", "02_facets", "03_emissive", "04_highlights"):
        cel_px = fr.cels[lname].load()
        for y in range(doc.height):
            for x in range(doc.width):
                if sil_px[x, y][3] == 0 and cel_px[x, y][3] > 0:
                    cel_px[x, y] = (0, 0, 0, 0)


def finish_item(doc: SpriteDocument, dark_ink: str = "#121022", tint: float = 0.45, rim: float = 0.20) -> SpriteDocument:
    clip_to_sil(doc)
    doc.use(layer="01_body").rim_light(light_dir=(-1, -1), brighten=rim * 0.7)
    doc.use(layer="02_facets").rim_light(light_dir=(-1, -1), brighten=rim)
    doc.use(layer="05_outline").clear()
    doc.use(layer="05_outline").selout(
        dark_color=dark_ink, light_dir=(-1, -1), tint_strength=tint, diagonals=False, composite_mode=True
    )
    doc.harden_alpha(128)
    doc.despeckle(min_cluster=2)
    return doc


def save_item(doc: SpriteDocument, name: str, subdir: str = "items_v4") -> dict:
    out_p = ITEM_DIR / f"{name}.png"
    comp = doc.composite()
    comp.save(out_p, optimize=True)
    adir = ASE_OUT / subdir
    adir.mkdir(parents=True, exist_ok=True)
    export_aseprite(doc, adir / f"{name}.aseprite")
    return audit_image(comp, max_colors=64)


def save_block(doc: SpriteDocument, name: str, subdir: str = "blocks_v4", check_tile: bool = False) -> dict:
    out_p = BLOCK_DIR / f"{name}.png"
    comp = doc.composite()
    comp.save(out_p, optimize=True)
    adir = ASE_OUT / subdir
    adir.mkdir(parents=True, exist_ok=True)
    export_aseprite(doc, adir / f"{name}.aseprite")
    return audit_image(comp, max_colors=128, check_seamless=check_tile)


# ==============================================================================
# PART A1: 6 SEAMLESS 32x32 ENERGY BINDER MATERIALS (binder_*.png)
# ==============================================================================

def build_energy_binder_materials() -> dict[str, dict]:
    reps = {}

    # 1. binder_hull: Seamless dark brushed Traveler-titanium hex/panelled plating
    hull = SpriteDocument(32, 32)
    hull.ensure_rig_layers(["00_base", "01_seams", "02_rivets"])
    hr = hue_ramp("#3A4457", steps=6, hue_shift=14, dark=0.45, light=0.42)
    hull.use(layer="00_base").rect(0, 0, 31, 31, hr[2])
    hull.dither(0, 0, 31, 31, hr[2], hr[3], mix=0.35, pattern="bayer4")
    hull.use(layer="01_seams")
    # Seamless wrap-around interlocking armor panel seams (top/bottom & staggered mid-seam)
    for y in (0, 16):
        hull.line(0, y, 31, y, hr[0])
        hull.line(0, (y + 1) % 32, 31, (y + 1) % 32, hr[4])
    hull.line(0, 0, 0, 15, hr[0]).line(1, 1, 1, 15, hr[4])
    hull.line(16, 16, 16, 31, hr[0]).line(17, 17, 17, 31, hr[4])
    hull.use(layer="02_rivets")
    for rx, ry in [(4, 4), (28, 4), (4, 12), (28, 12), (20, 20), (12, 20), (20, 28), (12, 28)]:
        hull.px(rx, ry, hr[0]).px(rx, ry + 1, hr[4])
    reps["binder_hull"] = save_block(hull, "binder_hull", check_tile=True)

    # 2. binder_edge: Seamless chamfered silver-steel machined trim
    edge = SpriteDocument(32, 32)
    edge.ensure_rig_layers(["00_base", "01_flutes"])
    er = hue_ramp("#708099", steps=6, hue_shift=14, dark=0.45, light=0.45)
    edge.use(layer="00_base").band_dither(0, 0, 31, 31, [er[2], er[4], er[3], er[2]], axis="v", strip=0.3)
    edge.use(layer="01_flutes")
    for x in range(0, 32, 8):
        edge.line(x, 0, x, 31, er[1])
        edge.line((x + 1) % 32, 0, (x + 1) % 32, 31, er[5])
    reps["binder_edge"] = save_block(edge, "binder_edge", check_tile=True)

    # 3. binder_recess: Deep dark-carbon louvered heatsink vent
    rec = SpriteDocument(32, 32)
    rec.ensure_rig_layers(["00_base", "01_louvers"])
    rr = hue_ramp("#1F2633", steps=5, hue_shift=14, dark=0.45, light=0.40)
    rec.use(layer="00_base").rect(0, 0, 31, 31, rr[1])
    rec.use(layer="01_louvers")
    for y in range(0, 32, 4):
        rec.line(0, y, 31, y, rr[0])
        rec.line(0, y + 1, 31, y + 1, rr[3])
    for x in (0, 16):
        rec.line(x, 0, x, 31, rr[2])
    reps["binder_recess"] = save_block(rec, "binder_recess", check_tile=True)

    # 4. binder_copper: Coiled burnished Orokin/Warmind copper induction windings
    cop = SpriteDocument(32, 32)
    cop.ensure_rig_layers(["00_base", "01_coils"])
    cr = hue_ramp("#CC8442", steps=6, hue_shift=18, dark=0.50, light=0.52)
    cop.use(layer="00_base").rect(0, 0, 31, 31, cr[2])
    cop.use(layer="01_coils")
    for x in range(0, 32, 4):
        cop.line(x, 0, x, 31, cr[0])
        cop.line(x + 1, 0, x + 1, 31, cr[4])
        cop.line(x + 2, 0, x + 2, 31, cr[3])
        cop.line(x + 3, 0, x + 3, 31, cr[1])
    # Horizontal retaining bus straps with seamless edges
    for y in (7, 23):
        cop.rect(0, y, 31, y + 1, "#3E4657")
        cop.line(0, y, 31, y, cr[5])
    reps["binder_copper"] = save_block(cop, "binder_copper", check_tile=True)

    # 5. binder_signal: Luminous Prismatic teal-cyan energy bus (100% wrap-seamless)
    sig = SpriteDocument(32, 32)
    sig.ensure_rig_layers(["00_base", "01_pulse"])
    sr = ["#1C8099", "#2CBAD4", "#5CEEFF", "#B8FFFF", "#ECFFFF"]
    sig.use(layer="00_base").rect(0, 0, 31, 31, sr[1])
    sig.dither(0, 0, 31, 31, sr[1], sr[2], mix=0.5, pattern="bayer4")
    sig.use(layer="01_pulse")
    for y in (4, 12, 20, 28):
        sig.line(0, y, 31, y, sr[0])
        sig.line(0, y + 2, 31, y + 2, sr[3])
    for x in (3, 11, 19, 27):
        sig.rect(x, 6, x + 2, 7, sr[4])
        sig.rect(x, 22, x + 2, 23, sr[4])
    reps["binder_signal"] = save_block(sig, "binder_signal", check_tile=True)

    # 6. binder_glass: Faceted paracausal crystalline lens panel
    gls = SpriteDocument(32, 32)
    gls.ensure_rig_layers(["00_base", "01_facets"])
    gr = ["#56A8BA", "#84D9E8", "#BAFAFF", "#E8FFFF", "#FFFFFF"]
    gls.use(layer="00_base").rect(0, 0, 31, 31, gr[2])
    gls.dither(0, 0, 31, 31, gr[1], gr[2], mix=0.45, pattern="bayer4")
    gls.use(layer="01_facets")
    # Seamless diamond lattice across 32x32
    for off in (0, 16):
        gls.line(off, 0, (off + 15), 15, gr[3], pixel_perfect=True)
        gls.line((off + 15), 0, off, 15, gr[0], pixel_perfect=True)
        gls.line(off, 16, (off + 15), 31, gr[3], pixel_perfect=True)
        gls.line((off + 15), 16, off, 31, gr[0], pixel_perfect=True)
    for gx, gy in [(7, 4), (23, 20)]:
        gls.line(gx, gy, gx + 3, gy + 3, gr[4], pixel_perfect=True)
    reps["binder_glass"] = save_block(gls, "binder_glass", check_tile=True)

    return reps


# ==============================================================================
# PART A2: 4 DUNGEON / RAID BOSS ALTARS (32x32 Side, Top, Bottom + cube_bottom_top)
# ==============================================================================

def build_dungeon_altars() -> dict[str, dict]:
    reps = {}
    configs = {
        "avarice_vault_altar": {
            "stone": hue_ramp("#3A3842", steps=6, hue_shift=14, dark=0.50, light=0.45),
            "trim": hue_ramp("#D99E32", steps=6, hue_shift=16, dark=0.52, light=0.55),
            "glow": ["#8A520F", "#E6A122", "#FFE066", "#FFFFE0"],
            "motif": "engram",
        },
        "heresy_pit_altar": {
            "stone": hue_ramp("#382328", steps=6, hue_shift=16, dark=0.52, light=0.42),
            "trim": hue_ramp("#B83232", steps=6, hue_shift=16, dark=0.52, light=0.48),
            "glow": ["#14592B", "#2CE668", "#9EFFB8", "#F0FFF5"],
            "motif": "hive",
        },
        "petition_court_altar": {
            "stone": hue_ramp("#342E4A", steps=6, hue_shift=18, dark=0.52, light=0.48),
            "trim": hue_ramp("#A8B4CC", steps=6, hue_shift=14, dark=0.48, light=0.50),
            "glow": ["#5B1FA8", "#B45CFF", "#EEB8FF", "#FFFFFF"],
            "motif": "awoken",
        },
        "siren_spire_altar": {
            "stone": hue_ramp("#28303D", steps=6, hue_shift=16, dark=0.52, light=0.45),
            "trim": hue_ramp("#C47B2B", steps=6, hue_shift=16, dark=0.50, light=0.52),
            "glow": ["#0F628A", "#24C8FF", "#8CF2FF", "#F0FFFF"],
            "motif": "seraph",
        },
    }

    for aid, cfg in configs.items():
        st = cfg["stone"]
        tr = cfg["trim"]
        gl = cfg["glow"]
        motif = cfg["motif"]

        # 1. SIDE FRIEZE (<altar>.png) — horizontally seamless architectural altar wall!
        side = SpriteDocument(32, 32)
        side.ensure_rig_layers(["00_stone", "01_relief", "02_glow"])
        side.use(layer="00_stone").band_dither(0, 4, 31, 27, [st[3], st[2], st[1], st[0]], axis="v", strip=0.22)
        # Heavy carved top cornice & bottom plinth
        side.rect(0, 0, 31, 3, tr[2]).line(0, 0, 31, 0, tr[4]).line(0, 3, 31, 3, st[0])
        side.rect(0, 28, 31, 31, tr[1]).line(0, 28, 31, 28, tr[3]).line(0, 31, 31, 31, st[0])

        side.use(layer="01_relief")
        # Flanking side pilasters (wrap cleanly across x=31 -> x=0)
        side.rect(0, 4, 2, 27, st[3]).line(2, 4, 2, 27, st[4])
        side.rect(29, 4, 31, 27, st[1]).line(29, 4, 29, 27, st[0])
        # Recessed ritual frieze niche
        side.rounded_rect(5, 6, 26, 25, st[0], radius=2, fill=True)
        side.rounded_rect(6, 7, 25, 24, tr[1], radius=2, fill=False)

        side.use(layer="02_glow")
        if motif == "engram":
            # Vault of Avarice gilded Engram dodecahedron relief + crystal lock
            side.polygon([(16, 9), (22, 13), (20, 21), (12, 21), (10, 13)], tr[3], fill=True)
            side.polygon([(16, 11), (20, 14), (18, 19), (14, 19), (12, 14)], gl[1], fill=True)
            side.rect(15, 14, 17, 16, gl[2]).px(16, 15, gl[3])
            for rx in (8, 23):
                side.line(rx, 9, rx, 22, tr[2])
        elif motif == "hive":
            # Scarlet Keep crimson chitin fangs + blazing green Hive Soulfire rune!
            for fx in (8, 12, 19, 23):
                side.line(fx, 7, fx, 10, tr[3]).px(fx, 11, "#D9CFB8")
                side.line(fx, 24, fx, 21, tr[2]).px(fx, 20, "#D9CFB8")
            # Hive 3-eyed rune sigil in blazing Soulfire green
            side.line(16, 10, 16, 21, gl[1])
            side.line(11, 14, 21, 14, gl[1]).line(12, 18, 20, 18, gl[1])
            side.px(13, 12, gl[2]).px(19, 12, gl[2]).px(16, 15, gl[3])
        elif motif == "awoken":
            # Dreaming City silver double-ring astrolabe + Taken/Void star core
            side.circle(16, 15, 7, tr[3], fill=False)
            side.polygon([(16, 9), (22, 15), (16, 21), (10, 15)], gl[1], fill=False)
            side.circle(16, 15, 3, gl[1], fill=True)
            side.rect(15, 14, 17, 16, gl[2]).px(16, 15, gl[3])
        else:  # seraph / siren_spire
            # Warmind Rasputin diamond core + Vex bronze Arc conduits
            side.polygon([(16, 8), (23, 15), (16, 23), (9, 15)], tr[2], fill=True)
            side.polygon([(16, 10), (21, 15), (16, 21), (11, 15)], st[0], fill=True)
            side.polygon([(16, 12), (19, 15), (16, 19), (13, 15)], gl[1], fill=True)
            side.line(6, 15, 11, 15, gl[1]).line(21, 15, 25, 15, gl[1])
            side.rect(15, 14, 17, 16, gl[2]).px(16, 15, gl[3])

        reps[aid] = save_block(side, aid)

        # 2. TOP RITUAL RECEPTACLE (<altar>_top.png)
        top = SpriteDocument(32, 32)
        top.ensure_rig_layers(["00_stone", "01_inlay", "02_glow"])
        top.use(layer="00_stone").rect(0, 0, 31, 31, st[2])
        top.rect(0, 0, 31, 31, tr[2], fill=False)
        top.rect(1, 1, 30, 30, tr[4], fill=False)
        top.rect(3, 3, 28, 28, st[1], fill=True)
        top.use(layer="01_inlay")
        top.circle(16, 16, 10, tr[2], fill=True)
        top.circle(16, 16, 8, st[0], fill=True)
        top.use(layer="02_glow")
        top.circle(16, 16, 6, gl[0], fill=True)
        top.polygon([(16, 9), (23, 16), (16, 23), (9, 16)], gl[1], fill=False)
        top.circle(16, 16, 3, gl[2], fill=True)
        top.rect(15, 15, 17, 17, gl[3])
        for cx, cy in [(5, 5), (25, 5), (5, 25), (25, 25)]:
            top.rect(cx, cy, cx + 1, cy + 1, gl[1])
        reps[f"{aid}_top"] = save_block(top, f"{aid}_top")

        # 3. BOTTOM PLINTH (<altar>_bottom.png)
        bot = SpriteDocument(32, 32)
        bot.ensure_rig_layers(["00_stone", "01_inlay"])
        bot.use(layer="00_stone").rect(0, 0, 31, 31, st[0])
        bot.use(layer="01_inlay")
        bot.rect(1, 1, 30, 30, st[1], fill=False)
        bot.rect(4, 4, 27, 27, tr[0], fill=False)
        bot.line(4, 4, 27, 27, st[1], pixel_perfect=True)
        bot.line(27, 4, 4, 27, st[1], pixel_perfect=True)
        reps[f"{aid}_bottom"] = save_block(bot, f"{aid}_bottom")

        # Upgrade block JSON to `minecraft:block/cube_bottom_top` (100% full cube, zero occlusion issues!)
        (BLOCK_MODEL_DIR / f"{aid}.json").write_text(json.dumps({
            "parent": "minecraft:block/cube_bottom_top",
            "textures": {
                "top": f"destiny2mc:block/{aid}_top",
                "bottom": f"destiny2mc:block/{aid}_bottom",
                "side": f"destiny2mc:block/{aid}",
            }
        }, indent=2) + "\n")

    return reps


# ==============================================================================
# PART A3: 4 FACTION LOOT CHESTS & 2 GUNSMITH WORKBENCHES (64x64 3D UV ATLASES)
# ==============================================================================
# Exact 64x64 UV Quadrant Map shared across the 3D chest & workbench JSONs:
#   Q_WALL  = (0..31,  0..31)   [UV 0..8, 0..8]   Main wall / body panel
#   Q_TRIM  = (32..63, 0..31)   [UV 8..16, 0..8]  Side trim / ornate legs / countertop
#   Q_LID   = (0..31,  32..63)  [UV 0..8, 8..16]  Hinged lid dome / bench edge
#   Q_DARK  = (32..47, 32..47)  [UV 8..12, 8..12] Heavy base skids / dark frame legs
#   Q_GLOW  = (48..63, 32..47)  [UV 12..16, 8..12] Glowing loot core / clasp / holo display
#   Q_FRONT = (32..63, 48..63)  [UV 8..16, 12..16] Front lockplate / faction insignia / drawers

def build_chest_and_workbench_atlases() -> dict[str, dict]:
    reps = {}

    chest_specs = {
        "fallen_chest": {
            "wall": hue_ramp("#3A4B63", steps=6, hue_shift=16, dark=0.52, light=0.48),
            "trim": hue_ramp("#A87339", steps=6, hue_shift=16, dark=0.50, light=0.52),
            "lid":  hue_ramp("#465B78", steps=6, hue_shift=16, dark=0.50, light=0.50),
            "dark": hue_ramp("#222836", steps=5, hue_shift=14, dark=0.48, light=0.40),
            "glow": ["#146B8C", "#33D6FF", "#99F3FF", "#FFFFFF"],
            "style": "fallen",
        },
        "cosmodrome_chest": {
            "wall": hue_ramp("#525E4A", steps=6, hue_shift=16, dark=0.52, light=0.45),
            "trim": hue_ramp("#B87B32", steps=6, hue_shift=16, dark=0.50, light=0.52),
            "lid":  hue_ramp("#626E58", steps=6, hue_shift=16, dark=0.50, light=0.48),
            "dark": hue_ramp("#2B2E28", steps=5, hue_shift=14, dark=0.48, light=0.40),
            "glow": ["#127A58", "#2CE8A2", "#9EFFDA", "#F0FFF8"],
            "style": "cosmodrome",
        },
        "awoken_chest": {
            "wall": hue_ramp("#584D7A", steps=6, hue_shift=18, dark=0.52, light=0.50),
            "trim": hue_ramp("#BEC8DE", steps=6, hue_shift=14, dark=0.45, light=0.50),
            "lid":  hue_ramp("#6B5E94", steps=6, hue_shift=18, dark=0.50, light=0.52),
            "dark": hue_ramp("#2A243D", steps=5, hue_shift=16, dark=0.48, light=0.40),
            "glow": ["#781FE0", "#D46BFF", "#F7C4FF", "#FFFFFF"],
            "style": "awoken",
        },
        "leviathan_chest": {
            "wall": hue_ramp("#E6DEC8", steps=6, hue_shift=14, dark=0.45, light=0.48),
            "trim": hue_ramp("#E0A838", steps=6, hue_shift=16, dark=0.50, light=0.55),
            "lid":  hue_ramp("#F0EAD8", steps=6, hue_shift=14, dark=0.42, light=0.50),
            "dark": hue_ramp("#4A354F", steps=5, hue_shift=16, dark=0.48, light=0.42),
            "glow": ["#7A199E", "#D94CFF", "#FFADF7", "#FFF2FF"],
            "style": "leviathan",
        },
    }

    for cname, sp in chest_specs.items():
        doc = SpriteDocument(64, 64)
        doc.ensure_rig_layers(["00_quadrants", "01_bevels", "02_insignia"])
        wl, tr, ld, dk, gl = sp["wall"], sp["trim"], sp["lid"], sp["dark"], sp["glow"]

        doc.use(layer="00_quadrants")
        # Q_WALL (0..31, 0..31)
        doc.band_dither(0, 0, 31, 31, [wl[4], wl[3], wl[2], wl[1]], axis="v", strip=0.22)
        # Q_TRIM (32..63, 0..31)
        doc.band_dither(32, 0, 63, 31, [tr[4], tr[3], tr[2], tr[1]], axis="v", strip=0.22)
        # Q_LID (0..31, 32..63)
        doc.band_dither(0, 32, 31, 63, [ld[5], ld[4], ld[3], ld[2]], axis="v", strip=0.22)
        # Q_DARK (32..47, 32..47)
        doc.rect(32, 32, 47, 47, dk[1])
        # Q_GLOW (48..63, 32..47)
        doc.rect(48, 32, 63, 47, gl[0])
        # Q_FRONT (32..63, 48..63)
        doc.band_dither(32, 48, 63, 63, [wl[3], wl[2], wl[1]], axis="v", strip=0.2)

        doc.use(layer="01_bevels")
        # Framed armor bevels + corner rivets on Q_WALL, Q_TRIM, Q_LID
        doc.rect(0, 0, 31, 31, wl[0], fill=False).rect(1, 1, 30, 30, wl[4], fill=False)
        doc.rect(32, 0, 63, 31, tr[0], fill=False).rect(33, 1, 62, 30, tr[5], fill=False)
        doc.rect(0, 32, 31, 63, ld[0], fill=False).rect(1, 33, 30, 62, ld[5], fill=False)
        # Ribbed straps across lid (Q_LID)
        for lx in (6, 24):
            doc.rect(lx, 32, lx + 2, 63, tr[2])
            doc.line(lx, 32, lx, 63, tr[4])
        # Dark frame bolt detail (Q_DARK)
        doc.rect(32, 32, 47, 47, dk[0], fill=False).rect(34, 34, 45, 45, dk[3], fill=False)
        # Glowing inner cache energy lattice & clasp jewel (Q_GLOW)
        doc.rect(50, 34, 61, 45, gl[1])
        doc.rect(52, 36, 59, 43, gl[2])
        doc.rect(54, 38, 57, 41, gl[3])

        doc.use(layer="02_insignia")
        # Front Plate (Q_FRONT: x=32..63, y=48..63) faction-specific lock & insignia!
        doc.rect(32, 48, 63, 63, dk[0], fill=False)
        doc.line(33, 49, 62, 49, tr[3])
        if sp["style"] == "fallen":
            # Eliksni curved Ether arcs + central glowing Ether eye on front wall
            doc.circle(48, 56, 4, tr[2], fill=False)
            doc.rect(47, 55, 49, 57, gl[2]).px(48, 56, gl[3])
            doc.line(36, 53, 41, 58, gl[1], pixel_perfect=True)
            doc.line(59, 53, 54, 58, gl[1], pixel_perfect=True)
        elif sp["style"] == "cosmodrome":
            # Golden Age yellow/black hazard diagonal chevrons on Q_FRONT!
            for hx in range(34, 60, 6):
                doc.polygon([(hx, 61), (hx + 2, 61), (hx + 5, 56), (hx + 3, 56)], "#E6B422", fill=True)
            doc.rect(45, 50, 51, 55, gl[1]).rect(47, 51, 49, 54, gl[3])
        elif sp["style"] == "awoken":
            # Silver Dreaming City filigree knotwork + amethyst diamonds across Q_FRONT & Q_WALL
            doc.polygon([(48, 50), (54, 56), (48, 62), (42, 56)], tr[4], fill=False)
            doc.polygon([(48, 52), (51, 56), (48, 60), (45, 56)], gl[1], fill=True)
            doc.px(48, 56, gl[3])
            doc.circle(16, 16, 7, tr[3], fill=False)
        else:  # leviathan
            # Imperial Cabal Gold Scrollwork + Royal Wine-Purple Chalice Seal!
            doc.rect(33, 50, 62, 62, tr[2], fill=False)
            doc.polygon([(45, 51), (51, 51), (49, 57), (47, 57)], gl[1], fill=True)
            doc.rect(46, 59, 50, 60, tr[4]).line(48, 57, 48, 59, tr[4])
            # Fluted marble & gold medallions on Q_WALL & Q_TRIM
            doc.polygon([(16, 8), (23, 15), (16, 23), (9, 15)], tr[3], fill=False)
            for fx in range(36, 62, 6):
                doc.line(fx, 3, fx, 28, tr[5]).line(fx + 1, 3, fx + 1, 28, tr[1])

        reps[cname] = save_block(doc, cname)

    # 5. gunsmith_fui_workbench (64x64 Banshee-44 Tower Weapon FUI Bench)
    fui = SpriteDocument(64, 64)
    fui.ensure_rig_layers(["00_quadrants", "01_details", "02_fui_screen"])
    slate = hue_ramp("#384357", steps=6, hue_shift=14, dark=0.52, light=0.48)
    top_m = hue_ramp("#526078", steps=6, hue_shift=14, dark=0.48, light=0.48)
    vang = ["#A83E19", "#F06A24", "#FFB273"]
    holo = ["#0B263B", "#1678B0", "#4CE6FF", "#E6FFFF"]

    fui.use(layer="00_quadrants")
    fui.band_dither(0, 0, 31, 31, [slate[3], slate[2], slate[1]], axis="v", strip=0.2)     # back/side cabinet
    fui.rect(32, 0, 63, 31, top_m[2])                                                     # steel workbench countertop
    fui.rect(0, 32, 31, 63, slate[2])                                                     # lower apron
    fui.rect(32, 32, 47, 47, slate[0])                                                    # dark base & screen posts
    fui.rect(48, 32, 63, 47, holo[0])                                                     # glowing FUI holo monitor!
    fui.rect(32, 48, 63, 63, slate[2])                                                    # front tool drawers!

    fui.use(layer="01_details")
    # Countertop cutting/disassembly grid + Vanguard orange edge stripe (Q_TRIM 32..63, 0..31)
    fui.rect(32, 0, 63, 31, top_m[0], fill=False).rect(34, 2, 61, 29, vang[1], fill=False)
    for gx in range(38, 60, 6):
        fui.line(gx, 4, gx, 27, top_m[3])
    for gy in range(6, 28, 6):
        fui.line(36, gy, 59, gy, top_m[3])
    # Front cabinet Vanguard stripe + 2 steel tool drawers with handles (Q_FRONT 32..63, 48..63)
    fui.rect(32, 48, 63, 50, vang[1])
    for dx0 in (34, 49):
        fui.rect(dx0, 52, dx0 + 12, 56, slate[1]).line(dx0 + 4, 54, dx0 + 8, 54, top_m[5])
        fui.rect(dx0, 58, dx0 + 12, 62, slate[1]).line(dx0 + 4, 60, dx0 + 8, 60, top_m[5])
    # Louvered side vents on Q_WALL (0..31, 0..31)
    fui.rect(0, 0, 31, 31, slate[0], fill=False)
    for vy in range(8, 26, 4):
        fui.line(6, vy, 25, vy, slate[0]).line(6, vy + 1, 25, vy + 1, slate[4])

    fui.use(layer="02_fui_screen")
    # Banshee-44 Holographic Rifle Schematic on Q_GLOW (48..63, 32..47)!
    fui.rect(48, 32, 63, 47, holo[1], fill=False)
    fui.line(50, 39, 61, 39, holo[2]).rect(52, 38, 58, 40, holo[2])  # rifle receiver & barrel
    fui.line(53, 41, 52, 43, holo[2]).line(56, 41, 56, 43, holo[2])  # grip & mag
    fui.px(55, 37, holo[3]).line(50, 34, 56, 34, vang[2])            # optic & telemetry header
    reps["gunsmith_fui_workbench"] = save_block(fui, "gunsmith_fui_workbench")

    # 6. gunsmith_mc_workbench (64x64 Frontier Timber, Red Leather Mat & Forged Anvil Bench)
    mcw = SpriteDocument(64, 64)
    mcw.ensure_rig_layers(["00_quadrants", "01_grain_and_tools"])
    wood = hue_ramp("#6E4B2E", steps=6, hue_shift=14, dark=0.50, light=0.48)
    mat_r = hue_ramp("#9E2E2B", steps=5, hue_shift=14, dark=0.48, light=0.45)
    iron = hue_ramp("#4A505E", steps=6, hue_shift=14, dark=0.50, light=0.48)
    brass = ["#8C6223", "#E0A83B", "#FFF099"]

    mcw.use(layer="00_quadrants")
    mcw.band_dither(0, 0, 31, 31, [wood[3], wood[2], wood[1]], axis="v", strip=0.25)   # wood cabinet body
    mcw.rect(32, 0, 63, 31, mat_r[2])                                                  # crimson armorer leather mat
    mcw.band_dither(0, 32, 31, 63, [wood[4], wood[3], wood[2]], axis="v", strip=0.2)   # thick oak tabletop slab
    mcw.rect(32, 32, 47, 47, iron[1])                                                  # forged iron legs & vise
    mcw.rect(48, 32, 63, 47, brass[1])                                                 # brass/caliper gauge tray
    mcw.rect(32, 48, 63, 63, wood[2])                                                  # front apron

    mcw.use(layer="01_grain_and_tools")
    # Plank seams on Q_WALL & Q_LID
    for py in range(0, 32, 8):
        mcw.line(0, py, 31, py, wood[0])
    mcw.rect(0, 32, 31, 63, iron[0], fill=False)
    for bx, by in [(3, 35), (28, 35), (3, 60), (28, 60)]:
        mcw.rect(bx, by, bx + 1, by + 1, iron[4])
    # Stitched border & laid-out wrench/caliper silhouette on crimson armorer mat (Q_TRIM 32..63, 0..31)
    mcw.rect(33, 1, 62, 30, mat_r[0], fill=False)
    for sx in range(35, 61, 3):
        mcw.px(sx, 2, brass[1]).px(sx, 29, brass[1])
    mcw.line(39, 9, 55, 23, iron[4], pixel_perfect=True)
    mcw.line(55, 9, 39, 23, brass[1], pixel_perfect=True)
    # Iron vise jaws detail (Q_DARK) & brass gauge markings (Q_GLOW)
    mcw.rect(33, 33, 46, 46, iron[3], fill=False).line(35, 39, 44, 39, iron[5])
    mcw.rect(49, 33, 62, 46, brass[0], fill=False).line(51, 40, 60, 40, brass[2])
    reps["gunsmith_mc_workbench"] = save_block(mcw, "gunsmith_mc_workbench")

    return reps


# ==============================================================================
# PART A4: STRIKE BARRIER (32x32 TRANSLUCENT HEX FORCEFIELD) & RADIOLARIA FLUID
# ==============================================================================

def build_strike_barrier_and_radiolaria() -> None:
    # 1. strike_barrier.png — 32x32 seamless translucent Destiny 2 hexagonal energy forcefield
    # (Intentional alpha translucency so players see boss arenas through the forcefield!)
    im = Image.new("RGBA", (32, 32), (24, 96, 148, 52))
    px = im.load()
    # Seamless hexagonal Vex/Vanguard energy grid across 32x32
    for y in range(32):
        for x in range(32):
            # Brick-hex lattice (8x8 cells staggered every row)
            row = y // 8
            ly = y % 8
            lx = (x + (4 if row % 2 else 0)) % 8
            on_hex = False
            if ly in (0, 7) and 2 <= lx <= 5:
                on_hex = True
            elif ly in (1, 6) and lx in (1, 6):
                on_hex = True
            elif 2 <= ly <= 5 and lx in (0, 7):
                on_hex = True
            if on_hex:
                px[x, y] = (88, 228, 255, 196)
            # Subtle diagonal scanline shimmer
            elif (x + y) % 16 == 0:
                px[x, y] = (140, 245, 255, 112)
    # Vanguard/Cabal laser projector frame ticks along top & bottom edges
    for x in range(32):
        if (x // 4) % 2 == 0:
            px[x, 0] = (255, 148, 56, 235)
            px[x, 31] = (255, 148, 56, 235)
        else:
            px[x, 0] = (180, 250, 255, 220)
            px[x, 31] = (180, 250, 255, 220)
    im.save(BLOCK_DIR / "strike_barrier.png", optimize=True)

    # 2. radiolaria_still.png (16x128, 8 frames) & radiolaria_flow.png (32x256, 8 frames)
    # Preserves exact dimensions & .mcmeta for NeoForge fluid UVs while upgrading from 5 flat colors
    # to a luminous 10-step pearlescent Vex Milk ramp with geometric Vex circuit-sparks!
    rad_ramp = [
        (124, 202, 230, 228),
        (148, 216, 238, 232),
        (172, 228, 245, 235),
        (196, 238, 250, 238),
        (216, 246, 253, 242),
        (234, 251, 255, 245),
        (246, 254, 255, 248),
        (255, 255, 255, 252),
    ]
    frames = 8
    still_im = Image.new("RGBA", (16, 16 * frames))
    spx = still_im.load()
    for f in range(frames):
        ph = (f / frames) * 2.0 * math.pi
        for y in range(16):
            for x in range(16):
                # Swirling milky cellular plasma + crisp Vex geometric lattice sparks
                w1 = math.sin((x / 16.0) * 2.0 * math.pi + ph)
                w2 = math.cos((y / 16.0) * 2.0 * math.pi - ph + 0.7 * w1)
                w3 = math.sin(((x + y) / 16.0) * 2.0 * math.pi + ph)
                v = (0.42 * w1 + 0.42 * w2 + 0.26 * w3 + 1.1) / 2.2
                idx = max(0, min(len(rad_ramp) - 1, int(v * len(rad_ramp))))
                # Crisp Vex geometric circuit-spark nodes drifting smoothly
                if ((x + f) % 8 == 0 and (y + f // 2) % 8 in (0, 1)) or ((y + f) % 8 == 0 and (x - f // 2) % 8 == 4):
                    idx = min(len(rad_ramp) - 1, idx + 2)
                spx[x, f * 16 + y] = rad_ramp[idx]
    still_im.save(BLOCK_DIR / "radiolaria_still.png", optimize=True)

    flow_im = Image.new("RGBA", (32, 32 * frames))
    fpx = flow_im.load()
    for f in range(frames):
        ph = (f / frames) * 2.0 * math.pi
        scroll = f * 4
        for y in range(32):
            sy = (y - scroll) % 32
            for x in range(32):
                streak = math.sin((x / 8.0) * 2.0 * math.pi + 0.45 * math.sin((sy / 16.0) * 2.0 * math.pi))
                cur = math.cos((sy / 16.0) * 2.0 * math.pi + ph * 0.5)
                v = (0.55 * streak + 0.45 * cur + 1.0) / 2.0
                idx = max(0, min(len(rad_ramp) - 1, int(v * len(rad_ramp))))
                if (x % 8 == 3 and sy % 8 in (0, 1, 2)):
                    idx = len(rad_ramp) - 1
                fpx[x, f * 32 + y] = rad_ramp[idx]
    flow_im.save(BLOCK_DIR / "radiolaria_flow.png", optimize=True)


# ==============================================================================
# PART B1: IN-GAME REFERENCE UPGRADES ON CORE 8.0 ITEMS
# (Fieldron, Forma, Void Breach, Metallic-Ribbed Engrams, Banshee Telemetry)
# ==============================================================================

def build_fieldron_ingame_v4() -> SpriteDocument:
    """Actual Warframe Fieldron (referencing in-game icon): 3/4 isometric two-stage boxy Corpus
    gunmetal capacitor housing with glowing square cyan front window + glowing side cell + wire handle!"""
    metal = hue_ramp("#526075", steps=6, hue_shift=14, dark=0.55, light=0.52)
    collar = hue_ramp("#2D3545", steps=5, hue_shift=14, dark=0.50, light=0.42)
    cyan = ["#0D5C8C", "#1CC8FF", "#88F4FF", "#F0FFFF"]
    brass = ["#8C6422", "#E6B245"]

    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    # 3/4 boxy two-module Corpus block from front-left cube (5..17, 12..25) to rear-right module (15..27, 7..20)
    sil = [(17, 7), (25, 8), (27, 12), (27, 19), (15, 26), (6, 23), (5, 15)]
    doc.polygon(sil, metal[1], fill=True)
    # Top Corpus wire handle loop on rear module
    doc.rect(19, 5, 24, 8, collar[2], fill=False)

    doc.use(layer="01_body")
    # Rear-right Corpus capacitor module
    doc.polygon([(15, 9), (24, 7), (27, 11), (27, 19), (19, 23), (15, 18)], metal[2], fill=True)
    doc.polygon([(15, 9), (24, 7), (26, 10), (17, 13)], metal[4], fill=True)
    # Dark mid-body Corpus Coupling Collar separating front & rear cubes!
    doc.polygon([(12, 11), (17, 9), (20, 13), (20, 22), (16, 24), (12, 19)], collar[0], fill=True)
    # Front-left boxy Corpus emitter cube: front-left square face (5..13, 15..25) + top lid + right wall
    doc.polygon([(5, 15), (13, 12), (18, 15), (11, 18)], metal[4], fill=True)   # front cube top lid
    doc.polygon([(5, 15), (12, 18), (12, 25), (6, 23)], metal[3], fill=True)    # front-left square face
    doc.polygon([(12, 18), (18, 15), (18, 23), (12, 25)], metal[1], fill=True)  # front-right side wall

    doc.use(layer="02_facets")
    # Dark recessed bezels for the iconic glowing front square lens & rear side panel!
    doc.polygon([(6, 17), (11, 19), (11, 24), (6, 22)], collar[0], fill=True)
    doc.polygon([(20, 13), (26, 11), (26, 17), (20, 20)], collar[0], fill=True)
    doc.rect(15, 11, 16, 12, brass[1])  # Corpus brass bus latch on collar

    doc.use(layer="03_emissive")
    # 1. Glowing square cyan Corpus window on front-left cube face!
    doc.polygon([(7, 18), (10, 19), (10, 23), (7, 22)], cyan[1], fill=True)
    doc.rect(8, 19, 9, 21, cyan[2])
    # 2. Glowing rectangular cyan Corpus energy cell on rear-right module!
    doc.polygon([(21, 14), (25, 12), (25, 16), (21, 19)], cyan[1], fill=True)
    doc.line(22, 15, 24, 14, cyan[2], pixel_perfect=True)

    doc.use(layer="04_highlights")
    doc.px(8, 20, cyan[3]).px(23, 14, cyan[3])
    doc.line(6, 15, 12, 12, metal[5], pixel_perfect=True)

    return finish_item(doc, dark_ink="#0E1522", tint=0.44, rim=0.18)


def build_forma_ingame_v4() -> SpriteDocument:
    """Actual Warframe Forma (3/4 isometric ornate golden puzzle piece): flared jigsaw C-wings,
    deep 3D dark-bronze right/bottom extrusion walls, and glowing teal Orokin conduit slots!"""
    gold = hue_ramp("#EBA828", steps=7, hue_shift=18, dark=0.64, light=0.64, cool_target=18, warm_target=58)
    cyan = ["#0F6285", "#2CE6FF", "#B8FFFF", "#FFFFFF"]

    doc = make_item_doc()
    # Isometric flared 4-wing Forma silhouette (angled slightly in 3/4 perspective like the WF icon!)
    doc.use(layer="00_silhouette")
    # Extruded dark-bronze 3D shadow silhouette offset (+2, +2)
    wings = [
        [(13, 4), (20, 5), (19, 11), (14, 11)],   # top jigsaw tab
        [(20, 10), (27, 11), (26, 18), (19, 17)], # right jigsaw tab
        [(12, 18), (19, 18), (18, 26), (11, 25)], # bottom jigsaw tab
        [(4, 11), (12, 11), (11, 18), (4, 17)],   # left jigsaw tab
    ]
    doc.polygon([(10, 9), (22, 9), (22, 21), (10, 21)], gold[0], fill=True)
    for wpts in wings:
        doc.polygon(wpts, gold[1], fill=True)
        doc.polygon([(x + 1, y + 2) for x, y in wpts], gold[0], fill=True)
    # Flared C-hook serifs on outer wing corners (signature Forma silhouette!)
    for sx, sy in [(12, 4), (21, 5), (27, 10), (26, 19), (10, 25), (19, 26), (4, 10), (4, 18)]:
        doc.rect(sx, sy, sx + 1, sy + 1, gold[2])

    doc.use(layer="01_body")
    # Dark 3D extruded side walls on right/bottom
    for wpts in wings:
        doc.polygon([(x + 1, y + 2) for x, y in wpts], gold[1], fill=True)
    # Lit top golden puzzle faces
    doc.polygon(wings[0], gold[5], fill=True)
    doc.polygon(wings[3], gold[4], fill=True)
    doc.polygon(wings[1], gold[3], fill=True)
    doc.polygon(wings[2], gold[2], fill=True)
    doc.polygon([(11, 11), (19, 11), (19, 19), (11, 19)], gold[3], fill=True)

    doc.use(layer="02_facets")
    # Recessed dark Orokin keyway channels + raised ivory-gold ridges
    doc.line(15, 6, 15, 23, gold[0]).line(6, 14, 24, 14, gold[0])
    doc.line(13, 5, 18, 5, gold[6]).line(5, 12, 10, 12, gold[6])
    doc.line(21, 11, 25, 11, gold[5]).line(12, 20, 12, 24, gold[4])

    doc.use(layer="03_emissive")
    # 4 glowing teal-cyan Orokin sockets in the recessed keyways + central diamond!
    for cx, cy in [(15, 9), (20, 14), (15, 19), (10, 14)]:
        doc.rect(cx, cy, cx + 1, cy + 1, cyan[1]).px(cx, cy, cyan[2])
    doc.rect(14, 13, 16, 15, cyan[2]).px(15, 14, cyan[3])

    doc.use(layer="04_highlights")
    doc.px(14, 5, "#FFFFFF").px(6, 12, "#FFFFFF")

    return finish_item(doc, dark_ink="#241206", tint=0.45, rim=0.20)


def build_void_breach_ingame_v4() -> SpriteDocument:
    """Actual Destiny 2 Void Breach (referencing in-game screenshot): tall vertical razor-thin
    white-violet portal tear / eye-slit in space ringed by a vertical amethyst aura & Void wisps!"""
    vr = hue_ramp("#822CE8", steps=7, hue_shift=22, dark=0.68, light=0.68, cool_target=255, warm_target=325)
    doc = make_item_doc()
    doc.use(layer="00_silhouette")
    # Tall narrow vertical elliptical portal rift (x=10..22, y=3..28) + inward-pulled side wisps
    doc.ellipse(10, 3, 21, 28, vr[0], fill=True)
    doc.polygon([(7, 12), (11, 14), (11, 18), (8, 20)], vr[1], fill=True)
    doc.polygon([(24, 11), (20, 13), (20, 17), (23, 19)], vr[1], fill=True)

    doc.use(layer="01_body")
    doc.ellipse(10, 3, 21, 28, vr[1], fill=True)
    doc.ellipse(11, 5, 20, 26, vr[2], fill=True)
    # Dark Void event-horizon ring just outside the blazing vertical tear!
    doc.ellipse(12, 6, 19, 25, vr[0], fill=True)

    doc.use(layer="02_facets")
    # Bright glowing amethyst vertical portal rim (like the glowing ring in the D2 screenshot!)
    doc.ellipse(11, 5, 20, 26, vr[4], fill=False)
    doc.line(8, 14, 11, 15, vr[3], pixel_perfect=True)
    doc.line(23, 13, 20, 15, vr[3], pixel_perfect=True)

    doc.use(layer="03_emissive")
    # Blazing vertical white-lilac spatial slit down the center (x=15..16, y=5..26)!
    doc.polygon([(15, 5), (17, 15), (16, 26), (14, 16)], vr[5], fill=True)
    doc.line(15, 6, 15, 25, vr[6]).line(16, 7, 16, 24, "#FFFFFF")

    doc.use(layer="04_highlights")
    doc.rect(15, 13, 16, 18, "#FFFFFF")
    doc.px(12, 9, vr[6]).px(19, 21, vr[6])

    return finish_item(doc, dark_ink="#120624", tint=0.48, rim=0.16)


def build_engram_ingame_v4(tier: str) -> SpriteDocument:
    """In-game Destiny 2 Engram (referencing 3D dodecahedron model): structural metallic/gilded
    dodecahedral edge-ribs framing glowing concentric spiderweb-pentagon crystal faces!"""
    specs = {
        "uncommon": (
            hue_ramp("#22C96B", steps=7, hue_shift=20, dark=0.60, light=0.62, cool_target=205, warm_target=72),
            ["#1A332B", "#2F5749", "#5C8F7B"], "#C4FFE0", "#FFFFFF", "#0A211A",
        ),
        "rare": (
            hue_ramp("#2684FF", steps=7, hue_shift=20, dark=0.60, light=0.62, cool_target=250, warm_target=185),
            ["#192842", "#2F4A73", "#6286B8"], "#B8F0FF", "#FFFFFF", "#0B162E",
        ),
        "legendary": (
            hue_ramp("#9E34F2", steps=7, hue_shift=22, dark=0.60, light=0.64, cool_target=258, warm_target=320),
            ["#28183D", "#4C306E", "#8862B0"], "#F5B8FF", "#FFFFFF", "#180B2B",
        ),
        "exotic": (
            hue_ramp("#F7B422", steps=7, hue_shift=18, dark=0.58, light=0.65, cool_target=20, warm_target=58),
            ["#5C340E", "#A6681E", "#E6B24C"], "#FFF5A8", "#FFFFFF", "#261306",
        ),
    }
    ramp, rib, inner_glow, pure_w, ink = specs[tier]
    outer = [(16, 5), (22, 7), (26, 12), (26, 18), (23, 24), (16, 26), (9, 24), (6, 18), (6, 12), (10, 7)]
    inner = [(16, 10), (21, 14), (19, 20), (13, 20), (11, 14)]

    doc = make_item_doc()
    doc.use(layer="00_silhouette").polygon(outer, ramp[2], fill=True)

    doc.use(layer="01_body")
    doc.polygon([outer[8], outer[9], outer[0], inner[0], inner[4]], ramp[5], fill=True)
    doc.polygon([outer[0], outer[1], outer[2], inner[1], inner[0]], ramp[4], fill=True)
    doc.polygon([outer[6], outer[7], outer[8], inner[4], inner[3]], ramp[3], fill=True)
    doc.polygon([outer[2], outer[3], outer[4], inner[2], inner[1]], ramp[2], fill=True)
    doc.polygon([outer[4], outer[5], outer[6], inner[3], inner[2]], ramp[1], fill=True)

    doc.use(layer="02_facets")
    # Glowing central crystal pentagon with concentric spiderweb inner pentagon ring!
    doc.polygon(inner, ramp[5], fill=True)
    doc.polygon([(16, 12), (19, 14), (18, 18), (14, 18), (13, 14)], ramp[6], fill=True)
    # Structural metallic/gold dodecahedral frame ribs along the 5 spokes & pentagon rim!
    spokes = [(inner[0], (16, 6)), (inner[1], (25, 12)), (inner[2], (22, 23)), (inner[3], (10, 23)), (inner[4], (7, 12))]
    for idx, ((x0, y0), (x1, y1)) in enumerate(spokes):
        rc = rib[2] if idx in (0, 4) else rib[1] if idx == 1 else rib[0]
        doc.line(x0, y0, x1, y1, rc, pixel_perfect=True)
    for i in range(5):
        a, b = inner[i], inner[(i + 1) % 5]
        rc = rib[2] if i in (0, 4) else rib[1]
        doc.line(a[0], a[1], b[0], b[1], rc, pixel_perfect=True)

    doc.use(layer="03_emissive")
    # Concentric luminous lattice lines just inside the pentagon & side facets
    doc.polygon([(16, 12), (19, 15), (18, 18), (14, 18), (13, 15)], inner_glow, fill=False)
    doc.rect(15, 14, 17, 16, inner_glow)

    doc.use(layer="04_highlights")
    doc.rect(15, 14, 16, 15, pure_w)
    doc.px(13, 10, pure_w).px(9, 13, inner_glow)
    if tier == "exotic":
        # Gilded Exotic filigree vertex crowns
        for vx, vy in inner:
            doc.px(vx, vy, "#FFE885")

    return finish_item(doc, dark_ink=ink, tint=0.46, rim=0.18)


def build_telemetry_ingame_v4() -> SpriteDocument:
    """In-game Destiny Weapon Telemetry: angled slate-blue & bronze Banshee-44 ballistic cartridge
    stamped with the glowing white-cyan winged Gunsmith sword/arrow crest!"""
    slate = hue_ramp("#3F5473", steps=6, hue_shift=16, dark=0.55, light=0.52)
    bronze = hue_ramp("#C48A3A", steps=6, hue_shift=16, dark=0.52, light=0.55)
    cyan = ["#1982BA", "#66ECFF", "#E8FFFF", "#FFFFFF"]

    doc = make_item_doc()
    # Angled diamond-plaque cartridge matching D1/D2 Weapon Telemetry silhouette
    plaque = [(16, 4), (26, 12), (26, 19), (16, 27), (6, 19), (6, 12)]
    doc.use(layer="00_silhouette").polygon(plaque, slate[1], fill=True)

    doc.use(layer="01_body")
    doc.polygon([(16, 4), (16, 27), (6, 19), (6, 12)], slate[3], fill=True)
    doc.polygon([(16, 4), (26, 12), (26, 19), (16, 27)], slate[1], fill=True)
    # Bronze Gunsmith top & bottom end-caps
    doc.polygon([(16, 4), (22, 9), (16, 10), (10, 9)], bronze[3], fill=True)
    doc.polygon([(10, 22), (16, 21), (22, 22), (16, 27)], bronze[1], fill=True)

    doc.use(layer="02_facets")
    doc.polygon([(16, 8), (23, 14), (16, 22), (9, 14)], slate[0], fill=True)
    doc.line(7, 12, 15, 5, bronze[4], pixel_perfect=True)

    doc.use(layer="03_emissive")
    # Iconic Banshee-44 Winged Ballistic Sword/Arrow Crest inside the telemetry diamond!
    doc.line(16, 10, 16, 20, cyan[2])                      # central sword/arrow spine
    doc.px(15, 11, cyan[2]).px(17, 11, cyan[2])            # arrowhead
    # Swept left & right Gunsmith wings
    doc.polygon([(14, 15), (10, 12), (11, 16), (14, 17)], cyan[1], fill=True)
    doc.polygon([(18, 15), (22, 12), (21, 16), (18, 17)], cyan[1], fill=True)

    doc.use(layer="04_highlights")
    doc.line(16, 10, 16, 15, cyan[3]).px(11, 13, cyan[2]).px(21, 13, cyan[2])

    return finish_item(doc, dark_ink="#0E1626", tint=0.45, rim=0.18)


# ==============================================================================
# PART B2: 7 CANONICAL 8.0 FACTION SALVAGE ITEMS + RADIOLARIA BUCKET + 4 PROTO-SHIELDS
# ==============================================================================

def build_faction_salvage_v4() -> dict[str, SpriteDocument]:
    out = {}

    # 1. ether_induction_coil (Fallen: Exposed glowing cyan Ether plasma core wrapped in 4 raised copper coils!)
    d = make_item_doc()
    cop = hue_ramp("#D98536", steps=6, hue_shift=16, dark=0.55, light=0.58)
    ind = hue_ramp("#38486B", steps=5, hue_shift=16, dark=0.50, light=0.48)
    eth = ["#14689E", "#42DCFF", "#B8FAFF", "#FFFFFF"]
    d.use(layer="00_silhouette")
    d.capsule(8, 23, 23, 8, 4.2, 4.2, ind[1])
    # Raised copper coil ribs & end-flanges jutting out along silhouette for unmistakable coil profile!
    for t in (0, 4, 8, 12):
        cx, cy = 9 + t, 22 - t
        d.capsule(cx - 3, cy - 3, cx + 3, cy + 3, 1.5, 1.5, cop[2])
    d.use(layer="01_body")
    d.polygon([(4, 20), (11, 27), (14, 24), (7, 17)], ind[3], fill=True)
    d.polygon([(18, 7), (25, 14), (27, 11), (20, 4)], ind[4], fill=True)
    d.capsule(10, 21, 21, 10, 3.2, 3.2, eth[0])
    d.use(layer="03_emissive")
    d.capsule(10, 21, 21, 10, 2.1, 2.1, eth[1])
    d.line(10, 21, 21, 10, eth[2], pixel_perfect=True)
    d.use(layer="02_facets")
    # 4 prominent copper induction coil rings wrapping OVER the glowing Ether core!
    for t in (2, 5, 8, 11):
        cx, cy = 9 + t, 22 - t
        d.line(cx - 3, cy - 3, cx + 3, cy + 3, cop[4], pixel_perfect=True)
        d.line(cx - 2, cy - 3, cx + 3, cy + 2, cop[1], pixel_perfect=True)
    d.use(layer="04_highlights").px(14, 17, eth[3]).px(17, 14, eth[3])
    out["ether_induction_coil"] = finish_item(d, "#111626")

    # 2. runed_marrow (Hive: Spiked multi-prong bleached Hive chitin bone-spur with glowing Soulfire runes!)
    d = make_item_doc()
    bone = hue_ramp("#D4C7A5", steps=6, hue_shift=16, dark=0.55, light=0.50)
    soul = ["#136E35", "#38F57D", "#B8FFD0", "#FFFFFF"]
    d.use(layer="00_silhouette")
    d.polygon([(26, 4), (22, 14), (13, 24), (5, 27), (7, 19), (16, 10)], bone[1], fill=True)
    # Jagged Hive chitin side-thorns!
    d.polygon([(14, 12), (9, 7), (11, 15)], bone[2], fill=True)
    d.polygon([(19, 17), (25, 19), (16, 21)], bone[1], fill=True)
    d.polygon([(10, 17), (5, 14), (8, 20)], bone[2], fill=True)
    d.use(layer="01_body")
    d.polygon([(26, 4), (16, 10), (7, 19), (5, 27), (15, 16)], bone[4], fill=True)
    d.polygon([(14, 12), (9, 7), (11, 15)], bone[4], fill=True)
    d.polygon([(26, 4), (22, 14), (13, 24), (5, 27)], bone[2], fill=True)
    d.polygon([(19, 17), (25, 19), (16, 21)], bone[1], fill=True)
    d.use(layer="02_facets")
    d.line(8, 24, 23, 7, "#232B24", pixel_perfect=True)
    d.use(layer="03_emissive")
    # Carved blazing green Hive runes down the marrow groove!
    for rx, ry in [(10, 21), (14, 17), (18, 13), (21, 9)]:
        d.rect(rx, ry, rx + 1, ry + 1, soul[1])
        d.px(rx, ry, soul[2])
    d.px(15, 16, soul[3])
    d.use(layer="04_highlights").line(16, 10, 25, 5, bone[5], pixel_perfect=True)
    out["runed_marrow"] = finish_item(d, "#1A1812")

    # 3. conduit_lens (Vex: Hammered Vex-bronze triangular Goblin photoreceptor housing crimson/cyan eye)
    d = make_item_doc()
    brz = hue_ramp("#B88944", steps=6, hue_shift=16, dark=0.55, light=0.52)
    red = ["#7A0F1E", "#EB1E36", "#FF6B6B", "#FFF0F0"]
    tri = [(16, 4), (27, 23), (23, 26), (9, 26), (5, 23)]
    d.use(layer="00_silhouette").polygon(tri, brz[1], fill=True)
    d.use(layer="01_body")
    d.polygon([(16, 4), (16, 26), (9, 26), (5, 23)], brz[4], fill=True)
    d.polygon([(16, 4), (27, 23), (23, 26), (16, 26)], brz[2], fill=True)
    d.use(layer="02_facets")
    d.circle(16, 18, 6, "#1E1918", fill=True)
    d.line(16, 6, 16, 11, "#5CE8FF")  # Vex Radiolarian top data trace
    d.use(layer="03_emissive")
    d.circle(16, 18, 5, red[0], fill=True)
    d.circle(16, 18, 3, red[1], fill=True)
    d.rect(15, 17, 17, 19, red[2])
    d.use(layer="04_highlights").px(15, 17, red[3]).px(16, 18, red[3])
    out["conduit_lens"] = finish_item(d, "#21160A")

    # 4. breech_seal (Cabal: Heavy imperial gold & legion-red pressurized artillery breech ring)
    d = make_item_doc()
    gold = hue_ramp("#D49B38", steps=6, hue_shift=16, dark=0.52, light=0.55)
    iron = hue_ramp("#4A464D", steps=5, hue_shift=14, dark=0.50, light=0.45)
    cred = ["#9E2222", "#FF5938", "#FFD299"]
    d.use(layer="00_silhouette").ellipse(4, 8, 27, 24, iron[1], fill=True)
    # Carve hollow pressurized breech bore in center!
    d.ellipse(12, 14, 19, 18, (0, 0, 0, 0), fill=True)
    d.use(layer="01_body")
    d.ellipse(4, 8, 27, 24, iron[1], fill=True)
    d.ellipse(5, 8, 26, 21, gold[3], fill=True)
    d.ellipse(10, 12, 21, 19, iron[0], fill=True)
    d.use(layer="02_facets")
    for lx in (7, 15, 23):
        d.rect(lx, 9, lx + 1, 11, cred[0])
        d.rect(lx, 20, lx + 1, 22, cred[0])
    d.use(layer="03_emissive")
    d.ellipse(11, 13, 20, 19, cred[1], fill=False)
    d.use(layer="04_highlights").line(9, 9, 20, 9, gold[5]).px(12, 14, cred[2])
    out["breech_seal"] = finish_item(d, "#1F1412")

    # 5. inversion_knot (Taken: Pitch-black Taken Blight sphere ringed by stark sterling-white/cyan corona)
    d = make_item_doc()
    tk = ["#090B12", "#141B29", "#2D4663", "#7CD4EB", "#DCF8FF", "#FFFFFF"]
    d.use(layer="00_silhouette")
    d.circle(16, 16, 8, tk[2], fill=True)
    d.capsule(6, 22, 26, 10, 2.2, 2.2, tk[2])
    d.capsule(10, 6, 22, 26, 1.8, 1.8, tk[2])
    d.use(layer="01_body")
    d.capsule(6, 22, 26, 10, 2.0, 2.0, tk[3])
    d.capsule(10, 6, 22, 26, 1.6, 1.6, tk[3])
    # Pitch-black Taken void core!
    d.circle(16, 16, 6, tk[0], fill=True)
    d.use(layer="02_facets")
    d.circle(16, 16, 6, tk[4], fill=False)
    d.circle(16, 16, 7, tk[3], fill=False)
    d.use(layer="03_emissive")
    d.line(6, 22, 11, 19, tk[4], pixel_perfect=True).line(21, 13, 26, 10, tk[5], pixel_perfect=True)
    d.use(layer="04_highlights").px(12, 11, tk[5]).px(20, 21, tk[5])
    out["inversion_knot"] = finish_item(d, "#070910", tint=0.50, rim=0.14)

    # 6. dark_ether_bellows (Scorn: Spiked rusted-iron & brass censer leaking corrupted violet Dark Ether)
    d = make_item_doc()
    rust = hue_ramp("#7D4930", steps=6, hue_shift=16, dark=0.52, light=0.48)
    deth = ["#3D1E8C", "#7B42F5", "#C89EFF", "#F5E8FF"]
    d.use(layer="00_silhouette")
    d.polygon([(7, 14), (18, 7), (25, 14), (18, 25), (9, 25)], rust[1], fill=True)
    d.capsule(19, 10, 26, 5, 2.0, 1.5, deth[1])
    d.use(layer="01_body")
    d.polygon([(7, 14), (18, 7), (16, 25), (9, 25)], rust[3], fill=True)
    d.polygon([(18, 7), (25, 14), (18, 25), (16, 25)], rust[1], fill=True)
    d.use(layer="02_facets")
    d.line(9, 15, 19, 22, "#B88A3D", pixel_perfect=True)
    d.line(12, 11, 22, 18, "#B88A3D", pixel_perfect=True)
    d.use(layer="03_emissive")
    # Corrupted Dark Ether vents & rising smoke plume
    d.rect(13, 15, 16, 18, deth[1]).px(14, 16, deth[2])
    d.line(19, 10, 25, 5, deth[2], pixel_perfect=True).px(26, 5, deth[3])
    d.use(layer="04_highlights").px(14, 15, deth[3])
    out["dark_ether_bellows"] = finish_item(d, "#1A0F17")

    # 7. resonant_tine (Dread: Split Pyramid obsidian tuning-fork relic vibrating with amber Resonance)
    d = make_item_doc()
    obs = hue_ramp("#2E283D", steps=6, hue_shift=16, dark=0.52, light=0.48)
    res = ["#B85214", "#FF9E24", "#FFE375", "#FFFFEB"]
    d.use(layer="00_silhouette")
    # Base handle + twin separated Pyramid tuning-fork prongs bridged by harmonic waves!
    d.polygon([(6, 26), (9, 20), (13, 22), (9, 27)], obs[1], fill=True)
    d.capsule(10, 21, 22, 5, 1.8, 1.2, obs[2])
    d.capsule(12, 22, 27, 10, 1.8, 1.2, obs[1])
    d.capsule(15, 14, 23, 9, 1.5, 1.5, res[0])
    d.use(layer="01_body")
    d.capsule(10, 21, 22, 5, 1.6, 1.0, obs[4])
    d.capsule(12, 22, 27, 10, 1.6, 1.0, obs[2])
    d.polygon([(6, 26), (10, 20), (13, 22), (9, 27)], "#D4A23E", fill=True)
    d.use(layer="03_emissive")
    # Blazing golden-amber Pyramid Resonance standing waves between the two prongs!
    d.line(14, 16, 18, 18, res[1], pixel_perfect=True)
    d.line(17, 12, 22, 14, res[2], pixel_perfect=True)
    d.line(20, 8, 25, 10, res[2], pixel_perfect=True)
    d.use(layer="04_highlights").px(19, 13, res[3]).px(22, 9, res[3])
    out["resonant_tine"] = finish_item(d, "#120D1C")

    return out


def build_bucket_and_protoshields_v4() -> dict[str, SpriteDocument]:
    out = {}

    # 1. radiolaria_bucket (32x32 Vex-bronze & steel containment bucket brimming with glowing Vex Milk!)
    b = make_item_doc()
    iron = hue_ramp("#6D7B91", steps=6, hue_shift=14, dark=0.52, light=0.52)
    brz = ["#7D5A24", "#CF9A42", "#FFE699"]
    milk = ["#7AD9F5", "#B8F2FF", "#ECFFFF", "#FFFFFF"]
    b.use(layer="00_silhouette")
    b.polygon([(7, 9), (24, 9), (22, 25), (18, 27), (13, 27), (9, 25)], iron[1], fill=True)
    b.ellipse(8, 6, 23, 13, milk[0], fill=True)
    b.use(layer="01_body")
    b.band_dither(7, 11, 24, 27, [iron[3], iron[4], iron[2], iron[1], iron[0]], axis="h", strip=0.2)
    # Vex-bronze reinforcing rim & bottom band
    b.line(8, 13, 23, 13, brz[1]).line(10, 24, 21, 24, brz[1])
    b.use(layer="03_emissive")
    # Glowing white-cyan Vex Radiolarian fluid surface + sloshing drip over front rim!
    b.ellipse(8, 7, 23, 12, milk[1], fill=True)
    b.ellipse(10, 8, 21, 11, milk[2], fill=True)
    b.rect(12, 9, 18, 10, milk[3])
    b.line(18, 12, 18, 16, milk[2]).px(18, 17, milk[3])  # glowing Vex milk drip
    b.use(layer="04_highlights").line(10, 14, 11, 23, iron[5], pixel_perfect=True)
    out["radiolaria_bucket"] = finish_item(b, "#111824")

    # 2..5. proto_shield_mk1, mk2, mk3, prime (Escalating 32x32 Corpus -> Orokin Prime Shield Generators!)
    shield_tiers = [
        ("proto_shield_mk1", "#58687D", "#8294AB", ["#126894", "#33C8FF", "#B2F4FF", "#FFFFFF"], 1),
        ("proto_shield_mk2", "#4B6385", "#96B2D6", ["#1452B8", "#3B9EFF", "#B8E6FF", "#FFFFFF"], 2),
        ("proto_shield_mk3", "#4A4673", "#A69EE0", ["#4F1FB8", "#9B5CFF", "#E5B8FF", "#FFFFFF"], 3),
        ("proto_shield_prime", "#EDE6D6", "#E8B43C", ["#1182A8", "#47F0FF", "#C4FFFF", "#FFFFFF"], 4),
    ]
    for sid, hull_hex, trim_hex, glow, rank in shield_tiers:
        d = make_item_doc()
        hr = hue_ramp(hull_hex, steps=6, hue_shift=16, dark=0.52, light=0.50)
        tr = hue_ramp(trim_hex, steps=6, hue_shift=16, dark=0.50, light=0.55)
        d.use(layer="00_silhouette")
        # Core shield generator kite + escalating sideemitter wings for MK2/MK3/Prime!
        d.polygon([(16, 5), (24, 11), (22, 22), (16, 27), (10, 22), (8, 11)], hr[1], fill=True)
        if rank >= 2:
            d.polygon([(5, 9), (9, 11), (8, 19), (5, 16)], tr[2], fill=True)
            d.polygon([(27, 9), (23, 11), (24, 19), (27, 16)], tr[1], fill=True)
        if rank >= 3:
            d.rect(14, 3, 18, 6, tr[3])
        if rank == 4:  # Prime golden halo-crescents!
            d.polygon([(4, 6), (9, 8), (7, 21), (4, 17)], tr[3], fill=True)
            d.polygon([(28, 6), (23, 8), (25, 21), (28, 17)], tr[2], fill=True)

        d.use(layer="01_body")
        d.polygon([(16, 5), (16, 27), (10, 22), (8, 11)], hr[4], fill=True)
        d.polygon([(16, 5), (24, 11), (22, 22), (16, 27)], hr[2], fill=True)
        if rank >= 2:
            d.rect(4, 6, 9, 21, tr[4])
            d.rect(23, 6, 28, 21, tr[2])

        d.use(layer="02_facets")
        d.polygon([(16, 8), (21, 13), (16, 23), (11, 13)], "#141A29", fill=True)
        if rank >= 3:
            d.line(12, 7, 19, 7, tr[4])

        d.use(layer="03_emissive")
        # Projected hexagonal energy barrier core inside emitter
        d.polygon([(16, 9), (20, 13), (16, 21), (12, 13)], glow[1], fill=True)
        d.polygon([(16, 11), (18, 14), (16, 18), (14, 14)], glow[2], fill=True)
        if rank >= 2:
            d.line(6, 12, 6, 16, glow[1]).line(26, 12, 26, 16, glow[1])

        d.use(layer="04_highlights")
        d.rect(15, 13, 17, 15, glow[3])
        out[sid] = finish_item(d, "#101524")

    return out


# ==============================================================================
# PART B3: 12 LEGACY FACTION DROPS/TOKENS + 15 BOSS SUMMON RELICS + BOLTS/EGGS
# ==============================================================================

def build_legacy_materials_and_summons_v4() -> dict[str, SpriteDocument]:
    out = {}

    # 1. mote_of_light: Iconic Destiny glowing white-cyan Tetrahedral Pyramid Mote!
    d = make_item_doc()
    mr = ["#3B6496", "#6EA8DE", "#B2E2FF", "#EAF9FF", "#FFFFFF"]
    d.use(layer="00_silhouette").polygon([(16, 5), (26, 22), (16, 26), (6, 22)], mr[1], fill=True)
    d.use(layer="01_body")
    d.polygon([(16, 5), (16, 26), (6, 22)], mr[3], fill=True)
    d.polygon([(16, 5), (26, 22), (16, 26)], mr[1], fill=True)
    d.use(layer="03_emissive")
    d.polygon([(16, 9), (21, 20), (16, 23), (11, 20)], mr[3], fill=True)
    d.line(16, 7, 16, 24, mr[4])
    d.use(layer="04_highlights").rect(14, 14, 17, 18, mr[4])
    out["mote_of_light"] = finish_item(d, "#162642", tint=0.50)

    # 2. conquest_token: Gleaming Cabal/Raid Imperial Gold Spoils-of-Conquest Medallion!
    d = make_item_doc()
    gr = hue_ramp("#E6A82E", steps=6, hue_shift=16, dark=0.52, light=0.58)
    d.use(layer="00_silhouette").circle(16, 16, 10, gr[1], fill=True)
    d.use(layer="01_body").circle(16, 16, 10, gr[3], fill=True).circle(15, 15, 8, gr[4], fill=True)
    d.use(layer="02_facets").circle(16, 16, 7, gr[1], fill=False)
    # Embossed Raid Skull/Crown star emblem
    d.polygon([(16, 10), (20, 16), (16, 22), (12, 16)], gr[1], fill=True)
    d.polygon([(16, 11), (19, 16), (16, 20), (13, 16)], gr[5], fill=True)
    d.use(layer="04_highlights").line(11, 8, 16, 7, "#FFFFE0", pixel_perfect=True)
    out["conquest_token"] = finish_item(d, "#261506")

    # 3. cabal_plating: Layered Legion Red & Gunmetal armored ballistic shield plate
    d = make_item_doc()
    ir = hue_ramp("#575D6B", steps=6, hue_shift=14, dark=0.52, light=0.48)
    rd = hue_ramp("#C4342D", steps=5, hue_shift=14, dark=0.50, light=0.48)
    d.use(layer="00_silhouette").polygon([(8, 6), (24, 6), (26, 16), (16, 26), (6, 16)], ir[1], fill=True)
    d.use(layer="01_body")
    d.polygon([(8, 6), (16, 6), (16, 26), (6, 16)], ir[3], fill=True)
    d.polygon([(16, 6), (24, 6), (26, 16), (16, 26)], ir[1], fill=True)
    d.polygon([(10, 9), (22, 9), (23, 15), (16, 22), (9, 15)], rd[2], fill=True)
    d.use(layer="02_facets").polygon([(14, 11), (18, 11), (19, 16), (16, 19), (13, 16)], "#E0A83B", fill=True)
    d.use(layer="04_highlights").line(9, 7, 16, 7, ir[5])
    out["cabal_plating"] = finish_item(d, "#1A1214")

    # 4. dark_ether: Swirling corrupted Scorn indigo-violet plasma cluster
    d = make_item_doc()
    de = hue_ramp("#6B38E8", steps=6, hue_shift=20, dark=0.58, light=0.60)
    d.use(layer="00_silhouette").circle(16, 16, 9, de[0], fill=True)
    d.use(layer="01_body").circle(16, 16, 8, de[1], fill=True).circle(15, 15, 6, de[3], fill=True)
    d.use(layer="03_emissive").circle(15, 15, 4, de[4], fill=True).rect(14, 14, 16, 16, de[5])
    d.line(9, 12, 13, 10, de[4], pixel_perfect=True).line(19, 21, 22, 18, de[3], pixel_perfect=True)
    out["dark_ether"] = finish_item(d, "#120826")

    # 5. resonant_shard: Jagged Pyramid obsidian & blazing amber Resonance crystal splinter
    d = make_item_doc()
    rs = hue_ramp("#F29422", steps=6, hue_shift=18, dark=0.58, light=0.62)
    d.use(layer="00_silhouette").polygon([(18, 4), (24, 12), (20, 24), (12, 27), (8, 17), (12, 8)], "#241E30", fill=True)
    d.use(layer="01_body")
    d.polygon([(18, 4), (16, 16), (8, 17), (12, 8)], "#3E3552", fill=True)
    d.polygon([(18, 4), (24, 12), (20, 24), (12, 27), (16, 16)], "#241E30", fill=True)
    d.use(layer="03_emissive").polygon([(17, 7), (21, 13), (14, 24), (12, 15)], rs[3], fill=True)
    d.line(17, 8, 14, 22, rs[5], pixel_perfect=True)
    out["resonant_shard"] = finish_item(d, "#120C1A")

    # 6. taken_residue: Drifting sterile-white & abyssal-black Taken Essence wisp
    d = make_item_doc()
    d.use(layer="00_silhouette").polygon([(16, 4), (23, 12), (22, 22), (16, 27), (10, 22), (9, 12)], "#162436", fill=True)
    d.use(layer="01_body").polygon([(16, 5), (22, 13), (21, 21), (16, 26), (11, 21), (10, 13)], "#5CA8C9", fill=True)
    d.polygon([(16, 9), (19, 15), (16, 23), (13, 15)], "#0B0E17", fill=True)
    d.use(layer="03_emissive").polygon([(16, 8), (20, 15), (16, 24), (12, 15)], "#D9FBFF", fill=False)
    d.use(layer="04_highlights").px(16, 7, "#FFFFFF").px(16, 24, "#FFFFFF")
    out["taken_residue"] = finish_item(d, "#080C14")

    # 7. eclipse_monolith_cipher: Imperial Cabal/Nezarec golden codex tablet with glowing purple rune
    d = make_item_doc()
    gd = hue_ramp("#CFA03C", steps=6, hue_shift=16, dark=0.52, light=0.55)
    d.use(layer="00_silhouette").rounded_rect(8, 5, 23, 26, gd[1], radius=2, fill=True)
    d.use(layer="01_body").rect(8, 5, 23, 26, gd[3]).rect(10, 7, 21, 24, "#2B1B3D")
    d.use(layer="03_emissive")
    d.polygon([(16, 9), (20, 15), (16, 22), (12, 15)], "#C84CFF", fill=True)
    d.rect(15, 14, 17, 17, "#FFE0FF")
    out["eclipse_monolith_cipher"] = finish_item(d, "#1C1026")

    # 8. vanguard_communicator: Tactical Vanguard blue/orange wrist-holopad transceiver
    d = make_item_doc()
    bl = hue_ramp("#38547A", steps=6, hue_shift=16, dark=0.52, light=0.50)
    d.use(layer="00_silhouette")
    d.rounded_rect(7, 7, 24, 26, bl[1], radius=2, fill=True)
    d.rect(19, 4, 21, 8, "#8C9BB0")  # antenna stub
    d.use(layer="01_body").rect(7, 7, 24, 26, bl[3]).rect(7, 7, 24, 10, "#EB6E28")
    d.rect(9, 11, 22, 22, "#0E283B")
    d.use(layer="03_emissive")
    # Vanguard V-chevron hologram on screen!
    d.line(11, 13, 15, 20, "#5CEEFF", pixel_perfect=True).line(20, 13, 16, 20, "#5CEEFF", pixel_perfect=True)
    d.px(15, 14, "#FFFFFF").px(16, 14, "#FFFFFF")
    out["vanguard_communicator"] = finish_item(d, "#101826")

    # 9. hive_chitin_fragment: Layered serrated Hive bone-plate with soulfire edge
    d = make_item_doc()
    bn = hue_ramp("#BDAD88", steps=6, hue_shift=14, dark=0.52, light=0.48)
    d.use(layer="00_silhouette").polygon([(15, 5), (25, 10), (24, 21), (14, 26), (6, 19), (8, 9)], bn[1], fill=True)
    d.use(layer="01_body")
    d.polygon([(15, 5), (16, 25), (6, 19), (8, 9)], bn[4], fill=True)
    d.polygon([(15, 5), (25, 10), (24, 21), (14, 26)], bn[2], fill=True)
    d.use(layer="02_facets").line(10, 12, 20, 15, bn[0], pixel_perfect=True).line(9, 17, 19, 20, bn[0], pixel_perfect=True)
    d.use(layer="03_emissive").line(14, 8, 15, 22, "#38F27A")
    out["hive_chitin_fragment"] = finish_item(d, "#1C1912")

    # 10. plundered_ether_alloy: Angled Eliksni House ingot inlaid with glowing Ether conduit
    d = make_item_doc()
    al = hue_ramp("#5C7494", steps=6, hue_shift=16, dark=0.52, light=0.52)
    d.use(layer="00_silhouette").polygon([(9, 8), (25, 8), (23, 23), (6, 23)], al[1], fill=True)
    d.use(layer="01_body")
    d.polygon([(9, 8), (25, 8), (22, 15), (8, 15)], al[4], fill=True)
    d.polygon([(8, 15), (22, 15), (23, 23), (6, 23)], al[2], fill=True)
    d.use(layer="02_facets").rect(10, 12, 21, 18, "#8C5E2A")
    d.use(layer="03_emissive").line(11, 15, 20, 15, "#6BF0FF").rect(14, 14, 17, 16, "#E8FFFF")
    out["plundered_ether_alloy"] = finish_item(d, "#111824")

    # 11. scorch_ether_core: Pressurized Fallen Scorch Cannon magma-solar core!
    d = make_item_doc()
    sc = hue_ramp("#F56E1E", steps=6, hue_shift=18, dark=0.55, light=0.60)
    d.use(layer="00_silhouette").circle(16, 16, 10, "#3D2A24", fill=True)
    d.use(layer="01_body").circle(16, 16, 10, "#594238", fill=True).circle(16, 16, 7, sc[2], fill=True)
    d.use(layer="03_emissive").circle(16, 16, 5, sc[4], fill=True).circle(15, 15, 2, "#FFFFE0", fill=True)
    for ax, ay in [(16, 6), (16, 25), (6, 16), (25, 16)]:
        d.rect(ax, ay, ax + 1, ay + 1, sc[3])
    out["scorch_ether_core"] = finish_item(d, "#21110B")

    # 12. vex_radiolarian_core: Brass-capped Vex Mind cylindrical core glowing with white-cyan Vex Milk
    d = make_item_doc()
    vz = hue_ramp("#B8883E", steps=6, hue_shift=16, dark=0.52, light=0.55)
    d.use(layer="00_silhouette").rounded_rect(9, 5, 22, 26, vz[1], radius=3, fill=True)
    d.use(layer="01_body")
    d.band_dither(9, 5, 22, 9, [vz[3], vz[5], vz[2]], axis="h", strip=0.2)
    d.band_dither(9, 22, 22, 26, [vz[3], vz[4], vz[1]], axis="h", strip=0.2)
    d.rect(10, 10, 21, 21, "#184E66")
    d.use(layer="03_emissive")
    d.rect(11, 10, 20, 21, "#8CF2FF").rect(13, 11, 18, 20, "#E8FFFF").rect(14, 13, 17, 18, "#FFFFFF")
    out["vex_radiolarian_core"] = finish_item(d, "#1F160A")

    # 13..27. ALL 15 RAID / STRIKE BOSS SUMMON RELICS (Faction-Distinct Relics instead of 2-color diamonds!)
    summon_specs = [
        # (id, faction_style, primary_hex, glow_hex)
        ("summon_atheon_boss",    "vex_aegis",   "#C99B42", "#66F4FF"),
        ("summon_templar",        "vex_aegis",   "#9E8866", "#FFE066"),
        ("summon_protheon_boss",  "vex_aegis",   "#8C6B38", "#FF4D5E"),
        ("summon_crota",          "hive_sword",  "#546358", "#38FF88"),
        ("summon_oryx_boss",      "hive_sword",  "#3B2B47", "#A8FF66"),
        ("summon_golgoroth",      "hive_sword",  "#6E6352", "#6BF59E"),
        ("summon_alak_hul",       "hive_sword",  "#2E353B", "#5CE8B8"),
        ("summon_hashladun",      "hive_sword",  "#A82B2B", "#4CFF7A"),
        ("summon_sepiks_prime",   "servitor",    "#5E3878", "#E066FF"),
        ("summon_taniks",         "servitor",    "#A84E24", "#FFAA47"),
        ("summon_fikrul",         "servitor",    "#4A346E", "#8A66FF"),
        ("summon_valus_ta_aurc",  "cabal_crest", "#384B6B", "#FF7838"),
        ("summon_bracus_zahn",    "cabal_crest", "#4B6642", "#FFB838"),
        ("summon_rhulk",          "pyramid",     "#2E263B", "#FFB833"),
        ("summon_nezarec",        "pyramid",     "#522959", "#DF66FF"),
    ]
    for sid, st_kind, p_hex, g_hex in summon_specs:
        d = make_item_doc()
        pr = hue_ramp(p_hex, steps=6, hue_shift=16, dark=0.55, light=0.52)
        gr = hue_ramp(g_hex, steps=5, hue_shift=14, dark=0.45, light=0.58)
        d.use(layer="00_silhouette")
        if st_kind == "vex_aegis":
            # Vault of Glass Hexagonal Aegis Shield Relic!
            d.polygon([(16, 4), (25, 9), (25, 20), (16, 27), (7, 20), (7, 9)], pr[1], fill=True)
            d.use(layer="01_body").polygon([(16, 4), (16, 27), (7, 20), (7, 9)], pr[4], fill=True)
            d.polygon([(16, 4), (25, 9), (25, 20), (16, 27)], pr[2], fill=True)
            d.use(layer="02_facets").polygon([(16, 8), (21, 12), (21, 18), (16, 23), (11, 18), (11, 12)], "#161B26", fill=True)
            d.use(layer="03_emissive").circle(16, 15, 3, gr[3], fill=True).line(16, 9, 16, 21, gr[2])
        elif st_kind == "hive_sword":
            # Hive Ascendant Rune Tablet & Cleaver Crest!
            d.polygon([(16, 4), (23, 8), (25, 23), (16, 27), (7, 23), (9, 8)], pr[1], fill=True)
            d.use(layer="01_body").polygon([(16, 4), (16, 27), (7, 23), (9, 8)], pr[3], fill=True)
            d.polygon([(16, 4), (23, 8), (25, 23), (16, 27)], pr[1], fill=True)
            d.use(layer="03_emissive")
            d.polygon([(16, 8), (19, 18), (16, 23), (13, 18)], gr[2], fill=True)
            d.px(12, 11, gr[3]).px(20, 11, gr[3]).px(16, 14, gr[4])
        elif st_kind == "servitor":
            # Fallen Prime Servitor Octagonal Eye Totem!
            d.circle(16, 16, 10, pr[1], fill=True)
            d.use(layer="01_body").circle(16, 16, 10, pr[3], fill=True).circle(16, 16, 6, "#141021", fill=True)
            d.use(layer="03_emissive").circle(16, 16, 4, gr[2], fill=True).circle(16, 16, 2, gr[4], fill=True)
            d.line(6, 16, 9, 16, gr[2]).line(23, 16, 26, 16, gr[2])
        elif st_kind == "cabal_crest":
            # Cabal Imperial War-Standard Banner Medallion!
            d.polygon([(7, 6), (25, 6), (25, 19), (16, 27), (7, 19)], pr[1], fill=True)
            d.use(layer="01_body").rect(7, 6, 25, 19, pr[3]).rect(7, 6, 25, 8, "#D9A438")
            d.use(layer="03_emissive").polygon([(16, 10), (21, 16), (16, 22), (11, 16)], gr[2], fill=True)
            d.rect(15, 15, 17, 17, gr[4])
        else:  # pyramid (Rhulk / Nezarec)
            # Witness Pyramid Monolith Crux with 6 Resonant Eyes!
            d.polygon([(16, 3), (26, 24), (16, 27), (6, 24)], pr[1], fill=True)
            d.use(layer="01_body").polygon([(16, 3), (16, 27), (6, 24)], pr[3], fill=True)
            d.polygon([(16, 3), (26, 24), (16, 27)], pr[1], fill=True)
            d.use(layer="03_emissive")
            d.line(16, 8, 16, 23, gr[3])
            for ey in (11, 15, 19):
                d.px(13, ey, gr[2]).px(19, ey, gr[2])
        d.use(layer="04_highlights").px(16, 14, "#FFFFFF")
        out[sid] = finish_item(d, "#12101C")

    # 28..33. 6 Weapon Projectile Bolt Items (crisp 32x32 glowing energy bolts instead of 2-color pentagons!)
    bolt_specs = [
        ("hive_soulfire_bolt_item", "#2EE86E"),
        ("scorch_rocket_item",      "#FF6E24"),
        ("shrapnel_pellet_item",    "#FFB02E"),
        ("vex_slap_bolt_item",      "#FF3B4E"),
        ("void_axiom_bolt_item",    "#B84CFF"),
        ("wire_rifle_bolt_item",    "#47E6FF"),
    ]
    for bid, bhex in bolt_specs:
        d = make_item_doc()
        br = hue_ramp(bhex, steps=6, hue_shift=18, dark=0.55, light=0.62)
        d.use(layer="00_silhouette").capsule(7, 24, 24, 7, 3.2, 2.0, br[1])
        d.use(layer="01_body").capsule(8, 23, 24, 7, 2.6, 1.6, br[3])
        d.use(layer="03_emissive").line(10, 21, 24, 7, br[4], pixel_perfect=True)
        d.rect(22, 7, 24, 9, "#FFFFFF")
        out[bid] = finish_item(d, "#120E1C")

    # 34..61. Upgrade all 28 Mob Spawn Eggs from 2-color 16x16 ovals to shaded 32x32 PixelForge eggs!
    for egg_p in sorted(ITEM_DIR.glob("*_spawn_egg.png")):
        enm = egg_p.stem
        old_im = Image.open(egg_p).convert("RGBA")
        # Extract base & spot colors from existing spawn egg so faction colors stay 100% consistent!
        uniq = []
        for px_c in old_im.getdata():
            if px_c[3] > 0 and px_c[:3] not in uniq:
                uniq.append(px_c[:3])
        c_base = uniq[0] if uniq else (110, 90, 130)
        c_spot = uniq[-1] if len(uniq) > 1 else (220, 180, 90)
        base_r = hue_ramp(c_base, steps=6, hue_shift=16, dark=0.52, light=0.48)
        spot_r = hue_ramp(c_spot, steps=5, hue_shift=14, dark=0.45, light=0.52)

        d = make_item_doc()
        # Classic tapered 3D egg silhouette inside 32x32
        d.use(layer="00_silhouette")
        d.ellipse(8, 10, 23, 27, base_r[1], fill=True)
        d.ellipse(10, 5, 21, 20, base_r[1], fill=True)
        d.use(layer="01_body")
        d.ellipse(8, 10, 23, 27, base_r[2], fill=True)
        d.ellipse(10, 5, 21, 20, base_r[3], fill=True)
        d.ellipse(10, 7, 18, 18, base_r[4], fill=True)
        d.use(layer="02_facets")
        # Faction markings / spots
        d.circle(13, 18, 2, spot_r[2], fill=True)
        d.circle(19, 13, 2, spot_r[3], fill=True)
        d.rect(16, 22, 18, 24, spot_r[1])
        d.rect(13, 9, 15, 10, spot_r[3])
        d.use(layer="04_highlights").rect(12, 8, 13, 10, base_r[5])
        out[enm] = finish_item(d, "#14121F")

    return out


# ==============================================================================
# MASTER EXECUTION & QA VERIFICATION
# ==============================================================================

def main() -> None:
    semi_violations = []
    orphan_warnings = []
    seamless_results = {}

    # Part A: All Block Textures
    binder_reps = build_energy_binder_materials()
    for k, rep in binder_reps.items():
        seamless_results[k] = rep.get("seamless", {})

    altar_reps = build_dungeon_altars()
    chest_reps = build_chest_and_workbench_atlases()
    build_strike_barrier_and_radiolaria()

    # Part B: All Remaining Item Sprites
    core_updates = {
        "fieldron_cell": build_fieldron_ingame_v4(),
        "polarization_core": build_forma_ingame_v4(),
        "void_trace": build_void_breach_ingame_v4(),
        "uncommon_engram": build_engram_ingame_v4("uncommon"),
        "rare_engram": build_engram_ingame_v4("rare"),
        "legendary_engram": build_engram_ingame_v4("legendary"),
        "exotic_engram": build_engram_ingame_v4("exotic"),
        "telemetry_core": build_telemetry_ingame_v4(),
    }
    all_item_docs = {}
    all_item_docs.update(core_updates)
    all_item_docs.update(build_faction_salvage_v4())
    all_item_docs.update(build_bucket_and_protoshields_v4())
    all_item_docs.update(build_legacy_materials_and_summons_v4())

    for name, doc in all_item_docs.items():
        rep = save_item(doc, name)
        if rep["antialiasing"]["semi_transparent_pixels"] > 0:
            semi_violations.append((name, rep["antialiasing"]["semi_transparent_pixels"]))
        if rep["orphan_pixels"]["orphan_pixels"] > 0:
            orphan_warnings.append((name, rep["orphan_pixels"]["orphan_pixels"]))

    total_blocks = len(binder_reps) + len(altar_reps) + len(chest_reps) + 3  # + strike_barrier + 2 radiolaria
    print(f"[PixelForge V4] Rebuilt {total_blocks} block textures (+ 4 altar models) and {len(all_item_docs)} 2D item sprites!")
    print(f"  Item Semi-Alpha Violations: {len(semi_violations)} {semi_violations}")
    print(f"  Item Orphan Warnings:       {len(orphan_warnings)} {orphan_warnings}")
    print(f"  Seamless Binder Tiles:      { {k: v.get('seamless') for k, v in seamless_results.items()} }")


if __name__ == "__main__":
    main()
