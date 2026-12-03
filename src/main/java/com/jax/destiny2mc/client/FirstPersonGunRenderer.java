package com.jax.destiny2mc.client;

import com.jax.destiny2mc.cleanroom.client.CleanroomClientController;
import com.jax.destiny2mc.cleanroom.client.gunfeel.AdsChannelCurve;
import com.jax.destiny2mc.cleanroom.optic.OpticMountData;
import com.jax.destiny2mc.cleanroom.optic.OpticMountSlot;
import com.jax.destiny2mc.client.gunfeel.SniperScopeOverlay;
import com.jax.destiny2mc.client.gunfeel.WeaponSwayController;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.weapon.WeaponSpec;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;

public class FirstPersonGunRenderer {
    private static int findSpecIndex(String id, int fallback) {
        for (WeaponSpec s : WeaponSpec.ALL) {
            if (s != null && s.id.equals(id)) return s.index;
        }
        return fallback;
    }

    public static void onRenderHand(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof DestinyGunItem gun)) return;
        boolean dualTex = "first_and_last".equals(gun.spec.id);
        float partial = event.getPartialTick();
        float aim = CleanroomClientController.smoothedAim();
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (dualTex || aim > 0.12f) event.setCanceled(true);
            return;
        }
        event.setCanceled(true);
        var stack = player.getMainHandItem();
        float recoil = ClientWeaponState.getSmoothRecoil(partial);
        float reload = GunMechanism.progress(stack, gun.spec, player.level().getGameTime(), partial);
        float tilt = GunMechanism.envelope(reload);

        if (dualTex) {
            HumanoidArm mainArm = player.getMainArm();
            WeaponSpec lwSpec = WeaponSpec.ALL[9]; // The Last Word (Main Hand)
            WeaponSpec fcSpec = WeaponSpec.ALL[findSpecIndex("the_first_curse", 9)]; // The First Curse (Off-Hand)
            renderDualRevolverHand(event, player, stack, lwSpec, mainArm, aim, reload, tilt, recoil, partial, true);
            renderDualRevolverHand(event, player, stack, fcSpec, mainArm.getOpposite(), aim, reload, tilt, recoil, partial, false);
            return;
        }

        int index = gun.spec.index;
        float size = SightFit.SCALE[index];
        float sign = player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;

        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            WeaponSwayController.applySway(pose, player, aim, tilt, partial, sign, weaponWeight(gun.spec));

            if (SniperScopeOverlay.shouldHideFirstPersonModel(stack, aim)) {
                return;
            }

            float ax = AdsChannelCurve.DEFAULT_X.evaluate(aim);
            float ay = AdsChannelCurve.DEFAULT_Y.evaluate(aim);
            float az = AdsChannelCurve.DEFAULT_Z.evaluate(aim);
            float ar = AdsChannelCurve.DEFAULT_ROT.evaluate(aim);

            float hip = (1.0f - aim) * (1.0f - tilt);
            float swing = Mth.sin(event.getSwingProgress() * (float) Math.PI) * hip;
            pose.mulPose(Axis.YP.rotationDegrees(sign * 1.5f * swing));

            OpticMountData optic = OpticMountSlot.resolve(stack);
            float adsY = -(SightFit.AXIS[index] - 8.0f) / 16.0f * size + (optic.isPresent() ? optic.mountOffsetY() : 0.0f);
            float adsZ = Mth.clamp(SightFit.ADS_Z[index], -0.82f, -0.52f) + (optic.isPresent() ? optic.mountOffsetZ() : 0.0f);
            float adsX = optic.isPresent() ? sign * optic.mountOffsetX() : 0.0f;

            float x = Mth.lerp(ax, sign * 0.32f, adsX);
            float y = Mth.lerp(ay, -0.34f, adsY);
            float z = Mth.lerp(az, -0.99f, adsZ);

            float recoilZ = Math.min(0.068f, recoil * 0.025f) * Mth.lerp(aim, 1.0f, 0.72f);
            float recoilPitchDeg = Math.min(7.5f, recoil * (1.2f + 0.42f * gun.spec.recoilPitch)) * Mth.lerp(aim, 1.0f, 0.65f);

            pose.translate(x, y - 0.08f * tilt, z + recoilZ);
            pose.mulPose(Axis.YP.rotationDegrees(sign * 17.0f * (1.0f - ar)));
            pose.mulPose(Axis.XP.rotationDegrees(3.2f * (1.0f - ar) + recoilPitchDeg));
            pose.mulPose(Axis.ZP.rotationDegrees(sign * (tilt * 25.0f + ClientWeaponState.recoilRoll * 0.38f)));
            pose.scale(size, size, size);

            int light = ClientWeaponState.muzzleFlashTicks > 0 ? LightTexture.FULL_BRIGHT : event.getPackedLight();
            FirstPersonWeaponHands.render(pose, event.getMultiBufferSource(), player, gun.spec,
                    event.getPackedLight(), reload, partial);
            GunMechanism.render(pose, event.getMultiBufferSource(), stack, gun.spec, light, reload, partial);
        } finally {
            pose.popPose();
        }
    }

    private static void renderDualRevolverHand(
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
            boolean stepSway
    ) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = event.getPoseStack();
        int sign = side == HumanoidArm.RIGHT ? 1 : -1;
        boolean mainSide = side == player.getMainArm();
        int activeSide = CleanroomClientController.dualMuzzleSide() * (player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1);
        float handKick = (sign == activeSide) ? rawRecoil : rawRecoil * 0.12f;
        float size = 0.72f;

        pose.pushPose();
        try {
            if (stepSway) {
                WeaponSwayController.applySway(pose, player, aim, tilt, partial, sign, 0.80f);
            }
            float ax = AdsChannelCurve.DEFAULT_X.evaluate(aim);
            float ay = AdsChannelCurve.DEFAULT_Y.evaluate(aim);
            float az = AdsChannelCurve.DEFAULT_Z.evaluate(aim);
            float ar = AdsChannelCurve.DEFAULT_ROT.evaluate(aim);

            pose.translate(
                    sign * Mth.lerp(ax, 0.34f, 0.21f),
                    Mth.lerp(ay, -0.33f, -0.27f) - tilt * 0.09f,
                    Mth.lerp(az, -0.96f, -0.84f) + handKick * 0.048f
            );
            pose.mulPose(Axis.YP.rotationDegrees(sign * 12.0f * (1.0f - ar)));
            pose.mulPose(Axis.XP.rotationDegrees(handKick * 5.2f + 2.2f * (1.0f - ar)));
            pose.mulPose(Axis.ZP.rotationDegrees(sign * tilt * 22.0f));
            pose.scale(size, size, size);

            if (!player.isInvisible() && !player.isSpectator()
                    && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
                FirstPersonWeaponHands.arm(pose, event.getMultiBufferSource(), renderer, player, side,
                        event.getPackedLight(), sign * 0.045f, -0.16f, 0.28f, sign * 23.0f, -58.0f, sign * 8.0f);
            }
            int light = (ClientWeaponState.muzzleFlashTicks > 0 && sign == activeSide)
                    ? LightTexture.FULL_BRIGHT : event.getPackedLight();
            MechanismPose mp = new MechanismPose(reload, Math.min(1.0f, handKick * 0.85f), 0.0f, 0.0f, 0.0f);
            GunMechanism.renderPose(pose, event.getMultiBufferSource(), stack, renderSpec, light, mp);
        } finally {
            pose.popPose();
        }
    }

    private static float weaponWeight(WeaponSpec spec) {
        return switch (spec.archetype) {
            case 1 -> spec.rpm >= 200 ? 0.78f : 0.90f;
            case 2 -> spec.fovZoom <= 0.44f ? 1.25f : 1.05f;
            case 7, 8 -> 1.32f;
            case 3, 4, 5 -> 1.12f;
            default -> spec.magSize >= 55 ? 1.28f : (spec.range <= 48.0f ? 0.82f : 1.0f);
        };
    }
}
