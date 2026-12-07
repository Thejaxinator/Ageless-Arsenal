package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.binder.client.EnergyBinderScreen;
import net.minecraft.client.Minecraft;

/**
 * Opens the Classic Energy Binder screen (4 generic active slots + Element/Section tabs, zero Super Energy meter).
 * Connects directly to WarframeBinderScreen via the Void-Bound Tenno Arsenal tab.
 */
public final class BinderClient {
    private BinderClient() {}

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            mc.setScreen(new EnergyBinderScreen());
        }
    }
}
