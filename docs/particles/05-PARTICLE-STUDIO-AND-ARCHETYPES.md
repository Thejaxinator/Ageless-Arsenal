# Ageless Arsenals v7 — Volumetric Styles, Dual-FOV Barrel Alignment & Tracers

## 1. Curated Visual Styles (`VolumetricMeshes` + `FxPresetSpec`)
- **Deep Volumetric (`0`, Global Default)**: Multi-shell 3D parallax inner cores, plasma mantles, geode hearts, 3-plane barriers, and dual eye-wall funnels.
- **Crisp Voxel (`1`, Physical Blades/Hammers/Shields)**: Assigned to `ABILITY_JAVELIN`, `ABILITY_CLEAVE_WAVE` (blades & Kullervo knives), `ABILITY_HOPLITE_PHALANX`, and `Aquablades` (`warhammer3D` + `throwingKnife3D`), while energy submodes (`Incinerator Snap`, `Thunderclap`, `Warcry`) use `Deep`.
- **Clean Tactical (`3`, Frost/Stasis Domes)**: Assigned to `ABILITY_SNOW_GLOBE` and `ABILITY_DUSKFIELD_DOME` for crisp 5m faceted ice domes and clear sightlines.

## 2. Dual-FOV 1P Barrel Alignment & Primary Tracers (`FirstPersonMuzzleTracker`)
- Extracts exact front-muzzle coordinates across all 99 `armory/<id>/{body,action,load}.json` models, captures `inv(entryBob) * gunPose`, and projects via `tan(worldFov/2) / tan(handFov/2)` with collinear hipfire convergence (`5.8°`/`4.8°` Destiny, `6.0°`/`5.6°`/`4.6°` Tenno) and fractional `birthTicks` zero-latency 1P prediction.
- Boosts `EffectProfile.KINETIC` (`0x9E5B1B -> 0xFFBE5C -> 0xFFF9E6`) and primary weapon archetypes (`LIGHT_RAPID`, `BURST_PULSE`, `PRECISION_CALIBER`).
- Disables `ParticleStudioScreen` (`K` keybind, `/agelessfx`, creative tab wand, disk overrides) while retaining `destiny2mc:fx_tuner_wand` for save safety.