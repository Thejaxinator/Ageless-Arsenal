package com.jax.destiny2mc.ageless.fx.mixin;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import static com.jax.destiny2mc.ageless.fx.EffectProfile.*;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import static net.minecraft.core.particles.ParticleTypes.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ServerLevel.class, remap = false)
abstract class ServerParticlesRedirectMixin {
    @Unique
    private static final StackWalker AGELESS_WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    @Unique
    private long ageless$lastCellClearTick = -1L;
    @Unique
    private final Map<Long, Integer> ageless$cellCountsThisTick = new HashMap<>();

    @Inject(
            method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private <T extends ParticleOptions> void ageless$redirectModParticles(
            T particle,
            double x,
            double y,
            double z,
            int count,
            double dx,
            double dy,
            double dz,
            double speed,
            CallbackInfoReturnable<Integer> cir
    ) {
        Class<?> caller = AGELESS_WALKER.walk(stream -> stream
                .map(StackWalker.StackFrame::getDeclaringClass)
                .filter(cls -> cls != ServerLevel.class)
                .findFirst()
                .orElse(null));
        if (caller == null || !caller.getName().startsWith("com.jax.destiny2mc.")) {
            return;
        }
        String cname = caller.getName();
        // Allow WarframeParticleFx to emit genuine parameterized ParticleOptions packets directly to clients
        if (cname.endsWith("WarframeParticleFx")) {
            return;
        }
        ServerLevel self = (ServerLevel) (Object) this;
        if (cname.endsWith("WarframeActiveAbilities") || cname.endsWith("CleanroomBulletEntity")) {
            cir.setReturnValue(count);
            return;
        }
        long now = self.getGameTime();
        if (now != ageless$lastCellClearTick) {
            ageless$lastCellClearTick = now;
            ageless$cellCountsThisTick.clear();
        }
        long cellKey = (((long) Math.floor(x * 0.75)) * 73856093L)
                ^ (((long) Math.floor(y * 0.75)) * 19349663L)
                ^ (((long) Math.floor(z * 0.75)) * 83492791L);
        int cellHits = ageless$cellCountsThisTick.getOrDefault(cellKey, 0);
        if (cellHits >= 2) {
            cir.setReturnValue(count);
            return;
        }
        ageless$cellCountsThisTick.put(cellKey, cellHits + 1);

        Vec3 pos = new Vec3(x, y, z);
        float spread = (float) Math.clamp(Math.max(0.35, Math.max(dx, Math.max(dy, dz)) * 1.15), 0.35, 3.2);
        if (particle == EXPLOSION || particle == EXPLOSION_EMITTER) {
            if (!cname.endsWith("ServerBallisticsEngine") && !cname.endsWith("ScorchRocketEntity")) {
                VoxelEffects.explosion(self, BLAST, pos, Math.min(2.8f, Math.max(1.4f, spread * 1.3f)));
            }
            cir.setReturnValue(count);
            return;
        }
        if (particle == SWEEP_ATTACK || particle == CRIT) {
            VoxelEffects.meleeSlash(self, KINETIC, pos, Math.clamp(spread, 0.55f, 1.35f));
            cir.setReturnValue(count);
            return;
        }
        if (particle == FLASH) {
            VoxelEffects.emit(self, VoxelCue.Kind.RING, ARC, pos, pos, 1.5f);
            cir.setReturnValue(count);
            return;
        }
        if (count <= 2 && (now & 1L) != 0L) {
            cir.setReturnValue(count);
            return;
        }

        EffectProfile profile;
        if (particle == FLAME || particle == LAVA || particle == SMALL_FLAME || particle == ANGRY_VILLAGER) {
            profile = SOLAR;
        } else if (particle == ELECTRIC_SPARK || particle == BUBBLE_POP || particle == SPLASH) {
            profile = ARC;
        } else if (particle == PORTAL || particle == REVERSE_PORTAL || particle == WITCH || particle == DRAGON_BREATH) {
            profile = VOID;
        } else if (particle == SQUID_INK) {
            profile = DARK_ETHER;
        } else if (particle == SCULK_SOUL || particle == SOUL_FIRE_FLAME || particle == SOUL) {
            profile = SOULFIRE;
        } else if (particle == SNOWFLAKE) {
            profile = STASIS;
        } else if (particle == HAPPY_VILLAGER) {
            profile = STRAND;
        } else if (particle == TOTEM_OF_UNDYING || particle == END_ROD || particle == ENCHANTED_HIT) {
            profile = RESONANCE;
        } else if (particle == CLOUD || particle == POOF || particle == SMOKE || particle == LARGE_SMOKE) {
            profile = KINETIC;
        } else {
            profile = ETHER;
        }

        float intensity = count >= 20 ? 0.85f : (count <= 3 ? 0.55f : 0.72f);
        if (count >= 24 && (particle == PORTAL || particle == REVERSE_PORTAL)) {
            VoxelEffects.emit(
                    self,
                    particle == REVERSE_PORTAL ? VoxelCue.Kind.BLINK_IN : VoxelCue.Kind.BLINK_OUT,
                    profile, pos, pos, Math.min(1.6f, Math.max(0.8f, spread)));
        } else {
            VoxelEffects.ambientBurst(self, profile, pos, count <= 3 ? 0.30f : Math.min(1.6f, spread), intensity);
        }
        cir.setReturnValue(count);
    }
}
