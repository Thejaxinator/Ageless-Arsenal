package com.jax.destiny2mc.cleanroom.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.client.VoxelMesh;
import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBulletEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Client renderer for CleanroomBulletEntity.
 * Renders a glowing 3D energetic warhead/ordnance shell for explosive projectiles (rockets,
 * grenade/siege launchers, Jotunn, Telesto, Torid) while bullet tracers render via VoxelEffects.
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
        float blast = entity.getBlastRadius();
        if (blast < 1.6f) {
            return;
        }
        Vec3 vel = entity.getDeltaMovement();
        Vec3 dir = vel.lengthSqr() > 1.0e-4 ? vel.normalize() : new Vec3(0, 0, 1);
        EffectProfile fx = EffectProfile.fromElement(entity.getVisualElement() == 0 ? 1 : entity.getVisualElement());

        double len = blast >= 3.2f ? 0.42 : 0.26;
        double rad = blast >= 3.2f ? 0.085 : 0.062;
        Vec3 tail = dir.scale(-len * 0.65);
        Vec3 nose = dir.scale(len * 0.35);

        VoxelMesh mesh = new VoxelMesh(bufferSource.getBuffer(VoxelMesh.TYPE), poseStack.last().pose(), 16);
        mesh.bar(tail, nose, rad * 1.45, fx.color, 95);
        mesh.bar(tail.scale(0.6), nose, rad * 0.72, fx.core, 240);
        mesh.cube(nose, rad * 0.85, fx.core, 250);
    }

    @Override
    public ResourceLocation getTextureLocation(CleanroomBulletEntity entity) {
        return TEXTURE;
    }
}
