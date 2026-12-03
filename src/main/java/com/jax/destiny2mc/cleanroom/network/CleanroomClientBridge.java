package com.jax.destiny2mc.cleanroom.network;

/**
 * Side-safe indirection bridge for clientbound clean-room payloads and legacy CombatFeedbackPayload.
 * Contains zero net.minecraft.client.* imports so dedicated servers load all network registrars safely.
 */
public final class CleanroomClientBridge {
    public interface Listener {
        void onClockSync(long serverEpochMs);
        void onRemoteCue(CleanroomPayloads.RemoteGunCuePayload cue);
        void onHitConfirm(CleanroomPayloads.HitConfirmPayload hit);
        void onLegacyCombatFeedback(float damage, byte flags, float x, float y, float z);
    }

    private static final Listener NOOP = new Listener() {
        @Override public void onClockSync(long serverEpochMs) {}
        @Override public void onRemoteCue(CleanroomPayloads.RemoteGunCuePayload cue) {}
        @Override public void onHitConfirm(CleanroomPayloads.HitConfirmPayload hit) {}
        @Override public void onLegacyCombatFeedback(float damage, byte flags, float x, float y, float z) {}
    };

    private static volatile Listener active = NOOP;

    private CleanroomClientBridge() {}

    public static void installClientListener(Listener listener) {
        active = listener == null ? NOOP : listener;
    }

    public static Listener client() {
        return active;
    }
}
