package com.jax.destiny2mc.progression;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Four-Currency Unified Player Wallet, 15-minute Mote of Light 2x XP Field Telemetry buff,
 * and 100% Knockout Exotic Ownership Registry.
 * Stored in persistent player data (preserving client-server optional sync compatibility)
 * and synchronized via WalletSyncPayload.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class PlayerWallet {
    public static final int CAP_GLIMMER = 100_000;
    public static final int CAP_MOD_COMPONENTS = 999;
    public static final int CAP_LEGENDARY_SHARDS = 500;
    public static final int CAP_ENHANCEMENT_CORES = 50;
    public static final int TELEMETRY_DURATION_TICKS = 15 * 60 * 20; // 15 minutes = 18,000 ticks

    private static final String ROOT = "AgelessWallet80";
    private static final String KEY_GLIMMER = "Glimmer";
    private static final String KEY_MOD_COMP = "ModComponents";
    private static final String KEY_SHARDS = "LegendaryShards";
    private static final String KEY_CORES = "EnhancementCores";
    private static final String KEY_TELEMETRY_UNTIL = "FieldTelemetryUntil";
    private static final String KEY_EXOTICS = "UnlockedExoticsSet";

    // Pure-Java client mirror populated exclusively by WalletSyncPayload handler (zero client imports)
    private static volatile int clientGlimmer = 0;
    private static volatile int clientModComponents = 0;
    private static volatile int clientLegendaryShards = 0;
    private static volatile int clientEnhancementCores = 0;
    private static volatile int clientTelemetryTicks = 0;
    private static volatile int clientGunsmithRank = 1;
    private static volatile int clientUnlockedExotics = 0;
    private static volatile Set<String> clientUnlockedExoticSet = Set.of();

    private PlayerWallet() {}

    private static CompoundTag root(Player player) {
        CompoundTag pdata = player.getPersistentData();
        if (!pdata.contains(ROOT, Tag.TAG_COMPOUND)) {
            pdata.put(ROOT, new CompoundTag());
        }
        return pdata.getCompound(ROOT);
    }

    public static int glimmer(Player p) {
        if (p == null) return 0;
        if (p.level().isClientSide()) return clientGlimmer;
        return Math.clamp(root(p).getInt(KEY_GLIMMER), 0, CAP_GLIMMER);
    }

    public static int modComponents(Player p) {
        if (p == null) return 0;
        if (p.level().isClientSide()) return clientModComponents;
        return Math.clamp(root(p).getInt(KEY_MOD_COMP), 0, CAP_MOD_COMPONENTS);
    }

    public static int legendaryShards(Player p) {
        if (p == null) return 0;
        if (p.level().isClientSide()) return clientLegendaryShards;
        return Math.clamp(root(p).getInt(KEY_SHARDS), 0, CAP_LEGENDARY_SHARDS);
    }

    public static int enhancementCores(Player p) {
        if (p == null) return 0;
        if (p.level().isClientSide()) return clientEnhancementCores;
        return Math.clamp(root(p).getInt(KEY_CORES), 0, CAP_ENHANCEMENT_CORES);
    }

    public static void addGlimmer(ServerPlayer p, int amount) {
        if (p == null || amount <= 0) return;
        CompoundTag r = root(p);
        r.putInt(KEY_GLIMMER, Math.clamp((long) r.getInt(KEY_GLIMMER) + amount, 0, CAP_GLIMMER));
        sync(p);
    }

    public static void addModComponents(ServerPlayer p, int amount) {
        if (p == null || amount <= 0) return;
        CompoundTag r = root(p);
        r.putInt(KEY_MOD_COMP, Math.clamp((long) r.getInt(KEY_MOD_COMP) + amount, 0, CAP_MOD_COMPONENTS));
        sync(p);
    }

    public static void addLegendaryShards(ServerPlayer p, int amount) {
        if (p == null || amount <= 0) return;
        CompoundTag r = root(p);
        r.putInt(KEY_SHARDS, Math.clamp((long) r.getInt(KEY_SHARDS) + amount, 0, CAP_LEGENDARY_SHARDS));
        sync(p);
    }

    public static void addEnhancementCores(ServerPlayer p, int amount) {
        if (p == null || amount <= 0) return;
        CompoundTag r = root(p);
        r.putInt(KEY_CORES, Math.clamp((long) r.getInt(KEY_CORES) + amount, 0, CAP_ENHANCEMENT_CORES));
        sync(p);
    }

    public static boolean canAfford(ServerPlayer p, int glimmerCost, int modCompCost, int shardCost, int coreCost) {
        if (p == null) return false;
        if (p.isCreative()) return true;
        return glimmer(p) >= glimmerCost
                && modComponents(p) >= modCompCost
                && legendaryShards(p) >= shardCost
                && enhancementCores(p) >= coreCost;
    }

    public static boolean spend(ServerPlayer p, int glimmerCost, int modCompCost, int shardCost, int coreCost) {
        if (!canAfford(p, glimmerCost, modCompCost, shardCost, coreCost)) return false;
        if (p.isCreative()) return true;
        CompoundTag r = root(p);
        if (glimmerCost > 0) r.putInt(KEY_GLIMMER, Math.max(0, r.getInt(KEY_GLIMMER) - glimmerCost));
        if (modCompCost > 0) r.putInt(KEY_MOD_COMP, Math.max(0, r.getInt(KEY_MOD_COMP) - modCompCost));
        if (shardCost > 0) r.putInt(KEY_SHARDS, Math.max(0, r.getInt(KEY_SHARDS) - shardCost));
        if (coreCost > 0) r.putInt(KEY_CORES, Math.max(0, r.getInt(KEY_CORES) - coreCost));
        sync(p);
        return true;
    }

    // --- Field Telemetry 2x Weapon XP Buff (Motes of Light) ---
    public static void activateFieldTelemetry(ServerPlayer p) {
        long now = p.serverLevel().getServer().overworld().getGameTime();
        CompoundTag r = root(p);
        long currentEnd = Math.max(now, r.getLong(KEY_TELEMETRY_UNTIL));
        r.putLong(KEY_TELEMETRY_UNTIL, Math.min(now + TELEMETRY_DURATION_TICKS * 2L, currentEnd + TELEMETRY_DURATION_TICKS));
        sync(p);
    }

    public static int telemetryTicksRemaining(ServerPlayer p) {
        long now = p.serverLevel().getServer().overworld().getGameTime();
        long until = root(p).getLong(KEY_TELEMETRY_UNTIL);
        return (int) Math.max(0L, until - now);
    }

    public static boolean hasFieldTelemetry(ServerPlayer p) {
        return telemetryTicksRemaining(p) > 0;
    }

    // --- 100% Knockout Exotic Registry ---
    public static Set<String> unlockedExotics(ServerPlayer p) {
        CompoundTag r = root(p);
        if (!r.contains(KEY_EXOTICS, Tag.TAG_LIST)) return Collections.emptySet();
        ListTag list = r.getList(KEY_EXOTICS, Tag.TAG_STRING);
        Set<String> out = new LinkedHashSet<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    public static boolean hasUnlockedExotic(ServerPlayer p, String id) {
        return unlockedExotics(p).contains(id);
    }

    public static boolean isExoticUnlockedCommon(Player p, String id) {
        if (p == null || id == null || id.isBlank()) return false;
        if (p.isCreative()) return true;
        if (p.level().isClientSide()) return clientUnlockedExoticSet.contains(id);
        if (p instanceof ServerPlayer sp) return hasUnlockedExotic(sp, id);
        return false;
    }

    public static void markExoticUnlocked(ServerPlayer p, String id) {
        if (p == null || id == null || id.isBlank()) return;
        CompoundTag r = root(p);
        Set<String> existing = new LinkedHashSet<>(unlockedExotics(p));
        if (existing.add(id)) {
            ListTag list = new ListTag();
            for (String s : existing) list.add(StringTag.valueOf(s));
            r.put(KEY_EXOTICS, list);
            sync(p);
        }
    }

    public static void markExoticsUnlocked(ServerPlayer p, Collection<String> ids) {
        if (p == null || ids == null || ids.isEmpty()) return;
        CompoundTag r = root(p);
        Set<String> existing = new LinkedHashSet<>(unlockedExotics(p));
        if (existing.addAll(ids)) {
            ListTag list = new ListTag();
            for (String s : existing) list.add(StringTag.valueOf(s));
            r.put(KEY_EXOTICS, list);
            sync(p);
        }
    }

    public static int accountGunsmithRank(ServerPlayer p) {
        int careerLevel = com.jax.destiny2mc.binder.progression.CareerProgress.level(p);
        if (careerLevel >= 40) return 5;
        if (careerLevel >= 30) return 4;
        if (careerLevel >= 20) return 3;
        if (careerLevel >= 10) return 2;
        return 1;
    }

    public static int gunsmithCapacityFloor(int gunsmithRank) {
        return Math.clamp(gunsmithRank, 1, 5) * 5; // 5, 10, 15, 20, 25
    }

    public static void sync(ServerPlayer p) {
        if (p == null || p instanceof FakePlayer) return;
        Set<String> unlocked = unlockedExotics(p);
        PacketDistributor.sendToPlayer(p, new ProgressionPayloads.WalletSyncPayload(
                glimmer(p),
                modComponents(p),
                legendaryShards(p),
                enhancementCores(p),
                telemetryTicksRemaining(p),
                accountGunsmithRank(p),
                unlocked.size(),
                List.copyOf(unlocked)
        ));
    }

    public static void applyClientSync(int glimmer, int modComp, int shards, int cores,
                                       int telemetryTicks, int gunsmithRank, int unlockedExotics,
                                       List<String> unlockedExoticIds) {
        clientGlimmer = glimmer;
        clientModComponents = modComp;
        clientLegendaryShards = shards;
        clientEnhancementCores = cores;
        clientTelemetryTicks = telemetryTicks;
        clientGunsmithRank = gunsmithRank;
        clientUnlockedExotics = unlockedExotics;
        clientUnlockedExoticSet = unlockedExoticIds != null ? Set.copyOf(unlockedExoticIds) : Set.of();
    }

    public static int clientTelemetryTicks() { return clientTelemetryTicks; }
    public static int clientGunsmithRank() { return clientGunsmithRank; }
    public static int clientUnlockedExotics() { return clientUnlockedExotics; }

    // --- Event Faucets & Lifecycle ---
    @SubscribeEvent
    public static void onAmethystGeodeBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp) || sp.isCreative()) return;
        BlockState state = event.getState();
        if (state.is(Blocks.AMETHYST_CLUSTER)) {
            addGlimmer(sp, 45);
            if (sp.getRandom().nextFloat() < 0.22f) {
                addEnhancementCores(sp, 1);
                sp.displayClientMessage(Component.literal("+1 Enhancement Core (Geode Matrix Resonance)"), true);
            }
        } else if (state.is(Blocks.LARGE_AMETHYST_BUD) || state.is(Blocks.MEDIUM_AMETHYST_BUD)) {
            addGlimmer(sp, 15);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            if (clientTelemetryTicks > 0) clientTelemetryTicks--;
            return;
        }
        if (event.getEntity() instanceof ServerPlayer sp && sp.tickCount % 100 == 0) {
            if (hasFieldTelemetry(sp)) sync(sp);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(ROOT, Tag.TAG_COMPOUND)) {
            event.getEntity().getPersistentData().put(ROOT, old.getCompound(ROOT).copy());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }
}
