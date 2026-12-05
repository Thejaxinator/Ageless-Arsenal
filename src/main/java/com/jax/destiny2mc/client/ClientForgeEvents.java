package com.jax.destiny2mc.client;

import com.jax.destiny2mc.cleanroom.client.CleanroomClientController;
import com.jax.destiny2mc.client.gunfeel.SniperScopeOverlay;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public class ClientForgeEvents {
    @SubscribeEvent
    public static void onInteractionKey(InteractionKeyMappingTriggered event) {
        // Handled cleanly by CleanroomClientController#onInteractionTriggered for both Destiny & Tenno weapons.
    }

    @SubscribeEvent
    public static void onClientTick(Post event) {
        // Handled cleanly by CleanroomClientController#onClientTickPost.
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        // World & Hand FOV are decoupled in onViewportFov via Dual-Pass tangent magnification.
    }

    @SubscribeEvent
    public static void onViewportFov(ViewportEvent.ComputeFov event) {
        CleanroomClientController.applyCleanroomViewportFov(event);
    }

    @SubscribeEvent
    public static void onCameraAngles(ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float roll = ClientWeaponState.prevRecoilRoll + (ClientWeaponState.recoilRoll - ClientWeaponState.prevRecoilRoll) * partial;
        if (roll > 0.005F || roll < -0.005F) {
            event.setRoll(event.getRoll() + roll);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        FirstPersonGunRenderer.onRenderHand(event);
    }

    @SubscribeEvent
    public static void onRenderGuiPre(Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float aim = CleanroomClientController.smoothedAim();
        if (stack.getItem() instanceof DestinyGunItem) {
            if (!HudConfig.customCrosshair) {
                GuiGraphics gui = event.getGuiGraphics();
                int cx = gui.guiWidth() / 2;
                int cy = gui.guiHeight() / 2;
                if (SniperScopeOverlay.renderIfScoped(gui, stack, aim)) {
                    event.setCanceled(true);
                }
                DestinyHudRenderer.renderFloatingNumbers(gui, mc, cx, cy);
                return;
            }
            event.setCanceled(true);
            DestinyHudRenderer.renderCenterReticleAndScope(event.getGuiGraphics(), partial);
        } else if (stack.getItem() instanceof TennoGunItem) {
            if (SniperScopeOverlay.renderIfScoped(event.getGuiGraphics(), stack, aim)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPost(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post event) {
        if (event.getName().equals(VanillaGuiLayers.HOTBAR) && !Minecraft.getInstance().options.hideGui) {
            DestinyHudRenderer.renderWeaponTelemetryHud(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }
}
