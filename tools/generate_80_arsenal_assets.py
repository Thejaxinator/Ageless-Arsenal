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
    a80 = load_module("armor80_unique", REPO / "tools/armor80_unique.py")
    a80.populate_unique_80_armor(shapes_mod)
    art_mod.colors.update(a80.NEW_PALETTES)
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

    w80 = load_module("weapons80_unique", REPO / "tools/weapons80_unique.py")
    for spec in NEW_DESTINY_WEAPONS:
        wid = spec["id"]
        fit_row = w80.export_weapon_80(w70, spec, ASSETS, REPO / "blockbench")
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
    t80 = load_module("tenno80_unique", REPO / "tools/tenno80_unique.py")
    t80.build_tenno_firearms_80(tr, REPO)
    print("[Warframe Firearms] Generated 8 unique Tenno firearm 3D model rigs & atlases.")


def build_melee_blades():
    blades = load_module("build_tenno_blades", REPO / "tools/build_tenno_blades.py")
    t80 = load_module("tenno80_unique", REPO / "tools/tenno80_unique.py")
    t80.build_melee_blades_80(blades, ASSETS)
    print("[Melee Blades] Generated 9 unique 3D melee blade models & calibrated transforms.")


def build_progression_items_and_glyphs():
    custom_art = load_module("generate_80_custom_art", REPO / "tools/generate_80_custom_art.py")
    custom_art.main()
    (ASSETS / "blockstates").mkdir(parents=True, exist_ok=True)
    (ASSETS / "blockstates/cryptarch_decoder.json").write_text(json.dumps({
        "variants": {"": {"model": "destiny2mc:block/cryptarch_decoder"}}
    }, indent=2) + "\n")
    (ASSETS / "models/item/cryptarch_decoder.json").write_text(json.dumps({
        "parent": "destiny2mc:block/cryptarch_decoder"
    }, indent=2) + "\n")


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
        (["outrider_cowl", "transference_cuirass", "agile_tassets", "mag_latch_spurs"], "minecraft:iron_ingot", "minecraft:amethyst_shard"),
        (["knight_errant_helm", "vanguard_field_plate", "rangers_braced_legs", "pathfinder_boots"], "minecraft:iron_ingot", "destiny2mc:ether_induction_coil"),
        (["solaris_rebreather", "coolant_exo_harness", "rig_jockey_trousers", "magnetic_workboots"], "minecraft:copper_ingot", "destiny2mc:fieldron_cell"),
        (["iron_companion_helm", "iron_companion_vestments", "ironbreed_greaves", "wolfswood_boots"], "minecraft:diamond", "destiny2mc:breech_seal"),
        (["dex_vanguard_neuroptics", "orokin_alloy_carapace", "gilded_cuisses", "prime_parkour_greaves"], "minecraft:gold_ingot", "destiny2mc:fieldron_cell"),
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
