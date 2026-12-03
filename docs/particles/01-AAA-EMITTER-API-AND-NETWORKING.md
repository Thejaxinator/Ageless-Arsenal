# 01 — AAA Emitter API, Spaces & Side-Isolated Networking

## Fluent Emitter Descriptor (`ParticleEmitterInfo`)

`com.jax.destiny2mc.ageless.fx.api.ParticleEmitterInfo` mirrors the builder ergonomics and compact bitflag wire serialization of [ChloePrime/AAAParticles](https://github.com/ChloePrime/AAAParticles)'s `ParticleEmitterInfo`, extended with ray endpoint deltas and `EffectProfile` 3-tone ramps:

- `ParticleEmitterInfo.create(effek)` — Creates an anonymous one-shot emitter (`ONESHOTS` ring buffer).
- `ParticleEmitterInfo.create(effek, emitterName)` — Creates or updates a **Named Emitter** (`NAMED` map) that refreshes smoothly in place without restarting animation phase.
- `.profile(EffectProfile)` — Selects any of the 18 paracausal, faction, or Warframe combined elemental ramps (`KINETIC`, `SOLAR`, `ARC`, `VOID`, `STASIS`, `STRAND`, `TAKEN`, `SOULFIRE`, `RESONANCE`, `ETHER`, `DARK_ETHER`, `NANITE`, `VIRAL`, `CORROSIVE`, `RADIATION`, `MAGNETIC`, `BLAST`, `GAS`).
- `.space(EmitterSpace)` — Targets `WORLD`, `FIRST_PERSON_MAINHAND`, or `FIRST_PERSON_OFFHAND`.
- `.position(Vec3)` & `.endpoint(Vec3)` — Encodes `endpoint` over the wire as `(float dx, float dy, float dz)` relative to `start` (clamped to `512` blocks) so sub-block beam accuracy holds even near the world border.
- `.bindOnEntity(Entity)` / `.entitySpaceRelativePosition(rx, ry, rz)` / `.useEntityHeadSpace(true)` — Tracks live interpolated entity body or view-head coordinates each render frame via a weak entity reference.
- `.parameter(index, value)` & `.trigger(id)` — Supplies `DynamicParameter` overrides (`PARAM_RADIUS = 0`, `PARAM_INTENSITY = 1`, `PARAM_DURATION_SCALE = 2`, `PARAM_WIDTH_SCALE = 3`) or stage triggers (`1 = immediate stop`).

## Logical-Side Dispatch (`AgelessParticleLevel` & `FxClientBridge`)

- **`AgelessParticleLevel.addParticle(level, maxDist, info)`**: On `ServerLevel`, computes closest-point distance along the segment `[start, endpoint]` for each player so spectators standing near a distant sniper impact still receive the beam packet (`EmitterSpawnPayload`, `destiny2mc:fx_emitter_spawn`).
- **Strict Dedicated-Server Bytecode Isolation (`FxClientBridge`)**: Common classes (`VoxelCue`, `VoxelEffects`, `ParticleEmitterInfo`, `AgelessParticleLevel`) never reference `WorldEffects`, `net.minecraft.client.*`, or `com.mojang.blaze3d.*`. All client payload lambdas enqueue onto the main thread (`ctx.enqueueWork(...)`) and call `FxClientBridge.sink()`, which remains a zero-op `NOOP` on dedicated servers and binds to `WorldEffects` on `Dist.CLIENT`.
- **Optional `AAAParticles` Native `.efkpkg` Drop-In (`AaaModCompat`)**: When `aaa_particles` is loaded in the runtime modpack *and* a resource pack provides `assets/destiny2mc/effeks/<name>.efkpkg` (or `.efkefc`), `AaaModCompat` delegates playback via cached reflection with zero compile-time or mandatory runtime dependency.
