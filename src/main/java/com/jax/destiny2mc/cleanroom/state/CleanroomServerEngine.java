package com.jax.destiny2mc.cleanroom.state;

import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoSystem;
import com.jax.destiny2mc.cleanroom.api.WeaponCombatHook;
import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBallistics;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.config.CleanroomConfig;
import com.jax.destiny2mc.cleanroom.network.CleanroomPayloads;
import com.jax.destiny2mc.cleanroom.spec.BoltMechanism;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.cleanroom.spec.FeedMechanism;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.frontier.FrontierAmmo;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = "destiny2mc")
public final class CleanroomServerEngine {
    private static final WeakHashMap<ServerPlayer, ShooterRuntimeState> STATES = new WeakHashMap<>();

    private CleanroomServerEngine() {}

    public static ShooterRuntimeState stateOf(ServerPlayer player) {
        return STATES.computeIfAbsent(player, unused -> new ShooterRuntimeState());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ShooterRuntimeState st = stateOf(player);
            st.baseClockMs = CleanroomClock.nowMillis();
            PacketDistributor.sendToPlayer(player, new CleanroomPayloads.ClockSyncPayload(st.baseClockMs));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SubTickSalvoScheduler.cancelFor(player.getUUID());
            STATES.remove(player);
        }
    }

    @SubscribeEvent
    public static void onServerTickPost(ServerTickEvent.Post event) {
        SubTickSalvoScheduler.tickServer();
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ShooterRuntimeState st = stateOf(player);
        if (!player.isAlive() || player.isSpectator()) {
            SubTickSalvoScheduler.cancelFor(player.getUUID());
            st.resetOnWeaponChange(null, -1, 0L, 0L);
            return;
        }

        ItemStack held = player.getMainHandItem();
        int slot = player.getInventory().selected;
        CleanroomGunProfile rawProfile = CleanroomProfileResolver.resolve(held, player);
        if (rawProfile == null) {
            if (st.activeWeaponId != null) {
                SubTickSalvoScheduler.cancelFor(player.getUUID());
                st.resetOnWeaponChange(null, slot, 0L, 0L);
            }
            return;
        }
        CleanroomGunProfile profile = WeaponCombatHook.Registry.active().modifyProfile(player, held, rawProfile);

        if (slot != st.activeHotbarSlot || !profile.weaponId().equals(st.activeWeaponId)) {
            SubTickSalvoScheduler.cancelFor(player.getUUID());
            if (st.reloadPhase.isReloading()) {
                GunStateAccess.updateHeld(player, held, prev -> prev.withReloadWindow(0L, 0));
            }
            st.resetOnWeaponChange(profile.weaponId(), slot, profile.drawMs(), profile.putAwayMs());
        }

        long nowMs = CleanroomClock.nowMillis();
        tickAimAndSprint(player, st, profile, nowMs);
        tickBoltCycle(player, held, st, profile, nowMs);
        tickTwoStageReload(player, held, st, profile, nowMs);

        if (nowMs - st.lastFireWallMs > 400L && st.spoolProgress > 0.0f) {
            st.spoolProgress = Math.max(0.0f, st.spoolProgress - 0.12f);
        }
    }

    public static void tickInventoryStack(ItemStack stack, Level level, Entity holder, boolean selected) {
        if (level.isClientSide() || !(holder instanceof Player player)) {
            return;
        }
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(stack, player);
        if (profile == null) {
            return;
        }
        GunStateComponent current = GunStateAccess.getOrInit(stack, player);
        if (stack.get(CleanroomRegistries.GUN_STATE.get()) == null) {
            GunStateAccess.updateHeld(player, stack, prev -> current);
        }
        if (stack.getItem() instanceof DestinyGunItem dg
                && AmmoTierResolver.of(dg.spec) == AmmoTier.HEAVY
                && stack.get(CleanroomRegistries.HEAVY_AMMO.get()) == null) {
            HeavyAmmoSystem.updateHeldHeavy(player, stack, dg.spec, AmmoTierResolver.defaultHeavyReserve(dg.spec));
        }
        if (profile.feed() == FeedMechanism.CAPACITOR && current.magazineAmmo() < profile.magazineCapacity()) {
            long gameTick = level.getGameTime();
            long delayTicks = Math.max(2L, profile.capacitorDelayMs() / 50L);
            long stepTicks = Math.max(2L, profile.capacitorRechargeMs() / 50L);
            if (gameTick - current.lastShotGameTick() >= delayTicks && gameTick % stepTicks == 0L) {
                GunStateAccess.updateHeld(player, stack, prev ->
                        prev.withMagazine(Math.min(profile.magazineCapacity(), prev.magazineAmmo() + 1), false));
            }
        }
    }

    public static void handleAimIntent(ServerPlayer player, boolean wantAim) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        ShooterRuntimeState st = stateOf(player);
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null) {
            st.aiming = false;
            return;
        }
        ParkourState ps = ParkourData.stateOf(player);
        if (wantAim && (ps == ParkourState.ROLL || ps == ParkourState.MANTLE
                || (profile.exitAdsOnReload() && st.reloadPhase.isReloading())
                || (profile.exitAdsOnBolt() && st.bolting))) {
            st.aiming = false;
            return;
        }
        st.aiming = wantAim;
    }

    public static void handleBoltIntent(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        ShooterRuntimeState st = stateOf(player);
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null || profile.bolt() != BoltMechanism.MANUAL_ACTION || st.bolting || st.reloadPhase.isReloading()) {
            return;
        }
        if (remainingDrawMs(st) > 0L) {
            return;
        }
        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        if (gs.chambered() || gs.magazineAmmo() <= 0) {
            return;
        }
        st.bolting = true;
        st.boltStartedMs = CleanroomClock.nowMillis();
        st.boltFed = false;
        if (profile.exitAdsOnBolt()) {
            st.aiming = false;
        }
        broadcastGunCue(player, CleanroomPayloads.CUE_BOLT, profile.weaponId(), 0.85f, 1.0f, CleanroomConfig.FOLEY_SOUND_DISTANCE);
    }

    public static void handleReloadIntent(ServerPlayer player, CleanroomPayloads.ReloadIntentPayload payload) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        ShooterRuntimeState st = stateOf(player);
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile rawProfile = CleanroomProfileResolver.resolve(held, player);
        if (rawProfile == null) {
            return;
        }
        CleanroomGunProfile profile = WeaponCombatHook.Registry.active().modifyProfile(player, held, rawProfile);

        if (payload.mode() == CleanroomPayloads.RELOAD_HOLD_ALT) {
            if (WeaponCombatHook.Registry.active().onAlternateAction(player, held, profile)) {
                return;
            }
            if (held.getItem() instanceof DestinyGunItem dg && dg.spec.perkId == 5) {
                tryLoadIzanagiHonedEdge(player, held, dg, st, profile);
                return;
            }
            if (profile.supportsHoldRAltMode()) {
                GunStateAccess.updateHeld(player, held, prev -> prev.withAltMode(1 - prev.altModeFlag()));
            }
            return;
        }

        if (payload.mode() == CleanroomPayloads.RELOAD_CANCEL) {
            if (st.reloadPhase.isReloading()) {
                st.reloadPhase = ReloadPhase.IDLE;
                st.reloadStartedMs = -1L;
                GunStateAccess.updateHeld(player, held, prev -> prev.withReloadWindow(0L, 0));
            }
            return;
        }

        if (profile.feed() == FeedMechanism.CAPACITOR || st.reloadPhase.isReloading() || st.bolting || remainingDrawMs(st) > 0L) {
            return;
        }

        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        if (held.getItem() instanceof DestinyGunItem dg && dg.spec.perkId == 5 && gs.altModeFlag() > 1 && gs.magazineAmmo() > 0) {
            return;
        }
        int maxMag = profile.magazineCapacity();
        if (gs.magazineAmmo() >= maxMag && (profile.bolt() == BoltMechanism.OPEN_BOLT || gs.chambered())) {
            return;
        }

        AmmoTier tier = AmmoTierResolver.of(held);
        if (tier == AmmoTier.HEAVY && !player.isCreative() && held.getItem() instanceof DestinyGunItem dg) {
            int heavyRes = HeavyAmmoSystem.getReserve(held, dg.spec);
            if (heavyRes <= 0) {
                int gained = HeavyAmmoSystem.consumeBrickFromInventory(player, dg.spec);
                if (gained <= 0) {
                    return;
                }
                HeavyAmmoSystem.updateHeldHeavy(player, held, dg.spec, gained);
            }
        } else if (tier == AmmoTier.SPECIAL && !profile.infiniteReserve() && !player.isCreative() && gs.reserveAmmo() <= 0) {
            int brickRounds = (held.getItem() instanceof DestinyGunItem dg)
                    ? FrontierAmmo.consume(player, dg.spec)
                    : 0;
            if (brickRounds <= 0) {
                return;
            }
            final int gained = brickRounds;
            gs = GunStateAccess.updateHeld(player, held, prev -> prev.withReserve(prev.reserveAmmo() + gained));
        }

        boolean empty = (gs.magazineAmmo() <= 0) && (profile.bolt() == BoltMechanism.OPEN_BOLT || !gs.chambered());
        st.reloadPhase = empty ? ReloadPhase.EMPTY_FEEDING : ReloadPhase.TACTICAL_FEEDING;
        st.reloadStartedMs = CleanroomClock.nowMillis();
        if (profile.exitAdsOnReload()) {
            st.aiming = false;
        }

        long finishMs = empty ? profile.emptyFinishMs() : profile.tacticalFinishMs();
        int durTicks = Math.max(1, Math.round(finishMs / 50.0f));
        long endTick = player.level().getGameTime() + durTicks;
        GunStateAccess.updateHeld(player, held, prev -> prev.withReloadWindow(endTick, durTicks));

        broadcastGunCue(player,
                empty ? CleanroomPayloads.CUE_RELOAD_EMPTY : CleanroomPayloads.CUE_RELOAD_TACTICAL,
                profile.weaponId(), 0.85f, 1.0f, CleanroomConfig.FOLEY_SOUND_DISTANCE);
    }

    private static void tryLoadIzanagiHonedEdge(ServerPlayer player, ItemStack held, DestinyGunItem dg,
                                                ShooterRuntimeState st, CleanroomGunProfile profile) {
        if (st.reloadPhase.isReloading()) {
            return;
        }
        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        int currentHoned = gs.altModeFlag();
        if (currentHoned >= 4 && gs.magazineAmmo() > 0) {
            return;
        }

        int reserve = Math.max(0, gs.reserveAmmo());
        int mag = Math.max(0, gs.magazineAmmo());
        if (!player.isCreative() && mag + reserve < 4) {
            int brickRounds = FrontierAmmo.consume(player, dg.spec);
            if (brickRounds > 0) {
                reserve += brickRounds;
            }
        }

        int newHoned;
        int nextReserve;
        if (player.isCreative()) {
            newHoned = 4;
            nextReserve = reserve;
        } else if (currentHoned >= 2 && mag == 1) {
            int topUp = Math.min(4 - currentHoned, reserve);
            if (topUp <= 0) {
                return;
            }
            newHoned = currentHoned + topUp;
            nextReserve = reserve - topUp;
        } else {
            int pool = mag + reserve;
            if (pool < 2) {
                return;
            }
            newHoned = Math.min(4, pool);
            nextReserve = pool - newHoned;
        }

        int durTicks = 22;
        long endTick = player.level().getGameTime() + durTicks;
        final int finalHoned = newHoned;
        final int finalRes = nextReserve;

        st.reloadPhase = ReloadPhase.TACTICAL_FINISHING;
        st.reloadStartedMs = CleanroomClock.nowMillis() - profile.tacticalFeedMs();
        if (profile.exitAdsOnReload()) {
            st.aiming = false;
        }

        GunStateAccess.updateHeld(player, held, prev -> new GunStateComponent(
                1, finalRes, true, prev.fireModeIndex(), finalHoned,
                prev.heat(), prev.overheated(), prev.lastShotGameTick(), endTick, durTicks
        ));
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();

        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.beacon.activate", 0.78f, 1.85f);
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.anvil.place", 0.55f, 1.75f);
    }

    public static void handleShootIntent(ServerPlayer player, CleanroomPayloads.ShootIntentPayload payload) {
        if (!player.isAlive() || player.isSpectator()
                || !Float.isFinite(payload.pitch()) || !Float.isFinite(payload.yaw())
                || !Float.isFinite(payload.chargeProgress())) {
            return;
        }

        ShooterRuntimeState st = stateOf(player);
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile rawProfile = CleanroomProfileResolver.resolve(held, player);
        if (rawProfile == null) {
            return;
        }
        CleanroomGunProfile profile = WeaponCombatHook.Registry.active().modifyProfile(player, held, rawProfile);

        MinecraftServer server = player.getServer();
        double serverTickMs = server != null
                ? Math.max(50.0, server.getTickTimesNanos()[server.getTickCount() % 100] * 1.0e-6)
                : 50.0;
        long nowMs = CleanroomClock.nowMillis();
        long driftMs = (nowMs - st.baseClockMs) - payload.clientRelMs();
        if (driftMs < -CleanroomConfig.CLOCK_DRIFT_TOLERANCE_MS
                || driftMs > CleanroomConfig.CLOCK_DRIFT_TOLERANCE_MS + Math.round(serverTickMs * 2.0)) {
            st.baseClockMs = nowMs - payload.clientRelMs();
            PacketDistributor.sendToPlayer(player, new CleanroomPayloads.ClockSyncPayload(st.baseClockMs));
            return;
        }

        ParkourState ps = ParkourData.stateOf(player);
        // MK1-Strun shell-by-shell interruptible reload: firing mid-reload cancels reload and fires loaded shells!
        if ("mk1_strun".equals(profile.weaponId().getPath()) && st.reloadPhase.isReloading()) {
            GunStateComponent curGs = GunStateAccess.getOrInit(held, player);
            if (curGs.magazineAmmo() > 0) {
                st.reloadPhase = ReloadPhase.IDLE;
                st.reloadStartedMs = -1L;
                GunStateAccess.updateHeld(player, held, prev -> prev.withReloadWindow(0L, 0));
            }
        }
        if (ps == ParkourState.ROLL || ps == ParkourState.MANTLE
                || st.reloadPhase.isReloading() || st.bolting
                || remainingDrawMs(st) > 0L || st.sprintLockSeconds > 0.01f) {
            return;
        }

        long requiredIntervalMs = (profile.fireMechanism() == FireMechanism.BURST || profile.salvoCount() > 1)
                ? profile.burstMinIntervalMs()
                : profile.interShotIntervalMs(st.spoolProgress);
        long sinceLastShotMs = payload.clientRelMs() - st.lastAcceptedRelShotMs;
        if (sinceLastShotMs + CleanroomConfig.COOLDOWN_JITTER_MARGIN_MS < requiredIntervalMs) {
            return;
        }

        float chargeRatio = Mth.clamp(payload.chargeProgress(), 0.0f, 1.0f);
        if (profile.chargeDurationMs() > 0L && chargeRatio + 0.02f < profile.chargeFireThreshold()) {
            return;
        }

        float clampedPitch = Mth.clamp(payload.pitch(), -90.0f, 90.0f);
        float yawDiff = Mth.wrapDegrees(payload.yaw() - player.getYRot());
        float pitchDiff = clampedPitch - player.getXRot();
        float authYaw = Math.abs(yawDiff) <= 35.0f ? payload.yaw() : player.getYRot();
        float authPitch = Math.abs(pitchDiff) <= 35.0f ? clampedPitch : player.getXRot();

        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        if (gs.overheated()) {
            broadcastGunCue(player, CleanroomPayloads.CUE_DRY_FIRE, profile.weaponId(), 0.7f, 1.0f, CleanroomConfig.FOLEY_SOUND_DISTANCE);
            return;
        }
        if (profile.bolt() == BoltMechanism.MANUAL_ACTION && !gs.chambered()) {
            handleBoltIntent(player);
            return;
        }
        int totalReady = GunStateAccess.totalReadyRounds(gs, profile);
        if (!player.isCreative() && totalReady <= 0) {
            broadcastGunCue(player, CleanroomPayloads.CUE_DRY_FIRE, profile.weaponId(), 0.7f, 1.0f, CleanroomConfig.FOLEY_SOUND_DISTANCE);
            return;
        }

        if (!com.jax.destiny2mc.progression.FoulingAndAcoustics.checkAndDegradeOnShot(player, held)) {
            broadcastGunCue(player, CleanroomPayloads.CUE_DRY_FIRE, profile.weaponId(), 0.85f, 0.75f, CleanroomConfig.FOLEY_SOUND_DISTANCE);
            return;
        }
        int honedStacks = (held.getItem() instanceof DestinyGunItem dg && dg.spec.perkId == 5)
                ? gs.altModeFlag() : 0;
        boolean izanagiCat = honedStacks >= 4
                && com.jax.destiny2mc.progression.ProgressionComponents.getWeaponRank(held) >= 30
                && com.jax.destiny2mc.progression.ProgressionComponents.getCatalyst(held).unlocked();
        float honedDamageMult = honedStacks >= 4 ? (izanagiCat ? 5.0f : 4.0f)
                : (honedStacks == 3 ? 2.75f : (honedStacks == 2 ? 2.0f : 1.0f));

        st.lastAcceptedRelShotMs = payload.clientRelMs();
        st.lastFireWallMs = nowMs;
        st.validatedCharge = chargeRatio;
        if (profile.fireMechanism() == FireMechanism.SPINNER_AUTO) {
            st.spoolProgress = Math.min(1.0f, st.spoolProgress + 0.16f);
        }

        if (profile.salvoCount() > 1) {
            if (!consumeOneRound(player, held, profile, honedStacks > 1)) {
                return;
            }
            SubTickSalvoScheduler.schedule(player.getUUID(), profile.salvoSpacingMs(), profile.salvoCount(), () -> {
                if (!player.isAlive() || player.getMainHandItem() != held) {
                    return false;
                }
                CleanroomBallistics.emitRound(player, held, profile, st, authPitch, authYaw, chargeRatio, 1.0f, false);
                emitThirdPersonFireSound(player, profile);
                return true;
            });
        } else if (profile.fireMechanism() == FireMechanism.BURST && profile.burstCount() > 1) {
            SubTickSalvoScheduler.schedule(player.getUUID(), profile.burstStepIntervalMs(), profile.burstCount(), () -> {
                if (!player.isAlive() || player.getMainHandItem() != held || st.reloadPhase.isReloading()) {
                    return false;
                }
                if (!consumeOneRound(player, held, profile, false)) {
                    return false;
                }
                CleanroomBallistics.emitRound(player, held, profile, st, player.getXRot(), player.getYRot(), 1.0f, 1.0f, false);
                emitThirdPersonFireSound(player, profile);
                return true;
            });
        } else {
            if (!consumeOneRound(player, held, profile, honedStacks > 1)) {
                return;
            }
            CleanroomBallistics.emitRound(player, held, profile, st, authPitch, authYaw, chargeRatio, honedDamageMult, honedStacks > 1);
            if (honedStacks > 1) {
                ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                        "entity.warden.sonic_boom", 0.55f, 1.65f);
            }
            if (profile.fireMechanism() != FireMechanism.BEAM_CONTINUOUS || player.tickCount % 5 == 0) {
                emitThirdPersonFireSound(player, profile);
            }
        }
    }

    private static boolean consumeOneRound(ServerPlayer player, ItemStack held, CleanroomGunProfile profile, boolean clearHonedAlt) {
        long gameTick = player.level().getGameTime();
        if (player.isCreative()) {
            GunStateAccess.updateHeld(player, held, prev -> {
                GunStateComponent shot = prev.withShotRecorded(
                        prev.magazineAmmo(), profile.bolt() != BoltMechanism.MANUAL_ACTION, prev.heat(), false, gameTick);
                return clearHonedAlt ? shot.withAltMode(0) : shot;
            });
            return true;
        }
        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        if (profile.bolt() == BoltMechanism.MANUAL_ACTION) {
            if (!gs.chambered() && gs.magazineAmmo() <= 0) {
                return false;
            }
            int nextMag = gs.chambered() ? Math.max(0, gs.magazineAmmo() - 1) : 0;
            GunStateAccess.updateHeld(player, held, prev -> {
                GunStateComponent shot = prev.withShotRecorded(nextMag, false, prev.heat(), false, gameTick);
                return clearHonedAlt ? shot.withAltMode(0) : shot;
            });
            return true;
        }
        if (gs.magazineAmmo() <= 0) {
            if (profile.bolt() == BoltMechanism.CLOSED_BOLT && gs.chambered()) {
                GunStateAccess.updateHeld(player, held, prev -> {
                    GunStateComponent shot = prev.withShotRecorded(0, false, prev.heat(), false, gameTick);
                    return clearHonedAlt ? shot.withAltMode(0) : shot;
                });
                return true;
            }
            return false;
        }
        int nextMag = gs.magazineAmmo() - 1;
        boolean stillChambered = profile.bolt() == BoltMechanism.CLOSED_BOLT && nextMag > 0;
        GunStateAccess.updateHeld(player, held, prev -> {
            GunStateComponent shot = prev.withShotRecorded(nextMag, stillChambered, prev.heat(), false, gameTick);
            return clearHonedAlt ? shot.withAltMode(0) : shot;
        });
        return true;
    }

    private static void tickAimAndSprint(ServerPlayer player, ShooterRuntimeState st, CleanroomGunProfile profile, long nowMs) {
        float dtAim = Math.max(1L, nowMs - st.aimUpdatedMs) / (Math.max(0.05f, profile.aimTimeSeconds()) * 1000.0f);
        st.aimUpdatedMs = nowMs;
        st.aimProgress = st.aiming
                ? Math.min(1.0f, st.aimProgress + dtAim)
                : Math.max(0.0f, st.aimProgress - dtAim * 1.12f);

        ParkourState ps = ParkourData.stateOf(player);
        if ((st.aiming || st.reloadPhase.isFeeding()) && player.onGround() && ps == ParkourState.NONE) {
            player.setSprinting(false);
        }

        float dtSprint = Math.max(0L, nowMs - st.sprintUpdatedMs) / 1000.0f;
        st.sprintUpdatedMs = nowMs;
        // Exempt airborne movement and active Parkour 2.0 combat states from sprint-to-fire lockouts
        if (!player.onGround() || ps != ParkourState.NONE || player.isCrouching() || player.getPose() == Pose.SWIMMING) {
            st.sprintLockSeconds = 0.0f;
        } else if (player.isSprinting()) {
            st.sprintLockSeconds = Math.min(profile.sprintRecoverySeconds(), st.sprintLockSeconds + dtSprint);
        } else {
            st.sprintLockSeconds = Math.max(0.0f, st.sprintLockSeconds - dtSprint);
        }
    }

    private static void tickBoltCycle(ServerPlayer player, ItemStack held, ShooterRuntimeState st, CleanroomGunProfile profile, long nowMs) {
        if (!st.bolting) {
            return;
        }
        long elapsed = nowMs - st.boltStartedMs;
        if (!st.boltFed && elapsed >= profile.boltFeedMs()) {
            st.boltFed = true;
            GunStateComponent gs = GunStateAccess.getOrInit(held, player);
            if (gs.magazineAmmo() > 0 || player.isCreative()) {
                GunStateAccess.updateHeld(player, held, prev -> prev.withMagazine(prev.magazineAmmo(), true));
            }
        }
        if (elapsed >= profile.boltActionMs()) {
            st.bolting = false;
            st.boltStartedMs = -1L;
        }
    }

    private static void tickTwoStageReload(ServerPlayer player, ItemStack held, ShooterRuntimeState st, CleanroomGunProfile profile, long nowMs) {
        if (!st.reloadPhase.isReloading() || st.reloadStartedMs < 0L) {
            return;
        }
        long elapsed = nowMs - st.reloadStartedMs;
        boolean empty = st.reloadPhase.isEmptyReload();
        long feedMs = empty ? profile.emptyFeedMs() : profile.tacticalFeedMs();
        long finishMs = empty ? profile.emptyFinishMs() : profile.tacticalFinishMs();

        ReloadPhase oldPhase = st.reloadPhase;
        ReloadPhase newPhase;
        if (elapsed < feedMs) {
            newPhase = empty ? ReloadPhase.EMPTY_FEEDING : ReloadPhase.TACTICAL_FEEDING;
        } else if (elapsed < finishMs) {
            newPhase = empty ? ReloadPhase.EMPTY_FINISHING : ReloadPhase.TACTICAL_FINISHING;
        } else {
            newPhase = ReloadPhase.IDLE;
        }

        if ("mk1_strun".equals(profile.weaponId().getPath()) && newPhase.isFeeding()) {
            long stepMs = Math.max(180L, finishMs / Math.max(1, profile.magazineCapacity()));
            if (elapsed > 0 && (elapsed / stepMs) > ((elapsed - 50L) / stepMs)) {
                GunStateComponent cur = GunStateAccess.getOrInit(held, player);
                if (cur.magazineAmmo() < profile.magazineCapacity()) {
                    GunStateAccess.updateHeld(player, held, p -> p.withMagazine(Math.min(profile.magazineCapacity(), p.magazineAmmo() + 1), true));
                }
            }
        }
        if (oldPhase.isFeeding() && !newPhase.isFeeding()) {
            commitReloadAmmo(player, held, profile, empty);
        }

        st.reloadPhase = newPhase;
        if (newPhase == ReloadPhase.IDLE) {
            st.reloadStartedMs = -1L;
            GunStateAccess.updateHeld(player, held, prev -> prev.withReloadWindow(0L, 0));
            WeaponCombatHook.Registry.active().onReloadFinished(player, held, profile, empty);
        }
    }

    private static void commitReloadAmmo(ServerPlayer player, ItemStack held, CleanroomGunProfile profile, boolean emptyReload) {
        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        int maxMag = profile.magazineCapacity();
        int needed = Math.max(0, maxMag - gs.magazineAmmo());
        if (needed <= 0 && (profile.bolt() == BoltMechanism.OPEN_BOLT || gs.chambered())) {
            return;
        }
        AmmoTier tier = AmmoTierResolver.of(held);
        if (tier == AmmoTier.PRIMARY || profile.infiniteReserve() || player.isCreative()) {
            boolean chamber = profile.bolt() != BoltMechanism.OPEN_BOLT;
            GunStateAccess.updateHeld(player, held, prev ->
                    prev.withAmmoAndReload(maxMag, prev.reserveAmmo(), chamber, prev.reloadEndGameTick(), prev.reloadDurationTicks()));
        } else if (tier == AmmoTier.HEAVY && held.getItem() instanceof DestinyGunItem dg) {
            int available = Math.max(0, HeavyAmmoSystem.getReserve(held, dg.spec));
            if (available < needed) {
                available += HeavyAmmoSystem.consumeBrickFromInventory(player, dg.spec);
            }
            int loaded = Math.min(needed, available);
            int nextMag = gs.magazineAmmo() + loaded;
            int nextHeavyRes = Math.max(0, available - loaded);
            boolean chamber = profile.bolt() != BoltMechanism.OPEN_BOLT && nextMag > 0;
            HeavyAmmoSystem.updateHeldHeavy(player, held, dg.spec, nextHeavyRes);
            GunStateAccess.updateHeld(player, held, prev ->
                    prev.withAmmoAndReload(nextMag, prev.reserveAmmo(), chamber, prev.reloadEndGameTick(), prev.reloadDurationTicks()));
        } else {
            int available = Math.max(0, gs.reserveAmmo());
            if (available < needed && held.getItem() instanceof DestinyGunItem dg) {
                available += FrontierAmmo.consume(player, dg.spec);
            }
            int loaded = Math.min(needed, available);
            int nextMag = gs.magazineAmmo() + loaded;
            int nextRes = Math.max(0, available - loaded);
            boolean chamber = profile.bolt() != BoltMechanism.OPEN_BOLT && nextMag > 0;
            GunStateAccess.updateHeld(player, held, prev ->
                    prev.withAmmoAndReload(nextMag, nextRes, chamber, prev.reloadEndGameTick(), prev.reloadDurationTicks()));
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    public static void advanceOrCompleteReload(ServerPlayer player, ItemStack held, boolean instantComplete) {
        ShooterRuntimeState st = stateOf(player);
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null || profile.feed() == FeedMechanism.CAPACITOR) {
            return;
        }
        if (instantComplete) {
            commitReloadAmmo(player, held, profile, false);
            st.reloadPhase = ReloadPhase.IDLE;
            st.reloadStartedMs = -1L;
            GunStateAccess.updateHeld(player, held, prev -> prev.withReloadWindow(0L, 0));
            WeaponCombatHook.Registry.active().onReloadFinished(player, held, profile, false);
        } else if (st.reloadPhase.isReloading() && st.reloadStartedMs > 0L) {
            st.reloadStartedMs -= 150L;
        }
    }

    private static long remainingDrawMs(ShooterRuntimeState st) {
        if (st.drawStartedMs < 0L) {
            return 0L;
        }
        long rem = st.drawDurationMs - (CleanroomClock.nowMillis() - st.drawStartedMs) - CleanroomConfig.COOLDOWN_JITTER_MARGIN_MS;
        return Math.max(0L, rem);
    }

    private static void emitThirdPersonFireSound(ServerPlayer shooter, CleanroomGunProfile profile) {
        byte cue = profile.suppressed() ? CleanroomPayloads.CUE_SILENCED_3P : CleanroomPayloads.CUE_FIRE_3P;
        int dist = profile.suppressed() ? CleanroomConfig.SUPPRESSED_FIRE_SOUND_DISTANCE : profile.fireSoundRadiusBlocks();
        float pitch = 0.92f + shooter.getRandom().nextFloat() * 0.12f;
        broadcastGunCue(shooter, cue, profile.weaponId(), profile.suppressed() ? 0.55f : 0.88f, pitch, dist);
    }

    public static void broadcastGunCue(ServerPlayer shooter, byte cueType, ResourceLocation weaponId,
                                       float volume, float pitch, int maxDist) {
        if (!(shooter.level() instanceof ServerLevel serverLevel) || maxDist <= 0) {
            return;
        }
        BlockPos pos = shooter.blockPosition();
        double maxDistSqr = (double) maxDist * (double) maxDist;
        CleanroomPayloads.RemoteGunCuePayload packet =
                new CleanroomPayloads.RemoteGunCuePayload(shooter.getId(), cueType, weaponId, volume, pitch, maxDist);
        serverLevel.getChunkSource().chunkMap.getPlayers(new ChunkPos(pos), false).stream()
                .filter(other -> other.getId() != shooter.getId())
                .filter(other -> other.distanceToSqr(shooter) <= maxDistSqr)
                .forEach(other -> PacketDistributor.sendToPlayer(other, packet));
    }
}
