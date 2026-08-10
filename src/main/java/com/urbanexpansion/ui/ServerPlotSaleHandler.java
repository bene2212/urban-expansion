package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotManager;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.RequestPlotSalePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverseitiger Handler für einen Klick auf eine besessene, verkäufliche Kachel der
 * Grundstückskarte ({@link RequestPlotSalePayload}). Löst die relative Plot-Position in eine
 * {@link PlotId} auf und ruft {@link PlotManager#sell} — denselben vollständigen Verkaufsvorgang
 * wie {@code LandCommand#sell} (Freigabe der Chunks, Rückerstattung, Event). Sendet danach immer
 * einen frischen {@link PlotsPayload} zurück, egal ob der Verkauf erfolgreich war, damit die Karte
 * sich sofort aktualisiert.
 */
public final class ServerPlotSaleHandler {

    private ServerPlotSaleHandler() {
    }

    public static void handle(RequestPlotSalePayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        IColony colony = IColonyManager.getInstance().getIColonyByOwner(player.serverLevel(), player);
        if (colony == null) {
            return;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        PlotId targetPlot = new PlotId(cityId, payload.plotDx(), payload.plotDz());

        PlotManager.sell(player.getServer(), cityId, targetPlot);

        PlotsCommand.buildSnapshotFor(player.getServer(), colony)
                .ifPresent(snapshot -> PacketDistributor.sendToPlayer(player, snapshot));
    }
}
