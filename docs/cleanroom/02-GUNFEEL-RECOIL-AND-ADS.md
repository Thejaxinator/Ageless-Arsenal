# 02 — Procedural + Spline Gunfeel, Split-Axis ADS & Dual-Pass FOV

**Packages:** `com.jax.destiny2mc.cleanroom.client.gunfeel`, `com.jax.destiny2mc.cleanroom.client`

## 1. Natural Cubic Spline Camera Recoil (`CubicRecoilSpline`)

Instead of applying an instantaneous step jump to `LocalPlayer.setXRot` on a 20 Hz tick, each fired shot constructs two monotonic-time natural cubic splines (`activePitchSpline` and `activeYawSpline`) from the weapon's `RecoilEnvelope`:

- **4-Knot Impulse + Settle Curve ($t \in [0, 340]	ext{ ms}$):**
  1. $t_0 = 0	ext{ ms}$: $0^\circ$ (shot origin)
  2. $t_1 = 42	ext{ ms}$: $+100\%$ peak upward pitch impulse (with $\pm 8\%$ per-shot variance and directional yaw tendency)
  3. $t_2 = 145	ext{ ms}$: $+58\%$ damped plateau
  4. $t_3 = 340	ext{ ms}$: $+26\%$ settled residual offset (requiring deliberate player pull-down while naturally recovering transient muzzle flip)
- **Tridiagonal Thomas Solver:** Solves $C^2$-continuous second derivatives $M_i$ with natural boundary conditions ($M_0 = M_{n-1} = 0$) in $O(n)$ stack-local arrays.
- **Render-Frame Delta Sampling:** `ViewportEvent.ComputeCameraAngles` calls `sampleDelta(elapsedMs)` every rendered frame, applying only `currVal - lastSampledValue` to `player.setXRot` / `player.setYRot`. If the player manually pulls the mouse down mid-burst, camera control never fights or snaps back past the player's correction.
- **ADS & Prone Damping:**
  - Optical zoom damping: $(1 - 	ext{aim}) + rac{	ext{aim}}{\min(\sqrt{	ext{zoom}}, 1.5)}$
  - Crawl (`Pose.SWIMMING` on dry ground): $	imes 0.52$ (`RecoilEnvelope.crawlMultiplier`)

## 2. Split-Axis ADS Interpolation (`AdsChannelCurve`)

Moving a first-person weapon along a single linear diagonal from hip to iron sights looks robotic. `AdsChannelCurve` evaluates decoupled windowed cubic Hermite (`smoothstep`) channels over `smoothedAimProgress`:

| Channel | Window $[w_0, w_1]$ | Physical Effect |
| :--- | :--- | :--- |
| `DEFAULT_X` | $[0.00, 0.76]$ | Weapon centers horizontally onto the eye plane **first** |
| `DEFAULT_ROT` | $[0.04, 0.84]$ | Cant/hip rotation unwinds into level sight alignment |
| `DEFAULT_Y` | $[0.10, 0.96]$ | Sight post rises smoothly into the reticle |
| `DEFAULT_Z` | $[0.16, 1.00]$ | Eye-relief settles backward toward the camera **last** |

## 3. Dual-Pass Optical Magnification (`applyCleanroomViewportFov`)

`ViewportEvent.ComputeFov` fires twice per frame in NeoForge 1.21.1:
1. **World Pass (`event.usedConfiguredFov() == true`):** Computes exact optical tangent FOV rather than linear FOV scaling:
   $$	ext{FOV}_{	ext{world}}(m) = 2 rctan\!\left(rac{	an(	ext{FOV}_0 / 2)}{1 + (m - 1)\cdot c_{	ext{world}}(a)}ight)$$
   smoothed through `WORLD_FOV_SMOOTHER` (`SpringDamper`).
2. **First-Person Hand Pass (`event.usedConfiguredFov() == false`):** Compresses viewmodel perspective independently toward `46°` (scoped snipers) or `56°` (iron/reflex sights) via `HAND_FOV_SMOOTHER` so high-magnification scopes (`3.6x – 5.8x`) never stretch or clip the gun mesh into the near plane.

## 4. MDV133 Mouse Sensitivity (`MouseHandlerZoomMixin`)

`MouseHandlerZoomMixin` reads `CleanroomClientController.smoothedAim()` (via `ClientWeaponState` / `TennoGunClient`) and scales `LocalPlayer.turn(DD)V` using Monitor Distance Vertical `133%` (`1.33` coefficient), matching muscle memory across `1.25x` iron sights and `5.8x` sniper optics.
