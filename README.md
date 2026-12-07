# Ageless Arsenal 8.0 · Unified Foundry, D1 Examination & Tiered Paracausal Loadouts

Install on both client and dedicated server with **Minecraft 1.21.1**, **NeoForge 21.1.266+**, **Curios 9.5+**, and **Java 21**. Existing worlds retain full `destiny2mc` registry compatibility.

## Core Pillars

- **Destiny 1-Styled Weapon Examination Screen (`[I]` / Inventory `EXAMINE [I]` Button)**: Full-screen inspection view (`WeaponExamineScreen`) modeled after classic Destiny 1 inspection screens. Houses **Weapon Leveling (`Rank 0–30`)**, XP progress bars, Polarization stars, Bore Cleanliness, Attack rating, interactive **3D rotatable weapon stage**, `[L]` Item Lock protection, and **6 horizontal stat bars with live green/red perk comparison deltas**  -  keeping the gameplay HUD completely clean except when actively jammed (`[BORE JAMMED  -  DOUBLE-TAP R]`). See [`docs/WEAPON-EXAMINATION-AND-FOUNDRY.md`](docs/WEAPON-EXAMINATION-AND-FOUNDRY.md).
- **Dual-Row (`UP` / `DOWN`) Randomized Perks**: Every firearm rolls two distinct randomized perk options per progression column (`UP` Row 0 and `DOWN` Row 1 across `Barrel [R3]`, `Magazine [R5]`, `Trait 1 [R10]`, `Trait 2 [R15]`, `Masterwork [R20]`, and `Mod [R25]`). Toggle freely between unlocked `UP` and `DOWN` nodes inside `WeaponExamineScreen`, or Pin columns (`[F]` / `Right-Click`) to protect them during Refactoring and Rank 30 Polarization.
- **Unified Armory Foundry (Engram Crafting Past Uncommon + Modding / Refactoring)**: Direct raw-ore crafting is strictly limited to Common and Uncommon starter/field weapons. All weapons **past Uncommon** (`Rare`, `Legendary`, `Prime/Kuva/Coda`, `SIVA`, and `Exotic`) are forged via **Engram Synthesis, 8-Faction & SIVA Focusing, and 100% Knockout Exotic Decoding** at the **Armory Foundry** (`FoundryEngine`), which also performs **Dual-Row Perk Refactoring** (`REFACTOR PERKS`), Pinning, Polarization, and Tenno 8-Slot Modding.
- **Vanguard Vendor & Bounty System (`destiny2mc:vanguard_bounty_board`)**: Rotating **Daily Tactical Bounties (4)** and **Weekly Pinnacle Bounties (2)** tracking Faction Slaying, Precision Kills, Foundry Archetype Field-Tests, Elemental/Ability Detonations, and Boss Hunts  -  paying out **Paracausal Career XP**, Vanguard Reputation, Wallet currencies, and Foundry parts alongside a **Quartermaster Storefront**. See [`docs/VENDOR-AND-BOUNTIES.md`](docs/VENDOR-AND-BOUNTIES.md).
- **Tiered Ability Leveling (`Tiers I–V`), Rank I–III Upgrades & On-The-Fly Loadout Sets (`[G]`)**: All 60 Destiny and 101 Warframe active abilities unlock by **Ability Tier (`Tiers I–V` at Paracausal Levels `1, 8, 16, 26, 36`)**, upgrade across **Ranks I–III** (`-12% / -24%` cooldown, `+18% / +35%` potency), and save into **4 Loadout Sets (`Set A–D`)** swappable **on the fly** in combat via **`[G]`** or the Inventory Drawer `[A][B][C][D]` pills without resetting active cooldown clocks. See [`docs/ABILITY-TIERS-AND-LOADOUTS.md`](docs/ABILITY-TIERS-AND-LOADOUTS.md).
- **12 Seamless `32x32` Themed Faction Blocks & Normalized Drops**: Fallen, Hive, Vex, and Cabal structural plating, grates/casings, and emissive conduits/braziers/cores/vents applied across `FactionSurfaceRules`, 19 biome worldgen features, and all 33 `.nbt` structures, paired with normalized block, mob, chest, and animated reward-cache drop tables. See [`docs/FACTION-BLOCKS-AND-LOOT.md`](docs/FACTION-BLOCKS-AND-LOOT.md).

## Keybindings & Workstation Shortcuts

- **`[I]`** (or Inventory **`EXAMINE [I]`** button): Open D1 Weapon Examination Screen (press `[I]` while hovering any weapon in Inventory to inspect that slot directly).
- **`[G]`**: Cycle saved Ability Loadout Sets (`Set A -> B -> C -> D`) on the fly in combat.
- **`[Z] [X] [C] [V]`**: Cast Active Ability Slots `1–4`.
- **`[L]`**: Lock / Unlock weapon against accidental Dismantling & Foundry Refactoring.
- **`[F]` / `Right-Click Perk Node`**: Pin / Unpin perk column (`1–4`) for Foundry Refactoring & Rank 30 Polarization.
- **`[Tab]`** (in Armory Foundry): Cycle `Foundry`, `Tenno`, and `Vendor` tabs.
- **`[P]` / `[K]` / `[Shift+X]`** (in Armory Foundry): Polarize/Forma, Awaken Exotic / Install Catalyst / Evolve Khvostov, or Dismantle unlocked gear.

## Building & Verifying from Source

```bash
./gradlew bundleMod -PpythonExe=python3
python3 tools/verify_80_release.py
```

The reproducible release JAR is emitted to `build/libs/Ageless-Arsenal-8.0.jar`.
