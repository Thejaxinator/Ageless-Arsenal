package com.jax.destiny2mc.mixin;

import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.parkour.Maneuver;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.jax.destiny2mc.tenno.parkour.client.ParkourEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerModel.class, remap = false)
public abstract class PlayerParkourPoseMixin<T extends LivingEntity> extends HumanoidModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;
    @Shadow @Final public ModelPart leftPants;
    @Shadow @Final public ModelPart rightPants;
    @Shadow @Final public ModelPart jacket;

    protected PlayerParkourPoseMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ageless$applyParkourPose(
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && ageInTicks == 0.0f && mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        ParkourState state = ParkourData.stateOf(player);
        Maneuver shot = ParkourEffects.activeManeuver(player);
        if (state == ParkourState.NONE && shot == null) {
            return;
        }

        boolean holdingFirearm = player.getMainHandItem().getItem() instanceof DestinyGunItem
                || player.getMainHandItem().getItem() instanceof TennoGunItem;

        if (shot == Maneuver.BULLET_JUMP) {
            this.rightLeg.xRot = Mth.lerp(0.85f, this.rightLeg.xRot, 0.25f);
            this.leftLeg.xRot = Mth.lerp(0.85f, this.leftLeg.xRot, 0.45f);
            if (!holdingFirearm) {
                this.rightArm.xRot = Mth.lerp(0.85f, this.rightArm.xRot, -2.5f);
                this.leftArm.xRot = Mth.lerp(0.85f, this.leftArm.xRot, 0.85f);
            }
        } else if (shot == Maneuver.DOUBLE_JUMP || shot == Maneuver.WALL_JUMP) {
            this.rightLeg.xRot = Mth.lerp(0.8f, this.rightLeg.xRot, -0.95f);
            this.leftLeg.xRot = Mth.lerp(0.8f, this.leftLeg.xRot, -0.75f);
        }

        switch (state) {
            case SLIDE -> {
                this.rightLeg.xRot = Mth.lerp(0.9f, this.rightLeg.xRot, -1.05f);
                this.leftLeg.xRot = Mth.lerp(0.9f, this.leftLeg.xRot, 0.65f);
                if (!holdingFirearm) {
                    this.rightArm.xRot = Mth.lerp(0.8f, this.rightArm.xRot, 0.45f);
                    this.leftArm.xRot = Mth.lerp(0.8f, this.leftArm.xRot, -0.55f);
                }
            }
            case JUMP_KICK -> {
                this.rightLeg.xRot = Mth.lerp(0.95f, this.rightLeg.xRot, -1.25f);
                this.leftLeg.xRot = Mth.lerp(0.95f, this.leftLeg.xRot, 0.75f);
                if (!holdingFirearm) {
                    this.rightArm.xRot = Mth.lerp(0.8f, this.rightArm.xRot, 0.55f);
                    this.leftArm.xRot = Mth.lerp(0.8f, this.leftArm.xRot, -0.65f);
                }
            }
            case ROLL -> {
                this.rightLeg.xRot = Mth.lerp(0.9f, this.rightLeg.xRot, -1.15f);
                this.leftLeg.xRot = Mth.lerp(0.9f, this.leftLeg.xRot, -1.15f);
                this.rightArm.xRot = Mth.lerp(0.9f, this.rightArm.xRot, -1.25f);
                this.leftArm.xRot = Mth.lerp(0.9f, this.leftArm.xRot, -1.25f);
            }
            case AIM_GLIDE -> {
                this.rightLeg.xRot = Mth.lerp(0.8f, this.rightLeg.xRot, 0.35f);
                this.leftLeg.xRot = Mth.lerp(0.8f, this.leftLeg.xRot, -0.25f);
                if (!holdingFirearm) {
                    this.rightArm.xRot = Mth.lerp(0.8f, this.rightArm.xRot, -1.35f + headPitch * Mth.DEG_TO_RAD);
                    this.leftArm.xRot = Mth.lerp(0.8f, this.leftArm.xRot, -1.15f + headPitch * Mth.DEG_TO_RAD);
                }
            }
            case WALL_LATCH -> {
                this.rightLeg.xRot = Mth.lerp(0.85f, this.rightLeg.xRot, -0.65f);
                this.leftLeg.xRot = Mth.lerp(0.85f, this.leftLeg.xRot, 0.3f);
                if (!holdingFirearm) {
                    this.leftArm.xRot = Mth.lerp(0.85f, this.leftArm.xRot, -1.85f);
                    this.leftArm.zRot = Mth.lerp(0.85f, this.leftArm.zRot, -0.35f);
                }
            }
            case WALL_DASH -> {
                this.rightLeg.xRot = Mth.lerp(0.45f, this.rightLeg.xRot, -0.55f);
                this.leftLeg.xRot = Mth.lerp(0.45f, this.leftLeg.xRot, 0.45f);
            }
            case MANTLE -> {
                this.rightArm.xRot = Mth.lerp(0.9f, this.rightArm.xRot, -2.35f);
                this.leftArm.xRot = Mth.lerp(0.9f, this.leftArm.xRot, -2.35f);
                this.rightLeg.xRot = Mth.lerp(0.8f, this.rightLeg.xRot, -0.6f);
                this.leftLeg.xRot = Mth.lerp(0.8f, this.leftLeg.xRot, 0.25f);
            }
            case NONE -> {
            }
        }

        this.jacket.copyFrom(this.body);
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightSleeve.copyFrom(this.rightArm);
        this.leftPants.copyFrom(this.leftLeg);
        this.rightPants.copyFrom(this.leftLeg == this.rightLeg ? this.leftLeg : this.rightLeg);
    }
}
