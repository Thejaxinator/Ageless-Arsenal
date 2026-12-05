package com.jax.destiny2mc.tenno.parkour.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class ParkourKeys {
    private static final String CATEGORY = "key.categories.destiny2mc";

    /**
     * Defaults to Unbound so it automatically shares the player's Sprint key (Hold = Sprint, Tap while moving = Roll)
     * with zero red keybind conflicts in Controls, while remaining independently rebindable to any key or mouse button.
     */
    public static final KeyMapping ROLL = new KeyMapping(
            "key.destiny2mc.parkour_roll",
            KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN,
            CATEGORY
    );

    /**
     * Defaults to Unbound so Aim Glide & Wall Latch naturally share Right-Click / ADS (options.keyUse),
     * while remaining independently rebindable in Controls without conflicting with Reload (R).
     */
    public static final KeyMapping AIM = new KeyMapping(
            "key.destiny2mc.parkour_aim",
            KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN,
            CATEGORY
    );

    private ParkourKeys() {
    }

    @SubscribeEvent
    public static void onConstructClient(FMLConstructModEvent event) {
        ParkourEffects.bindNetworkHandlers();
        ModContainer active = ModLoadingContext.get().getActiveContainer();
        if (active == null || !"destiny2mc".equals(active.getModId())) {
            active = ModList.get().getModContainerById("destiny2mc").orElse(null);
        }
        if (active != null) {
            active.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        }
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(ROLL);
        event.register(AIM);
    }

    public static boolean matchesRollKey(int keyCode, int scanCode) {
        if (!ROLL.isUnbound()) {
            return ROLL.matches(keyCode, scanCode);
        }
        return Minecraft.getInstance().options.keySprint.matches(keyCode, scanCode);
    }

    public static boolean matchesRollMouse(int button) {
        if (!ROLL.isUnbound()) {
            return ROLL.matchesMouse(button);
        }
        return Minecraft.getInstance().options.keySprint.matchesMouse(button);
    }

    public static boolean isAimDown() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            return false;
        }
        return !AIM.isUnbound() ? AIM.isDown() : mc.options.keyUse.isDown();
    }
}
