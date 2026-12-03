package com.jax.destiny2mc.cleanroom.client.sound;

import com.jax.destiny2mc.cleanroom.network.CleanroomPayloads;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.client.sound.GunSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 4-Layer Clean-Room Acoustic Pipeline (Physical Client Only):
 * 1. 1P Close Fire + Mechanical Carrier Action (relative stereo, concurrency-capped).
 * 2. 3P Spatial Blast + Distant Outdoor Tail (Attenuation.NONE with custom quadratic falloff).
 * 3. Half-open (prevS, currS] timestamp-synced Foley cues (mag_out, mag_in, bolt_catch, bolt_pull/close, charge whine).
 * 4. Trigger-latched dry_fire click (once per trigger pull) and relative hit/headshot/kill stingers.
 */
@OnlyIn(Dist.CLIENT)
public final class CleanroomSoundEngine {
    private static final int FIRE_CONCURRENCY = 4;
    private static final int FOLEY_CONCURRENCY = 2;
    private static final int HIT_CONCURRENCY = 2;

    private record ChannelKey(int entityId, ResourceLocation soundId) {}
    private static final Map<ChannelKey, ArrayDeque<GunSoundInstance>> ACTIVE_CHANNELS = new HashMap<>();

    private static GunSoundInstance activeReloadOrChargeCue = null;
    private static boolean dryFireLatched = false;

    private CleanroomSoundEngine() {}

    public static void resetDryFireLatch() {
        dryFireLatched = false;
    }

    private static long lastBeamHumMs = 0L;

    public static void tickContinuousBeamHum(LocalPlayer player, CleanroomGunProfile profile) {
        if (player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBeamHumMs < 160L) {
            return;
        }
        lastBeamHumMs = now;
        String path = profile.weaponId().getPath();
        if (path.startsWith("ignis")) {
            playLayer(player, mc("item.firecharge.use"), 0.28f, 1.32f, 24, true, 2);
        } else if (path.contains("nukor")) {
            playLayer(player, mc("block.beacon.ambient"), 0.42f, 1.85f, 24, true, 2);
            playLayer(player, mc("block.amethyst_block.chime"), 0.18f, 1.95f, 16, true, 2);
        } else {
            playLayer(player, mc("block.beacon.ambient"), 0.36f, 1.72f, 24, true, 2);
        }
    }

    public static void playDryFireOnce(LocalPlayer player) {
        if (player == null || dryFireLatched) {
            return;
        }
        dryFireLatched = true;
        float jitter = (player.getRandom().nextFloat() - 0.5f) * 0.08f;
        playLayer(player, resolveSound("destiny2mc", "weapon.dry_fire", "block.DISPENSER.fail".toLowerCase()),
                0.70f, 1.68f + jitter, 16, true, FOLEY_CONCURRENCY);
        playLayer(player, mc("UI_BUTTON_CLICK"), 0.25f, 1.95f + jitter, 12, true, FOLEY_CONCURRENCY);
    }

    public static void playFirstPersonFire(LocalPlayer player, CleanroomGunProfile profile, float aimProgress) {
        if (player == null) {
            return;
        }
        stopReloadOrChargeCue();
        float jitter = (player.getRandom().nextFloat() - 0.5f) * 0.09f;
        float adsFocus = 1.0f + aimProgress * 0.04f;

        // Custom weapon .ogg override if present in resource pack
        ResourceLocation customFire = ResourceLocation.fromNamespaceAndPath("destiny2mc",
                "weapon." + profile.weaponId().getPath() + ".fire");
        if (hasRegisteredSound(customFire)) {
            playLayer(player, customFire, 0.92f, 1.0f + jitter * 0.5f, profile.fireSoundRadiusBlocks(), true, FIRE_CONCURRENCY);
        } else if (profile.suppressed()) {
            playLayer(player, mc("entity.arrow.shoot"), 0.48f, 1.55f + jitter, 18, true, FIRE_CONCURRENCY);
            playLayer(player, mc("block.copper.hit"), 0.34f, 1.85f + jitter, 18, true, FIRE_CONCURRENCY);
        } else {
            // Layer 1A: Close Blast
            switch (profile.archetypeCode()) {
                case 1 -> playLayer(player, mc("entity.firework_rocket.blast"), 0.80f, 1.12f * adsFocus + jitter, 80, true, FIRE_CONCURRENCY);
                case 2 -> playLayer(player, mc("entity.firework_rocket.large_blast"), 0.94f, 0.76f + jitter * 0.6f, 120, true, FIRE_CONCURRENCY);
                case 3 -> playLayer(player, mc("entity.generic.explode"), 0.58f, 1.16f + jitter, 96, true, FIRE_CONCURRENCY);
                case 4, 5 -> {
                    playLayer(player, mc("entity.warden.sonic_boom"), 0.30f, (profile.archetypeCode() == 5 ? 1.82f : 1.52f) + jitter, 96, true, 3);
                    playLayer(player, mc("entity.firework_rocket.blast"), 0.68f, 1.35f + jitter, 80, true, FIRE_CONCURRENCY);
                }
                case 6 -> playLayer(player, mc("entity.firework_rocket.twinkle"), 0.32f, 1.82f + jitter * 0.4f, 48, true, 2);
                case 7 -> playLayer(player, mc("entity.firework_rocket.launch"), 0.92f, 0.70f + jitter, 112, true, 3);
                case 8 -> playLayer(player, mc("entity.firework_rocket.blast"), 0.74f, 0.64f + jitter, 80, true, 3);
                case 9 -> playLayer(player, mc("entity.arrow.shoot"), 0.88f, 1.18f + jitter, 48, true, 3);
                default -> {
                    float basePitch = profile.roundsPerMinute() >= 600 ? 1.54f : (profile.magazineCapacity() >= 55 ? 0.88f : 1.26f);
                    playLayer(player, mc("entity.firework_rocket.blast"), 0.66f, basePitch * adsFocus + jitter, 84, true, FIRE_CONCURRENCY);
                }
            }
            // Layer 1B: Mechanical Bolt/Carrier Action Transient
            if (profile.fireMechanism() != FireMechanism.BEAM_CONTINUOUS) {
                playLayer(player, mc("block.netherite_block.hit"), 0.36f, 1.62f + jitter, 24, true, FIRE_CONCURRENCY);
            }
            // Layer 1C: Subtle Outdoor Reverberation Tail
            if (profile.fireSoundRadiusBlocks() >= 96) {
                playLayer(player, mc("entity.lightning_bolt.thunder"), 0.14f, 1.75f + jitter * 0.5f, 120, true, 2);
            }
        }
    }

    public static void playChargeStart(LocalPlayer player, CleanroomGunProfile profile) {
        if (player == null) {
            return;
        }
        stopReloadOrChargeCue();
        float pitch = profile.fireMechanism() == FireMechanism.CHARGE_HOLD_RELEASE ? 1.15f : 1.48f;
        SoundEvent ev = SoundEvent.createVariableRangeEvent(
                profile.fireMechanism() == FireMechanism.CHARGE_HOLD_RELEASE
                        ? mc("item.crossbow.loading_middle")
                        : mc("block.respawn_anchor.charge"));
        activeReloadOrChargeCue = new GunSoundInstance(ev, SoundSource.PLAYERS, 0.42f, pitch, player, 16, true);
        Minecraft.getInstance().getSoundManager().play(activeReloadOrChargeCue);
    }

    public static void stopReloadOrChargeCue() {
        if (activeReloadOrChargeCue != null) {
            activeReloadOrChargeCue.stopNow();
            activeReloadOrChargeCue = null;
        }
    }

    /**
     * Evaluates half-open normalized reload timeline (prevNorm, currNorm] so Foley cues fire
     * deterministically at exact state progress percentages and halt immediately if cancelled.
     */
    public static void stepReloadFoleyWindow(LocalPlayer player, double prevNorm, double currNorm, boolean emptyReload) {
        if (player == null || currNorm <= prevNorm) {
            return;
        }
        if (crossed(prevNorm, currNorm, 0.10)) {
            // Magazine release / breech open
            activeReloadOrChargeCue = playLayer(player, mc("item.crossbow.loading_start"), 0.68f, 1.22f, 16, true, FOLEY_CONCURRENCY);
        }
        if (crossed(prevNorm, currNorm, 0.58)) {
            // Magazine seated / feed lock
            activeReloadOrChargeCue = playLayer(player, mc("block.iron_trapdoor.close"), 0.52f, 1.55f, 16, true, FOLEY_CONCURRENCY);
        }
        if (emptyReload && crossed(prevNorm, currNorm, 0.82)) {
            // Bolt catch / charging handle release on empty reload finishing stage
            activeReloadOrChargeCue = playLayer(player, mc("item.crossbow.loading_end"), 0.78f, 1.34f, 16, true, FOLEY_CONCURRENCY);
        } else if (!emptyReload && crossed(prevNorm, currNorm, 0.90)) {
            activeReloadOrChargeCue = playLayer(player, mc("item.armor.equip_iron"), 0.38f, 1.45f, 16, true, FOLEY_CONCURRENCY);
        }
    }

    public static void stepBoltFoleyWindow(LocalPlayer player, double prevNorm, double currNorm) {
        if (player == null || currNorm <= prevNorm) {
            return;
        }
        if (crossed(prevNorm, currNorm, 0.16)) {
            activeReloadOrChargeCue = playLayer(player, mc("block.lever.click"), 0.55f, 1.35f, 16, true, FOLEY_CONCURRENCY);
        }
        if (crossed(prevNorm, currNorm, 0.66)) {
            activeReloadOrChargeCue = playLayer(player, mc("item.crossbow.loading_end"), 0.72f, 1.48f, 16, true, FOLEY_CONCURRENCY);
        }
    }

    public static void playModeSwitch(LocalPlayer player) {
        if (player != null) {
            playLayer(player, mc("block.comparator.click"), 0.62f, 1.55f, 16, true, FOLEY_CONCURRENCY);
        }
    }

    public static void playHitConfirmation(LocalPlayer player, boolean headshot, boolean killed) {
        if (player == null) {
            return;
        }
        if (headshot) {
            playLayer(player, mc("entity.arrow.hit_player"), 0.55f, 1.92f, 16, true, HIT_CONCURRENCY);
            playLayer(player, mc("block.amethyst_cluster.hit"), 0.38f, 1.85f, 16, true, HIT_CONCURRENCY);
        } else {
            playLayer(player, mc("entity.player.hurt_on_fire"), 0.22f, 1.88f, 16, true, HIT_CONCURRENCY);
        }
        if (killed) {
            playLayer(player, mc("entity.experience_orb.pickup"), 0.36f, 1.65f, 16, true, HIT_CONCURRENCY);
        }
    }

    public static void playRemoteThirdPersonCue(CleanroomPayloads.RemoteGunCuePayload cue) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity entity = level.getEntity(cue.shooterEntityId());
        if (!(entity instanceof LivingEntity shooter) || shooter == Minecraft.getInstance().player) {
            return;
        }
        switch (cue.cueType()) {
            case CleanroomPayloads.CUE_FIRE_3P -> {
                // Close/Mid 3P blast + long-range distant tail attenuated quadratically
                playLayer(shooter, mc("entity.firework_rocket.blast"), cue.volume(), cue.pitch(), cue.maxDistanceBlocks(), false, FIRE_CONCURRENCY);
                if (cue.maxDistanceBlocks() >= 48) {
                    playLayer(shooter, mc("entity.generic.explode"), cue.volume() * 0.42f, cue.pitch() * 0.72f,
                            cue.maxDistanceBlocks() + 32, false, 2);
                }
            }
            case CleanroomPayloads.CUE_SILENCED_3P ->
                playLayer(shooter, mc("entity.arrow.shoot"), cue.volume(), cue.pitch() * 1.35f, cue.maxDistanceBlocks(), false, FIRE_CONCURRENCY);
            case CleanroomPayloads.CUE_RELOAD_EMPTY, CleanroomPayloads.CUE_RELOAD_TACTICAL ->
                playLayer(shooter, mc("item.crossbow.loading_start"), 0.60f, 1.20f, cue.maxDistanceBlocks(), false, FOLEY_CONCURRENCY);
            case CleanroomPayloads.CUE_BOLT ->
                playLayer(shooter, mc("item.crossbow.loading_end"), 0.65f, 1.40f, cue.maxDistanceBlocks(), false, FOLEY_CONCURRENCY);
            case CleanroomPayloads.CUE_DRY_FIRE ->
                playLayer(shooter, mc("block.dispenser.fail"), 0.55f, 1.65f, cue.maxDistanceBlocks(), false, FOLEY_CONCURRENCY);
            default -> {}
        }
    }

    private static boolean crossed(double prev, double curr, double mark) {
        return prev < mark && curr >= mark;
    }

    private static ResourceLocation mc(String path) {
        if ("UI_BUTTON_CLICK".equals(path)) {
            return ResourceLocation.fromNamespaceAndPath("minecraft", "ui.button.click");
        }
        return ResourceLocation.fromNamespaceAndPath("minecraft", path);
    }

    private static ResourceLocation resolveSound(String ns, String preferred, String fallbackMc) {
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(ns, preferred);
        return hasRegisteredSound(loc) ? loc : ResourceLocation.fromNamespaceAndPath("minecraft", fallbackMc);
    }

    private static boolean hasRegisteredSound(ResourceLocation id) {
        return Minecraft.getInstance().getSoundManager().getSoundEvent(id) != null;
    }

    private static GunSoundInstance playLayer(Entity source, ResourceLocation soundId, float volume, float pitch,
                                              int maxDistance, boolean relative, int concurrencyCap) {
        var mc = Minecraft.getInstance();
        ChannelKey key = new ChannelKey(source.getId(), soundId);
        ArrayDeque<GunSoundInstance> queue = ACTIVE_CHANNELS.computeIfAbsent(key, unused -> new ArrayDeque<>());
        Iterator<GunSoundInstance> it = queue.iterator();
        while (it.hasNext()) {
            if (!mc.getSoundManager().isActive(it.next())) {
                it.remove();
            }
        }
        while (queue.size() >= concurrencyCap && !queue.isEmpty()) {
            queue.pollFirst().stopNow();
        }
        SoundEvent event = SoundEvent.createVariableRangeEvent(soundId);
        GunSoundInstance instance = new GunSoundInstance(event, SoundSource.PLAYERS, volume, pitch, source, maxDistance, relative);
        if (instance.canPlaySound()) {
            mc.getSoundManager().play(instance);
            queue.addLast(instance);
        }
        return instance;
    }
}
