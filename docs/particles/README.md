# Ageless Arsenals — Hybrid Sprite + AAA Multi-Track Particle Architecture

This subsystem replaces the legacy untextured `POSITION_COLOR` cuboid/bar renderer in `com.jax.destiny2mc.ageless.fx` with a **hybrid Minecraft pixel-art sprite + `ChloePrime/AAAParticles`-modeled multi-track emitter engine** targeting **Minecraft 1.21.1 / NeoForge 21.1.266 / Java 21**.

## Design Goals

1. **Minecraft-Authentic Pixel-Art Sprites (`GL_NEAREST`)**: Every billboard flipbook, scrolling beam ribbon, and ground/airborne shockwave ring is rendered from crisp 16x16 and 32x32 pixel-art atlases (`assets/destiny2mc/textures/fx/*.png`) generated reproducibly by `tools/generate_particle_sprites.py`.
2. **`AAAParticles`-Style Composed Multi-Track Emitters**: Modeled after [ChloePrime/AAAParticles](https://github.com/ChloePrime/AAAParticles) (`ParticleEmitterInfo`, `AgelessParticleLevel`, `EffectDefinition`, `EmitterSpace`, `DynamicParameter`, `Basis`), a single server cue spawns an entire multi-node visual graph—combining muzzle flashes, camera-crossed scrolling ribbons, shockwave rings, billowing explosion flipbooks, velocity-stretched sparks, and crystalline/rift debris.
3. **Dual-Pass Translucent + Additive Emissive Rendering**: Each sprite/ribbon renders a shaded `TRANSLUCENT_TRANSPARENCY` body (`profile.shade` -> `profile.color`) paired with an `ADDITIVE_TRANSPARENCY` hot core (`profile.color` -> `profile.core`) using `DefaultVertexFormat.PARTICLE` + `GameRenderer::getParticleShader` + `0xF000F0` fullbright lightmaps into `PARTICLES_TARGET` (`COLOR_WRITE`, `LEQUAL_DEPTH_TEST`), ensuring crisp contrast in daylight and full bloom compatibility with **Vanilla**, **Sodium 0.8.13**, and **Iris**.
4. **Named Continuous Beam Coalescing**: Rapid-fire beam weapons (`Kuva Nukor`, `Ignis`, `Coldheart`, `Prometheus Lens`, `Wavesplitter`) coalesce into persistent `NamedEmitter` instances (`destiny2mc:continuous_beam`) that smoothly track barrel and impact endpoints across render frames instead of spawning choppy independent bars.
5. **Zero-Conflict `WeaponREVAMP` Integration**: On `feat/aaa-sprite-particles` (branched cleanly off `main` at `31464d9`), **zero modified paths overlap** with `WeaponREVAMP` (`b3b8948`), allowing `git merge feat/aaa-sprite-particles` to complete with 0 conflicts—plus an optional Cleanroom FX bridge patch (`0002-weapon-revamp-cleanroom-fx-bridge.patch`) that wires `CleanroomBulletEntity` and `CleanroomClientController` directly into elemental beams, explosions, and 1P `AdsChannelCurve` muzzle anchors.

## Documentation Map

- `01-AAA-EMITTER-API-AND-NETWORKING.md` — `ParticleEmitterInfo`, `AgelessParticleLevel`, `EmitterSpace`, `MuzzleAnchorHook`, side-isolated `FxClientBridge`, and optional `AaaModCompat` `.efkpkg` drop-in support.
- `02-SPRITE-ATLASES-AND-DUAL-PASS-SHADERS.md` — Pixel-art sprite atlas specifications, luminance-ramp tinting, `FxRenderTypes` Blaze3D state shards, and CI texture baking.
- `03-CONTINUOUS-BEAMS-AND-EXPLOSIONS.md` — Continuous beam coalescing math, true-radius ordnance explosions, projectile orb/ribbon wakes (`BoltMesh`), and `TracerMixin` / `ScorchRocketCueMixin` / `ShockGrenadeCueMixin`.
- `04-WEAPON-REVAMP-INTEGRATION-GUIDE.md` — Assisted one-step merge & Cleanroom FX bridge workflow for `WeaponREVAMP`.
