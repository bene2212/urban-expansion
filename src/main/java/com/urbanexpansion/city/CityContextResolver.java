package com.urbanexpansion.city;

import com.minecolonies.api.colony.IColony;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Gemeinsame serverseitige Auflösung des MineColonies-Kontexts für Verwaltungsoberflächen und
 * Aktionen.
 *
 * <p>Implementierungen müssen die Kolonie aus Serverdaten bestimmen. Vom Client gelieferte
 * Colony- oder City-IDs dürfen nicht als Berechtigungsnachweis verwendet werden.</p>
 */
public interface CityContextResolver {

    /**
     * Löst die eigene MineColonies-Kolonie des Spielers ausschließlich aus Serverdaten auf.
     */
    Optional<IColony> ownedColonyOf(ServerPlayer player);

    /**
     * Löst die eigene Kolonie des Spielers und die zugehörige Urban-Expansion-Stadt auf.
     */
    default Optional<CityContext> ownedCityOf(ServerPlayer player) {
        return ownedColonyOf(player).flatMap(colony -> contextFor(player.getServer(), colony));
    }

    /**
     * Verknüpft eine bereits serverseitig aufgelöste MineColonies-Kolonie mit ihrer Stadt.
     */
    Optional<CityContext> contextFor(MinecraftServer server, IColony colony);
}
