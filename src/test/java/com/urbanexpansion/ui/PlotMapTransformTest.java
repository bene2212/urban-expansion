package com.urbanexpansion.ui;

import com.urbanexpansion.network.TerrainImageData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotMapTransformTest {

    @Test
    void minimumZoomCoversBothAxesWithoutDistortingTerrain() {
        double scale = PlotMapTransform.coverScale(335, 310, 312, 312);
        assertEquals(335.0, 312 * scale, 0.00001);
        org.junit.jupiter.api.Assertions.assertTrue(312 * scale >= 310);
        assertEquals(2.0, PlotMapTransform.coverScale(300, 400, 600, 200));
    }

    @Test
    void emptyTerrainDoesNotProduceInfiniteZoom() {
        assertEquals(1.0, PlotMapTransform.coverScale(335, 310, 0, 0));
    }

    @Test
    void townHallPositionIsMeasuredFromTerrainOrigin() {
        TerrainImageData terrain = new TerrainImageData(-13, -11, 30, 25, 16, new byte[0]);

        PlotMapTransform.Point position = PlotMapTransform.townHallPosition(terrain, 8);

        assertEquals(104, position.x());
        assertEquals(88, position.y());
    }

    @Test
    void threeByThreePlotStartsOneChunkBeforeTownHall() {
        PlotMapTransform.Point townHall = new PlotMapTransform.Point(104, 88);

        PlotMapTransform.Point start = PlotMapTransform.plotPosition(townHall, 0, 0, 3, 8);
        PlotMapTransform.Point east = PlotMapTransform.plotPosition(townHall, 1, 0, 3, 8);
        PlotMapTransform.Point south = PlotMapTransform.plotPosition(townHall, 0, 1, 3, 8);

        assertEquals(96, start.x());
        assertEquals(80, start.y());
        assertEquals(120, east.x());
        assertEquals(80, east.y());
        assertEquals(96, south.x());
        assertEquals(104, south.y());
    }

    @Test
    void plotStepMatchesExactlyThreeChunkWidths() {
        assertEquals(24, PlotMapTransform.plotStep(3, 8));
    }
}
