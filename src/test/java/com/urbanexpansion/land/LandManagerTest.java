package com.urbanexpansion.land;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LandManagerTest {

    private static ChunkKey chunk(int x, int z) {
        return new ChunkKey(Level.OVERWORLD, new ChunkPos(x, z));
    }

    @Test
    void isAdjacentTrueForDirectNeighbours() {
        Set<ChunkKey> owned = Set.of(chunk(0, 0));

        assertTrue(LandManager.isAdjacent(chunk(1, 0), owned));
        assertTrue(LandManager.isAdjacent(chunk(-1, 0), owned));
        assertTrue(LandManager.isAdjacent(chunk(0, 1), owned));
        assertTrue(LandManager.isAdjacent(chunk(0, -1), owned));
    }

    @Test
    void isAdjacentFalseForDiagonalOrDistantChunks() {
        Set<ChunkKey> owned = Set.of(chunk(0, 0));

        assertFalse(LandManager.isAdjacent(chunk(1, 1), owned));
        assertFalse(LandManager.isAdjacent(chunk(5, 0), owned));
    }

    @Test
    void adjacentCandidatesReturnsAllFourNeighboursOfASingleOwnedChunk() {
        Set<ChunkKey> owned = Set.of(chunk(0, 0));

        Set<ChunkKey> candidates = LandManager.adjacentCandidates(owned);

        assertEquals(Set.of(chunk(1, 0), chunk(-1, 0), chunk(0, 1), chunk(0, -1)), candidates);
    }

    @Test
    void adjacentCandidatesExcludesAlreadyOwnedChunks() {
        Set<ChunkKey> owned = Set.of(chunk(0, 0), chunk(1, 0));

        Set<ChunkKey> candidates = LandManager.adjacentCandidates(owned);

        assertFalse(candidates.contains(chunk(1, 0)));
        assertFalse(candidates.contains(chunk(0, 0)));
        assertTrue(candidates.contains(chunk(2, 0)));
        assertTrue(candidates.contains(chunk(0, 1)));
    }

    @Test
    void evaluatePurchaseSucceedsWhenAllConditionsMet() {
        LandManager.PurchaseResult result = LandManager.evaluatePurchase(
                chunk(1, 0), Set.of(chunk(0, 0)), false, 10, 500L, 250L);

        assertEquals(LandManager.PurchaseResult.SUCCESS, result);
    }

    @Test
    void evaluatePurchaseRejectsAlreadyOwnedChunk() {
        LandManager.PurchaseResult result = LandManager.evaluatePurchase(
                chunk(1, 0), Set.of(chunk(0, 0)), true, 10, 500L, 250L);

        assertEquals(LandManager.PurchaseResult.ALREADY_OWNED, result);
    }

    @Test
    void evaluatePurchaseRejectsNonAdjacentChunk() {
        LandManager.PurchaseResult result = LandManager.evaluatePurchase(
                chunk(5, 5), Set.of(chunk(0, 0)), false, 10, 500L, 250L);

        assertEquals(LandManager.PurchaseResult.NOT_ADJACENT, result);
    }

    @Test
    void evaluatePurchaseRejectsWhenLimitReached() {
        LandManager.PurchaseResult result = LandManager.evaluatePurchase(
                chunk(1, 0), Set.of(chunk(0, 0)), false, 1, 500L, 250L);

        assertEquals(LandManager.PurchaseResult.LIMIT_REACHED, result);
    }

    @Test
    void evaluatePurchaseRejectsWhenTreasuryTooLow() {
        LandManager.PurchaseResult result = LandManager.evaluatePurchase(
                chunk(1, 0), Set.of(chunk(0, 0)), false, 10, 100L, 250L);

        assertEquals(LandManager.PurchaseResult.INSUFFICIENT_FUNDS, result);
    }
}
