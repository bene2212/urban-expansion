package com.urbanexpansion.economy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TaxManagerTest {

    @Test
    void zeroBaseYieldsZeroTaxes() {
        TaxManager.TaxBreakdown result = TaxManager.calculate(0L, 0, 0, 0.05, 2L, 3L);

        assertEquals(0L, result.propertyTax());
        assertEquals(0L, result.incomeTax());
        assertEquals(0L, result.businessTax());
        assertEquals(0L, result.total());
    }

    @Test
    void propertyTaxIsLandValueTimesRate() {
        TaxManager.TaxBreakdown result = TaxManager.calculate(1000L, 0, 0, 0.05, 2L, 3L);

        assertEquals(50L, result.propertyTax());
    }

    @Test
    void incomeTaxIsCitizenCountTimesRate() {
        TaxManager.TaxBreakdown result = TaxManager.calculate(0L, 10, 0, 0.05, 2L, 3L);

        assertEquals(20L, result.incomeTax());
    }

    @Test
    void businessTaxIsBuildingLevelsTimesRate() {
        TaxManager.TaxBreakdown result = TaxManager.calculate(0L, 0, 15, 0.05, 2L, 3L);

        assertEquals(45L, result.businessTax());
    }

    @Test
    void totalSumsAllThreeTaxes() {
        TaxManager.TaxBreakdown result = TaxManager.calculate(1000L, 10, 15, 0.05, 2L, 3L);

        assertEquals(50L + 20L + 45L, result.total());
    }

    @Test
    void propertyTaxRoundsToNearestCoin() {
        TaxManager.TaxBreakdown result = TaxManager.calculate(33L, 0, 0, 0.5, 2L, 3L);

        assertEquals(17L, result.propertyTax());
    }
}
