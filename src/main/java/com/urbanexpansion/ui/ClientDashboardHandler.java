package com.urbanexpansion.ui;

import com.urbanexpansion.network.DashboardPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-seitiger Empfänger von {@link DashboardPayload}: öffnet den {@link CityDashboardScreen}
 * mit dem empfangenen Snapshot. Läuft auf dem Main-Thread ({@link com.urbanexpansion.network.NetworkHandler}
 * registriert keinen abweichenden {@code executesOn}, Standard ist {@code HandlerThread.MAIN}),
 * daher ist ein direkter {@code setScreen}-Aufruf ohne {@code enqueueWork} sicher.
 */
public final class ClientDashboardHandler {

    private ClientDashboardHandler() {
    }

    public static void handle(DashboardPayload payload, IPayloadContext context) {
        Minecraft.getInstance().setScreen(new CityDashboardScreen(payload));
    }
}
