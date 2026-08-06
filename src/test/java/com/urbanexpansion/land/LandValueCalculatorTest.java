package com.urbanexpansion.land;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LandValueCalculatorTest {

    private static final int WATER_WEIGHT = 20;
    private static final int FOREST_WEIGHT = 15;
    private static final int HEIGHT_WEIGHT = 15;
    private static final int DISTANCE_WEIGHT = 50;
    private static final int IDEAL_HEIGHT = 70;
    private static final int HEIGHT_TOLERANCE = 25;
    private static final int MAX_DISTANCE_CHUNKS = 20;

    private static LandValueCalculator.Score score(double waterFraction, double forestFraction, int groundHeight, double distanceBlocks) {
        return LandValueCalculator.score(waterFraction, forestFraction, groundHeight, distanceBlocks,
                WATER_WEIGHT, FOREST_WEIGHT, HEIGHT_WEIGHT, DISTANCE_WEIGHT, IDEAL_HEIGHT, HEIGHT_TOLERANCE, MAX_DISTANCE_CHUNKS);
    }

    @Test
    void bestPossibleChunkReachesFullWeightSum() {
        LandValueCalculator.Score result = score(1.0, 1.0, IDEAL_HEIGHT, 0.0);

        assertEquals(WATER_WEIGHT, result.waterPoints());
        assertEquals(FOREST_WEIGHT, result.forestPoints());
        assertEquals(HEIGHT_WEIGHT, result.heightPoints());
        assertEquals(DISTANCE_WEIGHT, result.distancePoints());
        assertEquals(WATER_WEIGHT + FOREST_WEIGHT + HEIGHT_WEIGHT + DISTANCE_WEIGHT, result.total());
    }

    @Test
    void worstPossibleChunkScoresZero() {
        LandValueCalculator.Score result = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE * 2, MAX_DISTANCE_CHUNKS * 16.0 * 2);

        assertEquals(0, result.total());
    }

    @Test
    void heightScoreDropsToZeroAtToleranceBoundary() {
        LandValueCalculator.Score atIdeal = score(0.0, 0.0, IDEAL_HEIGHT, MAX_DISTANCE_CHUNKS * 16.0);
        LandValueCalculator.Score atBoundary = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE, MAX_DISTANCE_CHUNKS * 16.0);

        assertEquals(HEIGHT_WEIGHT, atIdeal.heightPoints());
        assertEquals(0, atBoundary.heightPoints());
    }

    @Test
    void distanceScoreIsHalfAtHalfMaxDistance() {
        double halfMaxDistanceBlocks = (MAX_DISTANCE_CHUNKS * 16.0) / 2.0;

        LandValueCalculator.Score result = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE, halfMaxDistanceBlocks);

        assertEquals(DISTANCE_WEIGHT / 2, result.distancePoints());
    }
}
