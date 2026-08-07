package com.urbanexpansion.economy;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.events.TaxesCollectedEvent;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.land.LandPlot;
import com.urbanexpansion.land.LandValueCalculator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;

/**
 * Zieht periodisch Grundsteuer, Einkommenssteuer und Gewerbesteuer für jede Stadt ein (Phase 5).
 *
 * <p>Bürgerkonten und Unternehmen existieren noch nicht (Phasen 9/10); bis dahin dienen die
 * Bürgeranzahl und die Summe der Gebäude-Level einer Kolonie als Bemessungsgrundlage für
 * Einkommens- bzw. Gewerbesteuer.</p>
 */
public final class TaxManager {

    private TaxManager() {
    }

    /**
     * Die drei Steueranteile eines Einzugs.
     */
    public record TaxBreakdown(long propertyTax, long incomeTax, long businessTax) {
        public long total() {
            return propertyTax + incomeTax + businessTax;
        }
    }

    /**
     * Reine Berechnung ohne Welt-/Server-Zugriff, daher unabhängig testbar.
     */
    public static TaxBreakdown calculate(long totalLandValue, int citizenCount, int totalBuildingLevels,
                                          double landValueTaxRate, long incomeTaxPerCitizen, long businessTaxPerBuildingLevel) {
        long propertyTax = Math.round(totalLandValue * landValueTaxRate);
        long incomeTax = citizenCount * incomeTaxPerCitizen;
        long businessTax = (long) totalBuildingLevels * businessTaxPerBuildingLevel;
        return new TaxBreakdown(propertyTax, incomeTax, businessTax);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int intervalTicks = CommonConfig.TAX.collectionIntervalTicks.get();
        if (server.getTickCount() % intervalTicks == 0) {
            collectAllDue(server);
        }
    }

    /**
     * Zieht für jede existierende Stadt Steuern ein. Städte, deren Kolonie gerade nicht auflösbar
     * ist, werden für diesen Einzug übersprungen statt den ganzen Vorgang abzubrechen.
     */
    public static void collectAllDue(MinecraftServer server) {
        for (City city : CityManager.allCities(server)) {
            IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByDimension(city.id().colonyId(), city.id().dimension());
            if (colony == null) {
                continue;
            }

            long totalLandValue = totalLandValueOf(server, city);
            int citizenCount = colony.getCitizenManager().getCurrentCitizenCount();
            int totalBuildingLevels = totalBuildingLevelsOf(colony);

            TaxBreakdown breakdown = calculate(
                    totalLandValue, citizenCount, totalBuildingLevels,
                    CommonConfig.TAX.landValueTaxRate.get(), CommonConfig.TAX.incomeTaxPerCitizen.get(), CommonConfig.TAX.businessTaxPerBuildingLevel.get()
            );

            if (breakdown.total() <= 0) {
                continue;
            }

            EconomyManager.deposit(server, city.id(), breakdown.total());
            NeoForge.EVENT_BUS.post(new TaxesCollectedEvent(city.id(), breakdown.propertyTax(), breakdown.incomeTax(), breakdown.businessTax()));
        }
    }

    private static long totalLandValueOf(MinecraftServer server, City city) {
        ServerLevel level = server.getLevel(city.id().dimension());
        long total = 0;
        for (LandPlot plot : LandManager.plotsOf(server, city.id())) {
            LevelChunk chunk = level.getChunk(plot.chunk().pos().x, plot.chunk().pos().z);
            total += LandValueCalculator.calculate(chunk, city.center(), CommonConfig.LAND_VALUE).total();
        }
        return total;
    }

    private static int totalBuildingLevelsOf(IColony colony) {
        BlockPos townHallPos = colony.getServerBuildingManager().getTownHall() == null
                ? null
                : colony.getServerBuildingManager().getTownHall().getPosition();

        int sum = 0;
        for (Map.Entry<BlockPos, IBuilding> entry : colony.getServerBuildingManager().getBuildings().entrySet()) {
            if (!entry.getKey().equals(townHallPos)) {
                sum += entry.getValue().getBuildingLevel();
            }
        }
        return sum;
    }
}
