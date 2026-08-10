package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotManager;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.RequestLandPurchasePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverseitiger Handler für einen Klick auf eine kaufbare Kachel der Grundstückskarte
 * ({@link RequestLandPurchasePayload}). Löst die relative Plot-Position in eine {@link PlotId} auf
 * und ruft {@link PlotManager#purchase} — denselben vollständigen Kaufvorgang wie
 * {@code LandCommand} (Kasse, Claim-Sync je Chunk, Event). Sendet danach immer einen frischen
 * {@link DashboardPayload} zurück, egal ob der Kauf erfolgreich war, damit die Karte sich sofort
 * aktualisiert (bei Fehlschlag bleibt die Kachel einfach unverändert kaufbar).
 */
public final class ServerLandPurchaseHandler {

    private ServerLandPurchaseHandler() {
    }

    public static void handle(RequestLandPurchasePayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        IColony colony = IColonyManager.getInstance().getIColonyByOwner(player.serverLevel(), player);
        if (colony == null) {
            return;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        PlotId targetPlot = new PlotId(cityId, payload.plotDx(), payload.plotDz());

        PlotManager.purchase(player.getServer(), cityId, targetPlot);

        DashboardCommand.buildSnapshotFor(player.getServer(), colony)
                .ifPresent(snapshot -> PacketDistributor.sendToPlayer(player, snapshot));
    }
}
