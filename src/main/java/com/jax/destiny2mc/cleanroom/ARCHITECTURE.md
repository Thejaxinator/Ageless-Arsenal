# `com.jax.destiny2mc.cleanroom` Package Map

Quick orientation guide for developers navigating the clean-room weapon engine source tree (full deep-dives live in [`docs/cleanroom/README.md`](../../../../../../../docs/cleanroom/README.md)):

- **`api/WeaponCombatHook.java`** — Service-provider hook between Phase 2 baseline mechanics and Phase 3 (`experimental/arsenal-mechanics` elemental damage, perks, Warframe status procs, and 3-tier ammo).
- **`component/`** — `CleanroomRegistries` (`GUN_STATE`, `OPTIC_MOUNT`, `KINETIC_BULLET`), immutable `GunStateComponent`, and `GunStateAccess` (`stack.copy()` helpers).
- **`config/CleanroomConfig.java`** — Timing/audio constants and dormant `ENABLE_OPTIC_MOUNT_SLOT` (`false` by default).
- **`optic/`** — `OpticMountSlot` interface and `OpticMountData` record.
- **`spec/`** — Mechanical descriptors (`FireMechanism`, `BoltMechanism`, `FeedMechanism`, `SpreadStance`, `ShotPattern`, `RecoilEnvelope`, `CleanroomGunProfile` including `explosionRadiusBlocks`/`splashDamageRatio`/`visualElement`) and `CleanroomProfileResolver`.
- **`state/`** — `CleanroomClock`, `ReloadPhase`, `ShooterRuntimeState`, `SubTickSalvoScheduler`, and `CleanroomServerEngine` (including Izanagi's Burden Hold-`[R]` Honed Edge compression).
- **`ballistics/`** — 20-tick `LagCompHitboxTracker`, swept + radial-explosive `CleanroomBulletEntity`, and `CleanroomBallistics` (including instantaneous continuous beam & Kuva Nukor chain solver).
- **`network/`** — `CleanroomPayloads` (`cleanroom-1` `CustomPacketPayload` + `StreamCodec` with `enqueueWork`) and side-safe `CleanroomClientBridge`.
- **`client/`** (`Dist.CLIENT` isolated) — `CleanroomClientController`, 3D ordnance `CleanroomBulletRenderer`, 60+ FPS volumetric `CleanroomBeamRenderer`, `gunfeel/CubicRecoilSpline`, `gunfeel/AdsChannelCurve`, and `sound/CleanroomSoundEngine` (paired with `mixin/GameRendererBobMixin` for ADS/scope walk stabilization).
