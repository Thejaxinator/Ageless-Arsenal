# 02 — Paracausal Elements, 6-Socket Perks & Exotic Combat Hooks

**Class:** `com.jax.destiny2mc.cleanroom.arsenal.ArsenalCombatHook`

`ArsenalCombatHook` implements `WeaponCombatHook` (leaving the Phase 2 clean-room mechanical state machine untouched while injecting combat math at deterministic lifecycle boundaries):

## 1. *The First Curse* (`the_first_curse`) & Dual *First & Last* (`first_and_last`)

- **`the_first_curse` (*Dead Eye & The First Curse*):**
  - Aiming (`aimProgress >= 0.55`) grants **`+22%` precision damage** (`+10%` body) and pinpoint `0.015°` ADS spread.
  - Landing the **first precision kill of the magazine** (`d2_fc_active == 0`) **instantly refills all `8` rounds** into `GunStateComponent` (`chambered = true`) and activates **`THE FIRST CURSE`** (`+25%` effective range, `0.005°` ADS accuracy, `+18%` precision damage, and an active `"THE FIRST CURSE"` HUD banner) until the next manual reload (`onReloadFinished` resets `d2_fc_active = 0`).
- **`first_and_last` (*Twin Tex Legends* — Dual Last Word & First Curse):**
  - Odd shots fire from **The Last Word** (right barrel, `+24%` hip-fire damage when `aimProgress < 0.45`); even shots fire from **The First Curse** (left barrel, `+24%` aimed precision damage when `aimProgress >= 0.45`).
  - Any precision kill **instantly refills all `16` rounds** across both cylinders and grants `8s` of **`TWIN CURSES`** (`+20%` damage, `+20%` range, tightened hip & aimed accuracy, and a gold `"TWIN CURSES"` HUD banner).

## 2. Exotic & Raid Signature Payloads

- **Mode-Swap Exotics (`Hold [R]`):**
  - `izanagis_burden`: Compresses `2–4` Special rounds into `1` **Honed Edge** round (`2.0x / 2.75x / 3.5x`).
  - `vex_mythoclast`: Swaps between `360 RPM` Solar Auto and `800 ms` charged `3.25x` Solar Linear Fusion beam.
  - `lord_of_wolves`: Toggles `10`-round *Release the Wolves* Solar burst.
- **Precision & Ammo-Refund Exotics:**
  - `whisper_of_the_worm`: 3 rapid crits trigger *White Nail*, refilling all `3` rounds from thin air without spending `HeavyAmmoComponent` reserves.
  - `crimson`: Kills heal `4.0 HP`; precision kills refill the `24`-round burst magazine.
  - `necrochasm`: Precision kills trigger a *Cursebringer* Soulfire blast, refill the `51`-round magazine, and activate `900 RPM` *Desperation*.
  - `cloudstrike`: Precision kills summon lightning; 3 rapid crits unleash an Arc storm.
- **Ordnance & Hazard Exotics:**
  - `gjallarhorn`: Impact blast (`4.5m`) spawns `4` seeking *Wolfpack Rounds* (`FrontierProjectile` mode `8`).
  - `witherhoard` & `jotunn`: Spawn lingering `FrontierHazard` Blight (`6s`) and Solar Napalm (`3s`) pools on block or entity impact.
  - `conditional_finality` & `tractor_cannon`: Split Stasis Freeze / Solar Ignition shells and Void Repulsor knockback + Weaken.
- **6-Socket Gunsmith Perks & `WeaponProgram` JSONs:**
  - Delegates to `WeaponPerkRegistry` (`Kill Clip`, `Rampage`, `Outlaw`, `Rapid Hit`, `Vorpal`, `Major Spec`, `Explosive Payload`) and `ProgramTraits` (`Outbreak` nanite seekers, `Graviton Lance` Void collapse, `Riskrunner` Arc Conductor, `Dead Man's Tale` Cranial Spike, `The Recluse` Master of Arms).
