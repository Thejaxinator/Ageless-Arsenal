#!/usr/bin/env python3
"""26 Unique Reference-Inspired Sculpted Destiny 2 Weapons & Custom 128x128 Detail Paint for Ageless Arsenal 8.0.

Enforces strict Minecraft 1.21.1 vanilla model rotation angles {-45, -22.5, 0, 22.5, 45},
[-16, 32] coordinate bounds, 100% unobstructed ADS ray channels (verify_ray), custom 128x128
detail paint per weapon/faction, and 1:1 visual scale parity with the rest of Ageless Arsenal.
"""
from __future__ import annotations

import base64
from copy import deepcopy
import json
import random
import uuid
from pathlib import Path
from PIL import Image, ImageDraw

DARK, PLATE, TRIM, STEEL, LIGHT, RUBBER, EDGE, MARK = range(8)
LEGAL_ANGLES = {-45, -45.0, -22.5, 0, 0.0, 22.5, 45, 45.0}


def tint(c: tuple[int, int, int], delta: int) -> tuple[int, int, int]:
    return tuple(min(255, max(0, ch + delta)) for ch in c)


# ==============================================================================
# SECTION 2: STARTERS & FALLEN / HIVE ADDITIONS (6 UNIQUE SCULPTS)
# ==============================================================================
def khvostov_7g_02(w):
    """Golden Age stamped steel service rifle: wood handguard, exposed gas tube, curved mag, skeleton stock."""
    b = w.body
    w.barrel(3.4, 7.6, 1.08, 1.08, y=8.55)
    b("gas_tube", 9.48, 5.8, 0.72, 0.68, 6.2, STEEL)
    b("gas_block_collar", 9.02, 2.85, 1.28, 1.95, 0.95, STEEL)
    b("bayonet_lug", 7.82, 2.85, 0.68, 0.62, 0.92, DARK)
    # Ribbed walnut/timber handguard + steel barrel bands
    b("wood_handguard_lower", 8.18, 7.8, 2.18, 1.58, 6.4, TRIM, paint=True)
    b("wood_handguard_upper", 9.35, 8.0, 1.76, 0.88, 5.6, TRIM, paint=True)
    for t in (5.6, 7.6, 9.6):
        b("handguard_ferrule", 8.65, t, 2.30, 2.15, 0.42, STEEL)
    # Stamped steel receiver + ribbed dust cover
    b("stamped_receiver", 8.55, 13.8, 2.48, 2.45, 7.2, PLATE, paint=True)
    b("dust_cover_spine", 9.95, 13.9, 1.96, 0.68, 6.8, STEEL, paint=True)
    for t in (11.8, 13.4, 15.0):
        w.twin("dust_rib", 1.02, 9.82, t, 0.22, 0.48, 0.72, EDGE)
    # Skeletonized tubular triangle stock + rubber buttpad
    b("stock_trunnion", 8.45, 17.8, 2.20, 2.10, 1.4, STEEL)
    b("skeleton_upper_strut", 9.15, 20.6, 1.28, 0.68, 5.8, STEEL)
    b("skeleton_lower_strut", 7.45, 20.4, 1.22, 0.65, 5.8, STEEL, 22.5)
    b("skeleton_cross_brace", 8.35, 20.8, 1.15, 1.85, 0.55, DARK)
    b("buttplate", 8.20, 23.35, 1.85, 3.25, 0.85, RUBBER)
    w.twin("cracked_ring_ear", 1.18, 10.65, 2.85, 0.24, 1.55, 0.52, EDGE)
    w.handle(16.5, 5.75, TRIM)
    w.fore(7.8, 7.15, TRIM)
    w.carrier(13.4, 9.25, 1.34)
    w.cell(11.3, 5.45, 1.62, 4.15, 2.55, STEEL, -22.5)
    b("mag_toe_curve", 3.55, 10.55, 1.66, 0.95, 2.55, DARK, -22.5, g="load")


def marshal_a0(w):
    """Last City Vanguard angular flat-top carbine: vented quad rail, SOPMOD stock, angled magwell."""
    b = w.body
    w.barrel(2.4, 5.2, 1.18, 1.18, y=8.65)
    b("flash_cage", 8.65, 0.35, 1.48, 1.48, 1.35, DARK)
    b("quad_rail_shroud", 8.70, 6.9, 2.34, 2.28, 7.4, PLATE, paint=True)
    b("picatinny_top_rail", 10.02, 10.8, 1.52, 0.42, 14.8, STEEL)
    for t in (4.2, 5.8, 7.4, 9.0):
        w.twin("rail_vent_port", 1.20, 8.72, t, 0.22, 0.86, 0.88, DARK)
        b("picatinny_lug", 10.28, t, 1.42, 0.22, 0.45, DARK)
    b("upper_receiver", 8.95, 13.6, 2.58, 2.15, 6.8, PLATE, paint=True)
    b("lower_magwell", 7.35, 12.1, 2.32, 1.85, 3.2, STEEL, -22.5)
    w.twin("vanguard_flank_plate", 1.34, 8.85, 14.0, 0.22, 1.45, 4.8, TRIM, paint=True)
    b("buffer_tube", 8.95, 19.6, 1.36, 1.32, 5.8, STEEL)
    b("sopmod_cheek", 9.15, 20.8, 2.35, 1.42, 5.2, PLATE, paint=True)
    b("stock_latch_web", 7.55, 21.2, 1.42, 1.85, 3.8, TRIM, -22.5)
    b("tactical_buttpad", 8.35, 23.3, 2.18, 3.35, 0.82, RUBBER)
    w.handle(15.9, 5.75, RUBBER)
    w.fore(7.0, 7.20, RUBBER)
    w.carrier(13.8, 9.25, 1.38)
    w.cell(11.6, 5.15, 1.58, 3.95, 2.35, TRIM, -22.5)
    w.twin("status_led", 1.36, 9.45, 15.6, 0.14, 0.28, 0.55, LIGHT, glow=True)


def ded_acumen(w):
    """Common trench pump-action scattergun: single heavy barrel over full-length tube mag & ribbed wood pump."""
    b = w.body
    w.barrel(5.8, 12.2, 1.38, 1.38, y=9.15, m=STEEL)
    # Perforated trench heat-shield over upper barrel + full-length underbarrel tubular magazine
    for t in (2.2, 4.0, 5.8, 7.6, 9.4):
        b("trench_heatshield_ring", 9.45, t, 1.62, 0.92, 0.95, DARK)
    b("vent_barrel_rib", 10.02, 6.2, 0.72, 0.32, 11.4, STEEL)
    b("underbarrel_mag_tube", 7.62, 6.4, 1.24, 1.24, 11.2, STEEL)
    b("mag_end_cap", 7.62, 0.65, 1.36, 1.36, 0.75, TRIM)
    b("barrel_clamp_bracket", 8.38, 2.4, 1.52, 2.95, 0.68, DARK)
    # Ribbed timber corncob pump slide
    b("corncob_pump_body", 7.45, 7.6, 2.18, 1.65, 4.9, TRIM, g="action", paint=True)
    for dt in (-1.6, -0.5, 0.6, 1.7):
        b("pump_groove_ring", 7.45, 7.6 + dt, 2.32, 1.75, 0.34, DARK, g="action")
    w.twin("pump_action_bar", 0.92, 7.85, 10.8, 0.18, 0.35, 3.2, STEEL, g="action")
    b("shotgun_receiver", 8.68, 14.3, 2.46, 2.68, 6.8, PLATE, paint=True)
    w.box("brass_ejection_port", 1.25, 9.05, 13.8, 0.16, 0.92, 2.65, MARK)
    w.box("side_shell_saddle", -1.32, 8.75, 14.2, 0.32, 1.35, 3.85, DARK)
    for st in (12.9, 13.8, 14.7, 15.6):
        w.box("spare_buckshot_shell", -1.52, 8.75, st, 0.28, 1.22, 0.48, LIGHT)
    b("stock_wrist", 7.55, 18.2, 1.82, 2.05, 3.2, TRIM, 22.5, paint=True)
    b("wooden_buttstock", 7.65, 21.2, 2.12, 2.95, 5.4, TRIM, paint=True)
    b("recoil_pad", 7.48, 23.6, 2.18, 3.35, 0.75, RUBBER)
    w.contact["grip"] = (0, 6.95, 17.8)
    w.contact["support"] = (0, 7.15, 7.6)
    w.gate(14.2)


def six_dreg_pride(w):
    """House of Wolves Fallen Arc Hand Cannon: twin shock prongs, ether coils, side-out Arc cylinder."""
    b = w.body
    w.barrel(4.8, 9.4, 1.32, 1.32, y=8.95, m=STEEL)
    b("upper_shock_prong", 10.12, 3.6, 1.15, 0.62, 8.2, PLATE, paint=True)
    b("lower_shock_prong", 7.35, 4.4, 1.35, 0.85, 8.8, TRIM, paint=True)
    for s in (-1, 1):
        w.box("muzzle_arc_fork", s * 0.98, 8.95, 0.45, 0.36, 1.65, 2.4, TRIM, s * 22.5, axis="y")
        w.box("arc_electrode_tip", s * 1.15, 8.95, -0.55, 0.26, 0.95, 0.95, LIGHT, glow=True)
    for t in (2.6, 4.4, 6.2, 8.0):
        w.twin("ether_coil_wrap", 1.12, 8.85, t, 0.45, 1.75, 0.58, LIGHT, glow=True)
    b("eliksni_frame_bridge", 9.85, 13.5, 2.05, 0.75, 7.4, PLATE)
    b("lower_cradle", 7.15, 13.6, 2.15, 0.85, 7.6, STEEL)
    b("arc_cylinder_core", 8.53, 13.2, 2.95, 2.45, 4.4, PLATE, g="load", paint=True)
    b("arc_cylinder_glow", 8.53, 13.2, 3.12, 1.15, 3.2, LIGHT, g="load", glow=True)
    w.twin("cylinder_flute", 1.52, 8.53, 13.2, 0.16, 0.52, 3.4, DARK, g="load")
    b("rear_backstrap", 8.65, 17.8, 2.12, 2.25, 3.2, PLATE, paint=True)
    b("spurred_hammer", 10.15, 18.8, 0.74, 1.25, 1.45, TRIM, 22.5, g="action")
    w.handle(18.5, 5.55, RUBBER)
    b("pommel_lanyard_ring", 3.45, 19.6, 1.15, 0.75, 1.15, TRIM)
    w.contact["support"] = (0, 6.85, 14.5)
    w.contact["loader"] = (0, 8.53, 13.2)


def murmur(w):
    """Hive-spliced Dark Below Fusion Rifle: olive Vanguard frame encased in jagged chitin ribs & soulfire coils."""
    b = w.body
    b("upper_fusion_rail", 9.55, 5.8, 1.62, 0.85, 11.4, STEEL)
    b("lower_fusion_rail", 7.35, 6.4, 1.98, 1.05, 11.8, PLATE, paint=True)
    w.charge(6.2, 8.48, 1.48, 1.12, 8.8)
    for idx, t in enumerate((2.2, 4.4, 6.6, 8.8, 10.8)):
        w.twin("chitin_rib_arch", 1.32, 8.55, t, 0.56, 2.75 - idx * 0.10, 0.98, TRIM, 22.5, paint=True)
    w.twin("muzzle_bone_fang", 1.08, 8.45, 0.55, 0.48, 1.35, 2.35, MARK, 22.5)
    b("spliced_receiver", 8.55, 14.2, 2.86, 2.78, 7.6, PLATE, paint=True)
    b("ossified_spine_crest", 10.12, 13.8, 1.55, 0.72, 6.8, TRIM)
    for t in (12.2, 14.0, 15.8):
        w.twin("soulfire_vent", 1.50, 8.75, t, 0.18, 0.55, 0.82, LIGHT, glow=True)
    w.rifle_stock(20.4, 8.35, True, PLATE)
    w.handle(16.8, 5.75, RUBBER)
    w.fore(8.2, 6.65, TRIM)
    w.cell(12.8, 5.95, 2.25, 2.10, 3.65, TRIM)


def zaoulis_bane(w):
    """King's Fall Organic Hive Hand Cannon: curved calcified bone jaws, exposed Solar marrow drum, hooked spine."""
    b = w.body
    for s in (-1, 1):
        w.box("calcified_jaw", s * 0.88, 9.05, 5.2, 0.78, 2.15, 10.2, PLATE, paint=True)
        w.box("anterior_fang", s * 0.82, 8.85, 0.25, 0.52, 1.45, 2.2, TRIM, 22.5)
        w.box("cheek_chitin_spur", s * 1.18, 9.25, 8.6, 0.36, 1.15, 3.4, TRIM, -22.5)
    b("dorsal_bone_ridge", 10.15, 5.8, 1.35, 0.65, 9.4, TRIM)
    b("ventral_keel_bone", 7.45, 6.2, 1.45, 0.88, 9.6, STEEL)
    b("solar_barrel_nerve", 8.88, 4.8, 0.82, 0.86, 9.2, LIGHT, glow=True)
    for t in (11.6, 13.4, 15.2):
        w.twin("rib_cage_strut", 1.55, 8.65, t, 0.38, 2.55, 0.68, TRIM, -22.5)
    b("marrow_cylinder", 8.55, 13.4, 2.75, 2.42, 4.5, PLATE, g="load", paint=True)
    b("solar_chamber_heart", 8.55, 13.4, 2.92, 1.05, 3.1, LIGHT, g="load", glow=True)
    b("chitin_hammer", 10.22, 18.6, 0.68, 1.35, 1.55, LIGHT, 22.5, g="action", glow=True)
    b("caudal_bone_spur", 9.15, 18.4, 2.05, 1.95, 3.4, PLATE, -22.5, paint=True)
    w.handle(18.6, 5.45, TRIM)
    b("grip_talon_heel", 3.65, 19.6, 1.48, 1.15, 2.25, TRIM, 22.5)
    w.contact["support"] = (0, 6.8, 14.2)
    w.contact["loader"] = (0, 8.55, 13.4)


# ==============================================================================
# SECTION 3: VEX, CABAL, TAKEN, SCORN & DREAD FACTION ARSENAL (11 UNIQUE SCULPTS)
# ==============================================================================
def strangers_rifle(w):
    """Exo Stranger's chronometric Vex-tech bullpup pulse rifle: cutaway brass frame, stepped fins, arc cables."""
    b = w.body
    w.barrel(2.8, 6.2, 1.18, 1.28, y=8.75, m=STEEL)
    b("bronze_forebody", 8.72, 7.8, 2.28, 2.22, 8.8, PLATE, paint=True)
    for i, t in enumerate((2.8, 4.4, 6.0, 7.6, 9.2, 10.8)):
        b("chronometric_fin", 9.88 - i * 0.03, t, 2.52, 0.52, 0.68, TRIM, -22.5)
    w.twin("temporal_conduit", 1.28, 8.45, 10.6, 0.24, 0.36, 11.8, LIGHT, glow=True)
    w.twin("brass_coupler_ring", 1.34, 8.45, 6.2, 0.36, 0.72, 0.65, TRIM)
    b("upper_receiver_deck", 9.35, 15.6, 2.38, 1.48, 8.6, PLATE, paint=True)
    b("lower_thumbhole_bar", 6.45, 16.8, 1.38, 0.72, 6.4, STEEL, -22.5)
    b("bullpup_breech_block", 8.35, 20.6, 2.48, 2.95, 5.2, PLATE, paint=True)
    b("butt_plate", 8.10, 23.4, 2.32, 3.45, 0.85, RUBBER)
    w.handle(13.8, 5.65, RUBBER)
    w.fore(6.8, 7.18, STEEL)
    w.carrier(14.8, 9.32, 1.32)
    w.cell(19.8, 5.55, 1.68, 3.65, 2.95, TRIM, 22.5)


def chroniton_trace_carbine(w):
    """Vex Legendary Dual-Element Trace Rifle: triangular brass emitter cowls & suspended radiolarian prism."""
    b = w.body
    b("emitter_focal_ring", 8.75, 1.2, 1.95, 1.95, 1.15, TRIM)
    b("muzzle_prism_aperture", 8.75, 0.45, 1.15, 1.15, 0.55, LIGHT, glow=True)
    b("dorsal_vex_blade", 10.05, 6.8, 1.32, 0.88, 11.8, PLATE, paint=True)
    b("ventral_vex_keel", 7.15, 7.4, 1.95, 0.95, 12.4, PLATE, paint=True)
    w.twin("lateral_brass_wing", 1.48, 8.75, 7.2, 0.52, 1.65, 10.6, TRIM, paint=True)
    for t in (3.4, 5.8, 8.2, 10.6):
        w.twin("radiolarian_rib", 1.68, 8.75, t, 0.22, 0.92, 0.55, LIGHT, glow=True)
    w.charge(7.0, 8.75, 1.55, 1.35, 7.6)
    b("chassis_monolith", 8.72, 15.2, 2.68, 2.85, 6.2, STEEL, paint=True)
    w.twin("vex_stock_fin", 1.05, 9.15, 20.4, 0.62, 1.85, 6.4, PLATE, -22.5, paint=True)
    b("lower_stock_spar", 7.15, 20.8, 1.45, 0.95, 5.8, TRIM)
    b("stock_end_block", 8.25, 23.3, 2.25, 2.95, 0.95, DARK)
    w.handle(15.8, 5.65, RUBBER)
    w.fore(7.6, 6.55, STEEL)
    w.cell(13.2, 5.85, 1.95, 2.35, 3.65, LIGHT)


def skyburners_annex_scout(w):
    """Cabal Solar Heavy Slug Scout: boxy Legionary blast shield receiver, side heat louvers, stubby slug brake."""
    b = w.body
    w.barrel(2.8, 5.8, 1.68, 1.62, y=8.72, m=STEEL)
    b("legion_muzzle_block", 8.72, 0.65, 2.45, 2.28, 1.85, DARK)
    b("armored_barrel_jacket", 8.75, 8.8, 3.25, 2.95, 9.2, PLATE, paint=True)
    w.twin("blast_cheek_shield", 1.78, 8.85, 7.8, 0.38, 2.65, 5.8, TRIM, paint=True)
    for t in (5.6, 7.2, 8.8, 10.4):
        w.twin("solar_exhaust_slit", 1.68, 8.85, t, 0.22, 0.68, 0.72, LIGHT, glow=True)
    b("breech_hull", 8.95, 15.4, 3.05, 2.85, 6.4, PLATE, paint=True)
    b("imperial_crest_rail", 10.48, 12.2, 2.05, 0.48, 11.2, TRIM)
    b("cabal_heavy_stock", 8.45, 20.8, 2.75, 2.95, 5.6, STEEL, paint=True)
    b("butt_bumper", 8.20, 23.5, 2.85, 3.35, 0.92, RUBBER)
    w.handle(16.6, 5.65, RUBBER)
    w.fore(7.4, 6.85, STEEL)
    w.carrier(14.6, 9.35, 1.72)
    w.cell(12.2, 5.35, 2.35, 3.85, 3.65, TRIM, -22.5)


def tusk_of_the_boar(w):
    """Iron Banner Cabal Strand Wave-Frame GL: wide thumper bore flanked by curved bronze boar tusks."""
    b = w.body
    b("grenade_launch_tube", 8.85, 5.8, 2.85, 2.85, 11.2, STEEL, paint=True)
    b("muzzle_collar", 8.85, 0.55, 3.18, 3.18, 1.25, TRIM)
    b("dark_thumper_bore", 8.85, -0.05, 2.25, 2.25, 0.24, DARK)
    for t in (3.4, 6.2, 9.0):
        b("barrel_iron_band", 8.85, t, 3.02, 3.02, 0.52, TRIM)
    # Sculpted forward-sweeping Bronze Boar Tusks on both flanks
    for s in (-1, 1):
        w.box("boar_tusk_root", s * 1.72, 8.15, 6.4, 0.68, 1.35, 5.8, TRIM, 22.5, paint=True)
        w.box("boar_tusk_curve", s * 1.85, 8.95, 2.2, 0.55, 1.15, 4.6, MARK, -22.5)
        w.box("boar_tusk_tip", s * 1.65, 9.95, -0.2, 0.38, 0.85, 2.2, EDGE, -45)
    w.charge(6.8, 8.85, 3.08, 0.95, 4.8)
    b("breech_receiver", 8.65, 14.2, 3.12, 2.95, 6.8, PLATE, paint=True)
    b("iron_banner_top_strap", 10.25, 13.5, 2.15, 0.45, 7.2, TRIM)
    w.twin("banner_medallion", 1.62, 8.85, 14.2, 0.22, 1.45, 1.45, MARK)
    w.rifle_stock(20.0, 8.15, False, PLATE)
    w.handle(16.5, 5.65, RUBBER)
    w.fore(6.8, 6.65, TRIM)
    w.cell(12.2, 5.85, 2.35, 2.45, 3.45, TRIM)


def stolen_will(w):
    """Taken-infused Fallen shotgun: twin over-under scatter barrels with jagged glowing Taken blight spikes."""
    b = w.body
    for y_off in (9.35, 7.95):
        b("scatter_tube", y_off, 5.8, 1.58, 1.32, 11.4, PLATE, paint=True)
        b("blight_muzzle_ring", y_off, 0.25, 1.78, 1.48, 0.85, LIGHT, glow=True)
        b("void_bore", y_off, -0.18, 1.05, 0.88, 0.18, DARK)
    for idx, (s, t, ang) in enumerate(((-1, 2.4, 22.5), (1, 4.2, -22.5), (-1, 6.8, 45), (1, 8.8, -45), (-1, 12.2, 22.5), (1, 14.0, -22.5), (-1, 16.2, 45), (1, 18.0, -45))):
        w.box(f"taken_spike_{idx}", s * 1.42, 9.55, t, 0.42, 1.95, 0.92, LIGHT if idx < 5 else TRIM, ang, glow=(idx < 5))
    b("blighted_pump", 7.05, 7.4, 2.35, 1.35, 4.6, TRIM, g="action", paint=True)
    b("corrupted_receiver", 8.65, 14.2, 2.65, 2.75, 6.6, PLATE, paint=True)
    w.rifle_stock(20.2, 8.20, True, PLATE)
    w.handle(16.6, 5.70, DARK)
    w.fore(7.4, 6.45, TRIM)
    w.gate(13.8)


def doom_of_chelchis(w):
    """King's Fall Hive/Taken Void Scout: bifurcated ossified prongs suspending a Void crystal barrel core."""
    b = w.body
    b("void_core_barrel", 8.75, 5.2, 0.95, 0.95, 11.2, LIGHT, glow=True)
    b("muzzle_focus_crown", 8.75, -0.25, 1.45, 1.45, 0.85, TRIM)
    for s in (-1, 1):
        w.box("ossified_flank_tusk", s * 1.28, 8.75, 6.4, 0.72, 1.95, 12.2, TRIM, paint=True)
        w.box("anterior_tusk_point", s * 1.15, 8.75, 0.35, 0.52, 1.25, 2.4, EDGE, s * 22.5, axis="y")
    for t in (3.8, 6.6, 9.4):
        b("bone_rib_clasp", 8.75, t, 2.95, 2.35, 0.58, PLATE)
    b("carapace_breech", 8.85, 14.8, 2.85, 2.75, 6.8, PLATE, paint=True)
    for t in (12.8, 14.6, 16.4):
        b("dorsal_vertebra", 10.35, t, 1.65, 0.65, 1.05, TRIM, -22.5)
    b("hollow_spine_stock", 8.95, 20.6, 2.15, 1.35, 6.2, TRIM, paint=True)
    b("ventral_bone_hook", 7.05, 20.8, 1.45, 0.95, 5.6, PLATE, 22.5)
    b("ossified_butt_heel", 8.05, 23.4, 2.35, 3.25, 0.95, DARK)
    w.handle(16.4, 5.65, DARK)
    w.fore(7.8, 7.15, TRIM)
    w.carrier(14.8, 9.25, 1.55)
    w.cell(12.6, 5.55, 1.95, 3.35, 3.15, TRIM, -22.5)


def indebted_kindness(w):
    """Warlord's Ruin Scorn Rocket-Assisted Sidearm: stubby oversized micro-rocket tube, pressure gauge & reciprocating slide."""
    b = w.body
    b("rocket_launch_barrel", 9.05, 5.8, 2.38, 2.38, 10.6, STEEL, paint=True)
    b("blast_muzzle_collar", 9.05, 0.55, 2.68, 2.68, 1.35, TRIM)
    b("rocket_bore", 9.05, -0.12, 1.72, 1.72, 0.22, DARK)
    for t in (2.8, 5.6, 8.4):
        b("barrel_scrap_strap", 9.05, t, 2.55, 2.55, 0.48, DARK)
    b("underbarrel_igniter", 7.35, 6.8, 1.75, 1.25, 8.4, PLATE, paint=True)
    b("igniter_spark_tip", 7.35, 2.1, 0.85, 0.85, 1.15, LIGHT, glow=True)
    w.box("scavenged_pressure_gauge", 1.38, 8.65, 9.8, 0.42, 1.45, 1.45, MARK)
    w.box("arc_gauge_face", 1.60, 8.65, 9.8, 0.12, 0.92, 0.92, LIGHT, glow=True)
    w.box("copper_feed_pipe", -1.32, 8.55, 7.6, 0.34, 0.45, 7.8, TRIM)
    b("breech_slide_hood", 9.65, 14.2, 2.52, 1.55, 7.2, PLATE, g="action", paint=True)
    w.twin("slide_cocking_ear", 1.35, 9.65, 16.8, 0.28, 1.15, 1.45, TRIM, g="action")
    b("pistol_lower_frame", 7.85, 14.8, 2.25, 1.65, 7.6, TRIM, paint=True)
    w.handle(17.6, 5.35, RUBBER)
    w.contact["support"] = (0, 6.85, 8.2)
    w.cell(12.2, 5.75, 1.68, 2.85, 2.65, LIGHT)


def hollow_denial(w):
    """Haunted Scorn/Nightmare Void Trace Rifle: curved scythe-ribbed shroud & glowing Nightmare Void core."""
    b = w.body
    b("void_emitter_nozzle", 8.75, 0.85, 1.85, 1.85, 1.65, STEEL)
    b("void_beam_aperture", 8.75, 0.05, 1.18, 1.18, 0.28, LIGHT, glow=True)
    w.charge(6.8, 8.75, 1.68, 1.42, 9.2)
    for idx, t in enumerate((2.8, 5.0, 7.2, 9.4, 11.6)):
        w.twin("nightmare_scythe_rib", 1.38, 8.75, t, 0.44, 2.55, 1.15, PLATE if idx % 2 == 0 else TRIM, -22.5, paint=True)
    b("ventral_scythe_keel", 6.65, 6.6, 0.62, 1.65, 9.8, EDGE, 22.5)
    b("scythe_chin_hook", 5.85, 2.2, 0.52, 1.45, 2.25, EDGE, -45)
    b("haunted_receiver", 8.82, 15.2, 2.75, 2.75, 6.6, PLATE, paint=True)
    b("silver_filigree_crest", 10.28, 14.8, 1.65, 0.45, 6.2, EDGE)
    w.rifle_stock(20.6, 8.35, True, PLATE)
    w.handle(16.4, 5.65, RUBBER)
    w.fore(7.8, 6.95, STEEL)
    w.cell(13.0, 5.75, 2.05, 2.45, 3.55, LIGHT)


def subjugators_shard(w):
    """Dread Rare Stasis Precision Bow: TRUE 26.4-unit tall vertical Pyramid Stasis bow matching Le Monarque scale!"""
    for s in (-1, 1):
        w.box("pyramid_recurve_limb", -1.45, 8.0 + s * 5.35, 12.6, 1.32, 9.1, 1.75, PLATE, 22.5 * s, paint=True)
        w.box("obsidian_limb_flange", -1.45, 8.0 + s * 6.85, 11.4, 0.85, 4.8, 0.95, DARK, 22.5 * s)
        w.box("stasis_crystal_tip", -1.45, 8.0 + s * 10.95, 15.9, 0.96, 4.6, 1.42, LIGHT, 45 * s, glow=True)
        w.box("stasis_shard_barb", -1.95, 8.0 + s * 9.45, 14.6, 0.45, 2.65, 0.85, LIGHT, 45 * s, glow=True)
        w.box("resonant_gold_ferrule", -1.45, 8.0 + s * 8.65, 14.2, 1.48, 1.15, 1.95, TRIM, 22.5 * s)
        w.box("cam_prism", -1.44, 8.0 + s * 12.25, 17.2, 1.42, 1.75, 1.75, DARK, 45, axis="y")
        w.box("hoarfrost_facet", -2.12, 8.0 + s * 5.8, 12.5, 0.24, 5.4, 0.72, LIGHT, 22.5 * s, glow=True)
        grp = "action" if s == 1 else "lower_string"
        w.box("upper_string" if s == 1 else "lower_string", -1.42, 8.0 + s * 6.13, 19.75, 0.22, 13.25, 0.24, LIGHT, -22.5 * s, g=grp, glow=True)
    w.box("obsidian_riser", -1.35, 8.0, 12.8, 1.55, 7.4, 2.45, STEEL, paint=True)
    w.box("riser_gold_spine", -1.35, 8.0, 11.3, 1.15, 6.2, 0.75, TRIM)
    w.box("grip_wrap", -0.95, 7.1, 13.6, 1.48, 3.7, 1.75, RUBBER)
    w.box("arrow_rest_shelf", -0.85, 7.65, 11.6, 1.25, 0.35, 1.45, TRIM)
    w.box("sight_ring_arm", -0.65, 11.4, 12.4, 1.25, 0.42, 0.95, TRIM)
    # Nocked Stasis crystal icicle shaft + diamond broadhead + fletching (LOAD = NOCK)
    w.box("stasis_arrow_shaft", -1.42, 8.0, 11.3, 0.30, 0.30, 21.8, STEEL, g="load")
    w.box("hoarfrost_broadhead", -1.42, 8.0, 0.35, 0.86, 0.88, 1.55, LIGHT, g="load", glow=True)
    w.box("broadhead_barb", -1.42, 8.0, 1.25, 1.22, 0.32, 1.05, LIGHT, g="load", glow=True)
    w.box("crystal_fletching", -1.42, 8.0, 21.4, 0.78, 0.82, 1.55, TRIM, g="load")
    w.contact["grip"] = (-1.1, 7.1, 13.6)
    w.contact["support"] = (-1.35, 8.0, 12.8)
    w.contact["loader"] = (-1.42, 8.0, 18.5)


def lubraes_ruin(w):
    """Rhulk's Dread Solar Raid Glaive: TRUE 35-unit Pyramid Polearm Glaive with split luster-gold halberd blade!"""
    b = w.body
    b("obsidian_haft", 7.88, 14.8, 1.06, 1.08, 19.8, STEEL, paint=True)
    for t in (6.4, 8.8, 11.8, 15.6, 19.2, 22.2):
        b("luster_gold_ring", 7.88, t, 1.48, 1.48, 0.55, TRIM)
    b("pyramid_butt_spike", 7.88, 23.4, 1.92, 1.85, 1.65, TRIM, 45)
    for s in (-1, 1):
        w.box("resonant_guard_wing", s * 1.55, 8.25, 8.2, 0.95, 1.85, 2.85, TRIM, s * 22.5, axis="y", paint=True)
        w.box("solar_wing_vane", s * 2.15, 8.45, 7.6, 0.36, 1.25, 2.15, LIGHT, s * 22.5, axis="y", glow=True)
        w.box("aft_counter_fin", s * 1.05, 8.05, 10.6, 0.42, 1.15, 2.45, PLATE, -s * 22.5, axis="y")
    w.charge(7.4, 8.35, 2.05, 1.15, 2.85)
    b("central_solar_fuller", 8.45, 3.6, 0.72, 1.18, 7.8, LIGHT, glow=True)
    b("spear_point", 8.48, -0.25, 0.56, 0.72, 2.15, LIGHT, glow=True)
    for i, t in enumerate((1.4, 2.9, 4.4, 5.9)):
        span = 1.35 + i * 0.44
        b("halberd_blade_core", 8.42, t, span, 0.92 + i * 0.18, 1.72, PLATE, paint=True)
        for s in (-1, 1):
            w.box("gilded_cutting_bevel", s * (span * 0.52), 8.48, t, 0.38, 0.85 + i * 0.14, 1.82, TRIM, s * 22.5, axis="y")
    w.twin("lubrae_sight_rune", 0.82, 9.25, 8.4, 0.16, 0.42, 1.65, LIGHT, glow=True)
    w.contact["grip"] = (0, 7.88, 16.2)
    w.contact["support"] = (0, 7.88, 10.8)
    w.cell(9.2, 7.55, 1.35, 1.42, 2.05, TRIM)


def critical_anomaly(w):
    """Salvation's Edge Dread Stasis Raid Sniper: monolithic Witness slabs, fluted Stasis barrel & veiled scope."""
    b = w.body
    b("stasis_fluted_barrel", 8.72, 5.2, 1.12, 1.12, 11.6, LIGHT, glow=True)
    b("harmonic_muzzle_fork", 8.72, -0.35, 1.88, 1.52, 1.25, TRIM)
    for s in (-1, 1):
        w.box("monolith_barrel_slab", s * 1.12, 8.72, 6.8, 0.58, 1.72, 11.2, PLATE, paint=True)
    for t in (2.4, 5.0, 7.6, 10.2):
        b("gold_resonance_collar", 8.72, t, 2.48, 2.05, 0.48, TRIM)
    b("witness_breech", 8.82, 14.8, 2.75, 2.65, 6.8, PLATE, paint=True)
    w.twin("ivory_draped_flank", 1.48, 8.65, 15.4, 0.32, 2.15, 5.6, MARK, -22.5, paint=True)
    b("geometric_stock_beam", 8.95, 20.6, 2.15, 1.45, 6.2, PLATE, paint=True)
    b("lower_harmonic_brace", 7.15, 20.8, 1.35, 0.92, 5.8, STEEL, 22.5)
    b("butt_monolith", 8.15, 23.5, 2.35, 3.25, 0.92, DARK)
    w.handle(16.8, 5.65, RUBBER)
    w.fore(8.2, 7.15, STEEL)
    w.carrier(15.2, 9.28, 1.52)
    w.cell(12.6, 5.65, 1.98, 2.95, 3.15, TRIM)


# ==============================================================================
# SECTION 4: SIVA SPLICE WEAPONS (5) & FLAGSHIP EXOTIC FIREARMS (4)
# ==============================================================================
def _add_siva_nodes(w, t_positions: tuple[float, ...], y_base: float = 8.75, span: float = 1.45):
    for idx, t in enumerate(t_positions):
        side = -1 if idx % 2 == 0 else 1
        w.box("siva_diamond_node", side * span, y_base, t, 0.62, 1.45, 1.45, DARK, 45, paint=True)
        w.box("siva_crimson_mite", side * (span + 0.22), y_base, t, 0.26, 0.68, 0.68, LIGHT, 45, glow=True)


def genesis_chain(w):
    """GENESIS CHAIN~: SIVA-spliced SUROS Auto Rifle with swept swan-neck receiver & obsidian SIVA cages."""
    b = w.body
    w.barrel(2.8, 6.2, 1.24, 1.24, y=8.75, m=STEEL)
    b("suros_shroud", 8.72, 8.2, 2.45, 2.25, 8.6, PLATE, paint=True)
    b("crimson_ventral_belly", 7.25, 8.8, 1.95, 0.95, 8.2, TRIM, paint=True)
    w.twin("siva_feeder_cable", 1.32, 9.15, 7.8, 0.26, 0.34, 8.8, LIGHT, glow=True)
    _add_siva_nodes(w, (4.4, 6.8, 9.2, 13.8, 16.4), 8.72, 1.36)
    b("suros_receiver", 8.88, 14.6, 2.55, 2.42, 6.4, PLATE, paint=True)
    b("swan_stock_arch", 8.95, 20.4, 2.15, 1.38, 6.2, TRIM, paint=True)
    b("thumbhole_bottom_chord", 6.65, 19.8, 1.42, 0.82, 6.0, DARK, 22.5)
    b("suros_buttpad", 8.05, 23.4, 2.25, 3.35, 0.88, RUBBER)
    w.handle(16.2, 5.65, DARK)
    w.fore(7.6, 6.85, STEEL)
    w.carrier(14.2, 9.28, 1.38)
    w.cell(12.0, 5.35, 1.68, 3.85, 2.65, TRIM, -22.5)


def chaos_dogma(w):
    """CHAOS DOGMA~: SIVA-spliced Omolon Scout Rifle with exposed glowing crimson SIVA liquid-nanite reservoir!"""
    b = w.body
    w.barrel(2.6, 5.8, 1.22, 1.22, y=8.72, m=STEEL)
    b("omolon_fore_frame", 8.62, 7.8, 2.32, 2.12, 8.2, PLATE, paint=True)
    for t in (4.6, 6.8, 9.0):
        w.twin("siva_exo_strut", 1.28, 8.72, t, 0.38, 2.25, 0.78, TRIM, 45)
    b("omolon_upper_bridge", 9.75, 14.2, 2.38, 0.95, 6.8, PLATE, paint=True)
    b("omolon_lower_cradle", 7.15, 14.4, 2.25, 0.95, 6.6, STEEL)
    b("siva_reservoir_cell", 8.55, 13.6, 2.45, 1.85, 3.25, LIGHT, g="load", glow=True)
    b("siva_cell_cage", 8.55, 13.6, 2.62, 0.65, 1.85, DARK, 45, g="load")
    _add_siva_nodes(w, (5.6, 11.4, 16.2), 8.70, 1.32)
    w.rifle_stock(20.4, 8.35, True, PLATE)
    w.handle(16.8, 5.65, RUBBER)
    w.fore(7.4, 7.05, STEEL)
    w.carrier(15.2, 9.25, 1.36)
    w.contact["loader"] = (0, 8.55, 13.6)


def quantiplasm(w):
    """QUANTIPLASM~: SIVA-spliced Foundry Shotgun with angular diamond cowling & twin crimson SIVA rails."""
    b = w.body
    w.barrel(4.2, 8.6, 1.52, 1.52, y=8.85, m=STEEL)
    b("diamond_muzzle_cowl", 8.85, 1.25, 2.68, 2.68, 2.35, PLATE, 45, axis="z", paint=True)
    w.twin("crimson_capacitor_rail", 1.38, 8.85, 6.8, 0.45, 0.95, 9.8, TRIM, paint=True)
    w.twin("nanite_rail_core", 1.56, 8.85, 6.8, 0.16, 0.42, 8.6, LIGHT, glow=True)
    b("siva_pump_slide", 7.15, 7.6, 2.48, 1.48, 4.6, TRIM, g="action", paint=True)
    _add_siva_nodes(w, (4.4, 9.4, 14.4, 17.2), 8.85, 1.42)
    b("spliced_receiver", 8.75, 14.4, 2.72, 2.75, 6.6, PLATE, paint=True)
    w.rifle_stock(20.2, 8.25, False, PLATE)
    w.handle(16.6, 5.65, RUBBER)
    w.fore(7.6, 6.55, DARK)
    w.gate(14.0)


def ex_machina(w):
    """EX MACHINA~: High-caliber SIVA anti-materiel sniper with rectangular tank brake & nanite-wrapped barrel."""
    b = w.body
    w.barrel(4.8, 10.6, 1.24, 1.24, y=8.75, m=STEEL)
    b("tank_muzzle_brake", 8.75, 0.25, 2.65, 1.72, 1.95, DARK)
    w.twin("brake_baffle_wall", 1.15, 8.75, 0.25, 0.28, 1.65, 1.85, TRIM)
    for i, t in enumerate((2.6, 4.4, 6.2, 8.0)):
        ang = 22.5 if i % 2 == 0 else -22.5
        b("siva_barrel_coil", 8.75, t, 1.78, 1.78, 0.52, LIGHT if i < 2 else TRIM, ang, glow=(i < 2))
    b("siva_chassis", 8.75, 13.8, 2.78, 2.68, 7.8, PLATE, paint=True)
    _add_siva_nodes(w, (10.4, 13.0, 15.6, 18.2), 8.75, 1.48)
    b("sniper_stock_spine", 8.95, 20.6, 2.05, 1.32, 6.2, PLATE, paint=True)
    b("monopod_butt_heel", 7.55, 22.8, 2.15, 2.85, 1.65, STEEL)
    b("recoil_pad", 8.25, 23.6, 2.25, 3.35, 0.78, RUBBER)
    w.handle(16.8, 5.65, RUBBER)
    w.fore(8.8, 7.15, TRIM)
    w.carrier(15.0, 9.28, 1.52)
    w.cell(12.2, 5.55, 1.95, 3.25, 3.25, TRIM)


def steel_medulla(w):
    """STEEL MEDULLA~: SIVA Hakke 4-burst bullpup pulse rifle with 4-port crown & diagonal SIVA armor plates."""
    b = w.body
    w.barrel(2.4, 5.4, 1.34, 1.34, y=8.75, m=STEEL)
    b("four_port_compensator", 8.75, 0.25, 1.78, 1.72, 1.35, TRIM)
    b("hakke_bullpup_shroud", 8.72, 8.2, 2.62, 2.48, 9.2, PLATE, paint=True)
    for t in (4.4, 6.8, 9.2, 11.6):
        w.twin("siva_armor_plate", 1.38, 8.72, t, 0.42, 2.35, 0.95, TRIM, 45, paint=True)
    _add_siva_nodes(w, (5.6, 8.0, 15.8, 18.4), 8.72, 1.45)
    b("bullpup_receiver", 8.85, 17.6, 2.68, 2.85, 8.4, PLATE, paint=True)
    b("butt_pad", 8.35, 23.3, 2.52, 3.45, 0.92, RUBBER)
    w.handle(13.6, 5.65, RUBBER)
    w.fore(6.8, 7.05, STEEL)
    w.carrier(14.8, 9.35, 1.45)
    w.cell(19.8, 5.45, 1.78, 3.85, 3.05, TRIM, 22.5)


def buried_bloodline(w):
    """Exotic Void Crossbow Sidearm: TRUE horizontal Twin-Limb Pistol Crossbow with iron stirrup & twin Void strings!"""
    b = w.body
    b("iron_nose_stirrup_bar", 8.45, -0.45, 2.65, 0.42, 0.55, STEEL)
    w.twin("stirrup_side_arm", 1.25, 8.45, 0.55, 0.36, 0.42, 2.1, STEEL)
    b("crossbow_flight_trough", 8.78, 8.2, 2.15, 1.45, 15.2, PLATE, paint=True)
    b("under_prod_brace", 7.42, 6.8, 1.55, 0.92, 9.8, STEEL)
    w.twin("gothic_ivory_flank", 1.18, 8.55, 11.2, 0.34, 1.95, 9.6, TRIM, paint=True)
    for t in (7.8, 10.6, 13.4):
        w.twin("brass_rivet_clasp", 1.36, 8.55, t, 0.18, 0.85, 0.65, MARK)
    # Wide HORIZONTAL swept crossbow prod limbs (x = +-1.2 .. +-4.8, y=8.65 -> ADS ray at y=12.15 100% clear!)
    for s in (-1, 1):
        w.box("prod_shoulder_block", s * 1.65, 8.65, 4.2, 1.45, 1.55, 2.15, TRIM)
        w.box("swept_crossbow_limb", s * 3.25, 8.65, 5.2, 3.15, 0.88, 1.15, STEEL, s * 22.5, axis="y", paint=True)
        w.box("upper_aux_limb", s * 2.85, 9.42, 4.9, 2.45, 0.45, 0.78, TRIM, s * 22.5, axis="y")
        w.box("limb_horn_tip", s * 4.65, 8.65, 6.4, 1.25, 0.72, 0.95, TRIM, s * 45, axis="y")
        w.box("void_bowstring", s * 2.45, 8.85, 8.6, 4.55, 0.24, 0.26, LIGHT, s * 22.5, axis="y", glow=True)
    for dy in (9.58, 8.12):
        b("void_quarrel_bolt", dy, 6.8, 0.42, 0.42, 10.8, LIGHT, g="action", glow=True)
        b("quarrel_broadhead", dy, 1.05, 0.82, 0.32, 1.25, EDGE, g="action")
    b("lock_breech_housing", 8.75, 16.8, 2.38, 2.35, 4.8, PLATE, paint=True)
    b("gothic_pommel_spur", 7.85, 19.6, 1.85, 1.45, 1.85, TRIM, -22.5)
    w.handle(17.4, 5.45, RUBBER)
    w.contact["support"] = (0, 7.25, 8.8)
    w.cell(12.2, 6.15, 1.85, 2.45, 3.25, LIGHT)


def anarchy(w):
    """Exotic Fallen Arc Heavy Grenade Launcher: huge ribbed 6-mine drum, twin copper Arc prongs & cloth wraps."""
    b = w.body
    b("mine_launch_barrel", 8.85, 4.6, 2.55, 2.55, 8.8, STEEL, paint=True)
    b("copper_muzzle_collar", 8.85, 0.35, 2.88, 2.88, 1.15, TRIM)
    b("dark_mine_bore", 8.85, -0.22, 2.05, 2.05, 0.22, DARK)
    for s in (-1, 1):
        w.box("arc_conductor_arm", s * 1.72, 8.85, 2.8, 0.52, 1.15, 6.8, TRIM, paint=True)
        w.box("copper_insulator_ring", s * 1.78, 8.85, 1.2, 0.72, 1.35, 0.68, MARK)
        w.box("tesla_prong_tip", s * 1.82, 8.85, -0.65, 0.38, 0.95, 2.15, LIGHT, glow=True)
        w.box("braided_hv_cable", s * 1.95, 7.65, 8.4, 0.32, 0.45, 7.2, LIGHT, glow=True)
    # Massive central 6-chamber radial revolving Arc mine drum + copper endplates
    import math as _m
    b("drum_central_axle", 8.35, 12.2, 2.45, 2.45, 6.4, DARK, g="load")
    for t_end in (9.3, 15.1):
        b("drum_copper_starplate", 8.35, t_end, 4.35, 4.35, 0.48, TRIM, 45, axis="z", g="load")
    for idx_c in range(6):
        ang_r = idx_c * _m.tau / 6.0
        cx = 1.48 * _m.cos(ang_r)
        cy = 8.35 + 1.48 * _m.sin(ang_r)
        w.box("mine_chamber_tube", cx, cy, 12.2, 1.38, 1.38, 5.6, PLATE, g="load", paint=True)
        w.box("arc_mine_cap", cx, cy, 9.8, 0.92, 0.92, 0.85, LIGHT, g="load", glow=True)
    w.charge(7.8, 9.65, 2.85, 0.95, 3.4)
    b("scavenged_rear_frame", 8.75, 17.4, 2.75, 2.55, 4.8, PLATE, paint=True)
    w.rifle_stock(20.8, 8.25, True, TRIM)
    w.handle(17.2, 5.55, RUBBER)
    w.fore(5.8, 6.85, TRIM)
    w.contact["loader"] = (0, 8.35, 12.2)


def osteo_striga(w):
    """Exotic Necrotic SMG: sculpted calcified ribcage arching over a glowing toxic-emerald necrotic core!"""
    b = w.body
    b("necrotic_ichor_core", 8.75, 6.8, 1.48, 1.42, 12.4, LIGHT, glow=True)
    for s in (-1, 1):
        w.box("flared_bone_jaw", s * 1.18, 8.75, 0.85, 0.72, 2.15, 2.85, TRIM, s * 22.5, axis="y", paint=True)
        w.box("anterior_bone_fang", s * 0.95, 8.65, -0.45, 0.42, 1.15, 1.45, EDGE, s * 22.5, axis="y")
    for i, t in enumerate((2.6, 4.3, 6.0, 7.7, 9.4, 11.1, 12.8)):
        w.twin("calcified_rib", 1.36, 8.72, t, 0.52, 2.55 - i * 0.05, 0.82, TRIM, 22.5, paint=True)
    b("vertebral_dorsal_ridge", 10.05, 8.6, 1.25, 0.58, 13.6, PLATE, paint=True)
    b("chitin_smg_receiver", 8.65, 15.6, 2.58, 2.55, 6.2, PLATE, paint=True)
    b("compact_bone_stock", 8.45, 20.6, 2.05, 2.25, 5.2, TRIM, paint=True)
    b("stock_talon_butt", 7.95, 23.2, 2.12, 2.95, 0.92, DARK)
    w.handle(16.4, 5.55, DARK)
    w.fore(7.6, 7.05, PLATE)
    w.carrier(14.6, 9.25, 1.42)
    w.cell(11.4, 5.35, 1.52, 3.95, 2.25, TRIM, -22.5)


def euphony(w):
    """Exotic Strand 3-Burst Linear Fusion: split obsidian/gold Witness tuning-fork rails & suspended Strand spindle."""
    b = w.body
    for s in (-1, 1):
        w.box("tuning_fork_rail", s * 1.22, 8.75, 5.8, 0.62, 1.52, 12.6, PLATE, paint=True)
        w.box("gilded_conductor_vane", s * 1.58, 8.75, 4.8, 0.28, 0.85, 10.4, TRIM, paint=True)
        w.box("anterior_spindle_tine", s * 1.05, 8.75, -0.35, 0.42, 0.95, 1.85, TRIM, s * 22.5, axis="y")
    b("ventral_obsidian_keel", 7.25, 7.4, 1.75, 0.85, 12.8, STEEL)
    w.charge(5.8, 8.75, 1.22, 1.22, 10.8)
    for t in (1.6, 4.2, 6.8, 9.4, 11.8):
        b("harmonic_gold_collar", 8.75, t, 2.75, 2.15, 0.45, TRIM)
        w.twin("strand_thread_filament", 0.78, 8.75, t, 0.16, 1.45, 0.35, LIGHT, glow=True)
    b("resonant_breech", 8.85, 15.2, 2.78, 2.68, 6.6, PLATE, paint=True)
    w.twin("sculpted_fin_crest", 1.45, 9.35, 14.8, 0.34, 1.65, 4.8, TRIM, -22.5)
    w.rifle_stock(20.6, 8.35, True, PLATE)
    w.handle(16.4, 5.65, RUBBER)
    w.fore(8.2, 6.85, TRIM)
    w.cell(13.0, 5.75, 1.95, 2.55, 3.45, LIGHT)


SCULPT_FUNCS = {
    "khvostov_7g_02": khvostov_7g_02,
    "marshal_a0": marshal_a0,
    "ded_acumen": ded_acumen,
    "six_dreg_pride": six_dreg_pride,
    "murmur": murmur,
    "zaoulis_bane": zaoulis_bane,
    "strangers_rifle": strangers_rifle,
    "chroniton_trace_carbine": chroniton_trace_carbine,
    "skyburners_annex_scout": skyburners_annex_scout,
    "tusk_of_the_boar": tusk_of_the_boar,
    "stolen_will": stolen_will,
    "doom_of_chelchis": doom_of_chelchis,
    "indebted_kindness": indebted_kindness,
    "hollow_denial": hollow_denial,
    "subjugators_shard": subjugators_shard,
    "lubraes_ruin": lubraes_ruin,
    "critical_anomaly": critical_anomaly,
    "genesis_chain": genesis_chain,
    "chaos_dogma": chaos_dogma,
    "quantiplasm": quantiplasm,
    "ex_machina": ex_machina,
    "steel_medulla": steel_medulla,
    "buried_bloodline": buried_bloodline,
    "anarchy": anarchy,
    "osteo_striga": osteo_striga,
    "euphony": euphony,
}

SIVA_IDS = {"genesis_chain", "chaos_dogma", "quantiplasm", "ex_machina", "steel_medulla"}


def paint_80(w, faction: str) -> tuple[Image.Image, Image.Image]:
    rng = random.Random(w.key)
    mat = Image.new("RGB", (16, 16))
    for i, c in enumerate(w.colors):
        ox, oy = (i % 4) * 4, (i // 4) * 8
        for y in range(8):
            for x in range(4):
                d = (7 if y == 0 else -7 if y == 7 else 0) + rng.choice((-3, -1, 0, 1, 3))
                if i == RUBBER and (x + y) % 2:
                    d -= 9
                mat.putpixel((ox + x, oy + y), tint(c, d))

    detail = Image.new("RGB", (128, 128))
    pen = ImageDraw.Draw(detail)
    accent = w.colors[LIGHT]
    trim_c = w.colors[TRIM]

    for k, c in enumerate(w.colors):
        oy = k * 16
        pen.rectangle((0, oy, 127, oy + 15), fill=c)
        hi = tint(c, 34)
        ink = tint(c, -36)
        pen.line([(1, oy + 2), (34, oy + 2), (40, oy + 4), (96, oy + 4), (104, oy + 2), (126, oy + 2)], fill=tint(c, 18))
        pen.line([(2, oy + 13), (82, oy + 13), (90, oy + 11), (125, oy + 11)], fill=tint(c, -20))

        if w.key in SIVA_IDS:
            for x in range(6, 122, 22):
                pen.polygon([(x, oy + 8), (x + 7, oy + 2), (x + 14, oy + 8), (x + 7, oy + 14)], fill=ink, outline=trim_c)
                pen.line([(x - 6, oy + 12), (x + 7, oy + 8), (x + 20, oy + 4)], fill=accent, width=1)
                pen.rectangle((x + 6, oy + 7, x + 8, oy + 9), fill=accent)
        elif w.key in ("khvostov_7g_02", "ded_acumen"):
            if k == TRIM:
                for y_off in (3, 6, 9, 12):
                    pen.line([(0, oy + y_off), (60, oy + y_off + 1), (127, oy + y_off)], fill=ink, width=1)
            else:
                for x in (14, 28, 42, 86, 102):
                    pen.rectangle((x, oy + 5, x + 4, oy + 10), outline=ink)
                    pen.point((x + 1, oy + 6), fill=hi)
        elif w.key == "marshal_a0":
            for x in (18, 30, 42, 84, 96):
                pen.polygon([(x, oy + 13), (x + 6, oy + 3), (x + 10, oy + 3), (x + 4, oy + 13)], fill=trim_c)
        elif faction == "fallen":
            for x in range(8, 120, 18):
                pen.line([(x, oy + 13), (x + 6, oy + 3), (x + 12, oy + 13)], fill=hi, width=2)
                pen.rectangle((x + 5, oy + 7, x + 7, oy + 9), fill=accent)
        elif faction == "hive":
            for x in range(6, 122, 16):
                pen.line([(x, oy + 14), (x + 4, oy + 9), (x + 6, oy + 3), (x + 11, oy + 2)], fill=hi, width=2)
                pen.line([(x + 3, oy + 11), (x + 9, oy + 7)], fill=ink, width=1)
                if x % 32 == 6:
                    pen.point((x + 6, oy + 6), fill=accent)
        elif faction == "vex":
            pen.line([(4, oy + 8), (28, oy + 8), (28, oy + 4), (58, oy + 4), (58, oy + 11), (96, oy + 11), (96, oy + 6), (124, oy + 6)], fill=accent, width=1)
            for x in (20, 50, 82, 110):
                pen.rectangle((x, oy + 5, x + 4, oy + 9), fill=ink)
        elif faction == "cabal":
            for x in (12, 24, 36, 82, 96):
                pen.polygon([(x, oy + 12), (x + 5, oy + 4), (x + 9, oy + 4), (x + 4, oy + 12)], fill=trim_c)
            pen.rectangle((54, oy + 6, 74, oy + 9), fill=hi)
        elif faction == "taken":
            for x in range(0, 126, 3):
                for _ in range(2):
                    ry = rng.randint(1, 14)
                    pen.rectangle((x, oy + ry, x + rng.randint(0, 2), oy + ry), fill=tint(accent, -rng.randint(10, 95)))
        elif faction == "scorn":
            for x in range(10, 120, 20):
                pen.line([(x, oy + 13), (x + 8, oy + 3)], fill=ink, width=3)
                pen.line([(x + 1, oy + 4), (x + 9, oy + 12)], fill=hi, width=1)
        elif faction == "dread":
            for x in range(6, 122, 10):
                pen.line([(x, oy + 3), (x, oy + 12)], fill=ink if (x // 10) % 2 else hi, width=1)
            pen.line([(8, oy + 8), (120, oy + 8)], fill=trim_c, width=1)

    return mat, detail


def export_weapon_80(w70, spec: dict, assets_dir: Path, bb_dir: Path) -> dict:
    wid = spec["id"]
    kind, length, pal, optic, action, reload_kind = spec["sculpt"]
    if wid == "subjugators_shard":
        kind, length, optic, action, reload_kind = "bow", 24, "open", "DRAW", "NOCK"
    elif wid == "lubraes_ruin":
        kind, length, optic, action, reload_kind = "glaive", 35, "open", "CHARGE", "CELL"
    elif wid == "buried_bloodline":
        kind, length, optic, action, reload_kind = "crossbow_sidearm", 21, "reflex", "BOLT", "CELL"

    sculpt = w70.Sculpt((wid, kind, length, pal, optic, action, reload_kind))
    SCULPT_FUNCS[wid](sculpt)
    if wid not in ("lubraes_ruin", "subjugators_shard"):
        sculpt.sight()

    for e in sculpt.pieces:
        for side in ("from", "to"):
            for coord in e[side]:
                assert -16.0 <= coord <= 32.0, f"{wid} element {e['name']} out of [-16,32]: {e}"
        if "rotation" in e:
            ang = e["rotation"]["angle"]
            assert ang in LEGAL_ANGLES, f"{wid} element {e['name']} illegal vanilla rotation angle {ang}"

    assert {"body", "load", "action"}.issubset(set(sculpt.group_names)), (wid, set(sculpt.group_names))
    assert set(sculpt.contact) == {"grip", "support", "loader"}, (wid, set(sculpt.contact))

    w70.verify_ray(sculpt)

    mat, finish = paint_80(sculpt, spec["faction"])
    texdir = assets_dir / "textures/item"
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

    if wid == "subjugators_shard":
        gui_s, fixed_s = 0.56, 0.70
    elif wid == "lubraes_ruin":
        gui_s, fixed_s = 0.48, 0.48
    elif wid == "buried_bloodline":
        gui_s, fixed_s = 0.76, 0.76
    else:
        gui_s = min(0.86, 16.8 / sculpt.length)
        fixed_s = gui_s

    display = {
        "gui": xf([11, 68, -13], [0, -0.2, 0], gui_s),
        "ground": xf([0, 0, 0], [0, 3, 0], 0.48),
        "fixed": xf([0, 90, 0], [0, 0, 0], fixed_s),
    }
    for hand in ("left", "right"):
        display[f"thirdperson_{hand}hand"] = xf([74, 0, 0], [0, 1, 1.8], 0.65)
        display[f"firstperson_{hand}hand"] = xf([0, 0, 0], [0, -1, 0], 0.70)

    item_model = {
        "credit": "Ageless Arsenals 8.0 | Unique Sculpt",
        "ambientocclusion": False,
        "textures": textures,
        "display": display,
        "elements": sculpt.pieces,
    }
    w70.write(assets_dir / "models/item" / f"{wid}.json", item_model)

    part_groups = ("body", "action", "load", "lower_string") if action == "DRAW" else ("body", "action", "load")
    for gn in part_groups:
        sub = {
            "textures": textures,
            "ambientocclusion": False,
            "elements": [e for g, e in zip(sculpt.group_names, sculpt.pieces) if g == gn],
        }
        w70.write(assets_dir / "models/armory" / wid / f"{gn}.json", sub)

    uid = lambda s: str(uuid.uuid5(uuid.NAMESPACE_URL, f"ageless-arsenals/{wid}/{s}"))
    group_ids = {g: [] for g in part_groups}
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
        {"name": p.name, "id": s, "uuid": uid(s), "source": "data:image/png;base64," + base64.b64encode(p.read_bytes()).decode(),
         "mode": "bitmap", "uv_width": 16, "uv_height": 16}
        for p, s in zip(paths, ("all", "detail"))
    ]
    outliner = [{"name": g, "origin": [8, 8, 8], "uuid": uid(g), "children": ids, "export": True, "visibility": True, "isOpen": False}
                for g, ids in group_ids.items()]
    w70.write(bb_dir / f"{wid}.bbmodel", {
        "meta": {"format_version": "4.10", "model_format": "java_block", "box_uv": False},
        "name": wid, "resolution": {"width": 16, "height": 16},
        "elements": cubes, "outliner": outliner, "textures": images, "display": display,
    })

    fit_row = w70.fit(sculpt)
    if wid in ("indebted_kindness", "six_dreg_pride", "zaoulis_bane", "buried_bloodline"):
        fit_row["scale"] = 0.76
    return fit_row
