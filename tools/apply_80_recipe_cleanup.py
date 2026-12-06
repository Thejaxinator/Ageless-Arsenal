#!/usr/bin/env python3
"""Phase 1 clean-up: remove direct-craft recipes past Uncommon, gate Tenno Foundry recipes past Uncommon
with Rare/Legendary Engrams & Calibration Data, and patch remaining Java drop/bypass points."""

from __future__ import annotations
import json
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
DATA = REPO / "src/main/resources/data/destiny2mc"

COMMON_WEAPONS = {
    "mk1_paris", "mk1_kunai", "skana", "mk1_bo",
    "khvostov_7g_02", "ded_acumen", "marshal_a0", "mk1_strun",
    "braton",
}
UNCOMMON_WEAPONS = {
    "burston", "grakata", "vesper_77", "heat_sword", "dual_heat_swords",
    "wire_rifle", "vex_slap_rifle", "cabal_slug_rifle",
}
RARE_TENNO = {
    "dera", "ax_52", "ignis", "brakk", "nukor", "perigale",
    "soma", "cantare", "aksondol", "amanata",
}

def main() -> None:
    removed = []

    # 1. Remove Exotic armor recipes + advancements + stale mag_lev_greaves + Rare/Legendary crafting-table weapon recipes
    direct_remove = [
        "recipe/helm_of_saint_14.json",
        "recipe/mask_of_bakris.json",
        "recipe/the_armamentarium.json",
        "advancement/recipes/armor/helm_of_saint_14.json",
        "advancement/recipes/armor/mask_of_bakris.json",
        "advancement/recipes/armor/the_armamentarium.json",
        "recipe/mag_lev_greaves.json",
        "recipe/blood_feud.json",
        "recipe/brigands_law.json",
        "recipe/tarnished_mettle.json",
        "recipe/no_reprieve.json",
        "recipe/wrongful_ingress.json",
        "recipe/parole.json",
        "recipe/total_lockdown.json",
        "recipe/eternal_retribution.json",
        "recipe/dreadfang.json",
        "recipe/etheric_arc_spear.json",
    ]
    for rel in direct_remove:
        p = DATA / rel
        if p.exists():
            p.unlink()
            removed.append(rel)

    # 2. Remove all recipe/gunsmith/*.json past Uncommon (keep ONLY wire_rifle, vex_slap_rifle, cabal_slug_rifle)
    gs_dir = DATA / "recipe/gunsmith"
    if gs_dir.is_dir():
        for p in sorted(gs_dir.glob("*.json")):
            wid = p.stem
            if wid not in COMMON_WEAPONS and wid not in UNCOMMON_WEAPONS:
                p.unlink()
                removed.append(f"recipe/gunsmith/{p.name}")

    # 3. Update recipe/tenno_foundry/*.json so Tenno frames past Uncommon require Foundry Engrams!
    tf_dir = DATA / "recipe/tenno_foundry"
    updated_tf = 0
    if tf_dir.is_dir():
        for p in sorted(tf_dir.glob("*.json")):
            wid = p.stem
            if wid in COMMON_WEAPONS or wid in UNCOMMON_WEAPONS:
                continue
            doc = json.loads(p.read_text(encoding="utf-8"))
            mats = doc.get("materials", [])
            # Preserve any base Tenno weapon upgrade prerequisite (e.g., destiny2mc:soma -> soma_prime)
            kept_prereq = [
                m for m in mats
                if m.get("item", "").startswith("destiny2mc:")
                and not m["item"].endswith(("_engram", "foundry_calibration_data", "fieldron_cell", "siva_particulate", "dormant_siva_cluster"))
            ]
            if wid in RARE_TENNO:
                new_mats = kept_prereq + [
                    {"item": "destiny2mc:rare_engram", "count": 1},
                    {"item": "destiny2mc:fieldron_cell", "count": 4},
                    {"item": "minecraft:iron_ingot", "count": 6},
                ]
            elif wid == "plague_kripath":
                new_mats = kept_prereq + [
                    {"item": "destiny2mc:legendary_engram", "count": 1},
                    {"item": "destiny2mc:foundry_calibration_data", "count": 1},
                    {"item": "destiny2mc:siva_particulate", "count": 6},
                ]
            else:
                # Legendary / Prime / Kuva / Coda / Wraith / Vandal / Prisma Tenno frames
                new_mats = kept_prereq + [
                    {"item": "destiny2mc:legendary_engram", "count": 1},
                    {"item": "destiny2mc:foundry_calibration_data", "count": 1},
                    {"item": "destiny2mc:fieldron_cell", "count": 6},
                ]
            doc["materials"] = new_mats[:4]
            p.write_text(json.dumps(doc, indent=2) + "\n", encoding="utf-8")
            updated_tf += 1

    # 4. Patch WeaponTierClassifier visibility (make COMMON_WEAPONS, UNCOMMON_WEAPONS, RARE_WEAPONS public)
    wtc_path = REPO / "src/main/java/com/jax/destiny2mc/progression/WeaponTierClassifier.java"
    wtc_txt = wtc_path.read_text(encoding="utf-8")
    for tok in ("COMMON_WEAPONS", "UNCOMMON_WEAPONS", "RARE_WEAPONS"):
        wtc_txt = wtc_txt.replace(f"private static final Set<String> {tok}", f"public static final Set<String> {tok}")
    wtc_path.write_text(wtc_txt, encoding="utf-8")

    # 5. Patch FrontierMob.java to remove duplicate raw EXOTIC_ENGRAM drop on boss death (handled by ExoticRitualAndLoadoutEngine)
    fm_path = REPO / "src/main/java/com/jax/destiny2mc/frontier/FrontierMob.java"
    fm_txt = fm_path.read_text(encoding="utf-8")
    old_boss_drop = 'if(unit.boss()){spawnAtLocation(new net.minecraft.world.item.ItemStack(FrontierContent.item("conquest_token"),unit.raid()?4:com.jax.destiny2mc.atlas.DungeonEncounters.isDungeon(this)?3:2));spawnAtLocation((net.minecraft.world.item.Item)ModRegistries.EXOTIC_ENGRAM.get());}'
    new_boss_drop = (
        'if(unit.boss()){spawnAtLocation(new net.minecraft.world.item.ItemStack(FrontierContent.item("conquest_token"),'
        'unit.raid()?4:com.jax.destiny2mc.atlas.DungeonEncounters.isDungeon(this)?3:2));'
        'spawnAtLocation(new net.minecraft.world.item.ItemStack(com.jax.destiny2mc.progression.ProgressionItems.item('
        'com.jax.destiny2mc.progression.ProgressionItems.FOUNDRY_CALIBRATION_DATA),unit.raid()?2:1));}'
    )
    if old_boss_drop in fm_txt:
        fm_txt = fm_txt.replace(old_boss_drop, new_boss_drop, 1)
        fm_path.write_text(fm_txt, encoding="utf-8")

    # 6. Patch ServerBallisticsEngine.decryptExoticEngram to route through ExoticRitualAndLoadoutEngine
    sbe_path = REPO / "src/main/java/com/jax/destiny2mc/weapon/ServerBallisticsEngine.java"
    sbe_txt = sbe_path.read_text(encoding="utf-8")
    old_decrypt = """   public static void decryptExoticEngram(Level var0, Player var1, ItemStack var2) {
      int var3 = (int)(Math.random() * 40.0);
      if (var3 >= 40) {
         var3 = 39;
      }

      ItemStack var4 = ModRegistries.createWeaponStackByIndex(var3);
      if (!var1.addItem(var4)) {
         var1.drop(var4, false);
      }

      if (!var1.isCreative()) {
         var2.shrink(1);
      }

      playSound(var0, var1.getX(), var1.getY(), var1.getZ(), "block.amethyst_block.chime", 1.2F, 1.25F);
   }"""
    new_decrypt = """   public static void decryptExoticEngram(Level var0, Player var1, ItemStack var2) {
      if (!var0.isClientSide() && var1 instanceof ServerPlayer sp) {
         com.jax.destiny2mc.progression.ExoticRitualAndLoadoutEngine.tryDecodeAtStation(sp, var2);
      }
   }"""
    if old_decrypt in sbe_txt:
        sbe_txt = sbe_txt.replace(old_decrypt, new_decrypt, 1)
        sbe_path.write_text(sbe_txt, encoding="utf-8")

    # 7. Normalize BinderContent.Loot mote drop curve (35% on standard faction mobs, 1-2x on Elites, 5x on Bosses)
    bc_path = REPO / "src/main/java/com/jax/destiny2mc/binder/BinderContent.java"
    bc_txt = bc_path.read_text(encoding="utf-8")
    old_mote = """            boolean boss = FactionEnemies.isBoss(victim);
            var item = new ItemStack(BuiltInRegistries.ITEM.get(MOTE), boss ? 6 : 1);
            e.getDrops().add(new ItemEntity(level, victim.getX(), victim.getY() + 0.25, victim.getZ(), item));"""
    new_mote = """            if (!e.isRecentlyHit()) return;
            boolean boss = FactionEnemies.isBoss(victim);
            boolean elite = !boss && victim.getMaxHealth() >= 45.0f;
            if (!boss && !elite && victim.getRandom().nextFloat() >= 0.38f) return;
            int count = boss ? 5 : (elite ? (1 + victim.getRandom().nextInt(2)) : 1);
            var item = new ItemStack(BuiltInRegistries.ITEM.get(MOTE), count);
            e.getDrops().add(new ItemEntity(level, victim.getX(), victim.getY() + 0.25, victim.getZ(), item));"""
    if old_mote in bc_txt:
        bc_txt = bc_txt.replace(old_mote, new_mote, 1)
        bc_path.write_text(bc_txt, encoding="utf-8")

    print(f"Removed {len(removed)} legacy direct-craft recipe/advancement files; updated {updated_tf} Tenno Foundry recipes.")

if __name__ == "__main__":
    main()
