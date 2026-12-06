#!/usr/bin/env python3
"""
Ageless Arsenal 8.0 — Unique 3D Wearable Armor Sculpts & Palettes (45 Net-New Pieces)
=====================================================================================
Replaces the 4 cookie-cutter 8.0 armor templates with 45 genuinely distinct,
silhouette-rich, lore-faithful 3D wearable sculpts matching the 7.0 baseline
(`kabr`, `willbreaker`, `rull`, `helm_of_saint_14`, `the_armamentarium`, `mask_of_bakris`).

Coordinate space (matches `tools/armor_shapes.py` & `ArmorGeometry.java`):
  - Front = -Z, Back = +Z, Up = -Y, Down = +Y
  - `head`: cube centered at (0, -4, 0) spanning x=-4..4, y=-8..0, z=-4..4
  - `body`: torso spanning x=-4..4, y=0..12, z=-2..2
  - `arm(s, ...)`: x>0 is outward from shoulder; sleeve centered at (1, 4, 0) size (4, 12, 4)
  - `leg(s, ...)`: x>0 is outer thigh/calf; leg centered at (0, 6, 0) size (4, 12, 4)
"""
from __future__ import annotations


NEW_SETS = {
    "scavenger": ["scavengers_hood", "patched_field_vest", "drifters_cargo_pants", "worn_frontier_boots"],
    "militia": ["militia_visor", "riveted_chestplate", "tactical_greaves", "ironshod_sabatons"],
    "outrider": ["outrider_cowl", "transference_cuirass", "agile_tassets", "mag_latch_spurs"],
    "knight_errant": ["knight_errant_helm", "vanguard_field_plate", "rangers_braced_legs", "pathfinder_boots"],
    "solaris": ["solaris_rebreather", "coolant_exo_harness", "rig_jockey_trousers", "magnetic_workboots"],
    "iron_companion": ["iron_companion_helm", "iron_companion_vestments", "ironbreed_greaves", "wolfswood_boots"],
    "orokin_vanguard": ["dex_vanguard_neuroptics", "orokin_alloy_carapace", "gilded_cuisses", "prime_parkour_greaves"],
    "cosmoclast": ["cosmoclast_helm", "cosmoclast_plate", "nanomania_cuisses", "splicers_stride"],
    "resonant_witness": ["crown_of_the_first_disciple", "vestments_of_the_upended", "subjugators_greaves", "treads_of_finality"],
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

NEW_PALETTES = {
    "scavenger": dict(
        cloth="6b5c49", cloth2="4a3f34", metal="7c766c", trim="bd8442",
        plate="5c554b", mark="bfa982", dark="24201c", iron="4a4845",
        lens="ffaa38", signal="ffd275", bone="cfc2a8",
    ),
    "militia": dict(
        cloth="39423a", cloth2="4d574c", metal="808782", trim="c49d52",
        plate="586959", mark="dedad0", dark="202421", iron="49504d",
        lens="47c8f5", signal="8ae5ff", bone="c9c0ad",
    ),
    "outrider": dict(
        cloth="2e3442", cloth2="3f485c", metal="8592a6", trim="d4ad63",
        plate="4c5d7a", mark="ebe7de", dark="1c202b", iron="545d6e",
        lens="47f0db", signal="8afff0", bone="ded9cf",
    ),
    "knight_errant": dict(
        cloth="273347", cloth2="394a66", metal="909ca8", trim="ed7b28",
        plate="3d557a", mark="f0f3f7", dark="1a202e", iron="57606e",
        lens="ff9436", signal="ffbe73", bone="e3e7ed",
    ),
    "solaris": dict(
        cloth="47382e", cloth2="5e493b", metal="7d746b", trim="e0962f",
        plate="9c6434", mark="dec9ab", dark="26201b", iron="544d47",
        lens="42e8f5", signal="8cf8ff", bone="cfc2ab",
    ),
    "iron_companion": dict(
        cloth="26382b", cloth2="3a5240", metal="8c8f87", trim="d4a342",
        plate="415946", mark="e3cf9e", dark="1b241d", iron="505751",
        lens="ff7b24", signal="ffb85c", bone="d9cfb8",
    ),
    "orokin_vanguard": dict(
        cloth="34313d", cloth2="4a4657", metal="bdb4a4", trim="ebb949",
        plate="f0ebe1", mark="fae49b", dark="211f29", iron="787268",
        lens="5ce8ff", signal="a3f5ff", bone="f7f3eb",
    ),
    "cosmoclast": dict(
        cloth="241f22", cloth2="38282d", metal="595257", trim="cf2732",
        plate="302b30", mark="f0f0f5", dark="161317", iron="453f44",
        lens="ff1f35", signal="ff5964", bone="e3e1e8",
    ),
    "resonant_witness": dict(
        cloth="25202e", cloth2="383045", metal="736659", trim="e0ab46",
        plate="363042", mark="f7cf78", dark="15121c", iron="494252",
        lens="ffb833", signal="ffe285", bone="d6c9b8",
    ),
    "necrotic_grip_suit": dict(
        cloth="232e27", cloth2="314036", metal="4b574f", trim="6e9673",
        plate="333d36", mark="73f08c", dark="161f19", iron="3b453e",
        lens="42ff7b", signal="96ffb2", bone="bfbba8",
    ),
    "actium_war_rig_suit": dict(
        cloth="333b35", cloth2="475249", metal="737d76", trim="d99432",
        plate="546357", mark="66d9cf", dark="1f2420", iron="4b524d",
        lens="ff9838", signal="ffd27d", bone="ded7c8",
    ),
    "synthoceps_suit": dict(
        cloth="302736", cloth2="44374d", metal="635769", trim="c473eb",
        plate="453a4d", mark="f09eff", dark="1c1621", iron="493f52",
        lens="ff66eb", signal="ffb3f7", bone="cab8d4",
    ),
    "inmost_light_suit": dict(
        cloth="29313d", cloth2="3a4554", metal="8a96a6", trim="c9ab73",
        plate="697687", mark="9eeeff", dark="191f29", iron="505a69",
        lens="5ce6ff", signal="b8f7ff", bone="dce3eb",
    ),
    "lucky_pants_suit": dict(
        cloth="333947", cloth2="593f2c", metal="857868", trim="dba342",
        plate="785135", mark="ebd09b", dark="211a15", iron="524940",
        lens="ffd25c", signal="ffe699", bone="ded2bd",
    ),
    "nighthawk_suit": dict(
        cloth="302724", cloth2="8f3229", metal="7d7068", trim="de9f3b",
        plate="ede5d5", mark="c93d2e", dark="1c1615", iron="524945",
        lens="ff731f", signal="ffbf47", bone="f7f1e6",
    ),
    "nezarec_suit": dict(
        cloth="2b1f33", cloth2="422d4d", metal="73587a", trim="c49152",
        plate="54365e", mark="db8cff", dark="17101c", iron="47354d",
        lens="c852ff", signal="eab3ff", bone="bfa693",
    ),
    "lion_rampant_suit": dict(
        cloth="2e3440", cloth2="b83228", metal="828c9c", trim="de3d31",
        plate="dce3ed", mark="f7f4ed", dark="1b1f29", iron="525a69",
        lens="ff6a33", signal="ffad66", bone="ebeef5",
    ),
    "gauss_redline_suit": dict(
        cloth="212a36", cloth2="324052", metal="92a1b5", trim="d9a84c",
        plate="c4d0e0", mark="47d4ff", dark="151b24", iron="525e70",
        lens="33ebff", signal="99f7ff", bone="e6ecf5",
    ),
}


def populate_unique_80_armor(s) -> None:
    """Populate all 45 net-new 8.0 armor pieces onto the loaded `armor_shapes` module `s`."""
    s.sets.update(NEW_SETS)

    # ==========================================================================
    # SET #1: COSMODROME SCAVENGER RIG (Asymmetric Hunter/Drifter Field Gear)
    # ==========================================================================
    s.start("scavengers_hood")
    s.shell("cloth")
    # Draped desert/tundra hood brim + asymmetric wrapped scarf tail
    s.head("hood_brim", "cloth2", 0, -7.2, -3.4, 9, 2, 4, 12, 0, 0, inf=0.12)
    s.head("hood_peak", "cloth", 0, -8.1, -0.4, 8, 1, 8, -4, 0, 0, inf=0.18)
    s.head("face_mask", "dark", 0, -3.8, -3.9, 7, 5, 1)
    # Twin round brass scavenger goggles (asymmetric left larger magnifier!)
    s.head("left_goggle_rim", "trim", 1.85, -4.4, -4.55, 3, 3, 1, inf=-0.15)
    s.head("left_goggle_lens", "lens", 1.85, -4.4, -5.0, 2, 2, 1, inf=-0.18)
    s.head("right_goggle_rim", "metal", -1.75, -4.3, -4.45, 2, 2, 1, inf=-0.05)
    s.head("right_goggle_lens", "signal", -1.75, -4.3, -4.9, 1, 1, 1, inf=-0.08)
    s.head("goggle_strap", "cloth2", 0, -4.5, -0.2, 8, 1, 8, inf=0.42)
    # Offset cylindrical chin filter canister on right jaw
    s.head("rebreather_box", "iron", 0, -1.5, -4.35, 4, 2, 2)
    s.head("filter_canister", "trim", -2.3, -1.1, -4.4, 2, 2, 2, 15, 18, -12, inf=-0.1)
    s.head("hood_nape_drape", "cloth2", 0.6, -1.8, 4.25, 7, 4, 1, 8, 0, 4)

    s.start("patched_field_vest")
    s.liner("cloth2")
    s.body("quilted_vest", "cloth", 0, 4.6, -0.8, 8, 8, 4, inf=0.28)
    s.body("scrap_sternum_patch", "plate", -1.1, 3.8, -3.2, 4, 4, 1, 0, 0, -7)
    # Diagonal leather bandolier + 3 copper field cells
    s.body("bandolier_strap", "cloth2", 0.2, 4.8, -3.35, 2, 9, 1, 0, 0, 34)
    for idx in range(3):
        s.body("copper_cell", "trim", -2.0 + idx * 1.5, 2.8 + idx * 1.6, -3.85, 1, 2, 1, 0, 0, 34, inf=-0.1)
    # Asymmetric shoulders: heavy scrap-iron left shield pauldron vs cloth wrap + compass on right!
    s.arm(-1, "scrap_pauldron", "plate", 1.9, -0.3, 0, 5, 4, 5, 0, 0, 14, inf=0.12)
    s.arm(-1, "copper_mend_plate", "trim", 2.9, -0.8, -1.6, 3, 2, 2, 0, 0, 14, inf=-0.08)
    s.arm(-1, "wrapped_bracer", "cloth", 1.1, 6.6, 0, 4, 4, 4, inf=0.34)
    s.arm(1, "canvas_shoulder_pad", "cloth", 1.3, 0.2, 0, 4, 3, 5, 0, 0, -6, inf=0.22)
    s.arm(1, "forearm_compass", "trim", 2.4, 6.4, -1.2, 1, 2, 2, 0, 0, -4)
    s.arm(1, "compass_dial", "signal", 2.95, 6.4, -1.2, 1, 1, 1, inf=-0.15)
    # Rear rolled canvas bedroll + scavenged canteen
    s.body("rear_pack", "cloth2", 0, 4.4, 3.1, 6, 6, 2, inf=0.1)
    s.body("rolled_bedroll", "mark", 0, 1.4, 3.3, 7, 2, 2, 0, 0, 3)
    s.body("hip_canteen", "metal", 3.1, 8.8, 2.4, 2, 3, 2, 0, 0, -10)

    s.start("drifters_cargo_pants")
    s.trousers()
    for side in (-1, 1):
        s.leg(side, "cargo_pocket", "cloth2", 1.85, 3.6, -0.3, 2, 4, 3, 0, 0, -side * 4)
        s.leg(side, "pocket_flap", "mark", 1.95, 1.9, -0.3, 2, 1, 3, 0, 0, -side * 6, inf=0.05)
        s.leg(side, "thigh_strap", "trim", 0.2, 4.2, 0, 4, 1, 4, inf=0.32)
    # Asymmetric draped frontier waist-scarf on right hip
    s.leg(-1, "frontier_scarf", "mark", 1.2, 3.8, -2.7, 3, 6, 1, -4, -10, 7)
    s.body("brass_belt_clasp", "trim", 0, 11.2, -2.6, 3, 2, 1, inf=-0.08)

    s.start("worn_frontier_boots")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "puttee_wrap_upper", "mark", 0, 6.6, 0, 4, 2, 4, 0, 0, side * 3, inf=0.30)
        s.leg(side, "puttee_wrap_lower", "cloth2", 0, 8.5, 0, 4, 2, 4, 0, 0, -side * 3, inf=0.28)
        s.leg(side, "leather_knee_cap", "plate", 0, 5.5, -2.0, 3, 2, 1, -10, 0, 0, inf=0.1)
        s.leg(side, "copper_toe_cap", "trim", 0, 11.4, -1.2, 4, 2, 4, inf=0.26)
        s.leg(side, "mud_heel", "iron", 0, 11.5, 1.2, 4, 2, 2, inf=0.24)

    # ==========================================================================
    # SET #2: FIELD-FORGED MILITIA PLATE (EDZ / Pilgrim Guard Trench Riot Armor)
    # ==========================================================================
    s.start("militia_visor")
    s.shell("iron")
    # Wide sloped kettle-brim trench helmet + heavy riot blast brow + left comms aerial!
    s.head("kettle_brim", "plate", 0, -5.8, -0.2, 9, 1, 9, 6, 0, 0, inf=0.15)
    s.head("crown_dome", "plate", 0, -7.8, 0, 7, 2, 7, inf=0.12)
    s.head("blast_brow", "metal", 0, -5.4, -4.35, 8, 2, 2, 10, 0, 0)
    s.head("visor_recess", "dark", 0, -3.9, -4.1, 7, 3, 1)
    s.head("cyan_riot_slit", "signal", 0, -4.1, -4.68, 6, 1, 1, inf=-0.12)
    for side in (-1, 1):
        s.head("mandible_guard", "plate", side * 2.8, -2.0, -3.4, 3, 3, 3, 0, -side * 12, side * 8)
    s.head("chin_vent", "metal", 0, -1.3, -4.5, 3, 2, 1)
    s.head("comms_pod", "iron", 4.2, -3.8, 0.6, 1, 3, 3)
    s.head("whip_aerial", "trim", 4.5, -7.6, 1.2, 1, 5, 1, -8, 0, 6, inf=-0.18)
    s.head("nape_curtain", "cloth2", 0, -1.6, 4.2, 7, 3, 1, 10, 0, 0)

    s.start("riveted_chestplate")
    s.liner("cloth")
    s.body("trench_cuirass", "plate", 0, 4.5, -0.9, 8, 8, 4, inf=0.34)
    # High armored blast gorget protecting throat
    s.body("blast_gorget", "iron", 0, 0.9, -2.8, 7, 2, 2, -10, 0, 0, inf=0.1)
    for side in (-1, 1):
        s.body("chest_mag_rig", "cloth2", side * 2.1, 6.8, -3.65, 3, 3, 2)
        s.body("mag_brass_clip", "trim", side * 2.1, 5.3, -3.7, 2, 1, 1, inf=-0.1)
        s.body("rivet_stud_top", "mark", side * 2.9, 2.8, -3.45, 1, 1, 1, inf=-0.15)
        s.arm(side, "sloped_trench_pauldron", "plate", 1.8, -0.2, 0, 5, 4, 5, 0, 0, -side * 14, inf=0.15)
        s.arm(side, "pauldron_flange", "trim", 2.8, 1.4, 0, 4, 1, 5, 0, 0, -side * 14)
        s.arm(side, "riot_vambrace", "iron", 1.2, 6.5, -0.2, 4, 5, 4, inf=0.38)
        s.arm(side, "buckled_shield_plate", "metal", 2.4, 6.2, -0.2, 1, 4, 3)
    # Rear boxy military field-radio backpack + antenna stub
    s.body("field_radio_box", "iron", 0, 4.4, 3.2, 6, 6, 3)
    s.body("radio_dial_face", "signal", -1.4, 3.2, 4.55, 2, 1, 1, inf=-0.12)
    s.body("radio_mast", "metal", 2.2, 0.2, 3.8, 1, 4, 1, -6, 0, 0, inf=-0.15)

    s.start("tactical_greaves")
    s.trousers()
    s.body("groin_blast_apron", "plate", 0, 12.6, -2.7, 4, 4, 1, -6, 0, 0)
    for side in (-1, 1):
        s.leg(side, "riot_thigh_slab", "plate", 1.4, 3.0, -0.4, 2, 5, 4, 0, 0, -side * 6, inf=0.08)
        s.leg(side, "rivet_strip", "trim", 2.2, 3.0, -0.4, 1, 4, 1, 0, 0, -side * 6, inf=-0.12)
    s.leg(-1, "baton_holster", "iron", 2.3, 4.2, 0.8, 1, 5, 2, 10, 0, 5)

    s.start("ironshod_sabatons")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "squared_knee_guard", "metal", 0, 5.6, -2.2, 4, 3, 2, -6, 0, 0, inf=0.08)
        s.leg(side, "riveted_shin_plate", "plate", 0, 8.6, -2.0, 4, 5, 2, inf=0.14)
        s.leg(side, "shin_trim_bar", "trim", 0, 8.6, -3.05, 1, 4, 1, inf=-0.14)
        s.leg(side, "heavy_kick_sabaton", "iron", 0, 11.4, -0.8, 4, 2, 5, inf=0.30)

    # ==========================================================================
    # SET #3: TENNO OUTRIDER HARNESS (Sleek Eyeless Warframe Biomechanical Suit)
    # ==========================================================================
    s.start("outrider_cowl")
    s.shell("plate")
    # Eyeless organic Warframe neuroptics: swept sagittal dorsal fin + glowing V-lotus energy seams!
    s.head("sleek_face_carapace", "bone", 0, -3.9, -4.15, 6, 7, 2, 6, 0, 0, inf=0.1)
    s.head("dorsal_aero_fin", "plate", 0, -8.3, 0.8, 2, 2, 8, -14, 0, 0, inf=0.08)
    s.head("occipital_tail", "iron", 0, -6.2, 4.5, 3, 3, 3, -24, 0, 0)
    for side in (-1, 1):
        s.head("lotus_v_seam", "signal", side * 1.15, -4.2, -5.05, 1, 5, 1, 6, 0, side * 22, inf=-0.16)
        s.head("swept_cheek_wing", "metal", side * 3.6, -3.2, -1.2, 2, 4, 6, -12, side * 10, -side * 14)
        s.head("gold_temple_pin", "trim", side * 3.9, -5.5, -2.4, 1, 1, 3, -10, 0, 0, inf=-0.08)
    s.head("forehead_lotus_node", "lens", 0, -6.2, -5.05, 1, 2, 1, inf=-0.12)

    s.start("transference_cuirass")
    s.liner("cloth")
    # Sculpted V-taper biomechanical torso + central glowing Transference lotus core
    s.body("upper_pectoral_shell", "plate", 0, 3.2, -1.2, 8, 5, 4, inf=0.26)
    s.body("tapered_waist_corset", "iron", 0, 8.2, -0.6, 6, 5, 4, inf=0.22)
    s.body("transference_bezel", "trim", 0, 4.1, -3.65, 3, 3, 1, 0, 0, 45, inf=-0.12)
    s.body("transference_core", "signal", 0, 4.1, -4.05, 2, 2, 1, 0, 0, 45, inf=-0.18)
    for side in (-1, 1):
        s.body("collar_clavicle", "bone", side * 2.2, 1.2, -2.8, 4, 1, 2, 0, 0, -side * 20)
        # Upswept Warframe winglet spaulders + bladed forearm fins!
        s.arm(side, "aero_spaulder", "plate", 2.1, -0.6, 0.2, 5, 3, 5, -8, 0, -side * 24)
        s.arm(side, "spaulder_wingtip", "bone", 3.6, -2.1, 0.6, 2, 3, 4, -14, 0, -side * 32)
        s.arm(side, "spaulder_energy_slit", "signal", 3.1, -0.8, -2.1, 2, 1, 1, 0, 0, -side * 24, inf=-0.14)
        s.arm(side, "sleek_bracer", "iron", 1.1, 6.4, 0, 4, 5, 4, inf=0.32)
        s.arm(side, "ulnar_blade_fin", "trim", 2.7, 6.2, 1.1, 1, 5, 2, 12, 0, side * 10)
    # Twin dorsal Syandana mounting pylons on upper back
    for side in (-1, 1):
        s.body("syandana_pylon", "trim", side * 2.0, 2.4, 3.1, 1, 4, 2, -15, 0, side * 12)
        s.body("pylon_vent", "signal", side * 2.0, 2.4, 4.0, 1, 2, 1, -15, 0, side * 12, inf=-0.15)

    s.start("agile_tassets")
    s.trousers()
    # Flared swept-back Warframe hip-wings + central suspended Tenno pendulum sash
    for side in (-1, 1):
        s.leg(side, "flared_hip_tasset", "plate", 2.1, 2.8, 0.2, 2, 6, 5, -10, 0, -side * 18)
        s.leg(side, "tasset_gold_edge", "trim", 2.9, 2.8, -1.8, 1, 5, 1, -10, 0, -side * 18, inf=-0.1)
    s.body("tenno_pendulum_sash", "bone", 0, 13.0, -2.7, 3, 5, 1, -5, 0, 0)
    s.body("pendulum_gem", "signal", 0, 14.2, -3.2, 1, 2, 1, -5, 0, 0, inf=-0.14)

    s.start("mag_latch_spurs")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "pointed_knee_crest", "bone", 0, 5.2, -2.3, 3, 3, 2, -16, 0, 0)
        s.leg(side, "sleek_shin_carapace", "plate", 0, 8.6, -1.9, 4, 5, 2, 6, 0, 0)
        s.leg(side, "split_tabi_toe", "iron", 0, 11.5, -0.8, 4, 2, 5, inf=0.20)
        s.leg(side, "ankle_stabilizer_fin", "trim", 2.2, 8.6, 1.4, 1, 4, 3, -18, 0, -side * 14)
        s.leg(side, "mag_latch_spur", "signal", 0, 10.4, 2.5, 2, 2, 2, -22, 0, 0, inf=-0.1)

    # ==========================================================================
    # SET #4: VANGUARD KNIGHT-ERRANT SUIT (Destiny 1 Asymmetric Vanguard Titan)
    # ==========================================================================
    s.start("knight_errant_helm")
    s.shell("plate")
    s.head("close_helm_visor_plate", "mark", 0, -4.1, -3.95, 7, 5, 2, inf=0.08)
    # Classic Titan T-bar optical visor in glowing Vanguard orange!
    s.head("visor_horiz_slit", "signal", 0, -4.6, -4.85, 6, 1, 1, inf=-0.12)
    s.head("visor_vert_slit", "lens", 0, -3.4, -4.85, 1, 3, 1, inf=-0.14)
    s.head("forehead_vanguard_stripe", "trim", 0, -7.2, -2.2, 2, 2, 6, 8, 0, 0)
    for side in (-1, 1):
        s.head("knight_cheek_bevor", "iron", side * 2.8, -2.0, -3.3, 3, 3, 3, -8, -side * 10, side * 12)
        s.head("ear_winglet", "trim", side * 4.1, -4.8, 1.2, 1, 3, 4, 16, side * 12, side * 10)
    s.head("rear_helm_ridge", "metal", 0, -4.5, 4.2, 6, 4, 1)

    s.start("vanguard_field_plate")
    s.liner("cloth")
    s.body("vanguard_breastplate", "plate", 0, 4.2, -1.0, 8, 7, 4, inf=0.34)
    # Iconic Vanguard white-and-orange diagonal V-stripes across chest
    s.body("vanguard_stripe_l", "trim", -1.8, 3.8, -3.55, 2, 6, 1, 0, 0, -28, inf=-0.08)
    s.body("vanguard_stripe_r", "mark", 1.8, 3.8, -3.55, 2, 6, 1, 0, 0, 28, inf=-0.08)
    s.body("abdomen_segmented_lames", "iron", 0, 9.4, -2.2, 6, 3, 1)
    # Asymmetric Titan Pauldrons: Towering Shield-Wall Left Pauldron vs Sleek Right Pauldron!
    s.arm(1, "shield_wall_pauldron", "plate", 2.3, -0.9, 0, 6, 6, 6, 0, 0, -12, inf=0.14)
    s.arm(1, "shield_wall_crest", "trim", 3.8, -2.2, -0.5, 2, 4, 5, 0, 0, -18)
    s.arm(1, "shield_white_chevron", "mark", 3.6, -0.5, -2.8, 3, 2, 1, 0, 0, -12, inf=-0.1)
    s.arm(-1, "compact_rifle_pauldron", "metal", 1.6, 0.0, 0, 5, 3, 5, 0, 0, 8, inf=0.1)
    for side in (-1, 1):
        s.arm(side, "knight_gauntlet", "plate", 1.15, 6.5, 0, 4, 5, 4, inf=0.38)
        s.arm(side, "cuff_orange_band", "trim", 1.15, 8.6, 0, 4, 1, 4, inf=0.42)
    # Classic D1 Titan dual dorsal thruster jump-pack
    s.body("dorsal_pack_core", "iron", 0, 4.2, 3.0, 6, 5, 2)
    for side in (-1, 1):
        s.body("thruster_bell", "metal", side * 2.2, 5.2, 3.8, 2, 4, 2, 14, 0, side * 8)
        s.body("thruster_glow", "lens", side * 2.2, 7.1, 4.1, 1, 1, 1, inf=-0.08)

    s.start("rangers_braced_legs")
    s.trousers()
    for side in (-1, 1):
        s.leg(side, "knight_cuisse", "plate", 0.5, 3.0, -1.8, 4, 5, 2, -4, 0, -side * 5, inf=0.1)
    # Titan Right-Hip Vanguard Pennant Mark!
    s.leg(-1, "vanguard_hip_mark", "mark", 2.2, 4.2, -0.2, 1, 8, 4, 0, 0, 8)
    s.leg(-1, "mark_orange_chevron", "trim", 2.75, 5.8, -0.2, 1, 3, 3, 0, 0, 8, inf=-0.12)
    s.body("vanguard_belt_buckle", "trim", 0, 11.2, -2.6, 3, 2, 1)

    s.start("pathfinder_boots")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "winged_poleyn_knee", "mark", 0, 5.4, -2.2, 4, 3, 2, -12, 0, -side * 6)
        s.leg(side, "vanguard_greave", "plate", 0, 8.6, -2.0, 4, 5, 2, 4, 0, 0, inf=0.14)
        s.leg(side, "orange_calf_stripe", "trim", 1.6, 8.4, -1.2, 1, 4, 2, 0, 0, -side * 5, inf=-0.08)
        s.leg(side, "armored_sabaton", "iron", 0, 11.45, -0.6, 4, 2, 5, inf=0.26)

    # ==========================================================================
    # SET #5: SOLARIS HAZMAT EXO-RIG (Fortuna Industrial Welder & Coolant Rig)
    # ==========================================================================
    s.start("solaris_rebreather")
    s.shell("iron")
    # Industrial boxy Fortuna rig-head: heavy brass roll-cage + vertical cyan welder slit + dual hoses!
    s.head("welder_face_box", "plate", 0, -4.1, -3.8, 7, 6, 2, inf=0.14)
    s.head("viewport_housing", "dark", 0, -4.3, -4.65, 3, 5, 1)
    s.head("vertical_welder_lens", "signal", 0, -4.3, -5.1, 2, 4, 1, inf=-0.12)
    # Overhead brass roll-bar cage
    s.head("top_roll_bar", "trim", 0, -8.35, -0.5, 8, 1, 7, inf=0.08)
    for side in (-1, 1):
        s.head("side_roll_strut", "trim", side * 3.9, -4.6, -2.2, 1, 7, 1, 8, 0, 0)
        s.head("coolant_jaw_hose", "cloth2", side * 2.7, -1.1, -3.6, 2, 2, 3, 18, side * 14, -side * 16)
    s.head("rear_junction_box", "metal", 0, -3.8, 4.3, 5, 4, 2)

    s.start("coolant_exo_harness")
    s.liner("cloth")
    s.body("hazmat_harness_rig", "plate", 0, 4.6, -0.9, 8, 8, 4, inf=0.30)
    # Glowing Fortuna cyan chest coolant furnace window + brass cage bars!
    s.body("coolant_chamber", "dark", 0, 4.4, -3.45, 4, 5, 1)
    s.body("coolant_fluid_glow", "signal", 0, 4.5, -3.9, 3, 4, 1, inf=-0.1)
    s.body("cage_bar_mid", "trim", 0, 4.5, -4.3, 4, 1, 1, inf=-0.18)
    for side in (-1, 1):
        # External hydraulic exo-skeleton shoulder pistons & heavy welder clamps!
        s.arm(side, "industrial_pauldron", "plate", 1.9, -0.1, 0, 5, 3, 5, 0, 0, -side * 6, inf=0.12)
        s.arm(side, "hydraulic_cylinder", "trim", 3.4, 2.6, 0, 1, 6, 2, 0, 0, -side * 4)
        s.arm(side, "piston_rod", "metal", 3.4, 6.2, 0, 1, 4, 1, inf=-0.1)
        s.arm(side, "welder_gauntlet", "iron", 1.2, 6.8, 0, 4, 4, 4, inf=0.40)
    # Twin vertical glowing cyan coolant canisters bolted to the back!
    s.body("exo_spine_rack", "iron", 0, 4.6, 2.8, 7, 6, 2)
    for side in (-1, 1):
        s.body("coolant_tank_body", "metal", side * 2.2, 4.4, 4.1, 2, 7, 2)
        s.body("coolant_tank_cap", "trim", side * 2.2, 0.8, 4.1, 2, 1, 2, inf=0.1)
        s.body("coolant_tank_window", "lens", side * 2.2, 4.4, 5.15, 1, 4, 1, inf=-0.12)

    s.start("rig_jockey_trousers")
    s.trousers()
    for side in (-1, 1):
        # External steel exo-frame leg struts down outer thighs!
        s.leg(side, "exo_thigh_rail", "metal", 2.2, 3.2, 0, 1, 7, 2)
        s.leg(side, "servo_hip_joint", "trim", 2.3, 0.8, 0, 2, 2, 2, inf=-0.05)
        s.leg(side, "canvas_knee_pad", "plate", 0, 4.2, -1.9, 4, 3, 1, inf=0.12)
    s.body("heavy_tool_box", "trim", -2.6, 11.4, -2.6, 3, 2, 2)

    s.start("magnetic_workboots")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "exo_lower_strut", "metal", 2.2, 8.2, 0, 1, 6, 2)
        s.leg(side, "heavy_deck_shin", "plate", 0, 8.5, -2.1, 4, 5, 2, inf=0.20)
        s.leg(side, "mag_clamp_boot", "iron", 0, 11.3, -0.7, 5, 2, 6, inf=0.22)
        s.leg(side, "mag_lock_light", "signal", 0, 11.3, -3.7, 2, 1, 1, inf=-0.12)

    # ==========================================================================
    # SET #6: IRON COMPANION REGALIA (Taken King Iron Banner Knight + Wolf Crest)
    # ==========================================================================
    s.start("iron_companion_helm")
    s.shell("metal")
    # Medieval Iron Banner Great-Helm: T-shaped glowing forge-ember visor + ornate sagittal crest!
    s.head("knight_faceplate", "metal", 0, -3.9, -4.15, 7, 6, 1, inf=0.16)
    s.head("ember_t_horiz", "lens", 0, -4.6, -4.85, 6, 1, 1, inf=-0.12)
    s.head("ember_t_vert", "signal", 0, -3.0, -4.85, 1, 4, 1, inf=-0.14)
    for side in (-1, 1):
        s.head("gilded_brow_wing", "trim", side * 2.1, -5.8, -4.55, 4, 1, 1, 0, 0, -side * 14, inf=-0.06)
        s.head("fluted_cheek_plate", "plate", side * 2.7, -2.1, -3.6, 3, 4, 2, 0, -side * 12, side * 6)
    # Sweeping Iron Banner sagittal wolf-plume crest!
    s.head("crest_gold_comb", "trim", 0, -8.3, -0.2, 2, 2, 8, 4, 0, 0)
    for i, (z, h, rx) in enumerate([(-2.8, 2, -16), (-0.8, 3, -4), (1.4, 4, 10), (3.4, 3, 22)]):
        s.head("iron_plume", "cloth2" if i % 2 else "mark", 0, -8.8 - h / 2, z, 1, h, 2, rx, 0, 0, inf=0.08)

    s.start("iron_companion_vestments")
    s.liner("cloth")
    # Forest-green & gold knightly cuirass + fur mantle collar + wolf medallion + dorsal cape!
    s.body("iron_banner_cuirass", "plate", 0, 4.2, -1.0, 8, 7, 4, inf=0.32)
    s.body("wolf_fur_mantle", "bone", 0, 0.6, 0.2, 9, 2, 6, 6, 0, 0, inf=0.18)
    s.body("iron_tree_medallion", "trim", 0, 4.2, -3.65, 4, 4, 1, 0, 0, 45, inf=-0.18)
    s.body("medallion_ember", "lens", 0, 4.2, -4.05, 2, 2, 1, 0, 0, 45, inf=-0.22)
    for side in (-1, 1):
        s.body("gilded_rib_trim", "trim", side * 2.6, 6.6, -3.2, 3, 1, 1, 0, 0, side * 18)
        # Layered medieval knight lames on pauldrons
        s.arm(side, "upper_knight_pauldron", "plate", 1.9, -0.5, 0, 5, 3, 5, 0, 0, -side * 14, inf=0.16)
        s.arm(side, "lower_knight_lame", "metal", 2.2, 1.4, 0, 5, 2, 5, 0, 0, -side * 10, inf=0.08)
        s.arm(side, "gold_pauldron_trim", "trim", 2.4, 0.4, -2.55, 4, 1, 1, 0, 0, -side * 12, inf=-0.08)
        s.arm(side, "engraved_vambrace", "metal", 1.15, 6.6, 0, 4, 5, 4, inf=0.38)
        s.arm(side, "gold_cuff_ring", "trim", 1.15, 8.6, 0, 4, 1, 4, inf=0.44)
    # Draped forest-green & gold Iron Banner Knight Cloak on back!
    s.body("iron_banner_cape", "cloth", 0, 5.8, 3.0, 7, 10, 1, 5, 0, 0)
    s.body("cape_gold_hem", "trim", 0, 10.4, 3.45, 7, 1, 1, 5, 0, 0, inf=0.04)

    s.start("ironbreed_greaves")
    s.trousers()
    # Front & rear forest-green & gold Iron Banner Knight Tabard + fluted thigh tassets!
    s.body("front_knight_tabard", "cloth", 0, 13.4, -2.65, 5, 7, 1, -3, 0, 0)
    s.body("tabard_gold_border", "trim", 0, 16.4, -2.85, 5, 1, 1, -3, 0, 0, inf=0.04)
    s.body("iron_belt_seal", "trim", 0, 11.2, -2.75, 3, 2, 1)
    for side in (-1, 1):
        s.leg(side, "fluted_cuisse", "metal", 1.4, 3.0, -0.6, 2, 5, 4, 0, 0, -side * 9)

    s.start("wolfswood_boots")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "pointed_gold_poleyn", "trim", 0, 5.3, -2.35, 4, 3, 2, -14, 0, 0)
        s.leg(side, "knightly_shin_greave", "metal", 0, 8.6, -2.0, 4, 5, 2, 4, 0, 0, inf=0.16)
        s.leg(side, "wolfswood_sabaton", "iron", 0, 11.45, -0.7, 4, 2, 5, inf=0.26)
        s.leg(side, "sabaton_gold_ridge", "trim", 0, 11.1, -2.9, 2, 1, 2, 12, 0, 0, inf=-0.1)

    # ==========================================================================
    # SET #7: OROKIN VANGUARD CARAPACE (Porcelain Prime Ivory, Gold Halo & Void Cyan)
    # ==========================================================================
    s.start("dex_vanguard_neuroptics")
    s.shell("plate")
    # Regal Orokin Prime Neuroptics: tall twin golden crescent halo-horns + glowing Void-cyan slit!
    s.head("porcelain_face", "bone", 0, -4.0, -4.15, 6, 7, 2, inf=0.14)
    s.head("void_lotus_slit", "signal", 0, -4.2, -4.95, 1, 5, 1, inf=-0.12)
    s.head("void_brow_gem", "lens", 0, -6.3, -4.95, 2, 1, 1, inf=-0.1)
    for side in (-1, 1):
        # Sweeping golden Orokin Prime tuning-fork crescent horns rising above temples!
        s.head("orokin_horn_root", "trim", side * 3.8, -5.2, -1.2, 1, 4, 3, 12, 0, -side * 18)
        s.head("orokin_horn_spire", "trim", side * 4.6, -8.8, -0.2, 1, 5, 2, -8, 0, side * 14)
        s.head("orokin_cheek_filigree", "mark", side * 2.4, -2.6, -4.65, 1, 4, 1, 0, 0, -side * 22, inf=-0.12)
    s.head("prime_crown_ring", "trim", 0, -8.2, 0.5, 4, 1, 6, inf=0.08)

    s.start("orokin_alloy_carapace")
    s.liner("cloth")
    s.body("porcelain_prime_cuirass", "plate", 0, 4.2, -1.0, 8, 7, 4, inf=0.30)
    s.body("void_sternum_conduit", "signal", 0, 4.4, -3.75, 2, 5, 1, inf=-0.14)
    for side in (-1, 1):
        s.body("gold_filigree_rib", "trim", side * 2.2, 4.2, -3.45, 1, 6, 1, 0, 0, -side * 24, inf=-0.08)
        # Sculpted porcelain Prime pauldrons + floating golden Orokin crescent arches!
        s.arm(side, "prime_porcelain_pauldron", "bone", 1.9, -0.4, 0, 5, 4, 5, 0, 0, -side * 14, inf=0.12)
        s.arm(side, "orokin_gold_arch", "trim", 3.4, -1.6, 0, 2, 4, 6, 0, 0, -side * 22)
        s.arm(side, "pauldron_void_vent", "lens", 3.1, -0.4, -2.65, 2, 1, 1, 0, 0, -side * 14, inf=-0.14)
        s.arm(side, "prime_vambrace", "plate", 1.15, 6.5, 0, 4, 5, 4, inf=0.36)
        s.arm(side, "gold_vambrace_wing", "trim", 2.6, 6.2, 0.4, 1, 4, 2, -10, 0, -side * 8)
    # Ornate golden Orokin Prime Key-Halo mounted on upper back!
    s.body("dorsal_orokin_key", "trim", 0, 3.6, 3.4, 5, 5, 1, 0, 0, 45, inf=-0.05)
    s.body("dorsal_key_void_core", "signal", 0, 3.6, 3.9, 2, 2, 1, 0, 0, 45, inf=-0.12)

    s.start("gilded_cuisses")
    s.trousers()
    for side in (-1, 1):
        s.leg(side, "porcelain_thigh_guard", "plate", 1.3, 3.0, -0.5, 2, 5, 4, 0, 0, -side * 8, inf=0.1)
        s.leg(side, "gilded_hip_wing", "trim", 2.3, 2.2, -0.5, 1, 5, 3, -8, 0, -side * 16)
    s.body("prime_front_drape", "bone", 0, 13.0, -2.65, 4, 5, 1, -4, 0, 0)
    s.body("prime_drape_trim", "trim", 0, 13.0, -3.05, 1, 5, 1, -4, 0, 0, inf=-0.14)

    s.start("prime_parkour_greaves")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "golden_knee_wing", "trim", 0, 5.2, -2.3, 4, 3, 2, -14, 0, -side * 6)
        s.leg(side, "porcelain_shin", "plate", 0, 8.6, -2.0, 4, 5, 2, 4, 0, 0, inf=0.16)
        s.leg(side, "void_shin_vein", "signal", 0, 8.6, -3.05, 1, 4, 1, 4, 0, 0, inf=-0.16)
        s.leg(side, "gilded_heel_fin", "trim", 0, 9.8, 2.2, 2, 3, 2, -18, 0, 0)
        s.leg(side, "prime_sabaton", "bone", 0, 11.45, -0.6, 4, 2, 5, inf=0.24)

    # ==========================================================================
    # SET #11: SPLICED COSMOCLAST (Wrath of the Machine SIVA Diamond + Red Coils)
    # ==========================================================================
    s.start("cosmoclast_helm")
    s.shell("dark")
    # Faceted stealth-bomber geometric diamond planes + crimson SIVA optic seam + red neck cables!
    s.head("upper_diamond_plane", "plate", 0, -6.1, -3.9, 6, 4, 2, 22, 0, 0, inf=0.12)
    s.head("lower_diamond_plane", "iron", 0, -2.2, -3.9, 6, 4, 2, -22, 0, 0, inf=0.10)
    s.head("white_inset_panel", "mark", 0, -6.4, -4.65, 3, 2, 1, 22, 0, 0, inf=-0.12)
    s.head("siva_crimson_seam", "lens", 0, -4.1, -5.02, 6, 1, 1, inf=-0.06)
    s.head("siva_brow_slash_l", "signal", 2.1, -5.0, -4.95, 2, 1, 1, 0, 0, -18, inf=-0.12)
    s.head("siva_brow_slash_r", "signal", -2.1, -5.0, -4.95, 2, 1, 1, 0, 0, 18, inf=-0.12)
    s.head("siva_core_node", "signal", 0, -4.1, -5.2, 2, 2, 1, 0, 0, 45, inf=-0.20)
    for side in (-1, 1):
        s.head("angular_cheek_pyramid", "plate", side * 3.6, -3.8, -0.8, 2, 5, 5, 0, side * 14, side * 12)
        s.head("siva_neck_conduit", "trim", side * 2.6, -0.8, 2.2, 2, 2, 4, 18, side * 12, 0)

    s.start("cosmoclast_plate")
    s.liner("dark")
    # Direct reference to Spliced Cosmoclast: Oversized matte-carbon pyramidal diamond pauldrons
    # with crisp white square insets + ribbed crimson SIVA hose coils around biceps!
    s.body("obsidian_diamond_chest", "plate", 0, 4.2, -1.1, 8, 7, 4, inf=0.32)
    s.body("chest_siva_node", "lens", 0, 4.2, -3.85, 3, 3, 1, 0, 0, 45, inf=-0.12)
    s.body("chest_white_inset", "mark", 0, 1.8, -3.35, 4, 1, 1, inf=-0.08)
    for side in (-1, 1):
        s.body("siva_rib_cable", "trim", side * 2.5, 6.4, -3.1, 3, 1, 2, 0, 0, side * 24)
        # Iconic Pyramidal Diamond Pauldron + White Inset Panel!
        s.arm(side, "pyramidal_pauldron", "plate", 2.5, -0.6, 0, 6, 5, 6, 0, 0, -side * 22, inf=0.14)
        s.arm(side, "pauldron_white_square", "mark", 4.1, -1.2, -1.8, 2, 2, 2, 0, 0, -side * 22, inf=-0.08)
        # Ribbed crimson SIVA hose coils wrapping bicep (exact detail from Cosmoclast photo!)
        s.arm(side, "siva_bicep_coil_1", "trim", 1.2, 3.2, 0, 4, 1, 4, 6, 0, 0, inf=0.38)
        s.arm(side, "siva_bicep_coil_2", "signal", 1.2, 4.5, 0, 4, 1, 4, -6, 0, 0, inf=0.38)
        # Sharp diamond forearm blade guard!
        s.arm(side, "diamond_vambrace", "plate", 1.2, 6.8, -0.2, 4, 4, 4, inf=0.34)
        s.arm(side, "forearm_diamond_spike", "iron", 2.8, 6.6, -0.8, 2, 5, 3, -16, 0, -side * 14)
    # Dorsal SIVA pyramid node + twin crimson tendril spines
    s.body("dorsal_siva_pyramid", "plate", 0, 4.0, 3.2, 5, 5, 2, 0, 0, 45)
    s.body("dorsal_siva_apex", "lens", 0, 4.0, 4.3, 2, 2, 1, 0, 0, 45, inf=-0.1)

    s.start("nanomania_cuisses")
    s.trousers()
    for side in (-1, 1):
        s.leg(side, "diamond_thigh_armor", "plate", 1.5, 3.0, -0.6, 2, 5, 4, 0, 0, -side * 12)
        s.leg(side, "siva_thigh_coil", "trim", 0.2, 4.8, 0, 4, 1, 4, 5, 0, 0, inf=0.30)
    s.leg(1, "spliced_geometric_mark", "trim", 2.1, 4.4, 0.2, 1, 7, 4, 0, 0, -8)
    s.leg(1, "mark_obsidian_shard", "plate", 2.55, 5.2, 0.2, 1, 4, 3, 0, 0, 45, inf=-0.12)

    s.start("splicers_stride")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "diamond_knee_spike", "plate", 0, 5.2, -2.4, 3, 3, 2, -14, 0, 45)
        s.leg(side, "faceted_siva_shin", "iron", 0, 8.6, -2.0, 4, 5, 2, 5, 0, 0, inf=0.14)
        s.leg(side, "crimson_calf_conduit", "lens", 1.8, 8.2, 1.2, 1, 4, 2, -10, 0, -side * 8)
        s.leg(side, "stealth_sabaton", "plate", 0, 11.45, -0.7, 4, 2, 5, inf=0.26)

    # ==========================================================================
    # SET #12: RESONANT WITNESS (Pyramid Monolith Obsidian, Relic Gold & 6 Eyes)
    # ==========================================================================
    s.start("crown_of_the_first_disciple")
    s.shell("dark")
    # Towering narrow Rhulk/Disciple obsidian monolith face + 6 glowing amber eyes + stepped gold crown!
    s.head("monolith_face_slab", "plate", 0, -4.4, -4.25, 5, 8, 2, inf=0.12)
    for row_i in range(3):
        for side in (-1, 1):
            s.head(f"disciple_eye_{row_i}", "signal", side * 1.15, -6.0 + row_i * 1.4, -5.05, 1, 1, 1, inf=-0.16)
    # Stepped cantilevered Relic-Gold Pyramid crown fins rising from temples!
    for side in (-1, 1):
        s.head("gold_crown_tier_1", "trim", side * 3.6, -6.2, -0.4, 1, 4, 6, 0, 0, side * 12)
        s.head("gold_crown_tier_2", "mark", side * 4.4, -8.8, 0.2, 1, 5, 4, -6, 0, side * 18)
    s.head("central_monolith_spire", "iron", 0, -9.2, -1.2, 2, 3, 4, -8, 0, 0)

    s.start("vestments_of_the_upended")
    s.liner("cloth")
    # Stepped Pyramid-architecture obsidian slabs + upturned Relic-Gold collar wings + Upended core!
    s.body("pyramid_stepped_thorax", "plate", 0, 4.2, -1.1, 8, 7, 4, inf=0.32)
    s.body("upended_resonant_core", "lens", 0, 4.2, -3.85, 2, 5, 1, inf=-0.10)
    for side in (-1, 1):
        # Iconic upturned Relic-Gold Disciple collar wings framing the head!
        s.body("upturned_collar_wing", "trim", side * 3.4, -0.4, -1.2, 2, 4, 4, -10, 0, side * 28)
        s.arm(side, "cantilever_slab_upper", "trim", 2.4, -1.0, 0, 6, 2, 6, 0, 0, -side * 8)
        s.arm(side, "cantilever_slab_lower", "plate", 2.0, 0.8, 0, 5, 2, 5, 0, 0, -side * 4)
        s.arm(side, "resonant_arm_vein", "signal", 2.8, 5.8, -1.2, 1, 4, 1, inf=-0.12)
        s.arm(side, "obsidian_vambrace", "iron", 1.15, 6.6, 0, 4, 5, 4, inf=0.36)
    # Dorsal stepped Pyramid spine-fins
    for idx in range(3):
        s.body("dorsal_pyramid_fin", "trim", 0, 1.8 + idx * 2.4, 3.3, 2, 2, 3, -18, 0, 0)

    s.start("subjugators_greaves")
    s.trousers()
    # Long asymmetrical Disciple obsidian-and-gold war-kilt!
    s.leg(-1, "disciple_kilt_left", "cloth", 0.6, 4.2, -2.5, 4, 8, 1, -3, 0, 5)
    s.leg(1, "disciple_kilt_right", "plate", 1.4, 3.8, 0.2, 2, 7, 5, 0, 0, -8)
    s.leg(-1, "gold_pyramid_inlay", "trim", 0.6, 5.0, -3.05, 2, 5, 1, -3, 0, 5, inf=-0.12)
    s.body("resonant_belt_buckle", "signal", 0, 11.2, -2.75, 2, 2, 1, 0, 0, 45, inf=-0.12)

    s.start("treads_of_finality")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "cantilever_gold_knee", "trim", 0, 5.4, -2.4, 5, 2, 2, -8, 0, 0)
        s.leg(side, "monolith_shin", "plate", 0, 8.6, -2.1, 4, 5, 2, inf=0.16)
        s.leg(side, "resonant_shin_slit", "signal", 0, 8.6, -3.15, 1, 4, 1, inf=-0.16)
        s.leg(side, "chiseled_pedestal_boot", "iron", 0, 11.45, -0.7, 4, 2, 5, inf=0.28)

    # ==========================================================================
    # 9 FLAGSHIP 8.0 EXOTIC ARMORS (20–34 Articulated 3D Boxes Each!)
    # ==========================================================================

    # 1. CELESTIAL NIGHTHAWK (Hunter Helmet: Sculpted Ivory Raptor Skull + Hooked Beak + Solar Eyes)
    s.start("celestial_nighthawk")
    s.shell("cloth")
    s.head("ivory_raptor_cranium", "bone", 0, -5.6, -0.2, 8, 5, 8, inf=0.22)
    s.head("crimson_forehead_plume", "mark", 0, -7.8, -1.6, 2, 2, 6, 8, 0, 0, inf=0.12)
    # Sharp hooked 3D raptor beak plunging forward & down at -Z!
    s.head("beak_bridge", "bone", 0, -3.6, -4.75, 3, 3, 2, 14, 0, 0)
    s.head("hooked_hawk_beak", "plate", 0, -1.4, -5.35, 2, 4, 2, -18, 0, 0, inf=-0.06)
    s.head("beak_gold_keel", "trim", 0, -2.6, -5.85, 1, 4, 1, -8, 0, 0, inf=-0.18)
    for side in (-1, 1):
        s.head("furrowed_gold_brow", "trim", side * 2.2, -4.9, -4.65, 4, 1, 2, 0, -side * 10, side * 18)
        s.head("raptor_eye_socket", "dark", side * 2.2, -4.1, -4.45, 3, 2, 1)
        s.head("blazing_solar_eye", "lens", side * 2.2, -4.1, -4.95, 2, 1, 1, 0, 0, side * 14, inf=-0.12)
        s.head("swept_cheek_feather", "bone", side * 3.5, -2.4, -2.2, 2, 4, 5, -10, side * 14, -side * 12)
        s.head("crimson_cheek_slash", "cloth2", side * 3.9, -2.2, -2.4, 1, 3, 3, -10, side * 14, -side * 12, inf=-0.08)
    s.head("avian_tail_crest", "bone", 0, -5.8, 4.4, 4, 3, 2, -16, 0, 0)

    # 2. NEZAREC'S SIN (Warlock Helmet: Narrow Abyssal Faceplate + Sweeping Multi-Segment Curved Horns!)
    s.start("nezarecs_sin")
    s.shell("dark")
    s.head("abyssal_narrow_mask", "plate", 0, -3.8, -4.2, 5, 8, 2, 4, 0, 0, inf=0.10)
    s.head("pointed_chin_spire", "metal", 0, -0.2, -4.55, 3, 2, 2, -18, 0, 0)
    s.head("void_vertical_slit", "lens", 0, -3.9, -5.0, 1, 6, 1, inf=-0.14)
    s.head("void_crown_glow", "signal", 0, -7.2, -3.8, 3, 1, 2, inf=-0.08)
    for side in (-1, 1):
        s.head("fluted_cheek_blade", "metal", side * 2.6, -3.4, -3.4, 2, 6, 3, 0, -side * 16, side * 8)
        # Iconic wide-sweeping 3-segment curved Abyssal Horns!
        s.head("horn_jaw_base", "trim", side * 4.0, -3.2, -1.0, 2, 3, 3, 8, 0, -side * 28)
        s.head("horn_mid_sweep", "bone", side * 5.2, -6.2, -0.4, 2, 5, 2, 6, 0, -side * 12)
        s.head("horn_inward_tip", "trim", side * 4.3, -10.2, 0.2, 2, 5, 2, -8, 0, side * 22, inf=-0.12)
        s.head("horn_energy_slit", "signal", side * 4.7, -6.2, -1.35, 1, 3, 1, 6, 0, -side * 12, inf=-0.18)
    s.head("occipital_spine", "plate", 0, -4.4, 4.3, 4, 5, 2)

    # 3. ACTIUM WAR RIG (Titan Chestplate: Octagonal Ballistic Plate + Dual 3D Shell Belts + 3 Pouches!)
    s.start("actium_war_rig")
    s.liner("cloth")
    s.body("octagonal_ballistic_plate", "bone", 0, 4.2, -1.2, 8, 7, 4, inf=0.34)
    s.body("sternum_armor_bevel", "plate", 0, 3.8, -3.45, 6, 5, 1, inf=0.06)
    for side in (-1, 1):
        s.body("shoulder_rig_strap", "cloth2", side * 2.6, 1.4, -2.4, 2, 4, 3, 8, 0, 0)
        # Angled Auto-Rifle Ammunition Feed Chute + 4 Individual Brass/Teal Shells per side!
        s.body("ammo_chute_track", "dark", side * 2.3, 5.2, -3.55, 4, 2, 1, 0, 0, side * 28)
        for sh in range(4):
            sx = side * (1.1 + sh * 0.85)
            sy = 4.4 + sh * 0.48
            s.body(f"brass_shell_{sh}", "trim", sx, sy, -3.95, 1, 2, 1, 0, 0, side * 28, inf=-0.18)
            s.body(f"teal_casing_{sh}", "mark", sx, sy + 0.55, -4.02, 1, 1, 1, 0, 0, side * 28, inf=-0.20)
        s.arm(side, "assault_pauldron", "plate", 1.8, -0.1, 0, 5, 4, 5, 0, 0, -side * 10, inf=0.12)
        s.arm(side, "arm_ammo_band", "trim", 2.6, 1.2, 0, 4, 1, 5, 0, 0, -side * 10, inf=0.08)
        s.arm(side, "tactical_vambrace", "iron", 1.15, 6.6, 0, 4, 4, 4, inf=0.36)
    # 3 Asymmetric Tactical Auto-Rifle Magazine Pouches along lower rig (exact D2 layout!)
    s.body("mag_pouch_r1", "bone", -2.8, 9.6, -2.9, 2, 4, 2, inf=0.05)
    s.body("mag_pouch_r2", "bone", -0.7, 9.6, -2.9, 2, 4, 2, inf=0.05)
    s.body("wide_utility_pouch_l", "cloth2", 2.2, 9.6, -2.9, 3, 4, 2, inf=0.10)
    # Rear Auto-Loader Feed Hopper Backpack
    s.body("rear_ammo_hopper", "plate", 0, 4.4, 3.2, 6, 6, 3)
    s.body("rear_feed_belt", "trim", 2.4, 5.8, 3.4, 2, 3, 2, 0, 0, -14)

    # 4. HEART OF INMOST LIGHT (Titan Chestplate: Shattered Cuirass Leaking Blazing Paracausal Light!)
    s.start("heart_of_inmost_light")
    s.liner("cloth")
    s.body("fractured_left_thorax", "plate", 2.1, 4.2, -1.1, 4, 7, 4, 0, 0, 4, inf=0.30)
    s.body("fractured_right_thorax", "metal", -2.2, 4.4, -1.1, 4, 7, 4, 0, 0, -6, inf=0.28)
    s.body("gold_collar_gorget", "trim", 0, 1.0, -2.6, 7, 2, 2, inf=0.08)
    # Shattered sternum chasm + blazing cyan-white Light crystal shards erupting outward!
    s.body("inner_light_furnace", "lens", 0, 4.4, -3.2, 3, 6, 2)
    s.body("blazing_core_ray", "signal", 0, 4.2, -4.15, 2, 4, 2, 8, 0, 12, inf=-0.06)
    for side in (-1, 1):
        s.body("light_fissure_upper", "signal", side * 1.9, 2.6, -3.75, 3, 1, 1, 0, 0, -side * 32, inf=-0.14)
        s.body("light_fissure_lower", "mark", side * 1.7, 6.4, -3.75, 3, 1, 1, 0, 0, side * 28, inf=-0.14)
        s.arm(side, "cracked_knight_pauldron", "plate", 2.0, -0.4, 0, 5, 4, 5, 0, 0, -side * 14, inf=0.14)
        s.arm(side, "pauldron_light_crack", "signal", 3.4, -0.4, -2.2, 2, 1, 2, 0, 0, -side * 22, inf=-0.12)
        s.arm(side, "inmost_vambrace", "metal", 1.15, 6.5, 0, 4, 5, 4, inf=0.36)
    s.body("dorsal_light_crack", "signal", 0, 4.2, 2.8, 2, 6, 1, inf=-0.08)

    # 5. SYNTHOCEPS (Titan Biotic Frame: Massive Muscular Bio-Deltoids + Glowing Neural Veins!)
    s.start("synthoceps")
    s.liner("cloth")
    s.body("biotic_ribcage", "plate", 0, 4.4, -1.0, 8, 7, 4, inf=0.28)
    s.body("neural_sternum_plexus", "lens", 0, 4.2, -3.55, 2, 5, 1, inf=-0.10)
    for side in (-1, 1):
        s.body("pectoral_bio_vein", "signal", side * 2.0, 3.8, -3.45, 3, 1, 1, 0, 0, -side * 24, inf=-0.12)
        # Oversized organic muscular Synthoceps shoulder deltoids & thick bio-gauntlets!
        s.arm(side, "hypertrophic_deltoid", "plate", 2.4, -0.4, 0, 6, 6, 6, 0, 0, -side * 12, inf=0.16)
        s.arm(side, "deltoid_neural_vein_1", "signal", 4.1, -0.6, -1.4, 2, 5, 1, 8, 0, -side * 16, inf=-0.12)
        s.arm(side, "deltoid_front_vein_a", "lens", 2.4, -0.5, -3.15, 3, 1, 1, 0, 0, -side * 28, inf=-0.10)
        s.arm(side, "deltoid_front_vein_b", "signal", 2.8, 0.9, -3.12, 3, 1, 1, 0, 0, side * 22, inf=-0.12)
        s.arm(side, "forearm_front_vein", "signal", 1.6, 6.4, -2.65, 2, 4, 1, 0, 0, -side * 14, inf=-0.12)
        s.arm(side, "deltoid_neural_vein_2", "mark", 3.8, 0.2, 1.4, 2, 4, 1, -10, 0, -side * 12, inf=-0.12)
        s.arm(side, "biotic_forearm_muscle", "cloth2", 1.4, 6.4, 0, 5, 5, 5, inf=0.22)
        s.arm(side, "forearm_glowing_tendon", "lens", 3.1, 6.4, -1.2, 1, 5, 1, 6, 0, 0, inf=-0.10)
    s.body("dorsal_spinal_cord", "signal", 0, 4.4, 2.6, 2, 7, 1, inf=-0.08)

    # 6. NECROTIC GRIP (Warlock Weapons-of-Sorrow Carapace + Bone Talons + Emerald Soulfire Wisps!)
    s.start("necrotic_grip")
    s.liner("dark")
    s.body("corrupted_sorrow_mantle", "plate", 0, 4.4, -0.9, 8, 8, 4, inf=0.28)
    s.body("soulfire_heart_fissure", "lens", 0, 4.2, -3.55, 2, 6, 1, inf=-0.10)
    for side in (-1, 1):
        for r_idx in range(3):
            s.body(f"chitin_rib_{r_idx}", "bone", side * 2.2, 2.2 + r_idx * 2.0, -3.25, 3, 1, 2, 0, 0, -side * 22)
        s.arm(side, "chitin_shoulder_husk", "plate", 1.9, -0.2, 0, 5, 4, 5, 0, 0, -side * 14, inf=0.10)
        # Corrupted Necrotic Gauntlets with Bone Claws & Drifting Emerald Soulfire Wisps!
        s.arm(side, "necrotic_gauntlet_husk", "iron", 1.3, 6.6, 0, 4, 5, 4, inf=0.42)
        s.arm(side, "poison_vapor_plume_1", "signal", 3.2, 5.4, -1.2, 1, 4, 2, -18, 0, -side * 18, inf=-0.08)
        s.arm(side, "poison_vapor_plume_2", "lens", 2.9, 3.2, 1.1, 1, 4, 2, 22, 0, -side * 14, inf=-0.10)
        s.arm(side, "bone_knuckle_talon", "bone", 2.6, 8.8, -1.6, 1, 3, 2, -12, 0, -side * 10, inf=-0.12)
    s.body("dorsal_soulfire_vent", "signal", 0, 3.8, 2.8, 3, 5, 1, inf=-0.08)

    # 7. LUCKY PANTS (Hunter Leggings: Leather Chaps + Cartridge Gunbelt + 3D Holstered Hand Cannon!)
    s.start("lucky_pants")
    s.trousers()
    # Slanted Tex Mechanica gunbelt + golden buckle + brass revolver cartridges!
    s.body("slanted_gunbelt", "cloth2", 0, 11.4, 0, 8, 2, 4, 0, 0, 5, inf=0.48)
    s.body("tex_brass_buckle", "trim", 0, 11.3, -2.75, 3, 2, 1, 0, 0, 5)
    for c_idx in range(4):
        s.body(f"belt_cartridge_{c_idx}", "signal", -3.2 + c_idx * 0.9, 11.2, -2.65, 1, 2, 1, inf=-0.20)
    for side in (-1, 1):
        s.leg(side, "leather_chap_panel", "plate", 1.1, 3.6, -0.4, 3, 6, 4, 0, 0, -side * 4, inf=0.16)
        s.leg(side, "thigh_buckle_strap", "trim", 0.1, 4.4, 0, 4, 1, 4, inf=0.34)
    # Right-thigh Illegally Modded Holster + 3D Hand Cannon (Barrel, Cylinder, Western Grip)!
    s.leg(-1, "leather_holster_pouch", "cloth2", 2.2, 3.8, -0.2, 2, 5, 3, 8, 0, 6)
    s.leg(-1, "holstered_hc_cylinder", "trim", 2.85, 2.2, -0.4, 2, 2, 2, 8, 0, 6, inf=-0.04)
    s.leg(-1, "holstered_hc_barrel", "bone", 2.85, 4.9, -0.6, 1, 5, 2, 8, 0, 6, inf=-0.05)
    s.leg(-1, "holstered_hc_grip", "mark", 2.95, 0.6, 0.9, 1, 3, 2, -28, 0, 12)
    # Left-hip frontier bowie sheath
    s.leg(1, "hip_knife_sheath", "cloth2", 2.1, 3.2, 0.6, 1, 4, 2, -14, 0, -6)

    # 8. LION RAMPANT (Titan Boots: Knightly Enamel Greaves + Crimson Stripe + Twin Jump-Jet Pods!)
    s.start("lion_rampant")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "knight_enamel_knee", "bone", 0, 5.3, -2.3, 4, 3, 2, -12, 0, 0, inf=0.10)
        s.leg(side, "white_enamel_shin", "plate", 0, 8.6, -2.0, 4, 5, 2, 4, 0, 0, inf=0.18)
        s.leg(side, "crimson_heraldic_stripe", "trim", 0.5, 8.5, -2.95, 2, 5, 1, 4, 0, 0, inf=-0.10)
        s.leg(side, "armored_knight_sabaton", "iron", 0, 11.45, -0.7, 4, 2, 5, inf=0.28)
        # Large bolted side/rear Rocket Vernier Jump-Jet Thruster Pod + Stabilizer Fin + Glowing Nozzle!
        s.leg(side, "jump_jet_pod", "metal", 2.35, 7.8, 1.2, 2, 5, 3, 14, 0, -side * 10)
        s.leg(side, "jet_intake_cowl", "plate", 2.45, 5.4, 0.9, 2, 2, 3, 14, 0, -side * 10, inf=0.06)
        s.leg(side, "aero_stabilizer_wing", "trim", 3.4, 7.6, 1.8, 1, 4, 3, -12, 0, -side * 24)
        s.leg(side, "vernier_exhaust_glow", "lens", 2.35, 10.5, 1.7, 2, 1, 2, 14, 0, -side * 10, inf=-0.12)

    # 9. GAUSS REDLINE PLATING (Tenno Boots: Chrome Speedster Greaves + Fanned Open Cyan Redline Fins!)
    s.start("gauss_redline_plating")
    s.boots()
    for side in (-1, 1):
        s.leg(side, "aero_chrome_knee", "bone", 0, 5.0, -2.4, 3, 4, 2, -18, 0, 0, inf=0.08)
        s.leg(side, "gold_knee_crest", "trim", 0, 4.6, -3.1, 1, 3, 1, -18, 0, 0, inf=-0.10)
        s.leg(side, "chrome_turbine_shin", "plate", 0, 8.6, -2.0, 4, 5, 2, 6, 0, 0, inf=0.16)
        s.leg(side, "shin_cyan_conduit", "lens", 0, 8.6, -3.05, 1, 4, 1, 6, 0, 0, inf=-0.14)
        s.leg(side, "runner_blade_sole", "iron", 0, 11.5, -0.8, 4, 2, 5, inf=0.20)
        # Deployed Multi-Blade Redline Electro-Thermal Cooling Fins fanned open along outer calf!
        s.leg(side, "redline_fin_housing", "metal", 2.1, 7.4, 0.4, 2, 5, 3, 0, 0, -side * 8)
        s.leg(side, "open_cyan_fin_upper", "signal", 3.3, 6.2, 0.6, 1, 3, 3, -16, 0, -side * 34, inf=-0.08)
        s.leg(side, "open_cyan_fin_lower", "lens", 3.2, 8.6, 0.8, 1, 3, 3, -22, 0, -side * 28, inf=-0.08)
