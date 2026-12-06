# Weapon Examination & Armory Foundry

Ageless Arsenal separates **field inspection & perk toggling** from **workstation synthesis & refactoring**, removing always-on HUD leveling clutter and retiring direct raw-ore crafting for weapons past Uncommon.

## 1. Destiny 1-Styled Weapon Examination Screen (`WeaponExamineScreen`)

Open the full-screen inspection view at any time:
- **Inventory Button**: Click **`EXAMINE [I]`** in the top-right rail of the Survival or Creative Inventory.
- **Direct Hotkey (`[I]`)**: Press **`[I]`** in the field to inspect your held weapon, or hover any Arsenal weapon slot inside your inventory and press **`[I]`** to inspect that specific weapon.

### Inspection Layout & Controls
- **Atmospheric Studio Stage**: Slate-teal radial studio backdrop (`#131E27` to `#2C4659`) with concentric technical HUD rings, Foundry watermarks (`OMOLON`, `TEX MECHANICA`, `BLACK ARMORY`, `SIVA // CLOVIS BRAY`, `OROKIN // TENNO`, `VANGUARD`), and an interactive **3D rotatable weapon model** (`Left-Click + Drag` to rotate yaw/pitch, `Scroll` to zoom, `[H]` to hide UI for clean screenshots).
- **Off-HUD Weapon Leveling**: Displays **Weapon Rank `0–30`**, exact XP progress toward the next rank (`#68B868` upgrade bar, `#CEAE33` gold at max rank), **Polarization stars (`★x1–3`)**, and **Bore Cleanliness (`0–100%`)**. Gameplay HUD stays completely clear unless a firearm actively jams (`BORE JAMMED — DOUBLE-TAP [R] TO RACK`) or a temporary Mote of Light `2.0x` Field Telemetry buff is ticking.
- **Attack Rating & Live Stat Delta Bars**: Shows computed Attack power alongside 6 horizontal Destiny 1 stat bars (`Rate of Fire` / `Charge Rate`, `Impact`, `Range`, `Stability`, `Reload`, and numeric `Magazine`). Hovering an unselected `UP` or `DOWN` perk node previews stat gains in **Green (`#68B868`)** and stat trade-offs in **Red (`#D9534F`)** before you click.
- **Item Lock (`[L]`)**: Click the padlock badge beside the weapon's uppercase title or press **`[L]`** to toggle `ProgressionComponents.ITEM_LOCKED`. Locked gear cannot be accidentally dismantled or refactored.

## 2. Dual-Row (`UP` / `DOWN`) Randomized Perks

Every `DestinyGunItem` rolls a persistent `ProgressionComponents.WEAPON_PERK_ROLL` (`WeaponPerkRollData`) containing **two distinct randomized choices per column** (`UP` Row 0 and `DOWN` Row 1) across all 6 progression columns:

| Column | Socket | Unlock Rank | Swappable Rows |
| :--- | :--- | :--- | :--- |
| Column 1 | `BARREL` | Rank 3 | `UP` (Row 0) / `DOWN` (Row 1) |
| Column 2 | `MAGAZINE` | Rank 5 | `UP` (Row 0) / `DOWN` (Row 1) |
| Column 3 | `TRAIT 1` | Rank 10 | `UP` (Row 0) / `DOWN` (Row 1) |
| Column 4 | `TRAIT 2` | Rank 15 | `UP` (Row 0) / `DOWN` (Row 1) |
| Column 5 | `MASTERWORK` | Rank 20 | `UP` (Row 0) / `DOWN` (Row 1) |
| Column 6 | `MOD` | Rank 25 | `UP` (Row 0) / `DOWN` (Row 1) |

- **Free Field Toggling**: Once a column reaches its required Weapon Rank (or is `[PINNED]`), left-clicking either circular node in `WeaponExamineScreen` swaps between that weapon's rolled `UP` and `DOWN` perks immediately at zero cost.
- **Column Pinning (`[F]` or `Right-Click`)**: Pinning columns `1–4` protects both `UP` and `DOWN` perks in that column during **Foundry Refactoring** and keeps that column unlocked at **Rank 0** after **Rank 30 Polarization**.

## 3. The Unified Armory Foundry (`FoundryEngine` & `GunsmithScreen`)

Direct raw-ore weapon crafting is strictly limited to **Common** and **Uncommon** starter/field frames (`khvostov_7g_02`, `ded_acumen`, `marshal_a0`, `mk1_*`, `braton`, `burston`, `grakata`, `vesper_77`, `heat_sword`, `dual_heat_swords`, `wire_rifle`, `vex_slap_rifle`, `cabal_slug_rifle`). All weapons **past Uncommon** (`Rare`, `Legendary`, `Prime/Kuva/Coda`, `SIVA`, and `Exotic`) flow through the **Armory Foundry**:

1. **Engram Synthesis & Focusing (`Foundry -> Engram Crafting`)**:
   - **Synthesize Rare Engram**: `500 Glimmer + 3 Mod Components + 4 Any Faction Salvage`.
   - **Synthesize Legendary Engram**: `1,250 Glimmer + 5 Mod Components + 1 Foundry Calibration Data + 6 Any Faction Salvage`.
   - **8-Faction Armory Focusing** (`Fallen`, `Hive`, `Vex`, `Cabal`, `Taken`, `Scorn`, `Dread`, `Corpus`): `1 Legendary Engram + 6 Matching Faction Salvage + 450 Glimmer` rolls a faction-matched weapon with freshly randomized `UP`/`DOWN` perks.
   - **SIVA Replication Focusing**: `1 Legendary Engram + 1 Dormant SIVA Cluster + 6 SIVA Particulate + 900 Glimmer + 2 Shards` rolls a Plaguelands SIVA-Spliced Legendary weapon.
   - **100% Knockout Exotic Decoding & Collections Re-Pull**: Decrypts ritual-stabilized Exotic Engrams into guaranteed unowned Exotics; previously unlocked Exotics can be re-pulled at Rank 0.
2. **Modding & Refactoring (`Foundry -> Mod & Refactor`)**:
   - **`REFACTOR PERKS`**: Re-rolls all **unpinned** `UP`/`DOWN` perk columns on a carried weapon without resetting its Weapon Rank (`Glimmer + Faction Salvage + Foundry Calibration Data + Legendary Shards`). Zero deterministic "Red Border" perk picking.
   - **Polarization (`[P]`), Exotic R20 Awakening & R30 Catalyst (`[K]`), and Lock-Safe Dismantling (`[Shift+X]`)**.
   - **Tenno Blueprints & 8-Slot Mod Bench (`Tenno` Tab)**: Rare and Legendary/Prime Tenno blueprints require `Rare Engram` or `Legendary Engram + Foundry Calibration Data` alongside canonical salvage.
