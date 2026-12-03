package com.jax.destiny2mc.ageless.fx.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Registry of crisp GL_NEAREST Minecraft-styled pixel-art VFX sprite sheets, ribbons, and rings
 * generated deterministically by tools/generate_particle_sprites.py.
 */
@OnlyIn(Dist.CLIENT)
public final class FxTextures {
    public record Flipbook(ResourceLocation texture, int frames) {}

    public static final Flipbook EXPLOSION = flipbook("textures/fx/flipbook_explosion.png", 8);
    public static final Flipbook MUZZLE = flipbook("textures/fx/flipbook_muzzle.png", 4);
    public static final Flipbook SPARK = flipbook("textures/fx/flipbook_spark.png", 6);
    public static final Flipbook SMOKE = flipbook("textures/fx/flipbook_smoke.png", 8);
    public static final Flipbook RIFT = flipbook("textures/fx/flipbook_rift.png", 6);
    public static final Flipbook SHARD = flipbook("textures/fx/flipbook_shard.png", 4);
    public static final Flipbook ORB = flipbook("textures/fx/projectile_orb.png", 4);

    public static final ResourceLocation RIBBON_BEAM =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/fx/ribbon_beam.png");
    public static final ResourceLocation RING_SHOCKWAVE =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/fx/ring_shockwave.png");
    public static final ResourceLocation RING_TELEGRAPH =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/fx/ring_telegraph.png");

    private FxTextures() {}

    private static Flipbook flipbook(String path, int frames) {
        return new Flipbook(ResourceLocation.fromNamespaceAndPath("destiny2mc", path), frames);
    }
}
