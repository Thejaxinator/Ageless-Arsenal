#!/usr/bin/env python3
"""Generate Minecraft-styled pixel-art VFX sprite sheets, ribbon strips, and shockwave rings for Ageless Arsenals.

All textures use crisp integer pixel grids, quantized luminance-ramp shading (white core -> bright highlight ->
midtone body -> dark silhouette rim) with top-left light bias on volumetric puffs/shards so two-pass tinting
(translucent shaded body + additive hot core) preserves authentic Minecraft pixel-art contrast across all 12+
EffectProfile palettes. Zero external image libraries are required for runtime/CI execution.
"""

from __future__ import annotations

import math
import pathlib
import struct
import zlib

REPO = pathlib.Path(__file__).resolve().parent.parent
OUT_DIR = REPO / "src/main/resources/assets/destiny2mc/textures/fx"

# Luminance ramp levels (R=G=B=L, A) quantized to crisp Minecraft pixel-art steps:
# 255 = pure hot core, 224 = inner highlight, 186 = lit body, 142 = mid shadow, 96 = dark rim
RAMP = (96, 142, 186, 224, 255)


def write_png_rgba(path: pathlib.Path, width: int, height: int, pixels: list[list[tuple[int, int, int, int]]]) -> None:
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        row = pixels[y]
        for r, g, b, a in row:
            raw.extend((r & 255, g & 255, b & 255, a & 255))

    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def hash2d(x: int, y: int, seed: int) -> float:
    h = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    h = h ^ (h >> 16)
    return (h & 0xFFFF) / 65535.0


def quantize_lum(val: float, top_left_bias: float = 0.0) -> int:
    v = max(0.0, min(1.0, val + top_left_bias))
    idx = min(len(RAMP) - 1, int(v * len(RAMP)))
    return RAMP[idx]


def blank_canvas(w: int, h: int) -> list[list[tuple[int, int, int, int]]]:
    return [[(0, 0, 0, 0) for _ in range(w)] for _ in range(h)]


def generate_flipbook_explosion() -> None:
    """16x128 (8 frames of 16x16): Flash star -> billowing pixel fireball -> ring break -> ember wisps."""
    w, frames = 16, 8
    canvas = blank_canvas(w, w * frames)
    lobes = [
        (0.0, 0.0, 1.0),
        (-2.2, -2.0, 0.78),
        (2.3, -1.6, 0.74),
        (-1.8, 2.3, 0.76),
        (2.1, 2.0, 0.72),
        (0.2, -2.9, 0.65),
    ]
    for f in range(frames):
        t = f / (frames - 1)
        y0 = f * w
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                dist = math.hypot(dx, dy)
                tl_bias = (-dx - dy) / 28.0  # Top-left Minecraft pixel lighting

                if f == 0:
                    # Crisp pixel impact cross-star + hot center
                    cross = max(
                        max(0.0, 1.0 - abs(dx) / 1.6) * max(0.0, 1.0 - abs(dy) / 7.2),
                        max(0.0, 1.0 - abs(dy) / 1.6) * max(0.0, 1.0 - abs(dx) / 7.2),
                        max(0.0, 1.0 - abs(dx - dy) / 1.5) * max(0.0, 1.0 - dist / 5.5),
                        max(0.0, 1.0 - abs(dx + dy) / 1.5) * max(0.0, 1.0 - dist / 5.5),
                    )
                    core = max(0.0, 1.0 - dist / 4.2)
                    d = max(cross, core)
                    if d > 0.18:
                        lum = 255 if d > 0.55 else (224 if d > 0.34 else 186)
                        canvas[y0 + py][px] = (lum, lum, lum, 255)
                    continue

                # Multi-lobe billowing pixel cloud with hollowing center in late frames
                spread = 0.45 + 0.95 * math.sin(min(1.0, t * 1.15) * math.pi * 0.5)
                base_r = 5.6 * spread
                density = 0.0
                for i, (lx, ly, lr) in enumerate(lobes):
                    ang = i * 1.1 + f * 0.22
                    ox = lx * spread + math.cos(ang) * (0.6 * t)
                    oy = ly * spread + math.sin(ang) * (0.6 * t) - t * 0.8
                    ld = math.hypot(dx - ox, dy - oy)
                    rad = max(1.4, base_r * lr * (1.0 - 0.22 * t))
                    density = max(density, 1.0 - ld / rad)

                # Pixel-art dither/erosion from frame 4 onward
                grain = (hash2d(px, py, 101 + f * 17) - 0.5) * 0.26
                hollow = max(0.0, (t - 0.42) * 1.45) * max(0.0, 1.0 - dist / 4.6)
                val = density + grain - hollow
                thresh = 0.16 + 0.34 * max(0.0, t - 0.35)
                if val > thresh:
                    norm = (val - thresh) / max(0.2, 1.0 - thresh)
                    # Hot core early, cooler smoky rim later
                    heat = norm * (1.0 - 0.48 * t)
                    lum = quantize_lum(heat, tl_bias * 0.45)
                    alpha = 255 if f < 6 or norm > 0.35 else 210
                    canvas[y0 + py][px] = (lum, lum, lum, alpha)

    write_png_rgba(OUT_DIR / "flipbook_explosion.png", w, w * frames, canvas)


def generate_flipbook_muzzle() -> None:
    """16x64 (4 frames of 16x16): Sharp 4-point muzzle star -> petal corona -> split sparks -> trailing embers."""
    w, frames = 16, 4
    canvas = blank_canvas(w, w * frames)
    for f in range(frames):
        y0 = f * w
        reach = (7.5, 7.0, 6.2, 5.6)[f]
        waist = (1.45, 2.0, 1.35, 1.15)[f]
        diag_reach = (4.8, 6.0, 5.6, 4.8)[f]
        hole = (0.0, 0.0, 1.6, 2.8)[f]
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                dist = math.hypot(dx, dy)
                if dist < hole:
                    continue
                cardinal = max(
                    max(0.0, 1.0 - abs(dx) / waist) * max(0.0, 1.0 - abs(dy) / reach),
                    max(0.0, 1.0 - abs(dy) / waist) * max(0.0, 1.0 - abs(dx) / reach),
                )
                diag = max(
                    max(0.0, 1.0 - abs(dx - dy) / 1.55) * max(0.0, 1.0 - dist / diag_reach),
                    max(0.0, 1.0 - abs(dx + dy) / 1.55) * max(0.0, 1.0 - dist / diag_reach),
                )
                ring = max(0.0, 1.0 - abs(dist - (3.4 + f * 0.85)) / 1.2) if f in (1, 2) else 0.0
                core = max(0.0, 1.0 - dist / (3.5 - f * 0.6)) if f < 3 else 0.0
                v = max(cardinal, diag * 0.94, ring * 0.8, core)
                if v > 0.20:
                    lum = 255 if v > 0.58 else (224 if v > 0.36 else 164)
                    canvas[y0 + py][px] = (lum, lum, lum, 255)
    write_png_rgba(OUT_DIR / "flipbook_muzzle.png", w, w * frames, canvas)


def generate_flipbook_spark() -> None:
    """16x96 (6 frames of 16x16): Crisp pixel spark/glint + electric crinkle motes."""
    w, frames = 16, 6
    canvas = blank_canvas(w, w * frames)
    for f in range(frames):
        y0 = f * w
        arm = (6.5, 5.5, 4.8, 4.0, 3.2, 2.2)[f]
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                dist = math.hypot(dx, dy)
                # Elongated horizontal axis so velocity-aligned sparks streak cleanly along +U
                streak = max(0.0, 1.0 - abs(dy) / (1.55 - 0.12 * f)) * max(0.0, 1.0 - abs(dx) / arm)
                glint = max(0.0, 1.0 - abs(dx) / 1.2) * max(0.0, 1.0 - abs(dy) / (arm * 0.68))
                core = max(0.0, 1.0 - dist / (2.5 - 0.22 * f))
                v = max(streak, glint * 0.85, core)
                if v > 0.24:
                    lum = 255 if v > 0.65 else (224 if v > 0.42 else 160)
                    canvas[y0 + py][px] = (lum, lum, lum, 255)
    write_png_rgba(OUT_DIR / "flipbook_spark.png", w, w * frames, canvas)


def generate_flipbook_smoke() -> None:
    """16x128 (8 frames of 16x16): Clustered Minecraft-styled pixel smoke & miasma puffs."""
    w, frames = 16, 8
    canvas = blank_canvas(w, w * frames)
    puffs = [(-1.8, -1.5, 4.3), (1.9, -1.2, 4.0), (-1.4, 1.8, 4.1), (1.7, 1.6, 3.9), (0.0, 0.0, 4.8)]
    for f in range(frames):
        t = f / (frames - 1)
        y0 = f * w
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                tl_bias = (-dx - dy) / 24.0
                d = 0.0
                for i, (ox, oy, rad) in enumerate(puffs):
                    drift = 0.72 + 0.52 * math.sin(t * math.pi * 0.85)
                    ang = f * 0.3 + i * 1.25
                    cx = ox * drift + math.cos(ang) * 0.55
                    cy = oy * drift + math.sin(ang) * 0.55
                    r = rad * (0.82 + 0.32 * t)
                    d = max(d, 1.0 - math.hypot(dx - cx, dy - cy) / r)
                dither = (hash2d(px, py, 303 + f * 29) - 0.5) * 0.22
                erosion = 0.18 + 0.36 * max(0.0, t - 0.35)
                val = d + dither
                if val > erosion:
                    norm = (val - erosion) / max(0.25, 1.0 - erosion)
                    lum = quantize_lum(0.22 + 0.58 * norm, tl_bias * 0.5)
                    alpha = int(min(235, max(90, (1.0 - 0.55 * max(0.0, t - 0.45)) * 225)))
                    canvas[y0 + py][px] = (lum, lum, lum, alpha)
    write_png_rgba(OUT_DIR / "flipbook_smoke.png", w, w * frames, canvas)


def generate_flipbook_rift() -> None:
    """16x96 (6 frames of 16x16): Swirling pixel-art 2-arm Void/Taken/Fallen warp vortex."""
    w, frames = 16, 6
    canvas = blank_canvas(w, w * frames)
    for f in range(frames):
        y0 = f * w
        phase = f * (math.pi / 3.0)
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                r = math.hypot(dx, dy)
                if r > 7.4:
                    continue
                ang = math.atan2(dy, dx)
                arm = 0.5 + 0.5 * math.cos(2.0 * ang - r * 0.88 + phase)
                slash = max(0.0, 1.0 - abs(r - (4.2 + 0.9 * math.sin(2.0 * ang + phase))) / 1.45)
                if r < 2.1:
                    lum = 96 if r < 1.4 else 255
                    canvas[y0 + py][px] = (lum, lum, lum, 255)
                else:
                    falloff = max(0.0, 1.0 - (r - 1.8) / 5.7)
                    v = max(arm * falloff * 1.15, slash * 0.78)
                    if v > 0.38:
                        lum = 255 if v > 0.74 else (218 if v > 0.54 else 136)
                        canvas[y0 + py][px] = (lum, lum, lum, 255)
    write_png_rgba(OUT_DIR / "flipbook_rift.png", w, w * frames, canvas)


def generate_flipbook_shard() -> None:
    """16x64 (4 frames of 16x16): Pixel-art crystal shard / SIVA diamond / Resonance splinter."""
    w, frames = 16, 4
    canvas = blank_canvas(w, w * frames)
    angles = (0.0, math.pi * 0.18, math.pi * 0.36, -math.pi * 0.18)
    for f in range(frames):
        y0 = f * w
        ca, sa = math.cos(angles[f]), math.sin(angles[f])
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                rx = dx * ca - dy * sa
                ry = dx * sa + dy * ca
                # Faceted rhombic crystal silhouette
                d = abs(rx) / 3.4 + abs(ry) / 6.4
                if d <= 1.0:
                    if d > 0.80:
                        lum = 96  # Crisp dark pixel outline
                    elif rx < 0 and ry < 0:
                        lum = 255  # Top-left specular facet
                    elif rx < 0 or ry < 0:
                        lum = 224  # Mid-bright facet
                    else:
                        lum = 152  # Shaded bottom-right facet
                    canvas[y0 + py][px] = (lum, lum, lum, 255)
    write_png_rgba(OUT_DIR / "flipbook_shard.png", w, w * frames, canvas)


def generate_ribbon_beam() -> None:
    """32x64 (4 horizontal V-strips of 32x16, seamlessly tileable along X/U):
    Strip 0 (y=0..15):  Kinetic supersonic dashed pixel tracer + crisp shock edge
    Strip 1 (y=16..31): Plasma / Solar / Void stepped core + pixel energy corona
    Strip 2 (y=32..47): Arc / Ether jagged pixel lightning filament
    Strip 3 (y=48..63): Strand / Nanite / Dark Ether braided pixel weave
    """
    w, strip_h = 32, 16
    canvas = blank_canvas(w, strip_h * 4)

    # Strip 0: Kinetic dashed tracer
    for py in range(strip_h):
        dist_y = abs(py - 7.5)
        for px in range(w):
            dash = (px % 16) < 11
            vapor = (px + py * 3) % 8 < 5
            if dist_y < 1.3 and dash:
                canvas[py][px] = (255, 255, 255, 255)
            elif dist_y < 2.6 and (dash or vapor):
                canvas[py][px] = (192, 192, 192, 235)
            elif dist_y < 3.8 and ((px + py) % 2 == 0):
                canvas[py][px] = (112, 112, 112, 180)

    # Strip 1: Plasma / Solar / Void / Beam core
    for py in range(strip_h):
        dist_y = abs(py - 7.5)
        for px in range(w):
            wave = 0.55 * math.sin((px / w) * 2.0 * math.pi * 2.0)
            d = abs((py - 7.5) - wave)
            sparkle = hash2d(px % w, py, 701) > 0.72
            if d < 1.8:
                canvas[16 + py][px] = (255, 255, 255, 255)
            elif d < 3.4:
                canvas[16 + py][px] = (224, 224, 224, 245)
            elif d < 5.2 and ((px + py) % 2 == 0 or sparkle):
                canvas[16 + py][px] = (164, 164, 164, 210)
            elif dist_y < 6.6 and sparkle:
                canvas[16 + py][px] = (118, 118, 118, 165)

    # Strip 2: Jagged Arc lightning (periodic mod 32!)
    zig = [
        7, 6, 5, 4, 5, 7, 9, 11,
        10, 8, 6, 4, 3, 5, 7, 8,
        9, 11, 12, 10, 8, 6, 5, 7,
        9, 10, 8, 6, 5, 6, 7, 7,
    ]
    sub_zig = [15 - z for z in zig]
    for px in range(w):
        cy = zig[px]
        sy = sub_zig[(px + 9) % w]
        for py in range(strip_h):
            d1 = abs(py - cy)
            d2 = abs(py - sy)
            if d1 <= 1:
                canvas[32 + py][px] = (255, 255, 255, 255)
            elif d1 <= 2:
                canvas[32 + py][px] = (196, 196, 196, 230)
            elif d2 == 0 and (px % 6 != 0):
                canvas[32 + py][px] = (224, 224, 224, 220)
            elif d2 == 1 and (px % 2 == 0):
                canvas[32 + py][px] = (132, 132, 132, 175)

    # Strip 3: Braided Strand / Nanite / Dark Ether double-helix weave
    for px in range(w):
        theta = (px / w) * 2.0 * math.pi * 2.0
        y_a = 7.5 + 3.6 * math.sin(theta)
        y_b = 7.5 - 3.6 * math.sin(theta)
        for py in range(strip_h):
            da = abs(py - y_a)
            db = abs(py - y_b)
            dc = abs(py - 7.5)
            if da < 1.15 or db < 1.15:
                canvas[48 + py][px] = (255, 255, 255, 255)
            elif da < 2.2 or db < 2.2:
                canvas[48 + py][px] = (190, 190, 190, 230)
            elif dc < 1.2 and (px % 2 == 0):
                canvas[48 + py][px] = (142, 142, 142, 195)

    write_png_rgba(OUT_DIR / "ribbon_beam.png", w, strip_h * 4, canvas)


def generate_rings() -> None:
    """32x32 shockwave & tactical telegraph rings."""
    size = 32
    shock = blank_canvas(size, size)
    tele = blank_canvas(size, size)
    for py in range(size):
        for px in range(size):
            dx = px - 15.5
            dy = py - 15.5
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)

            # Shockwave: sharp bright leading edge at r ~ 13.0, stepped wake inward to r ~ 8.5
            tooth = 0.65 * math.cos(12.0 * ang)
            dr = r - (12.6 + tooth * 0.45)
            if -4.2 <= dr <= 1.6:
                if abs(dr - 0.2) < 0.95:
                    shock[py][px] = (255, 255, 255, 255)
                elif dr > 0.95:
                    shock[py][px] = (108, 108, 108, 230)
                elif dr > -2.1:
                    shock[py][px] = (212, 212, 212, 230)
                elif (px + py) % 2 == 0:
                    shock[py][px] = (148, 148, 148, 175)

            # Telegraph: crisp segmented rune/chevron perimeter ring + inner faint tick marks
            seg = abs(((ang / math.pi) * 8.0) % 1.0 - 0.5)
            if 12.2 <= r <= 14.8 and seg < 0.38:
                lum = 255 if 13.0 <= r <= 14.0 else 148
                tele[py][px] = (lum, lum, lum, 255)
            elif 9.6 <= r <= 10.7 and seg > 0.34:
                tele[py][px] = (196, 196, 196, 210)

    write_png_rgba(OUT_DIR / "ring_shockwave.png", size, size, shock)
    write_png_rgba(OUT_DIR / "ring_telegraph.png", size, size, tele)


def generate_projectile_orb() -> None:
    """16x64 (4 frames of 16x16): Pulsing pixel-art plasma bolt / sticky fusion mine core."""
    w, frames = 16, 4
    canvas = blank_canvas(w, w * frames)
    for f in range(frames):
        y0 = f * w
        pulse = (0.0, 0.55, 0.9, 0.45)[f]
        rot = f * (math.pi * 0.25)
        for py in range(w):
            for px in range(w):
                dx = px - 7.5
                dy = py - 7.5
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx) + rot
                spikes = 0.85 * abs(math.cos(2.0 * ang))
                limit = 4.6 + 0.65 * pulse + spikes
                if r <= limit:
                    if r < 2.3 + 0.3 * pulse:
                        lum = 255
                    elif r < 3.8 + 0.4 * pulse:
                        lum = 224
                    elif r > limit - 0.95:
                        lum = 96
                    else:
                        lum = 176
                    canvas[y0 + py][px] = (lum, lum, lum, 255)
    write_png_rgba(OUT_DIR / "projectile_orb.png", w, w * frames, canvas)


def main() -> None:
    generate_flipbook_explosion()
    generate_flipbook_muzzle()
    generate_flipbook_spark()
    generate_flipbook_smoke()
    generate_flipbook_rift()
    generate_flipbook_shard()
    generate_ribbon_beam()
    generate_rings()
    generate_projectile_orb()
    generated = sorted(p.name for p in OUT_DIR.glob("*.png"))
    print(f"Generated {len(generated)} pixel-art VFX textures in {OUT_DIR}: {', '.join(generated)}")


if __name__ == "__main__":
    main()
