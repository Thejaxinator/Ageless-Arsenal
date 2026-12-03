package com.jax.destiny2mc.cleanroom.client;

import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBulletEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Lightweight client renderer for CleanroomBulletEntity.
 * World-space tracer beams are rendered via ServerBallisticsEngine#spawnTracerBeam / VoxelEffects.
 */
@OnlyIn(Dist.CLIENT)
public final class CleanroomBulletRenderer extends EntityRenderer<CleanroomBulletEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public CleanroomBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CleanroomBulletEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // Tracer geometry is emitted through VoxelEffects / particle beams; entity stays visually clean.
    }

    @Override
    public ResourceLocation getTextureLocation(CleanroomBulletEntity entity) {
        return TEXTURE;
    }
}
