#!/usr/bin/env python3
"""Deterministic pure-stdlib asset generator for Ageless Arsenal 8.0:
- 66 StatusType icons: 64x64 HD (textures/gui/statuses/) + 16x16 PixelForge (textures/gui/statuses_pixel/, strict alpha in {0, 255})
- 14 new Weapon Perk icons (321..326, 423..430): 64x64 HD (perks/) + 16x16 PixelForge (perks_pixel/)
- All missing Destiny & Warframe Ability icons (26 frames, 101 actives, 27 passives): 64x64 HD (abilities_hd/) + 16x16 PixelForge (abilities_pixel/)
- 16 Exotic Warframe Mod 32x32 card emblems (textures/gui/warframe/mods/)

Uses only Python 3 standard library (zlib, struct, math, re, hashlib) so both local ModDevGradle
and GitHub Actions runners build deterministically without external pip packages.
"""

from __future__ import annotations

import hashlib
import math
from pathlib import Path
import re
import struct
import zlib

REPO = Path(__file__).resolve().parent.parent
GUI_DIR = REPO / "src/main/resources/assets/destiny2mc/textures/gui"


def write_rgba_png(path: Path, width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    idx = 0
    for _ in range(height):
        raw.append(0)  # filter type 0 (None)
        for _ in range(width):
            r, g, b, a = pixels[idx]
            raw.extend((r & 255, g & 255, b & 255, a & 255))
            idx += 1

    def chunk(tag: bytes, data: bytes) -> bytes:
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.write_bytes(png)


def clamp8(v: float) -> int:
    return max(0, min(255, int(round(v))))


def rgb_from_argb(argb: int) -> tuple[int, int, int]:
    return ((argb >> 16) & 255, (argb >> 8) & 255, argb & 255)


def hue_shifted_ramp(base_rgb: tuple[int, int, int]) -> list[tuple[int, int, int, int]]:
    """PixelForge 4-step hue-shifted ramp: cool deep shadow -> dark mid -> vibrant base -> warm cream highlight."""
    r, g, b = base_rgb
    outline = (
        clamp8(r * 0.16 + 10),
        clamp8(g * 0.14 + 12),
        clamp8(b * 0.24 + 28),
        255,
    )
    shadow = (
        clamp8(r * 0.48 + 8),
        clamp8(g * 0.44 + 10),
        clamp8(b * 0.62 + 26),
        255,
    )
    mid = (r, g, b, 255)
    highlight = (
        clamp8(r * 0.55 + 255 * 0.45),
        clamp8(g * 0.58 + 245 * 0.42),
        clamp8(b * 0.48 + 205 * 0.52),
        255,
    )
    return [outline, shadow, mid, highlight]


def glyph_kind_for_key(key: str) -> int:
    k = key.lower()
    if any(w in k for w in ("scorch", "heat", "ignite", "ignition", "sun", "sol_", "radiant", "flame", "fire", "solar", "brimstone", "blaze", "thermal", "molten", "wolves", "howling", "breach_surge")):
        return 0  # Flame / Solar corona
    if any(w in k for w in ("freeze", "cold", "stasis", "frost", "snow", "ice", "avalanche", "split")):
        return 1  # Cryo crystal / 6-point snowflake
    if any(w in k for w in ("jolt", "arc", "elec", "shock", "bolt", "storm", "thunder", "mach", "redline", "eddy", "gyro", "coil", "cathode", "rotor", "discharge")):
        return 2  # Lightning bolt
    if any(w in k for w in ("void", "volatile", "weaken", "suppress", "devour", "overshield", "repulsor", "cosmology", "magnet", "pull", "crush", "molecular", "wormhole", "antimatter", "eclipse")):
        return 3  # Singularity / Void ring
    if any(w in k for w in ("nanite", "siva", "strand", "sever", "unravel", "suspend", "woven", "toxin", "viral", "corrosive", "gas", "necrotic", "spore", "miasma", "lash", "thrall", "devourer", "blight", "torment")):
        return 4  # SIVA / Biohazard / Strand weave diamond
    if any(w in k for w in ("shield", "iron_skin", "overguard", "mesmer", "shell", "ward", "defy", "plating", "absorb")):
        return 5  # Aegis chevron shield
    if any(w in k for w in ("cure", "restoration", "vitality", "remedium", "dispensary", "rally", "verse", "mote", "explosive_light", "orbs")):
        return 6  # Radiant cross / sanctuary star
    if any(w in k for w in ("honed", "memento", "fan_fire", "slash", "bleed", "blade", "wail", "sword", "cut", "wrathful", "recompense", "ukko", "fangs", "javelin", "spear", "tally")):
        return 7  # Cleaving diagonal blade
    h = hashlib.sha256(k.encode("utf-8")).digest()[0]
    return h % 8


def render_pixel_16(key: str, base_rgb: tuple[int, int, int], badge_style: str) -> list[tuple[int, int, int, int]]:
    """Strict 16x16 PixelForge sprite: alpha is strictly 0 or 255, selective outline, hue-shifted 4-tone shading."""
    out, shd, mid, hi = hue_shifted_ramp(base_rgb)
    grid = [[0 for _ in range(16)] for _ in range(16)]  # 0=trans, 1=out, 2=shd, 3=mid, 4=hi
    kind = glyph_kind_for_key(key)
    seed = hashlib.sha256(key.encode("utf-8")).digest()
    variant = seed[1] & 3

    def put(x: int, y: int, val: int) -> None:
        if 1 <= x <= 14 and 1 <= y <= 14:
            grid[y][x] = val

    # Optional subtle badge frame for perks/abilities so silhouettes pop cleanly
    if badge_style == "perk":
        for y in range(1, 15):
            for x in range(1, 15):
                md = abs(x - 7.5) + abs(y - 7.5)
                if 6.2 <= md <= 7.4:
                    grid[y][x] = 2

    if kind == 0:  # Flame
        pts_mid = [(7, 3), (8, 2), (8, 3), (6, 4), (7, 4), (8, 4), (9, 4),
                   (5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (10, 5),
                   (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6),
                   (4, 7), (5, 7), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (11, 7),
                   (4, 8), (5, 8), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (11, 8),
                   (5, 9), (6, 9), (7, 9), (8, 9), (9, 9), (10, 9),
                   (5, 10), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10),
                   (6, 11), (7, 11), (8, 11), (9, 11), (7, 12), (8, 12)]
        for x, y in pts_mid:
            put(x, y, 2 if y >= 10 or x >= 10 else 3)
        for x, y in [(7, 5), (8, 5), (7, 6), (8, 6), (7, 7), (8, 7), (6, 7), (7, 8), (8, 8), (7, 9)]:
            put(x, y, 4)
    elif kind == 1:  # Crystal / Snowflake
        for i in range(2, 14):
            put(7, i, 3); put(8, i, 3)
            put(i, 7, 3); put(i, 8, 3)
        for d in range(-4, 5):
            put(7 + d, 7 + d, 2 if d > 0 else 4)
            put(8 - d, 7 + d, 2 if d > 0 else 4)
        for x, y in [(7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7), (7, 8), (8, 8)]:
            put(x, y, 4)
    elif kind == 2:  # Lightning bolt
        bolt = [(9, 2), (10, 2), (8, 3), (9, 3), (7, 4), (8, 4), (6, 5), (7, 5),
                (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6),
                (7, 7), (8, 7), (9, 7), (10, 7),
                (7, 8), (8, 8), (6, 9), (7, 9), (6, 10), (7, 10), (5, 11), (6, 11), (5, 12), (4, 13)]
        for x, y in bolt:
            put(x, y, 2 if y >= 10 else 3)
        for x, y in [(9, 2), (8, 3), (7, 4), (6, 6), (7, 6), (8, 6), (7, 7), (7, 8), (6, 9)]:
            put(x, y, 4)
    elif kind == 3:  # Void ring / singularity
        for y in range(2, 14):
            for x in range(2, 14):
                dx, dy = x - 7.5, y - 7.5
                dist = math.hypot(dx, dy)
                if 3.2 <= dist <= 5.3:
                    put(x, y, 4 if (dx + dy < -1) else (3 if dy < 2 else 2))
                elif dist <= 1.8:
                    put(x, y, 4 if (dx < 0 and dy < 0) else 2)
    elif kind == 4:  # Strand / Toxin weave diamond
        for y in range(2, 14):
            for x in range(2, 14):
                md = abs(x - 7.5) + abs(y - 7.5)
                if md <= 5.5:
                    if 2.0 <= md <= 3.2:
                        put(x, y, 2)
                    else:
                        put(x, y, 4 if (x + y <= 13) else 3)
        if variant & 1:
            put(4, 4, 4); put(11, 4, 3); put(4, 11, 3); put(11, 11, 2)
    elif kind == 5:  # Shield aegis
        for y in range(2, 14):
            half = 5 if y <= 7 else max(1, 13 - y)
            for x in range(8 - half, 8 + half):
                if 2 <= x <= 13:
                    edge = (x == 8 - half or x == 8 + half - 1 or y == 2)
                    put(x, y, 4 if (edge and x <= 8 and y <= 8) else (2 if x >= 9 or y >= 10 else 3))
        put(7, 5, 4); put(8, 5, 4); put(7, 6, 4); put(8, 6, 4)
    elif kind == 6:  # Radiant cross / star
        for y in range(2, 14):
            for x in range(2, 14):
                in_v = (6 <= x <= 9 and 2 <= y <= 13)
                in_h = (6 <= y <= 9 and 2 <= x <= 13)
                if in_v or in_h:
                    put(x, y, 2 if (x >= 9 or y >= 10) else 3)
        for x, y in [(7, 4), (8, 4), (7, 5), (8, 5), (4, 7), (5, 7), (7, 7), (8, 7), (7, 8), (8, 8)]:
            put(x, y, 4)
    else:  # Blade / Cleave
        for i in range(2, 13):
            put(15 - i, i, 4)
            put(14 - i, i, 3)
            if i <= 10:
                put(16 - i, i + 1, 2)
        for x, y in [(3, 11), (4, 11), (5, 12), (5, 13), (3, 13), (2, 13)]:
            put(x, y, 4 if y == 11 else 2)

    # Selective 1px outer outline (strictly alpha=255 on outline, alpha=0 outside)
    final_grid = [row[:] for row in grid]
    for y in range(16):
        for x in range(16):
            if grid[y][x] == 0:
                has_n = False
                for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= nx < 16 and 0 <= ny < 16 and grid[ny][nx] >= 2:
                        has_n = True
                        break
                if has_n:
                    final_grid[y][x] = 1

    palette = [(0, 0, 0, 0), out, shd, mid, hi]
    return [palette[final_grid[y][x]] for y in range(16) for x in range(16)]


def render_hd_64(key: str, base_rgb: tuple[int, int, int], style: str) -> list[tuple[int, int, int, int]]:
    """Crisp 64x64 HD geometric Destiny/Warframe glyph with anti-aliased vector SDF shapes."""
    r, g, b = base_rgb
    hi = (clamp8(r * 0.45 + 255 * 0.55), clamp8(g * 0.48 + 250 * 0.52), clamp8(b * 0.42 + 225 * 0.58))
    dk = (clamp8(r * 0.25 + 12), clamp8(g * 0.24 + 14), clamp8(b * 0.30 + 22))
    kind = glyph_kind_for_key(key)
    seed = hashlib.sha256(key.encode("utf-8")).digest()
    rot_off = (seed[2] % 6) * 0.12

    pixels: list[tuple[int, int, int, int]] = []
    cx, cy = 31.5, 31.5
    for py in range(64):
        for px in range(64):
            dx = px - cx
            dy = py - cy
            dist = math.hypot(dx, dy)
            ang = math.atan2(dy, dx) + rot_off

            bg_alpha = 0.0
            if style == "perk":
                ring = 27.5 - dist
                if ring > 0:
                    bg_alpha = min(1.0, ring * 0.9) * 0.42
            elif style == "ability":
                diam = 28.0 - (abs(dx) * 0.82 + abs(dy) * 0.82)
                if diam > 0:
                    bg_alpha = min(1.0, diam * 0.85) * 0.38
            else:
                hex_d = 26.5 - max(abs(dx) * 0.866 + abs(dy) * 0.5, abs(dy))
                if hex_d > 0:
                    bg_alpha = min(1.0, hex_d * 0.9) * 0.36

            # Outer border ring
            rim_d = abs(dist - 26.5) if style == "perk" else abs((abs(dx) + abs(dy)) * 0.72 - 22.5)
            rim_alpha = max(0.0, 1.0 - rim_d / 1.45) * 0.85

            # Foreground geometric SDF
            fg = 0.0
            core = 0.0
            if kind == 0:  # Solar corona / flame
                wave = math.sin(ang * 6.0) * 3.2
                d_sun = (15.5 + wave) - dist
                fg = max(0.0, min(1.0, d_sun / 1.4))
                core = max(0.0, min(1.0, (9.2 - dist) / 1.4))
            elif kind == 1:  # Stasis / Cold 6-spoke crystal
                spoke = min(abs(dx), abs(dy), abs(dx * 0.866 - dy * 0.5), abs(dx * 0.866 + dy * 0.5))
                if dist < 21.5:
                    fg = max(0.0, min(1.0, (3.2 - spoke) / 1.2))
                core = max(0.0, min(1.0, (7.5 - (abs(dx) + abs(dy)) * 0.72) / 1.3))
                fg = max(fg, core)
            elif kind == 2:  # Arc lightning chevron
                zag_x = -dy * 0.42 + (4.5 if dy < 0 else -4.5)
                d_bolt = 4.6 - abs(dx - zag_x)
                if abs(dy) < 21.0:
                    fg = max(0.0, min(1.0, d_bolt / 1.3))
                    core = max(0.0, min(1.0, (2.3 - abs(dx - zag_x)) / 1.2))
            elif kind == 3:  # Void vortex ring + core
                ring1 = max(0.0, 1.0 - abs(dist - 15.2) / 2.8)
                core = max(0.0, min(1.0, (6.8 - dist) / 1.4))
                fg = max(ring1, core)
            elif kind == 4:  # Strand / Biohazard tri-weave
                petal = abs(math.cos(ang * 3.0)) * 11.5 + 6.5
                fg = max(0.0, min(1.0, (petal - dist) / 1.5))
                hole = max(0.0, min(1.0, (4.2 - dist) / 1.2))
                fg = max(0.0, fg - hole * 0.75)
                core = max(0.0, 1.0 - abs(dist - 9.5) / 2.2)
            elif kind == 5:  # Shield aegis
                taper = 16.5 if dy < 0 else max(0.0, 16.5 - dy * 0.72)
                if -17.0 <= dy <= 21.0 and abs(dx) <= taper:
                    edge_dist = min(taper - abs(dx), dy + 17.0, 21.0 - dy)
                    fg = max(0.0, min(1.0, edge_dist / 1.4))
                    core = max(0.0, 1.0 - abs(edge_dist - 3.2) / 1.8)
            elif kind == 6:  # Sanctuary cross / 4-point star
                star = (abs(dx) ** 0.65 + abs(dy) ** 0.65)
                fg = max(0.0, min(1.0, (7.4 - star) / 0.85))
                core = max(0.0, min(1.0, (4.8 - star) / 0.85))
            else:  # Diagonal blade + crossguard
                diag = (dx + dy) * 0.7071
                perp = (dx - dy) * 0.7071
                if -20.0 <= diag <= 18.0:
                    w_blade = 3.8 * (1.0 - max(0.0, (diag - 6.0) / 14.0))
                    fg = max(fg, max(0.0, min(1.0, (w_blade - abs(perp)) / 1.2)))
                    core = max(core, max(0.0, min(1.0, (w_blade * 0.45 - abs(perp)) / 1.1)))
                if abs(diag + 9.0) <= 2.4 and abs(perp) <= 10.5:
                    fg = max(fg, 0.95)

            a_total = max(bg_alpha, rim_alpha, fg)
            if a_total <= 0.01:
                pixels.append((0, 0, 0, 0))
                continue

            # Blend dark plate -> mid color -> highlight core
            cr = dk[0] * (1.0 - fg) + r * fg
            cg = dk[1] * (1.0 - fg) + g * fg
            cb = dk[2] * (1.0 - fg) + b * fg
            if rim_alpha > fg:
                t_rim = rim_alpha * 0.75
                cr = cr * (1.0 - t_rim) + r * t_rim
                cg = cg * (1.0 - t_rim) + g * t_rim
                cb = cb * (1.0 - t_rim) + b * t_rim
            if core > 0:
                cr = cr * (1.0 - core * 0.85) + hi[0] * (core * 0.85)
                cg = cg * (1.0 - core * 0.85) + hi[1] * (core * 0.85)
                cb = cb * (1.0 - core * 0.85) + hi[2] * (core * 0.85)

            pixels.append((clamp8(cr), clamp8(cg), clamp8(cb), clamp8(a_total * 255.0)))
    return pixels


def render_mod_32(mod_id: str, family: str, accent_rgb: tuple[int, int, int]) -> list[tuple[int, int, int, int]]:
    """32x32 Warframe Exotic Mod card emblem matching tools/mod_glyphs.py octagonal bevel geometry."""
    fields = {
        "rifle": ((34, 62, 64), (66, 103, 96), (242, 204, 75)),
        "shotgun": ((67, 56, 53), (112, 82, 78), (242, 204, 75)),
        "pistol": ((51, 61, 74), (77, 102, 127), (242, 204, 75)),
        "melee": ((59, 53, 67), (104, 87, 110), (242, 204, 75)),
        "primary": ((57, 64, 58), (100, 105, 87), (242, 204, 75)),
    }
    shadow, edge, gold = fields.get(family, fields["rifle"])
    ink = (19, 32, 39, 255)
    out, shd, mid, hi = hue_shifted_ramp(accent_rgb)
    glyph16 = render_pixel_16(mod_id, accent_rgb, "status")

    pixels: list[tuple[int, int, int, int]] = []
    for y in range(32):
        for x in range(32):
            # Chamfered Warframe octagonal mod tile bounds
            inside_outer = (2 <= x <= 29 and 1 <= y <= 30 and (x + y >= 6) and ((31 - x) + y >= 6) and (x + (31 - y) >= 6) and ((31 - x) + (31 - y) >= 6))
            if not inside_outer:
                pixels.append((0, 0, 0, 0))
                continue
            inside_inner = (3 <= x <= 28 and 2 <= y <= 29 and (x + y >= 8) and ((31 - x) + y >= 8) and (x + (31 - y) >= 8) and ((31 - x) + (31 - y) >= 8))
            if not inside_inner:
                # Exotic gold top/bottom glint along bevel
                if y <= 3 or y >= 28:
                    pixels.append((gold[0], gold[1], gold[2], 255))
                else:
                    pixels.append(ink)
                continue

            # Diagonal sheen band
            diag = x + y
            bg = edge if 22 <= diag <= 29 else shadow
            col = (bg[0], bg[1], bg[2], 255)

            # Composite 16x16 crisp emblem scaled 1.5x / centered inside 32x32 window (x=8..23, y=8..23)
            if 8 <= x < 24 and 8 <= y < 24:
                gp = glyph16[(y - 8) * 16 + (x - 8)]
                if gp[3] > 0:
                    col = gp
            elif (x in (5, 26) and 6 <= y <= 10) or (y in (4, 27) and 13 <= x <= 18):
                col = (gold[0], gold[1], gold[2], 255)

            pixels.append(col)
    return pixels


def element_rgb(elem: str) -> tuple[int, int, int]:
    e = elem.lower()
    if e == "solar":
        return (255, 132, 42)
    if e == "arc":
        return (76, 212, 255)
    if e == "void":
        return (181, 101, 255)
    if e == "stasis":
        return (108, 174, 255)
    if e == "strand":
        return (62, 232, 148)
    return (235, 206, 112)


def main() -> None:
    # 1. Parse all StatusType entries from StatusType.java
    st_src = (REPO / "src/main/java/com/jax/destiny2mc/status/StatusType.java").read_text(encoding="utf-8")
    status_matches = re.findall(
        r'^\s+[A-Z0-9_]+\("([a-z0-9_]+)",\s*"[^"]+",\s*OriginSeries\.[A-Z_]+,\s*Kind\.[A-Z_]+,\s*StackRule\.[A-Z0-9_]+,\s*\d+,\s*0x([0-9A-Fa-f]{8})',
        st_src,
        flags=re.MULTILINE,
    )
    for sid, hex_argb in status_matches:
        rgb = rgb_from_argb(int(hex_argb, 16))
        write_rgba_png(GUI_DIR / "statuses" / f"{sid}.png", 64, 64, render_hd_64(sid, rgb, "status"))
        write_rgba_png(GUI_DIR / "statuses_pixel" / f"{sid}.png", 16, 16, render_pixel_16(sid, rgb, "status"))

    # 2. Generate the 14 new Perk icons (321..326, 423..430) + any missing perk icons
    new_perks: dict[int, tuple[str, tuple[int, int, int]]] = {
        321: ("discord_arc", (110, 210, 255)),
        322: ("attrition_orbs_sun", (245, 220, 120)),
        323: ("repulsor_brace_void_shield", (185, 108, 255)),
        324: ("loose_change_strand", (96, 232, 148)),
        325: ("eddy_current_arc_bolt", (82, 216, 255)),
        326: ("auto_loading_mote", (190, 215, 240)),
        423: ("desperate_measures_flame", (255, 140, 66)),
        424: ("golden_tricorn_solar", (255, 214, 92)),
        425: ("cascade_point_shock", (110, 231, 255)),
        426: ("precision_instrument_ice", (166, 227, 255)),
        427: ("surrounded_blade", (238, 118, 92)),
        428: ("killing_tally_slash", (242, 102, 88)),
        429: ("explosive_light_verse", (255, 232, 128)),
        430: ("controlled_burst_flame", (255, 162, 74)),
    }
    for pid, (pkey, rgb) in new_perks.items():
        write_rgba_png(GUI_DIR / "perks" / f"perk_{pid}.png", 64, 64, render_hd_64(pkey, rgb, "perk"))
        write_rgba_png(GUI_DIR / "perks_pixel" / f"perk_{pid}.png", 16, 16, render_pixel_16(pkey, rgb, "perk"))

    # 3. Generate any missing Ability icons across Destiny & Warframe catalogs (both wf_<id> and <id>)
    aa_src = (REPO / "src/main/java/com/jax/destiny2mc/binder/ActiveAbilities.java").read_text(encoding="utf-8")
    pa_src = (REPO / "src/main/java/com/jax/destiny2mc/binder/PassiveAbilities.java").read_text(encoding="utf-8")
    wf_src = (REPO / "src/main/java/com/jax/destiny2mc/binder/WarframeBinderCatalog.java").read_text(encoding="utf-8")
    wa_src = (REPO / "src/main/java/com/jax/destiny2mc/tenno/abilities/WarframeAbilityId.java").read_text(encoding="utf-8")

    ability_elems: dict[str, str] = {}
    for m_id, m_el in re.findall(r'^\s+([A-Z0-9_]+)\("[^"]+",\s*"([a-z]+)"', aa_src, flags=re.MULTILINE):
        ability_elems[m_id.lower()] = m_el
    for p_id in re.findall(r'entry\(\s*"([a-z0-9_]+)"', pa_src):
        ability_elems.setdefault(p_id, "solar")
    for wf_id, wf_el in re.findall(r'"(wf_[a-z0-9_]+)",\s*"[^"]+",\s*"([a-z]+)"', wf_src):
        if not wf_id.endswith("_"):
            ability_elems[wf_id] = wf_el
    for wf_any in re.findall(r'"(wf_[a-z0-9_]+)"', wf_src):
        if not wf_any.endswith("_"):
            ability_elems.setdefault(wf_any, "solar")
    for raw_id in re.findall(r'WarframeId\.[A-Z_]+,\s*"([a-z0-9_]+)"', wa_src):
        pref = f"wf_{raw_id}"
        el = ability_elems.get(pref, "arc")
        ability_elems.setdefault(raw_id, el)
        ability_elems.setdefault(pref, el)
    for extra in ("unbound", "unidentified"):
        ability_elems.setdefault(extra, "kinetic")

    for aid, elem in sorted(ability_elems.items()):
        hd_p = GUI_DIR / "abilities_hd" / f"{aid}.png"
        px_p = GUI_DIR / "abilities_pixel" / f"{aid}.png"
        rgb = element_rgb(elem)
        if not hd_p.is_file():
            write_rgba_png(hd_p, 64, 64, render_hd_64(aid, rgb, "ability"))
        if not px_p.is_file():
            write_rgba_png(px_p, 16, 16, render_pixel_16(aid, rgb, "ability"))

    # 4. Generate 16 Exotic Warframe Mod 32x32 card emblems
    exotic_mods: list[tuple[str, str, tuple[int, int, int]]] = [
        ("nanite_swarm", "rifle", (235, 58, 72)),
        ("sun_blast", "rifle", (255, 138, 42)),
        ("graviton_cosmology", "rifle", (184, 98, 255)),
        ("cursed_thrall_core", "rifle", (112, 232, 128)),
        ("paracausal_honed_edge", "rifle", (230, 242, 255)),
        ("stormbringer_cloud", "rifle", (82, 214, 255)),
        ("split_decision", "shotgun", (120, 204, 255)),
        ("repulsor_force", "shotgun", (176, 96, 255)),
        ("release_the_wolves", "shotgun", (255, 120, 44)),
        ("primevals_torment", "primary", (142, 224, 188)),
        ("memento_chamber", "pistol", (255, 206, 84)),
        ("soul_devourer", "pistol", (102, 226, 120)),
        ("fan_fire_governor", "pistol", (245, 184, 88)),
        ("banshees_wail_core", "melee", (255, 102, 54)),
        ("howling_flames_core", "melee", (255, 136, 46)),
        ("necrotic_grasp_core", "melee", (98, 224, 118)),
    ]
    mods_dir = GUI_DIR / "warframe/mods"
    for mid, fam, rgb in exotic_mods:
        write_rgba_png(mods_dir / f"{mid}.png", 32, 32, render_mod_32(mid, fam, rgb))

    print(
        f"Generated {len(status_matches)} status icon pairs, "
        f"{len(new_perks)} new perk icon pairs, "
        f"checked {len(ability_elems)} ability icon pairs, "
        f"and {len(exotic_mods)} Exotic Warframe mod emblems."
    )


if __name__ == "__main__":
    main()
