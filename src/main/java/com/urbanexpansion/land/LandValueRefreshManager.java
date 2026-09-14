package com.urbanexpansion.land;

import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Aktualisiert periodisch den gespeicherten Land Value jedes Plots (siehe {@link Plot#landValue()},
 * {@link PlotManager#refreshLandValues}). Gleiches Ablauf-Muster wie {@code TaxManager}/
 * {@code HappinessManager}/{@code WageManager} — eigenes, bewusst selteneres Intervall
 * ({@code config: landValue.refreshIntervalTicks}), da sich Gelände/Infrastruktur deutlich
 * langsamer ändert als Steuer-/Zufriedenheits-Ticks laufen.
 */
public final class LandValueRefreshManager {

    private LandValueRefreshManager() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int intervalTicks = CommonConfig.LAND_VALUE.refreshIntervalTicks.get();
        if (server.getTickCount() % intervalTicks == 0) {
            refreshAll(server);
        }
    }

    /** Aktualisiert den Land Value aller Plots jeder existierenden Stadt. */
    public static void refreshAll(MinecraftServer server) {
        for (City city : CityManager.allCities(server)) {
            PlotManager.refreshLandValues(server, city);
        }
    }
}
