package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.RequestDashboardPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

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
        IColony colony = IColonyManager.getInstance().getIColonyByOwner(player.serverLevel(), player);
        if (colony == null) {
            return;
        }

        Optional<DashboardPayload> snapshot = DashboardCommand.buildSnapshotFor(player.getServer(), colony);
        snapshot.ifPresent(dashboardPayload -> PacketDistributor.sendToPlayer(player, dashboardPayload));
    }
}
