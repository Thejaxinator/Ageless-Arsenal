# Faction sites

The templates retain the nine existing structure IDs and their bounding boxes. Each site has one accessible cache. The arena floor, altar and boss arrival volume still occupy the same coordinates in each dungeon.

| Site | Detail carried into the Minecraft build | Visual reference |
| --- | --- | --- |
| Fallen Ether Bunker | A dark ribbed hull shelters the ether tanks. The purple sail above the entrance drapes down from its roof, and paired engine housings project from the sides. | [Ketch exterior](https://www.destinypedia.com/File:DuskLair4.jpg) |
| Vex Transit Gate | A luminous aperture sits between weathered stone piers beneath a broken aqueduct. A two-block-high path passes through the lower gate. | [Endless Steps](https://www.destinypedia.com/File:Endless_Steps.jpg) |
| Cabal Forward Base | Recessed lit gates, projecting armored shoulders and a squat roof cabin give the outpost the low profile of the Rubicon buildings. The cabin carries the signal mast. | [Firebase Rubicon](https://www.destinypedia.com/File:Firebase_Rubicon.jpg) |
| Scorn Ether Still | An exposed Servitor eye faces out from a copper cage. Toothed pylons, service rails and a purple canopy surround the ether vessel. | [Ether Harvester](https://www.destinypedia.com/File:Ether_Harvester.png) |
| Dread Resonance Needle | Black slabs enclose inset amber seams. Dark glass supports a translucent central prism, with a narrow walk around the blades. | [Salvation’s Edge opening](https://www.destinypedia.com/File:Salvation%27s_Edge_Opening_Single.jpg) |
| Court of Petitions | Two pointed arcades frame the processional floor. A stepped apse holds an illuminated purple oculus behind the loot cache. | [The Shattered Throne](https://www.destinypedia.com/File:ShatteredThrone2.jpg) |
| Cradle of Embers | Six black and crimson towers stand on a ring around the central arena. Each has a lit core and a forked crown. | [Pit of Heresy entrance](https://www.destinypedia.com/File:PitofHersey2.png) |
| Rusted Vault | An orange spherical salvage vessel hangs from a crossbeam. Stairs lead up to cargo galleries beside the armored vault bulkhead. | [Grasp of Avarice](https://www.destinypedia.com/File:GraspofAvariceMain.jpg) |
| Siren’s Watch | A tapered Seraph tower rises through a sand-colored armored housing. Long antenna arms cross its cap, and a maintenance hatch passes beneath to the cache. | [Spire of the Watcher press image](https://www.destinypedia.com/File:2022_S19_Dungeon_PressKit_Dungeon_Compressed_005.jpg) |

Run `python sites.py` to regenerate the nine gzip NBT files beneath `stage/data/destiny2mc/structure/`. The generator uses the Python standard library. The sites are original compact layouts based on the referenced spaces.

---

## Overworld Faction Territories & Non-Mechanic Boss Strongholds

All faction outposts, ruins, dungeons, decor, and boss strongholds route into four world-seeded Overworld macro-biomes (`~960–1,320` blocks wide, `~6%` Overworld land coverage; see `docs/WORLDGEN-AND-COMBAT-OVERHAUL.md`). Each stronghold spawns on the surface with a persistent resident boss guard and populated loot chests—no altar lock or invulnerability puzzle required:

| Stronghold ID | Biome / Tag | Resident Boss | Chest Loot Tables |
| --- | --- | --- | --- |
| `fallen_walker_yard` | `destiny2mc:fallen_timberland` | `destiny2mc:devil_walker` | `boss_stronghold_cache`, `fallen_cache` |
| `fallen_ketch_bastion` | `destiny2mc:fallen_timberland` | `destiny2mc:taniks` | `boss_stronghold_cache`, `fallen_cache` |
| `hive_darkblade_pit` | `destiny2mc:hive_crags` | `destiny2mc:alak_hul` | `boss_stronghold_cache`, `hive_cache` |
| `hive_scarlet_spire` | `destiny2mc:hive_crags` | `destiny2mc:hashladun` | `boss_stronghold_cache`, `hive_cache` |
| `vex_modular_arena` | `destiny2mc:vex_expanse` | `destiny2mc:protheon_boss` | `boss_stronghold_cache`, `vex_cache` |
| `vex_primordial_roost` | `destiny2mc:vex_expanse` | `destiny2mc:persys_boss` | `boss_stronghold_cache`, `vex_cache` |
| `cabal_land_tank` | `destiny2mc:cabal_barrens` | `destiny2mc:valus_ta_aurc` | `boss_stronghold_cache`, `cabal_cache` |
| `cabal_arms_depot` | `destiny2mc:cabal_barrens` | `destiny2mc:bracus_zahn` | `boss_stronghold_cache`, `cabal_cache` |
| `scorn_fanatic_lair` | `#destiny2mc:has_scorn_structures` | `destiny2mc:fikrul` | `boss_stronghold_cache`, `scorn_cache` |

Run `python3 tools/generate_faction_worldgen.py` and `python3 tools/generate_faction_decor.py` to regenerate the faction `.nbt` templates, strongholds, features, and chest loot tables beneath `src/main/resources/data/destiny2mc/`.
