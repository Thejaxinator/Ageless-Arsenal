package com.jax.destiny2mc.tenno.parkour.client;

import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.binder.WarframeBinderCatalog;
import com.jax.destiny2mc.tenno.parkour.BulletJumpStamina;
import com.jax.destiny2mc.tenno.parkour.Maneuver;
import com.jax.destiny2mc.tenno.parkour.ParkourConfig;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourNetwork;
import com.jax.destiny2mc.tenno.parkour.ParkourPhysics;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class ClientParkour {
    private static final double SLIDE_START_MIN_SPEED = 0.2;
    private static final double SLIDE_END_SPEED = 0.15;
    private static final double SLIDE_STEER = 0.12;
    private static final double JUMP_KICK_MIN_SPEED = 0.2;
    private static final double JUMP_KICK_KEEP = 0.98 / 0.91;
    private static final double GLIDE_DRAG = 0.96;
    private static final double GLIDE_RISE_DAMPING = 0.5;
    private static final double ROLL_END_FRACTION = 0.4;
    private static final double ROLL_MIN_MOVE_SPEED = 0.08;
    private static final double DOUBLE_JUMP_STEER = 0.1;
    private static final double WALL_PRESS = 0.05;
    private static final double VERTICAL_DASH_DOT = 0.866;
    private static final double WALL_DASH_FACING_DOT = 0.3;
    private static final double HORIZONTAL_DASH_START_RISE = 0.15;
    private static final double HORIZONTAL_DASH_END_RISE = -0.05;
    private static final double MANTLE_FACING_DOT = 0.5;
    private static final double MANTLE_CLIMB_SPEED = 0.3;
    private static final double MANTLE_FORWARD_SPEED = 0.3;
    private static final int MANTLE_MAX_TICKS = 20;
    private static final double MANTLE_RISE_MARGIN = 0.3;
    private static final int WALL_DASH_GROUND_JUMP_TICKS = 6;
    private static final int DOUBLE_TAP_TICKS = 7;
    private static final int READY_FLASH_TICKS = 6;

    @Nullable
    private static LocalPlayer owner;
    private static boolean pendingGroundBulletJump;
    private static boolean bulletJumpUsed;
    private static int lastBulletJumpTick = -1073741824;
    private static float staminaAfterJump = 1.0f;
    private static boolean doubleJumpUsed;
    private static boolean airRollUsed;
    private static double hangTimer = 1.0;
    private static int ticksSinceGroundJump = 0x3FFFFFFF;
    private static boolean prevJump;
    private static boolean prevShift;
    private static boolean prevSprinting;
    private static double prevMoved;

    private static int lastSneakTapTick = -1073741824;
    private static int pendingSneakTaps;

    // Sprint / Roll tap-vs-hold tracking (fires only on quick press->release tap, never on hold)
    private static boolean rollKeyArmed;
    private static long rollKeyPressMs;
    private static boolean pendingSprintTapRoll;

    private static ParkourState state = ParkourState.NONE;
    private static int stateTicks;
    private static Vec3 stateDir = Vec3.ZERO;
    private static double slideSpeed;
    private static double mantleTargetY;
    private static int wallDashSegment;

    private ClientParkour() {
    }

    public static void reset() {
        owner = null;
        pendingGroundBulletJump = false;
        rechargeOnGround();
        ticksSinceGroundJump = 0x3FFFFFFF;
        prevJump = false;
        prevShift = false;
        prevSprinting = false;
        prevMoved = 0.0;
        lastSneakTapTick = -1073741824;
        pendingSneakTaps = 0;
        lastBulletJumpTick = -1073741824;
        staminaAfterJump = 1.0f;
        rollKeyArmed = false;
        rollKeyPressMs = 0L;
        pendingSprintTapRoll = false;
        state = ParkourState.NONE;
        stateTicks = 0;
        stateDir = Vec3.ZERO;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
        ParkourEffects.clear();
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof LocalPlayer player) {
            ticksSinceGroundJump = 0;
            prevJump = true;
            if (player.isShiftKeyDown()
                    && available()
                    && ParkourConfig.bulletJumpEnabled()
                    && ParkourPhysics.canManeuver(player)) {
                if (bulletJumpReady(player)) {
                    pendingGroundBulletJump = true;
                } else {
                    ParkourEffects.onBulletJumpCooling(player);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof LocalPlayer player) {
            if (player != owner) {
                reset();
                owner = player;
            }
            if (Minecraft.getInstance().screen != null) {
                rollKeyArmed = false;
                pendingSprintTapRoll = false;
                pendingSneakTaps = 0;
            }
            tick(player);
            Input input = player.input;
            prevJump = input.jumping;
            prevShift = input.shiftKeyDown;
            prevSprinting = player.isSprinting();
            prevMoved = moved(player);
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        int action = event.getAction();
        if (action == GLFW.GLFW_REPEAT) {
            return;
        }
        if (mc.screen != null) {
            if (action == GLFW.GLFW_RELEASE && ParkourKeys.matchesRollKey(event.getKey(), event.getScanCode())) {
                rollKeyArmed = false;
            }
            return;
        }
        if (action == GLFW.GLFW_PRESS) {
            if (mc.options.keyShift.matches(event.getKey(), event.getScanCode())) {
                ++pendingSneakTaps;
            }
            if (ParkourKeys.matchesRollKey(event.getKey(), event.getScanCode())) {
                rollKeyArmed = true;
                rollKeyPressMs = Util.getMillis();
            }
        } else if (action == GLFW.GLFW_RELEASE) {
            if (ParkourKeys.matchesRollKey(event.getKey(), event.getScanCode())) {
                if (rollKeyArmed) {
                    long heldMs = Util.getMillis() - rollKeyPressMs;
                    if (heldMs >= 0L && heldMs <= (long) ParkourConfig.rollTapMaxMs()) {
                        pendingSprintTapRoll = true;
                    }
                }
                rollKeyArmed = false;
            }
        }
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        int action = event.getAction();
        if (mc.screen != null) {
            if (action == GLFW.GLFW_RELEASE && ParkourKeys.matchesRollMouse(event.getButton())) {
                rollKeyArmed = false;
            }
            return;
        }
        if (action == GLFW.GLFW_PRESS) {
            if (mc.options.keyShift.matchesMouse(event.getButton())) {
                ++pendingSneakTaps;
            }
            if (ParkourKeys.matchesRollMouse(event.getButton())) {
                rollKeyArmed = true;
                rollKeyPressMs = Util.getMillis();
            }
        } else if (action == GLFW.GLFW_RELEASE) {
            if (ParkourKeys.matchesRollMouse(event.getButton())) {
                if (rollKeyArmed) {
                    long heldMs = Util.getMillis() - rollKeyPressMs;
                    if (heldMs >= 0L && heldMs <= (long) ParkourConfig.rollTapMaxMs()) {
                        pendingSprintTapRoll = true;
                    }
                }
                rollKeyArmed = false;
            }
        }
    }

    /**
     * Prevents GuardianJumpInput from firing a conflicting server velocity impulse on the exact mid-air jump press
     * that Void-Bound Parkour consumes (Bullet Jump, Double Jump, Wall Jump, Wall Dash, or Mantle).
     * Once Void-Bound's air jump is spent, a subsequent jump press still chains into equipped Guardian jump passives.
     */
    public static boolean willHandleMidAirJump(LocalPlayer player) {
        if (!available() || !ParkourPhysics.canManeuver(player) || player.onGround()) {
            return false;
        }
        if (state == ParkourState.WALL_LATCH || state == ParkourState.WALL_DASH) {
            return true;
        }
        Vec3 facing = ParkourPhysics.horizontalFacing(player.getYRot());
        Vec3 wall = ParkourPhysics.wallNormal(player, facing);
        if (wall != null && player.input != null && player.input.forwardImpulse > 0.0f
                && (ParkourConfig.wallDashEnabled() || ParkourConfig.mantleEnabled())) {
            return true;
        }
        if (player.isShiftKeyDown() && !bulletJumpUsed && !doubleJumpUsed
                && ParkourConfig.bulletJumpEnabled() && bulletJumpReady(player)) {
            return true;
        }
        return !doubleJumpUsed && ParkourConfig.doubleJumpEnabled();
    }

    private static void tick(LocalPlayer player) {
        boolean sprintTapRoll = pendingSprintTapRoll;
        pendingSprintTapRoll = false;

        boolean sneakDoubleTapRoll = false;
        int sneakTaps = pendingSneakTaps;
        pendingSneakTaps = 0;
        if (ParkourConfig.doubleTapSneakRoll()) {
            for (int i = 0; i < sneakTaps; ++i) {
                if (player.tickCount - lastSneakTapTick <= DOUBLE_TAP_TICKS) {
                    sneakDoubleTapRoll = true;
                    lastSneakTapTick = -1073741824;
                    continue;
                }
                lastSneakTapTick = player.tickCount;
            }
        }

        if (available() && ParkourPhysics.canManeuver(player)) {
            Input input = player.input;
            boolean jump = input.jumping;
            boolean jumpPressed = jump && !prevJump;
            boolean shift = input.shiftKeyDown;
            boolean shiftPressed = shift && !prevShift;
            boolean aim = ParkourKeys.isAimDown();
            boolean onGround = player.onGround();
            Vec3 facing = ParkourPhysics.horizontalFacing(player.getYRot());

            if (onGround) {
                rechargeOnGround();
            }
            ticksSinceGroundJump = Math.min(ticksSinceGroundJump + 1, 0x3FFFFFFF);
            ++stateTicks;

            if (pendingGroundBulletJump) {
                pendingGroundBulletJump = false;
                bulletJump(player);
            } else {
                Vec3 moveInput = inputDirection(player);
                boolean isMoving = moveInput.lengthSqr() > 1.0E-4 || moved(player) >= ROLL_MIN_MOVE_SPEED;
                boolean rollTriggered = sneakDoubleTapRoll || (sprintTapRoll && isMoving);

                if (rollTriggered && ParkourConfig.rollEnabled() && state != ParkourState.ROLL && (onGround || !airRollUsed)) {
                    airRollUsed |= !onGround;
                    Vec3 rollDir = moveInput.lengthSqr() > 1.0E-4
                            ? moveInput
                            : (sprintTapRoll ? ParkourPhysics.horizontalDirection(player.getDeltaMovement(), facing) : facing);
                    setState(player, ParkourState.ROLL, rollDir);
                }

                switch (state) {
                    case ROLL -> tickRoll(player);
                    case SLIDE -> tickSlide(player, onGround, shift, facing);
                    case JUMP_KICK -> tickJumpKick(player, onGround, shift);
                    case AIM_GLIDE -> tickGlide(player, onGround, aim, facing);
                    case WALL_LATCH -> tickLatch(player, onGround, aim, jumpPressed, facing);
                    case WALL_DASH -> tickWallDash(player, onGround, jump, jumpPressed, aim, facing);
                    case MANTLE -> tickMantle(player, shift, jumpPressed);
                    case NONE -> {
                        if (onGround && shiftPressed && prevSprinting && prevMoved >= SLIDE_START_MIN_SPEED && ParkourConfig.slideEnabled()) {
                            startSlide(player, prevMoved, facing);
                        }
                    }
                }

                if (!onGround && (state == ParkourState.NONE || state == ParkourState.JUMP_KICK || state == ParkourState.AIM_GLIDE)) {
                    airborneTransitions(player, jump, jumpPressed, shift, shiftPressed, aim, facing);
                }
            }
        } else {
            pendingGroundBulletJump = false;
            rechargeOnGround();
            setState(player, ParkourState.NONE, Vec3.ZERO);
        }
    }

    private static void airborneTransitions(
            LocalPlayer player,
            boolean jump,
            boolean jumpPressed,
            boolean shift,
            boolean shiftPressed,
            boolean aim,
            Vec3 facing
    ) {
        Input input = player.input;
        Vec3 wall = ParkourPhysics.wallNormal(player, facing);
        boolean towardsWall = wall != null && input.forwardImpulse > 0.0f;

        if (towardsWall && jump && ParkourConfig.mantleEnabled() && facing.dot(wall.scale(-1.0)) > MANTLE_FACING_DOT) {
            Vec3 into = wall.scale(-1.0);
            double ledge = ParkourPhysics.ledgeHeight(player, into, ParkourConfig.mantleReach());
            double vy = player.getDeltaMovement().y;
            double willRise = vy > 0.0 ? vy * vy / 0.16 : 0.0;
            if (!Double.isNaN(ledge) && willRise + MANTLE_RISE_MARGIN < ledge) {
                mantleTargetY = player.getY() + ledge + 0.05;
                setState(player, ParkourState.MANTLE, into);
                return;
            }
        }

        if (towardsWall
                && jump
                && (jumpPressed || ticksSinceGroundJump <= WALL_DASH_GROUND_JUMP_TICKS)
                && ParkourConfig.wallDashEnabled()
                && facing.dot(wall.scale(-1.0)) > WALL_DASH_FACING_DOT) {
            rechargeOnWall();
            wallDashSegment = 1;
            setState(player, ParkourState.WALL_DASH, wall);
        } else {
            if (jumpPressed) {
                if (shift && !bulletJumpUsed && !doubleJumpUsed && ParkourConfig.bulletJumpEnabled()) {
                    if (bulletJumpReady(player)) {
                        bulletJump(player);
                        return;
                    }
                    ParkourEffects.onBulletJumpCooling(player);
                }
                if (!doubleJumpUsed && ParkourConfig.doubleJumpEnabled()) {
                    doubleJump(player);
                    return;
                }
            }
            if (aim && hangTimer > 0.0) {
                if (wall != null && ParkourConfig.wallLatchEnabled()) {
                    rechargeOnWall();
                    setState(player, ParkourState.WALL_LATCH, wall);
                    return;
                }
                if (state != ParkourState.AIM_GLIDE && ParkourConfig.aimGlideEnabled()) {
                    setState(player, ParkourState.AIM_GLIDE, Vec3.ZERO);
                    return;
                }
            }
            if (state == ParkourState.NONE && shiftPressed && moved(player) >= JUMP_KICK_MIN_SPEED && ParkourConfig.jumpKickEnabled()) {
                setState(player, ParkourState.JUMP_KICK, ParkourPhysics.horizontalDirection(player.getDeltaMovement(), facing));
            }
        }
    }

    private static void tickRoll(LocalPlayer player) {
        int ticks = ParkourConfig.rollTicks();
        if (stateTicks > ticks) {
            setState(player, ParkourState.NONE, Vec3.ZERO);
        } else {
            double speed = ParkourConfig.rollSpeed() * Mth.lerp((double) stateTicks / (double) ticks, 1.0, ROLL_END_FRACTION);
            setHorizontal(player, stateDir.scale(speed));
        }
    }

    private static void tickSlide(LocalPlayer player, boolean onGround, boolean shift, Vec3 facing) {
        if (onGround) {
            slideSpeed *= ParkourConfig.slideFriction();
            if (shift && !(slideSpeed < SLIDE_END_SPEED)) {
                stateDir = stateDir.lerp(facing, SLIDE_STEER).normalize();
                setHorizontal(player, stateDir.scale(slideSpeed));
            } else {
                setState(player, ParkourState.NONE, Vec3.ZERO);
            }
        } else if (shift && ParkourConfig.jumpKickEnabled()) {
            setState(player, ParkourState.JUMP_KICK, stateDir);
        } else {
            setState(player, ParkourState.NONE, Vec3.ZERO);
        }
    }

    private static void tickJumpKick(LocalPlayer player, boolean onGround, boolean shift) {
        if (!onGround) {
            if (!shift) {
                setState(player, ParkourState.NONE, Vec3.ZERO);
            } else {
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x * JUMP_KICK_KEEP, v.y, v.z * JUMP_KICK_KEEP);
            }
        } else {
            double speed = moved(player);
            if (shift && speed >= SLIDE_END_SPEED && ParkourConfig.slideEnabled()) {
                startSlide(player, speed, stateDir);
            } else {
                setState(player, ParkourState.NONE, Vec3.ZERO);
            }
        }
    }

    private static void tickGlide(LocalPlayer player, boolean onGround, boolean aim, Vec3 facing) {
        if (!onGround && aim && !(hangTimer <= 0.0)) {
            Vec3 wall = ParkourPhysics.wallNormal(player, facing);
            if (wall != null && ParkourConfig.wallLatchEnabled()) {
                rechargeOnWall();
                setState(player, ParkourState.WALL_LATCH, wall);
            } else {
                hangTimer -= 1.0 / (double) ParkourConfig.glideTicks();
                Vec3 v = player.getDeltaMovement();
                double vy = v.y > 0.0 ? v.y * GLIDE_RISE_DAMPING : Math.max(v.y, -ParkourConfig.glideFallSpeed());
                player.setDeltaMovement(v.x * GLIDE_DRAG, vy, v.z * GLIDE_DRAG);
            }
        } else {
            setState(player, ParkourState.NONE, Vec3.ZERO);
        }
    }

    private static void tickLatch(LocalPlayer player, boolean onGround, boolean aim, boolean jumpPressed, Vec3 facing) {
        Vec3 wall = ParkourPhysics.wallNormal(player, facing);
        if (onGround || wall == null || !aim || hangTimer <= 0.0) {
            setState(player, ParkourState.NONE, Vec3.ZERO);
        } else if (jumpPressed) {
            wallJump(player, wall);
        } else {
            hangTimer -= 1.0 / (double) ParkourConfig.latchTicks();
            player.setDeltaMovement(wall.scale(-WALL_PRESS));
        }
    }

    private static void tickWallDash(
            LocalPlayer player,
            boolean onGround,
            boolean jump,
            boolean jumpPressed,
            boolean aim,
            Vec3 facing
    ) {
        Vec3 wall = ParkourPhysics.wallNormal(player, facing);
        if (onGround || wall == null) {
            setState(player, ParkourState.NONE, Vec3.ZERO);
        } else if (jumpPressed) {
            wallJump(player, wall);
        } else if (aim && hangTimer > 0.0 && ParkourConfig.wallLatchEnabled()) {
            setState(player, ParkourState.WALL_LATCH, wall);
        } else {
            int dashTicks = ParkourConfig.wallDashTicks();
            if (stateTicks > dashTicks * wallDashSegment) {
                int maxChain = ParkourConfig.wallDashMaxChain();
                if (!jump || (maxChain > 0 && wallDashSegment >= maxChain)) {
                    setState(player, ParkourState.NONE, Vec3.ZERO);
                    return;
                }
                ++wallDashSegment;
            }
            double speed = ParkourConfig.wallDashSpeed();
            Vec3 into = wall.scale(-1.0);
            Vec3 press = into.scale(WALL_PRESS);
            if (facing.dot(into) > VERTICAL_DASH_DOT) {
                player.setDeltaMovement(press.x, speed, press.z);
            } else {
                Vec3 along = new Vec3(wall.z, 0.0, -wall.x);
                if (facing.dot(along) < 0.0) {
                    along = along.scale(-1.0);
                }
                double progress = (double) (stateTicks - dashTicks * (wallDashSegment - 1)) / (double) dashTicks;
                double vy = Mth.lerp(progress, HORIZONTAL_DASH_START_RISE, HORIZONTAL_DASH_END_RISE);
                player.setDeltaMovement(along.x * speed + press.x, vy, along.z * speed + press.z);
            }
        }
    }

    private static void tickMantle(LocalPlayer player, boolean shift, boolean jumpPressed) {
        if (shift || stateTicks > MANTLE_MAX_TICKS) {
            setState(player, ParkourState.NONE, Vec3.ZERO);
        } else if (jumpPressed && !doubleJumpUsed && ParkourConfig.doubleJumpEnabled()) {
            doubleJump(player);
        } else if (player.getY() >= mantleTargetY) {
            player.setDeltaMovement(stateDir.scale(MANTLE_FORWARD_SPEED));
            setState(player, ParkourState.NONE, Vec3.ZERO);
        } else {
            player.setDeltaMovement(stateDir.x * WALL_PRESS, MANTLE_CLIMB_SPEED, stateDir.z * WALL_PRESS);
        }
    }

    private static void startSlide(LocalPlayer player, double speed, Vec3 fallback) {
        slideSpeed = Math.max(speed, ParkourConfig.slideSpeed());
        Vec3 direction = ParkourPhysics.horizontalDirection(player.getDeltaMovement(), fallback);
        setState(player, ParkourState.SLIDE, direction);
        setHorizontal(player, direction.scale(slideSpeed));
    }

    private static void bulletJump(LocalPlayer player) {
        Vec3 velocity = ParkourPhysics.launchVelocity(
                player.getYRot(),
                player.getXRot(),
                ParkourConfig.launchSpeed(),
                ParkourConfig.minVerticalSpeed()
        );
        if (state == ParkourState.SLIDE) {
            velocity = velocity.add(stateDir.scale(Math.min(slideSpeed, ParkourConfig.slideSpeed()) * ParkourPhysics.SLIDE_CARRY));
        }
        bulletJumpUsed = true;
        if (BulletJumpStamina.enabled()) {
            staminaAfterJump = Math.max(0.0f, stamina(player, 0.0f) - BulletJumpStamina.cost());
            lastBulletJumpTick = player.tickCount;
        }
        perform(player, Maneuver.BULLET_JUMP, velocity);
    }

    private static boolean bulletJumpReady(LocalPlayer player) {
        return BulletJumpStamina.canSpend(stamina(player, 0.0f));
    }

    private static float stamina(LocalPlayer player, float partialTick) {
        return BulletJumpStamina.level(staminaAfterJump, (float) (player.tickCount - lastBulletJumpTick) + partialTick);
    }

    static float bulletJumpStamina(LocalPlayer player, float partialTick) {
        return player == owner && available() && BulletJumpStamina.enabled() ? stamina(player, partialTick) : -1.0f;
    }

    static float bulletJumpFullFlash(LocalPlayer player, float partialTick) {
        if (bulletJumpStamina(player, partialTick) < 0.0f) {
            return 0.0f;
        }
        float sinceFull = (float) (player.tickCount - lastBulletJumpTick) + partialTick - BulletJumpStamina.fullAt(staminaAfterJump);
        return sinceFull >= 0.0f && sinceFull < (float) READY_FLASH_TICKS ? 1.0f - sinceFull / (float) READY_FLASH_TICKS : 0.0f;
    }

    private static void doubleJump(LocalPlayer player) {
        Vec3 current = player.getDeltaMovement();
        Vec3 steer = inputDirection(player).scale(DOUBLE_JUMP_STEER);
        doubleJumpUsed = true;
        perform(player, Maneuver.DOUBLE_JUMP, new Vec3(current.x + steer.x, ParkourConfig.doubleJumpSpeed(), current.z + steer.z));
    }

    private static void wallJump(LocalPlayer player, Vec3 wall) {
        Vec3 velocity = player.getLookAngle().scale(ParkourConfig.wallJumpSpeed());
        double into = velocity.dot(wall);
        if (into < 0.0) {
            velocity = velocity.subtract(wall.scale(into));
        }
        velocity = velocity.add(wall.scale(ParkourPhysics.WALL_JUMP_PUSH));
        if (velocity.y < ParkourPhysics.WALL_JUMP_MIN_VERTICAL) {
            velocity = new Vec3(velocity.x, ParkourPhysics.WALL_JUMP_MIN_VERTICAL, velocity.z);
        }
        perform(player, Maneuver.WALL_JUMP, velocity);
    }

    private static void perform(LocalPlayer player, Maneuver maneuver, Vec3 velocity) {
        setState(player, ParkourState.NONE, Vec3.ZERO);
        player.setDeltaMovement(velocity);
        send(new ParkourNetwork.ManeuverPayload(maneuver, velocity));
        ParkourEffects.onLocalManeuver(player, maneuver, velocity);
    }

    private static void setState(LocalPlayer player, ParkourState next, Vec3 direction) {
        if (next != state) {
            state = next;
            stateTicks = 0;
            stateDir = direction;
            ParkourData.set(player, next, direction);
            send(new ParkourNetwork.StatePayload(next, direction));
            ParkourEffects.onLocalState(player, next);
        }
    }

    private static void rechargeOnGround() {
        rechargeOnWall();
        hangTimer = 1.0;
    }

    private static void rechargeOnWall() {
        bulletJumpUsed = false;
        doubleJumpUsed = false;
        airRollUsed = false;
    }

    private static void setHorizontal(LocalPlayer player, Vec3 horizontal) {
        player.setDeltaMovement(horizontal.x, player.getDeltaMovement().y, horizontal.z);
    }

    private static double moved(LocalPlayer player) {
        return Math.sqrt(Mth.square(player.getX() - player.xo) + Mth.square(player.getZ() - player.zo));
    }

    private static Vec3 inputDirection(LocalPlayer player) {
        Input input = player.input;
        if (input == null || (input.forwardImpulse == 0.0f && input.leftImpulse == 0.0f)) {
            return Vec3.ZERO;
        }
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0.0, Mth.sin(yaw));
        return forward.scale(input.forwardImpulse).add(left.scale(input.leftImpulse)).normalize();
    }

    private static void send(CustomPacketPayload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(payload)) {
            PacketDistributor.sendToServer(payload);
        }
    }

    private static boolean available() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null
                && connection.hasChannel(ParkourNetwork.ManeuverPayload.TYPE)
                && BinderClientState.snapshot().passive().contains(WarframeBinderCatalog.TENNO_PARKOUR);
    }
}
