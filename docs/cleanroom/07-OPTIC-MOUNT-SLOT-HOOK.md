# 07 — Dormant `OpticMountSlot` Hook & Attachment Scope Lock

**Package:** `com.jax.destiny2mc.cleanroom.optic`

## 1. Attachment Scope Lock Compliance

Per architectural constraints:
- **Forbidden:** Full rail trees (muzzles, suppressors, vertical/angled grips, stocks, laser boxes, extended magazines).
- **Preserved Intact:**
  - `Ageless-Arsenal` Warframe `WeaponMod` / `ModCollection` / `ModBenchNetwork` (`destiny2mc:ageless_weapon_mods`).
  - `Ageless-Arsenal` Destiny 6-socket Gunsmith perks (`WeaponPerkRegistry`, `d2_pk0..d2_pk5`).
- **Allowed Dormant Hook:** `OpticMountSlot` + `OpticMountData` (`CleanroomRegistries.OPTIC_MOUNT`).

## 2. Default Dormant Behavior

`CleanroomConfig.ENABLE_OPTIC_MOUNT_SLOT` defaults to `false` (and checks `-Ddestiny2mc.cleanroom.opticSlot=true` only when explicitly opted in). While `false`:
1. `OpticMountSlot.resolve(stack)` returns `OpticMountData.NONE` in $O(1)$ without touching rendering or stats.
2. `FirstPersonGunRenderer` uses `SightFit.AXIS[index]` and `SightFit.ADS_Z[index]` verbatim.
3. `CleanroomClientController.applyCleanroomViewportFov` uses `CleanroomGunProfile.opticalMagnification()` and `SniperScopeOverlay`.

## 3. Future `experimental/scope-rails` Activation Contract

Both `DestinyGunItem` and `TennoGunItem` already implement `OpticMountSlot`, and both `FirstPersonGunRenderer` and `CleanroomClientController.applyCleanroomViewportFov` already query `OpticMountSlot.resolve(stack)`. Enabling scope-only rails on a future `experimental/scope-rails` branch requires only:
1. Setting `CleanroomConfig.setOpticMountEnabled(true)`.
2. Attaching `OpticMountData(opticId, offsetX, offsetY, offsetZ, magnification, adsModelFov, zoomIndex)` via `OpticMountSlot.copyWithOptic(stack, data)` in a single optic slot on the Gunsmith / Mod Bench UI.
