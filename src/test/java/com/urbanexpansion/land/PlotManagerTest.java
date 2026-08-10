package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlotManagerTest {

    private static final CityId CITY = new CityId(Level.OVERWORLD, 1);

    private static PlotId plot(int dx, int dz) {
        return new PlotId(CITY, dx, dz);
    }

    @Test
    void startingAreaOf9x9ChunksWithPlotSize3Yields9Plots() {
        Set<PlotId> plots = PlotManager.startingAreaPlotIds(CITY, 9, 9, 3);

        assertEquals(9, plots.size());
        assertTrue(plots.contains(plot(0, 0)));
        assertTrue(plots.contains(plot(-1, -1)));
        assertTrue(plots.contains(plot(1, 1)));
        assertFalse(plots.contains(plot(2, 0)));
    }

    @Test
    void startingAreaOf15x15ChunksWithPlotSize3Yields25Plots() {
        Set<PlotId> plots = PlotManager.startingAreaPlotIds(CITY, 15, 15, 3);

        assertEquals(25, plots.size());
        assertTrue(plots.contains(plot(0, 0)));
        assertTrue(plots.contains(plot(-2, -2)));
        assertTrue(plots.contains(plot(2, 2)));
        assertFalse(plots.contains(plot(3, 0)));
    }

    @Test
    void differentStartingAreaAndPlotSizeStillProduceAConsistentGrid() {
        // plotSizeChunks=1 (Legacy-Migrationsfall, siehe City#load) -> jeder Chunk ist sein eigener Plot.
        Set<PlotId> plots = PlotManager.startingAreaPlotIds(CITY, 5, 5, 1);

        assertEquals(25, plots.size());
        assertTrue(plots.contains(plot(-2, -2)));
        assertTrue(plots.contains(plot(2, 2)));
        assertFalse(plots.contains(plot(3, 0)));
    }

    @Test
    void isAdjacentTrueForDirectNeighbours() {
        Set<PlotId> owned = Set.of(plot(0, 0));

        assertTrue(PlotManager.isAdjacent(plot(1, 0), owned));
        assertTrue(PlotManager.isAdjacent(plot(-1, 0), owned));
        assertTrue(PlotManager.isAdjacent(plot(0, 1), owned));
        assertTrue(PlotManager.isAdjacent(plot(0, -1), owned));
    }

    @Test
    void isAdjacentFalseForDiagonalOrDistantPlots() {
        Set<PlotId> owned = Set.of(plot(0, 0));

        assertFalse(PlotManager.isAdjacent(plot(1, 1), owned));
        assertFalse(PlotManager.isAdjacent(plot(5, 0), owned));
    }

    @Test
    void adjacentCandidatesReturnsAllFourNeighboursOfASingleOwnedPlot() {
        Set<PlotId> owned = Set.of(plot(0, 0));

        Set<PlotId> candidates = PlotManager.adjacentCandidates(owned);

        assertEquals(Set.of(plot(1, 0), plot(-1, 0), plot(0, 1), plot(0, -1)), candidates);
    }

    @Test
    void adjacentCandidatesExcludesAlreadyOwnedPlots() {
        Set<PlotId> owned = Set.of(plot(0, 0), plot(1, 0));

        Set<PlotId> candidates = PlotManager.adjacentCandidates(owned);

        assertFalse(candidates.contains(plot(1, 0)));
        assertFalse(candidates.contains(plot(0, 0)));
        assertTrue(candidates.contains(plot(2, 0)));
        assertTrue(candidates.contains(plot(0, 1)));
    }

    @Test
    void evaluatePurchaseSucceedsWhenAllConditionsMet() {
        PlotManager.PurchaseResult result = PlotManager.evaluatePurchase(
                plot(1, 0), Set.of(plot(0, 0)), false, 10, 500L, 250L);

        assertEquals(PlotManager.PurchaseResult.SUCCESS, result);
    }

    @Test
    void evaluatePurchaseRejectsAlreadyOwnedPlot() {
        PlotManager.PurchaseResult result = PlotManager.evaluatePurchase(
                plot(1, 0), Set.of(plot(0, 0)), true, 10, 500L, 250L);

        assertEquals(PlotManager.PurchaseResult.ALREADY_OWNED, result);
    }

    @Test
    void evaluatePurchaseRejectsNonAdjacentPlot() {
        PlotManager.PurchaseResult result = PlotManager.evaluatePurchase(
                plot(5, 5), Set.of(plot(0, 0)), false, 10, 500L, 250L);

        assertEquals(PlotManager.PurchaseResult.NOT_ADJACENT, result);
    }

    @Test
    void evaluatePurchaseRejectsWhenLimitReached() {
        PlotManager.PurchaseResult result = PlotManager.evaluatePurchase(
                plot(1, 0), Set.of(plot(0, 0)), false, 1, 500L, 250L);

        assertEquals(PlotManager.PurchaseResult.LIMIT_REACHED, result);
    }

    @Test
    void evaluatePurchaseRejectsWhenTreasuryTooLow() {
        PlotManager.PurchaseResult result = PlotManager.evaluatePurchase(
                plot(1, 0), Set.of(plot(0, 0)), false, 10, 100L, 250L);

        assertEquals(PlotManager.PurchaseResult.INSUFFICIENT_FUNDS, result);
    }

    @Test
    void evaluateSaleSucceedsForOwnedPlot() {
        assertEquals(PlotManager.SaleResult.SUCCESS, PlotManager.evaluateSale(PlotStatus.OWNED));
    }

    @Test
    void evaluateSaleRejectsStartingPlot() {
        assertEquals(PlotManager.SaleResult.CANNOT_SELL_STARTING_PLOT, PlotManager.evaluateSale(PlotStatus.STARTING_CITY));
    }

    @Test
    void evaluateSaleRejectsUnownedPlot() {
        assertEquals(PlotManager.SaleResult.NOT_OWNED, PlotManager.evaluateSale(null));
    }
}
