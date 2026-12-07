package com.jax.destiny2mc.subclass;

import com.jax.destiny2mc.attachment.PlayerSubclassData;

/**
 * Side-safe client mirror of the local player's synchronized PlayerSubclassData.
 * Free of net.minecraft.client.* imports so common payload handlers can update it safely.
 */
public final class SubclassClientState {
    private static volatile PlayerSubclassData SNAPSHOT = new PlayerSubclassData();
    private static volatile String LAST_NOTICE = "";
    private static volatile long LAST_NOTICE_MS = 0L;

    private SubclassClientState() {}

    public static PlayerSubclassData get() {
        return SNAPSHOT;
    }

    public static void update(PlayerSubclassData incoming, String notice) {
        if (incoming != null) {
            SNAPSHOT = incoming.copy();
        }
        if (notice != null && !notice.isBlank()) {
            LAST_NOTICE = notice;
            LAST_NOTICE_MS = System.currentTimeMillis();
        }
    }

    public static void pushLocalNotice(String notice) {
        if (notice != null && !notice.isBlank()) {
            LAST_NOTICE = notice;
            LAST_NOTICE_MS = System.currentTimeMillis();
        }
    }

    public static String activeNotice() {
        if (LAST_NOTICE.isEmpty()) return "";
        if (System.currentTimeMillis() - LAST_NOTICE_MS > 4500L) {
            return "";
        }
        return LAST_NOTICE;
    }

    public static void tickClientPrediction() {
        PlayerSubclassData d = SNAPSHOT;
        if (d == null) return;
        int rate = d.isTranscendent() ? 3 : 1;
        if (d.grenadeCdTicks() > 0) d.setGrenadeCdTicks(Math.max(0, d.grenadeCdTicks() - rate));
        if (d.meleeCdTicks() > 0) d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - rate));
        if (d.classCdTicks() > 0) d.setClassCdTicks(Math.max(0, d.classCdTicks() - 1));
        if (d.superActiveTicks() > 0) d.setSuperActive(d.superActiveTicks() - 1, d.superMaxTicks());
        if (d.transcendenceActiveTicks() > 0) d.setTranscendenceActive(d.transcendenceActiveTicks() - 1, d.transcendenceMaxTicks());
    }
}
