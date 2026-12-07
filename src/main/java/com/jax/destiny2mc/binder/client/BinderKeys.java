package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.network.SubclassActionPayload;
import com.jax.destiny2mc.subclass.SubclassClientState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Destiny Subclass 3.0 Combat Keybindings:
 * [Z] Super, [X] Grenade (Tap vs 9-tick / 0.45s Hold for Aspect charge),
 * [C] Powered Melee (Standing vs Sprint/Slide Aspect strike),
 * [V] Class Ability, [B] Prismatic Transcendence, [G] Cycle Preset [A..D].
 */
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BinderKeys {
    public static final int GRENADE_HOLD_TICKS = 9; // 0.45s

    private static KeyMapping SUPER_KEY;
    private static KeyMapping GRENADE_KEY;
    private static KeyMapping MELEE_KEY;
    private static KeyMapping CLASS_KEY;
    private static KeyMapping TRANSCEND_KEY;
    private static KeyMapping CYCLE_PRESET_KEY;

    private BinderKeys() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        SUPER_KEY = new KeyMapping("key.destiny2mc.subclass.super", GLFW.GLFW_KEY_Z, "key.categories.destiny2mc");
        GRENADE_KEY = new KeyMapping("key.destiny2mc.subclass.grenade", GLFW.GLFW_KEY_X, "key.categories.destiny2mc");
        MELEE_KEY = new KeyMapping("key.destiny2mc.subclass.melee", GLFW.GLFW_KEY_C, "key.categories.destiny2mc");
        CLASS_KEY = new KeyMapping("key.destiny2mc.subclass.class_ability", GLFW.GLFW_KEY_V, "key.categories.destiny2mc");
        TRANSCEND_KEY = new KeyMapping("key.destiny2mc.subclass.transcend", GLFW.GLFW_KEY_B, "key.categories.destiny2mc");
        CYCLE_PRESET_KEY = new KeyMapping("key.destiny2mc.binder.cycle_preset", GLFW.GLFW_KEY_G, "key.categories.destiny2mc");

        event.register(SUPER_KEY);
        event.register(GRENADE_KEY);
        event.register(MELEE_KEY);
        event.register(CLASS_KEY);
        event.register(TRANSCEND_KEY);
        event.register(CYCLE_PRESET_KEY);
    }

    public static String superKeyName() {
        return SUPER_KEY == null ? "Z" : SUPER_KEY.getTranslatedKeyMessage().getString();
    }

    public static String grenadeKeyName() {
        return GRENADE_KEY == null ? "X" : GRENADE_KEY.getTranslatedKeyMessage().getString();
    }

    public static String meleeKeyName() {
        return MELEE_KEY == null ? "C" : MELEE_KEY.getTranslatedKeyMessage().getString();
    }

    public static String classKeyName() {
        return CLASS_KEY == null ? "V" : CLASS_KEY.getTranslatedKeyMessage().getString();
    }

    public static String transcendKeyName() {
        return TRANSCEND_KEY == null ? "B" : TRANSCEND_KEY.getTranslatedKeyMessage().getString();
    }

    /** Slot index compatibility: 0=Grenade, 1=Melee, 2=Class, 3=Super. */
    public static String keyName(int slot) {
        return switch (slot) {
            case 0 -> grenadeKeyName();
            case 1 -> meleeKeyName();
            case 2 -> classKeyName();
            default -> superKeyName();
        };
    }

    public static float grenadeHoldProgress() {
        return Input.grenadeHeldTicks <= 0 ? 0.0f
                : Math.clamp(Input.grenadeHeldTicks / (float) GRENADE_HOLD_TICKS, 0.0f, 1.0f);
    }

    @EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
    public static final class Input {
        private static int grenadeHeldTicks = 0;
        private static boolean grenadeHoldFired = false;

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null || mc.player == null || mc.level == null || mc.isPaused()) {
                grenadeHeldTicks = 0;
                grenadeHoldFired = false;
                return;
            }

            SubclassClientState.tickClientPrediction();

            while (SUPER_KEY != null && SUPER_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_SUPER));
            }

            // [X] Tap (< 9 ticks) vs Hold (>= 9 ticks / 0.45s) for Bleak Watcher / Overcharge Aspects
            if (GRENADE_KEY != null) {
                while (GRENADE_KEY.consumeClick()) {
                    // Drain click counter; edge/hold timing is tracked via isDown()
                }
                if (GRENADE_KEY.isDown()) {
                    grenadeHeldTicks++;
                    if (grenadeHeldTicks >= GRENADE_HOLD_TICKS && !grenadeHoldFired) {
                        grenadeHoldFired = true;
                        PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_GRENADE_HOLD));
                    }
                } else {
                    if (grenadeHeldTicks > 0 && !grenadeHoldFired) {
                        PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_GRENADE_TAP));
                    }
                    grenadeHeldTicks = 0;
                    grenadeHoldFired = false;
                }
            }

            while (MELEE_KEY != null && MELEE_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_MELEE));
            }

            while (CLASS_KEY != null && CLASS_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_CLASS));
            }

            while (TRANSCEND_KEY != null && TRANSCEND_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_TRANSCEND));
            }

            while (CYCLE_PRESET_KEY != null && CYCLE_PRESET_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new SubclassActionPayload(SubclassActionPayload.ACTION_CYCLE_PRESET));
            }
        }
    }
}
