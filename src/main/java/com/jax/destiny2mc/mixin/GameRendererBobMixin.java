package com.jax.destiny2mc.mixin;

import com.jax.destiny2mc.cleanroom.client.CleanroomClientController;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Attenuates vanilla GameRenderer#bobView when wielding Cleanroom weapons so first-person
 * iron sights and high-magnification optical scopes stay readable while walking/strafing.
 */
@Mixin(value = GameRenderer.class, remap = false)
public abstract class GameRendererBobMixin {
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void destiny2mc$dampWeaponViewBob(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player player)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null) {
            return;
        }

        ci.cancel();
        float aim = CleanroomClientController.smoothedAim();
        float zoom = Math.max(1.0f, CleanroomClientController.resolveEffectiveMagnification(held, profile));
        // Hip-fire: 28% of vanilla bob (WeaponSwayController provides smooth custom stride).
        // ADS / Scoped: collapses by (1 - 0.96 * aim) / zoom so 4x-5.8x scopes stay rock-steady.
        float scale = 0.28f * (1.0f - aim * 0.96f) / zoom;
        if (scale <= 0.002f) {
            return;
        }

        float walkDelta = player.walkDist - player.walkDistO;
        float step = -(player.walkDist + walkDelta * partialTick);
        float bob = Mth.lerp(partialTick, player.oBob, player.bob) * scale;
        poseStack.translate(Mth.sin(step * (float) Math.PI) * bob * 0.5f,
                -Math.abs(Mth.cos(step * (float) Math.PI) * bob), 0.0f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(step * (float) Math.PI) * bob * 3.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(Math.abs(Mth.cos(step * (float) Math.PI - 0.2f) * bob) * 5.0f));
    }
}
