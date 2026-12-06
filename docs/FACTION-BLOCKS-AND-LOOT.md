# Themed Faction Blocks, Worldgen Integration & Normalized Drops

Ageless Arsenal introduces **12 seamless `32x32` faction architectural blocks** (3 per core biome faction), weaves them directly into **biome surface rules**, **configured/placed worldgen features**, and **all 33 `.nbt` structures**, and normalizes block, mob, chest, and animated reward-cache drop tables.

## 1. The 12 Themed Faction Blocks (`FactionWorldContent`)

All 12 blocks include custom `32x32` seamless PixelForge textures, `.aseprite` source files (`aseprite_sources/aseprite_v5/blocks_v5/`), `minecraft:mineable/pickaxe` tags, crafting recipes using canonical faction salvage, and Silk Touch / salvage loot tables:

| Faction | Structural Plating | Architectural Detail | Emissive Light Core (`Light 12–14`) |
| :--- | :--- | :--- | :--- |
| **Fallen** (`Fallen Timberland`) | `fallen_ketch_plating` | `fallen_splice_grate` | `fallen_ether_conduit` *(Silk Touch or 1–2 `ether_induction_coil`)* |
| **Hive** (`Hive Crags`) | `hive_chitin_stone` | `hive_runed_basalt` | `hive_soulfire_brazier` *(Silk Touch or 1–2 `runed_marrow`)* |
| **Vex** (`Radiolarian Expanse`) | `vex_machined_stone` | `vex_brass_casing` | `vex_optic_core` *(Silk Touch or 1–2 `conduit_lens`)* |
| **Cabal** (`Cabal Barrens`) | `cabal_imperial_plating` | `cabal_bastion_trim` | `cabal_thermal_vent` *(Silk Touch or 1–2 `breech_seal`)* |

## 2. Biome Surface Rules & Structure Palette Integration

- **`FactionSurfaceRules.java`**:
  - Steep terrain (`steep()` cliffs/escarpments) exposes faction structural stonework (`fallen_ketch_plating`, `hive_chitin_stone`, `vex_machined_stone`, `cabal_imperial_plating`).
  - Surface noise bands (`minecraft:surface` / `minecraft:patch`) weave ruin outcrops and trim (`fallen_splice_grate`, `hive_runed_basalt`, `vex_brass_casing`, `cabal_bastion_trim`) naturally into the ground cover of all four faction biomes.
- **19 Biome Worldgen Features (`data/destiny2mc/worldgen/`)**:
  - Upgraded `fallen_scrap_pillar`, `fallen_ether_vent`, `fallen_dusk_banner_post`, `hive_calcified_spire`, `hive_chitin_spike`, `hive_bone_cluster`, `hive_soulfire_pit`, `vex_monolith`, `vex_brass_pylon`, `vex_data_cube`, `radiolaria_basin`, `radiolaria_pool`, `cabal_iron_debris`, and `cabal_slag_crater` (plus tree ground predicates) to use the themed faction blocks.
- **33 `.nbt` Structures (`data/destiny2mc/structure/`)**:
  - All 14 faction outposts/strongholds, 10 faction decor ruins, 4 frontier landmarks, and 4 dungeon arenas replace generic vanilla stone/iron/sea-lantern placeholders with faction-authentic plating, grates, brass casings, and emissive conduits/braziers/cores/vents.

## 3. Normalized Drop Economy

All legacy raw-weapon fountain drops, duplicate boss Exotic Engram spawns, and direct-craft recipe leaks past Uncommon have been removed and unified around **8 Canonical Faction Salvage items**, **Munitions**, **Foundry Parts**, and **Engrams**:

1. **Block Drops (`loot_table/blocks/*.json`)**:
   - Standard plating/trim blocks drop themselves (`survives_explosion`), including `cryptarch_decoder` and `vanguard_bounty_board`.
   - The 4 emissive core blocks (`fallen_ether_conduit`, `hive_soulfire_brazier`, `vex_optic_core`, `cabal_thermal_vent`) drop themselves with **Silk Touch**, or `1–2` matching canonical faction salvage (`Fortune` bonus supported) when shattered.
2. **Combat Drops (`SalvageDrops`, `CommonForgeEvents`, `BinderContent.Loot`, `ExoticRitualAndLoadoutEngine`, `FrontierEvents`)**:
   - **Canonical Salvage**: `1–2` matching salvage per player-credited faction kill (`6` on bosses).
   - **Combat Munitions**: `35%` Primary Ammo Brick, `20%` Special Ammo Brick.
   - **Motes of Light**: `38%` on standard faction patrols, `1–2x` (`100%`) on Elites (`45+ HP`), `5x` on Bosses.
   - **Floor & Volatile Engrams**: Patrols drop `Uncommon` (`6.5%`) and `Rare` (`2.5%`) Engrams; Elites drop `Uncommon`, `Rare` (`14%`), and `Legendary` (`3.5%`) Engrams; Bosses guarantee `1x Legendary Engram` + `1–2x Foundry Calibration Data` + `45%` **Volatile Exotic Engram** (requiring Survival Ritual stabilization + 100% Knockout Decoding).
3. **Structure Chests (`loot_table/chests/*_cache.json`) & Animated Reward Caches (`DestinyLootChestBlockEntity`)**:
   - Normalized across all 8 chest tables and all 4 animated reward caches (`Cosmodrome`, `Eliksni`, `Awoken`, `Leviathan`) to award Primary/Special/Heavy Ammo, Canonical Faction Salvage, Motes of Light, Mod Packs, Foundry Calibration Data, and tier-scaled Floor/Volatile Engrams — never bypassing Foundry progression with raw Legendary or Exotic weapons.
