package com.jax.destiny2mc.client;

import com.jax.destiny2mc.client.frontier.FieldGuideScreen;
import com.jax.destiny2mc.client.ui.ArsenalWalkthroughScreen;
import com.jax.destiny2mc.client.ui.CreativePerkForgeScreen;
import com.jax.destiny2mc.client.ui.GunsmithNavigation;
import com.jax.destiny2mc.client.ui.GunsmithScreen;
import com.jax.destiny2mc.client.ui.WeaponExamineScreen;
import com.jax.destiny2mc.network.GunsmithCraftPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

public class ClientScreenHelper {
    public static void openGunsmith(boolean fui) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(fui ? new GunsmithFuiScreen() : new GunsmithMcScreen());
        }
    }

    public static void openVendorTerminal() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(new GunsmithScreen(GunsmithNavigation.VENDOR));
        }
    }

    public static void openWeaponExamine(int preferredSlot) {
        WeaponExamineScreen.openForPlayer(Minecraft.getInstance().screen, preferredSlot);
    }

    public static void openWalkthroughCodex() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(new ArsenalWalkthroughScreen(minecraft.screen));
        }
    }

    public static void openCreativePerkForge() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.player.isCreative()) {
            minecraft.setScreen(new CreativePerkForgeScreen(minecraft.screen));
        }
    }

    public static void sendCraftPacket(int recipe) {
        PacketDistributor.sendToServer(new GunsmithCraftPayload(recipe), new CustomPacketPayload[0]);
    }

    public static void openStrikeDirector() {
        Minecraft.getInstance().setScreen(new FieldGuideScreen());
    }
}
