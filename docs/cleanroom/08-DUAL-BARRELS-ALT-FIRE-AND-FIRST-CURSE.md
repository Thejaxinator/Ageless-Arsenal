# 08 — Tenno `[G]` Alt-Fire Rules, Dual-Barrel Trail Alignment & *The First Curse*

## 1. Tenno `[G]` Alt-Fire Cadence & Ammo Contract
- **`Cedo` & `Cedo Prime` (`Family.CEDO` — Glaive Shotgun):**
  - Launches the ricocheting elemental Glaive at **zero (`0`) ammo cost** (`take up none`).
  - Enforces a strict **`2500 ms` (`50`-tick / `rateFactor`) cooldown** on both client (`CleanroomClientController.nextTennoAltWallMs`) and server (`TennoBallistics.Trigger.nextDisc`) so `[G]` cannot be spammed.
- **`Bubonico` & `Coda Bubonico` (`Family.BUBONICO` — Infested Shotgun):**
  - Fires **full-auto** while `[G]` is held (`250 ms` / `5`-tick interval scaled by `rateFactor`).
  - Consumes **`9` battery rounds upfront** per 3-bomb viral burst (`take up more ammo`), latching a single dry-fire click once battery drops below `9`.

## 2. Symmetrical Dual-Wield Barrel Trail Alignment (`1P` & `3P`)
- `CleanroomGunProfile.dualWield` marks `twin_grakatas`, `aksondol`, `cantare`, and `first_and_last`.
- **Server (`CleanroomBallistics.emitRound`):**
  - `TWIN_PARALLEL` (`twin_grakatas`) spawns pellet `0` from the Right Barrel (`+barrelSpread`) and pellet `1` from the Left Barrel (`-barrelSpread`) symmetrically around the eye axis.
  - Alternating dual weapons (`aksondol`, `cantare`, `first_and_last`) flip `ShooterRuntimeState.dualBarrelSide` every shot between `+barrelSpread` and `-barrelSpread`.
- **Client 1P (`WorldEffects.render`):** Projects each near-camera trace onto `camRight` to detect whether the shot originated from the left or right barrel and snaps the 1P trace start to `±lerp(adsX, 0.31, 0.20)` so trails exit both physical barrels cleanly.

## 3. *The First Curse* (`the_first_curse`) & Dual-Wield *The Last Word & The First Curse* (`first_and_last`)
- **Assets & Models:** `the_first_curse.png` and `the_first_curse_finish.png` re-palette *The Last Word*'s warm brass/gold filigree and walnut grip into brushed platinum/silver and sleek obsidian; `models/item/first_and_last.json` pairs both gold and silver revolvers in the inventory icon, while `FirstPersonGunRenderer` and `ThirdPersonGunRenderer` + `TennoTwinLayer` render *The Last Word* in the main hand and *The First Curse* in the off-hand.
- **Crafting Recipes:**
  - `data/destiny2mc/recipe/the_first_curse.json` (Shaped Crafting Table) & `data/destiny2mc/recipe/gunsmith/the_first_curse.json` (Gunsmith Workbench).
  - `data/destiny2mc/recipe/first_and_last.json` (Shapeless Crafting Table: `the_last_word` + `the_first_curse` + `plundered_ether_alloy`) & `data/destiny2mc/recipe/gunsmith/first_and_last.json` (Gunsmith Workbench).
