package com.urbanexpansion.ui;

import com.urbanexpansion.network.TerrainImageData;

/**
 * Gemeinsame, reine Koordinatenumrechnung für die Grundstückskarte.
 *
 * <p>Terrain-Textur, Chunkraster und 3×3-Plot-Overlay verwenden alle dieselben Content-
 * Koordinaten. Der Terrain-Ausschnitt beginnt immer bei {@code (0,0)}; der Rathaus-Chunk liegt
 * darin bei {@link #townHallPosition(TerrainImageData, int)}. Diese Trennung verhindert den
 * früheren Fehler, bei dem die Textur zusätzlich um den Rathaus-Offset verschoben wurde.</p>
 */
final class PlotMapTransform {

    private PlotMapTransform() {
    }

    /** Uniform scale needed to cover a viewport without exposing the world behind the book. */
    static double coverScale(int viewportWidth, int viewportHeight, int terrainWidth, int terrainHeight) {
        if (terrainWidth <= 0 || terrainHeight <= 0) {
            return 1.0;
        }
        return Math.max(viewportWidth / (double) terrainWidth, viewportHeight / (double) terrainHeight);
    }

    record Point(int x, int y) {
    }

    static Point townHallPosition(TerrainImageData terrain, int chunkPixelSize) {
        return new Point(-terrain.originChunkDx() * chunkPixelSize,
                -terrain.originChunkDz() * chunkPixelSize);
    }

    static int plotStep(int plotSizeChunks, int chunkPixelSize) {
        return plotSizeChunks * chunkPixelSize;
    }

    /** Linke obere Ecke des Plotrasters. Ein 3×3-Plot mit Koordinate (0,0) beginnt einen Chunk
     * westlich/nördlich des Rathaus-Chunks, genau wie {@code PlotManager.originChunkOf}. */
    static Point plotGridOrigin(Point townHallPosition, int plotSizeChunks, int chunkPixelSize) {
        int half = plotSizeChunks / 2;
        return new Point(townHallPosition.x() - half * chunkPixelSize,
                townHallPosition.y() - half * chunkPixelSize);
    }

    /** Linke obere Ecke eines vollständigen Plots ohne dekorativen Zwischenraum. */
    static Point plotPosition(Point townHallPosition, int plotDx, int plotDz,
                              int plotSizeChunks, int chunkPixelSize) {
        Point origin = plotGridOrigin(townHallPosition, plotSizeChunks, chunkPixelSize);
        int step = plotStep(plotSizeChunks, chunkPixelSize);
        return new Point(origin.x() + plotDx * step, origin.y() + plotDz * step);
    }
}
