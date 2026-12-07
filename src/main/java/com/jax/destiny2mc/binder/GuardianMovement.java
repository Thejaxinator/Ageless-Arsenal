package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Passive midair spacebar Jump engine supporting Burst Glide, Strafe Lift, Triple Jump, and Blink.
 * Reads the active SubclassLoadout's jumpId directly from PLAYER_SUBCLASS.
 */
final class GuardianMovement {
    private GuardianMovement() {}

    private static final class Flight {
        int spent;
        int remaining;
        int forward;
        int left;
        String style = "";
        boolean held;
        long lastPress = Long.MIN_VALUE / 2;
        long nextBlinkReadyTick = 0L;
        double launchHeight;
    }

    private static final Map<ServerPlayer, Flight> flights = new WeakHashMap<>();

    private static boolean forbidden(ServerPlayer p) {
        return !p.isAlive() || p.isSpectator() || p.getAbilities().flying
                || p.isPassenger() || p.isFallFlying() || p.isInWaterOrBubble()
                || p.isInLava() || p.onClimbable();
    }

    private static boolean landed(ServerPlayer p) {
        return p.onGround() && !p.serverLevel().noCollision(p, p.getBoundingBox().move(0, -.07, 0));
    }

    static void input(ServerPlayer p, JumpIntent input) {
        Flight state = flights.get(p);
        if (!input.pressed()) {
            if (state != null) {
                state.held = false;
                state.remaining = 0;
            }
            return;
        }
        if (forbidden(p) || landed(p)) return;

        String style = SubclassCombatEngine.equippedJump(p);
        if (!PassiveAbilities.movement(style)) return;

        if (state == null) {
            state = new Flight();
            flights.put(p, state);
        }
        long now = p.level().getGameTime();
        if (state.held || now - state.lastPress < 3) return;

        int max = "triple_jump".equals(style) ? 2 : 1;
        if (state.spent >= max) return;

        if ("blink".equals(style)) {
            if (now < state.nextBlinkReadyTick) return;
            state.spent++;
            state.lastPress = now;
            state.nextBlinkReadyTick = now + 36L; // 1.8s Blink charge recovery
            state.held = true;
            state.style = style;
            state.remaining = 0;
            executeBlink(p, Integer.signum(input.forward()), Integer.signum(input.left()));
            return;
        }

        state.spent++;
        state.lastPress = now;
        state.held = true;
        state.style = style;
        state.launchHeight = p.getY();
        state.forward = Integer.signum(input.forward());
        state.left = Integer.signum(input.left());

        double y = "triple_jump".equals(style) ? 0.45 : ("strafe_lift".equals(style) ? 0.32 : 0.14);
        double speed = "triple_jump".equals(style) ? 0.23 : ("strafe_lift".equals(style) ? 0.28 : 0.48);
        state.remaining = "strafe_lift".equals(style) ? 12 : ("burst_glide".equals(style) ? 24 : 0);
        move(p, state, y, speed);
        PassiveAbilities.ring(p,
                "triple_jump".equals(style) ? EffectProfile.ARC
                        : ("strafe_lift".equals(style) ? EffectProfile.SOLAR : EffectProfile.VOID),
                0.1f, 0.75f);
    }

    private static void executeBlink(ServerPlayer p, int f, int l) {
        Vec3 start = p.position();
        Vec3 eye = p.getEyePosition();
        Vec3 dir;
        if (f != 0 || l != 0) {
            double yaw = Math.toRadians(p.getYRot());
            double sn = Math.sin(yaw), cs = Math.cos(yaw);
            Vec3 horiz = new Vec3(-sn * f + cs * l, 0, cs * f + sn * l).normalize();
            dir = horiz.add(0, Math.max(0.18, -Math.sin(Math.toRadians(p.getXRot())) * 0.55), 0).normalize();
        } else {
            Vec3 look = p.getLookAngle();
            dir = new Vec3(look.x, Math.max(0.20, look.y), look.z).normalize();
        }
        var clip = p.level().clip(new ClipContext(eye, eye.add(dir.scale(6.2)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 target = clip.getLocation().subtract(dir.scale(0.55)).subtract(0, p.getEyeHeight() * 0.75, 0);
        VoxelEffects.emit(p.serverLevel(), VoxelCue.Kind.BLINK_OUT, EffectProfile.VOID, start.add(0, 0.8, 0), target.add(0, 0.8, 0), 1.15f);
        p.teleportTo(target.x, Math.max(start.y - 2.0, target.y), target.z);
        p.setDeltaMovement(dir.scale(0.32));
        p.hurtMarked = true;
        p.fallDistance = 0.0f;
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.65f, 1.35f);
    }

    private static void move(ServerPlayer p, Flight s, double vertical, double speed) {
        double yaw = Math.toRadians(p.getYRot()), sn = Math.sin(yaw), cs = Math.cos(yaw);
        int f = s.forward, l = s.left;
        if (f == 0 && l == 0 && "burst_glide".equals(s.style)) f = 1;
        Vec3 vec = new Vec3(-sn * f + cs * l, 0, cs * f + sn * l);
        Vec3 horizontal = vec.lengthSqr() > 1e-6 ? vec.normalize().scale(speed) : Vec3.ZERO;
        p.setDeltaMovement(horizontal.x, vertical, horizontal.z);
        p.hurtMarked = true;
        p.fallDistance = 0;
    }

    static void tick(ServerPlayer p) {
        Flight s = flights.get(p);
        if (s == null) return;
        if (landed(p) || forbidden(p)) {
            s.spent = 0;
            s.remaining = 0;
            s.held = false;
            return;
        }
        if (s.remaining <= 0 || s.lastPress == p.level().getGameTime()) return;
        if (!s.held || !s.style.equals(SubclassCombatEngine.equippedJump(p))) {
            s.remaining = 0;
            return;
        }
        boolean lift = "strafe_lift".equals(s.style);
        double vertical = lift ? Math.min(0.25, Math.max(-0.08, s.launchHeight + 2.5 - p.getY())) : -0.035;
        move(p, s, vertical, lift ? 0.28 : 0.38);
        s.remaining--;
    }

    static void dimension(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) flights.remove(p);
    }
}
