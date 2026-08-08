package com.urbanexpansion.citizens;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.ICitizen;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.eventbus.events.colony.citizens.CitizenAddedModEvent;
import com.minecolonies.api.eventbus.events.colony.citizens.CitizenRemovedModEvent;
import com.urbanexpansion.city.CityId;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Bindet Urban Expansion an den Lebenszyklus von MineColonies-Bürgern an, analog zu
 * {@code com.urbanexpansion.city.ColonyLifecycleListener} (Phase 1): legt bei Bürger-Zugang eine
 * {@link Citizen}-Geldbörse an und entfernt sie beim Ausscheiden.
 */
public final class CitizenLifecycleListener {

    private CitizenLifecycleListener() {
    }

    public static void register() {
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(CitizenAddedModEvent.class, CitizenLifecycleListener::onCitizenAdded);
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(CitizenRemovedModEvent.class, CitizenLifecycleListener::onCitizenRemoved);
    }

    private static void onCitizenAdded(CitizenAddedModEvent event) {
        ICitizen citizen = event.getCitizen();
        IColony colony = citizen.getColony();

        CitizenId id = new CitizenId(new CityId(colony.getDimension(), colony.getID()), citizen.getId());
        CitizenEconomyManager.getOrCreate(server(colony), id, citizen.getName());
    }

    private static void onCitizenRemoved(CitizenRemovedModEvent event) {
        IColony colony = event.getColony();
        CitizenId id = new CitizenId(new CityId(colony.getDimension(), colony.getID()), event.getCitizenId());
        CitizenEconomyManager.remove(server(colony), id);
    }

    private static MinecraftServer server(IColony colony) {
        return ((ServerLevel) colony.getWorld()).getServer();
    }
}
