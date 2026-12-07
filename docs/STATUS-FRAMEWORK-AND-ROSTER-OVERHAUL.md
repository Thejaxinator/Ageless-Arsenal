# Ageless Arsenal 8.0: Status Framework, Ability Overhaul, 26-Warframe Roster & Exotic Mods

## 1. Destiny Ability Fixes, Super Progression & Selection Menu Retirement
- **1-to-1 Ability Mechanics**: Audited all 60 pure Destiny active abilities (`ActiveAbilities.Action`, `AbilityCombat`, `AbilityWorld`) so live behavior matches every description:
  - *Golden Gun*: 3-shot precision Solar hitscan bursts with single-target Radiant empowerment.
  - *Incinerator Snap*, *Solar Grenade* (4-pulse build), *Gunpowder Gamble*, and *Hailfire Spike*: accumulate real `Scorch` stacks through `ActiveStatusEngine` to detonate `Ignition` AoEs at `100` stacks.
  - *Flechette Storm* (5 Unraveling projectiles), *Needlestorm* (9 homing Strand needles spawning Threadlings), *Shackle Grenade* (`Suspend`), *Luminous Moth Cage* (twin Arc + Void moths), and *Bolt Charge* (`x10` lightning strike).
- **Elevated Super Requirements**:
  - Unlock cost raised to `32` Motes of Light, `10` XP Levels, `240s` base cooldown, and Tier V (`Paracausal Level 36`).
  - Rank II / III upgrades require `18` / `30` Motes, `3,600` / `7,800` Glimmer, `2` / `5` Mod Components, and Levels `42` / `48`.
  - Live `0..1000` (`0..100%`) Combat Super Energy gauge (`BinderState`) charged by combat damage, kills (`+34` Minor, `+65` Elite, `+160` Boss), Ignitions, and Orbs of Power (`+150` / `+15%`). Supers require `100%` charge plus an off-cooldown timer.
- **Zero Exalted & Zero Warframe Bleed in Destiny**: Removed all 11 Warframe/Helminth/Exalted entries from `ActiveAbilities.Action` and omitted all Exalted weapon-swap abilities across the Warframe roster.
- **Legacy Menu Retired**: `BinderClient.open()` bypasses `EnergyBinderScreen` and opens the native Inventory Drawer (`BinderInventory`) with interactive slot cycling, rank upgrades, `[+]` Codex unlocking, and `/ageless` command support.

## 2. Volumetric 3D Particle Overhaul
- Added 6 bespoke 3D volumetric shaders in `GunFxArchetype`, `FxPresetSpec`, and `PresetShotRenderer`: `ABILITY_DAWN_SANCTUARY`, `ABILITY_VOID_AEGIS`, `ABILITY_ORBITING_SOUL`, `ABILITY_STRAND_DERVISH`, `ABILITY_ARC_METEOR`, and `ABILITY_PRISM_LASER`.
- Wired 100% of all 60 Destiny abilities (`BinderAbilityFx`) and 101 Warframe abilities (`WarframeAbilityFx`) with cast bursts, trails, and persistent 3D field zones.

## 3. 26-Warframe Roster Expansion (101 Non-Exalted Abilities + 27 Passives)
- Completed all 16 existing Warframes (`Uriel`, `Excalibur`, `Mag`, `Volt`, `Nyx`, `Kullervo`, `Voruna`, `Valkyr`, `Frost`, `Follie`, `Citrine`, `Styanax`, `Gyre`, `Caliban`, `Yareli`, `Lavos`).
- Added Top 2025 Community Warframes (`Wukong`, `Gauss`, `Revenant`, `Wisp`, `Nova`, `Saryn`) plus 4 fan-favorite Warframes (`Dante`, `Protea`, `Rhino`, `Mirage`).

## 4. 14 Extra Weapon Perks & 16 Exotic Warframe Mods
- **Trait 1 (`321..326`)**: *Discord*, *Attrition Orbs*, *Repulsor Brace*, *Loose Change*, *Eddy Current*, *Auto-Loading Holster*.
- **Trait 2 (`423..430`)**: *Desperate Measures*, *Golden Tricorn*, *Cascade Point*, *Precision Instrument*, *Surrounded*, *Killing Tally*, *Explosive Light*, *Controlled Burst*.
- **16 Exotic Warframe Mods (`WeaponMod`, Rarity `EXOTIC`)**: *Nanite Swarm*, *Sun Blast*, *Cosmology*, *Cursebringer*, *Honed Edge*, *Mortal Polarity*, *Split Decision*, *Repulsor Force*, *Release the Wolves*, *Primeval's Torment*, *Memento Mori*, *Mark of the Devourer*, *Fan Fire*, *Banshee's Wail*, *Howling Flames*, and *Grasp of the Devourer*.

## 5. Unified Status, Buff & Debuff Framework (`com.jax.destiny2mc.status.*`)
- Server-authoritative `ActiveStatusEngine` + `StatusNetwork` syncing 77 Destiny Elemental Verbs, Subclass Buffs, Warframe Physical/Combined Status Procs (`Heat` burn + 50% armor strip, `Cold` -> `Frozen Solid`, `Slash Bleed` armor bypass, `Toxin` shield bypass, `Viral`, `Corrosive`, `Magnetic`, `Radiation`, `Blast`, `Gas`), Warframe Buffs (`Overguard`, `Mesmer Skin`, `Roar`, `Redline`, Wisp Motes), and Weapon Perk/Exotic Buffs.
- Rendered dynamically across all 6 `HudConfig.hudStyle` themes (`StatusHudRenderer`) and inside the Minecraft Inventory (`StatusInventoryOverlay`), and mirrored onto entity `PersistentData` for `vanguard_bars` overhead & Boss HUD plates.
