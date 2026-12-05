package com.jax.destiny2mc.tenno.parkour;

import java.util.function.Consumer;

public final class ParkourClientBridge {
    private static volatile Consumer<ParkourNetwork.RemoteManeuverPayload> remoteManeuverHandler = p -> {};
    private static volatile Consumer<ParkourNetwork.RemoteStatePayload> remoteStateHandler = p -> {};

    private ParkourClientBridge() {
    }

    public static void bind(
            Consumer<ParkourNetwork.RemoteManeuverPayload> onManeuver,
            Consumer<ParkourNetwork.RemoteStatePayload> onState
    ) {
        remoteManeuverHandler = onManeuver;
        remoteStateHandler = onState;
    }

    public static void handleRemoteManeuver(ParkourNetwork.RemoteManeuverPayload payload) {
        remoteManeuverHandler.accept(payload);
    }

    public static void handleRemoteState(ParkourNetwork.RemoteStatePayload payload) {
        remoteStateHandler.accept(payload);
    }
}
