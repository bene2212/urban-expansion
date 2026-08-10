package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.RequestPlotsPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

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
        IColony colony = IColonyManager.getInstance().getIColonyByOwner(player.serverLevel(), player);
        if (colony == null) {
            return;
        }

        Optional<PlotsPayload> snapshot = PlotsCommand.buildSnapshotFor(player.getServer(), colony);
        snapshot.ifPresent(plotsPayload -> PacketDistributor.sendToPlayer(player, plotsPayload));
    }
}
