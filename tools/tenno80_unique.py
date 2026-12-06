#!/usr/bin/env python3
"""Section 5 & Section 6: 8 Unique Warframe Firearms + 9 Unique Melee Blade Meshes for Ageless Arsenal 8.0.

Fixes:
  1. Replaces the 10-13 cube generic Tenno boxes with 38-68 element authentic Warframe silhouettes
     (full-scale 26-27u MK1-Paris & Nataruk bows, crossed-pair MK1-Kunai with neoforge:separate_transforms,
     wide horizontal Epitaph Prime wrist slab launcher, vented drum MK1-Strun, twin-prong Corpus Dera,
     radial Tesla-coil Amprex, and gilded Sentient-Orokin Phantasma Prime).
  2. Calibrates GUI/fixed/hand display scales to match the existing 27 Warframe firearms (0.55-0.56 for bows,
     0.72-0.76 for kunai/wrist-launcher, 0.54-0.58 for rifles/shotguns).
  3. Replaces the 4-box Xoris, 9-box MK1-Bo, and 4x identical sword strips with 9 bespoke 46-78 element
     3D melee meshes exported through build_tenno_blades.model() so third-person, first-person, and GUI
     rotations/scales match Hate, Amanata, Harmony, Heat Sword, and Sun & Moon 1:1.
"""
from __future__ import annotations

from copy import deepcopy
import json
import math
from pathlib import Path

LEGAL_ANGLES = {-45, -45.0, -22.5, 0, 0.0, 22.5, 45, 45.0}


# ==============================================================================
# SECTION 5: 8 UNIQUE WARFRAME FIREARMS (TENNO RECEIVER ART)
# ==============================================================================
NEW_TENNO_PALETTES = {
    # shell, metal, dark, shade, accent, edge, lamp, inset
    "mk1_paris":       "8c8578 5e5b54 242321 3d3b37 b59b68 d9d2c5 75e6ff 4f4b44",
    "mk1_kunai":       "787c85 52565e 212329 363942 9ea6b5 d4dbe6 85f2e0 424652",
    "mk1_strun":       "8a7e70 5e5852 262422 3d3935 b08c5a cfc7ba ffa64d 4f4840",
    "dera":            "8f9ba8 5c6875 212830 37424f 52b8e6 d4e3f0 66f0ff 42505e",
    "amprex":          "6e7d8c 4d5966 1f262e 333f4d 7d5cff cce0f5 70f5ff 3b4754",
    "nataruk":         "b89b78 6e4a44 261b1d 452d30 d9a84e f5dfb8 ff6647 593838",
    "phantasma_prime": "d9d2c5 7a6e85 26212e 423952 d4af4c f7e39c 80f5e8 584d66",
    "epitaph_prime":   "e3ddd2 637082 222730 394252 d9b04c f7e29c 66e3ff 4a5566",
}


def _export_tenno_custom(tr, m, repo_root: Path, gui_scale: float, paired: bool = False):
    """Export Tenno firearm with calibrated per-archetype GUI scale & optional crossed-pair icon."""
    res = repo_root / "src/main/resources/assets/destiny2mc"
    tr.textured(m.key, res / "textures/item" / f"tenno_{m.key}.png")
    textures = {"finish": f"destiny2mc:item/tenno_{m.key}", "particle": f"destiny2mc:item/tenno_{m.key}"}
    elements = sum(m.parts.values(), [])

    for e in elements:
        for side in ("from", "to"):
            for coord in e[side]:
                assert -16.0 <= coord <= 32.0, f"{m.key} {e['name']} out of [-16,32]: {e}"
        if "rotation" in e:
            assert e["rotation"]["angle"] in LEGAL_ANGLES, f"{m.key} illegal angle {e['rotation']}"

    def write(path: Path, obj: dict):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(obj, separators=(",", ":")) + "\n", encoding="utf-8")

    for p, el in m.parts.items():
        write(res / "models/armory" / m.key / f"{p}.json", {"textures": textures, "ambientocclusion": False, "elements": el})

    def xf(rot, translate, s):
        return {"rotation": rot, "translation": translate, "scale": [round(s, 4)] * 3}

    display = {
        "gui": xf([9, 72, -14], [0, 0.35, 0], gui_scale),
        "fixed": xf([0, 90, 0], [0, 0, 0], gui_scale),
        "ground": xf([0, 0, 0], [0, 3, 0], 0.48),
    }
    for side in ("right", "left"):
        display[f"thirdperson_{side}hand"] = xf([74, 0, 0], [0, 1.0, 2.1], 0.65)
        display[f"firstperson_{side}hand"] = xf([0, 0, 0], [0, -1, 0], 0.70)

    model = {
        "credit": "Ageless Arsenals 8.0 | Unique Tenno Weapon Geometry",
        "ambientocclusion": False,
        "textures": textures,
        "display": display,
        "elements": elements,
    }

    if paired:
        target = res / "models/armory" / m.key
        write(target / "single.json", model)
        paired_elems = []
        for i, offset in enumerate(([-2.2, 1.15, -1.5], [2.2, -1.15, 1.5])):
            for original in elements:
                e = deepcopy(original)
                e["name"] = ("near " if i else "far ") + e["name"]
                for tag in ("from", "to"):
                    e[tag] = [round(x + d, 4) for x, d in zip(e[tag], offset)]
                if "rotation" in e:
                    e["rotation"]["origin"] = [round(x + d, 4) for x, d in zip(e["rotation"]["origin"], offset)]
                paired_elems.append(e)
        write(target / "paired_icon.json", {**model, "elements": paired_elems})
        ref = f"destiny2mc:armory/{m.key}/"
        model = {
            "loader": "neoforge:separate_transforms",
            "textures": textures,
            "display": display,
            "base": {"parent": ref + "single"},
            "perspectives": {k: {"parent": ref + "paired_icon"} for k in ("gui", "ground", "fixed")},
        }

    write(res / "models/item" / f"{m.key}.json", model)


def build_tenno_firearms_80(tr, repo_root: Path):
    tr.PALETTES.update(NEW_TENNO_PALETTES)

    # 1. MK1-PARIS: Full-height (y=-4.6..21.2 -> 25.8u tall!) curved Tenno recurve bow
    m = tr.Model("mk1_paris")
    m.axis = 12.8
    # Offset riser x_off = -1.35 keeps center sight channel clear
    m.box("tenno_riser_core", -2.2, 2.4, 5.2, 12.4, 1.45, "shell", off=-1.35, sides="etched")
    m.box("grip_leather_wrap", -2.6, -0.4, 6.2, 10.2, 1.55, "dark", off=-1.35)
    m.box("arrow_shelf_bridge", -0.8, 2.6, 8.2, 8.8, 1.65, "metal", off=-0.75)
    # Graceful Tenno recurve upper & lower metallic limbs
    m.stroke("upper_limb_inner", [(1.2, 11.8), (0.2, 15.8), (-2.6, 19.2), (-5.2, 21.0)], 1.25, 1.15, "shell", off=-1.35)
    m.stroke("upper_limb_trim", [(1.6, 12.2), (0.6, 16.0), (-2.2, 19.5)], 0.55, 0.52, "accent", off=-1.35)
    m.stroke("lower_limb_inner", [(1.2, 5.8), (0.2, 1.8), (-2.6, -1.6), (-5.2, -3.4)], 1.25, 1.15, "shell", off=-1.35)
    m.stroke("lower_limb_trim", [(1.6, 5.4), (0.6, 1.6), (-2.2, -1.9)], 0.55, 0.52, "accent", off=-1.35)
    for y_tip in (20.6, -3.2):
        m.box("limb_cam_nock", -5.8, -4.4, y_tip - 0.65, y_tip + 0.65, 1.52, "metal", off=-1.35)
    # Glowing cyan energy string ('action') + full-length Tenno arrow ('load')
    m.box("energy_bowstring", -5.25, -4.95, -2.8, 20.4, 0.24, "lamp", off=-1.35, part="action")
    m.box("arrow_shaft", -6.5, 13.8, 8.85, 9.15, 0.30, "edge", off=-1.25, part="load")
    m.box("arrow_broadhead", 13.6, 15.8, 8.55, 9.45, 0.85, "lamp", off=-1.25, part="load")
    m.box("arrow_fletching", -7.2, -5.2, 8.45, 9.55, 0.72, "accent", off=-1.25, part="load")
    m.sights(-1.5, 3.2, 10.6)
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.56)

    # 2. NATARUK: Full-height (27.2u tall!) Exotic Sentient Bow with split bone wings & blazing Solar core
    m = tr.Model("nataruk")
    m.axis = 12.8
    m.box("sentient_hollow_riser", -2.8, 3.0, 4.6, 13.0, 1.65, "shell", off=-1.40, sides="ribs")
    m.box("suspended_solar_heart", -0.6, 1.4, 7.6, 10.2, 1.15, "lamp", off=-1.40)
    m.box("crimson_grip_chitin", -3.2, -0.6, 5.6, 9.8, 1.55, "shade", off=-1.40)
    # Asymmetric sweeping Sentient ivory bone wing-limbs + secondary split winglets
    m.stroke("sentient_upper_wing", [(1.6, 12.2), (0.8, 16.5), (-2.4, 20.4), (-6.2, 22.2)], 1.48, 1.35, "shell", off=-1.40)
    m.stroke("upper_secondary_pinion", [(2.4, 13.0), (3.4, 16.8), (1.8, 19.6)], 0.72, 0.78, "accent", off=-1.40)
    m.stroke("sentient_lower_wing", [(1.6, 5.4), (0.8, 1.1), (-2.4, -2.8), (-6.2, -4.6)], 1.48, 1.35, "shell", off=-1.40)
    m.stroke("lower_secondary_pinion", [(2.4, 4.6), (3.4, 0.8), (1.8, -2.0)], 0.72, 0.78, "accent", off=-1.40)
    for y_tip in (21.8, -4.2):
        m.box("orokin_gold_horn_tip", -6.8, -5.0, y_tip - 0.75, y_tip + 0.75, 1.62, "accent", off=-1.40)
    # Twin Sentient plasma strings ('action') + blazing Solar plasma arrow ('load')
    m.box("primary_plasma_string", -6.0, -5.65, -3.8, 21.4, 0.26, "lamp", off=-1.40, part="action")
    m.box("harmonic_string", -5.2, -4.95, -2.6, 20.2, 0.18, "edge", off=-1.40, part="action")
    m.box("plasma_lance_shaft", -7.2, 15.2, 8.82, 9.24, 0.42, "lamp", off=-1.25, part="load")
    m.box("sentient_broadhead_wing", 13.8, 16.8, 8.25, 9.82, 1.25, "accent", off=-1.25, part="load")
    m.sights(-1.8, 3.6, 10.6, style="accent")
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.55)

    # 3. MK1-KUNAI: Sleek diamond-beveled throwing kunai + ring pommel + crossed-pair inventory icon!
    m = tr.Model("mk1_kunai")
    m.axis = 12.15
    # Ring pommel at rear + braided cord grip + diamond-section leaf blade ('action' slides on throw!)
    m.box("pommel_ring_top", -8.2, -6.2, 8.55, 9.05, 0.85, "metal")
    m.box("pommel_ring_bot", -8.2, -6.2, 7.35, 7.85, 0.85, "metal")
    m.box("pommel_ring_rear", -8.6, -7.8, 7.55, 8.85, 0.85, "metal")
    m.box("cord_wrapped_tang", -6.4, -1.8, 7.75, 8.65, 0.98, "dark", sides="ribs")
    m.box("kunai_bolster", -2.0, -0.8, 7.45, 8.95, 1.45, "accent")
    # Stepped diamond leaf blade in 'action' + side bevels + glowing cyan fuller
    m.stroke("kunai_upper_bevel", [(-0.8, 8.85), (2.4, 9.65), (6.8, 8.85), (10.4, 8.25)], 0.82, 0.65, "edge", part="action")
    m.stroke("kunai_lower_bevel", [(-0.8, 7.55), (2.4, 6.75), (6.8, 7.55), (10.4, 8.15)], 0.82, 0.65, "shell", part="action")
    m.box("diamond_midrib", -0.8, 9.8, 7.92, 8.48, 1.18, "metal", part="action")
    m.box("energy_fuller_line", 0.2, 7.2, 8.05, 8.35, 1.28, "lamp", part="action")
    # Curved Tenno thigh-holster scabbard pod ('load')
    m.box("holster_sheath_pod", -5.2, 2.8, 5.45, 6.85, 1.65, "shade", part="load", sides="etched")
    m.box("holster_trim_clasp", -2.4, 0.6, 5.35, 6.95, 1.82, "accent", part="load")
    m.sights(-4.2, 3.8, 9.2)
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.72, paired=True)

    # 4. EPITAPH PRIME: Sevagoth Prime's gilded Orokin wrist-mounted horizontal slab-crossbow launcher!
    m = tr.Model("epitaph_prime")
    m.axis = 12.15
    # Sculpted ivory-and-gold Prime forearm gauntlet cuff
    m.box("prime_gauntlet_cuff", -8.8, 4.8, 7.05, 10.15, 2.85, "shell", sides="etched")
    m.box("under_wrist_brace", -8.2, 2.4, 5.85, 7.25, 2.35, "dark")
    m.box("gilded_dorsal_arch", -7.4, 5.6, 10.05, 10.75, 2.15, "accent")
    # Wide HORIZONTAL Orokin Prime accelerator wings (off = +-2.35 -> 6.8u wide!)
    for s in (-1, 1):
        m.box("prime_bow_wing_root", -0.5, 4.2, 8.15, 9.55, 1.65, "shell", off=s * 1.95)
        m.box("gilded_swept_wing", -2.2, 3.4, 8.35, 9.35, 1.85, "accent", off=s * 3.15)
        m.box("cyan_void_chamber", 0.4, 4.8, 8.55, 9.15, 0.65, "lamp", off=s * 2.65)
    # Reciprocating slab rail carriage ('action') + Prime energy drum ('load')
    m.box("slab_rail_carriage", -2.8, 9.6, 8.65, 9.95, 1.75, "metal", part="action")
    m.box("primed_reaper_slab", 2.4, 10.8, 8.95, 9.65, 2.45, "lamp", part="action")
    m.box("orokin_drum_cassette", -4.6, 0.8, 4.85, 6.85, 2.05, "accent", part="load", sides="crest")
    m.muzzle(10.6, 9.25, 1.55, "accent")
    m.sights(-5.2, 6.8, 10.4, style="accent")
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.74)

    # 5. MK1-STRUN: Iconic Tenno bulbous vented cylindrical barrel-shroud shotgun
    m = tr.Model("mk1_strun")
    m.axis = 12.8
    # Flowing curved Tenno buttstock & receiver
    m.stroke("tenno_curved_stock", [(-14.5, 7.8), (-11.2, 8.8), (-7.5, 9.4)], 2.15, 2.15, "shell")
    m.stroke("stock_lower_arch", [(-14.2, 6.2), (-10.4, 6.8), (-6.8, 7.8)], 1.65, 1.15, "shade")
    m.box("butt_heel", -15.2, -14.0, 5.8, 9.4, 2.25, "dark")
    m.box("strun_receiver", -7.8, 3.6, 7.6, 10.9, 2.65, "shell", sides="etched")
    m.stroke("pistol_grip", [(-6.8, 4.2), (-5.8, 6.8), (-5.4, 7.8)], 1.55, 1.65, "dark")
    # Bulbous vented cylindrical Strun barrel shroud + cooling louvers
    m.box("bulbous_shroud_core", 3.4, 14.2, 7.75, 10.75, 3.15, "metal", sides="vents")
    m.box("shroud_crown_ridge", 3.8, 13.8, 10.65, 11.25, 2.15, "shell")
    for u in (4.8, 7.2, 9.6, 12.0):
        m.box("barrel_cooling_collar", u, u + 0.65, 7.55, 10.95, 3.38, "accent")
    m.muzzle(15.2, 9.25, 2.15, "dark")
    # Reciprocating bolt ('action') + rotating underbarrel shell cylinder ('load')
    m.box("bolt_carrier", -3.2, 2.2, 9.35, 10.55, 2.82, "edge", part="action")
    m.box("rotary_shell_drum", -1.4, 4.2, 5.15, 7.75, 2.75, "accent", part="load", sides="ribs")
    m.sights(-4.8, 12.6, 10.8)
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.56)

    # 6. DERA: Corpus Twin-Prong Parallel Plasma Rifle with open glowing cyan plasma channel
    m = tr.Model("dera")
    m.axis = 12.8
    # Angular brushed-steel Corpus receiver + boxy geometric buttstock
    m.box("corpus_receiver", -8.2, 4.5, 7.65, 10.85, 2.55, "shell", sides="plate")
    m.box("corpus_stock_upper", -14.8, -7.8, 8.85, 10.65, 2.35, "shell", sides="vents")
    m.box("corpus_stock_lower", -14.8, -8.8, 6.85, 8.05, 1.95, "metal")
    m.box("corpus_butt_strut", -15.2, -13.8, 6.65, 10.75, 2.45, "dark")
    m.stroke("angled_corpus_grip", [(-6.8, 4.0), (-5.6, 6.6), (-5.2, 7.8)], 1.52, 1.65, "dark")
    # Signature long upper & lower parallel Corpus emitter prongs with open glowing cyan plasma core!
    m.box("upper_emitter_prong", 4.2, 16.8, 9.85, 10.85, 2.05, "shell", sides="stripe")
    m.box("lower_emitter_prong", 4.2, 16.4, 7.45, 8.45, 2.05, "metal", sides="rivets")
    m.box("plasma_accelerator_beam", 4.4, 15.6, 8.75, 9.55, 0.95, "lamp", part="action")
    for u in (6.2, 9.6, 13.0):
        m.plaques("magnetic_field_clamp", u, u + 0.65, 7.85, 10.45, 1.12, "accent")
    # Boxy Corpus Fieldron battery block ('load')
    m.box("fieldron_mag_pack", -1.2, 3.6, 4.65, 7.75, 1.95, "accent", part="load", sides="vents")
    m.sights(-5.6, 14.2, 10.7)
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.54)

    # 7. AMPREX: Corpus Chain-Arc Tesla Rifle with 3 radial copper/violet high-voltage cages & underslung bottle
    m = tr.Model("amprex")
    m.axis = 12.8
    m.box("corpus_arc_receiver", -8.4, 4.2, 7.55, 10.85, 2.65, "shell", sides="rivets")
    m.box("industrial_stock", -14.2, -8.0, 7.45, 10.45, 2.25, "shade", sides="vents")
    m.box("stock_rubber_pad", -14.9, -13.9, 6.85, 10.55, 2.38, "dark")
    m.stroke("insulated_grip", [(-6.8, 4.0), (-5.6, 6.8), (-5.2, 7.8)], 1.55, 1.65, "dark")
    # Central glowing Tesla core barrel + 3 radial high-voltage copper/violet arc cages!
    m.box("tesla_core_rod", 3.8, 14.8, 8.65, 9.85, 1.25, "lamp", part="action")
    for u in (5.2, 8.6, 12.0):
        m.box("radial_tesla_ring", u, u + 1.15, 7.45, 11.05, 3.25, "accent")
        m.box("ring_insulator", u + 0.25, u + 0.90, 7.25, 11.25, 1.85, "edge")
    for s in (-1, 1):
        m.box("lateral_hv_busbar", 3.8, 14.2, 8.95, 9.55, 0.42, "lamp", off=s * 1.75)
        m.box("muzzle_arc_electrode", 13.8, 15.8, 8.85, 9.65, 0.45, "edge", off=s * 1.15)
    # Underslung pressurized capacitor bottle ('load')
    m.box("capacitor_bottle_neck", 0.2, 2.4, 6.45, 7.65, 1.65, "metal", part="load")
    m.box("capacitor_bottle_tank", -1.4, 5.2, 4.15, 6.55, 2.35, "shell", rotation=-22.5, part="load", sides="stripe")
    m.sights(-5.8, 12.4, 10.8)
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.56)

    # 8. PHANTASMA PRIME: Revenant Prime's Exotic Sentient-Orokin multi-beam plasma shotgun!
    m = tr.Model("phantasma_prime")
    m.axis = 12.8
    # Flowing ivory Sentient carapace body + gilded Prime arches + multi-barrel eidolon maw
    m.box("sentient_prime_carapace", -8.6, 8.8, 7.65, 10.65, 2.95, "shell", sides="etched")
    m.stroke("swept_ivory_stock", [(-15.0, 7.4), (-11.6, 8.8), (-8.2, 9.6)], 2.35, 2.05, "shell")
    m.box("gilded_stock_spur", -15.6, -13.2, 6.45, 9.85, 1.85, "accent")
    m.stroke("organic_grip_tendon", [(-6.8, 4.1), (-5.5, 6.8), (-5.0, 7.8)], 1.55, 1.62, "shade")
    # 5 arched ivory/gold Sentient rib-cages along the barrel + dorsal Prime gold crests
    for u in (-2.4, 0.8, 4.0, 7.2, 10.4):
        m.box("ivory_carapace_rib", u, u + 1.15, 7.25, 11.05, 3.45, "shell")
        m.box("orokin_gold_arch", u + 0.2, u + 0.85, 10.85, 11.55, 2.25, "accent")
    # 5-port Eidolon plasma cluster maw + reciprocating inner plasma core ('action')
    m.box("eidolon_chamber_core", -1.2, 14.6, 8.55, 9.95, 1.85, "lamp", part="action")
    for dy, off_x in ((9.95, 0.0), (8.45, 0.0), (9.20, -1.15), (9.20, 1.15)):
        m.box("multi_beam_emitter_nozzle", 11.2, 15.8, dy - 0.45, dy + 0.45, 0.92, "metal", off=off_x)
    m.muzzle(15.9, 9.20, 2.35, "lamp")
    # Pulsing ventral plasma sac ('load')
    m.box("ventral_plasma_sac", -0.8, 6.8, 4.85, 7.55, 2.45, "lamp", part="load")
    m.box("gilded_sac_cradle", -1.2, 7.2, 4.55, 5.65, 2.65, "accent", part="load")
    m.sights(-5.6, 12.8, 10.9, style="accent")
    _export_tenno_custom(tr, m, repo_root, gui_scale=0.54)


# ==============================================================================
# SECTION 6: 9 UNIQUE WARFRAME & DESTINY 3D MELEE BLADE MESHES
#    Uses build_tenno_blades.py's exact 3D coordinate system (x=8, y=5.5, z=8)
#    and build_tenno_blades.model(id, geom) display transforms!
# ==============================================================================
MELEE_PALETTES = {
    # 0:shadow, 1:chassis, 2:plate, 3:edge, 4:trim, 5:energy, 6:leather, 7:light_metal
    "skana":             ["222730", "454d59", "c4cdd9", "f2f7ff", "7a8c9e", "66e3ff", "333840", "9aa6b5"],
    "mk1_bo":            ["26221e", "594a3b", "9e876b", "dfd2be", "c49a45", "75e6ff", "3d342b", "b5a48b"],
    "stropha":           ["1b222c", "38495c", "9eb4cc", "e8f4ff", "d4a84c", "5ce6ff", "283340", "7d94ab"],
    "plague_kripath":    ["1f181b", "45262c", "8c3842", "ff6b6b", "b83232", "7aff8c", "2e2024", "a8565e"],
    "xoris":             ["1c2230", "38455c", "b0c0d6", "f2f7ff", "d9aa4c", "a366ff", "293242", "8a9cb5"],
    "etheric_arc_spear": ["1c2633", "394f66", "8ca8c4", "e0f5ff", "c49245", "5ce6ff", "293542", "7592ad"],
    "dreadfang":         ["121620", "242c3d", "4d5e75", "e0fcff", "5c708a", "b88cff", "1b202e", "788ea6"],
    "the_lament":        ["211b19", "47362e", "d0d5de", "ffffff", "e66c1f", "ffaa3b", "302622", "8a929e"],
    "young_wolfs_howl":  ["21191a", "4a2a2c", "a69480", "ff5947", "d4a24c", "ff3838", "2e2324", "c2b098"],
}


def build_melee_blades_80(blades, assets_dir: Path):
    blades.palettes.update(MELEE_PALETTES)

    def make_skana():
        out = []
        # Curved organic Tenno hilt + integrated knuckle finger-loop + S-curve katana blade with cyan energy fuller
        blades.shaft(out, 0.2, 7.8, 6, 0.92)
        blades.binding(out, [0.8, 2.0, 3.2, 4.4, 5.6, 6.8], 0, 1.08)
        blades.box(out, "biomorphic_pommel", 8.2, -0.3, 1.35, 1.15, 1.12, 1, rot=-22.5)
        blades.box(out, "tenno_finger_loop", 6.85, 5.2, 0.45, 4.4, 0.72, 2, rot=-22.5)
        blades.box(out, "organic_collar_guard", 7.95, 8.0, 2.45, 1.15, 1.32, 1, rot=22.5)
        rows = [(8.2, 7.35, 8.75), (11.5, 7.05, 8.95), (15.5, 6.95, 9.15), (19.5, 7.25, 9.35), (23.0, 7.85, 9.25), (25.4, 8.85, 9.05)]
        blades.strip(out, "skana_curve", rows, 2, 3, 0.56)
        for y in (10.2, 12.8, 15.4, 18.0, 20.6):
            blades.inset(out, 8.05, y, 0.26, 1.85, 5, 8.35)
        return out

    def make_mk1_bo():
        out = []
        # Full 31-unit Tenno martial staff with central leather wrap, brass rings & glowing strike ferrules
        blades.shaft(out, -7.2, 20.2, 2, 0.82)
        blades.box(out, "central_leather_grip", 8.0, 6.5, 0.98, 9.6, 0.98, 6)
        blades.binding(out, [-6.8, -3.2, 1.4, 3.2, 5.0, 6.8, 8.6, 11.6, 15.8, 19.8], 4, 1.12)
        for y_end, sgn in ((21.4, 1), (-8.4, -1)):
            blades.box(out, "fluted_strike_sleeve", 8.0, y_end, 1.28, 2.85, 1.28, 1)
            blades.box(out, "bronze_collar_crown", 8.0, y_end + sgn * 1.45, 1.42, 0.55, 1.42, 4)
            blades.box(out, "energy_impact_cap", 8.0, y_end + sgn * 1.85, 1.12, 0.45, 1.12, 5)
            blades.inset(out, 8.0, y_end, 0.36, 1.85, 5, 8.68)
        return out

    def make_stropha():
        out = []
        # Corpus Gunblade: compact wide fan-edged energy cleaver split around a central shockwave barrel!
        blades.box(out, "angled_gunblade_grip", 8.55, 3.8, 1.05, 5.4, 1.15, 6, rot=22.5)
        blades.binding(out, [2.2, 3.6, 5.0], 0, 1.22)
        blades.box(out, "corpus_breech_receiver", 8.0, 8.2, 2.95, 3.4, 1.58, 1)
        blades.box(out, "gold_capacitor_collar", 8.0, 9.8, 3.25, 0.72, 1.68, 4)
        # Central shockwave barrel running up the middle + muzzle crown
        blades.box(out, "shockwave_barrel", 8.0, 14.2, 1.15, 8.8, 1.32, 0)
        blades.box(out, "muzzle_emitter", 8.0, 18.8, 1.45, 0.85, 1.45, 5)
        # Wide forward/left Corpus plasma-edged fan blade + right stabilizer wing
        blades.strip(out, "left_fan_blade", [(8.6, 5.4, 7.3), (12.0, 4.6, 7.3), (16.0, 4.9, 7.4), (19.6, 6.0, 7.6), (21.2, 7.2, 7.8)], 2, 5, 0.62, True)
        blades.strip(out, "right_wing_blade", [(9.2, 8.7, 10.3), (13.0, 8.7, 10.6), (17.2, 8.6, 10.1), (19.8, 8.4, 9.2)], 2, 5, 0.58, False)
        for y in (11.2, 13.8, 16.4):
            blades.inset(out, 8.0, y, 0.42, 1.45, 5, 8.72)
        return out

    def make_plague_kripath():
        out = []
        # SIVA-Infested Zaw Rapier-Polearm: tendon-lashed bone/carbon shaft + asymmetric serrated horn spearhead
        blades.shaft(out, -6.8, 16.5, 0, 0.80)
        blades.binding(out, [-6.2, -3.0, 0.5, 3.5, 6.5, 10.5, 14.5], 4, 1.08)
        blades.box(out, "spiked_butt_counterweight", 8.0, -7.6, 1.35, 1.95, 1.35, 4, rot=45)
        blades.box(out, "infested_siva_throat_bulb", 8.0, 16.8, 2.25, 2.45, 1.45, 1, rot=22.5)
        blades.inset(out, 8.0, 16.8, 0.85, 0.85, 3, 8.78, rot=45)
        # Serrated Plague horn spearhead + toxic emerald / crimson barbs
        rows = [(17.4, 6.8, 9.1), (20.2, 6.5, 9.3), (23.5, 6.9, 9.0), (26.5, 7.4, 8.6), (28.8, 7.85, 8.15)]
        blades.strip(out, "kripath_horn", rows, 2, 3, 0.68)
        for idx, y_barb in enumerate((18.8, 21.2, 23.6, 25.8)):
            side = -1 if idx % 2 == 0 else 1
            blades.box(out, "plague_barb", 8.0 + side * 1.25, y_barb, 0.55, 1.45, 0.58, 5 if idx % 2 else 3, rot=side * 45)
        return out

    def make_xoris():
        out = []
        # Corpus Granum Void Glaive: 8-segment open outer ring + 3 swept plasma throwing blades + hollow Void core!
        cx, cy, radius = 8.0, 10.5, 5.2
        for i in range(8):
            ang_rad = i * math.pi / 4.0
            rx = cx + math.sin(ang_rad) * radius
            ry = cy + math.cos(ang_rad) * radius
            rot_deg = 0 if i % 4 == 0 else (45 if i % 2 == 1 else 0)
            w_seg, h_seg = (4.35, 0.95) if i % 4 == 0 else ((0.95, 4.35) if i % 4 == 2 else (4.35, 0.95))
            if i in (1, 5):
                rot_deg = -45
            elif i in (3, 7):
                rot_deg = 45
            blades.box(out, f"corpus_ring_seg_{i}", rx, ry, w_seg, h_seg, 0.78, 2, rot=rot_deg if rot_deg else None)
            blades.box(out, f"plasma_outer_bevel_{i}", cx + math.sin(ang_rad) * (radius + 0.55),
                       cy + math.cos(ang_rad) * (radius + 0.55),
                       w_seg * 0.88 if h_seg < 2 else 0.48,
                       0.48 if h_seg < 2 else h_seg * 0.88, 0.52, 5, rot=rot_deg if rot_deg else None)
        # 3 swept Corpus glaive wing-blades + central grip crossbar + glowing violet Granum Void lens
        for bx, by, bw, bh, brot in ((8.0, 17.6, 1.85, 3.6, 0), (3.2, 6.8, 3.4, 1.65, 45), (12.8, 6.8, 3.4, 1.65, -45)):
            blades.box(out, "glaive_wing_blade", bx, by, bw, bh, 0.68, 3, rot=brot if brot else None)
            blades.box(out, "gold_wing_trim", bx, by, bw * 0.6, bh * 0.6, 0.85, 4, rot=brot if brot else None)
        blades.box(out, "central_catch_grip", 8.0, 6.2, 1.12, 3.8, 1.05, 6)
        blades.box(out, "granum_void_hub", 8.0, 10.5, 2.85, 2.85, 0.95, 1, rot=45)
        blades.inset(out, 8.0, 10.5, 1.75, 1.75, 5, 8.55, rot=45)
        return out

    def make_etheric_arc_spear():
        out = []
        # Fallen Legendary Arc Polearm: copper-wound shaft + twin-pronged Eliksni Arc tuning-fork spearhead
        blades.shaft(out, -6.8, 17.5, 1, 0.82)
        blades.binding(out, [-6.2, -2.8, 0.8, 3.2, 5.6, 8.0, 12.2, 15.8], 4, 1.12)
        blades.box(out, "eliksni_butt_spike", 8.0, -7.8, 1.32, 2.15, 1.32, 2, rot=45)
        blades.box(out, "ether_inductor_collar", 8.0, 17.6, 2.35, 2.25, 1.48, 1)
        blades.inset(out, 8.0, 17.6, 1.15, 1.15, 5, 8.80, rot=45)
        # Central Arc plasma lance + twin flanking Eliksni shock prongs
        blades.strip(out, "central_arc_lance", [(18.4, 7.45, 8.55), (22.5, 7.35, 8.65), (26.8, 7.65, 8.35), (29.2, 7.88, 8.12)], 3, 5, 0.68)
        for s in (-1, 1):
            blades.box(out, "flank_shock_tine", 8.0 + s * 1.45, 21.4, 0.58, 6.8, 0.62, 2)
            blades.box(out, "arc_tine_tip", 8.0 + s * 1.25, 25.2, 0.45, 2.25, 0.52, 5, rot=-s * 22.5)
        return out

    def make_dreadfang():
        out = []
        # Taken Legendary Void Sword: jagged horned Oryx guard & rift-notched obsidian/blight blade
        blades.shaft(out, -0.2, 7.8, 0, 0.96)
        blades.binding(out, [0.5, 2.0, 3.5, 5.0, 6.5], 4, 1.15)
        blades.box(out, "blight_pommel", 8.0, -0.8, 1.55, 1.45, 1.35, 3, rot=45)
        for s in (-1, 1):
            blades.box(out, "oryx_horn_guard", 8.0 + s * 1.65, 8.35, 2.35, 1.05, 1.38, 1, rot=s * 22.5)
            blades.box(out, "taken_guard_fang", 8.0 + s * 2.65, 9.15, 0.65, 1.85, 0.85, 3, rot=s * 45)
        rows = [(8.4, 6.75, 9.25), (12.2, 6.55, 9.45), (15.0, 7.15, 8.95), (18.4, 6.65, 9.35), (22.2, 7.15, 8.85), (25.6, 7.85, 8.15)]
        blades.strip(out, "taken_cleaver", rows, 0, 3, 0.72)
        for y in (10.2, 13.4, 16.6, 19.8, 22.8):
            blades.inset(out, 8.0, y, 0.42, 1.95, 5, 8.44)
        return out

    def make_the_lament():
        out = []
        # Clovis Bray Exotic Solar Chainsaw Broadsword: massive orange/white industrial shroud + 12 tungsten ripper teeth!
        blades.shaft(out, -0.4, 7.6, 6, 1.08)
        blades.binding(out, [0.4, 2.0, 3.6, 5.2, 6.8], 0, 1.25)
        blades.box(out, "hydraulic_pommel", 8.0, -0.9, 1.75, 1.35, 1.55, 1)
        # Heavy motor housing & exposed rev drive sprocket at the guard
        blades.box(out, "rev_motor_guard", 8.15, 8.4, 3.85, 2.25, 1.78, 4)
        blades.box(out, "drive_sprocket_wheel", 6.55, 8.6, 1.85, 1.85, 1.35, 2, rot=45)
        blades.box(out, "exhaust_manifold", 9.65, 9.2, 1.15, 2.65, 1.45, 0)
        # Broad squared-tip Clovis Bray industrial cleaver body
        rows = [(9.4, 6.65, 9.85), (14.5, 6.55, 9.95), (20.0, 6.55, 9.95), (24.2, 6.75, 9.75), (25.6, 7.25, 9.55)]
        blades.strip(out, "bray_cleaver_chassis", rows, 2, 3, 0.84, False)
        # Orange Clovis Bray livery plate + glowing Solar thermal vent channel
        for y in (11.5, 15.0, 18.5, 22.0):
            blades.inset(out, 8.55, y, 1.15, 2.65, 4, 8.48)
            blades.inset(out, 7.85, y, 0.35, 2.15, 5, 8.54)
        # 11 articulated tungsten/solar chainsaw ripper teeth along the left cutting track!
        for y_tooth in (10.2, 11.6, 13.0, 14.4, 15.8, 17.2, 18.6, 20.0, 21.4, 22.8, 24.2):
            blades.box(out, "chainsaw_ripper_tooth", 6.22, y_tooth, 0.82, 0.92, 0.98, 5, rot=22.5)
        return out

    def make_young_wolfs_howl():
        out = []
        # Exotic Solar-SIVA Heavy Greatsword: twin wolf-head crossguard, broad fuller engraved with molten SIVA fissure!
        blades.shaft(out, -1.2, 7.8, 6, 1.05)
        blades.binding(out, [-0.6, 1.0, 2.6, 4.2, 5.8, 7.2], 4, 1.24)
        blades.box(out, "iron_lord_ring_pommel", 8.0, -1.9, 1.95, 1.55, 1.35, 4, rot=45)
        # Sculpted twin snarling Iron Wolf crossguard
        blades.box(out, "crossguard_core", 8.0, 8.2, 3.25, 1.55, 1.65, 4)
        for s in (-1, 1):
            blades.box(out, "wolf_head_snout", 8.0 + s * 2.25, 8.45, 1.85, 1.25, 1.42, 4, rot=s * 22.5)
            blades.box(out, "wolf_ear_crest", 8.0 + s * 1.75, 9.25, 0.75, 1.15, 1.15, 7, rot=s * 45)
        # Broad two-handed Iron Banner greatsword blade + cracked molten Solar-SIVA core + SIVA diamond nodes
        rows = [(8.9, 6.55, 9.45), (13.5, 6.65, 9.35), (18.5, 6.75, 9.25), (23.2, 7.05, 8.95), (26.4, 7.75, 8.25)]
        blades.strip(out, "iron_greatsword", rows, 2, 3, 0.78)
        for y in (10.4, 13.4, 16.4, 19.4, 22.4):
            blades.inset(out, 8.0, y, 0.78, 2.25, 5, 8.46)
        for idx, y_node in enumerate((9.8, 12.2, 14.8)):
            side = -1 if idx % 2 == 0 else 1
            blades.box(out, "siva_ricasso_node", 8.0 + side * 1.15, y_node, 0.72, 0.72, 1.02, 0, rot=45)
        return out

    builders = {
        "skana": make_skana,
        "mk1_bo": make_mk1_bo,
        "stropha": make_stropha,
        "plague_kripath": make_plague_kripath,
        "xoris": make_xoris,
        "etheric_arc_spear": make_etheric_arc_spear,
        "dreadfang": make_dreadfang,
        "the_lament": make_the_lament,
        "young_wolfs_howl": make_young_wolfs_howl,
    }

    for name, fn in builders.items():
        blades.atlas(name)
        geom = fn()
        for e in geom:
            for side in ("from", "to"):
                for coord in e[side]:
                    assert -16.0 <= coord <= 32.0, f"{name} {e['name']} out of [-16,32]: {e}"
            if "rotation" in e:
                assert e["rotation"]["angle"] in LEGAL_ANGLES, f"{name} illegal angle {e['rotation']}"
        m_json = blades.model(name, geom)
        # Xoris is a circular glaive disc; center its GUI icon cleanly at [0, -1.6, 0] scale 0.78
        if name == "xoris":
            m_json["display"]["gui"] = {"rotation": [8, -14, -22], "translation": [0, -1.5, 0], "scale": [0.78, 0.78, 0.78]}
            m_json["display"]["fixed"] = m_json["display"]["gui"]
        (assets_dir / f"models/item/{name}.json").write_text(
            json.dumps(m_json, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8"
        )
