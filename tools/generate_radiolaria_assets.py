#!/usr/bin/env python3
"""Generate Radiolaria fluid/bucket PNGs, upgrade Vex NBT palettes, and update en_us.json."""

import gzip
import json
import math
import pathlib
import struct
import zlib

REPO = pathlib.Path(__file__).resolve().parent.parent
ASSETS = REPO / "src/main/resources/assets/destiny2mc"
STRUCTS = REPO / "src/main/resources/data/destiny2mc/structure/factions"


def write_png_rgba(path: pathlib.Path, width: int, height: int, pixels):
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for r, g, b, a in pixels[y]:
            raw.extend((r, g, b, a))

    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def generate_textures():
    frames = 8
    palette = [
        (255, 255, 255, 245),
        (244, 252, 255, 238),
        (228, 246, 252, 232),
        (198, 236, 248, 226),
        (172, 226, 244, 222),
    ]

    still_pixels = []
    for f in range(frames):
        phase = (f / frames) * 2.0 * math.pi
        for y in range(16):
            row = []
            for x in range(16):
                wave1 = math.sin((x / 16.0) * 2.0 * math.pi + phase)
                wave2 = math.cos((y / 16.0) * 2.0 * math.pi - phase + wave1 * 0.8)
                grid = 1.0 if ((x + f) % 8 == 0 and (y + f // 2) % 4 == 0) else 0.0
                val = 0.5 * wave1 + 0.5 * wave2 + 0.35 * grid
                c = palette[0] if val > 0.72 else palette[1] if val > 0.25 else palette[2] if val > -0.25 else palette[3] if val > -0.68 else palette[4]
                row.append(c)
            still_pixels.append(row)
    write_png_rgba(ASSETS / "textures/block/radiolaria_still.png", 16, 16 * frames, still_pixels)

    flow_pixels = []
    for f in range(frames):
        phase = (f / frames) * 2.0 * math.pi
        scroll = f * 4
        for y in range(32):
            row = []
            sy = (y - scroll) % 32
            for x in range(32):
                streak = math.sin((x / 16.0) * 2.0 * math.pi + math.sin((sy / 32.0) * 2.0 * math.pi) * 0.5)
                current = math.cos((sy / 16.0) * 2.0 * math.pi + phase * 0.5)
                spark = 1.0 if ((x + (sy // 4)) % 8 == 0 and sy % 4 == 0) else 0.0
                val = 0.55 * streak + 0.35 * current + 0.35 * spark
                c = palette[0] if val > 0.70 else palette[1] if val > 0.22 else palette[2] if val > -0.22 else palette[3] if val > -0.65 else palette[4]
                row.append(c)
            flow_pixels.append(row)
    write_png_rgba(ASSETS / "textures/block/radiolaria_flow.png", 32, 32 * frames, flow_pixels)

    cmap = {
        ".": (0, 0, 0, 0),
        "O": (42, 46, 54, 255),
        "D": (96, 102, 114, 255),
        "M": (152, 160, 174, 255),
        "L": (206, 214, 224, 255),
        "W": (255, 255, 255, 255),
        "R": (232, 248, 255, 255),
        "C": (176, 232, 248, 255),
    }
    grid = [
        "................",
        "................",
        "....OOOOOOOO....",
        "..OOCCCCCCCCOO..",
        ".OOCRRRWWWRRCOO.",
        ".OORWWWWWWWWRRO.",
        ".OOLLCCCCCCLLOO.",
        "..OLMOOOOOOMLO..",
        "..OLMDDDDDDMLO..",
        "...OLMMMMMMLO...",
        "...OLMDDDDMLO...",
        "...OLMMMMMMLO...",
        "....OLMDDDLO....",
        "....OOLLLLOO....",
        ".....OOOOOO.....",
        "................",
    ]
    write_png_rgba(ASSETS / "textures/item/radiolaria_bucket.png", 16, 16, [[cmap[ch] for ch in r] for r in grid])


def upgrade_nbt_files():
    old_entry = b"\x08\x00\x04Name" + struct.pack(">H", len(b"destiny2mc:fake_radiolaria")) + b"destiny2mc:fake_radiolaria\x00"
    new_entry = (
        b"\x08\x00\x04Name" + struct.pack(">H", len(b"destiny2mc:radiolaria")) + b"destiny2mc:radiolaria"
        + b"\x0a\x00\x0aProperties"
        + b"\x08\x00\x05level\x00\x010"
        + b"\x00\x00"
    )
    updated = 0
    for path in sorted(STRUCTS.rglob("*.nbt")):
        raw = gzip.decompress(path.read_bytes())
        if old_entry in raw:
            patched = raw.replace(old_entry, new_entry)
            with gzip.open(path, "wb", compresslevel=6) as f:
                f.write(patched)
            updated += 1
            print(f"Upgraded NBT: {path.relative_to(REPO)}")
    print(f"Total NBT files upgraded: {updated}")


def update_lang():
    lang_path = ASSETS / "lang/en_us.json"
    text = lang_path.read_text(encoding="utf-8")
    if '"block.destiny2mc.fake_radiolaria": "Radiolaria",' in text:
        text = text.replace(
            '  "block.destiny2mc.fake_radiolaria": "Radiolaria",',
            '  "block.destiny2mc.radiolaria": "Radiolaria",\n  "item.destiny2mc.radiolaria_bucket": "Radiolaria Bucket",',
            1,
        )
        json.loads(text)
        lang_path.write_text(text, encoding="utf-8")
        print("Updated en_us.json")


if __name__ == "__main__":
    generate_textures()
    upgrade_nbt_files()
    update_lang()
