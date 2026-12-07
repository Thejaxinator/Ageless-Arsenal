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
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Thread-safe historical AABB ring buffer for PvP latency compensation and
 * deterministic weak-point (headshot / radiolarian core) geometry evaluation.
 * Isolates client (Render thread) and server (Server thread) player histories to
 * prevent cross-thread WeakHashMap / ArrayDeque corruption in Singleplayer & LAN.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class LagCompHitboxTracker {
    private static final int MAX_SNAPSHOT_TICKS = Math.max(2, (CleanroomConfig.MAX_LAG_COMPENSATION_MS + 49) / 50 + 2);
    private static final Map<Player, ArrayDeque<Snapshot>> SERVER_HISTORY =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Player, ArrayDeque<Snapshot>> CLIENT_HISTORY =
            Collections.synchronizedMap(new WeakHashMap<>());

    public record Snapshot(Vec3 pos, AABB bounds, Vec3 velocity) {}

    private LagCompHitboxTracker() {}

    private static Map<Player, ArrayDeque<Snapshot>> historyFor(Player player) {
        return player.level().isClientSide() ? CLIENT_HISTORY : SERVER_HISTORY;
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Map<Player, ArrayDeque<Snapshot>> history = historyFor(player);
        if (player.isSpectator() || !player.isAlive()) {
            history.remove(player);
            return;
        }
        ArrayDeque<Snapshot> deque = history.computeIfAbsent(
                player, unused -> new ArrayDeque<>(MAX_SNAPSHOT_TICKS + 1));
        synchronized (deque) {
            Snapshot first = deque.peekFirst();
            Vec3 prevPos = first == null
                    ? new Vec3(player.xOld, player.yOld, player.zOld)
                    : first.pos();
            Vec3 currPos = player.position();
            Vec3 vel = currPos.subtract(prevPos);
            deque.addFirst(new Snapshot(currPos, player.getBoundingBox(), vel));
            while (deque.size() > MAX_SNAPSHOT_TICKS) {
                if (deque.pollLast() == null) {
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        SERVER_HISTORY.remove(player);
        CLIENT_HISTORY.remove(player);
    }

    public static Vec3 estimateVelocity(Player player) {
        ArrayDeque<Snapshot> deque = historyFor(player).get(player);
        if (deque != null) {
            synchronized (deque) {
                Snapshot first = deque.peekFirst();
                if (first != null) {
                    return first.velocity();
                }
            }
        }
        return new Vec3(player.getX() - player.xOld, player.getY() - player.yOld, player.getZ() - player.zOld);
    }

    public static AABB resolveTargetBounds(Entity target, Entity attacker, double inflatePadding) {
        AABB box = target.getBoundingBox();
        if (target instanceof ServerPlayer targetPlayer && attacker instanceof ServerPlayer shooterPlayer) {
            ArrayDeque<Snapshot> deque = SERVER_HISTORY.get(targetPlayer);
            if (deque != null) {
                synchronized (deque) {
                    Snapshot chosen = deque.peekFirst();
                    if (chosen != null) {
                        int rewindTicks = Mth.clamp(
                                Math.round(shooterPlayer.connection.latency() / 50.0f),
                                0,
                                deque.size() - 1);
                        Iterator<Snapshot> it = deque.iterator();
                        for (int i = 0; i <= rewindTicks && it.hasNext(); i++) {
                            Snapshot next = it.next();
                            if (next != null) {
                                chosen = next;
                            }
                        }
                        box = chosen.bounds().expandTowards(chosen.velocity().scale(0.35));
                    }
                }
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
