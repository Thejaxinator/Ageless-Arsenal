package com.jax.destiny2mc.tenno.parkour.client;

import com.jax.destiny2mc.tenno.parkour.Maneuver;
import com.jax.destiny2mc.tenno.parkour.ParkourClientBridge;
import com.jax.destiny2mc.tenno.parkour.ParkourConfig;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourNetwork;
import com.jax.destiny2mc.tenno.parkour.ParkourPhysics;
import com.jax.destiny2mc.tenno.parkour.ParkourSounds;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class ParkourEffects {
    private static final Vector3f UP = new Vector3f(0.0f, 1.0f, 0.0f);
    private static final float BULLET_SPIN_TICKS = 14.0f;
    private static final float FLIP_TICKS = 10.0f;
    private static final float UPRIGHT_FROM = 0.55f;
    private static final float LEAN_IN_TICKS = 3.0f;
    private static final int BURST_PARTICLES = 16;

    private static final Int2ObjectMap<OneShot> ONE_SHOTS = new Int2ObjectOpenHashMap<>();
    private static final Set<Player> PUSHED = Collections.newSetFromMap(new IdentityHashMap<>());

    private ParkourEffects() {
    }

    static void bindNetworkHandlers() {
        ParkourClientBridge.bind(ParkourEffects::onRemoteManeuver, ParkourEffects::onRemoteState);
    }

    @Nullable
    public static Maneuver activeManeuver(Player player) {
        OneShot shot = ONE_SHOTS.get(player.getId());
        if (shot == null) {
            return null;
        }
        if ((float) (player.tickCount - shot.startTick) > shot.duration()) {
            return null;
        }
        return shot.maneuver;
    }

    static void onLocalManeuver(LocalPlayer player, Maneuver maneuver, Vec3 velocity) {
        ParkourSounds.play(player, maneuver);
        startOneShot(player, maneuver, velocity);
    }

    static void onBulletJumpCooling(LocalPlayer player) {
        Level level = player.level();
        double y = player.getY() + 0.1;
        for (int i = 0; i < 6; ++i) {
            double angle = (Math.PI * 2.0) * (double) i / 6.0;
            level.addParticle(ParticleTypes.SMOKE, player.getX(), y, player.getZ(),
                    Math.cos(angle) * 0.06, 0.01, Math.sin(angle) * 0.06);
        }
    }

    static void onLocalState(LocalPlayer player, ParkourState state) {
        ParkourSounds.play(player, state);
        stateStartParticles(player, state);
    }

    public static void onRemoteManeuver(ParkourNetwork.RemoteManeuverPayload payload) {
        Player player = playerById(payload.entityId());
        if (player != null) {
            startOneShot(player, payload.maneuver(), payload.velocity());
        }
    }

    public static void onRemoteState(ParkourNetwork.RemoteStatePayload payload) {
        Player player = playerById(payload.entityId());
        if (player != null) {
            ParkourData.set(player, payload.state(), payload.direction());
            stateStartParticles(player, payload.state());
        }
    }

    @Nullable
    private static Player playerById(int id) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        Entity entity = level.getEntity(id);
        return entity instanceof Player player ? player : null;
    }

    private static void startOneShot(Player player, Maneuver maneuver, Vec3 velocity) {
        Vec3 fallback = ParkourPhysics.horizontalFacing(player.getYRot());
        Quaternionf alignment = new Quaternionf();
        Vector3f axis = new Vector3f();
        switch (maneuver) {
            case BULLET_JUMP -> {
                Vector3f direction = velocity.lengthSqr() < 1.0E-6 ? new Vector3f(UP) : velocity.toVector3f().normalize();
                alignment.rotationTo(UP, direction);
                burst(player, true);
            }
            case DOUBLE_JUMP, WALL_JUMP -> {
                axis.set(flipAxis(ParkourPhysics.horizontalDirection(velocity, fallback)));
                burst(player, false);
            }
        }
        ONE_SHOTS.put(player.getId(), new OneShot(maneuver, player.tickCount, alignment, axis));
    }

    private static Vector3f flipAxis(Vec3 forward) {
        return new Vector3f((float) forward.z, 0.0f, (float) (-forward.x));
    }

    private static void burst(Player player, boolean big) {
        Level level = player.level();
        double x = player.getX();
        double y = player.getY() + 0.1;
        double z = player.getZ();
        if (big) {
            level.addParticle(ParticleTypes.GUST_EMITTER_SMALL, x, y, z, 0.0, 0.0, 0.0);
        }
        int count = big ? BURST_PARTICLES : 8;
        double speed = big ? 0.25 : 0.12;
        for (int i = 0; i < count; ++i) {
            double angle = (Math.PI * 2.0) * (double) i / (double) count;
            level.addParticle(ParticleTypes.CLOUD, x, y, z,
                    Math.cos(angle) * speed, 0.02, Math.sin(angle) * speed);
        }
    }

    private static void stateStartParticles(Player player, ParkourState state) {
        switch (state) {
            case SLIDE, ROLL -> dust(player, 6);
            case WALL_LATCH, WALL_DASH -> wallDust(player, 6);
            default -> {
            }
        }
    }

    private static void dust(Player player, int count) {
        BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
        BlockState ground = player.level().getBlockState(below);
        if (!ground.isAir()) {
            BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, ground);
            for (int i = 0; i < count; ++i) {
                player.level().addParticle(
                        particle,
                        player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.6,
                        player.getY() + 0.05,
                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.6,
                        0.0, 0.05, 0.0
                );
            }
        }
    }

    private static void wallDust(Player player, int count) {
        Vec3 normal = ParkourData.of(player).direction();
        BlockPos wallPos = BlockPos.containing(
                player.getX() - normal.x * 0.6,
                player.getY(0.5),
                player.getZ() - normal.z * 0.6
        );
        BlockState wall = player.level().getBlockState(wallPos);
        if (!wall.isAir()) {
            BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, wall);
            for (int i = 0; i < count; ++i) {
                player.level().addParticle(
                        particle,
                        player.getX() - normal.x * 0.3,
                        player.getY(player.getRandom().nextDouble()),
                        player.getZ() - normal.z * 0.3,
                        0.0, 0.0, 0.0
                );
            }
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        ObjectIterator<Int2ObjectMap.Entry<OneShot>> it = ONE_SHOTS.int2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            Int2ObjectMap.Entry<OneShot> entry = it.next();
            OneShot shot = entry.getValue();
            Entity entity = level.getEntity(entry.getIntKey());
            if (!(entity instanceof Player player) || (float) (player.tickCount - shot.startTick) > shot.duration()) {
                it.remove();
                continue;
            }
            if (shot.maneuver == Maneuver.BULLET_JUMP) {
                level.addParticle(ParticleTypes.CLOUD, player.getX(), player.getY(0.5), player.getZ(), 0.0, 0.0, 0.0);
            }
        }
        for (AbstractClientPlayer player : level.players()) {
            if (ParkourData.stateOf(player) == ParkourState.NONE) {
                continue;
            }
            ParkourData data = ParkourData.of(player);
            int age = player.tickCount - data.startTick();
            switch (data.state()) {
                case SLIDE -> dust(player, 1);
                case WALL_DASH -> {
                    if (age % 2 == 0) {
                        wallDust(player, 1);
                    }
                }
                case AIM_GLIDE -> {
                    if (age % 4 == 0) {
                        level.addParticle(ParticleTypes.CLOUD, player.getX(), player.getY(0.5), player.getZ(), 0.0, 0.0, 0.0);
                    }
                }
                default -> {
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        float partialTick = event.getPartialTick();
        OneShot shot = ONE_SHOTS.get(player.getId());
        boolean hasState = ParkourData.stateOf(player) != ParkourState.NONE;
        if (hasState || shot != null) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            PUSHED.add(player);
            if (hasState) {
                applyState(pose, player, ParkourData.of(player), partialTick);
            }
            if (shot != null) {
                shot.apply(pose, player, partialTick);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (PUSHED.remove(player)) {
            event.getPoseStack().popPose();
        }
    }

    private static void applyState(PoseStack pose, Player player, ParkourData data, float partialTick) {
        float age = (float) (player.tickCount - data.startTick()) + partialTick;
        float weight = Mth.clamp(age / LEAN_IN_TICKS, 0.0f, 1.0f);
        Vec3 forward = ParkourPhysics.horizontalFacing(Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot));
        Vec3 normal = data.direction();
        switch (data.state()) {
            case SLIDE -> lean(pose, 0.0f, tiltTowards(forward, -35.0f), weight);
            case ROLL -> {
                int ticks = ParkourConfig.rollTicks();
                float progress = Mth.clamp(age / (float) ticks, 0.0f, 1.0f);
                float half = player.getBbHeight() * 0.5f;
                pose.translate(0.0f, half - 0.5f * Mth.sin(progress * Mth.PI), 0.0f);
                pose.mulPose(new Quaternionf().rotationAxis(progress * Mth.TWO_PI, flipAxis(normal)));
                pose.translate(0.0f, -half, 0.0f);
            }
            case WALL_LATCH -> lean(pose, 0.0f, tiltTowards(normal, 12.0f), weight);
            case WALL_DASH -> lean(pose, 0.0f, tiltTowards(normal, 25.0f), weight);
            case AIM_GLIDE -> lean(pose, player.getBbHeight() * 0.5f, tiltTowards(forward, 20.0f), weight);
            case JUMP_KICK -> lean(pose, player.getBbHeight() * 0.5f, tiltTowards(forward, -25.0f), weight);
            case MANTLE -> lean(pose, 0.0f, tiltTowards(forward, 15.0f), weight);
            case NONE -> {
            }
        }
    }

    private static Quaternionf tiltTowards(Vec3 direction, float degrees) {
        return new Quaternionf().rotationAxis(degrees * Mth.DEG_TO_RAD, flipAxis(direction));
    }

    private static void lean(PoseStack pose, float pivotHeight, Quaternionf tilt, float weight) {
        pose.translate(0.0f, pivotHeight, 0.0f);
        pose.mulPose(new Quaternionf().slerp(tilt, weight));
        pose.translate(0.0f, -pivotHeight, 0.0f);
    }

    public static void clear() {
        ONE_SHOTS.clear();
        PUSHED.clear();
    }

    private static float smoothstep(float t) {
        float x = Mth.clamp(t, 0.0f, 1.0f);
        return x * x * (3.0f - 2.0f * x);
    }

    private static float easeOut(float t) {
        float inverse = 1.0f - t;
        return 1.0f - inverse * inverse * inverse;
    }

    private record OneShot(Maneuver maneuver, int startTick, Quaternionf alignment, Vector3f axis) {
        float duration() {
            return this.maneuver == Maneuver.BULLET_JUMP ? BULLET_SPIN_TICKS : FLIP_TICKS;
        }

        void apply(PoseStack pose, Player player, float partialTick) {
            float progress = ((float) (player.tickCount - this.startTick) + partialTick) / this.duration();
            if (progress >= 0.0f && progress < 1.0f) {
                float half = player.getBbHeight() * 0.5f;
                pose.translate(0.0f, half, 0.0f);
                if (this.maneuver == Maneuver.BULLET_JUMP) {
                    float tilt = 1.0f - smoothstep((progress - UPRIGHT_FROM) / (1.0f - UPRIGHT_FROM));
                    pose.mulPose(new Quaternionf().slerp(this.alignment, tilt));
                    pose.mulPose(new Quaternionf().rotationY(easeOut(progress) * Mth.TWO_PI));
                } else {
                    pose.mulPose(new Quaternionf().rotationAxis(easeOut(progress) * Mth.TWO_PI, this.axis));
                }
                pose.translate(0.0f, -half, 0.0f);
            }
        }
    }
}
