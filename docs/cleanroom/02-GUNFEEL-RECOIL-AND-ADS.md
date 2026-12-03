# 02 — Spline Recoil, Split-Axis ADS, Dual-Pass FOV & ADS Walk Stabilization

**Packages:** `com.jax.destiny2mc.cleanroom.client.gunfeel`, `com.jax.destiny2mc.mixin`

## 1. ADS & Optical Scope Walk Stabilization (`GameRendererBobMixin` + `WeaponSwayController`)

Vanilla Minecraft's `GameRenderer#bobView` applies full-amplitude camera translation and `3° Z / 5° X` roll/pitch oscillation before `RenderHandEvent`, which otherwise shakes `3.6x–5.8x` sniper scopes across the screen while walking.

- **`GameRendererBobMixin` (`client` mixin):** Intercepts `GameRenderer#bobView` when holding any Cleanroom weapon and scales camera bob by:
  $$s_{\text{bob}} = \frac{0.28 \cdot (1 - 0.96\,\text{aim})}{\text{zoom}}$$
  reducing hip-fire double-bobbing to `28%` and collapsing camera bob inside `4x–5.8x` scopes to `< 0.3%`.
- **`WeaponSwayController` & `SniperScopeOverlay`:** Attenuates viewmodel walk stride by `1 - 0.96 * aim`, turn/strafe lag by `1 - 0.94 * aim`, and clamps 2D scope bezel parallax to `$[-2, +2]$ px` (`< 1 px` while walking) so scope reticles and telemetry stay crisp on the move.

## 2. Natural Cubic Spline Camera Recoil (`CubicRecoilSpline`)

4-knot ($0, 42, 145, 340\text{ ms}$) $C^2$-continuous natural cubic splines solved via the Thomas tridiagonal algorithm and applied as per-frame deltas (`sampleDelta`) in `ViewportEvent.ComputeCameraAngles`. Continuous beam weapons (`BEAM_CONTINUOUS`) bypass discrete shot kicks and maintain a smooth low-amplitude (`0.14`) tracking vibration.

## 3. Split-Axis ADS (`AdsChannelCurve`) & Dual-Pass FOV

- `AdsChannelCurve` sequences horizontal centering (`[0.00, 0.76]`), rotation (`[0.04, 0.84]`), vertical sight rise (`[0.10, 0.96]`), and eye-relief (`[0.16, 1.00]`).
- `applyCleanroomViewportFov` separates optical tangent World FOV magnification from compressed Hand FOV (`46°` snipers / `56°` sights), paired with MDV133 mouse sensitivity scaling (`MouseHandlerZoomMixin`).
