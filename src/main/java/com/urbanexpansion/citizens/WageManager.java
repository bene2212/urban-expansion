package com.urbanexpansion.citizens;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.economy.EconomyManager;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Zahlt periodisch jedem beschäftigten Bürger einer Stadt Lohn aus der Stadtkasse (Phase 9) —
 * gleiches Ablauf-Muster wie {@code com.urbanexpansion.economy.TaxManager} (Phase 5), nur in
 * umgekehrter Zahlungsrichtung (Stadt → Bürger statt Bürger → Stadt).
 */
public final class WageManager {

    private WageManager() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int intervalTicks = CommonConfig.CITIZENS.wageIntervalTicks.get();
        if (server.getTickCount() % intervalTicks == 0) {
            payAllDue(server);
        }
    }

    /**
     * Zahlt für jede existierende Stadt jedem beschäftigten Bürger Lohn. Städte, deren Kolonie
     * gerade nicht auflösbar ist, werden übersprungen; reicht die Stadtkasse für einen einzelnen
     * Bürger nicht, wird nur dieser für den Zyklus übersprungen ("niemals hart bestrafen").
     */
    public static void payAllDue(MinecraftServer server) {
        long wage = CommonConfig.CITIZENS.wagePerEmployedCitizen.get();
        if (wage <= 0) {
            return;
        }

        for (City city : CityManager.allCities(server)) {
            IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByDimension(city.id().colonyId(), city.id().dimension());
            if (colony == null) {
                continue;
            }

            for (ICitizenData citizen : colony.getCitizenManager().getCitizens()) {
                if (citizen.getJob() == null) {
                    continue;
                }

                if (EconomyManager.withdraw(server, city.id(), wage) != EconomyManager.TransactionResult.SUCCESS) {
                    continue;
                }

                CitizenId citizenId = new CitizenId(city.id(), citizen.getId());
                CitizenEconomyManager.getOrCreate(server, citizenId, citizen.getName());
                CitizenEconomyManager.deposit(server, citizenId, wage);
            }
        }
    }
}
