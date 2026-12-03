# 04 — Multi-Layered Audio Pipeline & Foley Synchronization

**Package:** `com.jax.destiny2mc.cleanroom.client.sound`

## 1. Four-Layer First-Person Acoustic Synthesis (`CleanroomSoundEngine.playFirstPersonFire`)

Rather than playing a single flat sound event per shot, `CleanroomSoundEngine` composites four distinct acoustic layers on the shooter's client (`SimpleSoundInstance`, `Attenuation.NONE` relative mix):

1. **Layer 1 — Close Muzzle Transient:** Archetype-specific crack/blast (`GunSoundEngine` sound family, slight ADS pitch focus).
2. **Layer 2 — Mechanical Receiver / Bolt Clack:** High-transient metallic action cycle (`block.iron_trapdoor.close` / `block.copper_bulb.turn_on`) scaled up during ADS (`0.18 + 0.10 * aimProgress`) when the shooter's cheek is against the stock.
3. **Layer 3 — Sub-Bass Thump:** Low-frequency chest punch on Hand Cannons, Shotguns, Snipers, Fusion/Linear Rifles, Rockets, and Grenade Launchers (`entity.warden.sonic_boom` / `entity.generic.explode` low-gain layer, suppressed when `profile.suppressed()`).
4. **Layer 4 — Distant Exterior Tail:** Echo reflection (`entity.firework_rocket.large_blast_far`) attenuated by overhead ceiling occlusion (`isIndoors(player)` checks sky light & vertical roof clearance, dropping exterior tail gain from `0.22` outdoors to `0.06` indoors).

## 2. Timestamp-Synced Reload & Bolt Foley (`stepReloadFoleyWindow`)

Reload Foley cues are triggered by normalized progress crossings $(p_{	ext{prev}}, p_{	ext{curr}}] \subset [0, 1]$ inside `RenderFrameEvent.Pre`, guaranteeing exact synchronization across every reload speed modifier and cancels cleanly via `SoundManager.stop(activeReloadOrChargeCue)` on hotbar swap or sprint cancel:

| Normalized Window | Reload Event | Acoustic Cue |
| :--- | :--- | :--- |
| $p = 0.04$ | Mag Release / Latch Open | Metallic latch click (`block.copper_trapdoor.open`) |
| $p = 0.24$ | Magazine Extraction | Crisp slide/pull Foley (`item.armor.equip_iron`) |
| $p = 0.64$ | Fresh Magazine Seating | Positive lock seating (`item.crossbow.loading_middle`) |
| $p = 0.76$ | Authoritative Ammo Commit | Server transfers reserve -> magazine (`ReloadPhase.FINISHING`) |
| $p = 0.88$ (Empty) / $0.90$ (Tac) | Bolt Release / Charging Handle | Heavy bolt slam on empty (`block.iron_door.close`) or light check (`item.crossbow.loading_end`) |

## 3. Dry-Fire Trigger Latch & Remote 3P Spatial Broadcast

- **Single-Click Dry-Fire Latch:** Pressing or holding trigger on `0` ready rounds (or an overheated cell) plays one crisp dry-fire striker click (`CleanroomSoundEngine.playDryFireOnce`) and latches `dryFireLatched = true` until the trigger is physically released (`!attackHeld`), preventing 20 Hz click spam on full-auto weapons.
- **Chunk-Tracked 3P Distance Attenuation:** `CleanroomServerEngine.broadcastGunCue` dispatches `RemoteGunCuePayload` only to other players tracking the shooter's chunk within `maxDist` (`80m` unsuppressed, `112m` Sniper/Rocket, `18m` suppressed such as `Vesper 77`). Remote clients attenuate volume quadratically by $(1 - d / d_{\max})^{1.35}$ and shift pitch down slightly beyond `28m` to simulate high-frequency air absorption.
