package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.client.ui.WeaponExamineScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BinderKeys {
    private static final int[] DEFAULTS = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V};
    private static final KeyMapping[] KEYS = new KeyMapping[4];
    private static KeyMapping EXAMINE_KEY;
    private static KeyMapping CYCLE_PRESET_KEY;

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        for (int i = 0; i < KEYS.length; i++) {
            KEYS[i] = new KeyMapping("key.destiny2mc.binder.slot" + (i + 1), DEFAULTS[i], "key.categories.destiny2mc");
            event.register(KEYS[i]);
        }
        EXAMINE_KEY = new KeyMapping("key.destiny2mc.examine_weapon", GLFW.GLFW_KEY_I, "key.categories.destiny2mc");
        CYCLE_PRESET_KEY = new KeyMapping("key.destiny2mc.binder.cycle_preset", GLFW.GLFW_KEY_G, "key.categories.destiny2mc");
        event.register(EXAMINE_KEY);
        event.register(CYCLE_PRESET_KEY);
    }

    public static String keyName(int slot) {
        return KEYS[slot] == null ? Integer.toString(slot + 1) : KEYS[slot].getTranslatedKeyMessage().getString();
    }

    public static int examineKeyCode() {
        return EXAMINE_KEY == null ? GLFW.GLFW_KEY_I : EXAMINE_KEY.getKey().getValue();
    }

    @EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
    public static final class Input {
        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            for (int i = 0; i < KEYS.length; i++) {
                KeyMapping key = KEYS[i];
                while (key != null && key.consumeClick()) {
                    if (mc.screen == null && mc.player != null && mc.level != null && !mc.isPaused()) {
                        BinderClientState.cast(i);
                    }
                }
            }
            while (EXAMINE_KEY != null && EXAMINE_KEY.consumeClick()) {
                if (mc.screen == null && mc.player != null && mc.level != null && !mc.isPaused()) {
                    WeaponExamineScreen.openForPlayer(null, mc.player.getInventory().selected);
                }
            }
            while (CYCLE_PRESET_KEY != null && CYCLE_PRESET_KEY.consumeClick()) {
                if (mc.screen == null && mc.player != null && mc.level != null && !mc.isPaused()) {
                    BinderClientState.cyclePreset();
                }
            }
        }
    }
}
