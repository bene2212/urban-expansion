package com.urbanexpansion.citizens;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.entity.citizen.happiness.StaticHappinessModifier;
import com.minecolonies.api.entity.citizen.happiness.StaticHappinessSupplier;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.land.LandPlot;
import com.urbanexpansion.land.LandValueCalculator;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Speist periodisch Land-Value- und Steuerwirkung als eigenen MineColonies-Happiness-Modifier ein
 * (CLAUDE.md: "Land Value beeinflusst: ... Zufriedenheit, Einwanderung"). Gleiches Ablauf-Muster
 * wie {@code TaxManager}/{@code WageManager}.
 *
 * <p>Bewusst kein eigenes, paralleles Zufriedenheitsmodell: {@code
 * ICitizenData#getCitizenHappinessHandler()#addModifier} ist MineColonies' eigene, öffentliche
 * Erweiterungsstelle für genau diesen Zweck. Dadurch wirkt sich unser Faktor automatisch auf
 * {@link com.urbanexpansion.infrastructure.EfficiencyCalculator#averageHappinessOf} aus (liest
 * bereits die volle MineColonies-Happiness inklusive aller Modifier) und auf MineColonies' eigenes,
 * happiness-abhängiges Bevölkerungswachstum — ohne eine eigene Einwanderungsmechanik zu bauen.</p>
 */
public final class HappinessManager {

    /**
     * Mod-eigen benannt, um keine MineColonies-eigene Modifier-ID zu überschreiben (deren IDs sind
     * einfache Wörter wie "food"/"security"/"social", siehe {@code HappinessConstants}).
     */
    private static final String MODIFIER_ID = "urbanexpansion_cityconditions";

    private HappinessManager() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int intervalTicks = CommonConfig.HAPPINESS.updateIntervalTicks.get();
        if (server.getTickCount() % intervalTicks == 0) {
            updateAll(server);
        }
    }

    /**
     * Berechnet für jede Stadt den Zufriedenheitsfaktor neu und trägt ihn bei jedem ihrer Bürger
     * ein. Städte, deren Kolonie gerade nicht auflösbar ist, werden übersprungen.
     */
    public static void updateAll(MinecraftServer server) {
        double taxBurdenFraction = Math.min(1.0,
                CommonConfig.TAX.landValueTaxRate.get() / CommonConfig.HAPPINESS.referenceMaxTaxRate.get());

        for (City city : CityManager.allCities(server)) {
            IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByDimension(city.id().colonyId(), city.id().dimension());
            if (colony == null) {
                continue;
            }

            double landValueFraction = averageLandValueFractionOf(server, city);
            double factor = HappinessCalculator.factor(landValueFraction, taxBurdenFraction,
                    CommonConfig.HAPPINESS.landValueInfluence.get(), CommonConfig.HAPPINESS.taxInfluence.get());

            for (ICitizenData citizen : colony.getCitizenManager().getCitizens()) {
                citizen.getCitizenHappinessHandler().addModifier(new StaticHappinessModifier(
                        MODIFIER_ID, CommonConfig.HAPPINESS.modifierWeight.get(), new StaticHappinessSupplier(factor)));
            }
        }
    }

    /**
     * Durchschnittlicher Land-Value-Score der Grundstücke einer Stadt, relativ zum maximal
     * möglichen Score (Summe aller {@code LandValueConfig}-Gewichte). 1.0 ohne Grundstücke — kein
     * Grund, eine gerade erst gegründete Stadt als unzufrieden zu werten.
     */
    private static double averageLandValueFractionOf(MinecraftServer server, City city) {
        int maxScore = CommonConfig.LAND_VALUE.waterWeight.get() + CommonConfig.LAND_VALUE.forestWeight.get()
                + CommonConfig.LAND_VALUE.heightWeight.get() + CommonConfig.LAND_VALUE.distanceWeight.get();
        if (maxScore <= 0) {
            return 1.0;
        }

        ServerLevel level = server.getLevel(city.id().dimension());
        long totalScore = 0;
        int plotCount = 0;
        for (LandPlot plot : LandManager.plotsOf(server, city.id())) {
            LevelChunk chunk = level.getChunk(plot.chunk().pos().x, plot.chunk().pos().z);
            totalScore += LandValueCalculator.calculate(chunk, city.center(), CommonConfig.LAND_VALUE).total();
            plotCount++;
        }
        if (plotCount == 0) {
            return 1.0;
        }

        double averageScore = (double) totalScore / plotCount;
        return Math.min(1.0, averageScore / maxScore);
    }
}
