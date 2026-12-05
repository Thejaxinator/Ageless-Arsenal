# 03 — Warframe `WeaponMod` Cards, Multishot & Tenno Signatures

**Classes:** `ArsenalCombatHook`, `TennoGunStats`, `WeaponMods`, `TennoFlights`

## 1. Preserved `WeaponMod` Socket Architecture

`destiny2mc:ageless_weapon_mods` (`WeaponMods`, `ModCollection`, `ModBenchNetwork`) operates untouched on all 27 ranged `TennoGunItem`s:
- **Damage, Fire Rate, Reload & Magazine:** Applied dynamically in `CleanroomProfileResolver.fromTenno(...)` via `TennoGunStats.of(holder, stack)`.
- **Multishot (`ModStat.MULTISHOT`):** `ArsenalCombatHook.modifyProfile` calls `stats.projectileCount(pellets, rng)` so multishot cards spawn additional ballistic pellets per trigger pull while spending only `1` round from `GunStateComponent`.
- **Socket-Ordered Combined Elements:** `WeaponMods.bonuses` pairs base elemental cards (`Heat`, `Cold`, `Electricity`, `Toxin`) in socket order into `Magnetic`, `Viral`, `Radiation`, `Gas`, `Blast`, and `Corrosive`, and `TennoGunStats.applyModStatuses` resolves status procs on every hit (including continuous `Nukor` / `Kuva Nukor` / `Ignis` beam ticks).

## 2. Tenno Weapon Family Signatures

- **`Cedo` / `Cedo Prime`:** Primary shotgun deals `+18%` bonus damage per distinct active status on the target; `[G]` Glaive launches at **0 ammo cost** on a `2.5s` (`50`-tick / `rateFactor`) cooldown and bounces across up to 5 enemies applying rotating elemental procs.
- **`Bubonico` / `Coda Bubonico`:** Regenerating capacitor battery; holding `[G]` fires 3-bomb Viral salvos **full-auto** (`250 ms` / `rateFactor` cadence) spending **`9` battery charge** per salvo.
- **`AX-52`:** Hip-fire refunds 3 out of every 4 rounds; aimed weak-point hits gain extra crit damage.
- **`Perigale` / `Perigale Prime`:** 4 weak-point hits or a weak-point kill grants `4s` of Gale (`100%` ammo efficiency).
- **`Cantare` & `Aksondol`:** Reload recalls lodged blades (`Cantare`) or deploys a `2.8m` Stasis frost mist (`Aksondol`).
