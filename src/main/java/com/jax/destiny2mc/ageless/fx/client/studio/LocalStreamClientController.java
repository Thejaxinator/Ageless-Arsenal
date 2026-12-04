package com.jax.destiny2mc.ageless.fx.client.studio;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import com.jax.destiny2mc.ageless.fx.client.BeamSpineTracker;
import com.jax.destiny2mc.ageless.fx.client.FirstPersonMuzzleTracker;
import com.jax.destiny2mc.ageless.fx.client.FxRenderTypes;
import com.jax.destiny2mc.cleanroom.client.CleanroomClientController;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fStack;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class LocalStreamClientController {
    private static final BeamSpineTracker SPINE = new BeamSpineTracker();
    private static boolean active = false;

    private LocalStreamClientController() {}

    public static boolean isLocalContinuousStreamActive() {
        return active;
    }

    @SubscribeEvent
    public static void onRenderAfterParticles(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            active = false;
            return;
        }
        boolean firing = isStreamActive(mc, player);
        active = firing;
        if (!firing) {
            SPINE.reset();
            return;
        }

        double nowSec = System.nanoTime() * 1.0e-9;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camPos = event.getCamera().getPosition();
        Matrix4fStack mvStack = RenderSystem.getModelViewStack();
        mvStack.pushMatrix();
        mvStack.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            var buffers = mc.renderBuffers().bufferSource();
            FxRenderTypes.Batcher batcher = new FxRenderTypes.Batcher(
                    buffers, event.getPoseStack().last().pose(), event.getCamera(), 1024);
            ItemStack held = player.getMainHandItem();
            GunFxArchetype archetype = GunFxArchetype.fromHeldStack(held);
            ResourceLocation weaponId = GunFxArchetype.weaponIdFromStack(held);
            FxPresetSpec spec = FxPresetStore.resolve(weaponId, archetype);
            EffectProfile profile = GunFxArchetype.resolveWeaponProfile(held, EffectProfile.KINETIC);
            double range = resolveRange(held);
            RayHit hit = traceStream(mc, player, held, partial, camPos, range);
            boolean kuvaChain = weaponId != null && "kuva_nukor".equals(weaponId.getPath());
            SPINE.step("gun:" + (weaponId != null ? weaponId : archetype.key()), hit.muzzleWorld, hit.hitWorld, spec, nowSec);
            SPINE.drawCurvedStream(batcher, camPos, profile, spec, nowSec, kuvaChain, player, hit.victim);
            FxRenderTypes.flushAll(buffers);
        } finally {
            mvStack.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static boolean isStreamActive(Minecraft mc, LocalPlayer player) {
        if (mc.screen != null || player.isSpectator()) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        GunFxArchetype archetype = GunFxArchetype.fromHeldStack(held);
        if (!archetype.isContinuousStream()) {
            return false;
        }
        if (CleanroomProfileResolver.isCleanroomGun(held)) {
            return CleanroomClientController.isContinuousBeamActive();
        }
        if (!mc.options.keyAttack.isDown()) {
            return false;
        }
        long now = player.level().getGameTime();
        if (held.getItem() instanceof TennoGunItem) {
            return TennoGunItem.reloadUntil(held) <= now && TennoGunItem.magazine(player, held) > 0;
        }
        if (held.getItem() instanceof DestinyGunItem d2 && d2.spec != null) {
            return GunDataHelper.getLong(held, "d2_rel_end") <= now && GunDataHelper.getMag(held, d2.spec) > 0;
        }
        return false;
    }

    private static double resolveRange(ItemStack held) {
        if (held.getItem() instanceof TennoGunItem tenno && tenno.profile() != null) {
            return tenno.profile().range();
        }
        if (held.getItem() instanceof DestinyGunItem d2 && d2.spec != null) {
            return d2.spec.range;
        }
        return 26.0;
    }

    private record RayHit(Vec3 muzzleWorld, Vec3 hitWorld, @Nullable LivingEntity victim) {}

    private static RayHit traceStream(
            Minecraft mc,
            LocalPlayer player,
            ItemStack held,
            float partial,
            Vec3 camPos,
            double range
    ) {
        Vec3 eye = player.getEyePosition(partial);
        Vec3 fwd = player.getViewVector(partial).normalize();
        Vec3 maxEnd = eye.add(fwd.scale(range));
        BlockHitResult blockHit = mc.level.clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 hitWorld = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;
        LivingEntity victim = null;
        double bestDistSqr = eye.distanceToSqr(hitWorld) + 1.0e-5;
        AABB search = new AABB(eye, hitWorld).inflate(0.75);
        for (Entity cand : mc.level.getEntities(player, search, e -> e != null && e.isPickable() && !e.isSpectator())) {
            Entity core = cand instanceof PartEntity<?> part ? part.getParent() : cand;
            if (!(core instanceof LivingEntity living) || !living.isAlive() || core == player) {
                continue;
            }
            AABB box = living.getBoundingBox().inflate(0.18);
            Optional<Vec3> clip = box.contains(eye) ? Optional.of(eye) : box.clip(eye, hitWorld);
            if (clip.isEmpty()) {
                continue;
            }
            double dSq = eye.distanceToSqr(clip.get());
            if (dSq < bestDistSqr) {
                bestDistSqr = dSq;
                hitWorld = clip.get();
                victim = living;
            }
        }
        double hitDist = camPos.distanceTo(hitWorld);
        Vec3 muzzleWorld = FirstPersonMuzzleTracker.resolveLiveBeamMuzzleWorld(mc, player, held, partial, camPos, hitDist);
        return new RayHit(muzzleWorld, hitWorld, victim);
    }
}
