# Clean-Room Weapon Engine (`experimental/tacz-cleanroom`)

This directory documents the **Phase 2 (`experimental/tacz-cleanroom`)** clean-room NeoForge `21.1.266` / Minecraft `1.21.1` / Java `21` weapon engine inside `com.jax.destiny2mc.cleanroom`.

## Architectural Charter

1. **Zero Verbatim Code:** Every class in `com.jax.destiny2mc.cleanroom` is authored from scratch in `Ageless-Arsenal`'s own namespace. Only mathematical timing formulas, state-transition boundaries, cubic spline recoil envelopes, Dual-Pass FOV rules, lag-compensated hitbox math, and audio-layering behaviors were derived during the Phase 1 behavioral audit.
2. **Baseline Mechanical Parity First:** On `experimental/tacz-cleanroom`, all 70 `DestinyGunItem` weapons and all 27 `TennoGunItem` weapons execute through one unified sub-millisecond mechanical state machine and neutral kinetic/ballistic projectile pipeline (`CleanroomBulletEntity`). Paracausal perks, elemental damage types, status procs, and the 3-tier ammo economy (`Primary` / `Special` / `Heavy`) plug into `WeaponCombatHook` in **Phase 3 (`experimental/arsenal-mechanics`)**.
3. **Preserved `current weapon system` Assets & Mods:**
   - Warframe weapon mod cards (`WeaponMod`, `WeaponMods`, `ModCollection`, `ModBenchNetwork`) remain 100% intact.
   - Destiny 6-socket Gunsmith perks (`WeaponPerkRegistry`, `GunsmithScreen`, `GunsmithPerkSwapPayload`) remain 100% intact.
   - Dormant `OpticMountSlot` (`CleanroomRegistries.OPTIC_MOUNT`) is wired and disabled by default (`CleanroomConfig.ENABLE_OPTIC_MOUNT_SLOT = false`), upholding the strict **Attachment Scope Lock** (no muzzles, grips, stocks, lasers, or extended magazines).
4. **Dedicated-Server Isolation:** Zero `net.minecraft.client.*` classes are imported or referenced in common packages. The legacy dedicated-server classloading hazard in `ModBusEvents` (`new ClientFeedbackPayloadHandler()`) is eliminated via `CleanroomClientBridge`.

## Documentation Index

| Document | Scope |
| :--- | :--- |
| [`01-STATE-MACHINE-AND-TIMING.md`](./01-STATE-MACHINE-AND-TIMING.md) | Millisecond wall-clock validation, sub-tick RPM scheduling, featherable charge decay, bursts/7-bolt micro-salvos, two-stage reloads (`FEEDING` -> `FINISHING`), manual bolt cycling, sprint-to-fire lockouts |
| [`02-GUNFEEL-RECOIL-AND-ADS.md`](./02-GUNFEEL-RECOIL-AND-ADS.md) | `CubicRecoilSpline` (`C^2` natural cubic spline camera kick + recovery), split-axis `AdsChannelCurve`, Dual-Pass World vs. Hand tangent FOV magnification, MDV133 mouse sensitivity |
| [`03-BALLISTICS-AND-LAG-COMPENSATION.md`](./03-BALLISTICS-AND-LAG-COMPENSATION.md) | `CleanroomBulletEntity` swept ray-AABB stepping, 20-tick `LagCompHitboxTracker` ring buffer, stance spread + dynamic bloom recovery, headshot AABB zone, 300 ms expanding hit-marker |
| [`04-LAYERED-AUDIO-PIPELINE.md`](./04-LAYERED-AUDIO-PIPELINE.md) | 4-layer acoustic fire synthesis (close transient, mechanical action, bass punch, distant tail), normalized reload/bolt Foley cue windows, dry-fire latch, remote 3P chunk-tracked audio |
| [`05-DATA-COMPONENTS-AND-NETWORKING.md`](./05-DATA-COMPONENTS-AND-NETWORKING.md) | `DataComponentType<GunStateComponent>` (`stack.copy()` discipline), `CustomPacketPayload` + `StreamCodec` protocol (`cleanroom-1`), main-thread `enqueueWork` guards, side-isolation map |
| [`06-ARCHETYPE-PRIMITIVES-AND-PHASE3-BRIDGE.md`](./06-ARCHETYPE-PRIMITIVES-AND-PHASE3-BRIDGE.md) | How Fusion Rifles, Linear Fusions, Combat Bows, Spin-Up Gatlings, Trace Beams, Capacitor Feeds, and Tap-vs-Hold `[R]` work mechanically in Phase 2 vs. how `WeaponCombatHook` & 3-tier ammo (`song_of_ir_yut` and `hive_boomer` locked out of Heavy) layer onto Phase 3 |
| [`07-OPTIC-MOUNT-SLOT-HOOK.md`](./07-OPTIC-MOUNT-SLOT-HOOK.md) | Dormant `OpticMountSlot` + `OpticMountData` specification and future `experimental/scope-rails` activation contract |
