package com.urbanexpansion.city;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.eventbus.events.colony.ColonyCreatedModEvent;
import com.minecolonies.api.eventbus.events.colony.ColonyDeletedModEvent;
import com.urbanexpansion.events.CityFoundedEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Bindet Urban Expansion an den Lebenszyklus von MineColonies-Kolonien an.
 *
 * <p>MineColonies postet Kolonie-Events über sein eigenes {@code EventBus}-System (nicht über
 * {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS}). Dort wird eine neue {@link City}
 * gegründet, sobald eine Kolonie entsteht, und wieder entfernt, sobald sie gelöscht wird.</p>
 */
public final class ColonyLifecycleListener {

    private ColonyLifecycleListener() {
    }

    public static void register() {
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(ColonyCreatedModEvent.class, ColonyLifecycleListener::onColonyCreated);
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(ColonyDeletedModEvent.class, ColonyLifecycleListener::onColonyDeleted);
    }

    private static void onColonyCreated(ColonyCreatedModEvent event) {
        IColony colony = event.getColony();
        MinecraftServer server = server(colony);
        CityId id = new CityId(colony.getDimension(), colony.getID());

        City city = CityManager.found(server, id, colony.getPermissions().getOwner(), colony.getName(), colony.getCenter());

        NeoForge.EVENT_BUS.post(new CityFoundedEvent(city));

        ServerPlayer owner = server.getPlayerList().getPlayer(city.owner());
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("urbanexpansion.city.founded", city.name(), city.treasuryBalance()));
        }
    }

    private static void onColonyDeleted(ColonyDeletedModEvent event) {
        IColony colony = event.getColony();
        CityManager.remove(server(colony), new CityId(colony.getDimension(), colony.getID()));
    }

    private static MinecraftServer server(IColony colony) {
        return ((ServerLevel) colony.getWorld()).getServer();
    }
}
