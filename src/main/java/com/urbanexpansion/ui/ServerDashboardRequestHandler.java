package com.urbanexpansion.ui;

import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.RequestDashboardPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverseitiger Handler für {@link RequestDashboardPayload}: gleiches Ergebnis wie
 * {@code /urbanexpansion city dashboard} ({@link DashboardCommand#buildSnapshotFor}), aber
 * ausgelöst durch den Dashboard-Button im MineColonies-Rathausfenster statt durch einen
 * Chat-Befehl. Referenziert keine client-only Klassen — braucht daher keinen Dist-Guard wie
 * {@code com.urbanexpansion.network.NetworkHandler}s clientbound Registrierung.
 */
public final class ServerDashboardRequestHandler {

    private ServerDashboardRequestHandler() {
    }

    public static void handle(RequestDashboardPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        MineColoniesCityContextResolver.INSTANCE.ownedCityOf(player)
                .map(cityContext -> DashboardCommand.buildSnapshotFor(player.getServer(), cityContext))
                .ifPresent(snapshot -> PacketDistributor.sendToPlayer(player, snapshot));
    }
}
