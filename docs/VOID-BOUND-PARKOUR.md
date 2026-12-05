# Void-Bound Parkour 2.0 (`com.jax.destiny2mc.tenno.parkour`)

Full Warframe Parkour 2.0 movement, collision, stamina, combat, and quaternion animation engine for **Ageless Arsenals** (`Minecraft 1.21.1 / NeoForge 21.1.266`). Unlocked and activated by equipping **Void-Bound Parkour** (`wf_tenno_parkour`) in either passive socket at the **Energy Binder**.

## 1. Controls & Input Disambiguation

| Move | Default Input | Rebind / Behavior Notes |
| :--- | :--- | :--- |
| **Bullet Jump** | `Crouch + Jump` (ground or 1x mid-air) | Launches along look vector (inverted floor-ricochet pitch when aiming downward) with a `3.0m` radial takeoff blast. Uses stamina (`0.5` = 2 consecutive jumps before recharge). |
| **Double Jump** | `Jump` mid-air | Preserves horizontal momentum with directional air steering (`+0.1`) and a 360° front flip. Recharges on ground or wall contact. |
| **Dodge Roll** | **Tap `Sprint` while moving** *(or Double-Tap `Sneak`)* | **Tap (`<= 220 ms`), never Hold, and only while moving** (`W/A/S/D` or horizontal speed `>= 0.08`). Holding `Sprint` (`> 220 ms`) sprints normally without rolling on release; tapping `Sprint` while standing still never rolls. Supports forward, back, and side rolls, 1x mid-air roll, **75% incoming damage reduction**, and **100% knockback immunity**. Independently rebindable via **`Void-Bound Dodge Roll (Unbound = Tap Sprint)`** (`key.destiny2mc.parkour_roll`) with zero red keybind conflicts in Controls. |
| **Slide** | `Crouch` while sprinting on ground | Shrinks player hitbox to **`0.6 x 0.9` (`0.7` eye height)** to slide cleanly through **1-block gaps**, steers smoothly (`12%/tick`), and bypasses vanilla sneak edge-clamping (`PlayerSlideMixin`) so sliding carries off ledges into a Jump Kick. |
| **Jump Kick** | Hold `Crouch` mid-air while moving | Counteracts vanilla air drag (`0.98` net horizontal retention), deals `4.0` melee damage + `0.8` directional knockback to enemies struck in flight, and transitions directly into a **Slide** if `Crouch` is held on landing. |
| **Aim Glide** | Hold `Right-Click (ADS)` mid-air | Slows descent to `-0.06` blocks/tick (`0.96` horizontal drag) for up to `60` ticks (`3.0s`), sharing its hang pool with Wall Latch. Rebindable via **`Void-Bound Aim Glide / Latch (Unbound = Right-Click)`** (`key.destiny2mc.parkour_aim`). |
| **Chained Wall Dash** | Hold `Jump` into/along a wall | Climbs vertically when facing into the wall (`dot > 0.866`) or runs horizontally in parabolic hops (`+0.15 -> -0.05` vertical arc) when angled. Holding `Jump` chains dashes indefinitely (`wall_dash_max_chain = 0`); pressing `Jump` launches a **Wall Jump** toward the crosshair. |
| **Wall Latch** | Hold `Right-Click (ADS)` against a wall | Sticks to vertical surfaces for up to `120` ticks (`6.0s`) and refreshes Bullet Jump, Double Jump, and mid-air Roll charges. |
| **Ledge Mantle** | Hold `Jump + Forward` against a ledge | Automatically grabs ledges up to `2.0` blocks above feet when current upward velocity wouldn't clear the lip, climbing smoothly onto the block (`Crouch` cancels; `Jump` Double Jumps out). |

## 2. Package Architecture & Dedicated-Server Safety

All common/server classes live in `com.jax.destiny2mc.tenno.parkour` with zero `net.minecraft.client.*` or `com.mojang.blaze3d.*` constant-pool references; client input, HUD, and rendering live under `com.jax.destiny2mc.tenno.parkour.client` (`@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)`):

- **`ParkourConfig`** — Registers `ageless_parkour-server.toml` (`ModConfig.Type.SERVER`) via `FMLConstructModEvent` with load-safe static getters so values never throw before config sync completes.
- **`ParkourData` & `ParkourPhysics`** — NeoForge `AttachmentType<ParkourData>` (`destiny2mc:parkour_data`), `EntityEvent.Size` (`0.6x0.9` slide hitbox), horizontal wall-normal collision probing, and `0.6..2.0m` mantle ledge sweeps.
- **`BulletJumpStamina` & `client/BulletJumpHud`** — `16x2 px` crosshair stamina gauge (`destiny2mc:bullet_jump_stamina`) rendered `15 px` below the reticle with cost dividers and a `6`-tick full-charge flash.
- **`ParkourNetwork` & `ParkourClientBridge`** — Registers `ManeuverPayload`, `StatePayload`, `RemoteManeuverPayload`, and `RemoteStatePayload` (protocol `"2"`, optional) alongside `WarframeCastPayload` (protocol `"1"`), routing client packet callbacks through `ParkourClientBridge` so dedicated servers never load client classes.
- **`ServerParkour` & `WarframeParkourEvents`** — Enforces the `wf_tenno_parkour` Energy Binder passive gate (auto-clearing state & hitbox on unequip), speed/stamina anti-cheat bounds, Bullet Jump radial blast, Jump Kick knockback/damage, Roll 75% DR + knockback cancellation, and first-landing fall protection, while keeping all 16 Warframe passive hooks (`WarframePassiveAbilities`) intact.
- **`mixin/PlayerSlideMixin` & `mixin/ServerFloatingGuardMixin` (`ageless.parkour.mixins.json`)** — Allows sliding off block edges while crouched and resets `ServerGamePacketListenerImpl#aboveGroundTickCount` while airborne parkour states (`AIM_GLIDE`, `WALL_LATCH`, `WALL_DASH`, `MANTLE`, `JUMP_KICK`) are active so survival servers never false-kick players for `"Flying is not enabled on this server"` during a 6-second Wall Latch.
- **`client/ParkourEffects` & `PlayerParkourPoseMixin`** — Combines `RenderPlayerEvent` JOML `Quaternionf` whole-body rotations (velocity-aligned corkscrew Bullet Jump spin, 360° Double/Wall Jump flips, tucked 360° directional Rolls, angled Wall Dash/Latch/Slide/Glide leans) with third-person limb posing while preserving first-person bare sleeves and `DestinyGunItem` / `TennoGunItem` two-handed rifle aim poses.
- **`GuardianJumpInput` Synergy** — `ClientParkour.willHandleMidAirJump` prevents `GuardianJumpInput` from sending a conflicting `JumpIntent` on mid-air jumps consumed by Void-Bound Parkour; once Void-Bound's air jump is spent, an additional airborne `Jump` press seamlessly triggers any co-equipped Paracausal jump passive (`Triple Jump`, `Strafe Lift`, `Burst Glide`).

## 3. Server Configuration Reference (`ageless_parkour-server.toml`)

| Section & Key | Default | Range | Description |
| :--- | :---: | :---: | :--- |
| `bullet_jump.bullet_jump_enabled` | `true` | bool | Enable Ground & Mid-Air Bullet Jump (`Crouch + Jump`). |
| `bullet_jump.launch_speed` | `1.4` | `0.5 – 4.0` | Launch speed along look vector. |
| `bullet_jump.min_vertical_speed` | `0.45` | `0.0 – 2.0` | Minimum upward launch velocity on flat/shallow angles. |
| `bullet_jump.blast_damage` | `2.0` | `0.0 – 100.0` | Radial blast damage within `3.0` blocks of takeoff (`0` disables). |
| `bullet_jump.bullet_jump_stamina_cost` | `0.5` | `0.0 – 1.0` | Stamina fraction spent per Bullet Jump (`0.5` = 2 jumps per bar; `0` disables stamina). |
| `bullet_jump.stamina_regen_delay` | `20` | `0 – 200` | Ticks before Bullet Jump stamina begins recharging (`20` = `1.0s`). |
| `bullet_jump.stamina_regen_ticks` | `60` | `1 – 1200` | Ticks to recharge stamina from `0.0` to `1.0` (`60` = `3.0s`). |
| `double_jump.double_jump_enabled` | `true` | bool | Enable mid-air Double Jump. |
| `double_jump.double_jump_speed` | `0.6` | `0.1 – 2.0` | Upward velocity set on Double Jump. |
| `slide.slide_enabled` | `true` | bool | Enable `0.6x0.9` 1-block gap Slide (`Crouch` while sprinting). |
| `slide.slide_speed` | `0.5` | `0.1 – 2.0` | Minimum initial horizontal speed on slide entry. |
| `slide.slide_friction` | `0.97` | `0.8 – 0.995` | Per-tick horizontal speed retention while sliding. |
| `jump_kick.jump_kick_enabled` | `true` | bool | Enable mid-air Jump Kick (`Crouch` mid-air while moving). |
| `jump_kick.jump_kick_damage` | `4.0` | `0.0 – 100.0` | Melee damage dealt per entity hit during a Jump Kick. |
| `roll.roll_enabled` | `true` | bool | Enable Dodge Roll (Tap Sprint/Roll while moving or Double-Tap Sneak). |
| `roll.roll_speed` | `0.7` | `0.1 – 2.0` | Initial horizontal Roll burst speed (tapers to `40%`). |
| `roll.roll_ticks` | `10` | `2 – 40` | Roll duration in ticks (`10` = `0.5s`). |
| `roll.roll_damage_reduction` | `0.75` | `0.0 – 1.0` | Incoming damage ignored during Roll (`0.75` = Warframe's `75%`). |
| `roll.roll_tap_max_ms` | `220` | `50 – 600` | Max press-to-release window (`ms`) for a Sprint/Roll tap vs Sprint hold. |
| `roll.double_tap_sneak_roll` | `true` | bool | Allow double-tapping Sneak (`<= 7` ticks) to also trigger Roll. |
| `aim_glide.aim_glide_enabled` | `true` | bool | Enable mid-air Aim Glide. |
| `aim_glide.glide_fall_speed` | `0.06` | `0.04 – 0.5` | Max downward fall speed during Aim Glide. |
| `aim_glide.glide_ticks` | `60` | `1 – 1200` | Full-bar Aim Glide duration in ticks (`60` = `3.0s`). |
| `wall_dash.wall_dash_enabled` | `true` | bool | Enable vertical & horizontal Chained Wall Dash. |
| `wall_dash.wall_dash_speed` | `0.4` | `0.1 – 2.0` | Climb/run speed along the wall. |
| `wall_dash.wall_dash_ticks` | `20` | `2 – 200` | Duration of one Wall Dash hop segment in ticks. |
| `wall_dash.wall_dash_max_chain` | `0` | `0 – 100` | Max chained dashes per wall contact (`0` = unlimited). |
| `wall_dash.wall_jump_speed` | `0.9` | `0.1 – 3.0` | Launch speed when jumping off a wall toward the crosshair. |
| `wall_latch.wall_latch_enabled` | `true` | bool | Enable Wall Latch (`Hold Aim` on wall). |
| `wall_latch.latch_ticks` | `120` | `1 – 2400` | Full-bar Wall Latch duration in ticks (`120` = `6.0s`). |
| `mantle.mantle_enabled` | `true` | bool | Enable automatic Ledge Mantle climb. |
| `mantle.mantle_reach` | `2.0` | `0.7 – 4.0` | Maximum ledge height above feet eligible for Mantle. |
| `landing.fall_damage_multiplier` | `0.0` | `0.0 – 1.0` | Fall damage multiplier on first landing after any maneuver (`0.0` = immune). |
