package com.jax.destiny2mc.frontier;

import com.jax.destiny2mc.progression.ProgressionItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Boss bars & normalized Foundry rewards for field/stronghold/sigil bosses without duplicate raw Exotic Engram bypasses. */
@EventBusSubscriber(modid = "destiny2mc")
public final class FrontierEvents {
    private static final Map<UUID, ServerBossEvent> bars = new HashMap<>();

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 10 != 0) return;
        Set<UUID> seen = new HashSet<>();
        for (ServerLevel l : e.getServer().getAllLevels()) {
            for (Entity entity : l.getAllEntities()) {
                if (!(entity instanceof LivingEntity mob) || mob instanceof FrontierMob || !mob.isAlive() || !com.jax.destiny2mc.binder.FactionEnemies.isBoss(mob)) {
                    continue;
                }
                UUID id = mob.getUUID();
                seen.add(id);
                ServerBossEvent bar = bars.computeIfAbsent(id, k ->
                        new ServerBossEvent(mob.getName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS));
                bar.setProgress(Math.max(0, Math.min(1, mob.getHealth() / mob.getMaxHealth())));
                for (ServerPlayer p : l.players()) {
                    if (p.distanceTo(mob) < 64) bar.addPlayer(p);
                    else bar.removePlayer(p);
                }
                for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) {
                    if (p.level() != l || p.isRemoved()) bar.removePlayer(p);
                }
            }
        }
        bars.entrySet().removeIf(x -> {
            if (seen.contains(x.getKey())) return false;
            x.getValue().removeAllPlayers();
            return true;
        });
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        LivingEntity mob = e.getEntity();
        if (mob.level().isClientSide || mob instanceof FrontierMob || !com.jax.destiny2mc.binder.FactionEnemies.isBoss(mob)) return;
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
        boolean raidTier = "oryx_boss".equals(id) || "atheon_boss".equals(id);
        mob.spawnAtLocation(new ItemStack(FrontierContent.item("conquest_token"), raidTier ? 4 : 2));
        mob.spawnAtLocation(new ItemStack(ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA), raidTier ? 2 : 1));
        if (raidTier) {
            mob.spawnAtLocation(new ItemStack(ProgressionItems.item(ProgressionItems.POLARIZATION_CORE), 1));
        }
    }

    @SubscribeEvent
    public static void scaling(LivingIncomingDamageEvent e) {
        float scale = e.getEntity().getPersistentData().getFloat("frontier_damage_scale");
        if (scale > 1) e.setAmount(e.getAmount() / scale);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        for (var b : bars.values()) b.removeAllPlayers();
        bars.clear();
    }
}
