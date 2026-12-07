package com.jax.destiny2mc.status;

import java.util.List;

/**
 * Side-safe client bridge so StatusNetwork never references net.minecraft.client classes on dedicated servers.
 */
public final class StatusClientBridge {
    public interface Handler {
        void onPlayerStatuses(List<StatusInstance.WireEntry> entries, int superEnergy, float overguard);
        void onEntityStatuses(int entityId, List<StatusInstance.WireEntry> entries);
    }

    private static Handler handler = new Handler() {
        @Override
        public void onPlayerStatuses(List<StatusInstance.WireEntry> entries, int superEnergy, float overguard) {}

        @Override
        public void onEntityStatuses(int entityId, List<StatusInstance.WireEntry> entries) {}
    };

    private StatusClientBridge() {}

    public static void install(Handler impl) {
        if (impl != null) {
            handler = impl;
        }
    }

    public static Handler get() {
        return handler;
    }
}
