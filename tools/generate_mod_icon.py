#!/usr/bin/env python3
"""Deterministic zero-dependency 128x128 pixel-art PNG logo generator for Ageless Arsenal 8.0."""

from __future__ import annotations

import math
from pathlib import Path
import struct
import zlib

WIDTH = 128
HEIGHT = 128

FONT_5X7 = {
    "8": [
        "01110",
        "10001",
        "10001",
        "01110",
        "10001",
        "10001",
        "01110",
    ],
    ".": [
        "000",
        "000",
        "000",
        "000",
        "000",
        "010",
        "010",
    ],
    "0": [
        "01110",
        "10001",
        "10011",
        "10101",
        "11001",
        "10001",
        "01110",
    ],
}


def _chunk(chunk_type: bytes, data: bytes) -> bytes:
    crc = zlib.crc32(chunk_type + data) & 0xFFFFFFFF
    return struct.pack("!I", len(data)) + chunk_type + data + struct.pack("!I", crc)


def _blend(dst: tuple[int, int, int, int], src: tuple[int, int, int, int]) -> tuple[int, int, int, int]:
    sr, sg, sb, sa = src
    if sa >= 255:
        return (sr, sg, sb, 255)
    if sa <= 0:
        return dst
    dr, dg, db, da = dst
    alpha = sa / 255.0
    inv = 1.0 - alpha
    return (
        int(sr * alpha + dr * inv),
        int(sg * alpha + dg * inv),
        int(sb * alpha + db * inv),
        min(255, int(sa + da * inv)),
    )


def _dist_seg(px: float, py: float, x0: float, y0: float, x1: float, y1: float) -> float:
    dx, dy = x1 - x0, y1 - y0
    denom = dx * dx + dy * dy
    t = 0.0 if denom < 1e-9 else max(0.0, min(1.0, ((px - x0) * dx + (py - y0) * dy) / denom))
    cx = x0 + t * dx
    cy = y0 + t * dy
    return math.hypot(px - cx, py - cy)


def generate_icon(out_path: Path) -> None:
    pixels = [[(13, 17, 26, 255) for _ in range(WIDTH)] for _ in range(HEIGHT)]
    cx, cy = 63.5, 55.5

    def put(x: int, y: int, rgba: tuple[int, int, int, int]) -> None:
        if 0 <= x < WIDTH and 0 <= y < HEIGHT:
            pixels[y][x] = _blend(pixels[y][x], rgba)

    # 1. Deep obsidian-slate background with subtle radial paracausal glow
    for y in range(HEIGHT):
        for x in range(WIDTH):
            d = math.hypot(x - cx, y - cy)
            vignette = max(0.0, 1.0 - d / 72.0)
            r = int(12 + 12 * vignette * vignette)
            g = int(16 + 18 * vignette * vignette)
            b = int(24 + 30 * vignette * vignette)
            pixels[y][x] = (r, g, b, 255)

    # 2. Crimson SIVA octagram lattice behind the wings & core
    siva_segments: list[tuple[float, float, float, float]] = [
        # Outer axis-aligned square
        (35.5, 27.5, 91.5, 27.5),
        (91.5, 27.5, 91.5, 83.5),
        (91.5, 83.5, 35.5, 83.5),
        (35.5, 83.5, 35.5, 27.5),
        # Rotated SIVA diamond
        (63.5, 19.5, 99.5, 55.5),
        (99.5, 55.5, 63.5, 91.5),
        (63.5, 91.5, 27.5, 55.5),
        (27.5, 55.5, 63.5, 19.5),
        # Inner corner lattice cross-struts
        (35.5, 27.5, 63.5, 41.5),
        (91.5, 27.5, 63.5, 41.5),
        (35.5, 83.5, 63.5, 69.5),
        (91.5, 83.5, 63.5, 69.5),
        (35.5, 27.5, 49.5, 55.5),
        (35.5, 83.5, 49.5, 55.5),
        (91.5, 27.5, 77.5, 55.5),
        (91.5, 83.5, 77.5, 55.5),
    ]
    for y in range(16, 97):
        for x in range(23, 105):
            min_d = min(_dist_seg(x, y, *seg) for seg in siva_segments)
            if min_d <= 3.1:
                if min_d > 1.85:
                    put(x, y, (18, 10, 16, 255))
                elif y < cy - 4 or x < cx - 4:
                    put(x, y, (236, 42, 64, 255))
                elif y > cy + 8:
                    put(x, y, (132, 16, 32, 255))
                else:
                    put(x, y, (196, 26, 46, 255))

    # 3. Swept multi-feathered Orokin Gold Wings (mirrored across cx)
    # Each feather: (p0_dx, p0_y, p1_dx, p1_y, p2_dx, p2_y, base_r, tip_r)
    wing_feathers = [
        (14.0, 52.0, 34.0, 44.0, 48.5, 16.0, 3.6, 1.4),
        (15.0, 56.0, 38.0, 50.0, 52.5, 26.5, 3.5, 1.4),
        (15.0, 60.0, 39.0, 57.0, 53.0, 38.5, 3.4, 1.4),
        (14.0, 63.5, 37.0, 64.0, 50.5, 50.0, 3.2, 1.3),
        (13.0, 66.5, 33.0, 70.0, 46.0, 60.5, 3.0, 1.3),
        (11.5, 69.5, 27.5, 75.0, 38.5, 69.5, 2.8, 1.2),
    ]
    OUTLINE_DARK = (18, 15, 20, 255)
    GOLD_HI = (255, 232, 146, 255)
    GOLD_MID = (230, 178, 72, 255)
    GOLD_LOW = (156, 106, 34, 255)

    # Pre-sample feather spines (left and right)
    sampled_feathers: list[list[tuple[float, float, float]]] = []
    for side in (-1.0, 1.0):
        for dx0, y0, dx1, y1, dx2, y2, r0, r1 in wing_feathers:
            pts = []
            steps = 28
            for i in range(steps + 1):
                t = i / steps
                omt = 1.0 - t
                bx = cx + side * (omt * omt * dx0 + 2 * omt * t * dx1 + t * t * dx2)
                by = omt * omt * y0 + 2 * omt * t * y1 + t * t * y2
                rad = r0 * omt + r1 * t
                pts.append((bx, by, rad))
            sampled_feathers.append(pts)

    # Outline pass then shaded fill pass for crisp layered feathers
    for pts in sampled_feathers:
        xs = [p[0] for p in pts]
        ys = [p[1] for p in pts]
        x_min, x_max = max(6, int(min(xs) - 6)), min(WIDTH - 7, int(max(xs) + 6))
        y_min, y_max = max(6, int(min(ys) - 6)), min(HEIGHT - 7, int(max(ys) + 6))
        for y in range(y_min, y_max + 1):
            for x in range(x_min, x_max + 1):
                best_ratio = 999.0
                best_dy = 0.0
                for bx, by, rad in pts:
                    d = math.hypot(x - bx, y - by)
                    ratio = d / rad
                    if ratio < best_ratio:
                        best_ratio = ratio
                        best_dy = y - by
                if best_ratio <= 1.42:
                    if best_ratio > 1.0:
                        put(x, y, OUTLINE_DARK)
                    elif best_dy < -0.55:
                        put(x, y, GOLD_HI)
                    elif best_dy > 0.85:
                        put(x, y, GOLD_LOW)
                    else:
                        put(x, y, GOLD_MID)

    # 4. Vertical Gilded Spear-Sword along center axis
    for y in range(9, 105):
        if y < 29:
            half_w = 1.2 + (y - 9) * 0.28
        elif y < 35:
            half_w = 7.4 - (y - 29) * 0.55
        elif y < 78:
            half_w = 4.0
        else:
            half_w = max(0.9, 4.0 - (y - 78) * 0.12)

        for x in range(int(cx - half_w - 2), int(cx + half_w + 3)):
            adx = abs(x - cx)
            if adx <= half_w + 1.25:
                if adx > half_w:
                    put(x, y, OUTLINE_DARK)
                elif abs(x - cx) < 0.85:
                    put(x, y, GOLD_HI)
                elif x < cx:
                    put(x, y, GOLD_MID if adx > 2.2 else GOLD_HI)
                else:
                    put(x, y, GOLD_LOW if adx > 2.0 else GOLD_MID)

    # 5. Central Glowing Cyan Paracausal 4-Point Star Core + Gilded Bezel
    for y in range(26, 86):
        for x in range(36, 92):
            adx = abs(x - cx)
            ady = abs(y - cy)
            star_outer = (adx / 21.5) ** 0.82 + (ady / 25.5) ** 0.82
            star_bezel = (adx / 19.5) ** 0.82 + (ady / 23.5) ** 0.82
            star_core = (adx / 15.8) ** 0.84 + (ady / 19.2) ** 0.84

            if star_outer <= 1.0:
                if star_bezel > 1.0:
                    put(x, y, OUTLINE_DARK)
                elif star_core > 1.0:
                    put(x, y, GOLD_HI if (x + y < cx + cy) else GOLD_LOW)
                else:
                    if star_core > 0.80:
                        put(x, y, (16, 134, 184, 255))
                    elif star_core > 0.54:
                        put(x, y, (38, 214, 250, 255))
                    elif star_core > 0.28:
                        put(x, y, (142, 246, 255, 255))
                    else:
                        put(x, y, (255, 255, 255, 255))

    # 6. Beveled Orokin Gold Outer Border Frame
    for y in range(HEIGHT):
        for x in range(WIDTH):
            edge_d = min(x, WIDTH - 1 - x, y, HEIGHT - 1 - y)
            if edge_d == 0:
                pixels[y][x] = (28, 22, 16, 255)
            elif edge_d in (1, 2):
                lit = x < WIDTH - 1 - y
                pixels[y][x] = GOLD_HI if (edge_d == 1 and lit) else (GOLD_MID if lit else GOLD_LOW)
            elif edge_d == 3:
                pixels[y][x] = OUTLINE_DARK
            elif edge_d == 4 and (x in (4, WIDTH - 5) or y in (4, HEIGHT - 5)):
                pixels[y][x] = (68, 54, 34, 255)

    # 7. Trapezoidal Bottom Plaque with Crimson '8.0' Badge
    for y in range(106, 125):
        t = (y - 106) / 18.0
        half_span = 18.0 + t * 11.0
        for x in range(int(cx - half_span - 2), int(cx + half_span + 3)):
            adx = abs(x - cx)
            if adx <= half_span:
                border = y in (106, 107, 124) or adx >= half_span - 1.8
                if y == 106 or adx >= half_span - 0.8:
                    put(x, y, OUTLINE_DARK if y == 106 else GOLD_MID)
                elif border:
                    put(x, y, GOLD_HI if y <= 108 else GOLD_MID)
                else:
                    put(x, y, (14, 14, 22, 255))

    # Render crisp 2x crimson '8.0' digits inside plaque
    scale = 2
    glyphs = ["8", ".", "0"]
    spacing = 2
    total_cols = sum(len(FONT_5X7[g][0]) for g in glyphs) + spacing * (len(glyphs) - 1)
    start_x = int(round(cx - (total_cols * scale) / 2.0))
    start_y = 109
    cursor_x = start_x
    for glyph in glyphs:
        bitmap = FONT_5X7[glyph]
        gw = len(bitmap[0])
        for row_idx, row in enumerate(bitmap):
            for col_idx, bit in enumerate(row):
                if bit == "1":
                    for sy in range(scale):
                        for sx in range(scale):
                            px_i = cursor_x + col_idx * scale + sx
                            py_i = start_y + row_idx * scale + sy
                            put(px_i + 1, py_i + 1, (0, 0, 0, 200))
                            put(px_i, py_i, (244, 46, 72, 255) if row_idx < 3 else (196, 24, 48, 255))
        cursor_x += (gw + spacing) * scale

    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r, g, b, a))

    ihdr = struct.pack("!IIBBBBB", WIDTH, HEIGHT, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=9)
    png_bytes = b"\x89PNG\r\n\x1a\n" + _chunk(b"IHDR", ihdr) + _chunk(b"IDAT", idat) + _chunk(b"IEND", b"")

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_bytes(png_bytes)
    print(f"[generate_mod_icon] Wrote {out_path} ({len(png_bytes)} bytes)")


if __name__ == "__main__":
    repo_root = Path(__file__).resolve().parent.parent
    generate_icon(repo_root / "src/main/resources/ageless_arsenal_8_0.png")
