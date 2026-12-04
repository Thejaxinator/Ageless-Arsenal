package com.jax.destiny2mc.ageless.fx.mixin;

import com.jax.destiny2mc.ageless.fx.client.FirstPersonMuzzleTracker;
import com.jax.destiny2mc.client.FirstPersonGunRenderer;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FirstPersonGunRenderer.class, priority = 1100, remap = false)
abstract class FirstPersonGunRendererMixin {
    @Unique
    private static Matrix4f ageless$entryPose;

    @Inject(method = "onRenderHand", at = @At("HEAD"))
    private static void ageless$markEntry(RenderHandEvent e, CallbackInfo ci) {
        ageless$entryPose = new Matrix4f(e.getPoseStack().last().pose());
    }

    @ModifyConstant(method = "onRenderHand", constant = @Constant(floatValue = 17.0f))
    private static float ageless$hipYaw(float orig) {
        return 5.8f;
    }

    @ModifyConstant(method = "onRenderHand", constant = @Constant(floatValue = 3.2f))
    private static float ageless$hipPitch(float orig) {
        return 4.8f;
    }

    @Inject(
            method = "onRenderHand",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER)
    )
    private static void ageless$capturePose(RenderHandEvent e, CallbackInfo ci) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.getMainHandItem().getItem() instanceof DestinyGunItem g && ageless$entryPose != null) {
            int sign = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            FirstPersonMuzzleTracker.captureHandPose(
                    g.spec.id, sign, g.spec.archetype == 1, ageless$entryPose, e.getPoseStack().last().pose());
        }
    }

    @ModifyConstant(method = "renderDualRevolverHand", constant = @Constant(floatValue = 12.0f))
    private static float ageless$dualHipYaw(float orig) {
        return 5.6f;
    }

    @ModifyConstant(method = "renderDualRevolverHand", constant = @Constant(floatValue = 2.2f))
    private static float ageless$dualHipPitch(float orig) {
        return 4.6f;
    }

    @Inject(
            method = "renderDualRevolverHand",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER)
    )
    private static void ageless$captureDualPose(
            RenderHandEvent event,
            LocalPlayer player,
            ItemStack stack,
            WeaponSpec renderSpec,
            HumanoidArm side,
            float aim,
            float reload,
            float tilt,
            float rawRecoil,
            float partial,
            boolean stepSway,
            CallbackInfo ci
    ) {
        if (ageless$entryPose != null && stack.getItem() instanceof DestinyGunItem g) {
            int sign = side == HumanoidArm.RIGHT ? 1 : -1;
            FirstPersonMuzzleTracker.captureHandPose(
                    g.spec.id, sign, true, ageless$entryPose, event.getPoseStack().last().pose());
        }
    }
}
