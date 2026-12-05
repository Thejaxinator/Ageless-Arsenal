package com.jax.destiny2mc.client.gunfeel;

import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class WeaponSwayController {
    private static final SpringDamper LOOK_YAW_LAG = new SpringDamper(4.8f, 0.86f, 0.20f, 0.0f);
    private static final SpringDamper LOOK_PITCH_LAG = new SpringDamper(4.8f, 0.86f, 0.20f, 0.0f);
    private static final SpringDamper STRAFE_ROLL = new SpringDamper(3.8f, 0.88f, 0.18f, 0.0f);
    private static final SpringDamper JUMP_INERTIA = new SpringDamper(3.4f, 0.86f, 0.45f, 0.0f);
    private static final SpringDamper SPRINT_CANT = new SpringDamper(3.8f, 0.92f, 0.15f, 0.0f);

    private static long lastFrameNanos = -1L;
    private static float lastYaw = Float.NaN;
    private static float lastPitch = Float.NaN;
    private static boolean lastOnGround = true;
    private static float jumpTarget = 0.0f;
    private static long lastShotMillis = -1L;
    private static float shootSeedX = 0.0f;
    private static float shootSeedYaw = 0.0f;

    private static float currentScopeSwayX = 0.0f;
    private static float currentScopeSwayY = 0.0f;

    private WeaponSwayController() {}

    public static void onShotFired() {
        lastShotMillis = System.currentTimeMillis();
        shootSeedX = (float) ((Math.random() - 0.5) * 2.0);
        shootSeedYaw = (float) ((Math.random() - 0.5) * 2.0);
    }

    public static void reset() {
        lastFrameNanos = -1L;
        lastYaw = Float.NaN;
        lastPitch = Float.NaN;
        lastOnGround = true;
        jumpTarget = 0.0f;
        LOOK_YAW_LAG.reset(0.0f);
        LOOK_PITCH_LAG.reset(0.0f);
        STRAFE_ROLL.reset(0.0f);
        JUMP_INERTIA.reset(0.0f);
        SPRINT_CANT.reset(0.0f);
        currentScopeSwayX = 0.0f;
        currentScopeSwayY = 0.0f;
    }

    public static void applySway(PoseStack pose, LocalPlayer player, float aim, float tilt,
                                 float partial, float sign, float weight) {
        long nowNanos = System.nanoTime();
        float dt = lastFrameNanos < 0L ? (1.0f / 60.0f) : (nowNanos - lastFrameNanos) * 1.0e-9f;
        lastFrameNanos = nowNanos;
        dt = Mth.clamp(dt, 0.001f, 0.05f);

        float yaw = player.getViewYRot(partial);
        float pitch = player.getViewXRot(partial);
        float dYaw = 0.0f;
        float dPitch = 0.0f;
        if (!Float.isNaN(lastYaw)) {
            dYaw = Mth.wrapDegrees(yaw - lastYaw);
            dPitch = pitch - lastPitch;
        }
        lastYaw = yaw;
        lastPitch = pitch;

        float targetYawLag = Mth.clamp(-dYaw * 0.32f, -4.5f, 4.5f);
        float targetPitchLag = Mth.clamp(-dPitch * 0.28f, -3.5f, 3.5f);
        float yawLag = LOOK_YAW_LAG.update(dt, targetYawLag);
        float pitchLag = LOOK_PITCH_LAG.update(dt, targetPitchLag);

        float strafe = Mth.clamp(player.xxa, -1.0f, 1.0f);
        float strafeRoll = STRAFE_ROLL.update(dt, -strafe * 1.65f);

        double vy = player.getDeltaMovement().y;
        boolean onGround = player.onGround();
        if (onGround && !lastOnGround) {
            jumpTarget = Mth.clamp((float) (-vy * 1.35), 0.10f, 0.72f);
        } else if (!onGround && lastOnGround) {
            jumpTarget = -Mth.clamp((float) (vy * 1.10), 0.10f, 0.65f);
        } else {
            jumpTarget *= (float) Math.exp(-dt * (onGround ? 12.5 : 6.5));
        }
        lastOnGround = onGround;
        float jumpSway = JUMP_INERTIA.update(dt, jumpTarget);

        ParkourState parkourState = ParkourData.stateOf(player);
        boolean groundSprint = player.isSprinting()
                && onGround
                && !player.isCrouching()
                && parkourState == ParkourState.NONE;
        float sprintTarget = (groundSprint && aim < 0.08f && tilt < 0.08f) ? 1.0f : 0.0f;
        float sprint = SPRINT_CANT.update(dt, sprintTarget);

        double t = nowNanos * 1.0e-9;
        float breathScale = Mth.lerp(aim, 1.0f, 0.10f) * (1.0f - tilt * 0.7f);
        float breathX = (float) Math.sin(t * 1.35) * 0.0018f * breathScale;
        float breathY = (float) Math.sin(t * 2.70) * 0.0013f * breathScale;

        currentScopeSwayX = Mth.clamp(yawLag * 0.28f + (float) Math.sin(t * 1.15) * 0.45f, -2.0f, 2.0f);
        currentScopeSwayY = Mth.clamp(pitchLag * 0.28f + (float) Math.sin(t * 2.30) * 0.35f + jumpSway * 1.1f, -2.0f, 2.0f);

        float hipFactor = (1.0f - aim * 0.94f) * (1.0f - tilt * 0.55f) * weight;

        var mc = Minecraft.getInstance();
        float stride = (mc.options.bobView().get() && onGround && parkourState != ParkourState.SLIDE)
                ? Mth.clamp(player.walkAnimation.speed(partial), 0.0f, 1.0f) * (1.0f - aim * 0.96f) * (1.0f - tilt)
                : 0.0f;
        float step = player.walkAnimation.position(partial) * 0.6662f;
        float walkX = Mth.sin(step) * 0.0072f * stride;
        float walkY = -Math.abs(Mth.cos(step)) * 0.0078f * stride;
        float walkRoll = Mth.sin(step) * 0.48f * stride;

        float shootX = 0.0f;
        float shootY = 0.0f;
        float shootYaw = 0.0f;
        if (lastShotMillis > 0L) {
            long elapsed = System.currentTimeMillis() - lastShotMillis;
            if (elapsed >= 0L && elapsed < 200L) {
                float p = SpringDamper.easeOutCubic(1.0f - elapsed / 200.0f);
                float damp = 1.0f - aim * 0.85f;
                shootX = shootSeedX * 0.0055f * p * damp;
                shootY = -0.0032f * p * damp;
                shootYaw = shootSeedYaw * 0.65f * p * damp;
            }
        }

        float tx = walkX + breathX + shootX + yawLag * 0.0036f * hipFactor + sign * strafe * 0.006f * hipFactor - sign * 0.032f * sprint;
        float ty = walkY + breathY + shootY + pitchLag * 0.0032f * hipFactor - jumpSway * 0.026f * hipFactor - 0.038f * sprint;
        float tz = -0.025f * sprint;
        pose.translate(tx, ty, tz);

        pose.mulPose(Axis.YP.rotationDegrees(yawLag * 0.45f * hipFactor + shootYaw - sign * 18.0f * sprint));
        pose.mulPose(Axis.XP.rotationDegrees(-pitchLag * 0.42f * hipFactor - jumpSway * 2.2f * hipFactor - 8.0f * sprint));
        pose.mulPose(Axis.ZP.rotationDegrees(walkRoll + strafeRoll * hipFactor + yawLag * 0.38f * hipFactor + sign * 7.5f * sprint));
    }

    public static float adsX(float aim) {
        return SpringDamper.easeOutCubic(aim);
    }

    public static float adsY(float aim) {
        return SpringDamper.smoothstep(SpringDamper.window(aim, 0.0f, 0.85f));
    }

    public static float adsZ(float aim) {
        return SpringDamper.easeInOutCubic(SpringDamper.window(aim, 0.18f, 1.0f));
    }

    public static float adsRot(float aim) {
        return SpringDamper.easeOutSine(aim);
    }

    public static float scopeSwayX() {
        return currentScopeSwayX;
    }

    public static float scopeSwayY() {
        return currentScopeSwayY;
    }
}
