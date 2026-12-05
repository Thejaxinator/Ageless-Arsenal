# 04 — Assisted Integration Guide for `WeaponREVAMP`

`feat/aaa-sprite-particles` is branched off `main` (`31464d9`) with **strict file-level non-overlap** against `WeaponREVAMP` (`b3b8948`):

- Every file created or modified by the particle overhaul resides inside `src/main/java/com/jax/destiny2mc/ageless/fx/**`, `src/main/resources/destiny2mc.ageless_fx.mixins.json`, `src/main/resources/assets/destiny2mc/textures/fx/**`, `tools/generate_particle_sprites.py`, `.github/workflows/generate-particle-sprites.yml`, `docs/VOXEL-EFFECTS.md`, and `docs/particles/**`.
- Because `WeaponREVAMP` diverged prior to `main`'s Radiolaria fluid & workflow commits (`50b6a1c` / `31464d9`), use **`git cherry-pick feat/aaa-sprite-particles`** (or `git am 0001-feat-aaa-sprite-particles-main.patch`) rather than `git merge` so only the self-contained particle overhaul commit lands on `WeaponREVAMP` with **0 conflicts**.

## One-Step Assisted Bundle Workflow (`WeaponREVAMP`)

From the root of your `Ageless-Arsenal` repository, run the included assisted bundle script (`bundle-WeaponREVAMP/apply-to-WeaponREVAMP.ps1` on Windows PowerShell or `bundle-WeaponREVAMP/apply-to-WeaponREVAMP.sh` on Git Bash / Linux), or execute:

```bash
# 1. Create the standalone particle test branch off main
git checkout main
git checkout -B feat/aaa-sprite-particles
git am 0001-feat-aaa-sprite-particles-main.patch

# 2. Switch to WeaponREVAMP and cherry-pick the particle overhaul commit (0 conflicts)
git checkout WeaponREVAMP
git cherry-pick feat/aaa-sprite-particles

# 3. Apply the Cleanroom FX bridge commit wiring CleanroomBulletEntity & CleanroomClientController
git am bundle-WeaponREVAMP/0002-weapon-revamp-cleanroom-fx-bridge.patch

# 4. Build and verify the combined WeaponREVAMP + Hybrid Particle JAR
./gradlew assemble
```

## What `0002-weapon-revamp-cleanroom-fx-bridge.patch` Adds on `WeaponREVAMP`

1. **Elemental & Archetype-Accurate Cleanroom Tracers (`CleanroomBulletEntity`)**: Resolves the true `EffectProfile` from `DestinyGunItem.spec` (including Exotic signatures: `NANITE` for Outbreak Perfected, `TAKEN` for Witherhoard/Malfeasance/Whisper of the Worm, `SOULFIRE` for Thorn/Osteo Striga/Necrochasm) and `TennoGunItem.profile()` (`SOLAR` for Ignis, `ARC` for Kuva Nukor/Amprex/Fulmin, `STRAND` for Bubonico, `STASIS` for Glaxion/Aksondol) instead of hardcoded `0` (`KINETIC`).
2. **Native Cleanroom Continuous Beams**: Routes `FireMechanism.BEAM_CONTINUOUS` shots directly through `VoxelEffects.beam(...)` keyed to the shooter (`destiny2mc:cr_beam_<entityId>`) for smooth 60+ FPS tracking beams.
3. **Wall-Impact Spark Cues**: Emits compact elemental impact bursts on `CleanroomBulletEntity` block collisions.
4. **Cleanroom `AdsChannelCurve` Muzzle Anchor (`CleanroomClientController`)**: Registers `CleanroomClientController`'s sub-millisecond `AdsChannelCurve` interpolation directly into `MuzzleAnchorHook.Registry` during `initClient()`.
