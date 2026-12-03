# 03 — Swept Kinetic Ballistics, Lag-Compensated Hitboxes & Hit Feedback

**Packages:** `com.jax.destiny2mc.cleanroom.ballistics`, `com.jax.destiny2mc.cleanroom.client`

## 1. Swept Projectile Stepping (`CleanroomBulletEntity`)

Every clean-room shot spawns one or more transient `CleanroomBulletEntity` instances (`noSave`, `noSummon`, `0.0625 x 0.0625` bounding box):

1. **Block Clip:** Each tick sweeps `ClipContext(startPos, endPos, COLLIDER, NONE, this)` to find the earliest solid block impact `clippedEnd`.
2. **Swept Entity Corridor:** Collects candidate `LivingEntity` targets inside `getBoundingBox().expandTowards(vel).inflate(1.25)` filtered by `CombatRules.canDamage`.
3. **Lag-Compensated Ray-AABB Test:** Rewinds each candidate's bounding box by half the shooter's current RTT (`shooter.connection.latency() / 2`, clamped to `350 ms`) via `LagCompHitboxTracker.resolveRewoundBox(...)` and runs `box.inflate(0.18).clip(startPos, clippedEnd)`.
4. **Penetration (`pierceLimit`):** Sorts all hit entities along the ray by `startPos.distanceToSqr(hitPoint)` and processes up to `pierceLimit` targets before terminating on solid block impact or max range.
5. **Velocity & Gravity Integration:**
   $$ec{v}_{t+1} = (1 - d)\,ec{v}_t - (0, g, 0)$$
   preserving existing `ServerBallisticsEngine.spawnTracerBeam` calls so `TracerMixin` (`destiny2mc.ageless_fx.mixins.json`) renders stylized voxel/beam tracers without breaking mixin injection targets.

## 2. 20-Tick Lag-Compensation Ring Buffer (`LagCompHitboxTracker`)

`LagCompHitboxTracker` subscribes to `EntityTickEvent.Post` on the server and records a zero-allocation `20`-slot circular array of `(gameTick, x, y, z, halfW, height)` per living entity. When a player with `120 ms` ping fires at a strafing Fallen Vandal or Hive Knight, the server interpolates the target's historical AABB `60 ms` (`1.2` ticks) earlier instead of rejecting valid crosshair hits.

## 3. Stance Spread & Dynamic Bloom (`CleanroomBallistics`)

Total shot dispersion combines stance spread (`STAND`, `MOVE`, `CROUCH`, `PRONE`, `AIM`, `AIRBORNE`) with sub-tick recovering dynamic bloom:

$$	ext{bloom}_{	ext{decayed}} = \max\!\left(0,\; 	ext{bloom}_{	ext{prev}} - rac{\Delta t_{	ext{ms}}}{50}\cdot(65 + 	ext{stability})ight)$$

ADS tightens dynamic bloom by `70%` (`lerp(aim, 1.0, 0.30)`). Multi-projectile weapons support five deterministic formations (`ShotPattern`): `SINGLE`, `DISK_CONE`, `HORIZONTAL_FAN`, `CENTERED_RING`, and `TWIN_PARALLEL`.

## 4. Headshot Zone & Hit-Confirmation Feedback

- **Headshot Criterion:** Any hit where $y_{	ext{hit}} - y_{	ext{entity}} \ge 0.72 \cdot h_{	ext{entity}}$ (or precision-only weak-point entities) applies `profile.headshotMultiplier()` and sets `FLAG_HEADSHOT` (`0x01`).
- **Kill Criterion:** Target health reaching $\le 0$ sets `FLAG_KILL` (`0x02`).
- **Client Hit-Marker (`HitConfirmPayload`):** Triggers a `300 ms` 4-tick diagonal reticle burst (`White` body hit, `Red #FF3B30` precision hit, `Gold #FFB830` outward-expanding kill burst) plus layered hit/kill confirmation audio.
