package com.jax.destiny2mc.tenno.parkour;

import com.jax.destiny2mc.binder.BinderState;
import com.jax.destiny2mc.binder.WarframeBinderCatalog;
import com.jax.destiny2mc.frontier.CombatRules;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class ServerParkour {
    public static final AttachmentType<ServerData> DATA = AttachmentType.builder(ServerData::new).build();

    private static final int MIN_TICKS_BETWEEN_MANEUVERS = 4;
    private static final int STAMINA_SLACK_TICKS = 2;
    private static final int GROUNDED_TICKS_TO_CLEAR = 5;
    private static final double BROADCAST_RANGE_SQR = 128.0 * 128.0;
    private static final double BLAST_RADIUS = 3.0;
    private static final float BLAST_KNOCKBACK = 0.5f;
    private static final float KICK_KNOCKBACK = 0.8f;
    private static final int ROLL_GRACE_TICKS = 2;

    private ServerParkour() {
    }

    public static void registerAttachments(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper ->
                helper.register(ResourceLocation.fromNamespaceAndPath("destiny2mc", "server_parkour_data"), DATA)
        );
    }

    public static boolean hasParkourPassive(ServerPlayer player) {
        return BinderState.hasPassive(player, WarframeBinderCatalog.TENNO_PARKOUR);
    }

    public static void onManeuver(ParkourNetwork.ManeuverPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!hasParkourPassive(player) || !ParkourPhysics.canManeuver(player) || !enabled(payload.maneuver())) {
            return;
        }
        Vec3 velocity = payload.velocity();
        double max = ParkourPhysics.maxReportedSpeed(payload.maneuver());
        if (!Double.isFinite(velocity.lengthSqr()) || velocity.lengthSqr() > max * max) {
            return;
        }
        ServerData data = player.getData(DATA);
        long now = player.level().getGameTime();
        long last = data.lastManeuverTick.getOrDefault(payload.maneuver(), -4611686018427387904L);
        if (now - last >= MIN_TICKS_BETWEEN_MANEUVERS
                && (payload.maneuver() != Maneuver.BULLET_JUMP || data.spendStamina(now))) {
            data.lastManeuverTick.put(payload.maneuver(), now);
            data.protectLanding();
            player.resetFallDistance();
            ParkourSounds.play(player, payload.maneuver());
            if (payload.maneuver() == Maneuver.BULLET_JUMP) {
                blast(player);
            }
            broadcast(player, new ParkourNetwork.RemoteManeuverPayload(player.getId(), payload.maneuver(), velocity));
        }
    }

    public static void onState(ParkourNetwork.StatePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ParkourState state = payload.state();
        if (state != ParkourState.NONE && (!hasParkourPassive(player) || !ParkourPhysics.canManeuver(player) || !enabled(state))) {
            return;
        }
        Vec3 direction = payload.direction();
        if (!Double.isFinite(direction.lengthSqr()) || direction.lengthSqr() > 1.5) {
            direction = Vec3.ZERO;
        }
        ServerData data = player.getData(DATA);
        long now = player.level().getGameTime();
        if (state == ParkourState.ROLL) {
            if (now - data.lastRollTick < (long) ParkourConfig.rollTicks()) {
                return;
            }
            data.lastRollTick = now;
            data.rollUntil = now + (long) ParkourConfig.rollTicks() + ROLL_GRACE_TICKS;
        }
        ParkourSounds.play(player, state);
        if (state.airborne() || state == ParkourState.ROLL) {
            data.protectLanding();
            player.resetFallDistance();
        }
        data.kicked.clear();
        ParkourData.set(player, state, direction);
        broadcast(player, new ParkourNetwork.RemoteStatePayload(player.getId(), state, direction));
    }

    private static boolean enabled(Maneuver maneuver) {
        return switch (maneuver) {
            case BULLET_JUMP -> ParkourConfig.bulletJumpEnabled();
            case DOUBLE_JUMP -> ParkourConfig.doubleJumpEnabled();
            case WALL_JUMP -> ParkourConfig.wallDashEnabled() || ParkourConfig.wallLatchEnabled();
        };
    }

    private static boolean enabled(ParkourState state) {
        return switch (state) {
            case NONE -> true;
            case SLIDE -> ParkourConfig.slideEnabled();
            case JUMP_KICK -> ParkourConfig.jumpKickEnabled();
            case ROLL -> ParkourConfig.rollEnabled();
            case AIM_GLIDE -> ParkourConfig.aimGlideEnabled();
            case WALL_DASH -> ParkourConfig.wallDashEnabled();
            case WALL_LATCH -> ParkourConfig.wallLatchEnabled();
            case MANTLE -> ParkourConfig.mantleEnabled();
        };
    }

    private static void blast(ServerPlayer player) {
        float damage = (float) ParkourConfig.blastDamage();
        if (damage <= 0.0f) {
            return;
        }
        for (LivingEntity target : player.level().getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(BLAST_RADIUS),
                t -> canHit(player, t)
        )) {
            double distance = target.distanceTo(player);
            if (distance > BLAST_RADIUS) {
                continue;
            }
            DamageSource source = player.damageSources().explosion(player, player);
            float dealt = damage * (float) (1.0 - distance / BLAST_RADIUS);
            target.hurt(source, dealt);
            target.knockback(BLAST_KNOCKBACK, player.getX() - target.getX(), player.getZ() - target.getZ());
        }
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target) {
        return !(target == player
                || !target.isAlive()
                || target.isSpectator()
                || player.isAlliedTo(target)
                || (target instanceof ArmorStand stand && stand.isMarker())
                || (target instanceof OwnableEntity pet && pet.getOwner() == player))
                && CombatRules.canDamage(player, target);
    }

    private static void kick(ServerPlayer player, ServerData data) {
        Vec3 direction = ParkourData.of(player).direction();
        float damage = (float) ParkourConfig.jumpKickDamage();
        for (LivingEntity target : player.level().getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(0.3),
                t -> canHit(player, t)
        )) {
            if (!data.kicked.add(target.getId())) {
                continue;
            }
            if (damage > 0.0f) {
                DamageSource source = player.damageSources().playerAttack(player);
                target.hurt(source, damage);
            }
            target.knockback(KICK_KNOCKBACK, -direction.x, -direction.z);
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    public static void handleFall(ServerPlayer player, LivingFallEvent event) {
        ServerData data = player.getExistingDataOrNull(DATA);
        if (data != null && data.protectLanding) {
            data.clearProtection();
            float multiplier = (float) ParkourConfig.fallDamageMultiplier();
            if (multiplier <= 0.0f) {
                event.setCanceled(true);
            } else {
                event.setDamageMultiplier(event.getDamageMultiplier() * multiplier);
            }
        }
    }

    public static boolean isRolling(ServerPlayer player) {
        ServerData data = player.getExistingDataOrNull(DATA);
        return data != null
                && ParkourData.stateOf(player) == ParkourState.ROLL
                && player.level().getGameTime() <= data.rollUntil;
    }

    public static void applyRollDamageReduction(ServerPlayer player, LivingIncomingDamageEvent event) {
        if (isRolling(player)) {
            event.setAmount(event.getAmount() * (1.0f - (float) ParkourConfig.rollDamageReduction()));
        }
    }

    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isRolling(player)) {
            event.setCanceled(true);
        }
    }

    public static void tickPlayer(ServerPlayer player) {
        ParkourState currentState = ParkourData.stateOf(player);
        if (!hasParkourPassive(player)) {
            if (currentState != ParkourState.NONE) {
                ParkourData.set(player, ParkourState.NONE, Vec3.ZERO);
                broadcast(player, new ParkourNetwork.RemoteStatePayload(player.getId(), ParkourState.NONE, Vec3.ZERO));
            }
            return;
        }
        if (currentState.airborne()) {
            player.resetFallDistance();
        }
        ServerData data = player.getExistingDataOrNull(DATA);
        if (data == null) {
            return;
        }
        if (currentState == ParkourState.JUMP_KICK && ParkourConfig.jumpKickEnabled()) {
            kick(player, data);
        }
        if (data.protectLanding) {
            if (player.isSpectator()
                    || player.getAbilities().flying
                    || player.isFallFlying()
                    || player.isPassenger()
                    || player.isInWater()
                    || player.onClimbable()) {
                data.clearProtection();
            } else if (!player.onGround()) {
                data.groundedTicks = 0;
            } else if (++data.groundedTicks >= GROUNDED_TICKS_TO_CLEAR) {
                data.clearProtection();
            }
        }
    }

    private static void broadcast(ServerPlayer player, CustomPacketPayload payload) {
        ServerLevel level = player.serverLevel();
        for (ServerPlayer other : level.players()) {
            if (other == player || other.distanceToSqr(player) > BROADCAST_RANGE_SQR || !other.connection.hasChannel(payload)) {
                continue;
            }
            PacketDistributor.sendToPlayer(other, payload);
        }
    }

    public static final class ServerData {
        final Map<Maneuver, Long> lastManeuverTick = new EnumMap<>(Maneuver.class);
        long lastRollTick = -4611686018427387904L;
        long rollUntil = -4611686018427387904L;
        boolean protectLanding;
        int groundedTicks;
        final IntSet kicked = new IntOpenHashSet();
        float staminaAfterJump = 1.0f;
        long lastBulletJumpTick = -4611686018427387904L;

        private ServerData() {
        }

        boolean spendStamina(long now) {
            if (!BulletJumpStamina.enabled()) {
                return true;
            }
            float level = BulletJumpStamina.level(this.staminaAfterJump, now - this.lastBulletJumpTick + STAMINA_SLACK_TICKS);
            if (!BulletJumpStamina.canSpend(level)) {
                return false;
            }
            this.staminaAfterJump = Math.max(0.0f, level - BulletJumpStamina.cost());
            this.lastBulletJumpTick = now;
            return true;
        }

        void protectLanding() {
            this.protectLanding = true;
            this.groundedTicks = 0;
        }

        void clearProtection() {
            this.protectLanding = false;
            this.groundedTicks = 0;
        }
    }
}
