# 06 — Archetype Mechanical Primitives & Phase 3 (`experimental/arsenal-mechanics`) Bridge

**Packages:** `com.jax.destiny2mc.cleanroom.spec`, `com.jax.destiny2mc.cleanroom.api`

## 1. Phase 2 Active Archetype Behaviors (`experimental/tacz-cleanroom`)

| Archetype / Exotic | Active Phase 2 Clean-Room Behavior | Phase 3 `WeaponCombatHook` Layer |
| :--- | :--- | :--- |
| **Snipers & Izanagi's Burden** | Semi-auto `CLOSED_BOLT` (no forced manual bolt click or un-scoping); Hold `[R]` on `izanagis_burden` compresses `2–4` rounds into `1` **Honed Edge** super-shot (`2.0x / 2.75x / 3.5x`) with gold scope readout | White Nail 3-crit mag refund (`whisper_of_the_worm`), Cloudstrike lightning storm, D.A.R.C.I. jolt |
| **Explosive Launchers & Payload Rounds** | True radial blast damage + knockback + 3D warhead mesh + `BURST`/`RING` shockwaves on `gjallarhorn`, `two_tailed_fox`, `witherhoard`, `hive_boomer`, `jotunn`, `telesto`, `torid`, `sunshot`, `fatebringer`, `tarnished_mettle`, and sockets `206`/`405` | Wolfpack seeker submunitions, lingering Blight/Solar hazard pools, Sun Blast chain ignitions |
| **Continuous Beams (`Nukor`, `Kuva Nukor`, Trace, `Ignis`)** | 60+ FPS frame-locked 3-layer volumetric beam (`CleanroomBeamRenderer`), sustained microwave/beacon hum, instantaneous server beam raycast, and `kuva_nukor` 2-target microwave chaining | Warframe Radiation/Heat/combined mod status stacks, Coldheart damage ramp, Prometheus Lens heat field |
| **Fusion Rifles, Linear Fusions & Bows** | Featherable charge decay (`0.08/tick`), `7`-bolt `18 ms` micro-salvos, LFR multi-target pierce, Bow draw-string shear + release scaling | Sticky proximity delay (`telesto`), Dornröschen wall ricochet (`sleeper_simulant`), Poison cloud (`le_monarque`) |
| **Capacitor & Spin-Up Weapons** | Passive battery regeneration (`ice_breaker`, `bubonico`), rotary RPM spool (`sweet_business`, `soma`), and synced `[G]` Tenno alt-fire (`cedo`, `bubonico`) | Precision-kill Solar ignition (`ice_breaker`) & full Warframe elemental mod procs |

## 2. Locked Ammo Tier Rules for Phase 3 (`experimental/arsenal-mechanics`)

- **Primary:** Magazine reloads pulling from **infinite reserve** (`∞`).
- **Special:** Magazine reloads pulling from finite **Special Ammo** reserves/bricks. **`song_of_ir_yut` (`[34]`) and `hive_boomer` (`[54]`) remain Special Ammo (NEVER Heavy).**
- **Heavy:** Dedicated `HeavyAmmo` reserve pool, pickup bricks, and purple HUD strip for Rocket Launchers and designated Heavy weapons.
