# 01 — Sub-Tick State Machine, Two-Stage Reloads & Honed Edge Compression

**Packages:** `com.jax.destiny2mc.cleanroom.state`, `com.jax.destiny2mc.cleanroom.spec`

## 1. Millisecond Cadence Scheduling (`CleanroomClock`)

Fire cadence is governed by monotonic wall-clock milliseconds rather than quantized 20 Hz server ticks:

$$\Delta t_{\text{shot}} = \operatorname{round}\!\left(\frac{60\,000}{\text{RPM}}\right)\text{ ms}$$

- `CleanroomServerEngine.handleShootIntent` validates relative client shot timestamps (`clientRelMs`) against `ShooterRuntimeState.baseClockMs` within $\pm 2500\text{ ms} + 2\cdot\text{serverTickMs}$ and a `5 ms` jitter margin.

## 2. Two-Stage Reload State Machine (`ReloadPhase`)

Every magazine reload separates into two deterministic windows:
1. **`TACTICAL_FEEDING` / `EMPTY_FEEDING` ($0 \le t < t_{\text{feed}}$):** Sprinting is suppressed; hotbar swapping cancels the reload cleanly without refilling rounds.
2. **Ammo Commit ($t = t_{\text{feed}} \approx 0.76 \cdot t_{\text{finish}}$):** Transfers reserve rounds into `GunStateComponent`.
3. **`TACTICAL_FINISHING` / `EMPTY_FINISHING` ($t_{\text{feed}} \le t < t_{\text{finish}}$):** Completes bolt/handle recovery while preserving the newly committed magazine if swapped.

## 3. Bolt Mechanisms & Semi-Auto Sniper Parity

| Mode | Archetypes | Behavior |
| :--- | :--- | :--- |
| `OPEN_BOLT` | Fusion Rifles, Trace/Microwave/Flame Beams, Rocket Launchers, Combat Bows, High-Cap LMGs (`mag >= 55`), Capacitor weapons | Feeds directly from battery/magazine |
| `CLOSED_BOLT` | **All Destiny Snipers** (`izanagis_burden`, `whisper_of_the_worm`, `cloudstrike`, `darci`, `praedyths_revenge`, `wire_rifle`), Auto/Pulse/Scout Rifles, Hand Cannons, SMGs, Sidearms, Shotguns | Fires semi-automatically at RPM cadence while remaining smoothly in scope (`exitAdsOnBolt = false`); tracks chambered round for tactical vs. empty reloads |
| `MANUAL_ACTION` | Optional clean-room primitive (unused by default Destiny/Tenno snipers) | Supports explicit `boltFeedMs -> boltActionMs` re-chambering if assigned |

## 4. Izanagi's Burden — Hold `[R]` Honed Edge (`tryLoadIzanagiHonedEdge`)

Holding `[R]` (`>= 10` ticks -> `RELOAD_HOLD_ALT`) while wielding `izanagis_burden` (`perkId == 5`):
- Compresses `2`, `3`, or `4` total rounds (`magazineAmmo + reserveAmmo`, pulling a Special Ammo brick if needed) into `1` chambered round (`magazineAmmo = 1`, `altModeFlag = 2..4`) over a `22`-tick (`1100 ms`) chambering cycle with metallic beacon/anvil cues.
- Lights up `SniperScopeOverlay` in gold (`HONED EDGE x2..x4`) and updates the HUD mode readout.
- Multiplies the next fired shot's ballistic damage by **`2.0x` (`x2`), `2.75x` (`x3`), or `3.5x` (`x4`)**, emits a golden `EffectProfile.RESONANCE` shockwave ring + sonic boom, and resets `altModeFlag = 0`. Tap `[R]` is guarded from accidentally overwriting an active Honed Edge round.
