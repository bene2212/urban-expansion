package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.RequestLandPurchasePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/**
 * Serverseitiger Handler für einen Klick auf eine kaufbare Kachel der Grundstückskarte
 * ({@link RequestLandPurchasePayload}). Löst die relative Position in einen absoluten Chunk auf
 * und ruft {@link LandManager#purchase} — denselben vollständigen Kaufvorgang wie
 * {@code LandCommand} (Kasse, Claim-Sync, Event). Sendet danach immer einen frischen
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
        Optional<City> city = CityManager.byId(player.getServer(), cityId);
        if (city.isEmpty()) {
            return;
        }

        ChunkPos townHallChunk = new ChunkPos(city.get().center());
        ChunkKey targetChunk = new ChunkKey(colony.getDimension(),
                new ChunkPos(townHallChunk.x + payload.dx(), townHallChunk.z + payload.dz()));

        LandManager.purchase(player.getServer(), cityId, targetChunk);

        DashboardCommand.buildSnapshotFor(player.getServer(), colony)
                .ifPresent(snapshot -> PacketDistributor.sendToPlayer(player, snapshot));
    }
}
