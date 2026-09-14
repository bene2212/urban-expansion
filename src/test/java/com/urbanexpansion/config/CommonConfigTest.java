package com.urbanexpansion.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CommonConfigTest {

    @Test
    void specBuildsSuccessfully() {
        assertNotNull(CommonConfig.SPEC);
    }

    @Test
    void debugLoggingDefaultsToFalse() {
        // .get()/.getAsBoolean() would throw before the spec is loaded from a file,
        // so the default is checked directly via getDefault().
        assertFalse(CommonConfig.GENERAL.debugLogging.getDefault());
    }

    @Test
    void cityDefaultsMatchStartingAreaOf9x9ChunksWithPlotSize3() {
        assertEquals(500L, CommonConfig.CITY.startingCapital.getDefault());
        assertEquals(9, CommonConfig.CITY.startingAreaWidthChunks.getDefault());
        assertEquals(9, CommonConfig.CITY.startingAreaHeightChunks.getDefault());
        assertEquals(3, CommonConfig.CITY.plotSizeChunks.getDefault());
    }

    @Test
    void landDefaultsArePositive() {
        assertEquals(30, CommonConfig.LAND.maxPlotsPerCity.getDefault());
        assertEquals(5, CommonConfig.LAND.plotsPerTownHallLevel.getDefault());
        assertEquals(0.5, CommonConfig.LAND.sellRefundShare.getDefault());
        assertEquals(12, CommonConfig.LAND.mapViewRadiusChunks.getDefault());
    }

    @Test
    void landValueDefaultsArePositive() {
        assertEquals(20, CommonConfig.LAND_VALUE.waterWeight.getDefault());
        assertEquals(15, CommonConfig.LAND_VALUE.forestWeight.getDefault());
        assertEquals(15, CommonConfig.LAND_VALUE.heightWeight.getDefault());
        assertEquals(50, CommonConfig.LAND_VALUE.distanceWeight.getDefault());
        assertEquals(20, CommonConfig.LAND_VALUE.roadWeight.getDefault());
        assertEquals(10L, CommonConfig.LAND_VALUE.coinsPerLandValuePoint.getDefault());
        assertEquals(50L, CommonConfig.LAND_VALUE.minPrice.getDefault());
        assertEquals(24000, CommonConfig.LAND_VALUE.refreshIntervalTicks.getDefault());
    }

    @Test
    void taxDefaultsArePositive() {
        assertEquals(0.05, CommonConfig.TAX.landValueTaxRate.getDefault());
        assertEquals(2L, CommonConfig.TAX.incomeTaxPerCitizen.getDefault());
        assertEquals(3L, CommonConfig.TAX.businessTaxPerBuildingLevel.getDefault());
        assertEquals(24000, CommonConfig.TAX.collectionIntervalTicks.getDefault());
    }

    @Test
    void financeDefaultsArePositive() {
        assertEquals(0.02, CommonConfig.FINANCE.interestRate.getDefault());
        assertEquals(5000L, CommonConfig.FINANCE.maxLoanAmount.getDefault());
        assertEquals(24000, CommonConfig.FINANCE.interestIntervalTicks.getDefault());
    }

    @Test
    void infrastructureDefaultsIncludeDirtPath() {
        assertEquals(List.of("minecraft:dirt_path"), CommonConfig.INFRASTRUCTURE.roadBlocks.getDefault());
    }

    @Test
    void efficiencyDefaultsMatchClaudeMdExample() {
        assertEquals(20, CommonConfig.EFFICIENCY.roadPenalty.getDefault());
        assertEquals(15, CommonConfig.EFFICIENCY.waterPenalty.getDefault());
        assertEquals(25, CommonConfig.EFFICIENCY.powerPenalty.getDefault());
        assertEquals(20, CommonConfig.EFFICIENCY.maxHappinessPenalty.getDefault());
    }

    @Test
    void citizensDefaultsArePositive() {
        assertEquals(5L, CommonConfig.CITIZENS.wagePerEmployedCitizen.getDefault());
        assertEquals(24000, CommonConfig.CITIZENS.wageIntervalTicks.getDefault());
    }

    @Test
    void businessDefaultsArePositive() {
        assertEquals(10L, CommonConfig.CITIZENS.revenuePerBuildingLevel.getDefault());
        assertEquals(0.5, CommonConfig.CITIZENS.employeeWageShare.getDefault());
        assertEquals(24000, CommonConfig.CITIZENS.businessRevenueIntervalTicks.getDefault());
    }

    @Test
    void happinessDefaultsArePositive() {
        assertEquals(1.0, CommonConfig.HAPPINESS.landValueInfluence.getDefault());
        assertEquals(1.0, CommonConfig.HAPPINESS.taxInfluence.getDefault());
        assertEquals(0.2, CommonConfig.HAPPINESS.referenceMaxTaxRate.getDefault());
        assertEquals(2.0, CommonConfig.HAPPINESS.modifierWeight.getDefault());
        assertEquals(24000, CommonConfig.HAPPINESS.updateIntervalTicks.getDefault());
    }
}
