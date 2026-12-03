package com.jax.destiny2mc.ageless.fx.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.ageless.fx.api.DynamicParameter;
import com.jax.destiny2mc.ageless.fx.api.EmitterSpace;
import com.jax.destiny2mc.ageless.fx.api.FxClientBridge;
import com.jax.destiny2mc.ageless.fx.api.MuzzleAnchorHook;
import com.jax.destiny2mc.ageless.fx.api.ParticleEmitterInfo;
import com.jax.destiny2mc.client.ClientWeaponState;
import com.jax.destiny2mc.client.gunfeel.WeaponSwayController;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Client multi-track particle manager & renderer for WORLD and FIRST_PERSON_MAINHAND / OFFHAND spaces.
 * Automatically binds FxClientBridge, resolves 1P ADS barrel anchors via MuzzleAnchorHook, and coalesces
 * rapid elemental trace ticks into smooth NamedEmitter continuous beams.
 */
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class WorldEffects {
    private static final int MAX_ONESHOT_WORLD = 240;
    private static final int MAX_ONESHOT_FPV = 16;
    private static final int MAX_QUADS_WORLD = 4096;
    private static final int MAX_QUADS_FPV = 256;

    private static final EnumMap<EmitterSpace, ArrayDeque<ParticleInstance>> ONESHOTS = new EnumMap<>(EmitterSpace.class);
    private static final EnumMap<EmitterSpace, Map<ResourceLocation, ParticleInstance>> NAMED = new EnumMap<>(EmitterSpace.class);
    private static final Map<Integer, BeamTrackSlot> AUTO_BEAM_SLOTS = new LinkedHashMap<>();
    private static ClientLevel owner;
    private static long lastFpvFlashMs;

    static {
        for (EmitterSpace space : EmitterSpace.values()) {
            ONESHOTS.put(space, new ArrayDeque<>());
            NAMED.put(space, new LinkedHashMap<>());
        }
        // Default 1P muzzle resolver backed by main's ClientWeaponState + WeaponSwayController.
        // WeaponREVAMP's CleanroomClientController can override this via MuzzleAnchorHook.Registry.register(...)
        MuzzleAnchorHook.Registry.register((partialTick, handSign, out) -> {
            float aim = ClientWeaponState.getSmoothAds(partialTick);
            out[0] = Mth.lerp(aim, 0.62, 0.56);
            out[1] = Mth.lerp(WeaponSwayController.adsX(aim), 0.105, 0.0) * handSign;
            out[2] = Mth.lerp(WeaponSwayController.adsY(aim), -0.115, -0.045);
            return true;
        });
        FxClientBridge.bindClientSink(new FxClientBridge.Sink() {
            @Override
            public void receiveCue(VoxelCue cue) {
                WorldEffects.receive(cue);
            }

            @Override
            public void spawnEmitter(ResourceLocation dimension, ParticleEmitterInfo info) {
                WorldEffects.receiveEmitter(dimension, info);
            }

            @Override
            public void updateParameters(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, List<DynamicParameter> parameters) {
                ParticleInstance inst = NAMED.get(space).get(emitterName);
                if (inst != null && inst.definition().id().equals(effek)) {
                    inst.applyParameters(parameters);
                }
            }

            @Override
            public void sendTriggers(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, int[] triggers) {
                ParticleInstance inst = NAMED.get(space).get(emitterName);
                if (inst != null && inst.definition().id().equals(effek)) {
                    for (int trig : triggers) {
                        inst.onTrigger(trig);
                    }
                }
            }
        });
    }

    private record BeamTrackSlot(ResourceLocation key, EffectProfile profile, Vec3 lastStart, long lastTick) {}

    private WorldEffects() {}

    private static void syncWorld(@Nullable ClientLevel level) {
        if (owner != level) {
            for (EmitterSpace s : EmitterSpace.values()) {
                ONESHOTS.get(s).clear();
                NAMED.get(s).clear();
            }
            AUTO_BEAM_SLOTS.clear();
            owner = level;
        }
    }

    /** Backwards-compatible VoxelCue entry point mapping legacy cues onto multi-track EffectDefinitions. */
    public static void receive(VoxelCue cue) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        syncWorld(level);
        if (level == null
                || !level.dimension().location().equals(cue.dimension())
                || !Double.isFinite(cue.start().lengthSqr())
                || !Double.isFinite(cue.end().lengthSqr())
                || cue.start().distanceToSqr(cue.end()) > 513.0 * 513.0
                || !Float.isFinite(cue.radius())) {
            return;
        }

        long now = level.getGameTime();
        // Auto-coalesce rapid non-kinetic TRACE cues (within 3 ticks and 1.25m origin) into a smooth NamedEmitter beam!
        if (cue.kind() == VoxelCue.Kind.TRACE && cue.profile() != EffectProfile.KINETIC
                && cue.start().distanceToSqr(cue.end()) > 0.35 * 0.35) {
            ResourceLocation coalescedKey = tryMatchRapidBeam(cue, now);
            if (coalescedKey != null) {
                ParticleEmitterInfo beamInfo = ParticleEmitterInfo.create(VoxelEffects.EFFEK_CONTINUOUS_BEAM, coalescedKey)
                        .profile(cue.profile())
                        .position(cue.start())
                        .endpoint(cue.end())
                        .parameter(DynamicParameter.PARAM_WIDTH_SCALE, Math.clamp(cue.radius(), 0.5f, 2.5f))
                        .seed(cue.seed());
                spawnResolved(level, beamInfo, now);
                maybeSpawnLocalFpvMuzzle(mc, level, cue.start(), cue.profile(), now);
                return;
            }
        }

        ResourceLocation effekId = switch (cue.kind()) {
            case TRACE -> cue.profile() == EffectProfile.KINETIC
                    ? VoxelEffects.EFFEK_KINETIC_TRACER
                    : VoxelEffects.EFFEK_ELEMENTAL_TRACE;
            case BURST -> VoxelEffects.EFFEK_ORDNANCE_EXPLOSION;
            case RING -> VoxelEffects.EFFEK_TACTICAL_RING;
            case BLINK_IN -> VoxelEffects.EFFEK_WARP_BLINK_IN;
            case BLINK_OUT -> VoxelEffects.EFFEK_WARP_BLINK_OUT;
            case CLOUD -> VoxelEffects.EFFEK_MIASMA_CLOUD;
        };

        ParticleEmitterInfo info = ParticleEmitterInfo.create(effekId)
                .profile(cue.profile())
                .position(cue.start())
                .endpoint(cue.end())
                .scale(cue.radius())
                .parameter(DynamicParameter.PARAM_RADIUS, cue.radius())
                .parameter(DynamicParameter.PARAM_WIDTH_SCALE, cue.kind() == VoxelCue.Kind.TRACE ? Math.clamp(cue.radius(), 0.6f, 2.2f) : 1.0f)
                .seed(cue.seed());

        spawnResolved(level, info, now);
        if (cue.kind() == VoxelCue.Kind.TRACE) {
            maybeSpawnLocalFpvMuzzle(mc, level, cue.start(), cue.profile(), now);
        }
    }

    public static void receiveEmitter(ResourceLocation dimension, ParticleEmitterInfo info) {
        ClientLevel level = Minecraft.getInstance().level;
        syncWorld(level);
        if (level == null || !level.dimension().location().equals(dimension)) {
            return;
        }
        spawnResolved(level, info, level.getGameTime());
    }

    /** Lightweight client-only projectile wake spark/smoke helper invoked by BoltMesh at most once per entity tick. */
    public static void spawnClientProjectileWake(Vec3 worldPos, Vec3 velocity, EffectProfile profile, int seed) {
        ClientLevel level = Minecraft.getInstance().level;
        syncWorld(level);
        if (level == null || ONESHOTS.get(EmitterSpace.WORLD).size() >= MAX_ONESHOT_WORLD - 16) {
            return;
        }
        ParticleEmitterInfo wake = ParticleEmitterInfo.create(VoxelEffects.EFFEK_KINETIC_TRACER)
                .profile(profile)
                .position(worldPos)
                .endpoint(worldPos.subtract(velocity.scale(0.65)))
                .parameter(DynamicParameter.PARAM_RADIUS, 0.35f)
                .parameter(DynamicParameter.PARAM_DURATION_SCALE, 0.5f)
                .parameter(DynamicParameter.PARAM_WIDTH_SCALE, 0.55f)
                .seed(seed);
        spawnResolved(level, wake, level.getGameTime());
    }

    private static @Nullable ResourceLocation tryMatchRapidBeam(VoxelCue cue, long now) {
        int matchedBucket = -1;
        for (var entry : AUTO_BEAM_SLOTS.entrySet()) {
            BeamTrackSlot slot = entry.getValue();
            if (slot.profile() == cue.profile()
                    && (now - slot.lastTick()) <= 3
                    && slot.lastStart().distanceToSqr(cue.start()) <= 1.35 * 1.35) {
                matchedBucket = entry.getKey();
                break;
            }
        }
        if (matchedBucket != -1) {
            BeamTrackSlot prev = AUTO_BEAM_SLOTS.get(matchedBucket);
            AUTO_BEAM_SLOTS.put(matchedBucket, new BeamTrackSlot(prev.key(), cue.profile(), cue.start(), now));
            return prev.key();
        }
        // Seed a candidate slot; if a second trace lands within 3 ticks, it seamlessly upgrades to a continuous beam!
        if (AUTO_BEAM_SLOTS.size() >= 24) {
            var firstKey = AUTO_BEAM_SLOTS.keySet().iterator().next();
            AUTO_BEAM_SLOTS.remove(firstKey);
        }
        int bucketId = ((int) (Math.round(cue.start().x * 2.0) * 73856093L
                ^ Math.round(cue.start().z * 2.0) * 19349663L
                ^ cue.profile().ordinal())) & 0x7fffffff;
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath("destiny2mc", "auto_beam_" + bucketId);
        AUTO_BEAM_SLOTS.put(bucketId, new BeamTrackSlot(key, cue.profile(), cue.start(), now));
        return null;
    }

    private static void maybeSpawnLocalFpvMuzzle(Minecraft mc, ClientLevel level, Vec3 cueStart, EffectProfile profile, long nowTick) {
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (!(held.getItem() instanceof DestinyGunItem) && !(held.getItem() instanceof TennoGunItem)) {
            return;
        }
        if (cueStart.distanceToSqr(mc.player.getEyePosition()) > 0.85 * 0.85) {
            return;
        }
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastFpvFlashMs < 42L) {
            return;
        }
        lastFpvFlashMs = nowMs;

        int handSign = mc.player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        double[] fru = new double[] {0.58, 0.10 * handSign, -0.09};
        MuzzleAnchorHook.Registry.active().resolveFirstPersonMuzzle(1.0f, handSign, fru);

        ParticleEmitterInfo fpvInfo = ParticleEmitterInfo.create(VoxelEffects.EFFEK_FPV_MUZZLE_FLASH)
                .space(EmitterSpace.FIRST_PERSON_MAINHAND)
                .profile(profile)
                .position(fru[1], fru[2], -fru[0])
                .endpoint(fru[1], fru[2], -(fru[0] + 0.35))
                .seed((int) nowMs);
        spawnResolved(level, fpvInfo, nowTick);
    }

    private static void spawnResolved(ClientLevel level, ParticleEmitterInfo info, long nowTick) {
        if (AaaModCompat.tryDelegateIfAssetPresent(level, info)) {
            return;
        }
        EffectDefinition def = EffectRegistry.get(info.effek());
        if (def == null) {
            return;
        }
        EmitterSpace space = info.space();
        if (info.hasEmitter() && info.emitter() != null) {
            Map<ResourceLocation, ParticleInstance> namedMap = NAMED.get(space);
            ParticleInstance existing = namedMap.get(info.emitter());
            if (existing != null && existing.definition() == def && !existing.isExpired(nowTick)) {
                existing.refreshFrom(info, nowTick);
                return;
            }
            namedMap.put(info.emitter(), new ParticleInstance(def, info, level, nowTick));
            return;
        }

        ArrayDeque<ParticleInstance> deque = ONESHOTS.get(space);
        int cap = space == EmitterSpace.WORLD ? MAX_ONESHOT_WORLD : MAX_ONESHOT_FPV;
        while (deque.size() >= cap) {
            deque.removeFirst();
        }
        deque.addLast(new ParticleInstance(def, info, level, nowTick));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        syncWorld(level);
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        for (EmitterSpace space : EmitterSpace.values()) {
            ONESHOTS.get(space).removeIf(inst -> inst.isExpired(now));
            NAMED.get(space).values().removeIf(inst -> inst.isExpired(now));
        }
        AUTO_BEAM_SLOTS.values().removeIf(slot -> (now - slot.lastTick()) > 6);
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        ArrayDeque<ParticleInstance> worldOneShots = ONESHOTS.get(EmitterSpace.WORLD);
        Map<ResourceLocation, ParticleInstance> worldNamed = NAMED.get(EmitterSpace.WORLD);
        if (worldOneShots.isEmpty() && worldNamed.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != owner) {
            return;
        }

        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + partial;
        var buffers = mc.renderBuffers().bufferSource();
        FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(
                buffers,
                event.getPoseStack().last().pose(),
                event.getCamera(),
                MAX_QUADS_WORLD
        );

        boolean firstPerson = mc.options.getCameraType().isFirstPerson() && mc.player != null;
        int handSign = firstPerson && mc.player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        double[] fru = new double[3];
        boolean hasMuzzleHook = firstPerson && MuzzleAnchorHook.Registry.active().resolveFirstPersonMuzzle(partial, handSign, fru);

        // Render named continuous beams first so sustained trace beams never starve under heavy explosions
        for (ParticleInstance inst : worldNamed.values()) {
            if (batcher.full()) {
                break;
            }
            Vec3 muzzleOverride = computeCameraMuzzleIfEyeOrigin(inst, eye, hasMuzzleHook, fru);
            inst.render(batcher, eye, now, partial, muzzleOverride);
        }

        var it = worldOneShots.descendingIterator();
        while (it.hasNext() && !batcher.full()) {
            ParticleInstance inst = it.next();
            Vec3 muzzleOverride = computeCameraMuzzleIfEyeOrigin(inst, eye, hasMuzzleHook, fru);
            inst.render(batcher, eye, now, partial, muzzleOverride);
        }

        FxRenderTypes.flushAll(buffers);
    }

    @SubscribeEvent
    public static void renderFirstPersonHand(RenderHandEvent event) {
        EmitterSpace space = event.getHand() == InteractionHand.MAIN_HAND
                ? EmitterSpace.FIRST_PERSON_MAINHAND
                : EmitterSpace.FIRST_PERSON_OFFHAND;
        ArrayDeque<ParticleInstance> handOneShots = ONESHOTS.get(space);
        Map<ResourceLocation, ParticleInstance> handNamed = NAMED.get(space);
        if (handOneShots.isEmpty() && handNamed.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != owner) {
            return;
        }

        float partial = event.getPartialTick();
        double now = mc.level.getGameTime() + partial;
        PoseStack poseStack = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();

        // In view/hand space, camera sits at origin looking down -Z with +X right, +Y up
        FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(
                buffers,
                poseStack.last().pose(),
                new Vec3(1.0, 0.0, 0.0),
                new Vec3(0.0, 1.0, 0.0),
                new Vec3(0.0, 0.0, -1.0),
                MAX_QUADS_FPV
        );

        for (ParticleInstance inst : handNamed.values()) {
            if (!batcher.full()) {
                inst.render(batcher, Vec3.ZERO, now, partial, null);
            }
        }
        var it = handOneShots.descendingIterator();
        while (it.hasNext() && !batcher.full()) {
            it.next().render(batcher, Vec3.ZERO, now, partial, null);
        }
        FxRenderTypes.flushAll(buffers);
    }

    private static @Nullable Vec3 computeCameraMuzzleIfEyeOrigin(
            ParticleInstance inst,
            Vec3 cameraEye,
            boolean hasMuzzleHook,
            double[] fru
    ) {
        if (!hasMuzzleHook) {
            return null;
        }
        ResourceLocation id = inst.definition().id();
        if (!id.equals(VoxelEffects.EFFEK_KINETIC_TRACER)
                && !id.equals(VoxelEffects.EFFEK_ELEMENTAL_TRACE)
                && !id.equals(VoxelEffects.EFFEK_CONTINUOUS_BEAM)) {
            return null;
        }
        Vec3 relStart = inst.peekTargetStart().subtract(cameraEye);
        Vec3 relEnd = inst.peekTargetEnd().subtract(cameraEye);
        // Only offset eye-origin shots (< 0.18m from camera eye); Tenno & Cleanroom barrel-offset shots already start at the muzzle!
        if (relStart.lengthSqr() >= 0.18 * 0.18 || relEnd.distanceToSqr(relStart) < 0.35 * 0.35) {
            return null;
        }
        Basis rayBasis = Basis.fromForward(relEnd.subtract(relStart));
        // rayBasis.right() points left in Mojang's Y-up right-handed cross(up, dir), matching VoxelMesh.side(dir)
        return relStart
                .add(rayBasis.forward().scale(fru[0]))
                .add(rayBasis.right().scale(-fru[1]))
                .add(rayBasis.up().scale(fru[2]));
    }
}
