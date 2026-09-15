package com.urbanexpansion.city;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Standardauflösung für den gemeinsamen Stadt-Kontext über die öffentliche MineColonies-API.
 *
 * <p>Die aktuelle Policy bleibt absichtlich restriktiv: Nur die eigene Kolonie wird aufgelöst.
 * Eine spätere Erweiterung um lesende oder delegierte Verwaltungsrechte erfolgt zentral hier
 * beziehungsweise in einer darauf aufbauenden Permission-Policy, nicht in einzelnen Packets.</p>
 */
public final class MineColoniesCityContextResolver implements CityContextResolver {

    public static final MineColoniesCityContextResolver INSTANCE = new MineColoniesCityContextResolver();

    private MineColoniesCityContextResolver() {
    }

    @Override
    public Optional<IColony> ownedColonyOf(ServerPlayer player) {
        return Optional.ofNullable(IMinecoloniesAPI.getInstance().getColonyManager()
                .getIColonyByOwner(player.serverLevel(), player));
    }

    @Override
    public Optional<CityContext> contextFor(MinecraftServer server, IColony colony) {
        if (server == null || colony == null) {
            return Optional.empty();
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        CityManager.updateName(server, cityId, colony.getName());
        return CityManager.byId(server, cityId).map(city -> new CityContext(city, colony));
    }
}
