package com.jax.destiny2mc.cleanroom.state;

import com.jax.destiny2mc.cleanroom.api.WeaponCombatHook;
import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBallistics;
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
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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

import java.util.WeakHashMap;

/**
 * Authoritative NeoForge 1.21.1 server weapon state machine.
 * Enforces sub-tick RPM intervals, network timestamp drift windows, two-stage tactical/empty reloads,
 * manual bolt cycles, sprint-to-fire lockouts, draw cooldowns, and 3P spatial audio broadcasts.
 */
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

        // Detect hotbar slot or weapon identity swap -> cancel active reload/bolt/salvo and start draw timer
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
        if (stack.get(com.jax.destiny2mc.cleanroom.component.CleanroomRegistries.GUN_STATE.get()) == null) {
            GunStateAccess.updateHeld(player, stack, prev -> current);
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
        if (wantAim && ((profile.exitAdsOnReload() && st.reloadPhase.isReloading())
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
            if (!WeaponCombatHook.Registry.active().onAlternateAction(player, held, profile)
                    && profile.supportsHoldRAltMode()) {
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
        int maxMag = profile.magazineCapacity();
        if (gs.magazineAmmo() >= maxMag && (profile.bolt() == BoltMechanism.OPEN_BOLT || gs.chambered())) {
            return;
        }

        if (!profile.infiniteReserve() && !player.isCreative() && gs.reserveAmmo() <= 0) {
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

        // 1. Validate relative millisecond timestamp against server base clock + network jitter window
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

        // 2. Enforce state lockouts: reloading, drawing, bolting, sprinting
        if (st.reloadPhase.isReloading() || st.bolting || remainingDrawMs(st) > 0L || st.sprintLockSeconds > 0.01f) {
            return;
        }

        // 3. Enforce sub-tick RPM / burst cooldown with 5 ms jitter margin
        long requiredIntervalMs = (profile.fireMechanism() == FireMechanism.BURST || profile.salvoCount() > 1)
                ? profile.burstMinIntervalMs()
                : profile.interShotIntervalMs(st.spoolProgress);
        long sinceLastShotMs = payload.clientRelMs() - st.lastAcceptedRelShotMs;
        if (sinceLastShotMs + CleanroomConfig.COOLDOWN_JITTER_MARGIN_MS < requiredIntervalMs) {
            return;
        }

        // 4. Validate charge threshold for Fusion Rifles, Linear Fusions, and Combat Bows
        float chargeRatio = Mth.clamp(payload.chargeProgress(), 0.0f, 1.0f);
        if (profile.chargeDurationMs() > 0L && chargeRatio + 0.02f < profile.chargeFireThreshold()) {
            return;
        }

        // 5. Clamp client-reported angles to server player's plausible view cone to prevent silent-aim exploits
        float clampedPitch = Mth.clamp(payload.pitch(), -90.0f, 90.0f);
        float yawDiff = Mth.wrapDegrees(payload.yaw() - player.getYRot());
        float pitchDiff = clampedPitch - player.getXRot();
        float authYaw = Math.abs(yawDiff) <= 35.0f ? payload.yaw() : player.getYRot();
        float authPitch = Math.abs(pitchDiff) <= 35.0f ? clampedPitch : player.getXRot();

        // 6. Check ammunition & chamber state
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

        st.lastAcceptedRelShotMs = payload.clientRelMs();
        st.lastFireWallMs = nowMs;
        st.validatedCharge = chargeRatio;
        if (profile.fireMechanism() == FireMechanism.SPINNER_AUTO) {
            st.spoolProgress = Math.min(1.0f, st.spoolProgress + 0.16f);
        }

        // 7. Execute single round, multi-round burst, or 7-bolt Fusion Rifle micro-salvo
        if (profile.salvoCount() > 1) {
            // Fusion Rifle: spend 1 round up front, then emit salvoCount bolts spaced by salvoSpacingMs
            if (!consumeOneRound(player, held, profile)) {
                return;
            }
            SubTickSalvoScheduler.schedule(player.getUUID(), profile.salvoSpacingMs(), profile.salvoCount(), () -> {
                if (!player.isAlive() || player.getMainHandItem() != held) {
                    return false;
                }
                CleanroomBallistics.emitRound(player, held, profile, st, authPitch, authYaw, chargeRatio);
                emitThirdPersonFireSound(player, profile);
                return true;
            });
        } else if (profile.fireMechanism() == FireMechanism.BURST && profile.burstCount() > 1) {
            SubTickSalvoScheduler.schedule(player.getUUID(), profile.burstStepIntervalMs(), profile.burstCount(), () -> {
                if (!player.isAlive() || player.getMainHandItem() != held || st.reloadPhase.isReloading()) {
                    return false;
                }
                if (!consumeOneRound(player, held, profile)) {
                    return false;
                }
                CleanroomBallistics.emitRound(player, held, profile, st, player.getXRot(), player.getYRot(), 1.0f);
                emitThirdPersonFireSound(player, profile);
                return true;
            });
        } else {
            if (!consumeOneRound(player, held, profile)) {
                return;
            }
            CleanroomBallistics.emitRound(player, held, profile, st, authPitch, authYaw, chargeRatio);
            emitThirdPersonFireSound(player, profile);
        }
    }

    private static boolean consumeOneRound(ServerPlayer player, ItemStack held, CleanroomGunProfile profile) {
        long gameTick = player.level().getGameTime();
        if (player.isCreative()) {
            GunStateAccess.updateHeld(player, held, prev ->
                    prev.withShotRecorded(prev.magazineAmmo(), profile.bolt() != BoltMechanism.MANUAL_ACTION, prev.heat(), false, gameTick));
            return true;
        }
        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        if (profile.bolt() == BoltMechanism.MANUAL_ACTION) {
            if (!gs.chambered() && gs.magazineAmmo() <= 0) {
                return false;
            }
            int nextMag = gs.chambered() ? Math.max(0, gs.magazineAmmo() - 1) : 0;
            GunStateAccess.updateHeld(player, held, prev ->
                    prev.withShotRecorded(nextMag, false, prev.heat(), false, gameTick));
            return true;
        }
        if (gs.magazineAmmo() <= 0) {
            if (profile.bolt() == BoltMechanism.CLOSED_BOLT && gs.chambered()) {
                GunStateAccess.updateHeld(player, held, prev ->
                        prev.withShotRecorded(0, false, prev.heat(), false, gameTick));
                return true;
            }
            return false;
        }
        int nextMag = gs.magazineAmmo() - 1;
        boolean stillChambered = profile.bolt() == BoltMechanism.CLOSED_BOLT && nextMag > 0;
        GunStateAccess.updateHeld(player, held, prev ->
                prev.withShotRecorded(nextMag, stillChambered, prev.heat(), false, gameTick));
        return true;
    }

    private static void tickAimAndSprint(ServerPlayer player, ShooterRuntimeState st, CleanroomGunProfile profile, long nowMs) {
        float dtAim = Math.max(1L, nowMs - st.aimUpdatedMs) / (Math.max(0.05f, profile.aimTimeSeconds()) * 1000.0f);
        st.aimUpdatedMs = nowMs;
        st.aimProgress = st.aiming
                ? Math.min(1.0f, st.aimProgress + dtAim)
                : Math.max(0.0f, st.aimProgress - dtAim * 1.12f);

        // Suppress sprinting while ADS or during active reload FEEDING phase (allowed again in FINISHING)
        if (st.aiming || st.reloadPhase.isFeeding()) {
            player.setSprinting(false);
        }

        float dtSprint = Math.max(0L, nowMs - st.sprintUpdatedMs) / 1000.0f;
        st.sprintUpdatedMs = nowMs;
        if (player.isSprinting() && !player.isCrouching()) {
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

        // Commit ammunition transfer at the exact FEEDING -> FINISHING (or IDLE) boundary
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
        if (profile.infiniteReserve() || player.isCreative()) {
            boolean chamber = profile.bolt() != BoltMechanism.OPEN_BOLT;
            GunStateAccess.updateHeld(player, held, prev -> prev.withAmmoAndReload(maxMag, prev.reserveAmmo(), chamber, prev.reloadEndGameTick(), prev.reloadDurationTicks()));
        } else {
            int available = Math.max(0, gs.reserveAmmo());
            if (available < needed && held.getItem() instanceof DestinyGunItem dg) {
                available += FrontierAmmo.consume(player, dg.spec);
            }
            int loaded = Math.min(needed, available);
            int nextMag = gs.magazineAmmo() + loaded;
            int nextRes = Math.max(0, available - loaded);
            boolean chamber = profile.bolt() != BoltMechanism.OPEN_BOLT && nextMag > 0;
            GunStateAccess.updateHeld(player, held, prev -> prev.withAmmoAndReload(nextMag, nextRes, chamber, prev.reloadEndGameTick(), prev.reloadDurationTicks()));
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

    public static void broadcastGunCue(ServerPlayer shooter, byte cueType, net.minecraft.resources.ResourceLocation weaponId,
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
