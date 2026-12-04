# Phase 3 — `experimental/arsenal-mechanics` Documentation

This directory documents **Branch 2 (`experimental/arsenal-mechanics`)**, branched directly off the finalized `experimental/tacz-cleanroom` baseline. It integrates the complete **`current weapon system`** (Destiny paracausal elements, 6-socket Gunsmith perks, Exotic & Raid weapon payloads, *The First Curse* & Dual *Last Word / First Curse* traits, `WeaponProgram` JSONs, and Warframe `WeaponMod` combined elemental status procs) plus the strict **3-Tier Ammo Economy** (`Primary` / `Special` / `Heavy`) onto the clean-room weapon engine.

## Documentation Map

| File | Contents |
| :--- | :--- |
| [`01-THREE-TIER-AMMO-ECONOMY.md`](./01-THREE-TIER-AMMO-ECONOMY.md) | `AmmoTier` (`PRIMARY`, `SPECIAL`, `HEAVY`), `HeavyAmmoComponent` (`DataComponentType`), `PLAYER_HEAVY_POOL` (`AttachmentType`), purple `HeavyAmmoItem` bricks & drop rates, reload isolation, HUD readouts, and explicit `song_of_ir_yut` + `hive_boomer` Special Ammo lock |
| [`02-PARACAUSAL-AND-EXOTIC-COMBAT-HOOKS.md`](./02-PARACAUSAL-AND-EXOTIC-COMBAT-HOOKS.md) | `ArsenalCombatHook` architecture, *The First Curse* (`Dead Eye` + cylinder refill), *First & Last* (`Twin Tex Legends`), Exotic payloads (`Gjallarhorn`, `Whisper of the Worm`, `Vex Mythoclast`, `Necrochasm`, etc.), and 6-socket Gunsmith perks |
| [`03-WARFRAME-MODS-AND-STATUS-PIPELINE.md`](./03-WARFRAME-MODS-AND-STATUS-PIPELINE.md) | Warframe `WeaponMod` card socket order combinations (`Viral`, `Corrosive`, `Radiation`, `Magnetic`, `Blast`, `Gas`), multishot free-pellet scaling, and Tenno signature family hooks |
| [`04-OPTIONAL-SCOPE-RAILS-ACTIVATION.md`](./04-OPTIONAL-SCOPE-RAILS-ACTIVATION.md) | Exact Git commands and `OpticMountSlot` activation guide for spinning off `experimental/scope-rails` later without full rail bloat |
