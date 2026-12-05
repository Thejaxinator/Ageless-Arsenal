package com.jax.destiny2mc.tenno.parkour.mixin;

import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, remap = false)
abstract class PlayerSlideMixin {
    @Inject(method = "isStayingOnGroundSurface()Z", at = @At("HEAD"), cancellable = true)
    private void ageless$slideOffLedges(CallbackInfoReturnable<Boolean> cir) {
        if (ParkourData.stateOf((Player) (Object) this) == ParkourState.SLIDE) {
            cir.setReturnValue(false);
        }
    }
}
