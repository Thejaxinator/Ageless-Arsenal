#!/usr/bin/env python3
"""Comprehensive static, bytecode, asset, JSON, and guardrail audit for Ageless Arsenal 8.0."""

from __future__ import annotations

import json
from pathlib import Path
import re
import struct
import sys
import zipfile

REPO = Path(__file__).resolve().parent.parent
JAR_PATH = REPO / "build/libs/Ageless-Arsenal-8.0.jar"


def extract_utf8_constants(class_bytes: bytes) -> list[str]:
    """Parse JVM .class constant pool and return all CONSTANT_Utf8 strings."""
    if class_bytes[:4] != b"\xca\xfe\xba\xbe":
        return []
    cp_count = struct.unpack(">H", class_bytes[8:10])[0]
    pos = 10
    idx = 1
    out: list[str] = []
    while idx < cp_count and pos < len(class_bytes):
        tag = class_bytes[pos]
        pos += 1
        if tag == 1:  # Utf8
            length = struct.unpack(">H", class_bytes[pos : pos + 2])[0]
            pos += 2
            out.append(class_bytes[pos : pos + length].decode("utf-8", errors="replace"))
            pos += length
        elif tag in (7, 8, 16, 19, 20):
            pos += 2
        elif tag == 15:
            pos += 3
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            pos += 4
        elif tag in (5, 6):
            pos += 8
            idx += 1
        else:
            break
        idx += 1
    return out


def is_client_gated_class(entry_name: str, client_mixins: set[str]) -> bool:
    if entry_name in client_mixins:
        return True
    parts = entry_name.split("/")
    if "client" in parts:
        return True
    base = parts[-1].removesuffix(".class").split("$")[0]
    client_prefixes_or_suffixes = (
        "Client", "Screen", "Hud", "Overlay", "Renderer", "Model", "Layer", "Visual", "Key", "Pose"
    )
    if any(tok in base for tok in client_prefixes_or_suffixes):
        return True
    return False


def main() -> None:
    if not JAR_PATH.is_file():
        raise SystemExit(f"Missing built JAR: {JAR_PATH}")

    errors: list[str] = []

    # 1. Zero-Netherite Material Ceiling Audit across data/ and src/main/java/
    banned_netherite = (
        "ancient_debris",
        "netherite_scrap",
        "netherite_ingot",
        "netherite_upgrade_smithing_template",
    )
    data_files = list((REPO / "src/main/resources/data").rglob("*.json"))
    for df in data_files:
        txt = df.read_text(encoding="utf-8")
        for b in banned_netherite:
            if b in txt:
                errors.append(f"Zero-Netherite violation in {df.relative_to(REPO)}: {b}")

    java_files = list((REPO / "src/main/java").rglob("*.java"))
    for jf in java_files:
        txt = jf.read_text(encoding="utf-8")
        no_comments = re.sub(r"//.*?$|/\*.*?\*/", "", txt, flags=re.MULTILINE | re.DOTALL)
        for b in banned_netherite:
            if b.upper() in no_comments or b in no_comments:
                errors.append(f"Zero-Netherite violation in {jf.relative_to(REPO)}: {b}")
        for banned_api in (".setId(", "GatherDataEvent.Client", "RegisterClientPayloadHandlersEvent"):
            if banned_api in no_comments:
                errors.append(f"1.21.2+ banned API in {jf.relative_to(REPO)}: {banned_api}")
        if re.search(r"\b(TODO|FIXME)\b", txt):
            errors.append(f"Stub/TODO marker found in {jf.relative_to(REPO)}")

    # 2. Inspect JAR contents, JSON validity, Mixins, Assets, and Constant Pools
    wtc = (REPO / "src/main/java/com/jax/destiny2mc/progression/WeaponTierClassifier.java").read_text(encoding="utf-8")
    exotic_weapons = set(re.findall(r'Map\.entry\("([a-z0-9_]+)"', wtc))
    exotic_armors = {
        "helm_of_saint_14", "the_armamentarium", "mask_of_bakris",
        "necrotic_grip", "actium_war_rig", "synthoceps", "heart_of_inmost_light",
        "lucky_pants", "celestial_nighthawk", "nezarecs_sin", "lion_rampant", "gauss_redline_plating"
    }
    all_exotics = exotic_weapons | exotic_armors

    with zipfile.ZipFile(JAR_PATH, "r") as zf:
        names = set(zf.namelist())
        if "ageless_arsenal_8_0.png" not in names:
            errors.append("Missing ageless_arsenal_8_0.png in JAR root")
        if "ageless_arsenal_7_0.png" in names:
            errors.append("Stale ageless_arsenal_7_0.png still present in JAR root")
        if "META-INF/neoforge.mods.toml" not in names:
            errors.append("Missing META-INF/neoforge.mods.toml in JAR")
        else:
            toml = zf.read("META-INF/neoforge.mods.toml").decode("utf-8")
            if 'version="8.0"' not in toml or 'logoFile="ageless_arsenal_8_0.png"' not in toml:
                errors.append("neoforge.mods.toml missing version=8.0 or logoFile=ageless_arsenal_8_0.png")

        json_count = 0
        client_mixin_classes: set[str] = set()
        for name in sorted(names):
            if name.endswith(".json"):
                json_count += 1
                try:
                    doc = json.loads(zf.read(name).decode("utf-8"))
                except Exception as exc:
                    errors.append(f"Invalid JSON in JAR ({name}): {exc}")
                    continue
                if name.endswith(".mixins.json"):
                    pkg = doc.get("package", "").replace(".", "/")
                    for m in doc.get("mixins", []):
                        cls_entry = f"{pkg}/{m}.class"
                        if cls_entry not in names:
                            errors.append(f"Missing common mixin class {cls_entry} referenced by {name}")
                    for m in doc.get("client", []):
                        cls_entry = f"{pkg}/{m}.class"
                        client_mixin_classes.add(cls_entry)
                        for n in names:
                            if n.startswith(cls_entry.removesuffix(".class") + "$"):
                                client_mixin_classes.add(n)
                        if cls_entry not in names:
                            errors.append(f"Missing client mixin class {cls_entry} referenced by {name}")

        class_count = 0
        common_checked = 0
        for name in sorted(names):
            if not name.endswith(".class"):
                continue
            class_count += 1
            if is_client_gated_class(name, client_mixin_classes):
                continue
            common_checked += 1
            utf8s = extract_utf8_constants(zf.read(name))
            for s in utf8s:
                if "net/minecraft/client/" in s or "com/mojang/blaze3d/" in s:
                    errors.append(f"Dedicated-server client class leak in {name}: {s}")

        nbt_count = sum(1 for n in names if n.endswith(".nbt"))
        png_count = sum(1 for n in names if n.endswith(".png"))
        lang = json.loads(zf.read("assets/destiny2mc/lang/en_us.json").decode("utf-8"))

        # Check zero Exotic direct-craft recipe JSONs across all 60 Exotics
        exotic_recipe_leaks = []
        for ex_id in sorted(all_exotics):
            for rdir in ("data/destiny2mc/recipe/", "data/destiny2mc/recipe/gunsmith/", "data/destiny2mc/recipe/tenno_foundry/"):
                cand = f"{rdir}{ex_id}.json"
                if cand in names:
                    exotic_recipe_leaks.append(cand)
        if exotic_recipe_leaks:
            errors.append(f"Exotic direct-craft recipe leak(s): {exotic_recipe_leaks}")

    print("=== AGELESS ARSENAL 8.0 STATIC & BYTECODE AUDIT ===")
    print(f"Java source files audited      : {len(java_files)}")
    print(f"Data JSON files audited        : {len(data_files)}")
    print(f"Compiled .class files in JAR   : {class_count} ({common_checked} common/server constant-pools verified clean)")
    print(f"Total JSON resources in JAR    : {json_count}")
    print(f"Total PNG textures in JAR      : {png_count}")
    print(f"Total structure NBTs in JAR    : {nbt_count}")
    print(f"Total en_us.json entries       : {len(lang)}")
    print(f"Total Exotics verified         : {len(all_exotics)} ({len(exotic_weapons)} weapons + {len(exotic_armors)} armors)")

    if errors:
        print("\nAUDIT FAILED WITH ERRORS:")
        for e in errors:
            print("  -", e)
        sys.exit(1)

    print("STATUS: ALL STATIC, ASSET, MIXIN, ZERO-NETHERITE & DEDICATED-SERVER AUDITS PASSED (0 ERRORS).")


if __name__ == "__main__":
    main()
