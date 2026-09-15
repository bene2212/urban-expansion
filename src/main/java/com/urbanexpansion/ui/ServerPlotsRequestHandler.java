package com.urbanexpansion.ui;

import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.RequestPlotsPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverseitiger Handler für {@link RequestPlotsPayload}: gleiches Ergebnis wie
 * {@code /urbanexpansion city plots} ({@link PlotsCommand#buildSnapshotFor}), aber ausgelöst durch
 * das "Grundstücke"-Lesezeichen im MineColonies-Rathausfenster statt durch einen Chat-Befehl.
 * Referenziert keine client-only Klassen — braucht daher keinen Dist-Guard wie
 * {@code com.urbanexpansion.network.NetworkHandler}s clientbound Registrierung.
 */
public final class ServerPlotsRequestHandler {

    private ServerPlotsRequestHandler() {
    }

    public static void handle(RequestPlotsPayload payload, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        MineColoniesCityContextResolver.INSTANCE.ownedCityOf(player)
                .map(cityContext -> PlotsCommand.buildSnapshotFor(player.getServer(), cityContext))
                .ifPresent(snapshot -> PacketDistributor.sendToPlayer(player, snapshot));
    }
}
