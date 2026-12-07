package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.binder.JumpIntent;
import com.jax.destiny2mc.binder.PassiveAbilities;
import com.jax.destiny2mc.subclass.SubclassClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Passive midair spacebar jump edge detector for Burst Glide, Strafe Lift, Triple Jump, and Blink.
 */
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class GuardianJumpInput {
    private static LocalPlayer previous;
    private static boolean held, sent;

    private GuardianJumpInput() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        boolean down = p != null && mc.screen == null && mc.options.keyJump.isDown();
        if (previous != p) {
            previous = p;
            held = down;
            sent = false;
            return;
        }
        if (p != null && down != held) {
            if (!down && sent) {
                PacketDistributor.sendToServer(new JumpIntent(false, (byte) 0, (byte) 0));
                sent = false;
            } else if (down && !p.onGround() && !p.getAbilities().flying && !p.isPassenger() && !p.isInWaterOrBubble()) {
                String jumpPath = SubclassClientState.get().activeLoadout().jumpId().getPath();
                if (PassiveAbilities.movement(jumpPath)) {
                    byte f = (byte) ((mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0));
                    byte l = (byte) ((mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0));
                    PacketDistributor.sendToServer(new JumpIntent(true, f, l));
                    sent = true;
                }
            }
        }
        held = down;
    }
}
