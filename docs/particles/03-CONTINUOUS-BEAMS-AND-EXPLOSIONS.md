# 03 — Continuous Beams, True-Radius Explosions & Projectile Wakes

## Continuous Beam Coalescing (`EFFEK_CONTINUOUS_BEAM`)

Previously, rapid-fire beam weapons (`Kuva Nukor`, `Ignis`, Trace Rifles, Vex lasers) emitted independent `TRACE` prism bars every tick, looking like a burst of disconnected sticks.

`WorldEffects` solves this at two levels:
1. **Explicit Named Emitters (`VoxelEffects.beam(...)`)**: Weapon engines (including `WeaponREVAMP`'s `CleanroomBulletEntity` via the Cleanroom FX bridge) emit `EFFEK_CONTINUOUS_BEAM` with a per-shooter `ResourceLocation` key (`destiny2mc:beam_<entityId>`). Re-emitting updates `targetStart` and `targetEnd` while refreshing keep-alive ticks; `ParticleInstance` applies exponential sub-frame pursuit (`1 - exp(-dt * 1.85)`) so the beam sweeps smoothly at render framerate with continuous UV scrolling, muzzle flare, and dancing endpoint impact sparks.
2. **Automatic Legacy `TRACE` Coalescing**: Even on unmodified `main` callers (`TennoHits`, `WeaponVisuals`), `WorldEffects.tryMatchRapidBeam(...)` detects consecutive non-kinetic `TRACE` cues arriving within `3` ticks and `1.35m` origin distance and automatically upgrades them into a `NamedEmitter` continuous beam.

## True-Radius Multi-Track Explosions (`EFFEK_ORDNANCE_EXPLOSION`)

Every `BURST` cue and `VoxelEffects.explosion(...)` call executes a 7-track composition scaled directly to the gameplay `radius`:
1. Frame-0 additive pixel star flash (`flipbook_muzzle`).
2. Primary ground shockwave ring (`ring_shockwave`) expanding to `1.0 * radius` (with automatic 20-segment `ribbon_beam` perimeter detailing when `radius >= 2.6m` so large `4m..15m` blasts never pixelate coarsely).
3. Secondary tilted gyroscopic shockwave ring (`0.86 * radius`).
4. Spherical cluster of `flipbook_explosion` pixel fireballs (with Void/Taken/Magnetic brief inward implosion pull before outward detonation).
5. Rising hemisphere plume of `flipbook_smoke` pixel clouds.
6. Velocity-stretched `flipbook_spark` shrapnel streaks following parabolic gravity arcs.
7. Profile-filtered `flipbook_shard` crystalline/SIVA/Resonance/Soulfire splinters (`STASIS`, `NANITE`, `RESONANCE`, `SOULFIRE`, `CORROSIVE`).

### Restored Missing Explosion Hooks
- `TracerMixin#ageless$aoeExplosion`: Injects into `ServerBallisticsEngine#triggerAoE` so Exotic and perk AoE detonations (`Sunshot`, `Firefly`, `Dragonfly`, `Explosive Payload`, `Gjallarhorn`, `Ager's Scepter`) emit full true-radius ordnance explosions.
- `ScorchRocketCueMixin` & `ShockGrenadeCueMixin`: Inject into `ScorchRocketEntity#explodeScorch` (`SOLAR`, `3.6m`) and `ShockGrenadeEntity#detonateArcBurst` (`ARC`, `3.8m`).
