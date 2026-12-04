package com.jax.destiny2mc.ageless.fx.mixin;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.entity.ScorchRocketEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScorchRocketEntity.class, remap = false)
abstract class ScorchRocketCueMixin {
    @Inject(method = "explodeScorch", at = @At("HEAD"))
    private void ageless$scorchExplosion(CallbackInfo ci) {
        ScorchRocketEntity self = (ScorchRocketEntity) (Object) this;
        if (self.level() instanceof ServerLevel sl) {
            VoxelEffects.explosion(sl, EffectProfile.SOLAR, self.position().add(0.0, 0.25, 0.0), 3.6f);
        }
    }
}
