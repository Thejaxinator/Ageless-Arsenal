package com.jax.destiny2mc.tenno.parkour.mixin;

import com.jax.destiny2mc.tenno.parkour.ParkourData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
abstract class ServerFloatingGuardMixin {
    @Shadow
    public ServerPlayer player;

    @Shadow
    private int aboveGroundTickCount;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void ageless$allowParkourLatchAndGlide(CallbackInfo ci) {
        if (this.player != null && ParkourData.stateOf(this.player).airborne()) {
            this.aboveGroundTickCount = 0;
        }
    }
}
