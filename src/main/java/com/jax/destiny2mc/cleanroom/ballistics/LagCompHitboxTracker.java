package com.jax.destiny2mc.cleanroom.ballistics;

import com.jax.destiny2mc.cleanroom.config.CleanroomConfig;
import com.jax.destiny2mc.entity.VexGoblinEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.WeakHashMap;

/**
 * Server-authoritative historical AABB ring buffer for PvP latency compensation and
 * deterministic weak-point (headshot / radiolarian core) geometry evaluation.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class LagCompHitboxTracker {
    private static final int MAX_SNAPSHOT_TICKS = Math.max(2, (CleanroomConfig.MAX_LAG_COMPENSATION_MS + 49) / 50 + 2);
    private static final WeakHashMap<Player, ArrayDeque<Snapshot>> HISTORY = new WeakHashMap<>();

    public record Snapshot(Vec3 pos, AABB bounds, Vec3 velocity) {}

    private LagCompHitboxTracker() {}

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isSpectator() || !player.isAlive()) {
            HISTORY.remove(player);
            return;
        }
        ArrayDeque<Snapshot> deque = HISTORY.computeIfAbsent(player, unused -> new ArrayDeque<>(MAX_SNAPSHOT_TICKS + 1));
        Vec3 prevPos = deque.isEmpty() ? new Vec3(player.xOld, player.yOld, player.zOld) : deque.peekFirst().pos();
        Vec3 currPos = player.position();
        Vec3 vel = currPos.subtract(prevPos);
        deque.addFirst(new Snapshot(currPos, player.getBoundingBox(), vel));
        while (deque.size() > MAX_SNAPSHOT_TICKS) {
            deque.removeLast();
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HISTORY.remove(event.getEntity());
    }

    public static Vec3 estimateVelocity(Player player) {
        ArrayDeque<Snapshot> deque = HISTORY.get(player);
        if (deque != null && !deque.isEmpty()) {
            return deque.peekFirst().velocity();
        }
        return new Vec3(player.getX() - player.xOld, player.getY() - player.yOld, player.getZ() - player.zOld);
    }

    public static AABB resolveTargetBounds(Entity target, Entity attacker, double inflatePadding) {
        AABB box = target.getBoundingBox();
        if (target instanceof ServerPlayer targetPlayer && attacker instanceof ServerPlayer shooterPlayer) {
            ArrayDeque<Snapshot> deque = HISTORY.get(targetPlayer);
            if (deque != null && !deque.isEmpty()) {
                int rewindTicks = Mth.clamp(Math.round(shooterPlayer.connection.latency() / 50.0f), 0, deque.size() - 1);
                Iterator<Snapshot> it = deque.iterator();
                Snapshot chosen = deque.peekFirst();
                for (int i = 0; i <= rewindTicks && it.hasNext(); i++) {
                    chosen = it.next();
                }
                box = chosen.bounds().expandTowards(chosen.velocity().scale(0.35));
            }
        }
        return box.inflate(inflatePadding);
    }

    public static boolean isWeakPointHit(LivingEntity target, Vec3 hitWorldPos, AABB resolvedBox) {
        double relY = hitWorldPos.y - resolvedBox.minY;
        double height = Math.max(0.1, resolvedBox.getYsize());
        if (target instanceof VexGoblinEntity) {
            return relY >= height * 0.32 && relY <= height * 0.64;
        }
        double eyeRel = target.getEyeHeight();
        if (relY >= eyeRel - 0.24 && relY <= eyeRel + 0.28) {
            return true;
        }
        return relY >= height * 0.72;
    }
}
