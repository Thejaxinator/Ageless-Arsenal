package com.jax.destiny2mc.ageless.fx.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.ageless.fx.api.DynamicParameter;
import com.jax.destiny2mc.ageless.fx.api.EmitterSpace;
import com.jax.destiny2mc.ageless.fx.api.FxClientBridge;
import com.jax.destiny2mc.ageless.fx.api.MuzzleAnchorHook;
import com.jax.destiny2mc.ageless.fx.api.ParticleEmitterInfo;
import com.jax.destiny2mc.ageless.fx.client.studio.LocalStreamClientController;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fStack;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class WorldEffects {
    private static final int MAX_WORLD_ONESHOTS = 512;
    private static final int MAX_FPV_ONESHOTS = 16;
    private static final int MAX_WORLD_QUADS = 28672;
    private static final int MAX_FPV_QUADS = 256;

    private static final EnumMap<EmitterSpace, ArrayDeque<ParticleInstance>> ONESHOTS = new EnumMap<>(EmitterSpace.class);
    private static final EnumMap<EmitterSpace, Map<ResourceLocation, ParticleInstance>> NAMED = new EnumMap<>(EmitterSpace.class);
    private static ClientLevel activeLevel;

    static {
        for (EmitterSpace space : EmitterSpace.values()) {
            ONESHOTS.put(space, new ArrayDeque<>());
            NAMED.put(space, new LinkedHashMap<>());
        }
        MuzzleAnchorHook.Registry.register((relStart, relEnd, partial, handSign) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || relEnd.distanceToSqr(relStart) < 0.25 * 0.25) {
                return null;
            }
            if (relStart.lengthSqr() >= 1.45 * 1.45) {
                return null;
            }
            return FirstPersonMuzzleTracker.resolveCameraRelativeMuzzle(
                    mc, mc.player, mc.player.getMainHandItem(), partial, handSign, relEnd.length());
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
            public void updateParameters(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, List<DynamicParameter> params) {
                ParticleInstance inst = NAMED.get(space).get(emitterName);
                if (inst != null && inst.definition().id().equals(effek)) {
                    inst.applyParameters(params);
                }
            }

            @Override
            public void sendTriggers(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, int[] triggers) {
                ParticleInstance inst = NAMED.get(space).get(emitterName);
                if (inst != null && inst.definition().id().equals(effek)) {
                    for (int t : triggers) {
                        inst.onTrigger(t);
                    }
                }
            }
        });
    }

    private WorldEffects() {}

    private static double fractionalNow(Minecraft mc, ClientLevel level) {
        return level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private static void syncWorld(@Nullable ClientLevel level) {
        if (activeLevel != level) {
            for (EmitterSpace s : EmitterSpace.values()) {
                ONESHOTS.get(s).clear();
                NAMED.get(s).clear();
            }
            activeLevel = level;
        }
    }

    public static void spawnLocalPredicted(ClientLevel level, ParticleEmitterInfo info, @Nullable Vec3 cameraRelMuzzle) {
        syncWorld(level);
        EffectDefinition def = EffectRegistry.get(info.effek());
        if (def == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        double now = fractionalNow(mc, level);
        ArrayDeque<ParticleInstance> deque = ONESHOTS.get(EmitterSpace.WORLD);
        while (deque.size() >= MAX_WORLD_ONESHOTS) {
            deque.removeFirst();
        }
        deque.addLast(new ParticleInstance(def, info, level, now, cameraRelMuzzle));
    }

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
        if (cue.kind() == VoxelCue.Kind.TRACE
                && FirstPersonMuzzleTracker.shouldSuppressServerEchoForLocalPlayer()
                && mc.player != null
                && mc.player.getEyePosition().distanceToSqr(cue.start()) < 1.85 * 1.85) {
            return;
        }
        double now = fractionalNow(mc, level);
        ResourceLocation effekId = switch (cue.kind()) {
            case TRACE -> GunFxArchetype.LIGHT_RAPID.effekId();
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
                .seed(cue.seed());
        spawnResolved(level, info, now);
    }

    public static void receiveEmitter(ResourceLocation dimension, ParticleEmitterInfo info) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        syncWorld(level);
        if (level == null || !level.dimension().location().equals(dimension)) {
            return;
        }
        GunFxArchetype arch = GunFxArchetype.byEffekId(info.effek());
        if (arch != null && !arch.isAbilityArchetype() && !arch.isPointOrAreaEffect()) {
            if (!arch.isContinuousStream()
                    && FirstPersonMuzzleTracker.shouldSuppressServerEchoForLocalPlayer()
                    && mc.player != null
                    && ((info.hasBoundEntity() && info.boundEntityId() == mc.player.getId())
                        || (!info.hasBoundEntity() && mc.player.getEyePosition().distanceToSqr(info.position()) < 1.85 * 1.85))) {
                return;
            }
        }
        double now = fractionalNow(mc, level);
        if (arch != null && arch.isContinuousStream() && info.hasBoundEntity()) {
            if (mc.player != null
                    && info.boundEntityId() == mc.player.getId()
                    && LocalStreamClientController.isLocalContinuousStreamActive()) {
                return;
            }
            if (!info.hasEmitter()) {
                ResourceLocation streamKey = ResourceLocation.fromNamespaceAndPath(
                        "destiny2mc", "stream_ent_" + info.boundEntityId() + "_" + arch.key());
                ParticleEmitterInfo named = ParticleEmitterInfo.create(info.effek(), streamKey)
                        .profile(info.profile())
                        .position(info.position())
                        .endpoint(info.endpoint())
                        .seed(info.seed());
                Entity bound = level.getEntity(info.boundEntityId());
                if (bound != null) {
                    named.bindOnEntity(bound);
                }
                spawnResolved(level, named, now);
                return;
            }
        }
        spawnResolved(level, info, now);
    }

    private static void spawnResolved(ClientLevel level, ParticleEmitterInfo info, double now) {
        if (AaaModCompat.tryDelegateIfAssetPresent(level, info)) {
            return;
        }
        EffectDefinition def = EffectRegistry.get(info.effek());
        if (def == null) {
            return;
        }
        EmitterSpace space = info.space();
        if (info.hasEmitter() && info.emitter() != null) {
            Map<ResourceLocation, ParticleInstance> map = NAMED.get(space);
            ParticleInstance existing = map.get(info.emitter());
            if (existing != null && existing.definition() == def && !existing.isExpired(level.getGameTime())) {
                existing.refreshFrom(info, now);
                return;
            }
            map.put(info.emitter(), new ParticleInstance(def, info, level, now));
            return;
        }
        ArrayDeque<ParticleInstance> deque = ONESHOTS.get(space);
        int cap = space == EmitterSpace.WORLD ? MAX_WORLD_ONESHOTS : MAX_FPV_ONESHOTS;
        while (deque.size() >= cap) {
            deque.removeFirst();
        }
        deque.addLast(new ParticleInstance(def, info, level, now));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        syncWorld(level);
        if (level == null) {
            return;
        }
        long gameTime = level.getGameTime();
        for (EmitterSpace space : EmitterSpace.values()) {
            ONESHOTS.get(space).removeIf(inst -> inst.isExpired(gameTime));
            NAMED.get(space).values().removeIf(inst -> inst.isExpired(gameTime));
        }
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        ArrayDeque<ParticleInstance> oneShots = ONESHOTS.get(EmitterSpace.WORLD);
        Map<ResourceLocation, ParticleInstance> named = NAMED.get(EmitterSpace.WORLD);
        if (oneShots.isEmpty() && named.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != activeLevel) {
            return;
        }
        Matrix4fStack mvStack = RenderSystem.getModelViewStack();
        mvStack.pushMatrix();
        mvStack.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            Vec3 eye = event.getCamera().getPosition();
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            double now = mc.level.getGameTime() + partial;
            var buffers = mc.renderBuffers().bufferSource();
            FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(
                    buffers, event.getPoseStack().last().pose(), event.getCamera(), MAX_WORLD_QUADS);
            boolean firstPerson = mc.options.getCameraType().isFirstPerson() && mc.player != null;
            int mainSign = firstPerson && mc.player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;

            for (ParticleInstance inst : named.values()) {
                if (batcher.full()) break;
                Vec3 muzzle = computeCameraMuzzleIfFirstPerson(mc, inst, eye, firstPerson, partial, mainSign);
                inst.render(batcher, eye, now, partial, muzzle);
            }
            var it = oneShots.descendingIterator();
            while (it.hasNext() && !batcher.full()) {
                ParticleInstance inst = it.next();
                Vec3 muzzle = computeCameraMuzzleIfFirstPerson(mc, inst, eye, firstPerson, partial, mainSign);
                inst.render(batcher, eye, now, partial, muzzle);
            }
            FxRenderTypes.flushAll(buffers);
        } finally {
            mvStack.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    @SubscribeEvent
    public static void renderFirstPersonHand(RenderHandEvent event) {
        EmitterSpace space = event.getHand() == InteractionHand.MAIN_HAND
                ? EmitterSpace.FIRST_PERSON_MAINHAND
                : EmitterSpace.FIRST_PERSON_OFFHAND;
        ArrayDeque<ParticleInstance> oneShots = ONESHOTS.get(space);
        Map<ResourceLocation, ParticleInstance> named = NAMED.get(space);
        if (oneShots.isEmpty() && named.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != activeLevel) {
            return;
        }
        float partial = event.getPartialTick();
        double now = mc.level.getGameTime() + partial;
        PoseStack poseStack = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(
                buffers, poseStack.last().pose(),
                new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, -1), MAX_FPV_QUADS);
        for (ParticleInstance inst : named.values()) {
            if (!batcher.full()) {
                inst.render(batcher, Vec3.ZERO, now, partial, null);
            }
        }
        var it = oneShots.descendingIterator();
        while (it.hasNext() && !batcher.full()) {
            it.next().render(batcher, Vec3.ZERO, now, partial, null);
        }
        FxRenderTypes.flushAll(buffers);
    }

    private static @Nullable Vec3 computeCameraMuzzleIfFirstPerson(
            Minecraft mc,
            ParticleInstance inst,
            Vec3 cameraEye,
            boolean firstPerson,
            float partial,
            int handSign
    ) {
        if (!firstPerson || mc.player == null) {
            return null;
        }
        if (inst.definition().id().equals(VoxelEffects.EFFEK_FPV_MUZZLE_FLASH)) {
            Entity bound = inst.boundEntity();
            if (bound == null || bound == mc.player) {
                return FirstPersonMuzzleTracker.resolveCameraRelativeMuzzle(
                        mc, mc.player, mc.player.getMainHandItem(), partial, FirstPersonMuzzleTracker.lastActiveDualSign(), 8.0);
            }
            return null;
        }
        GunFxArchetype arch = inst.presetArchetype();
        if (arch == null || arch.isPointOrAreaEffect() || arch.isAbilityArchetype()) {
            return null;
        }
        Entity bound = inst.boundEntity();
        if (bound != null && bound != mc.player) {
            return null;
        }
        Vec3 relStart = inst.peekTargetStart().subtract(cameraEye);
        Vec3 relEnd = inst.peekTargetEnd().subtract(cameraEye);
        if (bound == mc.player) {
            return FirstPersonMuzzleTracker.resolveCameraRelativeMuzzle(
                    mc, mc.player, mc.player.getMainHandItem(), partial, handSign, relEnd.length());
        }
        return MuzzleAnchorHook.Registry.active().resolveFirstPersonMuzzle(relStart, relEnd, partial, handSign);
    }
}
