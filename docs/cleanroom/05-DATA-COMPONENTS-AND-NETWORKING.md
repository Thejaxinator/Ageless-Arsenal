# 05 — NeoForge 1.21.1 `DataComponentType`, Networking & Side Isolation

**Packages:** `com.jax.destiny2mc.cleanroom.component`, `com.jax.destiny2mc.cleanroom.network`

## 1. Immutable `DataComponentType` Architecture (`CleanroomRegistries`)

All mutable runtime weapon state is stored in NeoForge 1.21.1 `DataComponentType` records registered via `DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, "destiny2mc")`:

- `destiny2mc:cleanroom_gun_state` (`GunStateComponent`):
  - Fields: `magazineAmmo`, `reserveAmmo`, `chambered`, `fireModeIndex`, `altModeFlag`, `heat`, `overheated`, `lastShotGameTick`, `reloadEndGameTick`, `reloadDurationTicks`.
  - Registered with both `.persistent(GunStateComponent.CODEC)` and `.networkSynchronized(GunStateComponent.STREAM_CODEC).cacheEncoding()`.
- `destiny2mc:optic_mount` (`OpticMountData`):
  - Dormant scope-only mount data (`opticId`, `mountOffsetX/Y/Z`, `magnification`, `adsModelFov`, `activeZoomIndex`).
- **Strict `stack.copy()` Discipline (`GunStateAccess`):**
  - `GunStateAccess.copyUpdated(stack, holder, mutator)` always clones via `stack.copy()` before mutating components.
  - `GunStateAccess.updateHeld(player, liveStack, mutator)` builds the component patch on a `liveStack.copy()` clone and applies `liveStack.applyComponents(copy.getComponentsPatch())`.
- **Zero 1.21.2+ APIs:** Item registration strictly uses 1.21.1 `new Item.Properties().stacksTo(1)...` without `Item.Properties#setId`.

## 2. `CustomPacketPayload` + `StreamCodec` Protocol (`cleanroom-1`)

Registered in `CleanroomPayloads.onRegisterPayloads(RegisterPayloadHandlersEvent)` without legacy Forge `SimpleChannel`:

| Direction | Payload ID | Fields | Thread & Validation Rules |
| :--- | :--- | :--- | :--- |
| Serverbound | `destiny2mc:cr_shoot_intent` | `clientRelMs`, `pitch`, `yaw`, `chargeProgress` | `ctx.enqueueWork`: finite float guard, clock drift window, draw/sprint/bolt/reload lockout, sub-tick RPM check, $\pm 35^\circ$ view-cone clamp |
| Serverbound | `destiny2mc:cr_reload_intent` | `mode` (`START`, `CANCEL`, `HOLD_ALT`) | `ctx.enqueueWork`: rejects full mag or capacitor feed; handles tap-reload vs. hold-`[R]` alt toggle |
| Serverbound | `destiny2mc:cr_aim_intent` | `aiming` | `ctx.enqueueWork`: updates server `aimProgress` target and suppresses sprinting |
| Serverbound | `destiny2mc:cr_bolt_intent` | `action` | `ctx.enqueueWork`: starts manual-action bolt cycle when unchambered |
| Clientbound | `destiny2mc:cr_clock_sync` | `serverEpochMs` | `ctx.enqueueWork` -> `CleanroomClientBridge.client().onClockSync(...)` |
| Clientbound | `destiny2mc:cr_remote_cue` | `shooterEntityId`, `cueType`, `weaponId`, `volume`, `pitch`, `maxDistanceBlocks` | `ctx.enqueueWork` -> `CleanroomClientBridge.client().onRemoteCue(...)` |
| Clientbound | `destiny2mc:cr_hit_confirm` | `damage`, `flags`, `hitX`, `hitY`, `hitZ` | `ctx.enqueueWork` -> `CleanroomClientBridge.client().onHitConfirm(...)` |

## 3. Physical-Client Side Isolation Guarantee (`./gradlew runServer`)

1. All client rendering, camera splines, FOV curves, and OpenAL sound instances live strictly inside `com.jax.destiny2mc.cleanroom.client.**` (`@OnlyIn(Dist.CLIENT)` / `@EventBusSubscriber(..., value = Dist.CLIENT)`).
2. Common network handlers in `CleanroomPayloads` and `ModBusEvents` talk solely to `CleanroomClientBridge` (a pure-Java interface defaulting to `NOOP` on dedicated servers and populated via `ClientModEvents.initCleanroomClient()` inside `if (FMLEnvironment.dist == Dist.CLIENT)`).
3. **Bug Fix Over Base Branch:** `ModBusEvents.java` previously instantiated `new ClientFeedbackPayloadHandler()` unconditionally, dragging `ClientWeaponState` (`net.minecraft.client.*`) onto dedicated servers. Routing `CombatFeedbackPayload` through `CleanroomClientBridge` resolves that crash completely.
