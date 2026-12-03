package com.jax.destiny2mc.ageless.fx.client;

import static com.jax.destiny2mc.ageless.fx.client.EffectNode.BillboardTrackNode;
import static com.jax.destiny2mc.ageless.fx.client.EffectNode.EmissionPattern;
import static com.jax.destiny2mc.ageless.fx.client.EffectNode.RibbonTrackNode;
import static com.jax.destiny2mc.ageless.fx.client.EffectNode.RingTrackNode;

import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

/**
 * Built-in and extensible registry of Ageless Arsenal hybrid Minecraft-sprite + AAA multi-track effects.
 */
@OnlyIn(Dist.CLIENT)
public final class EffectRegistry {
    private static final Map<ResourceLocation, EffectDefinition> REGISTRY = new ConcurrentHashMap<>();

    static {
        // 1. Kinetic Supersonic Tracer: dashed vapor ribbon + 4-frame muzzle star + impact spark cone
        register(new EffectDefinition(
                VoxelEffects.EFFEK_KINETIC_TRACER,
                6,
                false,
                List.of(
                        new RibbonTrackNode(0.026f, 0.42f, 1.65f, false, false),
                        new BillboardTrackNode(FxTextures.MUZZLE, EmissionPattern.ORIGIN_FLASH, 1, 0.0f, 0.65f, 0.13f, 1.35f, 0.0f, 0.0f, 0.0f, false, true, true, false),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.RAY_IMPACT_CONE, 5, 0.0f, 0.95f, 0.055f, 0.45f, 0.18f, 0.52f, 0.25f, true, true, false, false)
                )
        ));

        // 2. Elemental Hitscan / Bolt Trace: plasma/arc/strand ribbon + secondary filament + muzzle corona + path motes + impact micro-ring
        register(new EffectDefinition(
                VoxelEffects.EFFEK_ELEMENTAL_TRACE,
                8,
                false,
                List.of(
                        new RibbonTrackNode(0.048f, 0.55f, 1.35f, true, false),
                        new BillboardTrackNode(FxTextures.MUZZLE, EmissionPattern.ORIGIN_FLASH, 1, 0.0f, 0.70f, 0.17f, 1.45f, 0.0f, 0.0f, 0.0f, false, true, true, false),
                        new RingTrackNode(FxTextures.RING_SHOCKWAVE, false, false, true, 0.10f, 0.42f, 0.0f),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.PATH_MOTES, 7, 0.0f, 1.0f, 0.052f, 0.35f, 0.0f, 0.0f, 0.06f, false, true, true, false),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.RAY_IMPACT_CONE, 7, 0.0f, 1.0f, 0.068f, 0.40f, 0.22f, 0.68f, 0.22f, true, true, false, false)
                )
        ));

        // 3. Continuous Living Beam (Named Emitter for Kuva Nukor, Trace Rifles, Ignis, Vex Lasers)
        register(new EffectDefinition(
                VoxelEffects.EFFEK_CONTINUOUS_BEAM,
                5,
                true,
                List.of(
                        new RibbonTrackNode(0.062f, 0.78f, 1.15f, true, false),
                        new BillboardTrackNode(FxTextures.MUZZLE, EmissionPattern.ORIGIN_FLASH, 1, 0.0f, 1.0f, 0.19f, 1.15f, 0.0f, 0.0f, 0.0f, false, true, true, false),
                        new BillboardTrackNode(FxTextures.EXPLOSION, EmissionPattern.ENDPOINT_FLASH, 2, 0.0f, 1.0f, 0.22f, 1.30f, 0.0f, 0.0f, 0.0f, false, true, false, false),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.RAY_IMPACT_CONE, 6, 0.0f, 1.0f, 0.065f, 0.45f, 0.20f, 0.60f, 0.18f, true, true, true, false)
                )
        ));

        // 4. True-Radius Multi-Track Ordnance Explosion (Sunshot, Firefly, Gjallarhorn, Scorch Rockets, Shock Grenades, Abilities)
        register(new EffectDefinition(
                VoxelEffects.EFFEK_ORDNANCE_EXPLOSION,
                18,
                false,
                List.of(
                        // Blinding frame-0 impact star
                        new BillboardTrackNode(FxTextures.MUZZLE, EmissionPattern.ORIGIN_FLASH, 1, 0.0f, 0.32f, 0.48f, 1.85f, 0.0f, 0.0f, 0.0f, false, true, true, false),
                        // Primary ground shockwave expanding to exact blast radius + tilted gyroscopic shockwave
                        new RingTrackNode(FxTextures.RING_SHOCKWAVE, false, false, false, 0.18f, 1.0f, 0.08f),
                        new RingTrackNode(FxTextures.RING_SHOCKWAVE, false, true, false, 0.15f, 0.86f, 0.22f),
                        // Billowing Minecraft pixel-art fireball cluster
                        new BillboardTrackNode(FxTextures.EXPLOSION, EmissionPattern.SPHERE_BURST, 12, 0.0f, 0.88f, 0.34f, 1.45f, 0.18f, 0.72f, -0.18f, false, true, false, false),
                        // Lingering rising pixel smoke plume
                        new BillboardTrackNode(FxTextures.SMOKE, EmissionPattern.HEMISPHERE_PLUME, 8, 0.14f, 1.0f, 0.30f, 1.65f, 0.15f, 0.58f, -0.32f, false, false, false, false),
                        // High-speed directional spark streaks with gravity arc
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.SPHERE_BURST, 16, 0.0f, 0.82f, 0.085f, 0.40f, 0.45f, 1.08f, 0.55f, true, true, false, false),
                        // Crystalline / SIVA / Resonance shard debris (activates automatically for STASIS, NANITE, RESONANCE, SOULFIRE, CORROSIVE)
                        new BillboardTrackNode(FxTextures.SHARD, EmissionPattern.SPHERE_BURST, 10, 0.02f, 0.92f, 0.15f, 0.65f, 0.32f, 0.92f, 0.48f, false, true, false, true)
                )
        ));

        // 5. Tactical Faction / Ability Ring (Boss windups, Raid Armor pulses, Warframe Novas, Hazard fields)
        register(new EffectDefinition(
                VoxelEffects.EFFEK_TACTICAL_RING,
                12,
                false,
                List.of(
                        new RingTrackNode(FxTextures.RING_TELEGRAPH, true, false, false, 0.68f, 1.0f, 0.10f),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.RING_PERIMETER, 14, 0.0f, 1.0f, 0.095f, 0.50f, 0.0f, 0.0f, -0.25f, false, true, true, false),
                        new BillboardTrackNode(FxTextures.SHARD, EmissionPattern.RING_PERIMETER, 8, 0.0f, 0.95f, 0.12f, 0.75f, 0.0f, 0.0f, -0.18f, false, true, false, true)
                )
        ));

        // 6. Warp Blink Arrival (Squad spawns, Fallen/Taken/Bakris/Ash arrival)
        register(new EffectDefinition(
                VoxelEffects.EFFEK_WARP_BLINK_IN,
                18,
                false,
                List.of(
                        new RibbonTrackNode(0.085f, 0.65f, 1.25f, true, true),
                        new RingTrackNode(FxTextures.RING_SHOCKWAVE, false, false, false, 0.20f, 1.35f, 0.08f),
                        new BillboardTrackNode(FxTextures.RIFT, EmissionPattern.SPIRAL_VORTEX_IN, 14, 0.0f, 0.95f, 0.18f, 0.75f, 0.0f, 0.0f, 0.0f, false, true, false, false),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.SPIRAL_VORTEX_OUT, 10, 0.15f, 1.0f, 0.075f, 0.45f, 0.0f, 0.0f, 0.0f, true, true, true, false)
                )
        ));

        // 7. Warp Blink Departure
        register(new EffectDefinition(
                VoxelEffects.EFFEK_WARP_BLINK_OUT,
                16,
                false,
                List.of(
                        new RibbonTrackNode(0.070f, -0.65f, 1.25f, false, true),
                        new RingTrackNode(FxTextures.RING_TELEGRAPH, false, false, false, 1.15f, 0.25f, 0.08f),
                        new BillboardTrackNode(FxTextures.RIFT, EmissionPattern.SPIRAL_VORTEX_OUT, 12, 0.0f, 0.95f, 0.17f, 0.55f, 0.0f, 0.0f, 0.0f, false, true, false, false)
                )
        ));

        // 8. Persistent Miasma / Soulfire / Effigy Cloud
        register(new EffectDefinition(
                VoxelEffects.EFFEK_MIASMA_CLOUD,
                120,
                false,
                List.of(
                        new BillboardTrackNode(FxTextures.SMOKE, EmissionPattern.DRIFTING_CLOUD, 18, 0.0f, 1.0f, 0.34f, 1.15f, 0.0f, 0.0f, 0.0f, false, false, false, false),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.DRIFTING_CLOUD, 10, 0.0f, 1.0f, 0.085f, 0.85f, 0.0f, 0.0f, 0.0f, false, true, true, false),
                        new RingTrackNode(FxTextures.RING_TELEGRAPH, true, false, false, 0.96f, 1.02f, 0.08f)
                )
        ));

        // 9. First-Person Viewmodel Muzzle Corona (rendered in FIRST_PERSON_MAINHAND / OFFHAND space)
        register(new EffectDefinition(
                VoxelEffects.EFFEK_FPV_MUZZLE_FLASH,
                3,
                false,
                List.of(
                        new BillboardTrackNode(FxTextures.MUZZLE, EmissionPattern.ORIGIN_FLASH, 1, 0.0f, 1.0f, 0.135f, 1.35f, 0.0f, 0.0f, 0.0f, false, true, true, false),
                        new BillboardTrackNode(FxTextures.SPARK, EmissionPattern.RAY_IMPACT_CONE, 3, 0.0f, 0.90f, 0.038f, 0.45f, 0.06f, 0.18f, 0.0f, true, true, true, false)
                )
        ));
    }

    private EffectRegistry() {}

    public static void register(EffectDefinition definition) {
        REGISTRY.put(definition.id(), definition);
    }

    public static @Nullable EffectDefinition get(ResourceLocation id) {
        return REGISTRY.get(id);
    }
}
