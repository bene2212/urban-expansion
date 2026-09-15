package com.urbanexpansion.ui;

import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotManager;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.RequestLandPurchasePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverseitiger Handler für einen Klick auf eine kaufbare Kachel der Grundstückskarte
 * ({@link RequestLandPurchasePayload}). Löst die relative Plot-Position in eine {@link PlotId} auf
 * und ruft {@link PlotManager#purchase} — denselben vollständigen Kaufvorgang wie
 * {@code LandCommand} (Kasse, Claim-Sync je Chunk, Event). Sendet danach immer einen frischen
 * {@link PlotsPayload} zurück, egal ob der Kauf erfolgreich war, damit die Karte sich sofort
 * aktualisiert (bei Fehlschlag bleibt die Kachel einfach unverändert kaufbar).
 */
public final class ServerLandPurchaseHandler {

    private ServerLandPurchaseHandler() {
    }

    public static void handle(RequestLandPurchasePayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        MineColoniesCityContextResolver.INSTANCE.ownedCityOf(player).ifPresent(cityContext -> {
            PlotId targetPlot = new PlotId(cityContext.cityId(), payload.plotDx(), payload.plotDz());
            PlotManager.PurchaseResult result = PlotManager.purchase(player.getServer(), cityContext.cityId(), targetPlot);
            player.sendSystemMessage(Component.translatable(messageKeyFor(result)));
            PacketDistributor.sendToPlayer(player, PlotsCommand.buildSnapshotFor(player.getServer(), cityContext));
        });
    }

    private static String messageKeyFor(PlotManager.PurchaseResult result) {
        return switch (result) {
            case SUCCESS -> "urbanexpansion.land.buy.successShort";
            case ALREADY_OWNED -> "urbanexpansion.land.buy.alreadyOwned";
            case NOT_ADJACENT -> "urbanexpansion.land.buy.notAdjacent";
            case LIMIT_REACHED -> "urbanexpansion.land.buy.limitReached";
            case INSUFFICIENT_FUNDS -> "urbanexpansion.land.buy.insufficientFunds";
            case CLAIM_FAILED -> "urbanexpansion.land.buy.claimFailed";
            case CITY_NOT_FOUND -> "urbanexpansion.land.buy.cityNotFound";
        };
    }
}
