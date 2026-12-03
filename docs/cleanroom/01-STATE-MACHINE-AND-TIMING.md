# 01 — Sub-Tick State Machine & Two-Stage Reload Cadence

**Packages:** `com.jax.destiny2mc.cleanroom.state`, `com.jax.destiny2mc.cleanroom.spec`

## 1. Why Millisecond Scheduling Replaces Tick Counters

Minecraft's 20 Hz server tick (`50 ms` quantum) quantizes legacy tick-delay fire rates into coarse buckets (`1200`, `600`, `400`, `300`, `240` RPM). Under the clean-room engine, fire cadence is governed by monotonic wall-clock milliseconds (`CleanroomClock.nowMillis()`):

$$\Delta t_{	ext{shot}} = \operatorname{round}\!\left(rac{60\,000}{	ext{RPM}}ight)	ext{ ms}$$

- A `900 RPM` SMG (`the_recluse`, `riskrunner`, `oversoul_edict` burst) fires every `67 ms` instead of rounding to `50 ms` or `100 ms`.
- A `720 RPM` Auto Rifle (` sweet_business` mid-spool, `khvostov_7g_0x`) fires every `83 ms`.
- Server validation (`CleanroomServerEngine.handleShootIntent`) tracks each shooter's relative timestamp `clientRelMs` against `ShooterRuntimeState.baseClockMs`. If clock drift exceeds $\pm 2500	ext{ ms} + 2 \cdot 	ext{serverTickMs}$, the server re-anchors `baseClockMs`, emits `ClockSyncPayload`, and rejects the out-of-window shot. Within window, shots arriving within a `5 ms` jitter margin (`CleanroomConfig.COOLDOWN_JITTER_MARGIN_MS`) of `requiredIntervalMs` are accepted.

## 2. Two-Stage Reload State Machine (`ReloadPhase`)

Legacy reload code wrote a single `d2_rel_end` tick and refilled the magazine only at the final tick—or lost progress inconsistently on hotbar swap. `CleanroomServerEngine.tickTwoStageReload` separates every non-capacitor reload into two deterministic windows:

1. **Stage 1 — `TACTICAL_FEEDING` / `EMPTY_FEEDING` ($0 \le t < t_{	ext{feed}}$):**
   - Sprinting is suppressed (`player.setSprinting(false)`).
   - Hotbar swap or `RELOAD_CANCEL` aborts the reload cleanly **without** transferring rounds; the partially spent magazine remains untouched.
2. **Ammo Commit Boundary ($t = t_{	ext{feed}} pprox 0.76 \cdot t_{	ext{finish}}$):**
   - `commitReloadAmmo` executes once on the exact `FEEDING -> FINISHING` transition.
   - Closed-bolt tactical reloads (`chambered == true` or `magazineAmmo > 0`) retain chamber readiness; open-bolt weapons (`BoltMechanism.OPEN_BOLT`) load directly into the feed tray.
3. **Stage 2 — `TACTICAL_FINISHING` / `EMPTY_FINISHING` ($t_{	ext{feed}} \le t < t_{	ext{finish}}$):**
   - Bolt-release / handle-return animation completes while firing remains locked until $t_{	ext{finish}}$.
   - Swapping weapons during `FINISHING` preserves the newly loaded magazine because the physical magazine insertion already completed at $t_{	ext{feed}}$.

## 3. Bolt Mechanisms (`BoltMechanism`)

| Mode | Archetypes | Chamber Behavior |
| :--- | :--- | :--- |
| `OPEN_BOLT` | Fusion Rifles, Trace Rifles, Rocket Launchers, Bows, High-Cap LMGs (`mag >= 55`), Capacitor weapons | Fires directly from magazine; `chambered` flag unused |
| `CLOSED_BOLT` | Auto Rifles, Pulse Rifles, Scout Rifles, Hand Cannons, SMGs, Sidearms, Semi-Auto Shotguns/Snipers | Tracks `chambered` round; tactical vs. empty reload timings differ (`tacticalFinishMs = 0.82 * emptyFinishMs`) |
| `MANUAL_ACTION` | Low-RPM (`<= 95 RPM`) Bolt-Action Snipers & Pump/Lever Shotguns (`mag > 1`) | Shot sets `chambered = false`; next trigger press or bolt cycle runs `boltFeedMs` -> `boltActionMs` before re-chambering |

## 4. Sub-Tick Salvo & Burst Scheduler (`SubTickSalvoScheduler`)

Bursts (`3`-round / `4`-round Pulse Rifles, `Burston`, `Perigale`) and `7`-bolt Fusion Rifle micro-salvos (`salvoSpacingMs = 18 ms`) are queued on `SubTickSalvoScheduler` and drained smoothly across ticks, immediately aborting if the player dies, swaps hotbar slots, or enters `ReloadPhase.FEEDING`.

## 5. Sprint-to-Fire & Weapon Swap Draw Lockouts

- **Draw Lockout:** Changing `selected` hotbar slot or weapon `ResourceLocation` resets active salvos/reloads and enforces `drawMs` (`240 ms` Hand Cannons/Sidearms -> `460–480 ms` Snipers/Rockets/LMGs) before shots or reloads can begin.
- **Sprint-to-Fire:** Sprinting accumulates `sprintLockSeconds` up to `sprintRecoverySeconds` (`0.14 s – 0.20 s`), decaying back to `0` once sprinting stops (or when crouching/ADS cancels sprint).
