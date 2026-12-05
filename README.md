# Ageless Arsenal 8.0 · Unified Mastery & Prismatic Synthesis

Install on both client and dedicated server with **Minecraft 1.21.1**, **NeoForge 21.1.266**, **Curios 9.5+**, and **Java 21**. Existing 7.0 worlds retain full `destiny2mc` registry compatibility.

## What's New in 8.0

- **148 Total Weapons**: 98 Destiny firearms, 4 Destiny melee blades/spears, 35 Warframe ranged/thrown weapons, and 11 Warframe melee arms — including 8 Day 1–5 Starters (4 zero-aggro Silent MK1 Tenno arms + 4 Post-Iron Vanguard/Tenno starters), 19 Faction Arsenal additions across all 8 factions, 6 SIVA Splice weapons (`~Nanite Replication`), and 48 Exotic Weapons (38 Rank 0/20/30 retrofits + 10 net-new Flagship Exotics).
- **60 Wearable Armor Pieces & "3+1" Set Evaluator**: 12 four-piece armor sets (7 Generic Sets #1–#7 + 5 Raid Sets #8–#12 including `Spliced Cosmoclast` and `Resonant Witness`) and 12 Exotic Armors. Equipping 2 pieces grants the 2pc bonus; 3 pieces + 1 Exotic Armor (or 4 pieces) activates the full pinnacle 4-piece set bonus while enforcing a strict 1 Exotic Weapon + 1 Exotic Armor equip cap.
- **Unified Rank 0–30 Weapon XP, Rank 0–20 Armor XP & Polarization**: Earn combat XP on equipped weapons and armor without deterministic "Red Border" workbench crafting. Unlock perk/sight/magazine sockets at Ranks 3, 5, 10, 15, 20, and 25, or expand Warframe Mod Capacity (`max(Rank, GunsmithRankFloor)` doubled with an Orokin Catalyst). At Rank 30 (or Rank 20 for Armor), spend a `Polarization Core` at the Gunsmith (`[P]`) to pin a Destiny perk node / add a Warframe `Forma` polarity (`Vazarin`, `Madurai`, `Naramon`) and reset Rank to 0 with cumulative `+25% XP` gain; the 3rd Destiny Polarization unlocks a `+10` Gilded Masterwork stat.
- **4-Currency Wallet & Zero-Netherite Ceiling**: Track **Glimmer**, **Endo**, **Weapon Parts**, and **Strange Coins** live on the HUD. Every recipe, node unlock, ammo craft, catalyst, and workstation caps strictly at Diamonds, Gold, Copper, Amethyst, Echo Shards, Blaze Rods, and Faction Salvage — Netherite never appears anywhere in progression.
- **Survival Fouling, Acoustic Aggro & Cryptarch Rituals**: Sustained firing accumulates bore fouling (`DurabilityState` 1.0 -> 0.0); clean weapons in the field with a `Maintenance Kit` or clear jams by double-tapping `[R]`. Unsuppressed gunfire broadcasts faction acoustic aggro (0 blocks on Silent MK1/Bows/Thrown; `-65%` with Suppressors). Decode `Volatile Exotic Engrams` at a `Cryptarch Decoder` during a live 60-second multi-wave holdout with **100% Knockout** protection across all 60 Exotics.
- **Void-Bound 2-Way Siphon & 4-Slot Prismatic x Helminth Binder**: Dealing weapon damage feeds Energy Binder cooldowns, casting Binder abilities spawns Elemental Traces & empowers weapons, and combining 4 cross-franchise status primers (**Scorch/Heat**, **Jolt/Electricity**, **Slow/Freeze**, **Viral/Weaken**) triggers high-impact detonations. Unlock new abilities at the `Energy Binder` or by feeding a Mote of Light + 4 Faction Salvage to a `Dungeon Challenge Altar`.

## Gunsmith Controls & Stations

Right-click a **Gunsmith** (`destiny2mc:gunsmith` or `destiny2mc:tenno_foundry`), **Energy Binder** (`destiny2mc:energy_binder`), or **Cryptarch Decoder** (`destiny2mc:cryptarch_decoder`):

- **Tab / Shift+Tab**: Switch between Destiny and Warframe tabs at the Gunsmith.
- **[ / ]**: Switch between Crafting/Blueprints and Perks/Weapon Mods.
- **P**: Polarize / Forma a max-rank weapon (`Rank 30` + `Polarization Core`).
- **K**: Awaken Rank 20 Exotic trait, install Rank 30 Catalyst / Orokin Catalyst, or evolve Rank 5 `Khvostov 7G-02` into Exotic `Khvostov 7G-0X`.
- **Shift+X**: Dismantle unequipped gear into Glimmer, Endo, Weapon Parts, and Faction Salvage.

## Building from Source

Build the runnable NeoForge 1.21.1 mod JAR using Java 21 and Python 3.10+:

```bash
./gradlew build -PpythonExe=python3
```

The reproducible release bundle is written to `build/libs/Ageless-Arsenal-8.0.jar`. For direct offline compilation against a resolved NeoForge classpath file:

```bash
python3 build.py --classpath-file build/platform-classpath.txt --javac /path/to/javac
```
