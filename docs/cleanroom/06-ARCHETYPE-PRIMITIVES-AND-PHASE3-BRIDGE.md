# 06 — Archetype Mechanical Primitives & Phase 3 (`experimental/arsenal-mechanics`) Bridge

**Packages:** `com.jax.destiny2mc.cleanroom.spec`, `com.jax.destiny2mc.cleanroom.api`

## 1. How Special Archetypes & Exotics Operate in Phase 2 (`experimental/tacz-cleanroom`)

To keep `experimental/tacz-cleanroom` a pure mechanical baseline without losing the physical feel of `Ageless-Arsenal`'s roster, `CleanroomProfileResolver` maps every weapon's **Mechanical Envelope** in Phase 2 while deferring **Paracausal Combat Payloads** to `WeaponCombatHook` in Phase 3:

| Archetype / Family | Phase 2 Mechanical Envelope (Active Now) | Phase 3 Paracausal Payload (`WeaponCombatHook`) |
| :--- | :--- | :--- |
| **Fusion Rifles** (`null_composure`, `cartisian_coordinate`, `plug_one_1`, `vex_mythoclast` alt, `telesto`, `jotunn`) | `FireMechanism.CHARGE_AUTO`: featherable `0.0 -> 1.0` charge spool (`500–1000 ms`) with linear decay (`0.08/tick`) instead of hard reset on brief trigger release, followed by a `7`-bolt sequential micro-salvo (`18 ms` spacing; `1` heavy bolt on `jotunn`) | Attach sticky Void proximity mines (`telesto`), tracking Solar napalm shells (`jotunn`), or Reservoir Burst (`null_composure`) |
| **Linear Fusion Rifles** (`sleeper_simulant`, `taipan_4fr`) | `FireMechanism.CHARGE_AUTO` (`600–1100 ms`), high-velocity penetrating slug (`pierceLimit = 3` on `sleeper_simulant`) | Dornroschen `5`-ray specular block ricochet + Solar/Void damage types |
| **Combat Bows** (`le_monarque`) | `FireMechanism.CHARGE_HOLD_RELEASE`: draw string shear animation synced to `chargeRatio()`, minimum `37.5%` release gate, velocity/damage scaling with draw | Perfect-draw (`14–26` tick window) Void poison AoE cloud |
| **Rotary Spin-Up** (`sweet_business`, `soma`, `soma_prime`) | `FireMechanism.SPINNER_AUTO`: continuous RPM ramp (`360 -> 900 RPM` on `sweet_business`; `200 -> 600 RPM` on `soma`) + barrel rotation synced to `ClientWeaponState.spinUp` | High-crit bleed/slash & ammo-pickup auto-refill perks |
| **Continuous Beams** (`coldheart`, `prometheus_lens`, `wavesplitter`, `ignis`, `nukor`) | `FireMechanism.BEAM_CONTINUOUS`: `600 RPM` (`100 ms`) sustained trace ticks with smooth tracking recoil | Exponential Ionic Trace ramp, Solar expanding heat field, Void harmonic oscillation, Microwave part inflation |
| **Capacitor Feeds** (`ice_breaker`, `bubonico`, `coda_bubonico`, JSON `CAPACITOR` programs) | `FeedMechanism.CAPACITOR`: manual `[R]` blocked, ammo brick consumption skipped, server `tickInventoryStack` regenerates rounds passively after `capacitorDelayMs` | Ignitions on precision kill (`ice_breaker`) & alt-fire 3-round Viral burst (`bubonico`) |
| **Tap vs. Hold `[R]`** (`izanagis_burden`, `lord_of_wolves`, `vex_mythoclast`) | Tap `[R]` (`< 10` ticks) runs two-stage reload; Hold `[R]` (`>= 10` ticks) emits `RELOAD_HOLD_ALT` and toggles `GunStateComponent.altModeFlag` + mechanical cue | Honed Edge `4x` mag compression (`izanagis_burden`), Release the Wolves `10`-round salvo (`lord_of_wolves`), Overcharge LFR swap (`vex_mythoclast`) |

## 2. Locked Ammo Tier Rules for Phase 3 (`experimental/arsenal-mechanics`)

When branching `experimental/arsenal-mechanics` off `experimental/tacz-cleanroom` in Phase 3:
- **Primary Ammo:** Consumes magazine rounds and runs full two-stage reloads, pulling from **infinite reserve** (`∞`).
- **Special Ammo:** Consumes magazine rounds and pulls from finite **Special Ammo** reserves/bricks.
  - **Locked User Rule:** **`song_of_ir_yut` (`[34]`, Song of Ir Yût) and `hive_boomer` (`[54]`, Hive Boomer) MUST NOT be classified as Heavy Weapons.** Both remain in the Special / non-Heavy pool (`DestinyHudRenderer.isHeavyWeapon` has already been updated on this branch so neither displays a Heavy strip).
- **Heavy Ammo:** Dedicated `HeavyAmmoDataComponent` / player attachment reserve pool, `HeavyAmmoBrickItem`, isolated reload rules, and purple HUD readout for true Heavy archetypes (Rocket Launchers `[46–48]`, `hammerhead`, `whisper_of_the_worm`, `darci`, `sleeper_simulant`, `taipan_4fr`, `tractor_cannon`).
