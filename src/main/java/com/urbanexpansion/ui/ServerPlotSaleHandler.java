package com.urbanexpansion.ui;

import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotManager;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.RequestPlotSalePayload;
import net.minecraft.network.chat.Component;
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
        MineColoniesCityContextResolver.INSTANCE.ownedCityOf(player).ifPresent(cityContext -> {
            PlotId targetPlot = new PlotId(cityContext.cityId(), payload.plotDx(), payload.plotDz());
            PlotManager.SaleResult result = PlotManager.sell(player.getServer(), cityContext.cityId(), targetPlot);
            player.sendSystemMessage(Component.translatable(messageKeyFor(result)));
            PacketDistributor.sendToPlayer(player, PlotsCommand.buildSnapshotFor(player.getServer(), cityContext));
        });
    }

    private static String messageKeyFor(PlotManager.SaleResult result) {
        return switch (result) {
            case SUCCESS -> "urbanexpansion.land.sell.successShort";
            case NOT_OWNED -> "urbanexpansion.land.sell.notOwned";
            case CANNOT_SELL_STARTING_PLOT -> "urbanexpansion.land.sell.cannotSellStartingPlot";
            case WOULD_DISCONNECT_CITY -> "urbanexpansion.land.sell.wouldDisconnectCity";
            case PROTECTED_BUILDING -> "urbanexpansion.land.sell.protectedBuilding";
            case PROTECTED_WORK_ORDER -> "urbanexpansion.land.sell.protectedWorkOrder";
            case RELEASE_FAILED -> "urbanexpansion.land.sell.releaseFailed";
            case CITY_NOT_FOUND -> "urbanexpansion.land.sell.cityNotFound";
        };
    }
}
