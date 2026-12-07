#!/usr/bin/env python3
"""
Ageless Arsenal 8.0 — Marathon (Tau Ceti IV Runner Arsenal) Complete Asset, Model,
Manifest, Chip Perk Pool, Zero-Netherite Blueprint & Fit Table Generator.

Generates all 16 Pass-4 True-Gray High-Detail 3D Weapon Sculpts (zero floating geometry
in both rest pose and GunMechanism animated fire/reload poses):
  - 4 Rare:       ce_tactical_sidearm, overrun_ar, copperhead_rf, misriah_2442
  - 11 Legendary: m77_assault_rifle, impact_har, bully_smg, magnum_mc,
                  wstr_combat_shotgun, repeater_hpr, longshot, conquest_lmg,
                  stryder_m1t, v00_zeus_rg, v85_circuit_breaker
  - 1 Exotic:     biotoxic_disinjector (sole continuous Corrosive Beam Exotic)

Verifies on every weapon:
  - True industrial Marathon cool/warm gray palettes (NEVER crushed pure-black textures)
  - Strict Minecraft 1.21.1 legal element rotation angles {-45, -22.5, 0, 22.5, 45}
  - Strict [-16, 32] block-space bounds on every element
  - Non-empty {body, action, load} groups & {grip, support, loader} contacts
  - Exact 3D OBB Separating-Axis connectivity:
      * body   = 1 connected 3D component (zero floating body/sight cubes)
      * action = 1 connected 3D component touching body at rest AND at full stroke/charge
      * load   = 1 connected 3D component touching body at rest AND (for BREAK/GATE/PORT) at full reload open
  - 100% unobstructed ADS sight tunnel via weapons70.verify_ray(sculpt)
  - Zero-Netherite Gunsmith Blueprints for the 15 non-Exotics & ZERO direct-craft recipes for the 1 Exotic
  - 114-entry SightFit.java & WeaponHandFit.java regeneration + en_us.json localization
"""
from __future__ import annotations

import base64
from copy import deepcopy
import importlib.util
import json
import math
import random
import re
import sys
import uuid
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

REPO = Path(__file__).resolve().parents[1]
RES = REPO / "src/main/resources"
ASSETS = RES / "assets/destiny2mc"
DATA = RES / "data/destiny2mc"
JAVA = REPO / "src/main/java"
BB_DIR = REPO / "blockbench"

DARK, PLATE, TRIM, STEEL, LIGHT, RUBBER, EDGE, MARK = range(8)
LEGAL_ANGLES = {-45, -45.0, -22.5, 0, 0.0, 22.5, 45, 45.0}


def load_module(name: str, path: Path):
    spec = importlib.util.spec_from_file_location(name, path)
    mod = importlib.util.module_from_spec(spec)
    sys.modules[name] = mod
    spec.loader.exec_module(mod)
    return mod


def hex_rgb(h: str) -> tuple[int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


def tint(c: tuple[int, int, int], delta: int) -> tuple[int, int, int]:
    return tuple(min(255, max(0, ch + delta)) for ch in c)


# ==============================================================================
# 1. AUTHORITATIVE 16 MARATHON WEAPON SPECS (4 Rare, 11 Legendary, 1 Beam Exotic)
# ==============================================================================
MARATHON_WEAPONS = [
    # --- 4 RARE BASIC WORKHORSES ---
    dict(
        id="ce_tactical_sidearm",
        name="CE Tactical Sidearm",
        frame="Rare CyberAcme Suppressed Light Pistol",
        archetype=1, element=0, exotic=False, special=False,
        magazine=18, reload=26, damage=4.4, precision=1.60,
        range=42, zoom=0.86, kick=1.45, automatic=False, rpm=300, cadence=4, burst=1, pellets=1,
        hip_spread=0.85, ads_spread=0.06,
        trait="Ghost Barrel [Acoustic Zero]",
        description="Zero-acoustic suppressed signature; rapid follow-up taps tighten recoil and spread.",
        sculpt=("slab", 18, "open", "SLIDE", "CELL"),
        colors=("#363d4a", "#525b6d", "#c8ced9", "#d6dce6", "#f2f84a", "#3d4452", "#6e788c", "#f4f6fa"),
        pools=[[701, 702, 703, 706], [713, 714, 715, 712], [801, 802, 807, 809], [905, 907, 910, 912]],
        costs=[("minecraft:iron_ingot", 8), ("minecraft:copper_ingot", 8), ("destiny2mc:ether_induction_coil", 4)],
    ),
    dict(
        id="overrun_ar",
        name="Overrun AR",
        frame="Rare MIDA Adaptive Light Assault Rifle",
        archetype=0, element=0, exotic=False, special=False,
        magazine=24, reload=32, damage=3.05, precision=1.50,
        range=56, zoom=0.82, kick=1.25, automatic=True, rpm=720, cadence=2, burst=1, pellets=1,
        hip_spread=1.05, ads_spread=0.08,
        trait="Adaptive Mag [Hold R]",
        description="Hold [R] toggles 720 RPM Full-Auto and 3-Round Burst; body hits boost precision crit +14%.",
        sculpt=("bullpup", 27, "reflex", "BOLT", "CELL"),
        colors=("#383f4c", "#5e6778", "#4562f7", "#9aa4b5", "#ff4a4a", "#3d4452", "#758094", "#f0f3f8"),
        pools=[[702, 703, 704, 706], [712, 713, 714, 715], [801, 802, 804, 807], [902, 905, 909, 911]],
        costs=[("minecraft:iron_ingot", 9), ("minecraft:copper_ingot", 8), ("destiny2mc:ether_induction_coil", 4)],
    ),
    dict(
        id="copperhead_rf",
        name="Copperhead RF",
        frame="Rare CyberAcme Rapid-Fire Bullpup SMG",
        archetype=0, element=0, exotic=False, special=False,
        magazine=30, reload=30, damage=2.65, precision=1.45,
        range=34, zoom=0.86, kick=1.18, automatic=True, rpm=900, cadence=2, burst=1, pellets=1,
        hip_spread=1.20, ads_spread=0.11,
        trait="Triple Barrel [Hold R]",
        description="Hold [R] toggles 900 RPM rapid stream and 3-projectile horizontal fan volley.",
        sculpt=("compact", 24, "reflex", "BOLT", "CELL"),
        colors=("#373d4a", "#586173", "#e62e90", "#9ca6b8", "#ff47a6", "#3e4554", "#2d62f5", "#f0f3f8"),
        pools=[[702, 704, 706, 703], [712, 714, 715, 716], [802, 804, 806, 809], [902, 905, 907, 908]],
        costs=[("minecraft:iron_ingot", 8), ("minecraft:copper_ingot", 10), ("destiny2mc:fieldron_cell", 4)],
    ),
    dict(
        id="misriah_2442",
        name="Misriah 2442",
        frame="Rare Traxus Tactical MIPS Pump Shotgun",
        archetype=3, element=0, exotic=False, special=True,
        magazine=5, reload=42, damage=2.45, precision=1.15,
        range=24, zoom=0.88, kick=3.35, automatic=False, rpm=68, cadence=17, burst=1, pellets=8,
        hip_spread=2.20, ads_spread=1.35,
        trait="Full-Auto Selector [Hold R]",
        description="Hold [R] toggles 68 RPM tight-choke pump action and 120 RPM full-auto slam-fire.",
        sculpt=("cluster", 27, "open", "PUMP", "GATE"),
        colors=("#363c48", "#2f68e8", "#566073", "#9ea8b8", "#f04444", "#2b5dd1", "#5e98fa", "#eef2f8"),
        pools=[[701, 703, 705, 706], [711, 712, 714, 715], [802, 803, 809, 810], [902, 905, 907, 912]],
        costs=[("minecraft:iron_ingot", 10), ("minecraft:copper_ingot", 8), ("destiny2mc:breech_seal", 4)],
    ),

    # --- 11 LEGENDARY RUNNER SPECIALISTS ---
    dict(
        id="m77_assault_rifle",
        name="M77 Assault Rifle",
        frame="Legendary Traxus Dual-Optic Bullpup Rifle",
        archetype=0, element=0, exotic=False, special=False,
        magazine=24, reload=34, damage=3.85, precision=1.58,
        range=64, zoom=0.80, kick=1.32, automatic=True, rpm=540, cadence=3, burst=1, pellets=1,
        hip_spread=0.95, ads_spread=0.06,
        trait="Interval Mag & Flip-Scope [Hold R]",
        description="Hold [R] flips 2.4x scope (360 RPM, +28% dmg); precision hits stack Interval damage up to 4x.",
        sculpt=("bullpup", 28, "reflex", "BOLT", "CELL"),
        colors=("#373d48", "#5b6475", "#eb4e2e", "#9ca6b8", "#92e82c", "#404756", "#f5d72c", "#eff2f7"),
        pools=[[701, 703, 705, 706], [711, 712, 713, 715], [801, 803, 805, 808], [901, 903, 909, 911]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:ether_induction_coil", 6)],
    ),
    dict(
        id="impact_har",
        name="Impact H-AR",
        frame="Legendary Traxus Heavy Bullpup Assault Rifle",
        archetype=0, element=1, exotic=False, special=False,
        magazine=18, reload=36, damage=4.95, precision=1.55,
        range=74, zoom=0.78, kick=1.65, automatic=True, rpm=360, cadence=4, burst=1, pellets=1,
        hip_spread=1.00, ads_spread=0.07,
        trait="Stopping Mag",
        description="Heavy 360 RPM ballistic slugs stagger targets; every 4th hit triggers a scorching thermal overload blast.",
        sculpt=("bullpup", 28, "reflex", "BOLT", "CELL"),
        colors=("#373d49", "#e62c92", "#576073", "#9ca6b8", "#ff702b", "#3e4554", "#707a8c", "#f2f4f8"),
        pools=[[701, 702, 704, 705], [711, 712, 713, 716], [801, 804, 806, 808], [903, 908, 909, 911]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:breech_seal", 6)],
    ),
    dict(
        id="bully_smg",
        name="Bully SMG",
        frame="Legendary Traxus Heavy Ballistic SMG",
        archetype=0, element=0, exotic=False, special=False,
        magazine=23, reload=31, damage=3.45, precision=1.52,
        range=38, zoom=0.85, kick=1.35, automatic=True, rpm=540, cadence=2, burst=1, pellets=1,
        hip_spread=1.10, ads_spread=0.09,
        trait="Rodeo Mag [540 -> 780 RPM]",
        description="Heavy-caliber SMG whose cyclic rate accelerates from 540 to 780 RPM during sustained trigger hold.",
        sculpt=("compact", 24, "reflex", "BOLT", "CELL"),
        colors=("#3a384a", "#635f78", "#eb3d58", "#b2b8c7", "#ff7326", "#403e52", "#3566ff", "#f2f4f8"),
        pools=[[702, 703, 704, 706], [711, 712, 714, 715], [802, 804, 806, 807], [902, 905, 907, 908]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:breech_seal", 6)],
    ),
    dict(
        id="magnum_mc",
        name="Magnum MC",
        frame="Legendary Traxus Heavy Modular Pistol",
        archetype=1, element=0, exotic=False, special=False,
        magazine=12, reload=32, damage=7.4, precision=1.80,
        range=54, zoom=0.68, kick=2.95, automatic=False, rpm=150, cadence=8, burst=1, pellets=1,
        hip_spread=0.90, ads_spread=0.05,
        trait="Pistol Scope & Duelist Ward",
        description="1.45x precision pistol optic; landing precision hits replenishes stacking Absorption overshields.",
        sculpt=("slab", 19, "open", "SLIDE", "CELL"),
        colors=("#3c4250", "#b8c0cf", "#425ef5", "#667082", "#eb3b3b", "#444b59", "#808a9e", "#f4f6fa"),
        pools=[[701, 702, 705, 706], [711, 712, 714, 715], [801, 803, 805, 807], [901, 904, 908, 910]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:fieldron_cell", 6)],
    ),
    dict(
        id="wstr_combat_shotgun",
        name="WSTR Combat Shotgun",
        frame="Legendary M5 Double-Barrel Combat Shotgun",
        archetype=3, element=0, exotic=False, special=True,
        magazine=2, reload=32, damage=2.55, precision=1.20,
        range=20, zoom=0.88, kick=3.85, automatic=False, rpm=120, cadence=10, burst=1, pellets=9,
        hip_spread=2.85, ads_spread=1.75,
        trait="MIPS Slug Converter [Hold R]",
        description="Iconic break-action M5 sawed-off; Hold [R] toggles 9-pellet buckshot and high-crit 16.5-HP single MIPS slug.",
        sculpt=("cluster", 24, "open", "HAMMER", "BREAK"),
        colors=("#383e4a", "#edf0f6", "#e3323b", "#9ca6b8", "#ff4750", "#3e4452", "#5a6375", "#d8dee8"),
        pools=[[701, 703, 705, 706], [711, 714, 715, 716], [802, 803, 806, 809], [902, 906, 907, 908]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:breech_seal", 6)],
    ),
    dict(
        id="repeater_hpr",
        name="Repeater HPR",
        frame="Legendary Lever-Action Heavy Precision Rifle",
        archetype=2, element=0, exotic=False, special=False,
        magazine=9, reload=38, damage=8.6, precision=1.82,
        range=82, zoom=0.76, kick=2.65, automatic=False, rpm=100, cadence=12, burst=1, pellets=1,
        hip_spread=0.75, ads_spread=0.03,
        trait="Lever Overhaul Interface",
        description="Consecutive hits accelerate lever-action cycling speed up to 3x (100 -> 150 RPM).",
        sculpt=("lever", 31, "open", "LEVER", "GATE"),
        colors=("#383c47", "#686275", "#a4edc6", "#86adc9", "#ff4252", "#404452", "#2fd0e0", "#eaeff7"),
        pools=[[701, 703, 705, 706], [711, 712, 713, 714], [801, 803, 805, 808], [901, 904, 909, 911]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:fieldron_cell", 6)],
    ),
    dict(
        id="longshot",
        name="Longshot",
        frame="Legendary Semiauto MIPS Ballistic Sniper Rifle",
        archetype=2, element=0, exotic=False, special=True,
        magazine=4, reload=40, damage=14.4, precision=1.90,
        range=135, zoom=0.25, kick=3.75, automatic=False, rpm=72, cadence=16, burst=1, pellets=1,
        hip_spread=0.80, ads_spread=0.012,
        trait="Kingmaker Mag [4.0x Optic]",
        description="High-velocity piercing MIPS sniper; precision headshots stack fire-rate acceleration up to 3x (72 -> 115 RPM).",
        sculpt=("sniper", 34, "scope", "BOLT", "CELL"),
        colors=("#383e4a", "#5a6373", "#28d482", "#a8b0bf", "#48f5a4", "#3e4452", "#e4e8f0", "#747e91"),
        pools=[[701, 703, 705, 706], [711, 712, 714, 716], [801, 803, 805, 808], [901, 904, 910, 912]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:fieldron_cell", 6)],
    ),
    dict(
        id="conquest_lmg",
        name="Conquest LMG",
        frame="Legendary LP23 Ramping Belt-Fed Machine Gun",
        archetype=0, element=0, exotic=False, special=False,
        magazine=48, reload=48, damage=3.8, precision=1.52,
        range=76, zoom=0.80, kick=1.42, automatic=True, rpm=450, cadence=3, burst=1, pellets=1,
        hip_spread=1.25, ads_spread=0.09,
        trait="Infinity Belt & Foundation Bracing",
        description="Sustained fire ramps 450 -> 680 RPM; crouching halves recoil & spread, and kills feed 10 rounds into the belt.",
        sculpt=("heavy", 32, "open", "BOLT", "CELL"),
        colors=("#373d49", "#4ec9bb", "#656e80", "#848e9e", "#6af58f", "#3e4452", "#4d5666", "#f0f3f8"),
        pools=[[702, 703, 704, 705], [711, 712, 713, 716], [803, 804, 806, 808], [902, 903, 909, 911]],
        costs=[("minecraft:iron_ingot", 12), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:breech_seal", 6)],
    ),
    dict(
        id="stryder_m1t",
        name="Stryder M1T",
        frame="Legendary Bullpup Recon Precision Rifle",
        archetype=2, element=0, exotic=False, special=False,
        magazine=12, reload=33, damage=6.4, precision=1.78,
        range=96, zoom=0.68, kick=1.95, automatic=False, rpm=200, cadence=6, burst=1, pellets=1,
        hip_spread=0.70, ads_spread=0.025,
        trait="Vital Intel [ADS Recon Pulse]",
        description="Fine-tuned 200 RPM bullpup; aiming pulses 24-block recon outlines and deals +15% precision damage to tracked foes.",
        sculpt=("bullpup", 29, "reflex", "BOLT", "CELL"),
        colors=("#363c45", "#66946d", "#28998b", "#7c8691", "#3ef2cc", "#527858", "#4a525e", "#edf2ee"),
        pools=[[701, 702, 705, 706], [711, 712, 713, 714], [801, 805, 807, 808], [901, 904, 909, 911]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:fieldron_cell", 6)],
    ),
    dict(
        id="v00_zeus_rg",
        name="V00 ZEUS RG",
        frame="Legendary Anti-Materiel Twin-Rail Volt Railgun",
        archetype=5, element=2, exotic=False, special=True,
        magazine=5, reload=42, damage=16.2, precision=1.90,
        range=138, zoom=0.48, kick=3.55, automatic=False, rpm=66, cadence=18, burst=1, pellets=1,
        hip_spread=0.65, ads_spread=0.008,
        trait="Twin-Rail Auto-Discharge & Overclocked Gen",
        description="Charges twin coils (820ms) and auto-discharges a 4-target piercing Arc rail slug; precision kills detonate an Arc EMP.",
        sculpt=("rail", 33, "scope", "CHARGE", "CELL"),
        colors=("#3a414f", "#646d80", "#8f62fa", "#d8dee8", "#f5c21b", "#434a59", "#7d879c", "#f4f7fc"),
        pools=[[701, 703, 705, 706], [711, 712, 714, 716], [801, 803, 805, 808], [901, 904, 908, 911]],
        costs=[("minecraft:iron_ingot", 12), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:fieldron_cell", 6)],
    ),
    dict(
        id="v85_circuit_breaker",
        name="V85 Circuit Breaker",
        frame="Legendary 3-Stage Charged Heavy Volt Shotgun",
        archetype=3, element=2, exotic=False, special=True,
        magazine=6, reload=40, damage=2.50, precision=1.25,
        range=28, zoom=0.86, kick=3.45, automatic=False, rpm=90, cadence=13, burst=1, pellets=8,
        hip_spread=1.70, ads_spread=1.15,
        trait="Capacitor Choke & Overclocked Delimiter",
        description="Fixed 8-pellet Volt ring; hold fire to charge Stage 1 (1.40x), Stage 2 (1.85x + Jolt), and Stage 3 (2.35x + 3.6m EMP).",
        sculpt=("cluster", 26, "open", "CHARGE", "BREAK"),
        colors=("#373d4a", "#586173", "#8464ff", "#a0aab8", "#dcf8ff", "#3e4452", "#34dec9", "#eb3d3d"),
        pools=[[701, 702, 705, 706], [711, 712, 714, 716], [802, 803, 809, 810], [902, 905, 907, 912]],
        costs=[("minecraft:iron_ingot", 10), ("destiny2mc:foundry_calibration_data", 1), ("destiny2mc:ether_induction_coil", 6)],
    ),

    # --- 1 EXOTIC TAU CETI BEAM FLAGSHIP (100% Knockout Exotic Engrams ONLY — Zero Direct Recipes!) ---
    dict(
        id="biotoxic_disinjector",
        name="Biotoxic Disinjector",
        frame="Exotic Alien-Human Hybrid Hyphatic Beam Launcher",
        archetype=6, element=5, exotic=True, special=True,
        magazine=30, reload=36, damage=2.65, precision=1.40,
        range=48, zoom=0.82, kick=0.55, automatic=True, rpm=600, cadence=2, burst=1, pellets=1,
        hip_spread=0.35, ads_spread=0.03,
        trait="Hyphatic Dual-Injector [Hold R] & Symbiotic Hyphae",
        description="Self-recharging 30-Gel bio-sac; Hold [R] swaps 600 RPM Corrosive Beam and Bio-Grenade Mortar; R20 kills burst spores & heal.",
        sculpt=("trace", 27, "open", "CHARGE", "PORT"),
        colors=("#3e443a", "#ccb93b", "#667c33", "#47cedc", "#dff745", "#485044", "#9e9430", "#524c22"),
        pools=[[701, 702, 704, 706], [711, 712, 713, 716], [802, 804, 807, 810], [902, 903, 909, 911]],
        costs=None,
    ),
]


# ==============================================================================
# 2. PASS-4 ZERO-FLOAT TRUE-GRAY 3D SCULPTS (Workbench t=0 Muzzle -> t=24 Stock)
#    Every cube physically intersects its kinematic parent group in BOTH rest
#    pose and GunMechanism animated fire/reload poses.
# ==============================================================================

def sculpt_ce_tactical_sidearm(w):
    """CyberAcme CE Tactical Sidearm: matte-graphite frame, oversized ribbed light-grey rear slide block, yellow slotted muzzle."""
    b = w.body
    b("lower_frame", 7.85, 11.2, 2.25, 1.48, 12.6, PLATE, paint=True)
    b("frame_under_bevel", 7.05, 8.2, 1.96, 0.65, 7.6, EDGE)
    w.twin("ga_stencil_plate", 1.15, 7.92, 11.4, 0.14, 0.95, 4.4, MARK, paint=True)
    # Trigger guard & crisp trigger
    b("guard_front", 6.05, 5.8, 1.48, 2.55, 1.15, EDGE, -22.5)
    b("guard_bottom", 4.95, 9.2, 1.48, 0.68, 6.2, EDGE)
    b("trigger_blade", 6.75, 9.6, 0.44, 1.25, 0.78, STEEL)
    # Angled grip + backstrap + heel
    b("grip_core", 4.85, 15.6, 2.02, 4.55, 3.8, RUBBER, 22.5, paint=True)
    b("grip_backstrap", 5.05, 17.6, 1.68, 3.95, 0.95, EDGE, 22.5)
    b("grip_heel", 2.75, 16.9, 2.14, 0.88, 4.1, DARK, 22.5)
    w.twin("grip_seam_line", 1.04, 4.95, 15.5, 0.12, 3.4, 0.42, STEEL, 22.5)
    # Barrel & iconic bright yellow cross-slotted muzzle compensator
    b("suppressed_barrel_core", 9.05, 4.2, 1.32, 1.32, 7.6, STEEL)
    b("yellow_muzzle_v", 9.05, 0.85, 1.66, 1.96, 1.25, LIGHT, glow=True)
    b("yellow_muzzle_h", 9.05, 0.85, 1.98, 1.26, 1.25, LIGHT, glow=True)
    b("muzzle_bore", 9.05, 0.20, 0.68, 0.68, 0.36, DARK)
    # Action: two-tone dark slate front slide + oversized ribbed light-grey rear block
    b("front_slide_hood", 9.25, 6.9, 2.46, 2.05, 8.4, DARK, g="action", paint=True)
    w.twin("front_slide_serration", 1.25, 9.25, 7.6, 0.12, 1.18, 4.2, EDGE, g="action")
    b("rear_ribbed_block", 9.05, 15.8, 2.34, 1.98, 10.0, TRIM, g="action", paint=True)
    for rt in (12.2, 13.8, 15.4, 17.0, 18.6):
        w.twin("rear_slide_rib", 1.19, 9.05, rt, 0.14, 1.65, 0.65, STEEL, g="action")
    b("rear_slide_cap", 9.05, 20.9, 2.18, 1.82, 0.95, STEEL, g="action")
    # Load: grip magazine + steel floorplate
    b("mag_body", 4.15, 15.9, 1.48, 3.95, 2.8, EDGE, 22.5, g="load", paint=True)
    b("mag_baseplate", 2.22, 16.75, 1.82, 0.68, 3.4, STEEL, 22.5, g="load")
    w.contact["grip"] = (0, 5.4, 15.6)
    w.contact["support"] = (0, 4.9, 14.8)
    w.contact["loader"] = (0, 3.2, 16.2)


def sculpt_overrun_ar(w):
    """Overrun AR: two-tone cool graphite & gunmetal bullpup, vented barrel shroud, blue bolt lug, red front post, white '11' mag."""
    b = w.body
    b("upper_spine", 9.35, 14.2, 2.22, 1.48, 13.8, PLATE, paint=True)
    b("upper_bevel", 10.12, 16.2, 1.72, 0.42, 8.4, EDGE)
    b("lower_receiver", 7.82, 13.8, 2.12, 1.78, 12.6, DARK, paint=True)
    w.twin("bullpup_cheek_plate", 1.10, 8.62, 17.4, 0.16, 1.48, 5.8, EDGE, paint=True)
    w.twin("mida_stencil", 1.14, 9.35, 16.8, 0.12, 0.75, 1.4, MARK)
    # Vented gunmetal forward barrel shroud + flush-embedded red front sight bar
    b("barrel_shroud_main", 8.72, 5.2, 2.22, 2.24, 7.2, EDGE, paint=True)
    b("shroud_top_deck", 9.92, 5.4, 1.78, 0.42, 6.8, PLATE)
    for vt in (3.0, 4.6, 6.2):
        w.twin("shroud_vent_port", 1.14, 8.45, vt, 0.22, 1.05, 0.95, DARK)
    b("barrel_muzzle", 8.72, 1.0, 1.22, 1.22, 2.0, STEEL)
    b("muzzle_crown", 8.72, 0.12, 1.48, 1.48, 0.52, DARK)
    b("red_front_post", 10.50, 2.4, 0.86, 1.05, 0.95, LIGHT, glow=True)
    # Fore-block, pistol grip, buttstock
    b("under_foreblock", 6.25, 9.6, 2.34, 2.35, 3.8, DARK, paint=True)
    w.twin("foreblock_trim", 1.19, 6.35, 9.6, 0.14, 1.35, 2.4, EDGE)
    b("trigger_guard", 6.55, 12.4, 1.26, 1.45, 2.2, EDGE)
    b("rear_buttstock", 7.65, 21.6, 2.16, 4.45, 2.6, DARK)
    b("butt_pad_rib", 7.65, 23.0, 2.02, 4.25, 0.60, RUBBER)
    b("butt_bridge", 8.95, 20.0, 2.02, 1.95, 2.2, PLATE)
    w.handle(14.4, 5.45, RUBBER)
    w.fore(9.4, 6.25, DARK)
    # Action: steel bolt carrier + bright cobalt-blue charging lug
    b("bolt_carrier", 9.22, 13.6, 2.42, 0.85, 3.6, STEEL, g="action")
    w.twin("blue_charging_lug", 1.32, 9.28, 13.2, 0.44, 0.58, 1.45, TRIM, g="action", glow=True)
    # Load: crisp white '11' rear bullpup magazine
    b("white_bullpup_mag", 5.55, 18.8, 1.76, 3.55, 2.95, MARK, g="load", paint=True)
    b("bullpup_mag_floor", 3.65, 18.8, 1.88, 0.65, 3.10, DARK, g="load")
    b("mag_blue_latch", 5.35, 20.3, 1.05, 0.82, 0.55, TRIM, g="load")
    w.contact["loader"] = (0, 5.2, 18.8)


def sculpt_copperhead_rf(w):
    """Copperhead RF: slate-graphite bullpup SMG, hot-pink + cobalt-blue checkered 'KP' band, angled cobalt mag, forward grip."""
    b = w.body
    b("rear_chassis", 8.35, 17.4, 2.22, 2.68, 7.0, PLATE, paint=True)
    b("rear_top_bevel", 9.78, 17.4, 1.82, 0.42, 5.8, STEEL)
    w.twin("rear_vent_louvers", 1.13, 8.55, 18.0, 0.16, 0.85, 3.0, STEEL)
    w.twin("zero_stencil", 1.13, 8.35, 15.4, 0.14, 0.98, 1.1, MARK)
    # Iconic hot-pink & cobalt-blue 'KP' midsection blocks + continuous lower spine
    b("mid_pink_collar", 8.75, 8.8, 2.36, 1.92, 3.0, TRIM, paint=True)
    b("mid_check_band", 8.92, 11.4, 2.40, 1.78, 2.8, MARK, paint=True)
    b("mid_cobalt_kp", 8.75, 13.6, 2.36, 1.92, 2.4, EDGE, paint=True)
    b("mid_lower_frame", 7.35, 11.0, 2.16, 1.45, 10.6, DARK)
    # Forward shroud, striped compensator muzzle, angled foregrip, buttpad
    b("front_shroud", 8.82, 5.4, 2.26, 2.15, 4.2, PLATE, paint=True)
    b("front_shroud_keel", 7.45, 5.8, 2.00, 0.92, 3.0, DARK)
    b("striped_compensator", 8.82, 2.4, 1.48, 1.48, 2.3, EDGE, paint=True)
    b("muzzle_tip", 8.82, 1.0, 1.14, 1.14, 1.0, DARK)
    b("pink_front_post", 10.30, 4.8, 0.88, 1.15, 0.95, LIGHT, glow=True)
    b("angled_foregrip", 5.85, 4.8, 1.62, 3.55, 1.78, RUBBER, -22.5, paint=True)
    b("buttstock_pad", 7.45, 21.6, 2.26, 4.65, 2.1, DARK)
    b("butt_lower_bar", 6.35, 20.2, 1.82, 2.05, 3.2, STEEL)
    b("butt_steel_trim", 7.45, 22.75, 2.02, 4.15, 0.55, STEEL)
    w.handle(11.8, 5.15, RUBBER)
    w.contact["support"] = (0, 5.6, 4.8)
    # Action: high-speed steel bolt slide
    b("bolt_slide", 9.22, 11.4, 2.52, 0.76, 2.8, STEEL, g="action")
    # Load: angled cobalt-blue bullpup magazine
    b("cobalt_bullpup_mag", 5.35, 16.4, 1.76, 3.85, 2.65, EDGE, 22.5, g="load", paint=True)
    b("mag_dark_band", 5.05, 16.5, 1.86, 0.95, 2.75, DARK, 22.5, g="load")
    w.contact["loader"] = (0, 5.0, 16.4)


def sculpt_misriah_2442(w):
    """Misriah 2442: cobalt-blue receiver & stock, light-steel collar, slate-graphite rectangular barrel shroud, red pump latch."""
    b = w.body
    # Cobalt-blue receiver & angled stock
    b("receiver_cobalt", 8.55, 13.6, 2.32, 2.48, 6.4, PLATE, paint=True)
    b("receiver_sky_crest", 9.85, 13.4, 2.10, 0.52, 5.2, EDGE)
    w.twin("rg_stencil", 1.18, 8.62, 14.2, 0.14, 0.98, 2.0, DARK)
    b("stock_slope", 7.15, 18.6, 1.92, 1.92, 6.2, PLATE, -22.5, paint=True)
    w.twin("stock_844_mark", 0.98, 7.15, 18.6, 0.12, 0.65, 2.2, MARK, -22.5)
    b("stock_butt_dark", 6.05, 21.8, 2.16, 3.75, 2.3, DARK)
    b("stock_pad_slate", 6.05, 23.05, 2.02, 3.45, 0.55, TRIM)
    b("trigger_guard", 6.85, 13.2, 1.35, 1.48, 2.2, TRIM)
    # Light-steel barrel collar + slate-graphite rectangular barrel shroud + under-tube
    b("barrel_steel_collar", 8.92, 9.4, 2.26, 2.18, 3.4, STEEL)
    b("barrel_shroud_slate", 9.02, 4.6, 2.26, 2.18, 7.2, TRIM, paint=True)
    b("barrel_top_rib", 10.18, 4.8, 1.58, 0.34, 6.8, DARK)
    w.twin("shroud_vent_slot", 1.15, 9.02, 4.4, 0.14, 0.65, 4.4, DARK)
    b("barrel_muzzle_crown", 9.08, 0.55, 1.42, 1.42, 1.25, STEEL)
    b("muzzle_bore", 9.08, -0.02, 0.92, 0.92, 0.24, DARK)
    b("under_shell_tube", 7.62, 5.4, 1.26, 1.26, 8.8, STEEL)
    w.handle(15.2, 5.55, RUBBER)
    # Action: ribbed dark-slate pump forend + crimson pump release latch
    b("pump_forend", 7.22, 6.4, 2.56, 1.72, 5.2, DARK, g="action", paint=True)
    b("pump_red_latch", 6.32, 6.6, 1.62, 0.65, 2.1, LIGHT, g="action", glow=True)
    w.contact["support"] = (0, 6.9, 6.4)
    # Load: MIPS red shell loading gate
    w.box("mips_loading_gate", 1.16, 7.95, 13.2, 0.26, 1.05, 2.35, LIGHT, g="load")
    w.contact["loader"] = (1.20, 7.95, 13.2)


def sculpt_m77_assault_rifle(w):
    """M77 Assault Rifle: cool mid-graphite bullpup, oversized triangular lower grip loop, red-orange tabs, yellow cap, lime-green '11' mag."""
    b = w.body
    b("upper_receiver", 9.10, 14.0, 2.22, 1.98, 14.0, PLATE, paint=True)
    b("upper_rail_strip", 10.18, 15.2, 1.62, 0.34, 10.2, STEEL)
    b("red_mid_collar", 9.10, 10.0, 2.34, 1.48, 2.6, TRIM, paint=True)
    b("red_rear_tab", 8.82, 18.4, 2.32, 0.72, 2.2, TRIM)
    b("yellow_top_cap", 10.32, 14.8, 1.70, 0.46, 2.2, EDGE)
    w.twin("x_stencil_mark", 1.13, 9.20, 16.6, 0.12, 0.88, 0.95, MARK)
    # Signature oversized triangular lower grip loop + green clip + red trigger
    b("front_loop_grip", 6.35, 8.8, 1.75, 4.15, 1.55, RUBBER, -22.5, paint=True)
    b("rear_loop_grip", 6.45, 13.6, 1.75, 4.05, 1.55, RUBBER, 22.5, paint=True)
    b("loop_bottom_strut", 4.25, 11.2, 1.56, 0.98, 5.8, STEEL)
    b("loop_lime_clip", 4.65, 8.4, 1.68, 0.75, 0.95, LIGHT, glow=True)
    b("red_trigger", 7.82, 12.2, 0.58, 1.18, 0.72, TRIM)
    # Ribbed forward barrel shroud + buttstock
    b("ribbed_shroud", 8.82, 5.4, 2.16, 1.94, 6.2, DARK, paint=True)
    b("shroud_top_bar", 9.88, 5.2, 1.66, 0.42, 5.4, STEEL)
    b("barrel_front_sleeve", 8.82, 1.5, 1.66, 1.56, 2.7, DARK)
    b("muzzle_steel_crown", 8.82, 0.15, 1.22, 1.22, 0.70, STEEL)
    b("rear_stock_block", 7.55, 21.7, 2.16, 4.75, 2.4, DARK)
    b("stock_butt_pad", 7.55, 23.05, 2.02, 4.45, 0.60, RUBBER)
    w.twin("stock_steel_stripe", 1.10, 7.55, 21.7, 0.12, 3.1, 1.2, STEEL)
    w.contact["grip"] = (0, 6.0, 13.6)
    w.contact["support"] = (0, 6.0, 8.8)
    # Action: reciprocating red-orange bolt carrier
    b("bolt_red_orange", 9.20, 11.8, 2.48, 0.88, 3.0, TRIM, g="action")
    # Load: bright lime-green '11' bullpup magazine
    b("lime_bullpup_mag", 6.65, 18.2, 1.76, 3.65, 2.85, LIGHT, g="load", paint=True, glow=True)
    b("lime_mag_floor", 4.65, 18.2, 1.86, 0.68, 2.95, DARK, g="load")
    w.contact["loader"] = (0, 6.2, 18.2)


def sculpt_impact_har(w):
    """Impact H-AR: cool graphite rear ('8A') + hot-magenta ('HC') front frame, orange trigger, gunmetal stepped heavy muzzle."""
    b = w.body
    b("rear_graphite_chassis", 8.35, 17.2, 2.50, 3.10, 8.8, TRIM, paint=True)
    b("rear_upper_rail", 10.02, 17.6, 1.98, 0.42, 7.2, EDGE)
    w.twin("eight_a_stencil", 1.26, 7.75, 18.2, 0.14, 0.98, 2.0, MARK)
    b("butt_pad", 7.75, 22.1, 2.45, 4.55, 1.6, DARK)
    # Hot-magenta front upper & vertical fore-drop
    b("magenta_front_upper", 8.92, 9.4, 2.60, 2.38, 7.4, PLATE, paint=True)
    w.twin("hc_stencil", 1.32, 9.00, 9.0, 0.14, 1.08, 3.2, MARK)
    b("magenta_fore_drop", 6.25, 10.2, 2.20, 3.45, 2.4, PLATE, paint=True)
    b("fore_drop_cap", 4.35, 10.2, 2.30, 0.62, 2.5, DARK)
    b("orange_trigger", 7.35, 12.5, 0.60, 1.30, 0.85, LIGHT, glow=True)
    b("lower_guard_bar", 4.55, 12.2, 1.60, 0.88, 3.8, EDGE)
    # Gunmetal stepped heavy shroud & muzzle
    b("heavy_shroud", 8.92, 3.8, 2.45, 2.32, 4.6, EDGE, paint=True)
    w.twin("shroud_vent_cut", 1.24, 8.92, 3.6, 0.16, 1.08, 2.8, DARK)
    b("heavy_muzzle_step", 8.92, 1.0, 1.58, 1.58, 2.2, DARK)
    b("muzzle_steel_ring", 8.92, -0.05, 1.78, 1.78, 0.60, STEEL)
    w.handle(14.2, 5.45, RUBBER)
    w.contact["support"] = (0, 5.8, 10.2)
    # Action: heavy steel breech bolt
    b("heavy_breech_bolt", 9.38, 14.2, 2.76, 0.98, 3.6, STEEL, g="action")
    # Load: heavy dark bullpup mag w/ hot-magenta floorplate
    b("heavy_mag_body", 5.35, 17.6, 2.00, 3.85, 2.85, DARK, g="load", paint=True)
    b("mag_magenta_floor", 3.30, 17.6, 2.12, 0.65, 2.95, PLATE, g="load")
    w.contact["loader"] = (0, 5.0, 17.6)


def sculpt_bully_smg(w):
    """Bully SMG: warm violet-slate HVY body, light titanium ribbed foregrip, bright orange muzzle, blue trigger, checkered optic."""
    b = w.body
    b("hvy_upper_body", 8.82, 12.5, 2.40, 2.38, 13.0, PLATE, paint=True)
    b("upper_bevel", 10.12, 14.4, 1.90, 0.40, 7.6, STEEL)
    w.twin("hvy_stencil", 1.22, 9.00, 14.8, 0.14, 0.90, 2.6, MARK)
    # Checkered red/white low-profile side optic saddle (below ADS ray!)
    w.twin("checkered_optic_flank", 1.10, 10.35, 9.8, 0.36, 0.85, 3.6, TRIM, paint=True)
    # Thumbhole lower frame + cobalt-blue trigger
    b("thumbhole_front", 6.25, 9.0, 2.08, 3.25, 1.45, DARK)
    b("thumbhole_bottom", 4.55, 10.6, 1.98, 0.92, 3.8, DARK)
    b("blue_trigger", 7.15, 10.4, 0.60, 1.30, 0.76, EDGE, glow=True)
    # Titanium foregrip mount & ribbed vertical foregrip
    b("foregrip_mount", 7.25, 5.8, 2.25, 1.65, 2.8, STEEL)
    b("foregrip_ribbed", 4.75, 5.6, 1.74, 3.75, 1.74, STEEL, paint=True)
    b("foregrip_cap", 2.75, 5.6, 1.55, 0.58, 1.55, DARK)
    # Barrel block, bright orange muzzle brake, buttplate
    b("barrel_front_block", 9.05, 4.6, 2.20, 2.08, 3.4, DARK)
    b("barrel_top_cap", 10.15, 4.8, 1.88, 0.40, 2.4, STEEL)
    b("orange_muzzle_brake", 9.05, 2.75, 1.58, 1.48, 0.72, LIGHT, glow=True)
    b("buttplate", 8.45, 19.6, 2.25, 4.15, 1.6, DARK)
    b("butt_trim", 8.45, 20.5, 2.00, 3.75, 0.55, STEEL)
    w.handle(12.4, 5.85, RUBBER)
    w.contact["support"] = (0, 4.8, 5.6)
    # Action: chunky titanium top-rail bolt slide
    b("bolt_block", 9.48, 11.8, 2.66, 0.88, 2.9, STEEL, g="action")
    # Load: forward-raked heavy 'R' magazine
    b("angled_heavy_mag", 5.65, 15.4, 1.76, 4.75, 2.50, DARK, -22.5, g="load", paint=True)
    b("mag_steel_stripe", 6.25, 15.9, 1.86, 0.85, 2.60, MARK, -22.5, g="load")
    w.contact["loader"] = (0, 5.5, 15.4)


def sculpt_magnum_mc(w):
    """Magnum MC: titanium-silver slab slide, gunmetal hollow thumbhole frame & front block, cobalt top rail, red muzzle lip."""
    b = w.body
    b("lower_gunmetal_rail", 7.72, 10.6, 2.25, 1.52, 11.4, STEEL, paint=True)
    b("guard_front", 6.05, 6.8, 1.74, 2.35, 1.1, STEEL)
    b("guard_bottom", 5.25, 8.8, 1.74, 0.92, 4.6, STEEL)
    b("red_trigger", 6.72, 8.4, 0.58, 1.18, 0.92, LIGHT, glow=True)
    b("cobalt_mid_latch", 6.45, 11.6, 1.86, 1.45, 1.35, TRIM)
    # Hollow thumbhole grip frame + heel spur
    b("hollow_front_post", 5.55, 11.0, 1.78, 3.35, 1.35, RUBBER)
    b("hollow_bottom_bar", 3.95, 13.2, 1.78, 0.92, 4.8, STEEL)
    b("rear_grip_strut", 5.65, 15.4, 1.88, 4.25, 1.85, RUBBER, 22.5, paint=True)
    b("heel_spur", 6.95, 16.4, 1.55, 1.15, 2.8, EDGE, -22.5)
    # Front barrel block, cobalt top rail, red muzzle lip
    b("front_barrel_block", 9.15, 3.6, 2.40, 2.45, 5.4, DARK, paint=True)
    w.twin("barrel_side_flute", 1.21, 9.15, 3.4, 0.14, 1.18, 3.4, EDGE)
    b("cobalt_top_rail", 10.42, 6.0, 1.98, 0.72, 3.6, TRIM)
    b("red_muzzle_lip", 10.22, 1.2, 2.18, 0.56, 1.25, LIGHT, glow=True)
    b("bore_steel_tube", 9.15, 0.70, 1.16, 1.16, 0.85, PLATE)
    # Action: slab-sided titanium-silver slide + red rear X spur
    b("titanium_silver_slide", 9.38, 12.8, 2.38, 2.05, 9.2, PLATE, g="action", paint=True)
    b("slide_top_plate", 10.48, 12.8, 1.84, 0.32, 8.4, MARK, g="action")
    w.twin("t_logo_stamp", 1.20, 9.48, 10.4, 0.12, 0.88, 1.8, DARK, g="action")
    b("rear_red_x_block", 9.48, 18.0, 1.85, 1.58, 1.65, LIGHT, g="action")
    b("rear_hammer_tab", 9.78, 19.0, 1.20, 0.68, 1.10, DARK, g="action")
    # Load: grip magazine inside thumbhole rear strut
    b("grip_magazine", 5.55, 15.2, 1.42, 3.85, 1.85, EDGE, 22.5, g="load", paint=True)
    b("mag_floor_red", 3.58, 16.0, 1.54, 0.58, 2.05, LIGHT, 22.5, g="load")
    w.contact["grip"] = (0, 5.6, 15.2)
    w.contact["support"] = (0, 5.2, 11.2)
    w.contact["loader"] = (0, 4.4, 15.4)


def sculpt_wstr_combat_shotgun(w):
    """WSTR Combat Shotgun: iconic M5 bright-white twin barrels, gunmetal breech & looped knuckle-guard, red stripe & tang."""
    b = w.body
    b("breech_gunmetal", 8.62, 15.4, 2.60, 2.38, 5.6, EDGE, paint=True)
    b("breech_top_bevel", 9.88, 15.4, 2.18, 0.34, 4.8, STEEL)
    w.twin("m5_stencil", 1.32, 8.82, 15.0, 0.14, 0.85, 2.0, PLATE)
    # Looped knuckle-guard + raked grip
    b("pistol_grip", 5.65, 17.4, 1.90, 4.15, 2.10, RUBBER, 22.5, paint=True)
    b("knuckle_front_post", 5.75, 13.4, 1.75, 3.95, 1.18, EDGE, -22.5)
    b("knuckle_bottom_bar", 3.92, 15.4, 1.85, 0.92, 4.4, EDGE)
    b("red_tang_latch", 9.88, 18.0, 1.45, 0.80, 1.5, TRIM)
    # Action: dual rear firing hammers bridged by internal hammer axle (GunMechanism.Action.HAMMER)
    w.twin("firing_hammer", 0.65, 9.75, 17.6, 0.48, 0.96, 0.82, STEEL, g="action")
    b("hammer_axle_bar", 9.48, 17.6, 1.68, 0.52, 0.72, DARK, g="action")
    # Load: hinged break-action bright-white twin barrels + forend + hinge knuckle + front sight!
    w.twin("white_m5_barrel", 0.64, 9.38, 6.9, 1.32, 1.36, 11.6, PLATE, g="load", paint=True)
    b("barrel_center_rib", 10.06, 6.8, 0.76, 0.32, 10.8, MARK, g="load")
    w.twin("steel_muzzle_ring", 0.64, 9.38, 1.0, 1.08, 1.08, 0.65, STEEL, g="load")
    w.twin("dark_bore", 0.64, 9.38, 0.68, 0.74, 0.74, 0.24, DARK, g="load")
    b("lower_forend", 7.95, 7.8, 2.40, 1.78, 9.6, DARK, g="load", paint=True)
    b("hinge_knuckle", 7.85, 12.6, 2.25, 1.75, 2.0, DARK, g="load")
    b("forend_white_panel", 7.95, 5.8, 2.48, 1.28, 4.2, PLATE, g="load")
    w.twin("forend_red_stripe", 1.25, 7.95, 7.0, 0.14, 1.28, 1.15, TRIM, g="load")
    w.twin("mips_red_shell", 0.64, 9.32, 12.3, 0.78, 0.78, 1.85, LIGHT, g="load", glow=True)
    w.contact["grip"] = (0, 5.6, 17.2)
    w.contact["support"] = (0, 7.5, 7.6)
    w.contact["loader"] = (0, 9.2, 12.2)


def sculpt_repeater_hpr(w):
    """Repeater HPR: warm plum-grey CARBON barrel, mint-green rail stripe, powder-blue/cyan receiver, NEOP18 lever loop."""
    b = w.body
    b("powder_blue_receiver", 8.62, 14.0, 2.06, 2.18, 7.4, STEEL, paint=True)
    b("cyan_side_latch", 7.65, 13.8, 2.18, 1.08, 1.45, EDGE, glow=True)
    # Plum-grey CARBON barrel + mint-green top rail
    b("carbon_barrel", 8.82, 5.4, 2.04, 2.08, 10.4, PLATE, paint=True)
    b("mint_rail_stripe", 9.95, 5.6, 1.45, 0.42, 9.6, TRIM)
    w.twin("carbon_stencil", 1.04, 8.45, 3.4, 0.12, 0.70, 3.0, MARK)
    b("under_barrel_lug", 7.35, 2.4, 1.64, 1.25, 2.8, DARK)
    b("muzzle_crown", 8.82, 0.15, 1.32, 1.32, 0.65, DARK)
    # Stepped stock w/ mint loop accent & lower stock strut
    b("stock_upper_bar", 8.82, 19.5, 1.85, 1.38, 4.8, DARK)
    b("stock_lower_strut", 6.85, 19.2, 1.52, 1.12, 4.8, DARK, 22.5)
    b("mint_stock_insert", 7.85, 19.4, 1.46, 1.35, 1.2, TRIM)
    b("stock_butt", 7.35, 22.1, 2.05, 4.45, 2.2, DARK)
    b("stock_pad", 7.35, 23.3, 1.92, 4.15, 0.55, RUBBER)
    w.handle(16.2, 5.85, RUBBER)
    w.fore(7.6, 7.55, PLATE)
    # Action: swinging NEOP18 bottom lever loop anchored at pivot (y=6.8, t=15.0)
    b("lever_pivot_hinge", 7.25, 14.2, 1.48, 1.25, 2.8, DARK, g="action")
    b("lever_front_arm", 5.95, 13.0, 1.45, 3.25, 0.95, DARK, -22.5, g="action")
    b("lever_bottom_loop", 4.65, 14.4, 1.45, 0.95, 3.6, DARK, 22.5, g="action")
    b("lever_rear_arm", 5.65, 15.6, 1.45, 3.65, 1.05, STEEL, g="action")
    # Load: mint-accented side loading gate (GunMechanism.Load.GATE)
    w.box("repeater_loading_gate", 1.04, 8.15, 13.5, 0.26, 1.05, 2.35, TRIM, g="load")
    w.contact["loader"] = (1.10, 8.15, 13.5)


def sculpt_longshot(w):
    """Longshot: cool graphite sniper chassis, emerald-green rear stock, off-white flanking optic cowls, fluted steel barrel."""
    b = w.body
    b("graphite_chassis", 8.45, 12.0, 2.26, 2.38, 10.4, PLATE, paint=True)
    b("chassis_top_rail", 9.78, 9.6, 1.65, 0.38, 5.4, EDGE)
    w.twin("receiver_side_plate", 1.14, 8.45, 11.0, 0.14, 1.28, 5.8, EDGE, paint=True)
    # Emerald-green rear stock & dark buttpad
    b("emerald_stock", 7.95, 19.2, 2.06, 3.15, 5.2, TRIM, paint=True)
    b("butt_black", 7.65, 22.2, 2.25, 4.15, 1.6, DARK)
    # Signature chunky off-white sniper optic saddle (flanking w.axis=12.55 so ADS ray stays 100% clear!)
    b("optic_lower_saddle", 10.15, 13.6, 2.35, 1.20, 5.4, DARK)
    w.twin("white_optic_cowl", 1.16, 11.95, 13.6, 0.62, 2.55, 5.2, MARK, paint=True)
    b("white_optic_top_hood", 13.40, 13.6, 2.55, 0.48, 5.0, MARK)
    # Barrel collar, long brushed-steel barrel & muzzle brake
    b("barrel_collar", 8.85, 6.0, 2.15, 2.12, 2.8, DARK)
    b("fluted_steel_barrel", 8.85, 2.4, 1.08, 1.08, 5.6, STEEL)
    b("sniper_muzzle_brake", 8.85, -0.4, 1.58, 1.56, 1.45, DARK)
    w.handle(16.4, 5.65, RUBBER)
    w.fore(7.4, 7.35, DARK)
    # Action: steel sniper bolt + emerald-green bolt knob
    b("sniper_bolt_body", 9.22, 13.8, 2.46, 0.84, 3.4, STEEL, g="action")
    w.box("emerald_bolt_knob", 1.50, 9.22, 14.6, 0.85, 0.50, 0.52, LIGHT, g="action", glow=True)
    # Load: MIPS cassette magazine w/ emerald floor tab
    b("mips_sniper_mag", 5.85, 13.2, 1.94, 3.35, 3.35, DARK, g="load", paint=True)
    b("mag_emerald_tab", 4.15, 13.2, 2.06, 0.56, 3.45, TRIM, g="load")
    w.contact["loader"] = (0, 5.4, 13.2)


def sculpt_conquest_lmg(w):
    """Conquest LMG: turquoise-teal forward shroud, gunmetal rear & hollow LP23 stock, offset carry handle, '07' top cover, glowing green belt."""
    b = w.body
    b("rear_gunmetal_receiver", 8.82, 15.6, 2.50, 2.38, 7.0, TRIM, paint=True)
    b("rear_top_strip", 10.12, 16.4, 1.90, 0.36, 5.4, STEEL)
    b("lower_receiver_bridge", 8.45, 11.5, 2.35, 1.80, 3.4, DARK)
    # Hollow LP23 skeletal stock
    b("stock_top_bar", 9.02, 20.6, 2.20, 2.10, 4.2, TRIM)
    b("stock_butt_v", 7.55, 22.7, 2.25, 4.45, 1.5, DARK)
    b("stock_lower_strut", 6.05, 19.6, 1.85, 1.18, 6.4, STEEL, 22.5)
    b("green_trigger", 7.22, 14.6, 0.68, 1.18, 0.80, LIGHT)
    # Turquoise-teal forward shroud + right-offset carry handle + offset foregrip
    b("turquoise_shroud", 9.00, 7.8, 2.70, 2.38, 6.4, PLATE, paint=True)
    w.twin("shroud_dark_panel", 1.36, 9.00, 7.8, 0.14, 1.18, 4.4, DARK)
    w.box("carry_handle_bar", 1.25, 10.65, 7.6, 0.78, 0.68, 3.8, DARK)
    w.box("carry_post_front", 1.25, 10.00, 6.0, 0.78, 0.98, 0.75, STEEL)
    w.box("carry_post_rear", 1.25, 10.00, 9.2, 0.78, 0.98, 0.75, STEEL)
    w.box("offset_foregrip", 0.42, 6.45, 7.6, 1.45, 3.65, 1.45, RUBBER, 22.5)
    # Flat dark-slate extended barrel
    b("flat_lmg_barrel", 9.08, 2.4, 1.42, 1.50, 5.4, EDGE)
    b("barrel_top_rib", 9.90, 2.6, 0.88, 0.34, 4.8, STEEL)
    b("muzzle_tip_collar", 9.08, -0.15, 1.54, 1.62, 0.76, DARK)
    w.handle(16.4, 6.00, RUBBER)
    w.contact["support"] = (0.4, 6.0, 7.6)
    # Action: '07' top feed cover & internal bolt block
    b("feed_cover_07", 10.25, 11.6, 2.58, 1.18, 4.4, DARK, g="action", paint=True)
    b("lmg_bolt_carrier", 9.15, 12.2, 2.25, 1.35, 3.6, STEEL, g="action")
    w.twin("stencil_07", 1.31, 10.25, 11.4, 0.12, 0.76, 1.4, MARK, g="action")
    # Load: oversized box magazine + continuous linked ammo belt chute + 3 glowing green belt rounds
    b("lmg_box_mag", 5.85, 12.0, 3.35, 4.25, 4.6, DARK, g="load", paint=True)
    w.twin("box_mag_rib", 1.70, 5.85, 12.0, 0.14, 2.95, 2.8, STEEL, g="load")
    w.box("belt_feed_chute", 1.42, 8.20, 11.8, 0.44, 1.95, 2.20, DARK, g="load")
    for idx, by in enumerate((8.85, 8.20, 7.55)):
        w.box(f"green_ammo_belt_{idx}", 1.55, by, 11.8, 0.65, 0.50, 2.35, LIGHT, g="load", glow=(idx != 1))
    w.contact["loader"] = (0, 5.4, 12.0)


def sculpt_stryder_m1t(w):
    """Stryder M1T: military sage-green & teal bullpup precision rifle, gunmetal ribbed lower barrel, mid-mounted round optic frame."""
    b = w.body
    b("sage_mid_receiver", 8.45, 12.4, 2.25, 2.18, 7.4, PLATE, paint=True)
    b("sage_upper_rail", 9.65, 8.0, 1.95, 1.10, 9.2, PLATE, paint=True)
    w.twin("m1t_stencil", 0.99, 9.65, 5.8, 0.12, 0.68, 2.6, MARK)
    b("sage_rear_stock", 7.55, 17.8, 2.30, 4.55, 5.6, PLATE, paint=True)
    b("butt_pad_rib", 7.85, 21.3, 2.15, 4.25, 1.6, DARK)
    # Thumbhole grip & stub foregrip
    b("thumbhole_grip", 5.85, 13.0, 1.90, 3.95, 2.15, RUBBER, 22.5, paint=True)
    b("thumbhole_bottom", 4.35, 14.8, 2.00, 1.12, 4.2, PLATE)
    b("grip_dark_base", 4.35, 12.4, 2.10, 1.18, 1.8, DARK)
    b("fore_stub_grip", 6.65, 9.2, 1.55, 2.35, 1.6, DARK)
    # Gunmetal ribbed lower barrel + muzzle
    b("gunmetal_ribbed_barrel", 8.35, 4.8, 2.15, 1.75, 8.2, EDGE, paint=True)
    b("gunmetal_muzzle", 8.30, 0.45, 1.64, 1.44, 1.8, STEEL)
    # Mid-mounted round optic riser seated solidly onto sage_upper_rail
    b("optic_teal_riser", 10.42, 11.4, 1.65, 0.82, 2.4, TRIM)
    w.contact["grip"] = (0, 5.8, 13.0)
    w.contact["support"] = (0, 6.5, 9.2)
    # Action: reciprocating teal rear bolt block & right-side teal charging knob
    b("teal_bolt_block", 9.45, 14.2, 2.48, 1.12, 4.2, TRIM, g="action", paint=True)
    w.box("teal_charge_knob", 1.38, 9.45, 13.2, 0.65, 0.78, 0.85, LIGHT, g="action", glow=True)
    # Load: angled dark bullpup magazine w/ sage top collar
    b("bullpup_mag_dark", 5.45, 17.2, 1.90, 3.48, 2.95, DARK, 22.5, g="load", paint=True)
    b("mag_sage_collar", 6.82, 17.8, 2.42, 1.55, 2.55, PLATE, 22.5, g="load")
    w.contact["loader"] = (0, 5.2, 17.2)


def sculpt_v00_zeus_rg(w):
    """V00 ZEUS RG: cool gunmetal split twin-rail, white/violet/neon-yellow tri-coil collar, light-grey Volt Cell battery w/ T-handle."""
    b = w.body
    b("rear_gunmetal_receiver", 8.62, 15.6, 2.35, 2.75, 7.6, PLATE, paint=True)
    b("rear_top_plate", 10.12, 16.8, 1.90, 0.42, 5.2, EDGE)
    b("accelerator_lower_spine", 7.35, 8.5, 2.05, 1.30, 10.6, DARK)
    b("rear_stock_fin", 6.95, 20.6, 2.06, 4.95, 3.8, PLATE, paint=True)
    b("butt_rib", 7.55, 22.7, 2.16, 4.25, 1.0, DARK)
    # Thumbhole grip & magenta chip strip
    b("thumb_grip", 5.75, 15.4, 1.80, 3.85, 2.00, RUBBER, 22.5, paint=True)
    b("grip_bottom_bar", 4.25, 17.4, 1.85, 0.95, 5.0, EDGE)
    b("magenta_chip_strip", 4.65, 16.8, 1.96, 0.48, 2.0, TRIM, glow=True)
    # Blocky railgun scope saddle & cowls (flanking w.axis=12.55 so ADS ray is 100% clear!)
    b("rail_scope_saddle", 10.55, 12.6, 2.35, 1.40, 5.4, DARK)
    w.twin("rail_scope_wall", 1.15, 12.10, 12.6, 0.55, 2.40, 4.8, DARK)
    b("rail_scope_roof", 13.38, 12.6, 2.55, 0.38, 4.6, EDGE)
    # Iconic tri-color accelerator coils (White / Violet / Neon-Yellow)
    b("white_front_coil", 8.82, 2.8, 2.46, 2.85, 1.7, MARK)
    b("violet_mid_coil", 8.82, 4.6, 2.56, 2.95, 2.2, TRIM, paint=True)
    b("yellow_rear_coil", 8.82, 6.7, 2.56, 2.95, 2.1, LIGHT, glow=True)
    w.contact["grip"] = (0, 5.6, 15.4)
    w.contact["support"] = (0, 5.4, 7.6)
    # Action: twin upper & lower electromagnetic rails joined at rear breech yoke (glow & telescope on CHARGE!)
    b("rail_breech_yoke", 8.82, 12.2, 1.65, 2.30, 1.8, DARK, g="action")
    b("upper_mag_rail", 9.82, 6.0, 1.72, 0.96, 13.2, PLATE, g="action", paint=True)
    b("upper_rail_conductor", 9.24, 6.0, 1.22, 0.28, 12.4, LIGHT, g="action", glow=True)
    b("lower_mag_rail", 7.82, 6.0, 1.72, 0.96, 13.2, PLATE, g="action", paint=True)
    b("lower_rail_conductor", 8.40, 6.0, 1.22, 0.28, 12.4, LIGHT, g="action", glow=True)
    b("rail_muzzle_top", 9.82, -0.4, 2.05, 1.25, 1.10, DARK, g="action")
    b("rail_muzzle_bot", 7.82, -0.4, 2.05, 1.25, 1.10, DARK, g="action")
    # Load: underslung bright light-grey Volt Cell battery pack w/ embedded T-handle
    b("volt_cell_battery", 5.65, 7.6, 2.35, 2.45, 7.4, STEEL, g="load", paint=True)
    b("battery_front_cap", 5.65, 3.7, 2.15, 2.12, 1.0, DARK, g="load")
    b("battery_t_handle", 5.75, 11.3, 1.42, 1.58, 1.05, DARK, g="load")
    w.contact["loader"] = (0, 5.6, 7.6)


def sculpt_v85_circuit_breaker(w):
    """V85 Circuit Breaker: two-tone graphite & gunmetal break-action Volt shotgun, glowing white/cyan charge screen, violet emitter."""
    b = w.body
    b("rear_chassis", 8.25, 15.8, 2.78, 3.15, 7.4, PLATE, paint=True)
    b("rear_bevel", 9.95, 16.6, 2.28, 0.42, 5.2, STEEL)
    b("stock_block", 7.55, 20.4, 2.65, 4.35, 2.6, DARK)
    w.twin("rear_violet_slot", 1.35, 7.65, 18.8, 0.14, 1.38, 0.65, TRIM, glow=True)
    b("violet_trigger", 6.65, 13.4, 0.68, 1.25, 0.82, TRIM, glow=True)
    b("top_rear_rail", 10.35, 14.8, 1.98, 0.78, 4.4, DARK)
    w.handle(15.6, 5.45, RUBBER)
    # Action: Overclocked Delimiter breech capacitor core & twin charge rails (compresses & illuminates inside rear_chassis on CHARGE!)
    b("delimiter_charge_core", 9.55, 15.2, 2.68, 1.15, 3.8, LIGHT, g="action", glow=True)
    w.twin("delimiter_side_rail", 1.38, 8.85, 15.2, 0.28, 1.85, 3.6, TRIM, g="action", glow=True)
    # Load: unified hinged break-open capacitor barrel + muzzle emitter + front sight (GunMechanism.Load.BREAK hinges -33 deg!)
    b("capacitor_housing", 8.82, 7.9, 2.74, 2.85, 9.8, PLATE, g="load", paint=True)
    b("cap_top_plate", 10.35, 7.6, 2.20, 0.36, 8.6, STEEL, g="load")
    b("under_rail_dark", 7.15, 8.2, 2.25, 1.15, 9.2, DARK, g="load")
    w.twin("teal_release_tabs", 1.16, 7.15, 9.2, 0.16, 0.70, 1.6, EDGE, g="load", glow=True)
    b("volt_window_core", 8.98, 9.0, 2.88, 1.72, 4.4, LIGHT, g="load", glow=True)
    b("muzzle_cap_sleeve", 8.88, 2.2, 2.55, 2.55, 2.4, DARK, g="load", paint=True)
    b("muzzle_top_bevel", 10.22, 2.2, 2.10, 0.36, 2.2, STEEL, g="load")
    b("violet_emitter_core", 8.88, 1.0, 1.68, 1.68, 0.95, TRIM, g="load", glow=True)
    w.contact["support"] = (0, 6.8, 7.8)
    w.contact["loader"] = (0, 8.9, 9.0)


def sculpt_biotoxic_disinjector(w):
    """Biotoxic Disinjector: sole Exotic beam launcher — mustard-yellow & olive-green hybrid, graphite grip loop, veined rear bio-sac."""
    b = w.body
    b("mustard_mid_housing", 8.62, 12.4, 3.18, 3.65, 5.6, PLATE, paint=True)
    b("mid_dark_band", 8.62, 10.0, 3.34, 3.75, 1.6, DARK)
    # Graphite lower grip loop
    b("grip_loop_front", 5.55, 11.2, 2.18, 3.35, 1.22, RUBBER)
    b("grip_loop_rear", 5.55, 13.6, 2.18, 3.35, 1.22, RUBBER, paint=True)
    b("grip_loop_bottom", 4.05, 12.4, 2.18, 0.98, 3.6, DARK)
    w.twin("cyan_bio_clamps", 1.62, 9.20, 14.6, 0.24, 1.28, 1.8, STEEL, glow=True)
    # Veined organic rear Hyphatic Gel bio-sac
    b("bio_sac_main", 8.55, 18.4, 3.85, 4.95, 6.8, PLATE, paint=True)
    w.twin("bio_sac_veins", 1.94, 8.55, 18.4, 0.14, 3.65, 4.8, MARK, paint=True)
    b("bio_sac_glow_heart", 8.55, 19.8, 3.95, 1.85, 2.4, LIGHT, glow=True)
    w.contact["grip"] = (0, 5.5, 13.6)
    w.contact["support"] = (0, 6.4, 6.2)
    # Action: telescoping inner bio-plunger shaft + pulsing lime bio-nozzle + connected olive pressure tubes!
    b("bio_plunger_core", 8.80, 6.2, 1.45, 1.45, 9.2, TRIM, g="action")
    b("bio_nozzle_collar", 9.20, 2.4, 2.35, 2.25, 1.1, TRIM, g="action")
    b("bio_rear_manifold", 9.65, 9.4, 2.55, 2.45, 1.2, TRIM, g="action")
    b("bio_nozzle_tip", 8.80, 1.6, 1.82, 1.82, 1.35, LIGHT, g="action", glow=True)
    b("nozzle_bore", 8.80, 0.95, 0.95, 0.95, 0.28, DARK, g="action")
    w.twin("olive_pressure_tube_arch", 1.12, 10.55, 7.2, 0.65, 0.85, 4.2, TRIM, 22.5, g="action")
    w.twin("olive_pressure_tube_front", 1.12, 10.10, 4.0, 0.65, 0.80, 3.4, TRIM, -22.5, g="action")
    # Load: twist-lock detaching bio-barrel cone + underslung Hyphatic Gel canister + front sight (slides via PORT!)
    b("barrel_cone_rear", 8.80, 7.8, 2.98, 3.45, 4.4, EDGE, g="load", paint=True)
    b("barrel_cone_front", 8.80, 4.3, 2.48, 2.55, 3.4, PLATE, g="load", paint=True)
    w.twin("olive_splash_plate", 1.26, 8.80, 4.6, 0.14, 1.55, 2.8, TRIM, g="load")
    b("hyphatic_gel_canister", 6.85, 5.8, 1.52, 1.48, 4.6, LIGHT, g="load", glow=True)
    w.contact["loader"] = (0, 6.8, 5.8)


SCULPT_FUNCS = {
    "ce_tactical_sidearm": sculpt_ce_tactical_sidearm,
    "overrun_ar": sculpt_overrun_ar,
    "copperhead_rf": sculpt_copperhead_rf,
    "misriah_2442": sculpt_misriah_2442,
    "m77_assault_rifle": sculpt_m77_assault_rifle,
    "impact_har": sculpt_impact_har,
    "bully_smg": sculpt_bully_smg,
    "magnum_mc": sculpt_magnum_mc,
    "wstr_combat_shotgun": sculpt_wstr_combat_shotgun,
    "repeater_hpr": sculpt_repeater_hpr,
    "longshot": sculpt_longshot,
    "conquest_lmg": sculpt_conquest_lmg,
    "stryder_m1t": sculpt_stryder_m1t,
    "v00_zeus_rg": sculpt_v00_zeus_rg,
    "v85_circuit_breaker": sculpt_v85_circuit_breaker,
    "biotoxic_disinjector": sculpt_biotoxic_disinjector,
}


# ==============================================================================
# 2B. FLUSH & KINEMATIC-GROUP-PARENTED SIGHT BUILDER (Zero Floating Sights!)
# ==============================================================================
def add_open_rear(w, t_rear: float, deck_top: float, g: str = "body", mat: int = STEEL) -> None:
    y = w.axis  # 12.02
    sill_top = y - 1.14  # 10.88 (well below y - 0.21 = 11.81)
    base_bot = deck_top - 0.18
    h_base = sill_top - base_bot
    assert h_base >= 0.16, f"{w.key} rear sight deck_top {deck_top} too high for axis {y}"
    w.body("rear dovetail", 0.5 * (base_bot + sill_top), t_rear, 2.32, h_base, 0.90, mat, g=g)
    ear_bot = sill_top - 0.16
    ear_top = y + 0.36
    w.twin("notch", 0.98, 0.5 * (ear_bot + ear_top), t_rear, 0.52, ear_top - ear_bot, 0.64, mat, g=g)


def add_open_front(
    w, t_front: float, deck_top: float, g: str = "body", post_mat: int = STEEL, bead_mat: int = LIGHT
) -> None:
    y = w.axis  # 12.02
    post_top = y - 0.66  # 11.36
    post_bot = deck_top - 0.18
    h_post = post_top - post_bot
    assert h_post >= 0.16, f"{w.key} front sight deck_top {deck_top} too high for axis {y}"
    w.body("bead pedestal", 0.5 * (post_bot + post_top), t_front, 0.54, h_post, 0.72, post_mat, g=g)
    bead_bot = post_top - 0.12
    bead_top = y - 0.42  # 11.60 (well below y - 0.21 = 11.81)
    w.body("front bead", 0.5 * (bead_bot + bead_top), t_front, 0.38, bead_top - bead_bot, 0.58, bead_mat, g=g, glow=True)


def add_ring_optic(w, t_rings: list[float], deck_top: float, scope: bool = False, g: str = "body") -> None:
    y = w.axis  # 12.15 reflex, 12.55 scope
    half = 1.60 if scope else 1.72
    d_ring = 0.68 if scope else 0.52
    sill_y = y - 1.22
    sill_top = sill_y + 0.19
    base_bot = deck_top - 0.18
    h_base = (sill_top - 0.04) - base_bot
    assert h_base >= 0.16, f"{w.key} ring optic deck_top {deck_top} too high for axis {y}"
    for t in t_rings:
        w.body("optic dovetail", 0.5 * (base_bot + sill_top - 0.04), t, 1.14, h_base, 1.05, STEEL, g=g)
        w.body("ocular sill", sill_y, t, half * 2 + 0.38, 0.38, d_ring, STEEL, g=g)
        w.twin("ocular sidewall", half, y, t, 0.38, 2.52, d_ring, STEEL, g=g)
        w.body("ocular bridge", y + 1.18, t, half * 2 + 0.38, 0.34, d_ring, PLATE, g=g)
    if scope and len(t_rings) == 2:
        t_mid = 0.5 * (t_rings[0] + t_rings[1])
        span = abs(t_rings[1] - t_rings[0]) + 0.35
        w.twin("telescopic side rail", half, y, t_mid, 0.34, 0.85, span, STEEL, g=g)
    else:
        # Anchored directly into inner wall of ocular sidewall (half - 0.19) so fiducials NEVER float!
        w.twin("reflex fiducial", half - 0.19, y - 0.18, t_rings[0], 0.14, 0.28, d_ring, LIGHT, g=g, glow=True)


def marathon_sight(w, spec: dict) -> float:
    """Attach flush, kinematic-group-matched sights and return rear sight t for ADS eye fit."""
    wid = spec["id"]
    if wid == "ce_tactical_sidearm":
        add_open_rear(w, 19.2, 10.04, g="action")
        add_open_front(w, 3.4, 10.27, g="action")
        return 19.2
    if wid == "overrun_ar":
        add_ring_optic(w, [16.0], 10.33, scope=False, g="body")
        return 16.0
    if wid == "copperhead_rf":
        add_ring_optic(w, [16.4], 9.99, scope=False, g="body")
        return 16.4
    if wid == "misriah_2442":
        add_open_rear(w, 14.8, 10.11, g="body")
        add_open_front(w, 2.2, 10.35, g="body")
        return 14.8
    if wid == "m77_assault_rifle":
        add_ring_optic(w, [16.4], 10.35, scope=False, g="body")
        return 16.4
    if wid == "impact_har":
        add_ring_optic(w, [16.4], 10.23, scope=False, g="body")
        return 16.4
    if wid == "bully_smg":
        add_ring_optic(w, [16.0], 10.32, scope=False, g="body")
        return 16.0
    if wid == "magnum_mc":
        add_open_rear(w, 16.0, 10.64, g="action")
        add_open_front(w, 2.2, 10.37, g="body")
        return 16.0
    if wid == "wstr_combat_shotgun":
        add_open_rear(w, 16.2, 10.05, g="body")
        add_open_front(w, 2.0, 10.20, g="load")
        return 16.2
    if wid == "repeater_hpr":
        add_open_rear(w, 15.6, 9.71, g="body")
        add_open_front(w, 2.0, 10.16, g="body")
        return 15.6
    if wid == "longshot":
        add_ring_optic(w, [15.4, 11.8], 10.72, scope=True, g="body")
        return 15.4
    if wid == "conquest_lmg":
        add_open_rear(w, 16.8, 10.29, g="body")
        add_open_front(w, 2.0, 10.05, g="body")
        return 16.8
    if wid == "stryder_m1t":
        add_ring_optic(w, [11.4], 10.83, scope=False, g="body")
        return 14.8
    if wid == "v00_zeus_rg":
        add_ring_optic(w, [14.4, 10.8], 11.22, scope=True, g="body")
        return 14.4
    if wid == "v85_circuit_breaker":
        add_open_rear(w, 15.6, 10.74, g="body")
        add_open_front(w, 2.0, 10.39, g="load", post_mat=DARK, bead_mat=MARK)
        return 15.6
    if wid == "biotoxic_disinjector":
        add_open_rear(w, 13.0, 10.44, g="body", mat=TRIM)
        add_open_front(w, 3.6, 10.07, g="load", post_mat=TRIM, bead_mat=LIGHT)
        return 13.0
    raise KeyError(wid)


# ==============================================================================
# 2C. EXACT 3D OBB SEPARATING-AXIS CONNECTIVITY VERIFIER (REST & ANIMATED POSES)
# ==============================================================================
def rot_matrix(axis: str, deg: float) -> np.ndarray:
    rad = math.radians(deg)
    c, s = math.cos(rad), math.sin(rad)
    if axis == "x":
        return np.array([[1.0, 0.0, 0.0], [0.0, c, -s], [0.0, s, c]])
    if axis == "y":
        return np.array([[c, 0.0, s], [0.0, 1.0, 0.0], [-s, 0.0, c]])
    return np.array([[c, -s, 0.0], [s, c, 0.0], [0.0, 0.0, 1.0]])


def element_to_obb(
    e: dict, group_rot: np.ndarray | None = None, group_pivot: np.ndarray | None = None, group_trans: np.ndarray | None = None
) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
    """Return (center_3, axes_3x3_cols, half_extents_3) in 16x16x16 Blockbench space."""
    lo = np.array(e["from"], dtype=float)
    hi = np.array(e["to"], dtype=float)
    center = 0.5 * (lo + hi)
    half = 0.5 * (hi - lo)
    axes = np.eye(3)
    if "rotation" in e:
        r = e["rotation"]
        rm = rot_matrix(r["axis"], r["angle"])
        orig = np.array(r["origin"], dtype=float)
        center = orig + rm @ (center - orig)
        axes = rm @ axes
    if group_rot is not None and group_pivot is not None:
        center = group_pivot + group_rot @ (center - group_pivot)
        axes = group_rot @ axes
    if group_trans is not None:
        center = center + group_trans
    return center, axes, half


def obb_intersects(obb1, obb2, eps: float = 0.015) -> bool:
    """Exact 15-axis 3D OBB Separating Axis Theorem intersection test."""
    c1, a1, h1 = obb1
    c2, a2, h2 = obb2
    h1 = h1 + eps
    h2 = h2 + eps
    d = c2 - c1
    axes_list = [a1[:, 0], a1[:, 1], a1[:, 2], a2[:, 0], a2[:, 1], a2[:, 2]]
    for i in range(3):
        for j in range(3):
            cr = np.cross(a1[:, i], a2[:, j])
            nrm = np.linalg.norm(cr)
            if nrm > 1e-6:
                axes_list.append(cr / nrm)
    for L in axes_list:
        proj = abs(float(np.dot(d, L)))
        r1 = sum(h1[i] * abs(float(np.dot(a1[:, i], L))) for i in range(3))
        r2 = sum(h2[i] * abs(float(np.dot(a2[:, i], L))) for i in range(3))
        if proj > r1 + r2:
            return False
    return True


def connected_components(obbs: list) -> list[list[int]]:
    n = len(obbs)
    seen = [False] * n
    comps = []
    for i in range(n):
        if seen[i]:
            continue
        comp = []
        stack = [i]
        seen[i] = True
        while stack:
            u = stack.pop()
            comp.append(u)
            for v in range(n):
                if not seen[v] and obb_intersects(obbs[u], obbs[v]):
                    seen[v] = True
                    stack.append(v)
        comps.append(comp)
    return comps


def verify_zero_floating_geometry(sculpt) -> None:
    """Mathematically assert zero floating elements in rest pose AND GunMechanism animated poses."""
    wid = sculpt.key
    by_group = {"body": [], "action": [], "load": []}
    for e, g in zip(sculpt.pieces, sculpt.group_names):
        by_group[g].append(e)

    # 1. Each kinematic group MUST be a single connected 3D OBB component on its own!
    rest_obbs = {g: [element_to_obb(e) for e in elems] for g, elems in by_group.items()}
    for g in ("body", "action", "load"):
        comps = connected_components(rest_obbs[g])
        if len(comps) != 1:
            comp_names = [[by_group[g][idx]["name"] for idx in c] for c in comps]
            raise AssertionError(f"{wid} group '{g}' has {len(comps)} disconnected floating islands: {comp_names}")

    # 2. In rest pose, both 'action' and 'load' MUST physically contact 'body'!
    for g in ("action", "load"):
        if not any(obb_intersects(oa, ob) for oa in rest_obbs[g] for ob in rest_obbs["body"]):
            raise AssertionError(f"{wid} group '{g}' floats completely detached from 'body' in rest pose!")

    # 3. Simulate peak GunMechanism.java firing/charging action pose and assert 'action' stays attached to 'body'!
    length = sculpt.length
    act = sculpt.action
    act_rot, act_piv, act_tr = None, None, None
    if act == "SLIDE":
        act_tr = np.array([0.0, 0.0, 0.115 * 16.0])
    elif act == "BOLT":
        act_tr = np.array([0.0, 0.0, 0.120 * 16.0])
    elif act == "PUMP":
        act_tr = np.array([0.0, 0.0, 0.145 * 16.0])
    elif act == "CHARGE":
        act_tr = np.array([0.0, 0.0, -0.105 * 16.0])
    elif act == "HAMMER":
        act_piv = np.array([8.0, 9.7, 8.0 + (20.2 - 12.0) * length / 24.0])
        act_rot = rot_matrix("x", -31.0)
    elif act == "LEVER":
        act_piv = np.array([8.0, 6.8, 8.0 + (15.0 - 12.0) * length / 24.0])
        act_rot = rot_matrix("x", -41.0)

    anim_action_obbs = [element_to_obb(e, act_rot, act_piv, act_tr) for e in by_group["action"]]
    if not any(obb_intersects(oa, ob) for oa in anim_action_obbs for ob in rest_obbs["body"]):
        raise AssertionError(f"{wid} group 'action' ({act}) detaches and floats away from 'body' at peak stroke!")

    # 4. Simulate peak GunMechanism.java reload open pose for hinged/sliding barrel loads (BREAK, GATE, PORT)!
    ld = sculpt.reload
    if ld in ("BREAK", "GATE", "PORT"):
        ld_rot, ld_piv, ld_tr = None, None, None
        if ld == "BREAK":
            ld_piv = np.array([8.0, 7.6, 8.0 + (13.1 - 12.0) * length / 24.0])
            ld_rot = rot_matrix("x", -33.0)
        elif ld == "GATE":
            ld_piv = np.array([8.0, 7.2, 8.0 + (13.5 - 12.0) * length / 24.0])
            ld_rot = rot_matrix("x", 47.0)
        elif ld == "PORT":
            ld_tr = np.array([0.0, 0.0, 0.23 * 16.0])
        anim_load_obbs = [element_to_obb(e, ld_rot, ld_piv, ld_tr) for e in by_group["load"]]
        if not any(obb_intersects(ol, ob) for ol in anim_load_obbs for ob in rest_obbs["body"]):
            raise AssertionError(f"{wid} group 'load' ({ld}) detaches and floats away from 'body' at peak reload open!")


# ==============================================================================
# 3. CUSTOM TAU CETI 64x64 DISCRETE BANDED ATLAS & 128x128 INDUSTRIAL DETAIL PAINT
# ==============================================================================
def paint_marathon(sculpt, spec: dict) -> tuple[Image.Image, Image.Image]:
    wid = spec["id"]
    rng = random.Random(f"marathon-80-{wid}")
    mat = Image.new("RGB", (64, 64))
    for k, c in enumerate(sculpt.colors):
        ox, oy = 16 * (k % 4), 32 * (k // 4)
        for x in range(16):
            for y in range(32):
                band = ((31 - y) // 8) - 1
                d = band * 7 + rng.choice((-2, -1, 0, 0, 0, 1, 2))
                if x == 0 or y == 0:
                    d += 8
                elif x == 15 or y == 31:
                    d -= 7
                if k == RUBBER and y % 4 == 0:
                    d -= 12
                mat.putpixel((ox + x, oy + y), tint(c, d))

    detail = Image.new("RGB", (128, 128))
    pen = ImageDraw.Draw(detail)
    accent = sculpt.colors[LIGHT]
    trim_c = sculpt.colors[TRIM]
    mark_c = sculpt.colors[MARK]

    for k, c in enumerate(sculpt.colors):
        oy = k * 16
        pen.rectangle((0, oy, 127, oy + 15), fill=c)
        hi = tint(c, 28)
        ink = tint(c, -26)
        pen.line([(1, oy + 2), (38, oy + 2), (42, oy + 4), (94, oy + 4), (98, oy + 2), (126, oy + 2)], fill=tint(c, 16))
        pen.line([(2, oy + 13), (84, oy + 13), (90, oy + 11), (125, oy + 11)], fill=tint(c, -16))

        if wid in ("copperhead_rf", "bully_smg") and k in (TRIM, MARK, EDGE):
            for cx in range(8, 118, 8):
                for cy in (4, 8):
                    if ((cx // 8) + (cy // 4)) % 2 == 0:
                        pen.rectangle((cx, oy + cy, cx + 6, oy + cy + 3), fill=mark_c if k != MARK else trim_c)
        elif wid == "biotoxic_disinjector":
            for x in range(6, 120, 18):
                pen.line([(x, oy + 13), (x + 5, oy + 8), (x + 9, oy + 4), (x + 15, oy + 6)], fill=ink, width=2)
                pen.rectangle((x + 8, oy + 3, x + 10, oy + 5), fill=accent)
        elif wid in ("v00_zeus_rg", "v85_circuit_breaker"):
            for x in range(10, 118, 16):
                pen.polygon([(x, oy + 12), (x + 5, oy + 4), (x + 9, oy + 4), (x + 4, oy + 12)], fill=hi if k != PLATE else trim_c)
            pen.rectangle((56, oy + 6, 76, oy + 9), fill=accent)
        else:
            for x in (14, 22, 30, 38):
                pen.rectangle((x, oy + 5, x + 3, oy + 10), fill=ink)
            for x in (82, 92, 102):
                pen.rectangle((x, oy + 6, x + 5, oy + 9), fill=hi)
            pen.rectangle((58, oy + 5, 68, oy + 6), fill=mark_c)
            pen.rectangle((58, oy + 9, 64, oy + 10), fill=accent)

    return mat, detail


def export_marathon_weapon(w70, spec: dict) -> dict:
    wid = spec["id"]
    kind, length, optic, action, reload_kind = spec["sculpt"]
    dummy_pal = "5a6373 98a2b3 3d4452 f2f5fa"
    sculpt = w70.Sculpt((wid, kind, length, dummy_pal, optic, action, reload_kind))
    sculpt.colors = [hex_rgb(h) for h in spec["colors"]]

    SCULPT_FUNCS[wid](sculpt)
    rear_t = marathon_sight(sculpt, spec)

    for e in sculpt.pieces:
        for side in ("from", "to"):
            for coord in e[side]:
                assert -16.0 <= coord <= 32.0, f"{wid} element {e['name']} out of [-16,32]: {e}"
        if "rotation" in e:
            ang = e["rotation"]["angle"]
            assert ang in LEGAL_ANGLES, f"{wid} element {e['name']} illegal vanilla rotation angle {ang}"

    assert {"body", "load", "action"} == set(sculpt.group_names), (wid, set(sculpt.group_names))
    assert set(sculpt.contact) == {"grip", "support", "loader"}, (wid, set(sculpt.contact))

    # Strict 0.42x0.42 ADS Ray Tunnel Verification!
    w70.verify_ray(sculpt)

    # Strict 3D OBB Zero-Floating Geometry Verification (Rest + Peak Animated Poses)!
    verify_zero_floating_geometry(sculpt)

    mat, finish = paint_marathon(sculpt, spec)
    texdir = ASSETS / "textures/item"
    texdir.mkdir(parents=True, exist_ok=True)
    paths = [texdir / f"{wid}.png", texdir / f"{wid}_finish.png"]
    mat.save(paths[0])
    finish.save(paths[1])

    textures = {
        "all": f"destiny2mc:item/{wid}",
        "detail": f"destiny2mc:item/{wid}_finish",
        "particle": f"destiny2mc:item/{wid}",
    }

    def xf(rot, trans, sc):
        return {"rotation": rot, "translation": trans, "scale": [round(sc, 4)] * 3}

    gui_s = 0.78 if kind == "slab" else min(0.86, 16.8 / sculpt.length)
    display = {
        "gui": xf([11, 68, -13], [0, -0.2, 0], gui_s),
        "ground": xf([0, 0, 0], [0, 3, 0], 0.48),
        "fixed": xf([0, 90, 0], [0, 0, 0], gui_s),
    }
    for hand in ("left", "right"):
        display[f"thirdperson_{hand}hand"] = xf([74, 0, 0], [0, 1, 1.8], 0.65)
        display[f"firstperson_{hand}hand"] = xf([0, 0, 0], [0, -1, 0], 0.70)

    item_model = {
        "credit": "Ageless Arsenals 8.0 | Marathon Tau Ceti Sculpt (Pass-4 Zero-Float)",
        "ambientocclusion": False,
        "textures": textures,
        "display": display,
        "elements": sculpt.pieces,
    }
    w70.write(ASSETS / "models/item" / f"{wid}.json", item_model)

    for gn in ("body", "action", "load"):
        sub = {
            "textures": textures,
            "ambientocclusion": False,
            "elements": [e for g, e in zip(sculpt.group_names, sculpt.pieces) if g == gn],
        }
        w70.write(ASSETS / "models/armory" / wid / f"{gn}.json", sub)

    BB_DIR.mkdir(parents=True, exist_ok=True)
    uid = lambda s: str(uuid.uuid5(uuid.NAMESPACE_URL, f"ageless-arsenals/marathon/{wid}/{s}"))
    group_ids = {g: [] for g in ("body", "action", "load")}
    cubes = []
    for i, (e, gname) in enumerate(zip(sculpt.pieces, sculpt.group_names)):
        ident = uid(str(i))
        group_ids[gname].append(ident)
        r = e.get("rotation", {})
        angles = [0.0, 0.0, 0.0]
        if r:
            angles["xyz".index(r["axis"])] = r["angle"]
        cube = {
            **deepcopy(e), "uuid": ident, "type": "cube", "armory_order": i,
            "box_uv": False, "origin": r.get("origin", [8, 8, 8]), "rotation": angles, "rescale": False,
        }
        for face in cube["faces"].values():
            face["texture"] = 1 if face["texture"] == "#detail" else 0
        cubes.append(cube)
    images = [
        {"name": p.name, "id": s, "uuid": uid(s),
         "source": "data:image/png;base64," + base64.b64encode(p.read_bytes()).decode(),
         "mode": "bitmap", "uv_width": 16, "uv_height": 16}
        for p, s in zip(paths, ("all", "detail"))
    ]
    outliner = [
        {"name": g, "origin": [8, 8, 8], "uuid": uid(g), "children": ids,
         "export": True, "visibility": True, "isOpen": False}
        for g, ids in group_ids.items()
    ]
    w70.write(BB_DIR / f"{wid}.bbmodel", {
        "meta": {"format_version": "4.10", "model_format": "java_block", "box_uv": False},
        "name": wid, "resolution": {"width": 16, "height": 16},
        "elements": cubes, "outliner": outliner, "textures": images, "display": display,
    })

    fit_row = w70.fit(sculpt)
    size = 0.76 if kind == "slab" else 0.79
    fit_row["scale"] = size
    eye = (rear_t - 12.0) * sculpt.length / 24.0 / 16.0 * size
    distance = {"scope": 0.26, "reflex": 0.36, "open": 0.44}[optic]
    fit_row["ads_z"] = round(-distance - eye, 5)
    print(f"  [OK] {wid:22s} | {len(sculpt.pieces):2d} elements | {action:6s} + {reload_kind:5s} | 0 floating (rest+anim) | ADS clear")
    return fit_row


def main() -> None:
    w70 = load_module("weapons70", REPO / "tools/weapon-art/weapons70.py")

    # 1. Update armory_manifest.json (idempotent update/append of 16 Marathon weapons)
    manifest_path = DATA / "armory_manifest.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    by_id = {w["id"]: i for i, w in enumerate(manifest["weapons"])}
    manifest_keys = (
        "id", "name", "frame", "archetype", "element", "exotic", "special",
        "magazine", "reload", "damage", "precision", "range", "zoom", "kick",
        "automatic", "rpm", "cadence", "burst", "pellets", "hip_spread", "ads_spread",
        "trait", "description",
    )
    for spec in MARATHON_WEAPONS:
        entry = {k: spec[k] for k in manifest_keys}
        if spec["id"] in by_id:
            manifest["weapons"][by_id[spec["id"]]] = entry
        else:
            manifest["weapons"].append(entry)
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # 2. Update ageless_pools.json with curated 4x4 Marathon Barrel/Mag/Chip pools (701..912)
    pools_path = ASSETS / "perks/ageless_pools.json"
    pools = json.loads(pools_path.read_text(encoding="utf-8"))
    for spec in MARATHON_WEAPONS:
        pools[spec["id"]] = spec["pools"]
    pools_path.write_text(json.dumps(pools, indent=2) + "\n", encoding="utf-8")

    # 3. Parse existing SightFit.java & WeaponHandFit.java rows and export all 16 Marathon models
    sight_src = (JAVA / "com/jax/destiny2mc/client/SightFit.java").read_text(encoding="utf-8")
    hand_src = (JAVA / "com/jax/destiny2mc/client/WeaponHandFit.java").read_text(encoding="utf-8")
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

    row_index_by_id = {r["id"]: idx for idx, r in enumerate(rows)}
    print("=== Exporting 16 Marathon Pass-4 Zero-Float True-Gray 3D Weapon Sculpts ===")
    for spec in MARATHON_WEAPONS:
        fit_row = export_marathon_weapon(w70, spec)
        if spec["id"] in row_index_by_id:
            rows[row_index_by_id[spec["id"]]] = fit_row
        else:
            row_index_by_id[spec["id"]] = len(rows)
            rows.append(fit_row)

    # Re-order Marathon entries in SightFit/WeaponHandFit only if needed? NEVER reorder existing indices!
    # SightFit/WeaponHandFit MUST match WeaponSpec.ALL order (52 base + armory_manifest.json order).
    manifest_order = [r["id"] for r in rows[:52]] + [w["id"] for w in manifest["weapons"]]
    by_row_id = {r["id"]: r for r in rows}
    rows = [by_row_id[wid] for wid in manifest_order]

    expected_total = 52 + len(manifest["weapons"])
    assert len(rows) == expected_total, f"Row mismatch: {len(rows)} vs {expected_total}"
    w70.java_tables(JAVA, rows)
    print(f"[SightFit & WeaponHandFit] Regenerated {len(rows)} synchronized weapon entries (indices 0..{len(rows)-1}).")

    # 4. Write Zero-Netherite Gunsmith Blueprints for the 15 non-Exotics (and ensure ZERO Exotic recipes exist!)
    gs_dir = DATA / "recipe/gunsmith"
    gs_dir.mkdir(parents=True, exist_ok=True)
    blueprint_count = 0
    for spec in MARATHON_WEAPONS:
        wid = spec["id"]
        rec_file = gs_dir / f"{wid}.json"
        if spec["exotic"] or spec["costs"] is None:
            if rec_file.exists():
                rec_file.unlink()
            continue
        rec_file.write_text(json.dumps({
            "type": "destiny2mc:gunsmith",
            "result": f"destiny2mc:{wid}",
            "costs": [{"item": it, "count": ct} for it, ct in spec["costs"]],
        }, indent=2) + "\n", encoding="utf-8")
        blueprint_count += 1
    print(f"[Gunsmith Blueprints] Wrote {blueprint_count} Zero-Netherite blueprints (0 Exotic direct-craft recipes).")

    # 5. Update en_us.json localization
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text(encoding="utf-8"))
    lang["itemGroup.destiny2mc.marathon"] = "Marathon: Tau Ceti Arsenal"
    for spec in MARATHON_WEAPONS:
        lang[f"item.destiny2mc.{spec['id']}"] = spec["name"]
    lang_path.write_text(json.dumps(dict(sorted(lang.items())), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"[Localization] Updated en_us.json ({len(lang)} entries total).")

    # 6. Write /data/destiny2mc/weapon_programs/<id>.json for all 16 Marathon weapons (required by WeaponPrograms.<clinit>)
    wp_defs = {
        "ce_tactical_sidearm": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 4},
        "overrun_ar": {"version": 1, "trigger": "automatic", "delivery": "ray", "fx": "kinetic", "cooldown": 2},
        "copperhead_rf": {"version": 1, "trigger": "automatic", "delivery": "ray", "fx": "kinetic", "cooldown": 1},
        "misriah_2442": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 18, "count": 8, "pattern": "cone", "angle": 2.4},
        "m77_assault_rifle": {"version": 1, "trigger": "automatic", "delivery": "ray", "fx": "kinetic", "cooldown": 2},
        "impact_har": {"version": 1, "trigger": "automatic", "delivery": "ray", "fx": "solar", "cooldown": 3},
        "bully_smg": {"version": 1, "trigger": "automatic", "delivery": "ray", "fx": "kinetic", "cooldown": 2},
        "magnum_mc": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 8},
        "wstr_combat_shotgun": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 10, "count": 9, "pattern": "cone", "angle": 4.2},
        "repeater_hpr": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 12},
        "longshot": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 17, "pierce": 2},
        "conquest_lmg": {"version": 1, "trigger": "automatic", "delivery": "ray", "fx": "kinetic", "cooldown": 3},
        "stryder_m1t": {"version": 1, "trigger": "press", "delivery": "ray", "fx": "kinetic", "cooldown": 6},
        "v00_zeus_rg": {"version": 1, "trigger": "charge", "delivery": "ray", "fx": "arc", "cooldown": 8, "charge_ticks": 16, "pierce": 4},
        "v85_circuit_breaker": {"version": 1, "trigger": "release", "delivery": "ray", "fx": "arc", "cooldown": 13, "charge_ticks": 17, "count": 8, "pattern": "ring", "angle": 1.7},
        "biotoxic_disinjector": {"version": 1, "trigger": "automatic", "feed": "capacitor", "recharge_ticks": 3, "delivery": "ray", "fx": "toxin", "cooldown": 2},
    }
    wp_dir = DATA / "weapon_programs"
    wp_dir.mkdir(parents=True, exist_ok=True)
    for wid, wdef in wp_defs.items():
        (wp_dir / f"{wid}.json").write_text(json.dumps(wdef, indent=2) + "\n", encoding="utf-8")
    print(f"[WeaponPrograms] Wrote {len(wp_defs)} weapon_programs/*.json definitions.")


if __name__ == "__main__":
    main()
