"""Master procedural asset, model, manifest, recipe & localization generator for Ageless Arsenal 8.0.

Generates:
1. 45 net-new Armor sculpts + palettes -> runs armor_art.py to emit ArmorGeometry.java & all 60 3D armor layers/icons.
2. 26 net-new Destiny firearms -> armory_manifest.json, ageless_pools.json, weapon_programs/*.json,
   ray-verified {body,action,load}.json models, item models, textures, and 98-entry SightFit.java & WeaponHandFit.java.
3. 8 net-new Warframe firearms -> {body,action,load}.json models, item models, and tenno_<id>.png material atlases.
4. 5 net-new Warframe melees + 4 Destiny melees -> 3D blade meshes & tenno_blades/<id>.png atlases.
5. 15 net-new Progression items + Cryptarch Decoder blockstate/model/textures.
6. 20 net-new Energy Binder ability HUD 16x16 sprites.
7. Zero-Netherite Starter, Armor, Gunsmith, and Tenno Foundry recipes + 100% complete en_us.json.
"""
from __future__ import annotations
import importlib.util
import json
import math
import random
import sys
from pathlib import Path
from PIL import Image, ImageColor, ImageDraw

REPO = Path(__file__).resolve().parents[1]
RES = REPO / "src/main/resources"
ASSETS = RES / "assets/destiny2mc"
DATA = RES / "data/destiny2mc"
JAVA = REPO / "src/main/java"


def load_module(name: str, path: Path):
    spec = importlib.util.spec_from_file_location(name, path)
    mod = importlib.util.module_from_spec(spec)
    sys.modules[name] = mod
    spec.loader.exec_module(mod)
    return mod


# ==============================================================================
# 1. ARMOR SCULPTS & PALETTES (60 Total Pieces: 12 Sets + 12 Exotics)
# ==============================================================================
def build_all_armor():
    sys.path.insert(0, str(REPO / "tools"))
    shapes_mod = load_module("armor_shapes", REPO / "tools/armor_shapes.py")
    art_mod = load_module("armor_art", REPO / "tools/armor_art.py")

    new_sets = {
        "scavenger": ["scavengers_hood", "patched_field_vest", "drifters_cargo_pants", "worn_frontier_boots"],
        "militia": ["militia_visor", "riveted_chestplate", "tactical_greaves", "ironshod_sabatons"],
        "outrider": ["outrider_cowl", "transference_cuirass", "agile_tassets", "mag_lev_greaves"],
        "knight_errant": ["knight_errant_helm", "vanguard_field_plate", "knight_errant_cuisses", "tread_of_the_pilgrim"],
        "solaris": ["solaris_welder_rig", "coolant_jacket", "insulated_waders", "deck_boss_stompers"],
        "iron_companion": ["iron_companion_helm", "iron_companion_plate", "iron_companion_greaves", "iron_companion_boots"],
        "orokin_vanguard": ["orokin_ducat_crown", "gilded_aegis_cuirass", "filigree_leg_guards", "lua_striders"],
        "cosmoclast": ["cosmoclast_helm", "spliced_cosmoclast_plate", "nanite_lattice_greaves", "plaguelands_striders"],
        "resonant_witness": ["cowl_of_dissonance", "vestments_of_the_witness", "resonant_tassets", "harmonic_treads"],
        "necrotic_grip_suit": ["necrotic_grip"],
        "actium_war_rig_suit": ["actium_war_rig"],
        "synthoceps_suit": ["synthoceps"],
        "inmost_light_suit": ["heart_of_inmost_light"],
        "lucky_pants_suit": ["lucky_pants"],
        "nighthawk_suit": ["celestial_nighthawk"],
        "nezarec_suit": ["nezarecs_sin"],
        "lion_rampant_suit": ["lion_rampant"],
        "gauss_redline_suit": ["gauss_redline_plating"],
    }

    new_palettes = {
        "scavenger": dict(cloth="5a5248", metal="6c6a66", trim="a38552", plate="6d6354", mark="c9b898", dark="2a2724", iron="545350", lens="e6a145", signal="f5c16c", bone="b8ad96"),
        "militia": dict(cloth="3b423c", metal="727875", trim="b09b68", plate="566357", mark="d8d5c8", dark="232724", iron="4e5452", lens="5dc2e8", signal="82dcf5", bone="c2b9a5"),
        "outrider": dict(cloth="353945", metal="7b8494", trim="c9a66b", plate="4e5b73", mark="e3dfd5", dark="21242e", iron="575e6b", lens="66e3d4", signal="7ef5e8", bone="d4cfc5"),
        "knight_errant": dict(cloth="2d384a", metal="88929e", trim="d98238", plate="3f5373", mark="ebeef2", dark="1e2430", iron="5b636e", lens="ff9642", signal="ffb566", bone="dce0e6"),
        "solaris": dict(cloth="4a3b31", metal="786e65", trim="d99b38", plate="8f6239", mark="d6c4a8", dark="29231f", iron="57514c", lens="5CE1E6", signal="7cf2f7", bone="c9bda6"),
        "iron_companion": dict(cloth="2e3830", metal="82857f", trim="c49a45", plate="48594a", mark="d9c79e", dark="1f2420", iron="525753", lens="ff8833", signal="ffb35c", bone="cfc5b0"),
        "orokin_vanguard": dict(cloth="383540", metal="b5ad9e", trim="e0b858", plate="ebe6dc", mark="f7e29c", dark="24222b", iron="7a756c", lens="6ee6f7", signal="99f0ff", bone="f2ede4"),
        "cosmoclast": dict(cloth="292426", metal="595255", trim="b83232", plate="3b3538", mark="e63939", dark="1a1618", iron="474144", lens="ff2a2a", signal="ff4d4d", bone="8c7d80"),
        "resonant_witness": dict(cloth="292430", metal="6e6359", trim="d9a84e", plate="3d3647", mark="f5cc7a", dark="17141c", iron="4d4654", lens="ffbf47", signal="ffe082", bone="cfc2b2"),
        "necrotic_grip_suit": dict(cloth="262e29", metal="4a544d", trim="6b8c6e", plate="364039", mark="79db8c", dark="191f1b", iron="3d453f", lens="57f287", signal="7aff9e", bone="9eab9f"),
        "actium_war_rig_suit": dict(cloth="363d38", metal="6b736d", trim="c98a38", plate="4d5950", mark="e0d8c8", dark="222623", iron="505752", lens="ff9436", signal="ffb366", bone="bfb8a8"),
        "synthoceps_suit": dict(cloth="332b36", metal="5e5463", trim="b57edc", plate="473d4d", mark="e3a8ff", dark="1f1a21", iron="4a424f", lens="ff7ae6", signal="ffa6f0", bone="c4b5cc"),
        "inmost_light_suit": dict(cloth="2c333d", metal="808a99", trim="bfa675", plate="636e7d", mark="9eeeff", dark="1c2129", iron="535c69", lens="66e8ff", signal="99f2ff", bone="d1d8e0"),
        "lucky_pants_suit": dict(cloth="453429", metal="7a6c5d", trim="c99e4c", plate="5c4433", mark="e0c796", dark="261e18", iron="544b42", lens="ffd166", signal="ffe08c", bone="cfc2ad"),
        "nighthawk_suit": dict(cloth="332b28", metal="786c65", trim="d4a24c", plate="ebe3d5", mark="c94c38", dark="1f1a18", iron="524a46", lens="ff7b29", signal="ffb347", bone="f2ece1"),
        "nezarec_suit": dict(cloth="2e2233", metal="69526e", trim="b88c58", plate="4f3557", mark="d48cff", dark="1a131d", iron="48384d", lens="c259ff", signal="df99ff", bone="b59eb8"),
        "lion_rampant_suit": dict(cloth="333842", metal="7c8594", trim="d44638", plate="cdd4de", mark="f2efe9", dark="1f2229", iron="565d69", lens="ff6e42", signal="ff9e66", bone="e0e4eb"),
        "gauss_redline_suit": dict(cloth="242d38", metal="8896a8", trim="c99e52", plate="b8c4d4", mark="47d1ff", dark="171d24", iron="556070", lens="38e8ff", signal="7cf2ff", bone="dde4ed"),
    }

    shapes_mod.sets.update(new_sets)
    art_mod.colors.update(new_palettes)

    def add_helmet_sculpt(pid: str, crest: bool, horns: bool, visor_mat="signal"):
        shapes_mod.start(pid)
        shapes_mod.shell("cloth")
        shapes_mod.head("visor_housing", "dark", 0, -4.0, -3.9, 6, 3, 2)
        shapes_mod.head("visor_slit", visor_mat, 0, -4.1, -4.65, 5, 1, 1, inf=-0.10)
        shapes_mod.head("crown_plate", "plate", 0, -7.8, 0.0, 6, 1, 7)
        shapes_mod.head("rear_guard", "metal", 0, -4.2, 3.8, 6, 5, 2)
        for s in (-1, 1):
            shapes_mod.head("cheek_plate", "plate", s * 3.3, -3.5, -0.5, 2, 5, 6, 0, 0, s * 7)
            shapes_mod.head("brow_trim", "trim", s * 2.1, -5.8, -3.8, 3, 1, 2, 0, 0, -s * 12)
            if horns:
                shapes_mod.head("horn_base", "bone", s * 3.4, -7.2, -1.0, 2, 3, 2, 18, 0, s * 24)
                shapes_mod.head("horn_tip", "trim", s * 4.4, -9.4, -0.4, 1, 3, 2, 22, 0, s * 30)
        if crest:
            shapes_mod.head("crest_spine", "trim", 0, -8.8, -0.2, 2, 2, 8)
        shapes_mod.head("chin_vent", "iron", 0, -1.1, -3.8, 4, 2, 2)

    def add_chest_sculpt(pid: str, ammo_rig: bool = False, glowing_core: bool = False, bio_veins: bool = False):
        shapes_mod.start(pid)
        shapes_mod.liner("cloth")
        shapes_mod.body("chest_cuirass", "plate", 0, 4.2, -1.2, 8, 7, 4, inf=0.28)
        shapes_mod.body("back_pack", "metal", 0, 4.4, 2.5, 6, 6, 2)
        shapes_mod.body("sternum_core", "signal" if glowing_core else "trim", 0, 4.3, -3.5, 2, 3, 1, inf=-0.08)
        shapes_mod.body("abdomen_guard", "iron", 0, 9.4, -2.0, 5, 2, 2)
        for s in (-1, 1):
            shapes_mod.body("collar_trim", "trim", s * 2.2, 1.5, -3.1, 3, 1, 2, 0, 0, -s * 20)
            shapes_mod.arm(s, "pauldron_main", "plate", 1.5, -0.2, 0, 5, 4, 5, 0, 0, -s * 9)
            shapes_mod.arm(s, "pauldron_trim", "trim", 1.9, 1.4, 0, 5, 1, 5, 0, 0, -s * 9)
            shapes_mod.arm(s, "vambrace_shell", "metal", 1.1, 6.6, 0, 4, 4, 4, inf=0.35)
            if ammo_rig:
                shapes_mod.body("mag_bandolier", "trim", s * 2.2, 6.2, -3.7, 2, 3, 2, 0, 0, s * 10)
            if bio_veins:
                shapes_mod.arm(s, "biotic_vein", "signal", 2.8, 5.2, -0.4, 1, 6, 2, 0, 0, -s * 8, inf=-0.12)

    def add_legs_sculpt(pid: str, holster: bool = False):
        shapes_mod.start(pid)
        shapes_mod.trousers()
        shapes_mod.body("belt_buckle", "trim", 0, 11.2, -2.6, 3, 2, 1)
        for s in (-1, 1):
            shapes_mod.leg(s, "thigh_plate", "plate", 0.2, 2.8, -1.8, 4, 5, 2, -6, 0, -s * 6, inf=0.10)
            shapes_mod.leg(s, "hip_tasset", "metal", 1.8, 2.6, 0.0, 1, 5, 4, 0, 0, -s * 10)
        if holster:
            shapes_mod.leg(-1, "holster_frame", "trim", 2.2, 3.4, -0.2, 2, 5, 3, 0, 0, -8)
            shapes_mod.leg(-1, "holster_strap", "mark", 1.2, 3.2, -2.3, 3, 1, 1)

    def add_boots_sculpt(pid: str, jump_jets: bool = False, turbines: bool = False):
        shapes_mod.start(pid)
        shapes_mod.boots()
        for s in (-1, 1):
            shapes_mod.leg(s, "knee_guard", "trim", 0, 5.6, -2.0, 4, 2, 2, -8, 0, 0)
            shapes_mod.leg(s, "shin_plate", "plate", 0, 8.7, -1.9, 4, 5, 2, 4, 0, 0)
            shapes_mod.leg(s, "armored_toe", "iron", 0, 11.4, -0.6, 4, 2, 5, inf=0.24)
            if jump_jets:
                shapes_mod.leg(s, "jump_thruster", "metal", 1.9, 8.2, 1.8, 2, 4, 2, 12, 0, -s * 10)
                shapes_mod.leg(s, "jet_nozzle", "signal", 1.9, 10.3, 2.1, 1, 1, 1, inf=-0.08)
            if turbines:
                shapes_mod.leg(s, "redline_fin", "signal", 2.2, 7.4, 0.4, 1, 4, 3, -10, 0, -s * 14, inf=-0.10)

    # Populate all 9 net-new 4-piece sets (36 pieces)
    for fam in ["scavenger", "militia", "outrider", "knight_errant", "solaris",
                "iron_companion", "orokin_vanguard", "cosmoclast", "resonant_witness"]:
        h, c, l, b = new_sets[fam]
        add_helmet_sculpt(h, crest=(fam in ("iron_companion", "orokin_vanguard")),
                          horns=(fam == "cosmoclast"), visor_mat="signal")
        add_chest_sculpt(c, ammo_rig=(fam in ("scavenger", "militia")),
                         glowing_core=(fam in ("solaris", "orokin_vanguard", "cosmoclast", "resonant_witness")),
                         bio_veins=(fam == "cosmoclast"))
        add_legs_sculpt(l, holster=(fam in ("scavenger", "knight_errant")))
        add_boots_sculpt(b, jump_jets=(fam == "outrider"), turbines=(fam == "cosmoclast"))

    # Populate all 9 net-new Exotic Armor pieces
    add_chest_sculpt("necrotic_grip", glowing_core=True, bio_veins=True)
    add_chest_sculpt("actium_war_rig", ammo_rig=True, glowing_core=False)
    add_chest_sculpt("synthoceps", glowing_core=True, bio_veins=True)
    add_chest_sculpt("heart_of_inmost_light", glowing_core=True, bio_veins=False)
    add_legs_sculpt("lucky_pants", holster=True)
    add_helmet_sculpt("celestial_nighthawk", crest=True, horns=False, visor_mat="lens")
    add_helmet_sculpt("nezarecs_sin", crest=False, horns=True, visor_mat="signal")
    add_boots_sculpt("lion_rampant", jump_jets=True, turbines=False)
    add_boots_sculpt("gauss_redline_plating", jump_jets=True, turbines=True)

    # Patch armor_art.py in-memory so BOTH layer_1 and layer_2 are saved for every suit (needed for Lucky Pants leggings!)
    art_src = (REPO / "tools/armor_art.py").read_text()
    if "for layer in ([1,2] if len(items)>1 else [1]):" in art_src:
        art_src = art_src.replace("for layer in ([1,2] if len(items)>1 else [1]):", "for layer in [1, 2]:")
        (REPO / "tools/armor_art.py").write_text(art_src)
        art_mod = load_module("armor_art", REPO / "tools/armor_art.py")
        art_mod.colors.update(new_palettes)

    art_mod.generate(REPO / "src/main")


# ==============================================================================
# 2. DESTINY FIREARMS (26 Net-New Appended Weapons -> Indices 72..97)
# ==============================================================================
NEW_DESTINY_WEAPONS = [
    # --- Starters (3) ---
    dict(id="khvostov_7g_02", name="Khvostov 7G-02", frame="Common Field-Scavenged Auto Rifle",
         archetype=0, element=0, exotic=False, special=False, magazine=32, reload=36, damage=3.2,
         precision=1.45, range=58, zoom=0.78, kick=1.35, automatic=True, rpm=450, cadence=3, burst=1, pellets=1,
         hip_spread=1.15, ads_spread=0.11, trait="Cracked Sight & Reliable Receiver",
         description="A battered Golden Age service rifle. Reach Rank 5 to restore into Khvostov 7G-0X at the Gunsmith.",
         sculpt=("rifle", 28, "5e615c 7a7568 424542 c9b882", "open", "BOLT", "CELL"), faction="fallen"),
    dict(id="ded_acumen", name="Ded Acumen II", frame="Common Pump-Action Shotgun",
         archetype=3, element=0, exotic=False, special=True, magazine=5, reload=44, damage=2.3,
         precision=1.15, range=22, zoom=0.84, kick=3.6, automatic=False, rpm=65, cadence=18, burst=1, pellets=8,
         hip_spread=2.4, ads_spread=1.3, trait="Trench Clearance",
         description="High close-range kinetic stopping power with heavy per-shot bore fouling.",
         sculpt=("cluster", 26, "52575c 8a7256 3d4045 d9b37c", "open", "PUMP", "GATE"), faction="fallen"),
    dict(id="marshal_a0", name="Marshal-A0", frame="Common Vanguard Service Auto Rifle",
         archetype=0, element=0, exotic=False, special=False, magazine=36, reload=35, damage=3.0,
         precision=1.45, range=56, zoom=0.78, kick=1.28, automatic=True, rpm=600, cadence=2, burst=1, pellets=1,
         hip_spread=1.1, ads_spread=0.10, trait="Standard Issue",
         description="Dependable Last City militia carbine tuned for sustained suppressive fire.",
         sculpt=("rifle", 27, "5a6358 8f968b 3f4540 8fd4a4", "reflex", "BOLT", "CELL"), faction="cabal"),

    # --- 8-Faction Additions (14 Destiny Firearms) ---
    dict(id="six_dreg_pride", name="Six Dreg Pride", frame="Fallen Rare Arc Hand Cannon",
         archetype=1, element=2, exotic=False, special=False, magazine=11, reload=32, damage=6.8,
         precision=1.65, range=60, zoom=0.78, kick=3.1, automatic=False, rpm=150, cadence=8, burst=1, pellets=1,
         hip_spread=1.05, ads_spread=0.09, trait="Ether Discharge",
         description="House of Wolves Arc revolver wired with high-voltage shock capacitors.",
         sculpt=("revolver", 18, "4a6178 9c7a4c 3a424d 6be3ff", "open", "HAMMER", "CYLINDER"), faction="fallen"),
    dict(id="murmur", name="Murmur", frame="Hive Rare Dual-Element Fusion Rifle",
         archetype=4, element=1, exotic=False, special=True, magazine=6, reload=38, damage=3.4,
         precision=1.0, range=46, zoom=0.76, kick=2.2, automatic=False, rpm=90, cadence=14, burst=1, pellets=7,
         hip_spread=1.2, ads_spread=0.35, trait="Elemental Shift [Hold R]",
         description="Hold Reload to toggle between high-impact Solar and rapid-charge Arc fusion coils.",
         sculpt=("fusion", 25, "4f4d44 8c8369 333633 78f0a5", "open", "CHARGE", "CELL"), faction="hive"),
    dict(id="zaoulis_bane", name="Zaouli's Bane", frame="Hive Legendary Solar Hand Cannon",
         archetype=1, element=1, exotic=False, special=False, magazine=10, reload=38, damage=7.3,
         precision=1.65, range=64, zoom=0.76, kick=3.3, automatic=False, rpm=140, cadence=9, burst=1, pellets=1,
         hip_spread=1.05, ads_spread=0.08, trait="Explosive Incandescence",
         description="King's Fall organic chitin revolver. Kills erupt in a scorching Solar burst.",
         sculpt=("revolver", 19, "6e4a44 b89c7d 3d2e2e ff8c42", "open", "HAMMER", "CYLINDER"), faction="hive"),
    dict(id="strangers_rifle", name="The Stranger's Rifle", frame="Vex Rare Full-Auto Pulse Rifle",
         archetype=0, element=2, exotic=False, special=False, magazine=33, reload=33, damage=3.0,
         precision=1.6, range=74, zoom=0.70, kick=1.18, automatic=True, rpm=340, cadence=9, burst=3, pellets=1,
         hip_spread=1.0, ads_spread=0.08, trait="Rewind",
         description="Chronometric frame that shouldn't exist yet. Kills frequently return bursts directly to the magazine.",
         sculpt=("bullpup", 28, "8c734bbfa875 454a4d 75e6ff".replace("4bb", "4b b"), "reflex", "BOLT", "CELL"), faction="vex"),
    dict(id="chroniton_trace_carbine", name="Chroniton Trace Carbine", frame="Vex Legendary Dual-Element Trace Rifle",
         archetype=6, element=1, exotic=False, special=True, magazine=94, reload=36, damage=2.4,
         precision=1.35, range=72, zoom=0.76, kick=0.35, automatic=True, rpm=600, cadence=2, burst=1, pellets=1,
         hip_spread=0.3, ads_spread=0.02, trait="Phase Lens [Hold R]",
         description="Hold Reload to phase-shift the continuous Vex beam between Solar and Void frequencies.",
         sculpt=("trace", 29, "9e8354 d1b97e 44494f c785ff", "reflex", "CHARGE", "CELL"), faction="vex"),
    dict(id="skyburners_annex_scout", name="Skyburner's Annex Scout", frame="Cabal Rare Solar Heavy Scout Rifle",
         archetype=2, element=1, exotic=False, special=False, magazine=16, reload=38, damage=7.1,
         precision=1.7, range=98, zoom=0.56, kick=2.8, automatic=True, rpm=150, cadence=8, burst=1, pellets=1,
         hip_spread=0.75, ads_spread=0.04, trait="Legionary Explosive Slugs",
         description="Fires micro-jet Solar slugs that detonate on impact and stagger Cabal Phalanxes.",
         sculpt=("scout", 29, "873e36 b89658 474240 ff9447", "scope", "BOLT", "CELL"), faction="cabal"),
    dict(id="tusk_of_the_boar", name="Tusk of the Boar", frame="Cabal Legendary Strand Wave-Frame GL",
         archetype=8, element=5, exotic=False, special=True, magazine=1, reload=34, damage=11.5,
         precision=1.0, range=52, zoom=0.80, kick=3.5, automatic=False, rpm=72, cadence=16, burst=1, pellets=1,
         hip_spread=1.1, ads_spread=0.25, trait="Iron Banner Wave Frame",
         description="Grenades detonate on ground impact and project a forward-rushing carpet of Strand energy.",
         sculpt=("launcher", 25, "425747 b59452 383d39 5cff9d", "open", "CHARGE", "CELL"), faction="cabal"),
    dict(id="stolen_will", name="Stolen Will", frame="Taken Rare Void Rapid-Fire Shotgun",
         archetype=3, element=3, exotic=False, special=True, magazine=7, reload=42, damage=2.4,
         precision=1.1, range=24, zoom=0.82, kick=3.1, automatic=True, rpm=140, cadence=9, burst=1, pellets=7,
         hip_spread=2.2, ads_spread=1.2, trait="Blighted Cascade",
         description="Taken-infused full-auto scattergun tuned for relentless close-range burst fire.",
         sculpt=("cluster", 26, "1f2630 596b7a 2e3340 d9f7ff", "reflex", "PUMP", "GATE"), faction="taken"),
    dict(id="doom_of_chelchis", name="Doom of Chelchis", frame="Taken Legendary Void Scout Rifle",
         archetype=2, element=3, exotic=False, special=False, magazine=16, reload=35, damage=6.9,
         precision=1.75, range=104, zoom=0.54, kick=2.4, automatic=False, rpm=180, cadence=7, burst=1, pellets=1,
         hip_spread=0.65, ads_spread=0.03, trait="Where Is the Great Machine?",
         description="precision Void scout rifle from Oryx's court with anti-Taken stability and Volatile rounds.",
         sculpt=("scout", 30, "47364d 9e8c78 382f3d c47dff", "scope", "BOLT", "CELL"), faction="taken"),
    dict(id="indebted_kindness", name="Indebted Kindness", frame="Scorn Legendary Rocket-Assisted Sidearm",
         archetype=8, element=2, exotic=False, special=True, magazine=12, reload=32, damage=9.2,
         precision=1.25, range=58, zoom=0.78, kick=2.6, automatic=False, rpm=100, cadence=12, burst=1, pellets=1,
         hip_spread=0.85, ads_spread=0.08, trait="Beacon Micro-Rockets",
         description="Special-ammo Scorn sidearm firing self-propelled Arc micro-missiles that detonate on contact.",
         sculpt=("slab", 19, "735943 b39c74 3d3936 70dbff", "reflex", "SLIDE", "CELL"), faction="scorn"),
    dict(id="hollow_denial", name="Hollow Denial", frame="Scorn Legendary Void Trace Rifle",
         archetype=6, element=3, exotic=False, special=True, magazine=100, reload=36, damage=2.45,
         precision=1.35, range=70, zoom=0.76, kick=0.32, automatic=True, rpm=600, cadence=2, burst=1, pellets=1,
         hip_spread=0.3, ads_spread=0.02, trait="Lead from Gold",
         description="Continuous Void beam rifle. Picking up Heavy Ammo Bricks also replenishes its Special battery.",
         sculpt=("trace", 30, "59414a 9e7b66 382e33 b975ff", "reflex", "CHARGE", "CELL"), faction="scorn"),
    dict(id="subjugators_shard", name="Subjugator's Shard", frame="Dread Rare Stasis Precision Bow",
         archetype=9, element=4, exotic=False, special=False, magazine=1, reload=14, damage=10.5,
         precision=1.8, range=105, zoom=0.58, kick=1.8, automatic=False, rpm=90, cadence=14, burst=1, pellets=1,
         hip_spread=0.5, ads_spread=0.02, trait="Hoarfrost Splinter",
         description="Resonant Dread bow launching Stasis crystal shafts that slow and chill on precision hits.",
         sculpt=("rail", 29, "333d4d 7d94b5 28303d 6ee6ff", "open", "CHARGE", "CELL"), faction="dread"),
    dict(id="lubraes_ruin", name="Lubrae's Ruin", frame="Dread Legendary Solar Raid Glaive",
         archetype=5, element=1, exotic=False, special=True, magazine=6, reload=38, damage=11.2,
         precision=1.2, range=68, zoom=0.72, kick=2.2, automatic=False, rpm=160, cadence=8, burst=1, pellets=1,
         hip_spread=0.6, ads_spread=0.03, trait="Unstoppable Force",
         description="Rhulk's Solar Pyramid glaive. Landing ranged Solar blasts charges a protective Absorption ward.",
         sculpt=("trace", 35, "3d332e c99b49 52463d ff9d42", "open", "CHARGE", "CELL"), faction="dread"),
    dict(id="critical_anomaly", name="Critical Anomaly", frame="Dread Legendary Stasis Raid Sniper Rifle",
         archetype=2, element=4, exotic=False, special=True, magazine=4, reload=40, damage=14.2,
         precision=1.85, range=116, zoom=0.40, kick=3.6, automatic=False, rpm=90, cadence=13, burst=1, pellets=1,
         hip_spread=0.7, ads_spread=0.015, trait="Chill Clip",
         description="Salvation's Edge Aggressive sniper. Direct hits with the top half of the magazine freeze targets.",
         sculpt=("sniper", 34, "2e3340 8c9ab0 424857 70dcff", "scope", "BOLT", "CELL"), faction="dread"),

    # --- SIVA Splice Weapons (5 Destiny Firearms) ---
    dict(id="genesis_chain", name="GENESIS CHAIN~", frame="SIVA Legendary Solar Auto Rifle",
         archetype=0, element=1, exotic=False, special=False, magazine=30, reload=34, damage=3.9,
         precision=1.55, range=68, zoom=0.74, kick=1.45, automatic=True, rpm=450, cadence=3, burst=1, pellets=1,
         hip_spread=1.0, ads_spread=0.07, trait="Focused Firefly & Nanite Replication",
         description="ADS paces fire to high-damage 360 RPM slugs; precision kills trigger Solar Firefly & SIVA nanites.",
         sculpt=("rifle", 29, "2e292b c43535 4d4749 ff4747", "reflex", "BOLT", "CELL"), faction="fallen"),
    dict(id="chaos_dogma", name="CHAOS DOGMA~", frame="SIVA Legendary Kinetic Scout Rifle",
         archetype=2, element=0, exotic=False, special=False, magazine=16, reload=36, damage=7.3,
         precision=1.75, range=108, zoom=0.52, kick=2.9, automatic=False, rpm=150, cadence=8, burst=1, pellets=1,
         hip_spread=0.65, ads_spread=0.025, trait="Triple Double & Nanite Replication",
         description="Rapidly landing 3 precision hits returns 2 rounds to the magazine and deploys SIVA nanites.",
         sculpt=("scout", 30, "2b2729 b83232 4a4547 ff4242", "scope", "BOLT", "CELL"), faction="fallen"),
    dict(id="quantiplasm", name="QUANTIPLASM~", frame="SIVA Legendary Void Shotgun",
         archetype=3, element=3, exotic=False, special=True, magazine=6, reload=40, damage=2.65,
         precision=1.15, range=26, zoom=0.82, kick=3.5, automatic=False, rpm=80, cadence=15, burst=1, pellets=8,
         hip_spread=2.1, ads_spread=1.1, trait="Battle Runner & Nanite Replication",
         description="Kills grant 5s of +35% sprint speed, armored resilience, and homing SIVA nanite seekers.",
         sculpt=("cluster", 26, "292429 b8324f 474047 e05cff", "reflex", "PUMP", "GATE"), faction="fallen"),
    dict(id="ex_machina", name="EX MACHINA~", frame="SIVA Legendary Solar Sniper Rifle",
         archetype=2, element=1, exotic=False, special=True, magazine=3, reload=38, damage=14.6,
         precision=1.90, range=118, zoom=0.38, kick=3.9, automatic=False, rpm=72, cadence=16, burst=1, pellets=1,
         hip_spread=0.7, ads_spread=0.012, trait="Wait For It & Nanite Replication",
         description="Reloading an empty magazine overfills capacity to 4 high-impact rounds; crits release SIVA nanites.",
         sculpt=("sniper", 35, "2b2628 c93838 4d4547 ff6642", "scope", "BOLT", "CELL"), faction="fallen"),
    dict(id="steel_medulla", name="STEEL MEDULLA~", frame="SIVA Legendary Void 4-Burst Pulse Rifle",
         archetype=0, element=3, exotic=False, special=False, magazine=36, reload=35, damage=2.85,
         precision=1.6, range=76, zoom=0.68, kick=1.25, automatic=True, rpm=450, cadence=9, burst=4, pellets=1,
         hip_spread=1.0, ads_spread=0.08, trait="Sign of Four & Nanite Replication",
         description="Four-round SIVA burst rifle. Every fourth burst landed deals amplified Void damage.",
         sculpt=("bullpup", 29, "2c262bbd3748 4a4349 d45cff".replace("2bbd", "2b bd"), "reflex", "BOLT", "CELL"), faction="fallen"),

    # --- Flagship Exotic Destiny Firearms (4) ---
    dict(id="buried_bloodline", name="Buried Bloodline", frame="Exotic Void Special Crossbow Sidearm",
         archetype=1, element=3, exotic=True, special=True, magazine=10, reload=34, damage=6.2,
         precision=1.65, range=68, zoom=0.70, kick=2.4, automatic=False, rpm=110, cadence=11, burst=1, pellets=2,
         hip_spread=0.7, ads_spread=0.04, trait="Hungering Quarrel & Insatiable",
         description="Fires twin Void bolts that leech health on hit; R20 rapid kills grant Devour & Grenade energy.",
         sculpt=("sniper", 22, "4a364d b89e72 362c38 c975ff", "reflex", "BOLT", "CELL"), faction="scorn"),
    dict(id="anarchy", name="Anarchy", frame="Exotic Arc Heavy Grenade Launcher",
         archetype=8, element=2, exotic=True, special=True, magazine=6, reload=44, damage=10.5,
         precision=1.0, range=64, zoom=0.76, kick=2.8, automatic=False, rpm=150, cadence=8, burst=1, pellets=1,
         hip_spread=0.9, ads_spread=0.15, trait="Arc Traps",
         description="Launches sticky Arc mines that link into continuous lightning tripwires; R20 doubles duration & Jolts while stowed.",
         sculpt=("launcher", 27, "78593c b58f58 3d3734 6be8ff", "open", "CHARGE", "CELL"), faction="fallen"),
    dict(id="osteo_striga", name="Osteo Striga", frame="Exotic Necrotic Submachine Gun",
         archetype=0, element=5, exotic=True, special=False, magazine=27, reload=32, damage=3.25,
         precision=1.45, range=48, zoom=0.80, kick=1.15, automatic=True, rpm=600, cadence=2, burst=1, pellets=1,
         hip_spread=0.95, ads_spread=0.08, trait="Screaming Swarm & Toxic Overload",
         description="Fires tracking sentient necrotic projectiles; R20 poisoned kills burst contagion & overflow mag up to 3x.",
         sculpt=("compact", 24, "3b3d35 9e9678 2b2e28 7aff8c", "open", "BOLT", "CELL"), faction="hive"),
    dict(id="euphony", name="Euphony", frame="Exotic Strand 3-Burst Linear Fusion Rifle",
         archetype=5, element=5, exotic=True, special=True, magazine=18, reload=38, damage=5.4,
         precision=1.75, range=108, zoom=0.46, kick=2.1, automatic=False, rpm=300, cadence=10, burst=3, pellets=1,
         hip_spread=0.6, ads_spread=0.02, trait="Unwound Spindle",
         description="Fires a 3-round resonant Strand beam burst; R20 sustained crits spawn Threadlings & ramp Spindle up to 25x.",
         sculpt=("rail", 31, "2e3834 b89c5e 3f4a45 5cff9d", "reflex", "CHARGE", "CELL"), faction="dread"),
]



NEW_WEAPON_PROGRAMS = {
    "khvostov_7g_02": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "kinetic",
        "cooldown": 3
    },
    "ded_acumen": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "kinetic",
        "cooldown": 18,
        "count": 8,
        "pattern": "cone",
        "angle": 3.8
    },
    "marshal_a0": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "kinetic",
        "cooldown": 2
    },
    "six_dreg_pride": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "arc",
        "cooldown": 8,
        "on_hit": "conductor"
    },
    "murmur": {
        "version": 1,
        "trigger": "charge",
        "charge_ticks": 14,
        "cooldown": 10,
        "delivery": "ray",
        "fx": "solar",
        "count": 7,
        "pattern": "cone",
        "angle": 2.2
    },
    "zaoulis_bane": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "solar",
        "cooldown": 9
    },
    "strangers_rifle": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "arc",
        "cooldown": 9,
        "burst": 3,
        "interval": 2,
        "on_hit": "refund"
    },
    "chroniton_trace_carbine": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "solar",
        "cooldown": 2
    },
    "skyburners_annex_scout": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "projectile",
        "flight": "bolt",
        "speed": 2.8,
        "radius": 1.8,
        "fx": "solar",
        "cooldown": 8
    },
    "tusk_of_the_boar": {
        "version": 1,
        "trigger": "press",
        "delivery": "projectile",
        "flight": "lob",
        "speed": 1.65,
        "radius": 3.2,
        "fx": "strand",
        "cooldown": 16
    },
    "stolen_will": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "void",
        "cooldown": 9,
        "count": 7,
        "pattern": "cone",
        "angle": 3.5
    },
    "doom_of_chelchis": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "void",
        "cooldown": 7,
        "on_hit": "collapse"
    },
    "indebted_kindness": {
        "version": 1,
        "trigger": "press",
        "delivery": "projectile",
        "flight": "rocket",
        "speed": 2.35,
        "radius": 2.0,
        "fx": "arc",
        "cooldown": 12
    },
    "hollow_denial": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "void",
        "cooldown": 2
    },
    "subjugators_shard": {
        "version": 1,
        "trigger": "release",
        "charge_ticks": 12,
        "cooldown": 14,
        "delivery": "projectile",
        "flight": "frost",
        "speed": 3.2,
        "fx": "stasis"
    },
    "lubraes_ruin": {
        "version": 1,
        "trigger": "press",
        "delivery": "projectile",
        "flight": "bolt",
        "speed": 2.4,
        "radius": 1.5,
        "fx": "solar",
        "cooldown": 8
    },
    "critical_anomaly": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "stasis",
        "cooldown": 13,
        "pierce": 2
    },
    "genesis_chain": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "solar",
        "cooldown": 3,
        "on_hit": "swarm"
    },
    "chaos_dogma": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "kinetic",
        "cooldown": 8,
        "on_hit": "swarm"
    },
    "quantiplasm": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "void",
        "cooldown": 15,
        "count": 8,
        "pattern": "cone",
        "angle": 3.3,
        "on_hit": "swarm"
    },
    "ex_machina": {
        "version": 1,
        "trigger": "press",
        "delivery": "ray",
        "fx": "solar",
        "cooldown": 16,
        "pierce": 2,
        "on_hit": "swarm"
    },
    "steel_medulla": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "ray",
        "fx": "void",
        "cooldown": 9,
        "burst": 4,
        "interval": 2,
        "last_mult": 1.35,
        "on_hit": "swarm"
    },
    "buried_bloodline": {
        "version": 1,
        "trigger": "press",
        "delivery": "projectile",
        "flight": "bolt",
        "speed": 2.8,
        "count": 2,
        "pattern": "fan",
        "angle": 1.2,
        "fx": "void",
        "cooldown": 11
    },
    "anarchy": {
        "version": 1,
        "trigger": "press",
        "delivery": "projectile",
        "flight": "sticky",
        "speed": 1.75,
        "radius": 2.8,
        "fx": "arc",
        "cooldown": 8
    },
    "osteo_striga": {
        "version": 1,
        "trigger": "automatic",
        "delivery": "projectile",
        "flight": "seeker",
        "speed": 1.95,
        "fx": "strand",
        "cooldown": 2
    },
    "euphony": {
        "version": 1,
        "trigger": "charge",
        "charge_ticks": 10,
        "cooldown": 10,
        "burst": 3,
        "interval": 2,
        "delivery": "ray",
        "fx": "strand",
        "pierce": 2,
        "on_hit": "precision_stack"
    }
}

def build_destiny_firearms():
    prog_dir = DATA / 'weapon_programs'
    prog_dir.mkdir(parents=True, exist_ok=True)
    for wid, prog in NEW_WEAPON_PROGRAMS.items():
        (prog_dir / f'{wid}.json').write_text(json.dumps(prog, indent=2) + '\n', encoding='utf-8')

    w70 = load_module("weapons70", REPO / "tools/weapon-art/weapons70.py")

    # 1. Update armory_manifest.json preserving existing 20 entries (indices 52..71)
    manifest_path = DATA / "armory_manifest.json"
    manifest = json.loads(manifest_path.read_text())
    existing_ids = {w["id"] for w in manifest["weapons"]}
    for spec in NEW_DESTINY_WEAPONS:
        if spec["id"] not in existing_ids:
            entry = {k: v for k, v in spec.items() if k not in ("sculpt", "faction")}
            manifest["weapons"].append(entry)
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n")

    # 2. Update ageless_pools.json for all new Destiny firearms
    pools_path = ASSETS / "perks/ageless_pools.json"
    pools = json.loads(pools_path.read_text())
    for idx, spec in enumerate(NEW_DESTINY_WEAPONS):
        wid = spec["id"]
        if wid not in pools:
            rng = random.Random(wid)
            b_opts = [101, 102, 103, 104, 105, 106]
            m_opts = [201, 202, 203, 204, 205, 206]
            t1_opts = [301, 302, 303, 304, 305, 306]
            t2_opts = [401, 402, 403, 404, 405, 406]
            rng.shuffle(b_opts); rng.shuffle(m_opts); rng.shuffle(t1_opts); rng.shuffle(t2_opts)
            pools[wid] = [b_opts[:4], m_opts[:4], t1_opts[:4], t2_opts[:4]]
    pools_path.write_text(json.dumps(pools, indent=2) + "\n")

    # 3. Read current 72-entry SightFit.java + WeaponHandFit.java baseline rows (indices 0..71)
    import re
    sight_src = (JAVA / "com/jax/destiny2mc/client/SightFit.java").read_text()
    hand_src = (JAVA / "com/jax/destiny2mc/client/WeaponHandFit.java").read_text()
    mounts = re.findall(r"new Mounts\((.*?)\), // (\w+)", hand_src)
    rows = [
        {
            "id": key,
            **{
                k: [float(z.strip().removesuffix("f")) for z in v.split(",")]
                for k, v in zip(("grip", "support", "loader"), re.findall(r"new Point\(([^)]+)\)", line))
            },
        }
        for line, key in mounts
    ]
    for name, field in [("AXIS", "axis"), ("LENGTH", "length"), ("SCALE", "scale"),
                        ("ADS_Z", "ads_z"), ("ACTION", "action"), ("LOAD", "load")]:
        vals = re.search(r"\b" + name + r"=\{([^}]+)\}", sight_src)[1].split(",")
        for r, val in zip(rows, vals, strict=True):
            r[field] = val.split(".")[-1] if field in ("action", "load") else float(val.removesuffix("f"))

    existing_row_ids = {r["id"]: r for r in rows}

    # Map sculpt template builders from weapons70.py
    template_fn = {
        "rifle": w70.cabal_slug_rifle,
        "cluster": w70.taken_shrapnel_launcher,
        "revolver": w70.midnight_coup,
        "fusion": w70.vex_slap_rifle,
        "bullpup": w70.outbreak_perfected,
        "trace": w70.graviton_lance,
        "scout": w70.hung_jury_sr4,
        "launcher": w70.hive_boomer,
        "slab": w70.forerunner,
        "rail": w70.arbalest,
        "sniper": w70.wire_rifle,
        "compact": w70.riskrunner,
    }

    for spec in NEW_DESTINY_WEAPONS:
        wid = spec["id"]
        kind, length, pal, optic, action, reload_kind = spec["sculpt"]
        row_tuple = (wid, kind, length, pal, optic, action, reload_kind)
        # Register sculpt builder on w70 module namespace so Sculpt.carve() invokes it cleanly
        setattr(w70, wid, template_fn[kind])
        sculpt = w70.Sculpt(row_tuple)
        sculpt.carve()
        w70.verify_ray(sculpt)
        w70.make_models(sculpt, ASSETS, REPO / "blockbench")
        fit_row = w70.fit(sculpt)
        if wid in existing_row_ids:
            idx_pos = next(i for i, r in enumerate(rows) if r["id"] == wid)
            rows[idx_pos] = fit_row
        else:
            rows.append(fit_row)

    assert len(rows) == len(manifest["weapons"]) + 52, (len(rows), len(manifest["weapons"]) + 52)
    w70.java_tables(JAVA, rows)
    print(f"[Destiny Firearms] Generated 26 models & updated SightFit/WeaponHandFit to {len(rows)} entries.")


# ==============================================================================
# 3. WARFRAME FIREARMS (8 Net-New TennoGunSpec Models & Textures)
# ==============================================================================
def build_tenno_firearms():
    tr = load_module("tenno_receiver_art", REPO / "tools/tenno_receiver_art.py")
    new_tenno = {
        "mk1_paris": ("8c8578 5e5b54 242321 3d3b37 b59b68 d9d2c5 75e6ff 4f4b44", 12.8),
        "mk1_kunai": ("787c85 52565e 212329 363942 9ea6b5 d4dbe6 85f2e0 424652", 12.6),
        "mk1_strun": ("8a7e70 5e5852 262422 3d3935 b08c5acfc7ba ffa64d 4f4840".replace("5ac", "5a c"), 12.8),
        "dera": ("8f9ba8 5c6875 212830 37424f 52b8e6 d4e3f0 66f0ff 42505e", 12.8),
        "amprex": ("6e7d8c 4d5966 1f262e 333f4d 7d5cff cce0f5 70f5ff 3b4754", 12.8),
        "nataruk": ("b89b78 6e4a44 261b1d 452d30 d9a84e f5dfb8 ff6647 593838", 12.8),
        "phantasma_prime": ("d9d2c5 7a6e85 26212e 423952 d4af4c f7e39c 80f5e8 584d66", 12.8),
        "epitaph_prime": ("cfc8bc 637082 222730 394252 d9b04c f7e29c 66e3ff 4a5566", 12.6),
    }
    tr.PALETTES.update({k: v[0] for k, v in new_tenno.items()})

    for key, (_, axis) in new_tenno.items():
        m = tr.Model(key)
        m.axis = axis
        if key in ("mk1_paris", "nataruk"):
            #Sleek bow riser + upper/lower limbs + draw nock
            m.box("riser_core", -2.5, 2.5, 6.2, 11.4, 1.2, "shell")
            m.stroke("upper_limb", [(-1.0, 11.2), (-3.5, 14.2), (-6.2, 15.6)], 0.9, 0.8, "accent")
            m.stroke("lower_limb", [(-1.0, 6.4), (-3.5, 3.4), (-6.2, 2.0)], 0.9, 0.8, "accent")
            m.box("energy_string", -5.8, -5.2, 2.4, 15.2, 0.25, "lamp", part="action")
            m.box("quiver_cell", -1.8, 1.2, 5.2, 6.4, 1.4, "metal", part="load")
            m.sights(-2.0, 2.2, 10.6)
        elif key in ("mk1_kunai", "epitaph_prime"):
            m.box("wrist_chassis", -4.5, 4.8, 7.2, 10.2, 1.8, "shell")
            m.box("blade_rail", -1.0, 7.5, 8.2, 9.8, 0.9, "edge", part="action")
            m.box("holster_pack", -3.8, 1.0, 5.4, 7.2, 1.4, "metal", part="load")
            m.muzzle(7.6, 9.0, 1.1, "lamp")
            m.sights(-3.2, 5.5, 10.0)
        else:
            m.box("receiver_hull", -7.5, 6.5, 7.4, 10.8, 2.1, "shell", sides="etched")
            m.box("barrel_shroud", 5.5, 13.5, 8.2, 10.4, 1.5, "metal")
            m.box("grip_frame", -5.2, -2.4, 4.2, 7.6, 1.4, "dark", rotation=22.5)
            m.box("stock_cheek", -12.0, -6.8, 7.0, 10.2, 1.8, "shade")
            m.box("bolt_slide", -2.5, 3.5, 9.4, 10.9, 2.25, "accent", part="action")
            m.box("mag_core", -0.5, 3.2, 4.5, 7.6, 1.65, "inset", part="load")
            m.muzzle(13.6, 9.3, 1.45, "lamp" if key in ("amprex", "phantasma_prime", "dera") else "metal")
            m.sights(-5.5, 11.2, 10.6)
        m.export(REPO)
    print(f"[Warframe Firearms] Generated {len(new_tenno)} Tenno firearm 3D model rigs & atlases.")


# ==============================================================================
# 4. WARFRAME & DESTINY MELEE BLADE MESHES (9 Total: 5 Tenno + 4 Destiny)
# ==============================================================================
def build_melee_blades():
    blades = load_module("build_tenno_blades", REPO / "tools/build_tenno_blades.py")
    extra_palettes = {
        "skana": ["222730", "454d59", "b8c2cf", "eef4fc", "7a8c9e", "66e3ff", "333840", "9aa6b5"],
        "mk1_bo": ["26221e", "594a3b", "9e876b", "dfd2be", "b89456", "75e6ff", "3d342b", "b5a48b"],
        "stropha": ["1f2630", "3d4d5e", "9eb0c2", "e3f0fc", "c9a24d", "5ce6ff", "2c3642", "8599ad"],
        "plague_kripath": ["1f1a1d", "42292e", "8c383e", "ff5959", "b83232", "7aff8c", "2e2226", "a65258"],
        "xoris": ["1f2430", "3b4659", "a8b8cc", "f0f6ff", "d4a64c", "8c66ff", "2c3342", "8c9cb0"],
        "etheric_arc_spear": ["1f2833", "3d5266", "8ca6bf", "d9f2ff", "b88c4c", "5ce6ff", "2b3642", "7892ab"],
        "dreadfang": ["141821", "262e3d", "4f5f73", "d9fcff", "5c6e85", "b88cff", "1d222e", "73879c"],
        "the_lament": ["241e1c", "4d3b33", "c9cdd4", "ffffff", "d96b27", "ff9d3b", "332824", "8c929c"],
        "young_wolfs_howl": ["211a1b", "472c2e", "9e8c78", "ff5247", "c99a49", "ff3838", "2e2425", "b8a68e"],
    }
    blades.palettes.update(extra_palettes)

    display_sword = {
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
        "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
        "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
        "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
        "gui": {"rotation": [0, 0, -45], "translation": [0, -1.2, 0], "scale": [0.62, 0.62, 0.62]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 180, -45], "translation": [0, -1, 0], "scale": [0.7, 0.7, 0.7]},
    }

    for name in extra_palettes:
        blades.atlas(name)
        elems = []
        if name in ("mk1_bo", "etheric_arc_spear", "plague_kripath"):
            blades.shaft(elems, -6.5, 19.5, 1, 0.76)
            blades.binding(elems, [-6.0, -2.0, 2.0, 6.0, 11.0, 16.0], 4, 1.04)
            if name == "mk1_bo":
                blades.box(elems, "top_cap", 8, 21.0, 1.25, 3.2, 1.25, 5)
                blades.box(elems, "bottom_cap", 8, -7.8, 1.25, 2.8, 1.25, 5)
            else:
                blades.strip(elems, "spearhead", [(18.5, 7.1, 8.9), (21.5, 6.8, 9.2), (25.5, 7.6, 8.4), (27.8, 7.9, 8.1)], 2, 5, 0.72)
        elif name == "xoris":
            blades.shaft(elems, 3.0, 8.5, 6, 0.9)
            for ang in (0, 45):
                blades.box(elems, "glaive_ring", 8, 11.0, 8.2, 8.2, 0.65, 2, rot=ang)
            blades.box(elems, "core_void_lens", 8, 11.0, 3.2, 3.2, 0.95, 5, rot=45)
        else:
            blades.shaft(elems, 0.5, 7.8, 6, 1.0)
            blades.binding(elems, [1.2, 2.8, 4.4, 6.0, 7.2], 0, 1.18)
            blades.box(elems, "crossguard", 8.0, 8.0, 3.4, 0.9, 1.35, 4)
            blades.strip(elems, name, [(8.4, 7.0, 9.2), (13.0, 6.8, 9.4), (19.0, 7.1, 9.2), (24.5, 7.7, 8.5)], 2, 5 if "lament" in name or "howl" in name else 3, 0.78)
            if name == "the_lament":
                for y in (10.0, 12.5, 15.0, 17.5, 20.0, 22.5):
                    blades.box(elems, "chainsaw_tooth", 6.55, y, 0.65, 0.85, 0.92, 5, rot=22.5)

        model_json = {
            "credit": "Ageless Arsenal 8.0",
            "ambientocclusion": False,
            "textures": {
                "metal": f"destiny2mc:item/tenno_blades/{name}",
                "particle": f"destiny2mc:item/tenno_blades/{name}",
            },
            "display": display_sword,
            "elements": elems,
        }
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model_json, indent=2) + "\n")
    print(f"[Melee Blades] Generated {len(extra_palettes)} 3D melee blade models & textures.")


# ==============================================================================
# 5. PROGRESSION ITEMS, CRYPTARCH DECODER BLOCK & BINDER ABILITY SPRITES
# ==============================================================================
def draw_item_icon(name: str, shape: str, primary: str, secondary: str, glow: str):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c1 = ImageColor.getrgb("#" + primary) + (255,)
    c2 = ImageColor.getrgb("#" + secondary) + (255,)
    cg = ImageColor.getrgb("#" + glow) + (255,)
    dark = tuple(max(0, x - 45) for x in c1[:3]) + (255,)

    if shape == "engram":
        d.polygon([(8, 1), (14, 5), (14, 11), (8, 15), (2, 11), (2, 5)], fill=c1, outline=dark)
        d.polygon([(8, 3), (12, 6), (12, 10), (8, 13), (4, 10), (4, 6)], fill=c2)
        d.polygon([(8, 5), (10, 7), (8, 11), (6, 7)], fill=cg)
    elif shape == "orb":
        d.ellipse((2, 2, 13, 13), fill=c1, outline=dark)
        d.ellipse((4, 4, 11, 11), fill=c2)
        d.ellipse((6, 5, 9, 8), fill=cg)
    elif shape == "ammo":
        d.rounded_rectangle((2, 4, 13, 13), radius=2, fill=c1, outline=dark)
        d.rectangle((3, 6, 12, 8), fill=cg)
        d.rectangle((4, 10, 11, 11), fill=c2)
    elif shape == "kit":
        d.rounded_rectangle((1, 4, 14, 14), radius=2, fill=c1, outline=dark)
        d.rectangle((5, 2, 10, 4), fill=c2)
        d.rectangle((7, 6, 8, 12), fill=cg)
        d.rectangle((5, 8, 10, 9), fill=cg)
    elif shape == "siva":
        d.polygon([(8, 1), (14, 8), (8, 15), (2, 8)], fill=dark, outline=c2)
        d.polygon([(8, 3), (12, 8), (8, 13), (4, 8)], fill=c1)
        d.rectangle((7, 7, 9, 9), fill=cg)
    else:  # core / data chip
        d.rounded_rectangle((2, 2, 13, 13), radius=2, fill=c1, outline=dark)
        d.polygon([(8, 3), (12, 8), (8, 12), (4, 8)], fill=c2)
        d.rectangle((7, 6, 9, 9), fill=cg)

    out_png = ASSETS / f"textures/item/{name}.png"
    out_png.parent.mkdir(parents=True, exist_ok=True)
    im.save(out_png)
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"destiny2mc:item/{name}"}
    }, indent=2) + "\n")


def build_progression_items_and_glyphs():
    items_art = [
        ("foundry_calibration_data", "core", "2b4c66", "4fa3d1", "99f2ff"),
        ("telemetry_core", "core", "2e5266", "52b8d9", "a6f7ff"),
        ("polarization_core", "core", "4a2e66", "a652e6", "f2b8ff"),
        ("maintenance_kit", "kit", "4f5752", "8c968f", "7aff9e"),
        ("void_trace", "orb", "3b1f54", "8c42d9", "e0a6ff"),
        ("energy_orb", "orb", "24526e", "5cd6ff", "ffffff"),
        ("primary_ammo", "ammo", "cfd4db", "8c96a3", "ffffff"),
        ("faction_bio_gel", "orb", "244d36", "4cc97a", "a6ffbe"),
        ("munition_core", "core", "593b24", "d97b38", "ffd175"),
        ("uncommon_engram", "engram", "266e3a", "4ad96e", "a6ffbe"),
        ("rare_engram", "engram", "24548c", "4ca6ff", "b8e6ff"),
        ("legendary_engram", "engram", "59247a", "b34cff", "f0b8ff"),
        ("siva_particulate", "siva", "6e1818", "d92b2b", "ff7575"),
        ("dormant_siva_cluster", "siva", "8c1c1c", "ff3838", "ffb8b8"),
    ]
    for row in items_art:
        draw_item_icon(*row)

    # Cryptarch Decoder Block texture, block model, blockstate & item model
    blk_tex = Image.new("RGBA", (16, 16), (26, 22, 36, 255))
    bd = ImageDraw.Draw(blk_tex)
    bd.rectangle((0, 0, 15, 15), outline=(92, 74, 128, 255))
    bd.polygon([(8, 2), (13, 8), (8, 13), (3, 8)], fill=(148, 92, 214, 255), outline=(212, 175, 55, 255))
    bd.rectangle((7, 7, 9, 9), fill=(255, 232, 138, 255))
    (ASSETS / "textures/block").mkdir(parents=True, exist_ok=True)
    blk_tex.save(ASSETS / "textures/block/cryptarch_decoder.png")

    (ASSETS / "models/block").mkdir(parents=True, exist_ok=True)
    (ASSETS / "models/block/cryptarch_decoder.json").write_text(json.dumps({
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "destiny2mc:block/cryptarch_decoder"}
    }, indent=2) + "\n")
    (ASSETS / "blockstates").mkdir(parents=True, exist_ok=True)
    (ASSETS / "blockstates/cryptarch_decoder.json").write_text(json.dumps({
        "variants": {"": {"model": "destiny2mc:block/cryptarch_decoder"}}
    }, indent=2) + "\n")
    (ASSETS / "models/item/cryptarch_decoder.json").write_text(json.dumps({
        "parent": "destiny2mc:block/cryptarch_decoder"
    }, indent=2) + "\n")

    # 20 Net-New Energy Binder HUD Ability 16x16 Glyphs
    glyph_dir = ASSETS / "textures/gui/sprites/binder/ability"
    glyph_dir.mkdir(parents=True, exist_ok=True)
    new_ability_ids = [
        "thermite_grenade", "strand_grapple", "larva", "ensnare",
        "thunderclap", "pocket_singularity", "arcane_needle", "slash_dash", "tempest_barrage", "viral_plume",
        "roar", "gloom", "pillage",
        "golden_gun", "nova_bomb_cataclysm", "thundercrash", "ward_of_dawn",
        "well_of_radiance", "song_of_flame", "exalted_blade", "peacemaker", "molecular_prime"
    ]
    for idx, aid in enumerate(new_ability_ids):
        out_p = glyph_dir / f"{aid}.png"
        if not out_p.exists():
            im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
            d = ImageDraw.Draw(im)
            rng = random.Random(aid)
            # Crisp 1-bit alpha white HUD glyph matching ability_glyphs.py convention
            d.ellipse((2, 2, 13, 13), outline=(255, 255, 255, 255), width=1)
            pts = [(8, 2), (12, 6 + (idx % 4)), (8, 13), (4, 9 - (idx % 4))]
            d.polygon(pts, fill=(255, 255, 255, 255))
            d.line((6, 8, 10, 8), fill=(0, 0, 0, 0), width=1)
            im.save(out_p)
    print("[Items & Glyphs] Generated 15 progression items/blocks & 22 Binder HUD ability sprites.")


# ==============================================================================
# 6. RECIPES, GUNSMITH BLUEPRINTS, TENNO FOUNDRY & 100% EN_US.JSON
# ==============================================================================
def build_recipes_and_lang():
    # Remove any direct crafting recipes for Exotics so Exotics strictly require Knockout Engrams / Evolution!
    for ex_rec in ["helm_of_saint_14.json", "the_armamentarium.json", "mask_of_bakris.json",
                   "the_first_curse.json", "first_and_last.json"]:
        p = DATA / f"recipe/{ex_rec}"
        if p.exists():
            p.unlink()
    for ex_gs in ["arbalest.json", "dead_mans_tale.json", "forerunner.json",
                  "graviton_lance.json", "outbreak_perfected.json", "riskrunner.json"]:
        p = DATA / f"recipe/gunsmith/{ex_gs}"
        if p.exists():
            p.unlink()

    # 8 Day 1-5 Starter Weapons (Zero-Netherite vanilla workbench recipes!)
    starter_recipes = {
        "mk1_paris": ([" IS", "I S", " IS"], {"I": "minecraft:iron_ingot", "S": "minecraft:string"}),
        "mk1_kunai": ([" I ", " C ", " L "], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "L": "minecraft:leather"}),
        "skana": ([" I ", " I ", " C "], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot"}),
        "mk1_bo": (["  I", " S ", "I  "], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}),
        "khvostov_7g_02": (["ICC", "RGP", "  W"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "R": "minecraft:redstone", "G": "minecraft:gunpowder", "P": "minecraft:piston", "W": "minecraft:oak_planks"}),
        "ded_acumen": (["IIC", "PGW", "  W"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "P": "minecraft:flint", "G": "minecraft:gunpowder", "W": "minecraft:oak_planks"}),
        "marshal_a0": (["CCC", "IGR", "  W"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "G": "minecraft:gunpowder", "R": "minecraft:redstone", "W": "minecraft:spruce_planks"}),
        "mk1_strun": (["ICC", "FGW", "  L"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "F": "minecraft:flint", "G": "minecraft:gunpowder", "W": "minecraft:oak_planks", "L": "minecraft:leather"}),
    }
    for wid, (pat, keys) in starter_recipes.items():
        (DATA / f"recipe/{wid}.json").write_text(json.dumps({
            "type": "minecraft:crafting_shaped",
            "category": "equipment",
            "pattern": pat,
            "key": {k: {"item": v} for k, v in keys.items()},
            "result": {"id": f"destiny2mc:{wid}", "count": 1}
        }, indent=2) + "\n")

    # Generic Armor Sets #1-#7 Zero-Netherite Crafting Recipes
    armor_set_recipes = [
        (["scavengers_hood", "patched_field_vest", "drifters_cargo_pants", "worn_frontier_boots"], "minecraft:leather", "minecraft:copper_ingot"),
        (["militia_visor", "riveted_chestplate", "tactical_greaves", "ironshod_sabatons"], "minecraft:iron_ingot", "minecraft:copper_ingot"),
        (["outrider_cowl", "transference_cuirass", "agile_tassets", "mag_lev_greaves"], "minecraft:iron_ingot", "minecraft:amethyst_shard"),
        (["knight_errant_helm", "vanguard_field_plate", "knight_errant_cuisses", "tread_of_the_pilgrim"], "minecraft:iron_ingot", "destiny2mc:ether_induction_coil"),
        (["solaris_welder_rig", "coolant_jacket", "insulated_waders", "deck_boss_stompers"], "minecraft:copper_ingot", "destiny2mc:fieldron_cell"),
        (["iron_companion_helm", "iron_companion_plate", "iron_companion_greaves", "iron_companion_boots"], "minecraft:diamond", "destiny2mc:breech_seal"),
        (["orokin_ducat_crown", "gilded_aegis_cuirass", "filigree_leg_guards", "lua_striders"], "minecraft:gold_ingot", "destiny2mc:fieldron_cell"),
    ]
    patterns = [
        ["MMM", "M A"],
        ["M M", "MAM", "MMM"],
        ["MMM", "M M", "A A"],
        ["M M", "A A"],
    ]
    for pieces_list, mat_m, mat_a in armor_set_recipes:
        for piece_id, pat in zip(pieces_list, patterns):
            (DATA / f"recipe/{piece_id}.json").write_text(json.dumps({
                "type": "minecraft:crafting_shaped",
                "category": "equipment",
                "pattern": pat,
                "key": {"M": {"item": mat_m}, "A": {"item": mat_a}},
                "result": {"id": f"destiny2mc:{piece_id}", "count": 1}
            }, indent=2) + "\n")

    # Gunsmith Blueprints for all non-Exotic Faction & SIVA Splice Destiny firearms + Destiny Melees
    faction_salvage = {
        "fallen": "destiny2mc:ether_induction_coil",
        "hive": "destiny2mc:runed_marrow",
        "vex": "destiny2mc:conduit_lens",
        "cabal": "destiny2mc:breech_seal",
        "taken": "destiny2mc:inversion_knot",
        "scorn": "destiny2mc:dark_ether_bellows",
        "dread": "destiny2mc:resonant_tine",
        "corpus": "destiny2mc:fieldron_cell",
    }
    siva_ids = {"genesis_chain", "chaos_dogma", "quantiplasm", "ex_machina", "steel_medulla"}
    for spec in NEW_DESTINY_WEAPONS:
        if spec["exotic"] or spec["id"] in starter_recipes:
            continue
        wid = spec["id"]
        if wid in siva_ids:
            costs = [
                {"item": "destiny2mc:siva_particulate", "count": 12},
                {"item": "destiny2mc:dormant_siva_cluster", "count": 1},
                {"item": "destiny2mc:ether_induction_coil", "count": 6},
            ]
        else:
            costs = [
                {"item": "minecraft:iron_ingot", "count": 10},
                {"item": "destiny2mc:foundry_calibration_data", "count": 1},
                {"item": faction_salvage[spec["faction"]], "count": 6},
            ]
        (DATA / f"recipe/gunsmith/{wid}.json").write_text(json.dumps({
            "type": "destiny2mc:gunsmith",
            "result": f"destiny2mc:{wid}",
            "costs": costs,
        }, indent=2) + "\n")

    # Crafting recipes for Etheric Arc Spear & Dreadfang (non-Exotic Faction Melees)
    (DATA / "recipe/etheric_arc_spear.json").write_text(json.dumps({
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["  A", " I ", "E  "],
        "key": {"A": {"item": "minecraft:amethyst_shard"}, "I": {"item": "minecraft:iron_ingot"}, "E": {"item": "destiny2mc:ether_induction_coil"}},
        "result": {"id": "destiny2mc:etheric_arc_spear", "count": 1}
    }, indent=2) + "\n")
    (DATA / "recipe/dreadfang.json").write_text(json.dumps({
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": [" K ", " K ", " D "],
        "key": {"K": {"item": "destiny2mc:inversion_knot"}, "D": {"item": "minecraft:diamond"}},
        "result": {"id": "destiny2mc:dreadfang", "count": 1}
    }, indent=2) + "\n")

    # Tenno Foundry Blueprints for non-Exotic Warframe additions (dera, amprex, stropha, plague_kripath)
    foundry_adds = {
        "dera": [("minecraft:copper_ingot", 8), ("destiny2mc:fieldron_cell", 4), ("minecraft:quartz", 4)],
        "amprex": [("minecraft:gold_ingot", 6), ("destiny2mc:fieldron_cell", 6), ("minecraft:amethyst_shard", 6)],
        "stropha": [("minecraft:diamond", 2), ("destiny2mc:fieldron_cell", 6), ("destiny2mc:foundry_calibration_data", 1)],
        "plague_kripath": [("destiny2mc:siva_particulate", 12), ("destiny2mc:dormant_siva_cluster", 1), ("destiny2mc:runed_marrow", 4)],
    }
    for wid, mats in foundry_adds.items():
        (DATA / f"recipe/tenno_foundry/{wid}.json").write_text(json.dumps({
            "type": "destiny2mc:tenno_foundry",
            "result": f"destiny2mc:{wid}",
            "materials": [{"item": it, "count": ct} for it, ct in mats],
        }, indent=2) + "\n")

    # 100% Complete en_us.json Localization
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text())

    # Progression items & Cryptarch Decoder
    lang.update({
        "item.destiny2mc.foundry_calibration_data": "Foundry Calibration Data",
        "item.destiny2mc.telemetry_core": "Weapon Telemetry Core",
        "item.destiny2mc.polarization_core": "Polarization Core (Forma)",
        "item.destiny2mc.maintenance_kit": "Field Maintenance Kit",
        "item.destiny2mc.void_trace": "Void Trace",
        "item.destiny2mc.energy_orb": "Orb of Power",
        "item.destiny2mc.primary_ammo": "Primary Ammo Brick",
        "item.destiny2mc.faction_bio_gel": "Faction Bio-Gel",
        "item.destiny2mc.munition_core": "Pressurized Munition Core",
        "item.destiny2mc.uncommon_engram": "Uncommon Engram",
        "item.destiny2mc.rare_engram": "Rare Engram",
        "item.destiny2mc.legendary_engram": "Legendary Engram",
        "item.destiny2mc.siva_particulate": "SIVA Particulate",
        "item.destiny2mc.dormant_siva_cluster": "Dormant SIVA Cluster",
        "block.destiny2mc.cryptarch_decoder": "Cryptarch Engram Decoder",
        "item.destiny2mc.cryptarch_decoder": "Cryptarch Engram Decoder",
        "item.destiny2mc.etheric_arc_spear": "Etheric Arc Spear",
        "item.destiny2mc.dreadfang": "Dreadfang",
        "item.destiny2mc.the_lament": "The Lament",
        "item.destiny2mc.young_wolfs_howl": "Young Wolf's Howl [SIVA-Spliced]",
    })

    for spec in NEW_DESTINY_WEAPONS:
        lang[f"item.destiny2mc.{spec['id']}"] = spec["name"]

    for wid, label in [
        ("mk1_paris", "MK1-Paris"), ("mk1_kunai", "MK1-Kunai"), ("mk1_strun", "MK1-Strun"),
        ("dera", "Dera"), ("amprex", "Amprex"), ("nataruk", "Nataruk"),
        ("phantasma_prime", "Phantasma Prime"), ("epitaph_prime", "Epitaph Prime"),
        ("skana", "Skana"), ("mk1_bo", "MK1-Bo"), ("stropha", "Stropha"),
        ("plague_kripath", "Plague-Kripath [SIVA Zaw]"), ("xoris", "Xoris"),
    ]:
        lang[f"item.destiny2mc.{wid}"] = label

    # All 60 Armor Pieces from ArmorPiece.java
    import re
    ap_src = (JAVA / "com/jax/destiny2mc/armor/ArmorPiece.java").read_text()
    for enum_id, disp_name in re.findall(r'^\s+([A-Z0-9_]+)\("([^"]+)",\s*Suit\.', ap_src, flags=re.MULTILINE):
        lang[f"item.destiny2mc.{enum_id.lower()}"] = disp_name

    lang_path.write_text(json.dumps(dict(sorted(lang.items())), indent=2, ensure_ascii=False) + "\n")
    print(f"[Recipes & Lang] Wrote all 8.0 Zero-Netherite recipes and {len(lang)} en_us.json entries.")


if __name__ == "__main__":
    build_all_armor()
    build_destiny_firearms()
    build_tenno_firearms()
    build_melee_blades()
    build_progression_items_and_glyphs()
    build_recipes_and_lang()
