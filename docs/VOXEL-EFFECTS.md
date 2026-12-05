# Ageless Arsenals visual effects

Ageless Arsenals pairs **Minecraft-styled `GL_NEAREST` pixel-art flipbook, ribbon, and shockwave atlases** (`assets/destiny2mc/textures/fx/*.png`) with an **`AAAParticles`-inspired multi-track emitter architecture** (`com.jax.destiny2mc.ageless.fx`). See `docs/particles/README.md` for full subsystem documentation.

## How an effect is drawn

1. **Authoritative Server Triggers**: The server finishes ray clipping, spawns or detonates a projectile, triggers an Exotic/perk AoE (`ServerBallisticsEngine#triggerAoE`), validates a teleport, or enters an attack phase. Visuals reflect accepted gameplay state and never raycast for damage.
2. **Compact Spatial & Named-Emitter Payloads**: Spatial cues (`destiny2mc:voxel_cue` and `destiny2mc:fx_emitter_spawn`) transmit dimension, effect definition/kind, `EffectProfile` 3-tone ramp, origin, relative float endpoint delta (preserving sub-block accuracy near the world border, capped at 512 blocks), radius/parameters, and deterministic seed to players within 96–128 blocks of the closest point along the segment.
3. **Side-Isolated Client Dispatch & Beam Coalescing**: Payloads enqueue onto the client main thread via `FxClientBridge` (zero client class references in common bytecode). Rapid-fire elemental beams (`Kuva Nukor`, `Ignis`, Trace Rifles) coalesce into `NamedEmitter` instances (`destiny2mc:continuous_beam`) that smoothly pursue barrel and impact endpoints across render frames without choppy per-tick resets.
4. **Dual-Pass `PARTICLES_TARGET` Rendering**: During `RenderLevelStageEvent.Stage.AFTER_PARTICLES` (and `RenderHandEvent` for 1P muzzle flashes), `FxRenderTypes.Batcher` renders crisp `GL_NEAREST` pixel-art sprites and camera-crossed ribbons in two passes—`TRANSLUCENT_TRANSPARENCY` shaded body (`shade -> color`) plus `ADDITIVE_TRANSPARENCY` emissive core (`core -> color`)—using `DefaultVertexFormat.PARTICLE` + `GameRenderer::getParticleShader` + `0xF000F0` fullbright lightmaps with `LEQUAL_DEPTH_TEST` and `COLOR_WRITE` for Vanilla, Sodium, and Iris compatibility.
5. **In-Flight Projectiles (`BoltMesh`)**: Replicated projectiles (`FrontierProjectile`, Telesto mines, Outbreak nanites, Scorch rockets, Shock grenades, Hive Soulfire bolts, Vex Slap bolts, Void Axiom bolts) draw animated pixel-art orb/shard billboards, orbiting elemental prongs, and camera-crossed plasma tail ribbons directly from their entity transforms.

## Profiles and palettes

| Profile | Appearance |
|---|---|
| `kinetic` | Supersonic dashed vapor ribbon, crisp 4-frame muzzle star, and directional impact sparks |
| `solar` | Amber-gold plasma core, billowing pixel fireball flipbooks, rising smoke plumes, and solar shockwaves |
| `arc` | Cyan-white jagged lightning ribbon filaments, crackling arc sparks, and shockwave rings |
| `void` | Violet singularity implosion pull, rotating 2-arm rift vortex sprites, and graviton rings |
| `stasis` | Cobalt-ice beams and faceted crystalline `flipbook_shard` shatter splinters |
| `strand` | Emerald double-helix braided weave ribbons and suspended thread motes |
| `taken` | Obsidian-charcoal core paired with pale blight-white corona rifts |
| `soulfire` | Hive necrotic jade flames, drifting miasma smoke clouds, and chitin/rune splinters |
| `resonance` | Pyramid amber-bronze beams, hex/tri-segmented telegraph rings, and geometric splinters |
| `ether` / `dark_ether` | Eliksni ether-cyan and Scorn corrupted violet-ether arcs and warp columns |
| `nanite` | Crimson-black SIVA core orbited by rotating red diamond `flipbook_shard` swarms |
| `viral` / `corrosive` / `radiation` / `magnetic` / `blast` / `gas` | Dedicated Warframe combined-elemental 3-tone ramps |
