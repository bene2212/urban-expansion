package com.urbanexpansion.citizens;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.infrastructure.EfficiencyCalculator;
import com.urbanexpansion.land.ChunkKey;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;

/**
 * Lässt Unternehmen (besetzte MineColonies-Arbeitsgebäude) periodisch Einnahmen generieren und
 * einen Teil davon als Bonuslohn an ihre Mitarbeiter auszahlen (Phase 10) — ein zweiter,
 * unternehmensfinanzierter Einkommenskanal zusätzlich zum städtisch finanzierten Grundlohn aus
 * {@link WageManager} (Phase 9), gleiches Ablauf-Muster wie {@code TaxManager} (Phase 5).
 */
public final class BusinessCycleManager {

    private BusinessCycleManager() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int intervalTicks = CommonConfig.CITIZENS.businessRevenueIntervalTicks.get();
        if (server.getTickCount() % intervalTicks == 0) {
            runAllDue(server);
        }
    }

    /**
     * Lässt für jede existierende Stadt jedes besetzte Arbeitsgebäude (außer dem Rathaus)
     * Einnahmen generieren. Städte, deren Kolonie gerade nicht auflösbar ist, werden
     * übersprungen.
     */
    public static void runAllDue(MinecraftServer server) {
        long revenuePerLevel = CommonConfig.CITIZENS.revenuePerBuildingLevel.get();
        if (revenuePerLevel <= 0) {
            return;
        }
        double wageShare = CommonConfig.CITIZENS.employeeWageShare.get();

        for (City city : CityManager.allCities(server)) {
            IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByDimension(city.id().colonyId(), city.id().dimension());
            if (colony == null) {
                continue;
            }

            BlockPos townHallPos = colony.getServerBuildingManager().getTownHall() == null
                    ? null
                    : colony.getServerBuildingManager().getTownHall().getPosition();

            for (Map.Entry<BlockPos, IBuilding> entry : colony.getServerBuildingManager().getBuildings().entrySet()) {
                BlockPos pos = entry.getKey();
                IBuilding building = entry.getValue();
                if (pos.equals(townHallPos) || building.getAllAssignedCitizen().isEmpty()) {
                    continue;
                }

                runCycle(server, city, pos, building, revenuePerLevel, wageShare);
            }
        }
    }

    private static void runCycle(MinecraftServer server, City city, BlockPos pos, IBuilding building, long revenuePerLevel, double wageShare) {
        long baseRevenue = (long) building.getBuildingLevel() * revenuePerLevel;
        if (baseRevenue <= 0) {
            return;
        }

        ChunkKey chunk = new ChunkKey(city.id().dimension(), new ChunkPos(pos));
        int efficiency = EfficiencyCalculator.efficiencyOf(server, city, chunk);
        long revenue = Math.round(baseRevenue * (efficiency / 100.0));
        if (revenue <= 0) {
            return;
        }

        BusinessId businessId = new BusinessId(city.id(), pos);
        Business business = BusinessManager.getOrCreate(server, businessId);
        business.recordRevenue(revenue);

        var employees = building.getAllAssignedCitizen();
        long wageBudget = Math.round(revenue * wageShare);
        long sharePerEmployee = wageBudget / employees.size();

        if (sharePerEmployee > 0) {
            for (ICitizenData employee : employees) {
                business.payWages(sharePerEmployee);
                CitizenId citizenId = new CitizenId(city.id(), employee.getId());
                CitizenEconomyManager.getOrCreate(server, citizenId, employee.getName());
                CitizenEconomyManager.deposit(server, citizenId, sharePerEmployee);
            }
        }

        BusinessManager.markDirty(server);
    }
}
