package com.urbanexpansion.citizens;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HappinessCalculatorTest {

    @Test
    void bestLandValueAndNoTaxYieldsMaximumFactor() {
        assertEquals(1.5, HappinessCalculator.factor(1.0, 0.0, 1.0, 1.0), 1e-9);
    }

    @Test
    void worstLandValueAndFullTaxBurdenYieldsMinimumFactor() {
        assertEquals(0.5, HappinessCalculator.factor(0.0, 1.0, 1.0, 1.0), 1e-9);
    }

    @Test
    void neutralInputsYieldNeutralFactor() {
        assertEquals(1.0, HappinessCalculator.factor(0.5, 0.5, 1.0, 1.0), 1e-9);
    }

    @Test
    void zeroInfluenceWeightsYieldNeutralFactor() {
        assertEquals(1.0, HappinessCalculator.factor(1.0, 0.0, 0.0, 0.0), 1e-9);
    }

    @Test
    void onlyLandValueInfluenceIgnoresTaxBurden() {
        assertEquals(1.5, HappinessCalculator.factor(1.0, 1.0, 1.0, 0.0), 1e-9);
    }

    @Test
    void resultIsAlwaysWithinBounds() {
        double factor = HappinessCalculator.factor(-5.0, 5.0, 3.0, 1.0);

        assertTrue(factor >= 0.5 && factor <= 1.5);
    }
}
