# 04 — Optional `experimental/scope-rails` Branch Activation Plan

Per the **Attachment Scope Lock**, neither `experimental/tacz-cleanroom` nor `experimental/arsenal-mechanics` builds full rail trees (no muzzles, grips, stocks, lasers, or extended magazines). Only the decoupled **`OpticMountSlot`** (`com.jax.destiny2mc.cleanroom.optic`) is wired and dormant (`CleanroomConfig.ENABLE_OPTIC_MOUNT_SLOT = false`).

## Git + Hook Activation Steps (If Spinning Off Scope-Only Rails Later)

```bash
# Branch off experimental/arsenal-mechanics (or experimental/tacz-cleanroom for pure baseline)
git checkout -b experimental/scope-rails experimental/arsenal-mechanics
```

1. **Enable the Optic Slot Flag:** Set `CleanroomConfig.setOpticMountEnabled(true)` (or launch with JVM flag `-Ddestiny2mc.cleanroom.opticSlot=true`).
2. **Attach Scope Data via `OpticMountSlot.copyWithOptic`:**
   ```java
   OpticMountData holoSight = new OpticMountData(
       ResourceLocation.fromNamespaceAndPath("destiny2mc", "holo_reflex_1_5x"),
       0.0f, -0.028f, 0.04f, // X/Y/Z eye-relief mount offsets
       1.5f,                 // Optical world magnification
       54.0f,                // Dedicated viewmodel Hand FOV
       0
   );
   ItemStack updated = OpticMountSlot.copyWithOptic(gunStack, holoSight);
   ```
3. **Zero Engine Changes Required:** `FirstPersonGunRenderer` and `CleanroomClientController.applyCleanroomViewportFov` already read `OpticMountSlot.resolve(stack)` when `isOpticMountEnabled()` is `true`, automatically applying the scope's eye-box translation and Dual-Pass tangent zoom while preserving Destiny 6-socket perks and Warframe `WeaponMod` cards untouched.
