package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Chunk↔Plot-Koordinatenumrechnung ({@link PlotManager#originChunkOf}/{@link PlotManager#chunksOf}/
 * {@link PlotManager#plotContaining}), verifiziert gegen die Vorgabe-Formel
 * (minX=townHallChunkX-7/maxX=+7 bei 15×15-Gründungsgebiet/plotSizeChunks=3).
 */
class PlotIdTest {

    @Test
    void belongsOnlyToItsEmbeddedCity() {
        CityId city = new CityId(Level.OVERWORLD, 42);
        PlotId plot = new PlotId(city, 2, -3);

        assertTrue(plot.belongsTo(city));
        assertFalse(plot.belongsTo(new CityId(Level.OVERWORLD, 43)));
    }

    private static final CityId CITY = new CityId(Level.OVERWORLD, 1);
    private static final ChunkPos TOWN_HALL_CHUNK = new ChunkPos(100, 100);

    @Test
    void townHallChunkLiesInTheCenterPlot() {
        PlotId resolved = PlotManager.plotContaining(CITY, TOWN_HALL_CHUNK, TOWN_HALL_CHUNK, 3);

        assertEquals(new PlotId(CITY, 0, 0), resolved);
    }

    @Test
    void centerPlotChunksContainTheTownHallChunkAtLocalPosition1x1() {
        PlotId center = new PlotId(CITY, 0, 0);

        ChunkPos origin = PlotManager.originChunkOf(center, TOWN_HALL_CHUNK, 3);
        assertEquals(TOWN_HALL_CHUNK.x - 1, origin.x);
        assertEquals(TOWN_HALL_CHUNK.z - 1, origin.z);

        Set<ChunkKey> chunks = PlotManager.chunksOf(center, TOWN_HALL_CHUNK, 3);
        assertEquals(9, chunks.size());
        assertTrue(chunks.contains(new ChunkKey(CITY.dimension(), TOWN_HALL_CHUNK)));
    }

    @Test
    void outermostPlotsMatchTheSpecFormulaOfPlusMinusSevenChunks() {
        // Vorgabe: minX = townHallChunkX - 7, maxX = townHallChunkX + 7 bei 15x15-Gründungsgebiet
        // (5 Plots breit à 3 Chunks, Rand-Plots liegen bei plotDx = -2 bzw. +2).
        PlotId minXPlot = new PlotId(CITY, -2, 0);
        PlotId maxXPlot = new PlotId(CITY, 2, 0);

        Set<ChunkKey> minChunks = PlotManager.chunksOf(minXPlot, TOWN_HALL_CHUNK, 3);
        Set<ChunkKey> maxChunks = PlotManager.chunksOf(maxXPlot, TOWN_HALL_CHUNK, 3);

        int minX = minChunks.stream().mapToInt(c -> c.pos().x).min().orElseThrow();
        int maxX = maxChunks.stream().mapToInt(c -> c.pos().x).max().orElseThrow();

        assertEquals(TOWN_HALL_CHUNK.x - 7, minX);
        assertEquals(TOWN_HALL_CHUNK.x + 7, maxX);
    }

    @Test
    void plotContainingRoundTripsWithChunksOfForEveryStartingAreaPlot() {
        for (PlotId plotId : PlotManager.startingAreaPlotIds(CITY, 15, 15, 3)) {
            for (ChunkKey chunk : PlotManager.chunksOf(plotId, TOWN_HALL_CHUNK, 3)) {
                assertEquals(plotId, PlotManager.plotContaining(CITY, chunk.pos(), TOWN_HALL_CHUNK, 3));
            }
        }
    }
}
