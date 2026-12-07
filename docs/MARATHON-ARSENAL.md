# Ageless Arsenal 8.0 — Marathon: Tau Ceti IV Runner Arsenal

Complete 16-weapon playable *Marathon* (2026) expansion subset built natively for the **`8.0`** branch of **Ageless Arsenal** (`destiny2mc`, NeoForge `1.21.1`, Java `21`), featuring game-accurate firing modes, `Hold [R]` dual-mode switches, Prestige Mod intrinsics, authentic *Marathon* Barrel/Magazine/Chip Perks wired into 8.0's Rank 0–30 Polarization & Calibration sockets, dedicated Creative Mode and Gunsmith Franchise tabs, and Pass-4 Zero-Float True-Gray multi-element 3D models (`24–40` elements per weapon, 3D OBB rest/animated-connectivity verified and ADS ray-verified).

## 1. Roster, Stats & Game-Accurate Prestige Mechanics (16 Firearms)

All 16 firearms adhere strictly to Ageless Arsenal 8.0's horizontal `35%–45%` Common-to-Exotic archetype base damage band, Zero-Netherite Gunsmith Blueprint rules (`15` non-Exotics: `4` Rare + `11` Legendary), and 100% Knockout Exotic Engram acquisition (`1` sole Beam Exotic: `Biotoxic Disinjector` — zero direct-craft recipes).

| Registry ID | Weapon Name | Rarity | Class & Ammo | Mag / RPM / Zoom | Intrinsic & Prestige Firing Mechanics |
| ----- | ----- | ----- | ----- | ----- | ----- |
| `ce_tactical_sidearm` | **CE Tactical Sidearm** | Rare | Light Pistol (Primary) | `18` / `300 RPM` / `1.15x` | **Ghost Barrel**: `0`-block silent acoustic/radar radius; rapid follow-up taps tighten spread by `25%`. |
| `overrun_ar` | **Overrun AR** | Rare | Assault Rifle (Primary) | `24` / `720 RPM` / `1.20x` | **Adaptive Mag (`Hold [R]`)**: Toggles `720 RPM` Full-Auto and `3`-Round Precision Burst (`840` burst RPM); body hits boost precision crit `+14%` for `2.5s`. |
| `copperhead_rf` | **Copperhead RF** | Rare | Bullpup SMG (Primary) | `30` / `900 RPM` / `1.15x` | **Triple Barrel (`Hold [R]`)**: Toggles `900 RPM` single-stream and `480 RPM` `3`-pellet horizontal fan (`1.44x` full-fan damage). |
| `misriah_2442` | **Misriah 2442** | Rare | MIPS Shotgun (Special) | `5` / `68 RPM` / `1.12x` | **Full-Auto Selector (`Hold [R]`)**: Toggles `68 RPM` tight-choke pump (`8` pellets) and `120 RPM` full-auto slam-fire. |
| `m77_assault_rifle` | **M77 Assault Rifle** | Legendary | Bullpup AR (Primary) | `24` / `540 RPM` / `1.22x` | **Interval Mag & Flip-Scope (`Hold [R]`)**: Flips between `1.22x` `540 RPM` Assault and `2.40x` `360 RPM` Scoped Precision (`+28%` dmg, `+22%` range); crits stack *Interval* up to `4x` (`+20%`). |
| `impact_har` | **Impact H-AR** | Legendary | Heavy AR (Primary) | `18` / `360 RPM` / `1.25x` | **Stopping Mag**: High-stagger heavy slugs; every 4th hit triggers a scorching `2.2`-block thermal overload detonation. |
| `bully_smg` | **Bully SMG** | Legendary | Heavy SMG (Primary) | `23` / `540->780` / `1.15x` | **Rodeo Mag**: Heavy-caliber `SPINNER_AUTO` receiver ramps cyclic rate from `540` to `780 RPM` on sustained trigger hold. |
| `magnum_mc` | **Magnum MC** | Legendary | Heavy Pistol (Primary) | `12` / `150 RPM` / `1.45x` | **Pistol Scope & Duelist Ward**: `1.45x` precision optic (`1.80x` crit); precision hits replenish stacking `Absorption` overshields. |
| `wstr_combat_shotgun` | **WSTR Combat Shotgun** | Legendary | M5 Shotgun (Special) | `2` / `120 RPM` / `1.12x` | **MIPS Slug Converter (`Hold [R]`)**: Break-action double-barrel toggles `9`-pellet buckshot and high-crit `16.5`-HP single MIPS slug (`34`-block range). |
| `repeater_hpr` | **Repeater HPR** | Legendary | Lever Rifle (Primary) | `9` / `100->150` / `1.28x` | **Lever Overhaul Interface**: Consecutive hits accelerate lever cycling across 3 stacks (`100 -> 117 -> 134 -> 150 RPM`). |
| `longshot` | **Longshot** | Legendary | MIPS Sniper (Special) | `4` / `72->115` / `4.00x` | **Kingmaker Mag**: `4.0x` ballistic sniper (`pierce 2`); precision headshots stack RoF up to 3x (`72 -> 115 RPM`). |
| `conquest_lmg` | **Conquest LMG** | Legendary | Belt LMG (Primary) | `48` / `450->680` / `1.22x` | **Infinity Belt & Foundation Bracing**: Ramps `450 -> 680 RPM`; crouching halves recoil & cuts spread `62%`; kills feed `10` rounds into active belt. |
| `stryder_m1t` | **Stryder M1T** | Legendary | Recon Rifle (Primary) | `12` / `200 RPM` / `1.45x` | **Vital Intel**: Aiming pulses a `24`-block proximity radar (`Glowing` outline) and grants `+15%` precision damage against tracked targets. |
| `v00_zeus_rg` | **V00 ZEUS RG** | Legendary | Volt Railgun (Special) | `5` / `820ms` / `2.05x` | **Twin-Rail Auto-Discharge & Overclocked Gen**: Holding fire charges twin coils (`820ms`) and auto-discharges a `4`-target piercing Arc rail slug (`Jolt`); precision kills detonate a `3.6`-block Arc EMP blast. |
| `v85_circuit_breaker` | **V85 Circuit Breaker** | Legendary | Volt Shotgun (Special) | `6` / `90 RPM` / `1.15x` | **Capacitor Choke & Overclocked Delimiter**: Fixed `8`-pellet Volt ring (`1.7°`); tap (`1.0x`) or hold-release for Stage 1 (`1.40x`), Stage 2 (`1.85x` + Arc Jolt & knockback), and Stage 3 (`2.35x` + `3.6`-block EMP blast). |
| `biotoxic_disinjector` | **Biotoxic Disinjector** | Exotic | Hybrid Gel Beam (Capacitor) | `30` Gel / `600` or `90` | **Hyphatic Dual-Injector (`Hold [R]`)**: Self-recharging `30`-unit Hyphatic Gel bio-sac toggles `600 RPM` Corrosive Gel Beam and arcing Bio-Grenade Mortar (`3.4`-block splash + lingering acid hazard pool). **R20 Symbiotic Hyphae**: Kills burst a `3.8`-block contagious spore cloud, refund `8` Gel, and heal `+3.0 HP`. |

## 2. Marathon Attachments & Universal Runner Chip Perks (6-Socket System)

Marathon firearms integrate directly into Ageless Arsenal 8.0's 6-socket Rank 0–30 progression model (`BARREL MOD`, `MAGAZINE MOD`, `CHIP SLOT 1`, `CHIP SLOT 2`, `OPTIC / GEN`, `CORE MOD`). In accordance with 8.0 Hard Guardrail #3, Slots 0–3 roll randomly from curated 4x4 weapon pools and support **Polarization Node Pinning** at Rank 30 (never deterministic "Red Border" crafting), while Slots 4–5 unlock for Glimmer + Mod Component calibration at Ranks 20 and 25.

### Slot 0 — Barrel Mods (`701..706`, Unlocks Rank 3)

* `701` **Pinpoint Barrel**: `+18%` Range, `-14%` ADS Spread.
* `702` **Steady Barrel**: `-22%` Vertical and Horizontal Recoil Kick.
* `703` **Accu-Point Dampener**: `+10%` Range, `-12%` Recoil, `-10%` Reload Time.
* `704` **Weighted Barrel**: `-45%` Horizontal Drift, `-14%` Recoil Kick.
* `705` **Farshot Barrel**: `+28%` Max Effective Range, `+10%` Recoil Kick.
* `706` **Tru-Shot Barrel**: `+14%` Range, `-15%` Hip-Fire and ADS Spread.

### Slot 1 — Magazine & Chamber Mods (`711..716`, Unlocks Rank 5)

* `711` **Hollow-Case Rounds**: `+15%` Range, `+6%` Impact Damage & Target Stagger.
* `712` **Hi-Cap Chamber**: `+25%` Magazine / Volt Cell Capacity (minimum `+1`).
* `713` **Stabilizing Mag**: `+12%` Capacity, `-12%` Reload Time, `-10%` Recoil.
* `714` **Feather Mag**: `-25%` Reload Time, `-8%` Spread.
* `715` **Reloader Mag**: `+15%` Capacity, `-18%` Reload Time.
* `716` **Overclocked Heatsink**: `+10%` Range, `-15%` Recoil, and vents bore fouling on hit.

### Slot 2 — Universal Runner Chips: Handling, Reload & Stance (`801..810`, Unlocks Rank 10)

* `801` **Chip: Trigger Discipline**: First 4 shots of a trigger pull or fresh magazine gain `-55%` spread, `+20%` range, and `+10%` precision damage.
* `802` **Chip: Afterburner**: Sliding auto-reloads `25%` of the magazine from reserves and grants `4s` of `-30%` spread and recoil.
* `803` **Chip: Background Process**: Stowing the weapon automatically reloads its magazine after `2.5s`.
* `804` **Chip: Circuit Tracers**: Eliminations immediately refill `35%` of the active magazine.
* `805` **Chip: Bits Per Second**: Rapid precision hits stack up to `5x` (`-7%` reload time & `-5%` recoil per stack).
* `806` **Chip: Stack Overflow**: Reloading when the magazine is completely empty overflows capacity to `135%`.
* `807` **Chip: Slip Protocol**: Moving or strafing reduces weapon spread and recoil by `30%` (lingers `1.0s`).
* `808` **Chip: Ghillie Suit**: Crouching for `0.75s` grants `+22%` effective range and `-40%` spread and recoil.
* `809` **Chip: Five Finger Discount**: Melee hits immediately reload `50%` of hotbar Marathon weapons carrying this chip.
* `810` **Chip: Rorschach Test**: Reloading while surrounded by `2+` hostiles within `8` blocks overflows capacity to `130%` and grants `Resistance`.

### Slot 3 — Universal Runner Chips: Combat, Sustain & Payload (`901..912`, Unlocks Rank 15)

* `901` **Chip: Swarm Directive**: Precision eliminations spawn `3` homing flechette seekers that heal `+2.0 HP` on hit.
* `902` **Chip: Blue Blood**: Eliminating a hostile restores `4.0 HP` (`2` Hearts) and triggers `Regeneration`.
* `903` **Chip: Torch Bug**: Eliminating a hostile causes them to detonate in a `3.5`-block thermal explosion.
* `904` **Chip: Brain Freeze**: Precision eliminations unleash a `3.8`-block Frost blast that chills and freezes nearby foes.
* `905` **Chip: Battle Runner**: Eliminations grant Cardio Kick (`Speed II`) for `6` seconds.
* `906` **Chip: See Ya**: Reloading an empty magazine cloaks you with `Invisibility` and sprint haste for `4` seconds.
* `907` **Chip: Sucker Punch**: Dealing weapon damage empowers your next melee attack within `5s` for `+50%` bonus damage.
* `908` **Chip: Ego Challenge**: Grants up to `+28%` damage, `+15%` range, and `20%` faster reload during the bottom half of the magazine.
* `909` **Chip: Keyboard Warrior**: Eliminations stack up to `3x` (`+10%` damage and `+12%` range per stack for `6s`).
* `910` **Chip: Bounty Hunter**: Eliminating hostiles awards `+35` Glimmer (UESC Bounty Contract payout).
* `911` **Chip: Common Enemy**: Damaging a target marks them for `4s` to take `+18%` increased damage from all sources.
* `912` **Chip: Pocket Change**: Reloading within `3s` of a kill drops a Special Ammo brick and clears `15%` bore fouling.

### Slots 4 & 5 — Optic / Generator (Rank 20) & Core Mod (Rank 25)

* **Slot 4 (`500..504`)**: *Factory Optic*, *Rangefinder Optic* (`+10%` range), *Stabilizer Gyro* (`-12%` recoil), *Quick-Cycle Actuator* (`-12%` reload), *Neuro-Optic Lens* (`-12%` spread).
* **Slot 5 (`600..604`)**: *Empty Core Slot*, *Accu-Sight Core* (`-15%` ADS spread), *Interval Cap Core* (`+15%` mag capacity), *Counter-Mass Stock* (`-20%` horizontal recoil), *Exterminator Core* (`+8%` damage vs Elites/Bosses `>= 40 HP`).

## 3. Subset UI, Visual Architecture & Reproducible Build

* **Creative Mode Tab**: `Marathon: Tau Ceti Arsenal` (`destiny2mc:marathon`), ordered by rarity (`4 Rare -> 11 Legendary -> 1 Exotic`) and isolated cleanly from `ARSENAL_TAB`.
* **Gunsmith 3-Franchise Navigation**: Both Gunsmith Workbenches (`gunsmith_fui_workbench` and `gunsmith_mc_workbench`) feature a dedicated **3rd top-right Franchise Tab (`Marathon`)** alongside `Destiny` and `Warframe` (`[TAB]` / `[Shift+TAB]`), themed with `TRAXUS / CYBERACME ARMORY • TAU CETI IV` neon-lime/cyan headers, Rare Blue / Legendary Purple / Exotic Gold rarity bars, `15` Zero-Netherite Fabrication Blueprints, and Runner Chip Pinning/Calibration.
* **Zero-Float 3D Models & Kinematic Animation Rigs**: Every aiming piece and muzzle sleeve is flush-embedded into its parent physical deck and bound to that deck's kinematic group (break-action shotgun front sights and muzzles in `load` so they hinge open with the barrel; pistol slide sights in `action`; bio-cone front post in `load` over a telescoping inner plunger), verified via 15-axis 3D OBB Separating-Axis connectivity in both rest and peak animated poses:

  ```bash
  python3 tools/generate_marathon_80.py
  ./gradlew assemble --no-daemon -PpythonExe=python3
  python3 tools/verify_80_release.py
  ```