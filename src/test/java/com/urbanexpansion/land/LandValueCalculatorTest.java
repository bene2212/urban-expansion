package com.urbanexpansion.land;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LandValueCalculatorTest {

    private static final int WATER_WEIGHT = 20;
    private static final int FOREST_WEIGHT = 15;
    private static final int HEIGHT_WEIGHT = 15;
    private static final int DISTANCE_WEIGHT = 50;
    private static final int ROAD_WEIGHT = 20;
    private static final int IDEAL_HEIGHT = 70;
    private static final int HEIGHT_TOLERANCE = 25;
    private static final int MAX_DISTANCE_CHUNKS = 20;

    private static LandValueCalculator.Score score(double waterFraction, double forestFraction, int groundHeight, double distanceBlocks, boolean hasRoad) {
        return LandValueCalculator.score(waterFraction, forestFraction, groundHeight, distanceBlocks, hasRoad,
                WATER_WEIGHT, FOREST_WEIGHT, HEIGHT_WEIGHT, DISTANCE_WEIGHT, ROAD_WEIGHT, IDEAL_HEIGHT, HEIGHT_TOLERANCE, MAX_DISTANCE_CHUNKS);
    }

    @Test
    void bestPossibleChunkReachesFullWeightSum() {
        LandValueCalculator.Score result = score(1.0, 1.0, IDEAL_HEIGHT, 0.0, true);

        assertEquals(WATER_WEIGHT, result.waterPoints());
        assertEquals(FOREST_WEIGHT, result.forestPoints());
        assertEquals(HEIGHT_WEIGHT, result.heightPoints());
        assertEquals(DISTANCE_WEIGHT, result.distancePoints());
        assertEquals(ROAD_WEIGHT, result.roadPoints());
        assertEquals(WATER_WEIGHT + FOREST_WEIGHT + HEIGHT_WEIGHT + DISTANCE_WEIGHT + ROAD_WEIGHT, result.total());
    }

    @Test
    void worstPossibleChunkScoresZero() {
        LandValueCalculator.Score result = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE * 2, MAX_DISTANCE_CHUNKS * 16.0 * 2, false);

        assertEquals(0, result.total());
    }

    @Test
    void heightScoreDropsToZeroAtToleranceBoundary() {
        LandValueCalculator.Score atIdeal = score(0.0, 0.0, IDEAL_HEIGHT, MAX_DISTANCE_CHUNKS * 16.0, false);
        LandValueCalculator.Score atBoundary = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE, MAX_DISTANCE_CHUNKS * 16.0, false);

        assertEquals(HEIGHT_WEIGHT, atIdeal.heightPoints());
        assertEquals(0, atBoundary.heightPoints());
    }

    @Test
    void distanceScoreIsHalfAtHalfMaxDistance() {
        double halfMaxDistanceBlocks = (MAX_DISTANCE_CHUNKS * 16.0) / 2.0;

        LandValueCalculator.Score result = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE, halfMaxDistanceBlocks, false);

        assertEquals(DISTANCE_WEIGHT / 2, result.distancePoints());
    }

    @Test
    void roadAccessGrantsFullRoadWeight() {
        LandValueCalculator.Score withRoad = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE, MAX_DISTANCE_CHUNKS * 16.0, true);
        LandValueCalculator.Score withoutRoad = score(0.0, 0.0, IDEAL_HEIGHT + HEIGHT_TOLERANCE, MAX_DISTANCE_CHUNKS * 16.0, false);

        assertEquals(ROAD_WEIGHT, withRoad.roadPoints());
        assertEquals(0, withoutRoad.roadPoints());
    }

    @Test
    void plusSumsEachFactorIndependently() {
        LandValueCalculator.Score a = new LandValueCalculator.Score(1, 2, 3, 4, 5);
        LandValueCalculator.Score b = new LandValueCalculator.Score(10, 20, 30, 40, 50);

        LandValueCalculator.Score sum = a.plus(b);

        assertEquals(11, sum.waterPoints());
        assertEquals(22, sum.forestPoints());
        assertEquals(33, sum.heightPoints());
        assertEquals(44, sum.distancePoints());
        assertEquals(55, sum.roadPoints());
    }
}
