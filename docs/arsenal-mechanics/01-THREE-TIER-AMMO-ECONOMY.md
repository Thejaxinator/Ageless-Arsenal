# 01 — Strict Three-Tier Ammunition Economy (`Primary` / `Special` / `Heavy`)

**Package:** `com.jax.destiny2mc.cleanroom.ammo`

## 1. Tier Classification (`AmmoTierResolver`)

| Tier | Weapons Covered | Magazine & Reload Behavior | Reserve Pool & Pickup Bricks | HUD Readout |
| :--- | :--- | :--- | :--- | :--- |
| **`PRIMARY`** | All kinetic/elemental Primary Destiny weapons (`!spec.usesSpecialAmmo`, including `the_last_word`, `the_first_curse`, `first_and_last`) + all 27 `TennoGunItem` weapons | Consumes magazine rounds (`GunStateComponent.magazineAmmo`) and runs full two-stage clean-room reloads | **Infinite stored reserve (`∞`)** — reserve never depletes | White `∞` infinity glyph + white primary icon |
| **`SPECIAL`** | Shotguns, Special Snipers (`izanagis_burden`, `cloudstrike`, `ice_breaker`, `praedyths_revenge`, `wire_rifle`), Fusion Rifles, Trace Rifles, Special LFR/Glaive/Blight (`arbalest`, `subjugator_glaive`, `witherhoard`), **plus `song_of_ir_yut` (`[34]`) and `hive_boomer` (`[54]`)** | Consumes magazine rounds and runs two-stage reloads (or passive capacitor regen on `ice_breaker`) | Finite `GunStateComponent.reserveAmmo` refilled **only** by green `SpecialAmmoItem` (`destiny2mc:special_ammo`) bricks | Green `AMMO_SPECIAL` icon + reserve count |
| **`HEAVY`** | Rocket Launchers (`gjallarhorn`, `two_tailed_fox`), `hammerhead` (`[65]`), Heavy Snipers (`whisper_of_the_worm`, `darci`), Heavy LFRs (`sleeper_simulant`, `taipan_4fr`), and `tractor_cannon` | Consumes magazine rounds and runs isolated Heavy two-stage reloads | Dedicated `DataComponentType<HeavyAmmoComponent>` (`destiny2mc:heavy_ammo_state`) + `AttachmentType<Integer>` (`destiny2mc:player_heavy_reserve`) refilled **only** by purple `HeavyAmmoItem` (`destiny2mc:heavy_ammo`) bricks | Purple `AMMO_HEAVY` icon + violet `0xFFC58CFF` reserve count & `"Heavy Reserves"` hover stat |

## 2. Locked Non-Heavy Rule: `song_of_ir_yut` & `hive_boomer`

`AmmoTierResolver.of(WeaponSpec)` explicitly short-circuits `"song_of_ir_yut"` (`[34]`, Song of Ir Yût) and `"hive_boomer"` (`[54]`, Boomer) to `AmmoTier.SPECIAL` before evaluating `isHeavyWeaponSpec`. Neither weapon ever consumes `HeavyAmmoItem` bricks or displays a purple Heavy strip on any HUD theme.

## 3. Complete Cross-Tier Isolation

- `FrontierAmmo.use` (`SpecialAmmoItem` right-click) filters strictly for `AmmoTierResolver.of(g.spec) == AmmoTier.SPECIAL`, never refilling `HEAVY` weapons.
- `HeavyAmmoSystem.useBrick` (`HeavyAmmoItem` right-click) filters strictly for `AmmoTierResolver.of(g.spec) == AmmoTier.HEAVY`, mutating `CleanroomRegistries.HEAVY_AMMO` via `stack.copy()` (`HeavyAmmoSystem.copyWithHeavyReserve`).
- `HeavyAmmoSystem.onLivingDrops` drops `1` `HeavyAmmoItem` brick at an `18%` rate from standard `Monster` kills and `2` guaranteed bricks (`100%`) from Strike/Raid/Frontier bosses.
