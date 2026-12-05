package com.jax.destiny2mc.tenno.client;

import com.jax.destiny2mc.cleanroom.client.CleanroomClientController;
import com.jax.destiny2mc.client.ClientWeaponState;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class TennoGunClient {
    static KeyMapping alternate;
    static float aim, previousAim, kick, previousKick;
    static int muzzleSide = 1;
    private static boolean prevRecoilHigh = false;

    @EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            alternate = new KeyMapping("key.destiny2mc.tenno_alt", GLFW.GLFW_KEY_G, "key.categories.destiny2mc");
            event.register(alternate);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || !(p.getMainHandItem().getItem() instanceof TennoGunItem)) {
            aim = previousAim = kick = previousKick = 0.0f;
            prevRecoilHigh = false;
            return;
        }
        previousAim = aim;
        aim = CleanroomClientController.smoothedAim();
        previousKick = kick;
        kick = ClientWeaponState.recoil;
        boolean high = kick > 0.85f;
        if (high && !prevRecoilHigh) {
            muzzleSide = -muzzleSide;
        }
        prevRecoilHigh = high;
    }

    static float aim(float partial) {
        return CleanroomClientController.smoothedAim();
    }

    public static float getAimProgress() {
        return CleanroomClientController.smoothedAim();
    }

    @SubscribeEvent
    public static void reticle(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR)
                || CleanroomClientController.smoothedAim() < 0.8f
                || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            return;
        }
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.screen != null || mc.options.hideGui
                || !(p.getMainHandItem().getItem() instanceof TennoGunItem gun)
                || gun.profile() != TennoGunSpec.VESPER_77) {
            return;
        }
        var g = event.getGuiGraphics();
        Vec3 start = p.getEyePosition(), forward = p.getLookAngle();
        double yaw = Math.toRadians(p.getYRot());
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double focus = 0.5 * g.guiHeight() / Math.tan(Math.toRadians(mc.options.fov().get() * 0.76 * 0.5));
        int drawn = 0;
        for (var target : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40),
                v -> v != p && v.isAlive() && !v.isSpectator())) {
            Vec3 delta = target.getEyePosition().subtract(start);
            double depth = delta.dot(forward);
            if (depth < 1 || delta.dot(forward) / delta.length() < 0.94 || !p.hasLineOfSight(target)) continue;
            int x = g.guiWidth() / 2 + (int) (focus * delta.dot(right) / depth);
            int y = g.guiHeight() / 2 - (int) (focus * delta.dot(up) / depth);
            int c = 0xfffca256;
            g.fill(x - 3, y, x - 1, y + 1, c);
            g.fill(x + 2, y, x + 4, y + 1, c);
            g.fill(x, y - 3, x + 1, y - 1, c);
            g.fill(x, y + 2, x + 1, y + 4, c);
            if (++drawn >= 16) break;
        }
    }
}
