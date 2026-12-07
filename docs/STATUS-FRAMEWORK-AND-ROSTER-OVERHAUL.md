
## 1. Destiny Ability Fixes & Elevated Super Progression
- **1-to-1 Ability Mechanics**: Audited all 60 pure Destiny active abilities (`ActiveAbilities.Action`, `AbilityCombat`, `AbilityWorld`) so live behavior matches every description:
  - *Golden Gun*: 3-shot precision Solar hitscan bursts with single-target Radiant empowerment (condensed into 1 massive shot with Celestial Nighthawk).
  - *Incinerator Snap*, *Solar Grenade* (4-pulse build), *Gunpowder Gamble*, and *Hailfire Spike*: accumulate real `Scorch` stacks through `ActiveStatusEngine` to detonate `Ignition` AoEs at `100` stacks.
  - *Flechette Storm* (5 Unraveling projectiles), *Needlestorm* (9 homing Strand needles spawning Threadlings), *Shackle Grenade* (`Suspend`), *Luminous Moth Cage* (twin Arc + Void moths), and *Bolt Charge* (`x10` lightning strike).
- **Elevated Super Requirements**:
  - Unlock cost raised to `32` Motes of Light, `10` XP Levels, `240s` base cooldown, and Tier V (`Paracausal Level 36`).
  - Rank II / III upgrades require `18` / `30` Motes, `3,600` / `7,800` Glimmer, `2` / `5` Mod Components, and Levels `42` / `48`.
  - Live `0..1000` (`0..100%`) Combat Super Energy gauge (`PlayerSubclassData`) charged by combat damage, kills (`+34` Minor, `+65` Elite, `+160` Boss), Ignitions, and Orbs of Power (`+150` / `+15%`). Supers require `100%` charge plus an off-cooldown timer.
- **Preserved Exotic Upgrade Recipes**: Retained `data/destiny2mc/recipe/first_and_last.json` and `data/destiny2mc/recipe/the_first_curse.json`.

## 2. Dedicated Subclass Selector UIs (Normal Binder & Concept A)
  - Left Stage (35%): Interactive mouse-rotatable 3D Armored Guardian viewport (`InventoryScreen.renderEntityInInventory`), Light Rating & live `0..100%` Masterwork Gold Super Charge bar, `SET A..D` Loadout Presets, and interactive `StatusType` Verb Glossary chips (`Scorch`, `Ignition`, `Radiant`, `Volatile`, `Weaken`, `Jolt`, `Freeze`, `Suspend`, `Woven Mail`).
  - Right Stage (65%): 7-element filter bar (`ALL`, `SOLAR`, `ARC`, `VOID`, `STASIS`, `STRAND`, `PRISM`), large rotated **Super Aspect Diamond** branching horizontally via crisp vector conduits to **3 Active Ability Diamonds** (`Grenade`, `Melee`, `Class`) and **2 Aspect / Glide Diamonds**, plus a scrollable Socket Flyout & Inspection Card (`[1-6]` Socket, `[Tab]` Focus, `[Enter]` Bind/Unlock, `[U]` Upgrade, `[Del]` Clear).

## 3. Strict Foundry vs. Vanguard Bounty Board Block Isolation
- **Client UI Separation (`GunsmithScreen`, `GunsmithNavigation`, `VanguardVendorPage`)**:
  - Opening a Vanguard Bounty Board (`vanguard_bounty_board`) locks `GunsmithScreen` strictly to `VanguardVendorPage` (`VANGUARD TERMINAL // BOUNTIES & REQUISITIONS`) with `[Tab]` switching between Bounties and Quartermaster Requisitions and zero access to Foundry or Mods.
- **Server Packet Isolation (`BenchAccess`, `VendorBountyState`, `FoundryNetwork`, `ModBenchNetwork`, `ServerCraftPayloadHandler`, `ServerPerkSwapPayloadHandler`)**:
  - `BenchAccess.permitsBountyBoard(player)` validates live proximity to `destiny2mc:vanguard_bounty_board`, blocking bounty acceptance, claims, refreshes, and Quartermaster purchases when standing at an Armory Foundry.

## 4. Volumetric 3D Particle Overhaul
- Added 6 bespoke 3D volumetric shaders in `GunFxArchetype`, `FxPresetSpec`, and `PresetShotRenderer`: `ABILITY_DAWN_SANCTUARY`, `ABILITY_VOID_AEGIS`, `ABILITY_ORBITING_SOUL`, `ABILITY_STRAND_DERVISH`, `ABILITY_ARC_METEOR`, and `ABILITY_PRISM_LASER`.

- **14 Extra Weapon Perks**: *Discord*, *Attrition Orbs*, *Repulsor Brace*, *Loose Change*, *Eddy Current*, *Auto-Loading Holster*, *Desperate Measures*, *Golden Tricorn*, *Cascade Point*, *Precision Instrument*, *Surrounded*, *Killing Tally*, *Explosive Light*, and *Controlled Burst*.

## 6. Unified Status, Buff & Debuff Framework (`com.jax.destiny2mc.status.*`)
