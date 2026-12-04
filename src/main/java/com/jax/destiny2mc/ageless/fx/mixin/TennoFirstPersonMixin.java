package com.jax.destiny2mc.ageless.fx.mixin;

import com.jax.destiny2mc.ageless.fx.client.FirstPersonMuzzleTracker;
import com.jax.destiny2mc.cleanroom.client.gunfeel.AdsChannelCurve;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import com.jax.destiny2mc.tenno.client.TennoFirstPerson;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TennoFirstPerson.class, priority = 1100, remap = false)
abstract class TennoFirstPersonMixin {
    @Unique
    private static Matrix4f ageless$entryPose;

    @Inject(method = "render", at = @At("HEAD"))
    private static void ageless$markEntry(
            RenderHandEvent e,
            LocalPlayer p,
            ItemStack s,
            TennoGunSpec sp,
            HumanoidArm sd,
            float ads,
            float ld,
            float kk,
            float pt,
            boolean sw,
            CallbackInfo ci
    ) {
        ageless$entryPose = new Matrix4f(e.getPoseStack().last().pose());
    }

    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 0),
            index = 0
    )
    private static float ageless$hipYaw(
            float orig,
            @Local(argsOnly = true) TennoGunSpec sp,
            @Local(argsOnly = true) HumanoidArm sd,
            @Local(argsOnly = true, ordinal = 0) float ads
    ) {
        return (sd == HumanoidArm.RIGHT ? 1 : -1)
                * (sp.dual() ? 5.6f : 6.0f)
                * (1.0f - AdsChannelCurve.DEFAULT_ROT.evaluate(ads));
    }

    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 1),
            index = 0
    )
    private static float ageless$hipPitch(
            float orig,
            @Local(argsOnly = true) TennoGunSpec sp,
            @Local(argsOnly = true, ordinal = 0) float ads,
            @Local(argsOnly = true, ordinal = 2) float kk
    ) {
        return kk * (sp.dual() ? 4.8f : 2.6f)
                + 4.6f * (1.0f - AdsChannelCurve.DEFAULT_ROT.evaluate(ads));
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER)
    )
    private static void ageless$capturePose(
            RenderHandEvent e,
            LocalPlayer p,
            ItemStack s,
            TennoGunSpec sp,
            HumanoidArm sd,
            float ads,
            float ld,
            float kk,
            float pt,
            boolean sw,
            CallbackInfo ci
    ) {
        if (ageless$entryPose != null) {
            FirstPersonMuzzleTracker.captureHandPose(
                    sp.id(), sd == HumanoidArm.RIGHT ? 1 : -1, sp.dual(), ageless$entryPose, e.getPoseStack().last().pose());
        }
    }
}
