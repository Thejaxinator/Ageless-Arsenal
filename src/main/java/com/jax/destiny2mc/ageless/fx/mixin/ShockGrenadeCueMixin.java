package com.jax.destiny2mc.ageless.fx.mixin;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.entity.ShockGrenadeEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ShockGrenadeEntity.class, remap = false)
abstract class ShockGrenadeCueMixin {
    @Inject(method = "detonateArcBurst", at = @At("HEAD"))
    private void ageless$arcGrenadeExplosion(CallbackInfo ci) {
        ShockGrenadeEntity self = (ShockGrenadeEntity) (Object) this;
        if (self.level() instanceof ServerLevel sl) {
            VoxelEffects.explosion(sl, EffectProfile.ARC, self.position().add(0.0, 0.30, 0.0), 3.8f);
        }
    }
}
