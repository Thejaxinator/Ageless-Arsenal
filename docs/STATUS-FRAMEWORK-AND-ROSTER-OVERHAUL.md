# Ageless Arsenal 8.0: Status Framework, Ability Overhaul, 26-Warframe Roster, Dual Binder UIs & Station Isolation

## 1. Destiny Ability Fixes & Elevated Super Progression
- **1-to-1 Ability Mechanics**: Audited all 60 pure Destiny active abilities (`ActiveAbilities.Action`, `AbilityCombat`, `AbilityWorld`) so live behavior matches every description:
  - *Golden Gun*: 3-shot precision Solar hitscan bursts with single-target Radiant empowerment (condensed into 1 massive shot with Celestial Nighthawk).
  - *Incinerator Snap*, *Solar Grenade* (4-pulse build), *Gunpowder Gamble*, and *Hailfire Spike*: accumulate real `Scorch` stacks through `ActiveStatusEngine` to detonate `Ignition` AoEs at `100` stacks.
  - *Flechette Storm* (5 Unraveling projectiles), *Needlestorm* (9 homing Strand needles spawning Threadlings), *Shackle Grenade* (`Suspend`), *Luminous Moth Cage* (twin Arc + Void moths), and *Bolt Charge* (`x10` lightning strike).
- **Elevated Super Requirements**:
  - Unlock cost raised to `32` Motes of Light, `10` XP Levels, `240s` base cooldown, and Tier V (`Paracausal Level 36`).
  - Rank II / III upgrades require `18` / `30` Motes, `3,600` / `7,800` Glimmer, `2` / `5` Mod Components, and Levels `42` / `48`.
  - Live `0..1000` (`0..100%`) Combat Super Energy gauge (`BinderState`) charged by combat damage, kills (`+34` Minor, `+65` Elite, `+160` Boss), Ignitions, and Orbs of Power (`+150` / `+15%`). Supers require `100%` charge plus an off-cooldown timer.
- **Zero Exalted & Zero Warframe Bleed in Destiny**: Removed all 11 Warframe/Helminth/Exalted entries from `ActiveAbilities.Action` and omitted all Exalted weapon-swap abilities across the Warframe roster.
- **Preserved Exotic Upgrade Recipes**: Retained `data/destiny2mc/recipe/first_and_last.json` and `data/destiny2mc/recipe/the_first_curse.json`.

## 2. Dedicated Energy Binder UIs (Normal Binder & Concept A)
- **Normal Binder Build (`EnergyBinderScreen`)**: Restores the full-screen 800x450 Paracausal Subclass & Light Attunement UI at the `energy_binder` block, upgraded with live `0..100%` Combat Super Charge header & tooltip telemetry, accurate Rank II/III Mod Component upgrade costs, `1..6` slot hotkeys, and seamless switching to `WarframeBinderScreen` (which now includes a 26-Warframe per-frame filter `[F]`).
- **Concept A Build (`SubclassDiamondBinderScreen`)**: Implements the Destiny 3.0 Subclass Aspect Diamond on the 800x450 studio canvas:
  - Left Stage (35%): Interactive mouse-rotatable 3D Armored Guardian viewport (`InventoryScreen.renderEntityInInventory`), Light Rating & live `0..100%` Masterwork Gold Super Charge bar, `SET A..D` Loadout Presets, and interactive `StatusType` Verb Glossary chips (`Scorch`, `Ignition`, `Radiant`, `Volatile`, `Weaken`, `Jolt`, `Freeze`, `Suspend`, `Woven Mail`).
  - Right Stage (65%): 7-element filter bar (`ALL`, `SOLAR`, `ARC`, `VOID`, `STASIS`, `STRAND`, `PRISM`), large rotated **Super Aspect Diamond** branching horizontally via crisp vector conduits to **3 Active Ability Diamonds** (`Grenade`, `Melee`, `Class`) and **2 Aspect / Glide Diamonds**, plus a scrollable Socket Flyout & Inspection Card (`[1-6]` Socket, `[Tab]` Focus, `[Enter]` Bind/Unlock, `[U]` Upgrade, `[Del]` Clear).

## 3. Strict Foundry vs. Vanguard Bounty Board Block Isolation
- **Client UI Separation (`GunsmithScreen`, `GunsmithNavigation`, `VanguardVendorPage`)**:
  - Opening an Armory Foundry workbench (`gunsmith_fui_workbench` or `gunsmith_mc_workbench`) exposes strictly **Foundry** (Engram Crafting & Single-Column Reroll) and **Tenno** (Blueprints & Weapon Mods). The `Vendor` tab is completely hidden and unreachable via mouse or `Tab`.
  - Opening a Vanguard Bounty Board (`vanguard_bounty_board`) locks `GunsmithScreen` strictly to `VanguardVendorPage` (`VANGUARD TERMINAL // BOUNTIES & REQUISITIONS`) with `[Tab]` switching between Bounties and Quartermaster Requisitions and zero access to Foundry or Mods.
- **Server Packet Isolation (`BenchAccess`, `VendorBountyState`, `FoundryNetwork`, `ModBenchNetwork`, `ServerCraftPayloadHandler`, `ServerPerkSwapPayloadHandler`)**:
  - `BenchAccess.permitsFoundry(player)` validates live proximity to a `GunsmithBlock`, blocking Foundry crafting, rerolls, polarization, Tenno blueprints, and mod bench packets when standing at a Bounty Board.
  - `BenchAccess.permitsBountyBoard(player)` validates live proximity to `destiny2mc:vanguard_bounty_board`, blocking bounty acceptance, claims, refreshes, and Quartermaster purchases when standing at an Armory Foundry.

## 4. Volumetric 3D Particle Overhaul
- Added 6 bespoke 3D volumetric shaders in `GunFxArchetype`, `FxPresetSpec`, and `PresetShotRenderer`: `ABILITY_DAWN_SANCTUARY`, `ABILITY_VOID_AEGIS`, `ABILITY_ORBITING_SOUL`, `ABILITY_STRAND_DERVISH`, `ABILITY_ARC_METEOR`, and `ABILITY_PRISM_LASER`.
- Wired 100% of all 60 Destiny abilities (`BinderAbilityFx`) and 101 Warframe abilities (`WarframeAbilityFx`) with cast bursts, trails, and persistent 3D field zones.

## 5. 26-Warframe Roster, 14 Extra Perks & 16 Exotic Warframe Mods
- **26 Warframes (101 Actives + 27 Passives)**: `Uriel`, `Excalibur`, `Mag`, `Volt`, `Nyx`, `Kullervo`, `Voruna`, `Valkyr`, `Frost`, `Follie`, `Citrine`, `Styanax`, `Gyre`, `Caliban`, `Yareli`, `Lavos`, `Wukong`, `Gauss`, `Revenant`, `Wisp`, `Nova`, `Saryn`, `Dante`, `Protea`, `Rhino`, and `Mirage`.
- **14 Extra Weapon Perks**: *Discord*, *Attrition Orbs*, *Repulsor Brace*, *Loose Change*, *Eddy Current*, *Auto-Loading Holster*, *Desperate Measures*, *Golden Tricorn*, *Cascade Point*, *Precision Instrument*, *Surrounded*, *Killing Tally*, *Explosive Light*, and *Controlled Burst*.
- **16 Exotic Warframe Mods**: *Nanite Swarm*, *Sun Blast*, *Cosmology*, *Cursebringer*, *Honed Edge*, *Mortal Polarity*, *Split Decision*, *Repulsor Force*, *Release the Wolves*, *Primeval's Torment*, *Memento Mori*, *Mark of the Devourer*, *Fan Fire*, *Banshee's Wail*, *Howling Flames*, and *Grasp of the Devourer*.

## 6. Unified Status, Buff & Debuff Framework (`com.jax.destiny2mc.status.*`)
- Server-authoritative `ActiveStatusEngine` + `StatusNetwork` syncing 77 Destiny Elemental Verbs, Subclass Buffs, Warframe Status Procs, Warframe Buffs, and Weapon Perk/Exotic Buffs across all 6 `HudConfig.hudStyle` themes (`StatusHudRenderer`), Minecraft Inventory (`StatusInventoryOverlay`), and `vanguard_bars` 1.1.0 overhead & Boss HUD plates.
