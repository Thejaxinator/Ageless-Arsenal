# 03 — Kinetic Ballistics, Radial Explosives, Continuous Beams & Lag Compensation

**Packages:** `com.jax.destiny2mc.cleanroom.ballistics`, `com.jax.destiny2mc.cleanroom.client`

## 1. Swept Projectile Stepping & 20-Tick Lag Compensation

`CleanroomBulletEntity` sweeps block colliders and lag-compensated entity AABBs (`LagCompHitboxTracker`, rewound by `RTT / 2` up to `350 ms`) each tick with distance falloff, weak-point multipliers ($y \ge 0.72 h$), and `pierceLimit` penetration.

## 2. Radial Explosive Ordnance & Explosive Payload (`detonateExplosion`)

Every weapon with `explosionRadiusBlocks > 0` triggers a true radial AoE blast on **both entity impact and block/ground/wall impact**:

| Weapon Group | Blast Radius | Splash Ratio | In-Flight & Impact Presentation |
| :--- | :--- | :--- | :--- |
| Rocket Launchers (`gjallarhorn` `4.5m`, `two_tailed_fox` `3.6m x2`, archetype `7`) | `3.6 – 4.5 m` | `80 – 85%` | 3D glowing warhead (`CleanroomBulletRenderer`), smoke/flame wake, `EXPLOSION_EMITTER`, `VoxelCue` `BURST` + `RING`, radial knockback |
| Grenade / Siege / Spore Launchers (`witherhoard`, `hive_boomer`, `torid`, archetype `8`) | `2.8 – 3.2 m` | `75 – 80%` | Arcing 3D ordnance shell, `EXPLOSION` + elemental burst particles, `VoxelCue` `BURST` + `RING` |
| Explosive Fusions (`jotunn` `3.2m`, `telesto` `1.8m x7`) | `1.8 – 3.2 m` | `65 – 78%` | Glowing plasma shell + radial splash detonation |
| Explosive Payload Rounds (`sunshot`, `tarnished_mettle`, `fatebringer`, Gunsmith sockets `206` / `405`) | `2.4 m` | `45%` | High-velocity tracer + surface/target concussive splash (`VoxelCue` `BURST` + `RING`) |

Line-of-sight checks step `0.25 m` off the impact surface normal so ground and wall impacts reliably splash nearby enemies without leaking through solid walls, and every enemy hit in the blast radius emits `HitConfirmPayload` damage numbers and hit/kill markers.

## 3. True Continuous Energy Beams (`CleanroomBeamRenderer` + `emitContinuousBeam`)

`FireMechanism.BEAM_CONTINUOUS` (`nukor`, `kuva_nukor`, `coldheart`, `prometheus_lens`, `ignis`, `ignis_wraith`) never spawns discrete bullet entities or dashed kinetic stripes:
- **60–240 FPS Client Beam (`CleanroomBeamRenderer`):** Renders a frame-locked 3-layer volumetric beam (outer glow sheath, saturated plasma body, solid white-hot core, animated microwave helix, and contact hotspot) directly from the live weapon muzzle to the live crosshair hit point—plus live chain-beam tendrils to up to **2 nearby targets** on `kuva_nukor` and an expanding thermal cone on `ignis`.
- **Instantaneous Server Beam (`CleanroomBallistics.emitContinuousBeam`):** Resolves zero-travel-time ray/cone damage at weapon cadence, chains `kuva_nukor` across up to 2 nearby visible enemies (`65%` / `42%` damage), and broadcasts smooth elemental `VoxelCue` traces only to remote 3P observers.
