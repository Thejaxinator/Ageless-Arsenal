package com.jax.destiny2mc.status.client;

import com.jax.destiny2mc.status.StatusClientBridge;
import com.jax.destiny2mc.status.StatusInstance;
import com.jax.destiny2mc.status.StatusType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Client-only store holding synchronized player statuses, Super Charge (0..1000),
 * Overguard HP, and nearby combatant statuses.
 */
@OnlyIn(Dist.CLIENT)
public final class StatusClientCache {
    private static volatile List<StatusInstance.WireEntry> playerEntries = List.of();
    private static volatile int superEnergy = 0;
    private static volatile float overguard = 0f;
    private static final Map<Integer, List<StatusInstance.WireEntry>> ENTITY_ENTRIES = new HashMap<>();

    private StatusClientCache() {}

    public static void init() {
        StatusClientBridge.install(new StatusClientBridge.Handler() {
            @Override
            public void onPlayerStatuses(List<StatusInstance.WireEntry> entries, int superCharge, float og) {
                playerEntries = entries != null ? List.copyOf(entries) : List.of();
                superEnergy = Math.clamp(superCharge, 0, 1000);
                overguard = Math.max(0f, og);
            }

            @Override
            public void onEntityStatuses(int entityId, List<StatusInstance.WireEntry> entries) {
                if (entries == null || entries.isEmpty()) {
                    ENTITY_ENTRIES.remove(entityId);
                } else {
                    ENTITY_ENTRIES.put(entityId, List.copyOf(entries));
                }
            }
        });
    }

    public static List<StatusInstance.WireEntry> playerStatuses() {
        return playerEntries;
    }

    public static int superEnergy() {
        return superEnergy;
    }

    public static float superRatio() {
        return Math.clamp(superEnergy / 1000.0f, 0.0f, 1.0f);
    }

    public static float overguard() {
        return overguard;
    }

    public static List<StatusInstance.WireEntry> entityStatuses(int entityId) {
        return ENTITY_ENTRIES.getOrDefault(entityId, List.of());
    }

    public static List<StatusInstance.WireEntry> samplePreviewStatuses() {
        return List.of(
                new StatusInstance.WireEntry(StatusType.RADIANT, 1, 160, 200),
                new StatusInstance.WireEntry(StatusType.RAMPAGE, 3, 72, 90),
                new StatusInstance.WireEntry(StatusType.SCORCH, 60, 85, 120)
        );
    }
}
