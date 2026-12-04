package com.jax.destiny2mc.cleanroom.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.client.FxRenderTypes;
import com.jax.destiny2mc.ageless.fx.client.FxTextures;
import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBulletEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class CleanroomBulletRenderer extends EntityRenderer<CleanroomBulletEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public CleanroomBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            CleanroomBulletEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        float blast = entity.getBlastRadius();
        if (blast < 1.6f) {
            return;
        }
        String wid = entity.getWeaponId() != null ? entity.getWeaponId().getPath() : "";
        EffectProfile fx = wid.contains("witherhoard") ? EffectProfile.TAKEN
                : (wid.contains("torid") ? EffectProfile.GAS
                : EffectProfile.fromElement(entity.getVisualElement() == 0 ? 1 : entity.getVisualElement()));

        Minecraft mc = Minecraft.getInstance();
        FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(
                bufferSource, poseStack.last().pose(), mc.gameRenderer.getMainCamera(), 32);

        Vec3 vel = entity.getDeltaMovement();
        Vec3 dir = vel.lengthSqr() > 1.0e-4 ? vel.normalize() : new Vec3(0, 0, 1);
        double time = (entity.tickCount + partialTick) * 0.5;
        double tailLen = blast >= 3.2f ? 1.85 : 1.15;
        double coreRad = blast >= 3.2f ? 0.19 : 0.14;
        float scroll = (float) (-time * 0.9);
        int orbFrame = ((entity.tickCount + entity.getId()) / 2) % FxTextures.ORB.frames();
        int smokeFrame = (entity.tickCount * 2) % FxTextures.SMOKE.frames();

        batcher.ribbonSegment(
                FxTextures.RIBBON_BEAM, false,
                dir.scale(-tailLen), Vec3.ZERO,
                0.022, coreRad * 0.72,
                scroll, scroll + 1.35f, fx.ribbonBand(),
                fx.shade, 45, fx.color, 235);
        batcher.ribbonSegment(
                FxTextures.RIBBON_BEAM, true,
                dir.scale(-tailLen * 0.82), Vec3.ZERO,
                0.014, coreRad * 0.48,
                scroll, scroll + 1.10f, fx.ribbonBand(),
                fx.color, 75, fx.core, 250);
        if (blast >= 2.8f) {
            batcher.flipbookBillboard(FxTextures.SMOKE, false, dir.scale(-tailLen * 0.45), 0.18, time * 0.35, smokeFrame, fx.shade, 185);
            batcher.flipbookBillboard(FxTextures.SPARK, true, dir.scale(-tailLen * 0.22), 0.13, -time, smokeFrame % 6, fx.core, 235);
        }
        batcher.flipbookBillboard(FxTextures.ORB, false, Vec3.ZERO, coreRad * 1.15, time * 0.4, orbFrame, fx == EffectProfile.TAKEN ? fx.shade : fx.color, 248);
        batcher.flipbookBillboard(FxTextures.ORB, true, Vec3.ZERO, coreRad * 0.86, -time * 0.6, orbFrame, fx.core, 252);
    }

    @Override
    public ResourceLocation getTextureLocation(CleanroomBulletEntity entity) {
        return TEXTURE;
    }
}
