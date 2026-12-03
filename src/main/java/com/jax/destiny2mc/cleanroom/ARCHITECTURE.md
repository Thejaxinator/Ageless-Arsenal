# `com.jax.destiny2mc.cleanroom` Package Map

Quick orientation guide for developers navigating the clean-room weapon engine source tree (full deep-dives live in [`docs/cleanroom/README.md`](../../../../../../../docs/cleanroom/README.md)):

- **`api/WeaponCombatHook.java`** — Service-provider hook between Phase 2 (`NOOP` neutral kinetic mechanics) and Phase 3 (`experimental/arsenal-mechanics` elemental damage, perks, Warframe status procs, and 3-tier ammo).
- **`component/`** — `CleanroomRegistries` (`GUN_STATE`, `OPTIC_MOUNT`, `KINETIC_BULLET`), immutable `GunStateComponent` (`Codec` + `StreamCodec`), and `GunStateAccess` (`stack.copy()` mutation helpers).
- **`config/CleanroomConfig.java`** — Dedicated-server-safe timing/audio constants and the dormant `ENABLE_OPTIC_MOUNT_SLOT` flag (`false` by default).
- **`optic/`** — `OpticMountSlot` interface (implemented by `DestinyGunItem` and `TennoGunItem`) and `OpticMountData` record.
- **`spec/`** — Pure-common mechanical descriptors (`FireMechanism`, `BoltMechanism`, `FeedMechanism`, `SpreadStance`, `ShotPattern`, `RecoilEnvelope`, `CleanroomGunProfile`) and `CleanroomProfileResolver` mapping all 70 Destiny + 27 Tenno weapons.
- **`state/`** — `CleanroomClock`, `ReloadPhase` (`TACTICAL_FEEDING`/`FINISHING`, `EMPTY_FEEDING`/`FINISHING`), `ShooterRuntimeState`, `SubTickSalvoScheduler`, and authoritative `CleanroomServerEngine`.
- **`ballistics/`** — 20-tick `LagCompHitboxTracker` ring buffer, swept ray-AABB `CleanroomBulletEntity`, and `CleanroomBallistics` stance/bloom/pattern emitter.
- **`network/`** — `CleanroomPayloads` (`CustomPacketPayload` + `StreamCodec` on `cleanroom-1` with `IPayloadContext#enqueueWork`) and side-safe `CleanroomClientBridge`.
- **`client/`** (`Dist.CLIENT` isolated) — `CleanroomClientController`, `CleanroomBulletRenderer`, `gunfeel/CubicRecoilSpline`, `gunfeel/AdsChannelCurve`, and 4-layer `sound/CleanroomSoundEngine`.
