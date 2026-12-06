package com.jax.destiny2mc.cleanroom.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import com.jax.destiny2mc.ageless.fx.client.FirstPersonMuzzleTracker;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoItem;
import com.jax.destiny2mc.cleanroom.client.gunfeel.AdsChannelCurve;
import com.jax.destiny2mc.cleanroom.client.gunfeel.CubicRecoilSpline;
import com.jax.destiny2mc.cleanroom.client.sound.CleanroomSoundEngine;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.network.CleanroomClientBridge;
import com.jax.destiny2mc.cleanroom.network.CleanroomPayloads;
import com.jax.destiny2mc.cleanroom.optic.OpticMountData;
import com.jax.destiny2mc.cleanroom.optic.OpticMountSlot;
import com.jax.destiny2mc.cleanroom.spec.BoltMechanism;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.cleanroom.spec.FeedMechanism;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.cleanroom.spec.ShotPattern;
import com.jax.destiny2mc.cleanroom.spec.SpreadStance;
import com.jax.destiny2mc.cleanroom.state.CleanroomClock;
import com.jax.destiny2mc.client.ClientWeaponState;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.HudSettingsScreen;
import com.jax.destiny2mc.client.gunfeel.SniperScopeOverlay;
import com.jax.destiny2mc.client.gunfeel.SpringDamper;
import com.jax.destiny2mc.client.gunfeel.WeaponSwayController;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.item.SpecialAmmoItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import com.jax.destiny2mc.tenno.TennoGunStats;
import com.jax.destiny2mc.tenno.TennoIntent;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.jax.destiny2mc.tenno.parkour.client.ParkourKeys;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class CleanroomClientController {
    private static final SpringDamper AIM_SMOOTHER = new SpringDamper(5.8f, 0.92f, 0.35f, 0.0f);
    private static final SpringDamper WORLD_FOV_SMOOTHER = new SpringDamper(6.2f, 0.96f, 0.30f, 70.0f);
    private static final SpringDamper HAND_FOV_SMOOTHER = new SpringDamper(6.2f, 0.96f, 0.30f, 70.0f);

    private static long clientBaseClockMs = CleanroomClock.nowMillis();
    private static long lastShotWallMs = -10_000L;
    private static long lastFrameWallMs = CleanroomClock.nowMillis();

    private static ResourceLocation currentWeaponId = null;
    private static int currentSlot = -1;
    private static long drawReadyAtMs = 0L;

    private static boolean clientAiming = false;
    private static float rawAimProgress = 0.0f;
    private static float smoothedAimProgress = 0.0f;

    private static boolean reloadingClient = false;
    private static boolean reloadEmptyClient = false;
    private static long reloadStartWallMs = -1L;
    private static long reloadFinishDurationMs = 1L;
    private static double prevReloadNorm = 0.0;

    private static boolean boltingClient = false;
    private static long boltStartWallMs = -1L;
    private static long boltDurationMs = 1L;
    private static double prevBoltNorm = 0.0;

    private static float chargeProgress = 0.0f;
    private static boolean chargeCuePlaying = false;
    private static float spoolProgress = 0.0f;
    private static boolean continuousBeamActive = false;
    private static long nextTennoAltWallMs = 0L;
    private static boolean tennoAltDryLatched = false;
    private static int dualMuzzleToggle = -1;

    private static int pendingVisualPulses = 0;
    private static long nextVisualPulseWallMs = 0L;
    private static long visualPulseSpacingMs = 20L;

    private static CubicRecoilSpline activePitchSpline = null;
    private static CubicRecoilSpline activeYawSpline = null;
    private static long splineOriginWallMs = -1L;

    private static boolean attackEdgeQueued = false;
    private static boolean attackHeldPrev = false;
    private static int reloadHoldTicks = 0;
    private static boolean reloadHoldTriggered = false;

    private static long hitMarkerWallMs = -10_000L;
    private static long headshotMarkerWallMs = -10_000L;
    private static long killMarkerWallMs = -10_000L;
    private static final long HIT_MARKER_KEEP_MS = 300L;

    private CleanroomClientController() {}

    public static void initClient() {
        CleanroomClientBridge.installClientListener(new CleanroomClientBridge.Listener() {
            @Override
            public void onClockSync(long serverEpochMs) {
                clientBaseClockMs = CleanroomClock.nowMillis();
            }

            @Override
            public void onRemoteCue(CleanroomPayloads.RemoteGunCuePayload cue) {
                CleanroomSoundEngine.playRemoteThirdPersonCue(cue);
            }

            @Override
            public void onHitConfirm(CleanroomPayloads.HitConfirmPayload hit) {
                long now = CleanroomClock.nowMillis();
                hitMarkerWallMs = now;
                boolean headshot = (hit.flags() & 1) != 0;
                boolean killed = (hit.flags() & 2) != 0;
                if (headshot) headshotMarkerWallMs = now;
                if (killed) killMarkerWallMs = now;
                LocalPlayer p = Minecraft.getInstance().player;
                if (p != null) {
                    CleanroomSoundEngine.playHitConfirmation(p, headshot, killed);
                }
                ClientWeaponState.onCombatFeedback(hit.damage(), hit.flags(), hit.hitX(), hit.hitY(), hit.hitZ());
            }

            @Override
            public void onLegacyCombatFeedback(float damage, byte flags, float x, float y, float z) {
                ClientWeaponState.onCombatFeedback(damage, flags, x, y, z);
            }
        });
    }

    public static float smoothedAim() {
        return smoothedAimProgress;
    }

    public static float chargeRatio() {
        return chargeProgress;
    }

    public static boolean isContinuousBeamActive() {
        return continuousBeamActive;
    }

    public static int dualMuzzleSide() {
        return dualMuzzleToggle;
    }

    public static float reloadNormalized(long nowWallMs) {
        if (!reloadingClient || reloadStartWallMs < 0L || reloadFinishDurationMs <= 0L) {
            return 0.0f;
        }
        return Mth.clamp((float) (nowWallMs - reloadStartWallMs) / (float) reloadFinishDurationMs, 0.0f, 1.0f);
    }

    @SubscribeEvent
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        CleanroomClock.bumpEpoch();
        resetAllClientState();
    }

    @SubscribeEvent
    public static void onInteractionTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            return;
        }
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!CleanroomProfileResolver.isCleanroomGun(held)) {
            return;
        }
        if (event.isAttack()) {
            event.setSwingHand(false);
            event.setCanceled(true);
            attackEdgeQueued = true;
        } else if (event.isUseItem()) {
            boolean groundedSneakInteract = player.isShiftKeyDown()
                    && player.onGround()
                    && ParkourData.stateOf(player) == ParkourState.NONE
                    && mc.hitResult instanceof BlockHitResult bhr
                    && bhr.getType() == HitResult.Type.BLOCK;
            if (!groundedSneakInteract) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        long nowMs = CleanroomClock.nowMillis();
        float dtSec = Mth.clamp((nowMs - lastFrameWallMs) * 0.001f, 0.0005f, 0.05f);
        lastFrameWallMs = nowMs;

        if (player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null) {
            smoothedAimProgress = AIM_SMOOTHER.update(dtSec, 0.0f);
            return;
        }

        if (pendingVisualPulses > 0 && nowMs >= nextVisualPulseWallMs) {
            pendingVisualPulses--;
            nextVisualPulseWallMs += visualPulseSpacingMs;
            triggerClientShotVisualsAndSpline(player, held, profile, false);
        }

        float aimStep = dtSec / Math.max(0.05f, profile.aimTimeSeconds());
        rawAimProgress = clientAiming
                ? Math.min(1.0f, rawAimProgress + aimStep)
                : Math.max(0.0f, rawAimProgress - aimStep * 1.15f);
        smoothedAimProgress = Mth.clamp(AIM_SMOOTHER.update(dtSec, rawAimProgress), 0.0f, 1.0f);
        ClientWeaponState.prevAds = ClientWeaponState.ads;
        ClientWeaponState.ads = smoothedAimProgress;

        if (reloadingClient && reloadStartWallMs > 0L) {
            double currNorm = (double) (nowMs - reloadStartWallMs) / (double) Math.max(1L, reloadFinishDurationMs);
            CleanroomSoundEngine.stepReloadFoleyWindow(player, prevReloadNorm, Math.min(1.0, currNorm), reloadEmptyClient);
            prevReloadNorm = currNorm;
            if (currNorm >= 1.0) {
                reloadingClient = false;
                reloadStartWallMs = -1L;
            }
        }
        if (boltingClient && boltStartWallMs > 0L) {
            double currNorm = (double) (nowMs - boltStartWallMs) / (double) Math.max(1L, boltDurationMs);
            CleanroomSoundEngine.stepBoltFoleyWindow(player, prevBoltNorm, Math.min(1.0, currNorm));
            prevBoltNorm = currNorm;
            if (currNorm >= 1.0) {
                boltingClient = false;
                boltStartWallMs = -1L;
            }
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        HudConfig.ensureLoaded();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        if (ClientWeaponState.SETTINGS_KEY != null) {
            boolean down = ClientWeaponState.SETTINGS_KEY.isDown();
            if (down && !ClientWeaponState.settingsHeldLast && mc.screen == null) {
                ClientWeaponState.settingsHeldLast = true;
                mc.setScreen(new HudSettingsScreen());
                return;
            }
            ClientWeaponState.settingsHeldLast = down;
        }

        ClientWeaponState.prevRecoil = ClientWeaponState.recoil;
        ClientWeaponState.prevRecoilRoll = ClientWeaponState.recoilRoll;
        ClientWeaponState.recoil *= 0.60f;
        ClientWeaponState.recoilRoll *= 0.55f;
        ClientWeaponState.bloom *= 0.76f;
        if (ClientWeaponState.muzzleFlashTicks > 0) ClientWeaponState.muzzleFlashTicks--;
        if (ClientWeaponState.hitmarkerTicks > 0) ClientWeaponState.hitmarkerTicks--;
        for (int i = 0; i < 8; i++) {
            if (ClientWeaponState.POP_AGE[i] < 22) ClientWeaponState.POP_AGE[i]++;
        }

        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null || mc.screen != null || player.isSpectator()) {
            if (currentWeaponId != null) {
                resetAllClientState();
            }
            return;
        }

        long nowMs = CleanroomClock.nowMillis();
        int slot = player.getInventory().selected;
        if (slot != currentSlot || !profile.weaponId().equals(currentWeaponId)) {
            CleanroomSoundEngine.stopReloadOrChargeCue();
            currentWeaponId = profile.weaponId();
            currentSlot = slot;
            drawReadyAtMs = nowMs + profile.drawMs();
            reloadingClient = false;
            boltingClient = false;
            pendingVisualPulses = 0;
            chargeProgress = 0.0f;
            spoolProgress = 0.0f;
            continuousBeamActive = false;
            dualMuzzleToggle = -1;
            clientAiming = false;
            PacketDistributor.sendToServer(new CleanroomPayloads.AimIntentPayload(false));
        }

        ParkourState parkourState = ParkourData.stateOf(player);
        boolean parkourActionLocked = parkourState == ParkourState.ROLL || parkourState == ParkourState.MANTLE;
        boolean blockedAim = parkourActionLocked
                || (profile.exitAdsOnReload() && reloadingClient)
                || (profile.exitAdsOnBolt() && boltingClient)
                || nowMs < drawReadyAtMs;
        boolean wantAim = !blockedAim && (mc.options.keyUse.isDown() || ParkourKeys.isAimDown());
        if (wantAim != clientAiming) {
            clientAiming = wantAim;
            PacketDistributor.sendToServer(new CleanroomPayloads.AimIntentPayload(clientAiming));
        }
        if ((clientAiming || (reloadingClient && prevReloadNorm < 0.76))
                && player.onGround()
                && parkourState == ParkourState.NONE) {
            player.setSprinting(false);
        }

        handleReloadKeyInput(player, held, profile, nowMs);
        handleTennoAltFireKey(mc, player, held, profile, nowMs);

        boolean attackHeld = mc.options.keyAttack.isDown();
        boolean attackPressed = attackEdgeQueued || (attackHeld && !attackHeldPrev);
        attackEdgeQueued = false;
        if (!attackHeld) {
            CleanroomSoundEngine.resetDryFireLatch();
        }

        if (profile.fireMechanism() == FireMechanism.SPINNER_AUTO) {
            spoolProgress = (attackHeld && !reloadingClient && !parkourActionLocked && nowMs >= drawReadyAtMs)
                    ? Math.min(1.0f, spoolProgress + 0.045f)
                    : Math.max(0.0f, spoolProgress - 0.09f);
            ClientWeaponState.spinUp = spoolProgress;
        } else {
            ClientWeaponState.spinUp = 0.0f;
        }

        stepClientTriggerAndCharge(player, held, profile, attackHeld, attackPressed, nowMs);
        attackHeldPrev = attackHeld;
    }

    private static void handleReloadKeyInput(LocalPlayer player, ItemStack held, CleanroomGunProfile profile, long nowMs) {
        if (ClientWeaponState.RELOAD_KEY == null) {
            return;
        }
        boolean rDown = ClientWeaponState.RELOAD_KEY.isDown();
        if (com.jax.destiny2mc.progression.ProgressionComponents.isJammed(held)) {
            if (rDown && reloadHoldTicks == 0) {
                reloadHoldTicks = 1;
                PacketDistributor.sendToServer(new com.jax.destiny2mc.progression.ProgressionPayloads.ProgressionActionPayload(
                        com.jax.destiny2mc.progression.ProgressionPayloads.ACTION_CLEAR_JAM, player.getInventory().selected, 0, 0, ""));
            } else if (!rDown) {
                reloadHoldTicks = 0;
            }
            return;
        }
        if (rDown) {
            reloadHoldTicks++;
            if (!profile.supportsHoldRAltMode()) {
                if (reloadHoldTicks == 1) {
                    tryStartClientReload(player, held, profile, nowMs);
                }
            } else if (reloadHoldTicks >= 10 && !reloadHoldTriggered) {
                reloadHoldTriggered = true;
                CleanroomSoundEngine.playModeSwitch(player);
                if (held.getItem() instanceof DestinyGunItem dg && dg.spec.perkId == 5) {
                    GunStateComponent gs = GunStateAccess.getOrInit(held, player);
                    int pool = gs.magazineAmmo() + (player.isCreative() ? 4 : Math.max(0, gs.reserveAmmo()));
                    if (!reloadingClient && gs.altModeFlag() < 4 && (pool >= 2 || (gs.altModeFlag() >= 2 && gs.reserveAmmo() > 0))) {
                        reloadingClient = true;
                        reloadEmptyClient = false;
                        reloadStartWallMs = nowMs;
                        reloadFinishDurationMs = 1100L;
                        prevReloadNorm = 0.0;
                    }
                }
                PacketDistributor.sendToServer(new CleanroomPayloads.ReloadIntentPayload(CleanroomPayloads.RELOAD_HOLD_ALT));
            }
        } else {
            if (reloadHoldTicks > 0 && profile.supportsHoldRAltMode() && !reloadHoldTriggered) {
                tryStartClientReload(player, held, profile, nowMs);
            }
            reloadHoldTicks = 0;
            reloadHoldTriggered = false;
        }
    }

    private static void handleTennoAltFireKey(Minecraft mc, LocalPlayer player, ItemStack held, CleanroomGunProfile profile, long nowMs) {
        if (!(held.getItem() instanceof TennoGunItem tenno) || !tenno.profile().alternate()) {
            tennoAltDryLatched = false;
            return;
        }
        TennoGunSpec spec = tenno.profile();
        TennoGunStats stats = TennoGunStats.of(player, held);
        for (var km : mc.options.keyMappings) {
            if (!"key.destiny2mc.tenno_alt".equals(km.getName())) {
                continue;
            }
            boolean altDown = km.isDown();
            boolean altEdge = km.consumeClick();
            if (!altDown) {
                tennoAltDryLatched = false;
            }
            if (reloadingClient || boltingClient || isActionLockedByParkour(player) || nowMs < drawReadyAtMs || nowMs < nextTennoAltWallMs) {
                return;
            }
            if (spec.family == TennoGunSpec.Family.CEDO) {
                if (altEdge || altDown) {
                    long cdMs = Math.max(800L, stats.shotTicks(50) * 50L);
                    nextTennoAltWallMs = nowMs + cdMs;
                    PacketDistributor.sendToServer(new TennoIntent((byte) 2, clientAiming));
                    triggerClientShotVisualsAndSpline(player, held, profile, true);
                }
            } else if ("phantasma_prime".equals(spec.id())) {
                if (altEdge) {
                    nextTennoAltWallMs = nowMs + 1400L;
                    PacketDistributor.sendToServer(new TennoIntent((byte) 2, clientAiming));
                    triggerClientShotVisualsAndSpline(player, held, profile, true);
                }
            } else if (spec.family == TennoGunSpec.Family.BUBONICO) {
                if (altDown || altEdge) {
                    GunStateComponent gs = GunStateAccess.getOrInit(held, player);
                    if (!player.isCreative() && gs.magazineAmmo() < 9) {
                        if (!tennoAltDryLatched) {
                            tennoAltDryLatched = true;
                            CleanroomSoundEngine.playDryFireOnce(player);
                        }
                        return;
                    }
                    long intervalMs = Math.max(150L, stats.shotTicks(5) * 50L);
                    nextTennoAltWallMs = nowMs + intervalMs;
                    PacketDistributor.sendToServer(new TennoIntent((byte) 2, clientAiming));
                    triggerClientShotVisualsAndSpline(player, held, profile, true);
                }
            }
            return;
        }
    }

    private static void tryStartClientReload(LocalPlayer player, ItemStack held, CleanroomGunProfile profile, long nowMs) {
        if (profile.feed() == FeedMechanism.CAPACITOR || reloadingClient || boltingClient || nowMs < drawReadyAtMs) {
            return;
        }
        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        if (gs.magazineAmmo() >= profile.magazineCapacity()
                && (profile.bolt() == BoltMechanism.OPEN_BOLT || gs.chambered())) {
            return;
        }
        if (!profile.infiniteReserve() && !player.isCreative()) {
            int availRes = held.getItem() instanceof DestinyGunItem dg
                    ? GunDataHelper.getReserve(held, dg.spec)
                    : gs.reserveAmmo();
            boolean hasMatchingBrick = false;
            if (availRes <= 0 && held.getItem() instanceof DestinyGunItem dg) {
                boolean heavy = AmmoTierResolver.of(dg.spec) == AmmoTier.HEAVY;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack inv = player.getInventory().getItem(i);
                    if (heavy && inv.getItem() instanceof HeavyAmmoItem) { hasMatchingBrick = true; break; }
                    if (!heavy && inv.getItem() instanceof SpecialAmmoItem) { hasMatchingBrick = true; break; }
                }
            }
            if (availRes <= 0 && !hasMatchingBrick) {
                CleanroomSoundEngine.playDryFireOnce(player);
                return;
            }
        }
        boolean empty = gs.magazineAmmo() <= 0 && (profile.bolt() == BoltMechanism.OPEN_BOLT || !gs.chambered());
        reloadingClient = true;
        reloadEmptyClient = empty;
        reloadStartWallMs = nowMs;
        reloadFinishDurationMs = empty ? profile.emptyFinishMs() : profile.tacticalFinishMs();
        prevReloadNorm = 0.0;
        chargeProgress = 0.0f;
        chargeCuePlaying = false;
        PacketDistributor.sendToServer(new CleanroomPayloads.ReloadIntentPayload(CleanroomPayloads.RELOAD_START));
    }

    private static boolean isActionLockedByParkour(LocalPlayer player) {
        ParkourState ps = ParkourData.stateOf(player);
        return ps == ParkourState.ROLL || ps == ParkourState.MANTLE;
    }

    /**
     * Exempts mid-air movement and active Parkour 2.0 combat states (Slide, Bullet/Double Jump,
     * Jump Kick, Aim Glide, Wall Dash, Wall Latch) from ground sprint-to-fire lockouts while
     * pausing weapon fire cleanly during tucked Dodge Rolls and two-handed Ledge Mantles.
     */
    private static boolean isSprintBlockingWeapon(LocalPlayer player) {
        ParkourState ps = ParkourData.stateOf(player);
        if (ps == ParkourState.ROLL || ps == ParkourState.MANTLE) {
            return true;
        }
        if (!player.onGround() || ps != ParkourState.NONE) {
            return false;
        }
        return player.isSprinting() && !player.isCrouching() && player.getPose() != Pose.SWIMMING;
    }

    private static void stepClientTriggerAndCharge(
            LocalPlayer player,
            ItemStack held,
            CleanroomGunProfile profile,
            boolean attackHeld,
            boolean attackPressed,
            long nowMs
    ) {
        if (com.jax.destiny2mc.progression.ProgressionComponents.isJammed(held)) {
            continuousBeamActive = false;
            if (attackPressed) {
                CleanroomSoundEngine.playDryFireOnce(player);
            }
            return;
        }
        if (reloadingClient || boltingClient || nowMs < drawReadyAtMs || isSprintBlockingWeapon(player)) {
            continuousBeamActive = false;
            if (chargeProgress > 0.0f) {
                chargeProgress = Math.max(0.0f, chargeProgress - profile.chargeDecayPerTick());
            }
            if (chargeCuePlaying) {
                CleanroomSoundEngine.stopReloadOrChargeCue();
                chargeCuePlaying = false;
            }
            return;
        }

        GunStateComponent gs = GunStateAccess.getOrInit(held, player);
        int readyRounds = GunStateAccess.totalReadyRounds(gs, profile);

        long cooldownMs = (profile.fireMechanism() == FireMechanism.BURST || profile.salvoCount() > 1)
                ? profile.burstMinIntervalMs()
                : profile.interShotIntervalMs(spoolProgress);
        boolean readyToFire = (nowMs - lastShotWallMs) >= cooldownMs;

        if (profile.bolt() == BoltMechanism.MANUAL_ACTION && !gs.chambered() && gs.magazineAmmo() > 0) {
            if (attackPressed && readyToFire) {
                boltingClient = true;
                boltStartWallMs = nowMs;
                boltDurationMs = profile.boltActionMs();
                prevBoltNorm = 0.0;
                PacketDistributor.sendToServer(new CleanroomPayloads.BoltIntentPayload((byte) 0));
            }
            return;
        }

        if (profile.chargeDurationMs() > 0L) {
            float stepUp = 50.0f / (float) profile.chargeDurationMs();
            if (attackHeld && readyToFire) {
                if (!player.isCreative() && readyRounds <= 0) {
                    CleanroomSoundEngine.playDryFireOnce(player);
                    tryStartClientReload(player, held, profile, nowMs);
                    return;
                }
                if (!chargeCuePlaying) {
                    CleanroomSoundEngine.playChargeStart(player, profile);
                    chargeCuePlaying = true;
                }
                chargeProgress = Math.min(1.0f, chargeProgress + stepUp);
                if (profile.fireMechanism() == FireMechanism.CHARGE_AUTO && chargeProgress >= 1.0f) {
                    dispatchClientShot(player, held, profile, chargeProgress, nowMs);
                    chargeProgress = 0.0f;
                    chargeCuePlaying = false;
                }
            } else {
                if (!attackHeld && attackHeldPrev
                        && profile.fireMechanism() == FireMechanism.CHARGE_HOLD_RELEASE
                        && chargeProgress >= profile.chargeFireThreshold()
                        && readyToFire) {
                    dispatchClientShot(player, held, profile, chargeProgress, nowMs);
                    chargeProgress = 0.0f;
                    chargeCuePlaying = false;
                } else {
                    chargeProgress = Math.max(0.0f, chargeProgress - profile.chargeDecayPerTick());
                    if (chargeCuePlaying && !attackHeld) {
                        CleanroomSoundEngine.stopReloadOrChargeCue();
                        chargeCuePlaying = false;
                    }
                }
            }
            return;
        }

        if (profile.fireMechanism() == FireMechanism.BEAM_CONTINUOUS) {
            boolean canBeam = (attackHeld || attackPressed) && (player.isCreative() || readyRounds > 0);
            continuousBeamActive = canBeam;
            if (!canBeam) {
                if ((attackHeld || attackPressed) && !player.isCreative() && readyRounds <= 0) {
                    CleanroomSoundEngine.playDryFireOnce(player);
                    if (profile.feed() == FeedMechanism.MAGAZINE) {
                        tryStartClientReload(player, held, profile, nowMs);
                    }
                }
                return;
            }
            CleanroomSoundEngine.tickContinuousBeamHum(player, profile);
            if (readyToFire) {
                dispatchClientShot(player, held, profile, 1.0f, nowMs);
            }
            return;
        }

        continuousBeamActive = false;
        boolean triggerActive = switch (profile.fireMechanism()) {
            case AUTO, SPINNER_AUTO -> attackHeld || attackPressed;
            case SEMI, BURST -> attackPressed;
            default -> attackPressed;
        };
        if (!triggerActive || !readyToFire) {
            return;
        }
        if (!player.isCreative() && readyRounds <= 0) {
            CleanroomSoundEngine.playDryFireOnce(player);
            if (profile.feed() == FeedMechanism.MAGAZINE) {
                tryStartClientReload(player, held, profile, nowMs);
            }
            return;
        }
        dispatchClientShot(player, held, profile, 1.0f, nowMs);
    }

    private static void dispatchClientShot(LocalPlayer player, ItemStack held, CleanroomGunProfile profile, float charge, long nowMs) {
        lastShotWallMs = nowMs;
        long relMs = nowMs - clientBaseClockMs;
        PacketDistributor.sendToServer(new CleanroomPayloads.ShootIntentPayload(
                relMs, player.getXRot(), player.getYRot(), charge));

        triggerClientShotVisualsAndSpline(player, held, profile, false);

        if (profile.salvoCount() > 1) {
            pendingVisualPulses = profile.salvoCount() - 1;
            visualPulseSpacingMs = profile.salvoSpacingMs();
            nextVisualPulseWallMs = nowMs + visualPulseSpacingMs;
        } else if (profile.fireMechanism() == FireMechanism.BURST && profile.burstCount() > 1) {
            GunStateComponent gs = GunStateAccess.getOrInit(held, player);
            int avail = player.isCreative() ? profile.burstCount() : Math.min(profile.burstCount(), Math.max(1, gs.magazineAmmo()));
            pendingVisualPulses = Math.max(0, avail - 1);
            visualPulseSpacingMs = profile.burstStepIntervalMs();
            nextVisualPulseWallMs = nowMs + visualPulseSpacingMs;
        }
    }

    private static void triggerClientShotVisualsAndSpline(
            LocalPlayer player,
            ItemStack held,
            CleanroomGunProfile profile,
            boolean altProjectileOnly
    ) {
        if (profile.fireMechanism() == FireMechanism.BEAM_CONTINUOUS && !altProjectileOnly) {
            ClientWeaponState.recoil = Math.max(ClientWeaponState.recoil, 0.14f);
            ClientWeaponState.muzzleFlashTicks = 2;
            return;
        }
        if (profile.dualWield()) {
            dualMuzzleToggle = -dualMuzzleToggle;
        }

        int mainSign = player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        GunFxArchetype fxArch = GunFxArchetype.fromHeldStack(held);
        boolean honedActive = held.getItem() instanceof DestinyGunItem dg
                && dg.spec.perkId == 5
                && GunStateAccess.getOrInit(held, player).altModeFlag() > 1;
        EffectProfile baseProfile = honedActive
                ? EffectProfile.RESONANCE
                : EffectProfile.fromElement(profile.visualElement());
        EffectProfile fxProfile = GunFxArchetype.resolveWeaponProfile(held, baseProfile);
        boolean muzzleFlashOnly = altProjectileOnly
                || fxArch == GunFxArchetype.ORDNANCE_EXPLOSION
                || profile.explosionRadiusBlocks() >= 2.5f;
        float spreadDeg = profile.spreadFor(SpreadStance.resolve(player, smoothedAimProgress), smoothedAimProgress)
                + ClientWeaponState.bloom * 1.15f * (1.0f - smoothedAimProgress * 0.70f);

        if (profile.dualWield() && profile.shotPattern() == ShotPattern.TWIN_PARALLEL) {
            FirstPersonMuzzleTracker.emitClientPredictedShot(
                    player, held, fxArch, fxProfile, profile.effectiveRangeBlocks(), 1, spreadDeg, mainSign, muzzleFlashOnly);
            FirstPersonMuzzleTracker.emitClientPredictedShot(
                    player, held, fxArch, fxProfile, profile.effectiveRangeBlocks(), 1, spreadDeg, -mainSign, muzzleFlashOnly);
        } else {
            int barrelSign = profile.dualWield() ? (dualMuzzleToggle * mainSign) : mainSign;
            FirstPersonMuzzleTracker.emitClientPredictedShot(
                    player, held, fxArch, fxProfile, profile.effectiveRangeBlocks(),
                    Math.max(1, profile.pelletsPerShot()), spreadDeg, barrelSign, muzzleFlashOnly);
        }

        WeaponSwayController.onShotFired();
        CleanroomSoundEngine.playFirstPersonFire(player, profile, smoothedAimProgress);

        ClientWeaponState.recoil = 1.0f;
        ClientWeaponState.muzzleFlashTicks = 2;
        ClientWeaponState.bloom = Math.min(1.0f, ClientWeaponState.bloom + 0.38f);

        float zoom = resolveEffectiveMagnification(held, profile);
        float adsDamp = (1.0f - smoothedAimProgress)
                + smoothedAimProgress / (float) Math.min(Math.sqrt(Math.max(1.0f, zoom)), 1.5);
        if (!player.isSwimming() && player.getPose() == Pose.SWIMMING) {
            adsDamp *= profile.recoilEnvelope().crawlMultiplier();
        }
        adsDamp *= HudConfig.getRecoilMultiplier();
        if (profile.fireMechanism() == FireMechanism.SPINNER_AUTO) {
            adsDamp *= (1.0f - spoolProgress * 0.25f);
        }

        activePitchSpline = CubicRecoilSpline.build(profile.recoilEnvelope().pitchKnots(), adsDamp, player.getRandom());
        activeYawSpline = CubicRecoilSpline.build(profile.recoilEnvelope().yawKnots(), adsDamp, player.getRandom());
        splineOriginWallMs = CleanroomClock.nowMillis();
        ClientWeaponState.recoilRoll = (player.getRandom().nextFloat() - 0.5f) * 1.4f * adsDamp;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        ClientWeaponState.lastPartialTick = (float) event.getPartialTick();
        if (player == null || splineOriginWallMs < 0L) {
            return;
        }
        long elapsedMs = CleanroomClock.nowMillis() - splineOriginWallMs;
        if (activePitchSpline != null && activePitchSpline.isActiveAt(elapsedMs)) {
            float dPitch = activePitchSpline.sampleDelta(elapsedMs);
            player.setXRot(Mth.clamp(player.getXRot() - dPitch, -89.5f, 89.5f));
        }
        if (activeYawSpline != null && activeYawSpline.isActiveAt(elapsedMs)) {
            float dYaw = activeYawSpline.sampleDelta(elapsedMs);
            player.setYRot(player.getYRot() + dYaw);
        }
    }

    public static void applyCleanroomViewportFov(ViewportEvent.ComputeFov event) {
        if (!(event.getCamera().getEntity() instanceof Player player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(stack, player);
        float dt = 1.0f / 60.0f;
        if (profile == null || smoothedAimProgress <= 0.001f) {
            if (event.usedConfiguredFov()) {
                WORLD_FOV_SMOOTHER.reset((float) event.getFOV());
            } else {
                HAND_FOV_SMOOTHER.reset((float) event.getFOV());
            }
            return;
        }

        OpticMountData optic = OpticMountSlot.resolve(stack);
        if (event.usedConfiguredFov()) {
            float mag = optic.isPresent() ? optic.magnification() : profile.opticalMagnification();
            float curve = AdsChannelCurve.DEFAULT_WORLD_FOV.evaluate(smoothedAimProgress);
            double targetZoom = 1.0 + (mag - 1.0) * curve;
            double targetFov = SpringDamper.magnificationToFov(targetZoom, event.getFOV());
            event.setFOV(WORLD_FOV_SMOOTHER.update(dt, (float) targetFov));
        } else {
            double baseHandFov = event.getFOV();
            double adsHandFov = optic.isPresent() && optic.adsModelFov() > 10.0f
                    ? optic.adsModelFov()
                    : (SniperScopeOverlay.isScopedSniper(stack) ? 46.0 : 56.0);
            float curve = AdsChannelCurve.DEFAULT_HAND_FOV.evaluate(smoothedAimProgress);
            double targetFov = Mth.lerp(curve, baseHandFov, Math.min(baseHandFov, adsHandFov));
            event.setFOV(HAND_FOV_SMOOTHER.update(dt, (float) targetFov));
        }
    }

    @SubscribeEvent
    public static void onRenderCrosshairLayer(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }
        renderCleanroomHitMarker(event.getGuiGraphics());
    }

    public static void renderCleanroomHitMarker(GuiGraphics gui) {
        long now = CleanroomClock.nowMillis();
        long hitAge = now - hitMarkerWallMs;
        long killAge = now - killMarkerWallMs;
        boolean killActive = killAge >= 0L && killAge < HIT_MARKER_KEEP_MS;
        boolean hitActive = hitAge >= 0L && hitAge < HIT_MARKER_KEEP_MS;
        if (!killActive && !hitActive) {
            return;
        }

        float ageMs = killActive ? killAge : hitAge;
        float alpha = Mth.clamp(1.0f - ageMs / (float) HIT_MARKER_KEEP_MS, 0.0f, 1.0f);
        int expand = Math.round(3.0f + (killActive ? (killAge * 4.0f / HIT_MARKER_KEEP_MS) : 0.0f));
        boolean headshot = (now - headshotMarkerWallMs) < HIT_MARKER_KEEP_MS;

        int rgb = headshot ? 0xFF3B30 : (killActive ? 0xFFB830 : 0xFFFFFF);
        int color = ((int) (alpha * 235.0f) << 24) | rgb;

        int cx = gui.guiWidth() / 2;
        int cy = gui.guiHeight() / 2;
        RenderSystem.enableBlend();
        for (int i = 0; i < 5; i++) {
            int d = expand + i;
            gui.fill(cx - d - 1, cy - d - 1, cx - d, cy - d, color);
            gui.fill(cx + d + 1, cy - d - 1, cx + d + 2, cy - d, color);
            gui.fill(cx - d - 1, cy + d + 1, cx - d, cy + d + 2, color);
            gui.fill(cx + d + 1, cy + d + 1, cx + d + 2, cy + d + 2, color);
        }
    }

    public static float resolveEffectiveMagnification(ItemStack stack, CleanroomGunProfile profile) {
        OpticMountData optic = OpticMountSlot.resolve(stack);
        if (optic.isPresent()) {
            return optic.magnification();
        }
        return profile != null ? profile.opticalMagnification() : SniperScopeOverlay.getOpticalMagnification(stack);
    }

    private static void resetAllClientState() {
        currentWeaponId = null;
        currentSlot = -1;
        clientAiming = false;
        rawAimProgress = 0.0f;
        smoothedAimProgress = 0.0f;
        reloadingClient = false;
        boltingClient = false;
        chargeProgress = 0.0f;
        chargeCuePlaying = false;
        spoolProgress = 0.0f;
        continuousBeamActive = false;
        dualMuzzleToggle = -1;
        pendingVisualPulses = 0;
        activePitchSpline = null;
        activeYawSpline = null;
        splineOriginWallMs = -1L;
        CleanroomSoundEngine.stopReloadOrChargeCue();
        CleanroomSoundEngine.resetDryFireLatch();
    }
}
