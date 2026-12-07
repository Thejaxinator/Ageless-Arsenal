# Ageless Arsenal 10.0 — Destiny 3.0 & Marathon Clean Overhaul (`CHANGELOG_AND_VERIFICATION.md`)

- **Repository**: `Thejaxinator/Ageless-Arsenal` (`modid: destiny2mc`)
- **Target Platform**: Minecraft `1.21.1` / NeoForge `21.1.266` / Java `21`
- **Base Commit (`10.0-MEGAUPDATE-WARFRAME-LIFE`)**: `b7585a1b49f81998d93410d8a644cdfb26236a3b`
- **Feature Port Commit (`10.0-Marathon`)**: `be1dc3a30ecce5460f252a5dad04ceef819850aa`
- **GitHub Access Mode**: Strictly Read-Only (zero remote commits, branches, pull requests, or issues).

---

## 1. Phase 1 — Bloat, Legacy Grind & Durability Purge

### 1.1 Warframe, Corpus, Parkour 2.0 & ProtoShield Removal
- Removed the entire `src/main/java/com/jax/destiny2mc/tenno/` package tree (firearms, melee stances, ballistics, creative tab, abilities, foundry/mod pages, Parkour 2.0 movement/mixins, and `ProtoShield`), `src/main/resources/tenno/`, `src/main/resources/assets/destiny2mc/textures/gui/warframe/`, and `src/main/resources/ageless.parkour.mixins.json` (plus its `[[mixins]]` entry in `META-INF/neoforge.mods.toml`).
- Deleted `WarframeBinderCatalog`, `WarframeBinderScreen`, `VoidBoundCombatEngine`, `CorpusCombat`, `data/destiny2mc/neoforge/biome_modifier/frontier_corpus.json`, and all `tools/` Warframe/Corpus asset scripts (`tenno*`, `warframe*`, `bake_warframe_ability_icons.py`, `build_tenno_blades.py`, `corpus-art/`, `WARFRAME_ABILITY_ICON_REFERENCES.md`).
- Stripped Corpus units (`143..152` and `ConvertedRig143..152`), `fieldron_cell`, Warframe/Corpus armor sets (`OUTRIDER`, `SOLARIS`, `OROKIN_VANGUARD`, `GAUSS_REDLINE_PLATING`), and `mod_pack` items/recipes across `FrontierContent`, `FrontierCatalog`, `FactionSpawnPlacements`, `FactionSquads`, `BestiaryCatalog`, `AtlasScreen`, `FactionComponents`, `ArmorPiece`, and `ProgressionItems`.
- Removed Warframe-only status entries from `StatusType.java` while preserving every Destiny 3.0 elemental verb string ID (`scorch`, `radiant`, `restoration`, `cure`, `jolt`, `blind`, `amplified`, `bolt_charge`, `weaken`, `suppress`, `volatile`, `devour`, `void_overshield`, `invisibility`, `stasis_slow`, `stasis_freeze`, `frost_armor`, `sever`, `unravel`, `suspend`, `woven_mail`) and the `VanguardCustomStatuses` NBT synchronization contract consumed by `vanguard_bars`.

### 1.2 Legacy Binder Workstation & Ability Tier/Mote Grind Removal
- Deleted `EnergyBinderScreen`, `SubclassDiamondBinderScreen`, `BinderInventory`, `BinderState`, `AbilityTierSystem`, and the `energy_binder` block, block item, blockstate, models, loot table, and recipe.
- Removed Mote of Light ability unlock checks, Paracausal Level ability tier locks, and Rank I–III Mod Component ability upgrade multipliers while preserving Mote of Light field XP telemetry and `Cryptarch Decoder` engram decoding (updating engram tooltips to reference `Cryptarch Decoder` exclusively).

### 1.3 Bore Fouling, Jamming, Maintenance Kit & `DataComponents.UNBREAKABLE` Conversion
- Removed weapon bore cleanliness fouling, stovepipe jamming, double-tap `[R]` jam-racking, `MAINTENANCE_KIT` (`maintenance_kit`), `DURABILITY_STATE`, `JAMMED_STATE`, and custom armor decay hooks across `MunitionsAndAcoustics`, `ProgressionComponents`, `ProgressionItems`, `VendorCatalog`, `GearProgressionEngine`, `WeaponPerkRegistry`, `WeaponExamineScreen`, and `ArsenalWalkthroughScreen`.
- Applied `.component(DataComponents.UNBREAKABLE, new Unbreakable(false))` (with zero `.durability(...)` calls) across all Destiny and Marathon firearms (`DestinyGunItem`), melee weapons (`DestinyMeleeWeaponItem`), and `ArsenalArmorItem` builders.

---

## 2. Phase 2 — Authentic D1/D2 Subclass 3.0 Architecture, NeoForge `AttachmentType` & UI/HUD Overhaul

### 2.1 Subclass 3.0 Registry & 7th-Subclass Readiness (`com.jax.destiny2mc.subclass.*`)
- Implemented `Alignment` (`LIGHT`, `DARKNESS`, `SYNTHESIS`), `SubclassNode`, `AspectNode` (`fragmentSlots` = `2` or `3`), `FragmentNode` (typed stat/cooldown deltas), `SubclassLoadout`, `SubclassDefinition`, and `SubclassRegistry`.
- Registered all 6 playable subclasses (`unlockedByDefault = true`):
  - `destiny2mc:solar` (`#F2721B`, `LIGHT`)
  - `destiny2mc:arc` (`#5CC2F2`, `LIGHT`)
  - `destiny2mc:void` (`#B184E5`, `LIGHT`)
  - `destiny2mc:stasis` (`#4D88FF`, `DARKNESS`)
  - `destiny2mc:strand` (`#35E076`, `DARKNESS`)
  - `destiny2mc:prismatic` (`#E582B2`, `SYNTHESIS`)
- Built in extensible 7th-subclass readiness: any future `SubclassDefinition` registered with `unlockedByDefault = false` stays hidden from UI rails until unlocked per-player in `PlayerSubclassData.unlockedSubclasses` and automatically routes Prismatic Transcendence meter energy through its `Alignment`.

### 2.2 NeoForge `AttachmentType` Persistence & Anti-Exploit Networking (`com.jax.destiny2mc.attachment.*`, `network.*`)
- Registered `PLAYER_SUBCLASS` (`ModAttachments.PLAYER_SUBCLASS`) on `NeoForgeRegistries.ATTACHMENT_TYPES` with `.serialize(PlayerSubclassData.CODEC).copyOnDeath()`.
- Implemented `SyncSubclassAttachmentPayload` (server -> client sync on login, respawn, dimension change, loadout mutation, and ability energy ticks), `UpdateSubclassLoadoutPayload` (strict server validation rejecting mid-Super/mid-Transcendence swaps, enforcing unlocked subclass ownership, Aspect uniqueness up to 2, Fragment uniqueness up to `min(5, sum(aspect.fragmentSlots))`, and penalizing/preserving live cooldown ratios on ability swaps), and `SubclassActionPayload` (`[Z]` Super, `[X]` Tap vs `0.45s` Hold Grenade Aspect charge, `[C]` Standing vs Sprint/Slide Powered Melee, `[V]` Class Ability, `[B]` Prismatic Transcendence, `[G]` Cycle `[A..D]` Preset).

### 2.3 Inventory Subclass Diamond, `800x450` `SubclassSelectorScreen` & 2-Theme Combat HUD
- **`InventorySubclassButtonHandler`**: Injects an `18x18` 45-degree rotated Subclass Diamond into `InventoryScreen` and `CreativeModeInventoryScreen` alongside `[I]` item inspection routing to `WeaponExamineScreen`.
- **`SubclassSelectorScreen`**: Built on `DestinyUiTextures.drawStudioCanvas800x450` with sharp `0px` corners across 6 Destiny 1/2 zones: Top Element Switching Rail + `[A..D]` Presets, Left Super Crest + interactive 3D Armored Guardian scissor viewport + live Super/Transcendence charge bars, Center Ability Row (`Class`, `Jump`, `Melee`, `Grenade`, plus Prismatic `Transcendence` socket), Aspect & Fragment (`Facets` `2x6` circular constellation on Prismatic) grid with dynamic `fragmentSlots` budget clamping, Right Flyout Inspector with `#68B868` / `#D9534F` stat delta bars, and Interactive Verb Glossary chips.
- **Streamlined 2-Theme Combat HUD (`DestinyHudRenderer`, `HudConfig`, `HudSettingsScreen`, `BinderHud`, `TranscendenceHudOverlay`)**:
  - Reduced HUD themes strictly to `0 = Destiny 2` and `1 = Minecraft` (purging `Simple Minimal`, `Borderlands 2`, `Borderlands 4`, and `Tenno Vitruvian`).
  - Lower-left combat cluster renders a dedicated horizontal **Super charge bar (`[Z]`)** (plus dual Light `#F4EFE6` / Darkness `#5FA8FF` -> `#E582B2` Prismatic Transcendence bar when Prismatic is active) above `[X]` Grenade, `[C]` Melee, and `[V]` Class cooldown tiles.
  - **Auto-hides the ammo counter completely whenever no firearm (`DestinyGunItem`) is equipped**, and clamps viewport bounds clear of the vanilla hotbar, offhand slot, health/armor rows, and XP bar even at high GUI scales (`GUI Scale 3/4` and `110%` HUD scale).

---

## 3. Phase 3 — `10.0-Marathon` Port & Integration

- Ported all **16 Tau Ceti IV Runner weapons** (`M77 Assault Rifle`, `Overrun AR`, `Impact HAR`, `V75 Scar`, `Bully SMG`, `V22 Volt Thrower`, `BRRT SMG`, `Misriah 2442`, `WSTR Combat Shotgun`, `V85 Circuit Breaker`, `Twin Tap HBR`, `Hardline PR`, `V66 Lookout`, `Outland`, `Longshot`, `V99 Channel Rifle`) in `WeaponSpec`, `MarathonWeapons`, `MarathonCombatEvents`, `MarathonCreativeTab`, and `data/destiny2mc/ageless_weapons/marathon.json`.
- Ported all **15 Marathon Gunsmith recipes** (`GunsmithRecipes.java` and `data/destiny2mc/recipe/*.json`, remapping `fieldron_cell` -> `conduit_lens`), 3D item/display models, textures, sounds, `damage_type/kinetic_round.json`, `Longshot` `4.0x` scope overlay integration (`SniperScopeOverlay`, `CleanroomProfileResolver`), and `701..912` Runner Chips/Mods inside the unified multi-row `WeaponPerkRegistry` and 2-tab (`DESTINY` / `MARATHON`) `GunsmithScreen`.
- Wired `MarathonCombatEvents` and `SubclassCombatEngine` so Kinetic/ballistic Marathon weapons (`element == 0`) charge **both** Light and Darkness Prismatic Transcendence gauges simultaneously, while Volt/Arc-cell Marathon weapons route into the Light Transcendence meter.

---

## 4. Four-Gate Build & Audit Verification Report

### Gate 1 — Zero-Orphan Grep Audit (`PASS — 0 hits`)
Scanned the entire repository tree (`src/`, `tools/`, `docs/`, `aseprite_sources/`, `build.gradle`, `settings.gradle`) for every banned identifier (`tenno`, `warframe`, `corpus`, `parkour`, `ProtoShield`, `WarframeBinder`, `VoidBoundCombat`, `EnergyBinder`, `SubclassDiamondBinder`, `BinderInventory`, `BinderState`, `AbilityTierSystem`, `energy_binder`, `FoulingAndAcoustics`, `MAINTENANCE_KIT`, `maintenance_kit`, `fieldron_cell`, `mod_pack`, `TennoFoundry`, `TennoMod`, `siphonBinderCooldowns`, `DURABILITY_STATE`, `JAMMED_STATE`):
- **Total Hits**: **`0`**

### Gate 2 — JSON & Resource Referential Integrity (`PASS — 0 errors`)
- **JSON Syntax Validation**: Parsed all **`1,183`** JSON files under `src/main/resources/` (`assets/` + `data/`) via Python `json.load` -> **`0` parse errors**.
- **Item Model Texture Resolution**: Checked all **`362`** item model JSONs under `assets/destiny2mc/models/item/` against `assets/destiny2mc/textures/*.png` -> **`0` missing textures**.
- **Recipe Registry Audit**: Checked all **`98`** recipe JSONs under `data/destiny2mc/recipe/` -> **`0` references to purged items**.
- **Mixin Manifest Audit**: Verified all **`6`** mixin configs declared in `META-INF/neoforge.mods.toml` (`ageless.scorn.mixins.json`, `ageless_arsenals.mixins.json`, `destiny2mc.ageless.gunsmith.mixins.json`, `destiny2mc.ageless_fx.mixins.json`, `ageless.career.mixins.json`, `ageless.world.mixins.json`) exist under `src/main/resources/` -> **`0` missing mixin configs**.
- **Localization Audit**: Verified `assets/destiny2mc/lang/en_us.json` (**`491`** keys) covers all Subclass 3.0 keybindings, HUD controls, and Marathon creative tab/weapon keys.

### Gate 3 — Clean NeoForge `21.1.266` / Java 21 Compilation & JAR Assembly (`PASS`)
Executed:
```bash
JAVA_HOME=$HOME/jdk21 ./gradlew -Porg.gradle.java.installations.paths=$HOME/jdk21 -PpythonExe=python3 compileJava assemble --console=plain
```
- **Tasks Executed**: `:createMinecraftArtifacts`, `:generateRigClasses`, `:compileJava` (**`395` Java source files**, **`0` errors**), `:bundleMod` (`Destiny status and perk assets verified.`), `:assemble`.
- **Result**: **`BUILD SUCCESSFUL`** (verified built artifact `build/libs/Ageless-Arsenal-8.0.jar`, `9,719,718` bytes, prior to clean source archiving).

### Gate 4 — Clean Source Archive Packaging & Hygiene (`PASS`)
- Packaged `Ageless-Arsenal-10.0-Destiny-Marathon-Clean.zip` from the verified repository root.
- **Excluded Directories**: `.git/`, `.gradle/`, `build/`, `__pycache__/`.
- **Root Audit Report Included**: `CHANGELOG_AND_VERIFICATION.md` present at archive root.
