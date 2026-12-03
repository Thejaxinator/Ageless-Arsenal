package com.jax.destiny2mc.cleanroom.client;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.client.VoxelMesh;
import com.jax.destiny2mc.cleanroom.client.gunfeel.AdsChannelCurve;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.cleanroom.spec.FireMechanism;
import com.jax.destiny2mc.frontier.CombatRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.entity.PartEntity;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Renders a locked, 60-240 FPS continuous volumetric energy beam from the player's weapon barrel
 * straight to the live target/surface while firing BEAM_CONTINUOUS weapons (Nukor, Kuva Nukor,
 * Coldheart, Prometheus Lens, Ignis, Ignis Wraith).
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class CleanroomBeamRenderer {
    private CleanroomBeamRenderer() {}

    @SubscribeEvent
    public static void onRenderLevelAfterParticles(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (!CleanroomClientController.isContinuousBeamActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        CleanroomGunProfile profile = CleanroomProfileResolver.resolve(held, player);
        if (profile == null || profile.fireMechanism() != FireMechanism.BEAM_CONTINUOUS) {
            return;
        }

        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camPos = event.getCamera().getPosition();
        Vec3 eye = player.getEyePosition(partial);
        Vec3 forward = player.getViewVector(partial).normalize();
        Vec3 left = VoxelMesh.side(forward);
        Vec3 up = forward.cross(left).normalize();

        float aim = CleanroomClientController.smoothedAim();
        int handSign = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;

        Vec3 muzzleWorld;
        if (mc.options.getCameraType().isFirstPerson()) {
            double fwdOff = Mth.lerp(aim, 0.58, 0.52);
            double rightOff = Mth.lerp(AdsChannelCurve.DEFAULT_X.evaluate(aim), 0.135, 0.0) * handSign;
            double upOff = Mth.lerp(AdsChannelCurve.DEFAULT_Y.evaluate(aim), -0.115, -0.042);
            muzzleWorld = camPos.add(forward.scale(fwdOff)).add(left.scale(-rightOff)).add(up.scale(upOff));
        } else {
            muzzleWorld = eye.add(left.scale(-0.18 * handSign)).add(up.scale(-0.14)).add(forward.scale(0.55));
        }

        double maxRange = profile.effectiveRangeBlocks();
        Vec3 rayMax = eye.add(forward.scale(maxRange));
        BlockHitResult blockHit = mc.level.clip(new ClipContext(
                eye, rayMax, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitWorld = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : rayMax;

        LivingEntity primaryVictim = null;
        double bestDistSqr = eye.distanceToSqr(hitWorld) + 1.0e-5;
        AABB search = new AABB(eye, hitWorld).inflate(0.75);
        for (Entity cand : mc.level.getEntities(player, search, e -> e != null && e.isPickable() && !e.isSpectator())) {
            Entity core = cand instanceof PartEntity<?> part ? part.getParent() : cand;
            if (!(core instanceof LivingEntity living) || !living.isAlive() || core == player) continue;
            AABB box = living.getBoundingBox().inflate(0.18);
            Optional<Vec3> clip = box.contains(eye) ? Optional.of(eye) : box.clip(eye, hitWorld);
            if (clip.isEmpty()) continue;
            double dSq = eye.distanceToSqr(clip.get());
            if (dSq < bestDistSqr) {
                bestDistSqr = dSq;
                hitWorld = clip.get();
                primaryVictim = living;
            }
        }

        String path = profile.weaponId().getPath();
        EffectProfile fx = resolveClientBeamProfile(path, profile.visualElement());
        boolean microwave = path.contains("nukor");
        boolean flameStream = path.startsWith("ignis");

        var buffers = mc.renderBuffers().bufferSource();
        VoxelMesh mesh = new VoxelMesh(buffers.getBuffer(VoxelMesh.TYPE), event.getPoseStack().last().pose(), 240);

        Vec3 a = muzzleWorld.subtract(camPos);
        Vec3 b = hitWorld.subtract(camPos);
        double timeSec = (System.nanoTime() * 1.0e-9);

        if (flameStream) {
            drawFlameStream(mesh, a, b, fx, timeSec);
        } else {
            drawCoherentEnergyBeam(mesh, a, b, fx, microwave, timeSec);
            if ("kuva_nukor".equals(path) && primaryVictim != null) {
                drawKuvaChainBeams(mc, player, mesh, camPos, primaryVictim, fx, timeSec);
            }
        }

        buffers.endBatch(VoxelMesh.TYPE);
    }

    private static void drawCoherentEnergyBeam(VoxelMesh mesh, Vec3 a, Vec3 b, EffectProfile fx, boolean microwave, double timeSec) {
        double length = b.distanceTo(a);
        if (length < 0.05) {
            return;
        }
        double pulse = 0.90 + 0.10 * Math.sin(timeSec * 34.0);
        // 1. Continuous outer volumetric glow sheath
        mesh.bar(a, b, 0.048 * pulse, fx.color, 54);
        // 2. Continuous saturated middle plasma beam
        mesh.bar(a, b, 0.024 * pulse, fx.color, 178);
        // 3. Continuous white-hot inner laser core (zero gaps!)
        mesh.bar(a, b, 0.010, fx.core, 248);

        // 4. Microwave / Plasma harmonic wave helix wrapped smoothly around the solid core
        Vec3 dir = b.subtract(a).scale(1.0 / length);
        Vec3 side = VoxelMesh.side(dir);
        Vec3 up = dir.cross(side).normalize();
        int segments = Math.clamp((int) Math.ceil(length * 2.4), 4, 48);
        double amp = microwave ? 0.036 : 0.018;
        Vec3 prev = a;
        for (int i = 1; i <= segments; i++) {
            double frac = (double) i / segments;
            double env = Math.sin(frac * Math.PI); // pin cleanly to 0 at muzzle and impact point
            double phase = frac * length * (microwave ? 4.2 : 2.6) - timeSec * 26.0;
            Vec3 base = a.lerp(b, frac);
            Vec3 wave = base
                    .add(side.scale(Math.cos(phase) * amp * env))
                    .add(up.scale(Math.sin(phase) * amp * env));
            mesh.bar(prev, wave, 0.013, microwave ? fx.core : fx.color, 195);
            prev = wave;
        }

        // 5. Glowing contact hotspot at beam termination
        mesh.cube(b, 0.075 * pulse, fx.color, 130);
        mesh.cube(b, 0.042, fx.core, 245);
    }

    private static void drawFlameStream(VoxelMesh mesh, Vec3 a, Vec3 b, EffectProfile fx, double timeSec) {
        double length = b.distanceTo(a);
        if (length < 0.05) return;
        Vec3 dir = b.subtract(a).scale(1.0 / length);
        Vec3 side = VoxelMesh.side(dir);
        Vec3 up = dir.cross(side).normalize();
        int steps = Math.clamp((int) Math.ceil(length * 2.2), 4, 32);
        Vec3 prev = a;
        for (int i = 1; i <= steps; i++) {
            double f = (double) i / steps;
            double coneR = 0.03 + f * 0.24;
            double swirl = f * 7.0 - timeSec * 18.0;
            Vec3 cur = a.lerp(b, f)
                    .add(side.scale(Math.cos(swirl) * coneR * 0.35))
                    .add(up.scale(Math.sin(swirl) * coneR * 0.35));
            mesh.bar(prev, cur, coneR, fx.color, (int) (135 * (1.0 - f * 0.55)));
            mesh.bar(prev, cur, coneR * 0.42, fx.core, (int) (210 * (1.0 - f * 0.65)));
            prev = cur;
        }
    }

    private static void drawKuvaChainBeams(Minecraft mc, LocalPlayer player, VoxelMesh mesh, Vec3 camPos,
                                           LivingEntity firstTarget, EffectProfile fx, double timeSec) {
        Set<UUID> seen = new HashSet<>();
        seen.add(firstTarget.getUUID());
        LivingEntity prev = firstTarget;
        for (int hop = 1; hop <= 2; hop++) {
            Vec3 fromWorld = prev.getBoundingBox().getCenter();
            final LivingEntity srcEnt = prev;
            List<LivingEntity> list = mc.level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(fromWorld, fromWorld).inflate(5.5),
                    v -> v != player && v.isAlive() && !v.isSpectator()
                            && !seen.contains(v.getUUID())
                            && CombatRules.canDamage(player, v)
                            && srcEnt.hasLineOfSight(v));
            if (list.isEmpty()) break;
            list.sort(Comparator.comparingDouble(v -> v.distanceToSqr(fromWorld)));
            LivingEntity next = list.getFirst();
            seen.add(next.getUUID());
            Vec3 toWorld = next.getBoundingBox().getCenter();
            drawCoherentEnergyBeam(mesh, fromWorld.subtract(camPos), toWorld.subtract(camPos), fx, true, timeSec + hop * 0.7);
            prev = next;
        }
    }

    private static EffectProfile resolveClientBeamProfile(String path, int visualElem) {
        if (path.contains("nukor")) return EffectProfile.RESONANCE;
        return switch (visualElem) {
            case 1 -> EffectProfile.SOLAR;
            case 2 -> EffectProfile.ARC;
            case 3 -> EffectProfile.VOID;
            case 4 -> EffectProfile.STASIS;
            case 5 -> EffectProfile.STRAND;
            default -> EffectProfile.ARC;
        };
    }
}
