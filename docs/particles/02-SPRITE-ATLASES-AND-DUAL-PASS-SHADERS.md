# 02 — Pixel-Art Sprite Atlases & Dual-Pass Blaze3D Shaders

## Reproducible Pixel-Art Asset Pipeline (`tools/generate_particle_sprites.py`)

All 10 VFX textures in `src/main/resources/assets/destiny2mc/textures/fx/` are generated deterministically using pure-Python PNG encoding (no native C libraries required) and automatically baked on push/dispatch via `.github/workflows/generate-particle-sprites.yml`:

| Texture File | Dimensions | Layout & Visual Role |
| :--- | :--- | :--- |
| `flipbook_explosion.png` | `16x128` (`8` frames) | Crisp impact cross-star -> multi-lobe billowing pixel fireball (top-left lit) -> hollowing smoke ring -> dissipating embers |
| `flipbook_muzzle.png` | `16x64` (`4` frames) | 4-point muzzle/impact star -> blooming pixel corona -> open petal ring -> 8 trailing ember pixels |
| `flipbook_spark.png` | `16x96` (`6` frames) | Horizontal-axis elongated glint sprite designed for both spherical and velocity-stretched streaks |
| `flipbook_smoke.png` | `16x128` (`8` frames) | Clustered dithered Minecraft smoke & miasma puffs with progressive edge erosion |
| `flipbook_rift.png` | `16x96` (`6` frames) | 2-arm rotating vortex slash surrounding a dark singularity eye for Void, Taken, and squad warp-ins |
| `flipbook_shard.png` | `16x64` (`4` frames) | Faceted rhombic crystal / SIVA diamond / Resonance splinter with dark pixel outline and top-left specular facet |
| `projectile_orb.png` | `16x64` (`4` frames) | Pulsing plasma bolt / sticky fusion mine core |
| `ribbon_beam.png` | `32x64` (`4` V-bands) | Horizontally tileable `32x16` strips: `0` Kinetic dashed tracer, `1` Plasma/Solar/Void core, `2` Jagged Arc lightning, `3` Braided Strand/Nanite double-helix |
| `ring_shockwave.png` | `32x32` | Concentric stepped blast shockwave annulus with crisp leading edge and dithered inner wake |
| `ring_telegraph.png` | `32x32` | Segmented tactical chevron/rune ring for boss attack windups and hazard boundaries |

## Dual-Pass Rendering & Shaderpack Compatibility (`FxRenderTypes`)

- **Crisp Nearest-Neighbor Filtering**: Both `FxRenderTypes.translucent(tex)` and `FxRenderTypes.additive(tex)` bind `TextureStateShard(tex, blur = false, mipmap = false)` so pixel boundaries remain razor-sharp at every distance.
- **Sodium & Iris Native Compatibility**: Instead of custom GLSL core shaders that fail under shaderpacks, both passes use `DefaultVertexFormat.PARTICLE` + `GameRenderer::getParticleShader` + `LIGHTMAP` (`0xF000F0` fullbright) routed into `PARTICLES_TARGET` with `LEQUAL_DEPTH_TEST` and `COLOR_WRITE` (depth-tested against solid terrain without corrupting the depth buffer).
- **Two-Layer Contrast**:
  1. **Translucent Body Pass** (`TRANSLUCENT_TRANSPARENCY`, tinted `profile.color` -> `profile.shade`) anchors dark rims and smoke silhouettes against bright snow, sand, and daytime skies.
  2. **Additive Emissive Pass** (`ADDITIVE_TRANSPARENCY`, tinted `profile.core` -> `profile.color`) delivers hot glowing cores on beams, muzzle flashes, sparks, and explosions.
