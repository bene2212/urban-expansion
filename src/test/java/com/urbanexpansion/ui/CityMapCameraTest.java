package com.urbanexpansion.ui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CityMapCameraTest {
    private double[] project(CityMapCamera c, double x, double y, double z) {
        double dx = x - c.x, dy = y - c.y, dz = z - c.z;
        return new double[]{c.width / 2.0 + c.zoom * (Math.cos(c.rotation) * dx - Math.sin(c.rotation) * dz),
                c.height / 2.0 + c.zoom * (Math.sin(c.pitch) * (Math.sin(c.rotation) * dx + Math.cos(c.rotation) * dz) - Math.cos(c.pitch) * dy)};
    }

    @Test void draggingMovesWorldByTheMouseDeltaAtDifferentRotations() {
        for (double angle : new double[]{0, Math.PI / 4, Math.PI / 2, -Math.PI / 3}) {
            CityMapCamera c = new CityMapCamera(); c.rotation = angle;
            double[] before = project(c, 10, 0, 20);
            c.pan(31, -19);
            double[] after = project(c, 10, 0, 20);
            assertEquals(31, after[0] - before[0], 1e-7);
            assertEquals(-19, after[1] - before[1], 1e-7);
        }
    }

    @Test void cursorAnchoredZoomKeepsThePointUnderTheCursor() {
        CityMapCamera c = new CityMapCamera();
        double[] cursor = project(c, 11, c.y, 17);
        c.scroll(3, cursor[0], cursor[1]);
        double[] after = project(c, 11, c.y, 17);
        assertArrayEquals(cursor, after, 1e-7);
        c.scroll(10000, cursor[0], cursor[1]); assertEquals(c.maxZoom, c.zoom);
        c.scroll(-10000, cursor[0], cursor[1]); assertEquals(c.minZoom, c.zoom);
    }

    @Test void fitContainsEveryCityCornerAndResizeDoesNotResetUserZoom() {
        CityMapCamera c = new CityMapCamera();
        c.bounds = new CityMapCamera.Bounds(-160, 32, -80, 240, 180, 130);
        c.fitCityToView();
        for (double x : new double[]{-160, 240}) for (double y : new double[]{32, 180}) for (double z : new double[]{-80, 130}) {
            double[] p = project(c, x, y, z);
            assertTrue(p[0] >= 0 && p[0] <= c.width);
            assertTrue(p[1] >= 0 && p[1] <= c.height);
        }
        double oldZoom = c.zoom, oldX = c.x;
        c.viewport(900, 700);
        assertEquals(oldZoom, c.zoom); assertEquals(oldX, c.x);
    }
}
