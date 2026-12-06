#!/usr/bin/env python3
"""Deterministic zero-dependency PNG icon generator for Ageless Arsenal 8.0."""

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
    "7": [
        "11111",
        "00001",
        "00010",
        "00100",
        "01000",
        "01000",
        "01000",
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


def generate_icon(out_path: Path) -> None:
    pixels = [[(11, 15, 24, 255) for _ in range(WIDTH)] for _ in range(HEIGHT)]
    cx, cy = (WIDTH - 1) / 2.0, (HEIGHT - 1) / 2.0

    for y in range(HEIGHT):
        for x in range(WIDTH):
            dx = x - cx
            dy = y - (cy - 6.0)
            dist = math.hypot(dx, y - cy)
            manhattan = abs(dx) + abs(dy)

            # Deep obsidian-slate radial gradient with paracausal crimson-cyan SIVA/Prismatic nebula glow
            t = min(1.0, dist / 78.0)
            glow = max(0.0, 1.0 - math.hypot(dx, dy) / 48.0)
            r = int(20 * (1.0 - t) + 8 * t + 44 * glow * glow)
            g = int(28 * (1.0 - t) + 10 * t + 64 * glow * glow)
            b = int(52 * (1.0 - t) + 18 * t + 112 * glow * glow)
            px = (min(255, r), min(255, g), min(255, b), 255)

            # Subtle diagonal blueprint & SIVA lattice grid lines
            if ((x + y) % 16 == 0 or (x - y) % 16 == 0) and 8 < x < WIDTH - 8 and 8 < y < HEIGHT - 8:
                px = _blend(px, (88, 148, 204, 30))

            # Beveled Orokin gold & gunmetal outer frame + corner brackets
            if x < 3 or x >= WIDTH - 3 or y < 3 or y >= HEIGHT - 3:
                px = (228, 186, 96, 255)
            elif x < 6 or x >= WIDTH - 6 or y < 6 or y >= HEIGHT - 6:
                px = (34, 46, 68, 255)
            elif (x in (8, WIDTH - 9) and (8 <= y <= 22 or HEIGHT - 23 <= y <= HEIGHT - 9)) or (
                y in (8, HEIGHT - 9) and (8 <= x <= 22 or HEIGHT - 23 <= x <= WIDTH - 9)
            ):
                px = (104, 224, 255, 225)

            # Outer Braytech/Prismatic diamond ring
            if 43.0 <= manhattan <= 46.5:
                px = _blend(px, (76, 218, 252, 238))
            # SIVA crimson-accent inner ring
            elif 34.5 <= manhattan <= 36.2 and y < 86:
                px = _blend(px, (232, 68, 84, 210))
            # Inner Orokin gold diamond halo
            elif 26.5 <= manhattan <= 29.5 and y < 84:
                px = _blend(px, (244, 202, 108, 248))

            # Crossed Vanguard / Tenno glaive-spear & swept wings
            wing_y = 44.0 + abs(dx) * 0.42
            wing_2 = 54.0 + abs(dx) * 0.34
            if 7.0 <= abs(dx) <= 34.0 and abs(y - wing_y) <= 2.3:
                px = _blend(px, (112, 236, 255, 245))
            if 9.0 <= abs(dx) <= 26.0 and abs(y - wing_2) <= 1.8:
                px = _blend(px, (206, 136, 255, 224))

            # Central spear / sword blade & bright core
            blade_half_w = max(0.8, 3.6 - max(0.0, (28.0 - y) * 0.28)) if 15 <= y <= 82 else 0.0
            if blade_half_w > 0.0 and abs(dx) <= blade_half_w:
                if abs(dx) <= 1.2:
                    px = _blend(px, (255, 252, 238, 255))
                else:
                    px = _blend(px, (240, 196, 106, 255))

            # Central hot diamond core
            if abs(dx) + abs(y - 46.0) <= 6.5:
                px = _blend(px, (255, 255, 255, 250))

            pixels[y][x] = px

    # Crisp "8.0" release badge plate at the bottom
    scale = 3
    glyphs = ["8", ".", "0"]
    spacing = 2
    total_cols = sum(len(FONT_5X7[g][0]) for g in glyphs) + spacing * (len(glyphs) - 1)
    start_x = (WIDTH - total_cols * scale) // 2
    start_y = 92
    plate_x0, plate_x1 = start_x - 8, start_x + total_cols * scale + 7
    plate_y0, plate_y1 = start_y - 4, start_y + 7 * scale + 3

    for py in range(plate_y0, plate_y1 + 1):
        for px_i in range(plate_x0, plate_x1 + 1):
            if 0 <= px_i < WIDTH and 0 <= py < HEIGHT:
                border = py in (plate_y0, plate_y1) or px_i in (plate_x0, plate_x1)
                pixels[py][px_i] = (224, 182, 92, 255) if border else _blend(pixels[py][px_i], (9, 13, 22, 236))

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
                            if py_i + 1 < HEIGHT and px_i + 1 < WIDTH:
                                pixels[py_i + 1][px_i + 1] = _blend(pixels[py_i + 1][px_i + 1], (0, 0, 0, 185))
                            pixels[py_i][px_i] = (255, 228, 136, 255) if row_idx < 3 else (242, 194, 94, 255)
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
