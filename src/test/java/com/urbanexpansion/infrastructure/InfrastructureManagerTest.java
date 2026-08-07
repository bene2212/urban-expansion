package com.urbanexpansion.infrastructure;

import com.urbanexpansion.land.ChunkKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InfrastructureManagerTest {

    private static ChunkKey chunk(int x, int z) {
        return new ChunkKey(Level.OVERWORLD, new ChunkPos(x, z));
    }

    @Test
    void townHallChunkIsAlwaysConnectedEvenWithoutItsOwnRoad() {
        ChunkKey townHall = chunk(0, 0);
        Set<ChunkKey> owned = Set.of(townHall);
        Set<ChunkKey> roads = Set.of();

        Set<ChunkKey> connected = InfrastructureManager.connectedChunks(townHall, owned, roads);

        assertTrue(connected.contains(townHall));
    }

    @Test
    void roadChunkWithoutConnectionToTownHallStaysUnconnected() {
        ChunkKey townHall = chunk(0, 0);
        ChunkKey isolated = chunk(5, 5);
        Set<ChunkKey> owned = Set.of(townHall, isolated);
        Set<ChunkKey> roads = Set.of(isolated);

        Set<ChunkKey> connected = InfrastructureManager.connectedChunks(townHall, owned, roads);

        assertFalse(connected.contains(isolated));
    }

    @Test
    void continuousRoadChainConnectsAllChunks() {
        ChunkKey townHall = chunk(0, 0);
        ChunkKey step1 = chunk(1, 0);
        ChunkKey step2 = chunk(2, 0);
        Set<ChunkKey> owned = Set.of(townHall, step1, step2);
        Set<ChunkKey> roads = Set.of(step1, step2);

        Set<ChunkKey> connected = InfrastructureManager.connectedChunks(townHall, owned, roads);

        assertEquals(Set.of(townHall, step1, step2), connected);
    }

    @Test
    void chunkNotOwnedByCityIsNeverIncludedEvenWithARoad() {
        ChunkKey townHall = chunk(0, 0);
        ChunkKey foreignRoad = chunk(1, 0);
        Set<ChunkKey> owned = Set.of(townHall);
        Set<ChunkKey> roads = Set.of(foreignRoad);

        Set<ChunkKey> connected = InfrastructureManager.connectedChunks(townHall, owned, roads);

        assertFalse(connected.contains(foreignRoad));
        assertEquals(Set.of(townHall), connected);
    }
}
