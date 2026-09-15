package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlotStructureGuardTest {

    private static final CityId CITY = new CityId(Level.OVERWORLD, 1);

    @Test
    void plotBoundsCoverEveryBlockOfAllChunks() {
        PlotStructureGuard.PlotBounds bounds = bounds();

        assertTrue(bounds.contains(new BlockPos(-16, 0, -32)));
        assertTrue(bounds.contains(new BlockPos(31, 255, 15)));
        assertFalse(bounds.contains(new BlockPos(32, 0, 0)));
    }

    @Test
    void buildingCornersIntersectWhenStructureOnlyPartlyEntersPlot() {
        assertTrue(bounds().intersects(new BlockPos(20, 50, 10), new BlockPos(40, 80, 30)));
    }

    @Test
    void workOrderTouchingOutsideEdgeDoesNotIntersect() {
        assertFalse(bounds().intersects(new AABB(32, 0, 0, 40, 100, 8)));
    }

    private static PlotStructureGuard.PlotBounds bounds() {
        return PlotStructureGuard.PlotBounds.of(Set.of(
                new ChunkKey(Level.OVERWORLD, new ChunkPos(-1, -2)),
                new ChunkKey(Level.OVERWORLD, new ChunkPos(1, 0)),
                new ChunkKey(Level.OVERWORLD, ChunkPos.ZERO)
        ));
    }
}
