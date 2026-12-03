package com.jax.destiny2mc.ageless.fx.mixin;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerBallisticsEngine.class, remap = false)
abstract class TracerMixin {
    /** Intercepts legacy hitscan and elemental trace beams into the hybrid sprite + ribbon emitter. */
    @Inject(method = "spawnTracerBeam", at = @At("HEAD"), cancellable = true)
    private static void ageless$trace(ServerLevel level, Vec3 from, Vec3 to, int element, CallbackInfo ci) {
        VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.fromElement(element), from, to, 1.0f);
        ci.cancel();
    }

    /** Upgrades Exotic & perk AoE detonations (Sunshot, Firefly, Dragonfly, Gjallarhorn, Explosive Payload). */
    @Inject(method = "triggerAoE", at = @At("HEAD"))
    private static void ageless$aoeExplosion(
            ServerLevel level,
            ServerPlayer player,
            double x,
            double y,
            double z,
            double radius,
            float damage,
            int element,
            CallbackInfo ci
    ) {
        EffectProfile profile = element == 0 ? EffectProfile.BLAST : EffectProfile.fromElement(element);
        VoxelEffects.explosion(level, profile, new Vec3(x, y + 0.35, z), (float) radius);
    }
}
