package com.urbanexpansion.infrastructure;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EfficiencyCalculatorTest {

    private static final int ROAD_PENALTY = 20;
    private static final int WATER_PENALTY = 15;
    private static final int POWER_PENALTY = 25;
    private static final int MAX_HAPPINESS_PENALTY = 20;

    private static int calculate(boolean road, boolean water, boolean power, double happinessFraction) {
        return EfficiencyCalculator.calculate(
                new InfrastructureManager.SupplyStatus(road, water, power), happinessFraction,
                ROAD_PENALTY, WATER_PENALTY, POWER_PENALTY, MAX_HAPPINESS_PENALTY
        );
    }

    @Test
    void fullSupplyAndFullHappinessYields100() {
        assertEquals(100, calculate(true, true, true, 1.0));
    }

    @Test
    void claudeMdExampleNoPowerThenNoRoadYields55() {
        // 100 -> kein Strom -> 75 -> keine Straße -> 55 (siehe CLAUDE.md)
        assertEquals(55, calculate(false, true, false, 1.0));
    }

    @Test
    void missingWaterAloneSubtractsWaterPenalty() {
        assertEquals(100 - WATER_PENALTY, calculate(true, false, true, 1.0));
    }

    @Test
    void zeroHappinessWithFullInfrastructureSubtractsMaxHappinessPenalty() {
        assertEquals(100 - MAX_HAPPINESS_PENALTY, calculate(true, true, true, 0.0));
    }

    @Test
    void partialHappinessScalesThePenaltyLinearly() {
        // 50% Zufriedenheit -> die Hälfte des maximalen Abzugs
        assertEquals(100 - MAX_HAPPINESS_PENALTY / 2, calculate(true, true, true, 0.5));
    }

    @Test
    void resultNeverGoesNegativeEvenWithExcessivePenalties() {
        int result = EfficiencyCalculator.calculate(
                new InfrastructureManager.SupplyStatus(false, false, false), 0.0,
                100, 100, 100, 100
        );

        assertEquals(0, result);
    }
}
