# Ageless Arsenal 8.0 · Unified Foundry, D1 Examination & Tiered Paracausal Loadouts

Install on both client and dedicated server with **Minecraft 1.21.1**, **NeoForge 21.1.266+**, **Curios 9.5+**, and **Java 21**. Existing worlds retain full `destiny2mc` registry compatibility.

## Core Pillars

- **Dual-Row (`UP` / `DOWN`) Randomized Perks**: Every firearm rolls two distinct randomized perk options per progression column (`UP` Row 0 and `DOWN` Row 1 across `Barrel [R3]`, `Magazine [R5]`, `Trait 1 [R10]`, `Trait 2 [R15]`, `Masterwork [R20]`, and `Mod [R25]`). Toggle freely between unlocked `UP` and `DOWN` nodes inside `WeaponExamineScreen`, or Pin columns (`[F]` / `Right-Click`) to protect them during Refactoring and Rank 30 Polarization.
- **Vanguard Vendor & Bounty System (`destiny2mc:vanguard_bounty_board`)**: Rotating **Daily Tactical Bounties (4)** and **Weekly Pinnacle Bounties (2)** tracking Faction Slaying, Precision Kills, Foundry Archetype Field-Tests, Elemental/Ability Detonations, and Boss Hunts  -  paying out **Paracausal Career XP**, Vanguard Reputation, Wallet currencies, and Foundry parts alongside a **Quartermaster Storefront**. See [`docs/VENDOR-AND-BOUNTIES.md`](docs/VENDOR-AND-BOUNTIES.md).
- **12 Seamless `32x32` Themed Faction Blocks & Normalized Drops**: Fallen, Hive, Vex, and Cabal structural plating, grates/casings, and emissive conduits/braziers/cores/vents applied across `FactionSurfaceRules`, 19 biome worldgen features, and all 33 `.nbt` structures, paired with normalized block, mob, chest, and animated reward-cache drop tables. See [`docs/FACTION-BLOCKS-AND-LOOT.md`](docs/FACTION-BLOCKS-AND-LOOT.md).

## Keybindings & Workstation Shortcuts

- **`[I]`** (or Inventory **`EXAMINE [I]`** button): Open D1 Weapon Examination Screen (press `[I]` while hovering any weapon in Inventory to inspect that slot directly).
- **`[G]`**: Cycle saved Ability Loadout Sets (`Set A -> B -> C -> D`) on the fly in combat.
- **`[Z] [X] [C] [V]`**: Cast Active Ability Slots `1–4`.
- **`[L]`**: Lock / Unlock weapon against accidental Dismantling & Foundry Refactoring.
- **`[F]` / `Right-Click Perk Node`**: Pin / Unpin perk column (`1–4`) for Foundry Refactoring & Rank 30 Polarization.
- **`[P]` / `[K]` / `[Shift+X]`** (in Armory Foundry): Polarize/Forma, Awaken Exotic / Install Catalyst / Evolve Khvostov, or Dismantle unlocked gear.

## Building & Verifying from Source

```bash
./gradlew bundleMod -PpythonExe=python3
python3 tools/verify_80_release.py
```

The reproducible release JAR is emitted to `build/libs/Ageless-Arsenal-8.0.jar`.
