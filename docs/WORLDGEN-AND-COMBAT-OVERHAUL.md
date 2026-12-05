# Worldgen, Boss Strongholds, Loot, Spawn Density & Faction Combat Overhaul

This document covers the Overworld macro-biome architecture, faction structure routing, non-mechanic boss-guarded strongholds, chest loot tables, squad/natural spawn caps, boss health & regeneration tuning, and 8-way cross-faction + Minecraft mob combat AI in **Ageless Arsenals** (`destiny2mc`, Minecraft 1.21.1 NeoForge).

---

## 1. Macro-Territory Faction Biomes (Rare, Large & Feature-Full)

### Why Biomes Were Previously Small and Over-Common
Previously, `FactionBiomes.pickReplacement` intercepted `OverworldBiomeBuilder` parameter slices whenever `weirdness >= 0.05f` across 15 vanilla land biomes. Because Overworld `weirdness` crosses zero rapidly along ridges and riverbanks, faction biomes covered **~28% of all Overworld land** while shattering into narrow **~90–150 block slivers**.

### Macro-Region Worldgen Engine
Faction biomes now generate through a two-part NeoForge + Mixin pipeline (`OverworldBiomeBuilderMixin`, `MultiNoiseBiomeSourceMixin`, and `FactionBiomes`):
1. **Dormant Parameter Anchors (`OverworldBiomeBuilderMixin`)**: Registers `fallen_timberland`, `hive_crags`, `vex_expanse`, and `cabal_barrens` with high climate `offset = 1.95f` so `MultiNoiseBiomeSource.possibleBiomes()`, `/locate biome`, and `FactionSurfaceRules` recognize all four biomes without fragmenting vanilla climate ridges.
2. **Seeded Macro-Territories (`MultiNoiseBiomeSourceMixin` + `FactionBiomes.resolveMacroBiome`)**:
   - Evaluates a deterministic world-seeded `2880 × 2880` block (`720 × 720` quart) grid derived from `Climate.Sampler` noise state (leaving Nether and custom `MultiNoiseBiomeSource` instances untouched).
   - **Spawn Buffer**: Suppresses macro-region centers within `640` blocks of `(0, 0)` so initial world spawn remains natural Overworld terrain.
   - **Rarity (~6% Overworld Land)**: Only `52%` of macro-cells roll an active expedition territory, bringing total Overworld land share down from ~28% to **~5.8%–6.4%**.
   - **Scale (~960–1,320 Blocks Wide)**: Active territories roll a base radius of `480–660` blocks (`120–165` quarts) shaped by 2-octave domain-warped organic noise (`±153` blocks) so boundaries follow natural coastlines and mountain contours rather than geometric circles.
   - **Ocean & 3D Cave Preservation**: Preserves `#minecraft:is_ocean`, `#minecraft:is_deep_ocean`, `minecraft:mushroom_fields`, and deep 3D underground biomes (`deep_dark`, `lush_caves`, `dripstone_caves`, or climate `depth >= 0.85`).
   - **Climate-Aware Faction Selection**: Picks the faction territory matching local temperature and humidity (`fallen_timberland` in cool/forested climates, `hive_crags` in cold/bleak highlands, `vex_expanse` in temperate/lush plains, `cabal_barrens` in hot/arid badlands and deserts).

### Custom Biome Features & Surface Rules (18 Placed Features)
`FactionSurfaceRules` applies multi-band noise terrain blocks across each biome, paired with **18 custom `configured_feature` / `placed_feature` definitions**:

| Biome | Surface Composition | Custom Features & Flora |
| --- | --- | --- |
| `destiny2mc:fallen_timberland` | Podzol, moss block, coarse dirt, cobbled deepslate outcrops | `fallen_scrap_pillar`, `fallen_mossy_boulder`, `fallen_ether_vent` (soul-lantern & amethyst vents), `fallen_dusk_banner_post` (oxidized copper & purple wool), plus `trees_old_growth_pine_taiga` & `trees_taiga` |
| `destiny2mc:hive_crags` | Deepslate, blackstone, soul soil, bone-block & red-nether-brick veins | `hive_chitin_spike`, `hive_calcified_spire`, `hive_bone_cluster`, `hive_soulfire_pit` (sunken soul-sand & crying-obsidian ritual braziers) |
| `destiny2mc:vex_expanse` | Smooth stone, calcite terraces, cyan/red terracotta strata | `radiolaria_pool` & `radiolaria_basin` (filled with real `destiny2mc:radiolaria` fluid), `vex_monolith`, `vex_brass_pylon`, `vex_data_cube`, `vex_nessus_tree` (quartz geometric trunks with crimson `nether_wart_block` & `shroomlight` canopies) |
| `destiny2mc:cabal_barrens` | Red sand, smooth red sandstone, basalt, blackstone slag | `cabal_slag_crater` (magma & blackstone impact craters), `cabal_sandstone_butte`, `cabal_iron_debris`, `cabal_charred_tree`, `cabal_dead_tree` |

---

## 2. Faction Structure Routing & Non-Mechanic Boss Strongholds

### Biome-Matched Structure Routing
All existing faction outposts, ruins, dungeons, and environmental decor sets now generate inside their matching faction territories (`AtlasLocator` and `AtlasScreen` also display Strongholds alongside Outposts and Dungeons):
- **Fallen (`fallen_timberland`)**: `fallen_outpost`, `cosmodrome_remnant`, `avarice_vault`, `fallen_decor` (`fallen_pike_wreck`, `fallen_ether_cache`), `fallen_boss_strongholds`.
- **Hive (`hive_crags`)**: `hive_citadel`, `heresy_pit`, `hive_decor` (`hive_rib_arch`, `hive_ritual_altar`), `hive_boss_strongholds`.
- **Vex (`vex_expanse`)**: `vex_gate_shrine`, `vex_citadel_conflux`, `vex_conduit`, `siren_spire`, `vex_decor` (`vex_conflux_node`, `vex_mini_obelisk`, `vex_radiolaria_fountain`), `vex_boss_strongholds`.
- **Cabal (`cabal_barrens`)**: `cabal_firebase`, `warmind_relay`, `cabal_decor` (`cabal_barricade`, `cabal_comm_beacon`, `cabal_drop_pod`), `cabal_boss_strongholds`.
- **Scorn & Dread Biome Tags**: `#destiny2mc:has_scorn_structures` (`fallen_timberland`, `cabal_barrens`, `badlands`, `eroded_badlands`, `swamp`, `mangrove_swamp`) and `#destiny2mc:has_dread_structures` (`hive_crags`, `vex_expanse`, `dark_forest`, `stony_peaks`, `jagged_peaks`).

### 9 Non-Mechanic Boss-Guarded Strongholds
Nine pure combat strongholds (`step: surface_structures`, `terrain_adaptation: beard_thin`) generate directly on the surface with **zero invulnerability mechanics, relic locks, or altar triggers**—just architectural cover, loot caches, and a persistent(`PersistenceRequired: 1b`) boss standing guard in the structure's `entities` NBT list:

| Structure ID | Faction & Biome | Footprint | Resident Boss Guard | Loot Containers |
| --- | --- | --- | --- | --- |
| `destiny2mc:fallen_walker_yard` | Fallen (`fallen_timberland`) | `35 × 18 × 35` | `destiny2mc:devil_walker` | 1× `boss_stronghold_cache` + 3× `fallen_cache` |
| `destiny2mc:fallen_ketch_bastion` | Fallen (`fallen_timberland`) | `33 × 21 × 33` | `destiny2mc:taniks` | 1× `boss_stronghold_cache` + 3× `fallen_cache` |
| `destiny2mc:hive_darkblade_pit` | Hive (`hive_crags`) | `33 × 22 × 33` | `destiny2mc:alak_hul` | 1× `boss_stronghold_cache` + 3× `hive_cache` |
| `destiny2mc:hive_scarlet_spire` | Hive (`hive_crags`) | `29 × 28 × 29` | `destiny2mc:hashladun` | 1× `boss_stronghold_cache` + 3× `hive_cache` |
| `destiny2mc:vex_modular_arena` | Vex (`vex_expanse`) | `33 × 22 × 33` | `destiny2mc:protheon_boss` | 1× `boss_stronghold_cache` + 3× `vex_cache` |
| `destiny2mc:vex_primordial_roost` | Vex (`vex_expanse`) | `29 × 21 × 29` | `destiny2mc:persys_boss` | 1× `boss_stronghold_cache` + 3× `vex_cache` |
| `destiny2mc:cabal_land_tank` | Cabal (`cabal_barrens`) | `39 × 21 × 31` | `destiny2mc:valus_ta_aurc` | 1× `boss_stronghold_cache` + 3× `cabal_cache` |
| `destiny2mc:cabal_arms_depot` | Cabal (`cabal_barrens`) | `33 × 20 × 33` | `destiny2mc:bracus_zahn` | 1× `boss_stronghold_cache` + 3× `cabal_cache` |
| `destiny2mc:scorn_fanatic_lair` | Scorn (`#destiny2mc:has_scorn_structures`) | `29 × 19 × 29` | `destiny2mc:fikrul` | 1× `boss_stronghold_cache` + 3× `scorn_cache` |

---

## 3. Unified 1-Material-Per-Race Economy & Structure Loot Tables

All duplicate legacy faction materials (`plundered_ether_alloy`, `scorch_ether_core`, `eclipse_monolith_cipher`, `hive_chitin_fragment`, `vex_radiolarian_core`, `cabal_plating`, `taken_residue`, `dark_ether`, `resonant_shard`) are retired from mob drops, loot chests, fountains, recipes, and Creative tabs (with 1:1 shapeless conversion recipes retained so existing stashes convert cleanly). Every enemy race now drops and uses **strictly 1 canonical 32×32 material**:

| Enemy Race | Single Canonical Material | Registry ID |
| --- | --- | --- |
| Fallen | Ether Induction Coil | `destiny2mc:ether_induction_coil` |
| Hive | Runed Marrow | `destiny2mc:runed_marrow` |
| Vex | Conduit Lens | `destiny2mc:conduit_lens` |
| Cabal | Cabal Breech Seal | `destiny2mc:breech_seal` |
| Taken | Inversion Knot | `destiny2mc:inversion_knot` |
| Scorn | Dark-Ether Bellows | `destiny2mc:dark_ether_bellows` |
| Dread | Resonant Tine | `destiny2mc:resonant_tine` |
| Corpus | Corpus Fieldron Cell | `destiny2mc:fieldron_cell` |

Every chest and barrel across all **33 `.nbt` structures** (**84 loot containers total, 0 empty containers**) rolls from these single-material loot tables:
- `destiny2mc:chests/fallen_cache`: `ether_induction_coil` (`2–5`), `special_ammo`, `primary_mod_pack`, `conquest_token`, `summon_taniks` / `summon_sepiks_prime`, salvage ingots.
- `destiny2mc:chests/hive_cache`: `runed_marrow` (`2–5`), `special_ammo`, `melee_mod_pack`, `conquest_token`, `summon_alak_hul` / `summon_hashladun`, soul-forged salvage.
- `destiny2mc:chests/vex_cache`: `conduit_lens` (`2–5`), `special_ammo`, `secondary_mod_pack`, `conquest_token`, `summon_protheon_boss`, `radiolaria_bucket`, quartz/redstone.
- `destiny2mc:chests/cabal_cache`: `breech_seal` (`2–5`), `special_ammo`, `mod_pack`, `conquest_token`, `summon_valus_ta_aurc` / `summon_bracus_zahn`, heavy ordnance salvage.
- `destiny2mc:chests/scorn_cache`: `dark_ether_bellows` (`2–5`), `special_ammo`, `mod_pack`, `summon_fikrul`.
- `destiny2mc:chests/boss_stronghold_cache`: High-tier 2-pool chest awarding the 8 canonical faction materials, `conquest_token`s, guaranteed `mod_pack`s or `exotic_engram`, and `special_ammo`.
- **Destiny Loot Chest Fountain (`DestinyLootChestBlockEntity`)**: Launches 1 matching canonical faction material (`conduit_lens`, `runed_marrow`, `inversion_knot`, `breech_seal`, or `ether_induction_coil`) alongside `special_ammo` and rolled weapons.
- **Gunsmith Perk Reshaping**: Consumes `1` of **any** race's canonical Faction Salvage + `2 Copper Ingots`.

---

## 4. Squad Spawns & Enemy Density Reduction

| System | Previous Behavior | New Behavior |
| --- | --- | --- |
| `FactionSquads` Trigger | `100%` of `NATURAL` **and** `STRUCTURE` spawns | `NATURAL` spawns only (`0%` on `STRUCTURE` spawns); **`18%`** chance in matching faction biomes, **`10%`** outside |
| Squad Escort Count | `2–5` escorts per leader (`3–6` mobs per spawn) | **`1–2` escorts** per leader (`2–3` mobs per squad) with a `>= 5` nearby-enemy cap (`42`-block radius) |
| `FactionSpawnPlacements` | Per-faction-only check (`< 6` of same faction), allowing multi-faction pileups | Cross-faction cap (`< 6` total `FactionEnemies` within `44` blocks) + `1-in-3` natural spawn throttle |
| Biome Spawn Budgets | High weights (`10–30`), groups up to `5`, zero `spawn_costs`, global Overworld Hive modifier | Pruned weights (`2–12`), max group `1–2`, `spawn_costs` (`energy_budget: 0.14`, `charge: 0.85`) on every faction mob in faction biomes, global `#minecraft:is_overworld` Hive spam removed |

---

## 5. Boss Health & Regeneration Rebalance

### Base HP Reductions
- **Strike & Stronghold Bosses**:
  - `valus_ta_aurc`: `520 -> 300 HP`
  - `bracus_zahn`: `480 -> 270 HP` (flame turret shield duration `100t -> 55t`)
  - `taniks`: `440 -> 260 HP`
  - `alak_hul`: `600 -> 330 HP`
  - `hashladun`: `430 -> 250 HP`
  - `fikrul`: `580 -> 300 HP`
  - `sepiks_prime`: `400 -> 240 HP` (Servitor siphon heal cut from `4.0 HP / 65t` to `1.2 HP / 120t`)
  - `vanok_arclite`: `420 -> 250 HP` (shield `45 -> 20`, **zero passive shield regen** while `shieldFailSafe > 0` immunity phase is active)
  - `devil_walker`: `360 -> 230 HP` (leg armor thresholds `55 -> 38 HP`)
  - `protheon_boss`: `390 -> 240 HP` (shield `28 -> 14`)
  - `persys_boss`: `420 -> 250 HP` (shield `30 -> 14`)
  - `archon_priest`: `145 -> 125 HP` (shield `22 -> 12`)
- **Dungeon Bosses (`DungeonEncounters`)**:
  - `vorgeth`: `720 -> 360 HP`, `akelous`: `740 -> 370 HP`, `phryzhia`: `760 -> 380 HP`, `zulmak`: `800 -> 400 HP`.
  - Out-of-arena full-heal reset grace extended from **`10s` (`200t`) to `45s` (`900t`)** so repositioning or recovering ammo no longer instantly heals dungeon bosses to 100%.
- **Raid Bosses**:
  - `crota`: `950 -> 500 HP`, `templar`: `950 -> 500 HP`, `golgoroth`: `1000 -> 540 HP`, `rhulk`: `960 -> 520 HP`, `nezarec`: `1000 -> 540 HP` (shoulder weakpoints `18 -> 12 HP`, pre-stagger DR `65% -> 45%`), `oryx_boss`: `440 -> 310 HP` (shield `35 -> 16`), `atheon_boss`: `460 -> 320 HP` (shield `35 -> 16`).

### Regeneration & Shield Tuning
- **`FallenMobEntity` Shields** (shared by Fallen, Hive, and Vex bosses): Boss shield recharge delay increased from `5s` (`100t`) to **`9s` (`180t`)**, and boss recharge rate reduced by **69%** (`0.45/tick` [`9.0/s`] -> `0.14/tick` [`2.8/s`]).
- **`FrontierMob` Leash & Support Heals**: Out-of-combat leash heal delayed from `10s` to **`20s` (`400t`)** and cut from `6.0 HP/s` to **`1.0 HP/s` (`0.05/t`)**; bosses are now excluded from Servitor `tether` and Scorn `totem` heals (`tether`: `1.5 -> 0.6 HP`, `totem`: `2.5 -> 1.0 HP`).
- **`CorpusCombat` Proto-Shields**: `corpus_bursa` reduced from `165 HP + 140 Shield` (`305` effective) to **`110 HP + 58 Shield`** (`168` effective); shield delay raised `4s -> 7s` (`140t`), regen rate cut by **55%**, and `corpus_osprey` shield pulse no longer recharges boss shields.
- **`CombatMobEntity` & `LucentKnightEntity`**: Hive Knight wall-shield regen cut from `10.0 HP` (`0.25/t × 40t`) to **`3.2 HP`** (`0.08/t`); Vex Hobgoblin solar stasis heal cut from `9.1 HP` to **`3.6 HP`**; Lucent Knight `100->78 HP` & shield `24->12`.

---

## 6. Cross-Faction & Minecraft Mob Combat AI

### 8-Faction Allegiance & Targeting Matrix (`FactionEnemies` + `FactionCombatEvents`)
All eight mod enemy factions (`fallen`, `hive`, `vex`, `cabal`, `taken`, `scorn`, `dread`, `corpus`) now resolve unified faction identity and target selection:
1. **Priority 1 (`HurtByTargetGoal`)**: Retaliates against any non-allied attacker (while ignoring accidental hits from same-faction squadmates via `isAlliedTo`).
2. **Priority 2**: Targets `Player`s.
3. **Priority 3**: Actively hunts rival Ageless Arsenals factions (`FactionEnemies.areRivalFactions` — e.g., Fallen vs Hive, Vex vs Cabal, Scorn vs Fallen).
4. **Priority 4**: Actively hunts hostile Minecraft mobs (`Enemy` / `Monster`) and `AbstractGolem`s (`IronGolem`, `SnowGolem`), excluding `Creeper`s to prevent constant terrain griefing.
5. **Reciprocal Vanilla AI (`FactionCombatEvents`)**: Injects `NearestAttackableTargetGoal` onto vanilla `Monster` (excluding `Creeper` and `Enderman`) and `AbstractGolem` entities on spawn so zombies, skeletons, pillagers, witches, piglins, and iron golems fight back against all Ageless Arsenals factions.

### Fixed Projectile & AoE Damage Filters
Resolved two root bugs that previously prevented mod enemies from hurting rival factions or vanilla mobs:
- **Inheritance Bug**: `HiveMobEntity` and `VexMobEntity` extend `FallenMobEntity`, and Fallen projectiles (`ShockBoltEntity`, `WireRifleBoltEntity`, `ShrapnelPelletEntity`, `ScorchRocketEntity`, `ShockGrenadeEntity`, `ExploderShankEntity`) previously skipped `target instanceof FallenMobEntity`, making Fallen fire pass harmlessly through Hive and Vex! All projectiles now check `FactionEnemies.canHarm(owner, target)`.
- **Player-Only Checks**: `HiveSoulfireBoltEntity`, `VexSlapBoltEntity`, `VoidAxiomBoltEntity`, `WizardClouds`, `CombatMobEntity` blasts, `VanokArcliteEntity` shockwaves, and `CombatRules` (`FrontierMob` ranged/aoe attacks) previously checked `instanceof Player`; all now apply full damage and knockback to rival factions and Minecraft mobs while preserving same-faction immunity.
