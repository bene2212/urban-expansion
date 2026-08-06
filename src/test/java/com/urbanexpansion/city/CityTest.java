package com.urbanexpansion.city;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityTest {

    private static City exampleCity() {
        CityId id = new CityId(Level.OVERWORLD, 1);
        return new City(id, UUID.randomUUID(), "Beispielstadt", new BlockPos(100, 64, 100), 500L, 1, 12345L, 500L, 0L);
    }

    @Test
    void startAreaChunksCoversA3x3AreaForRadiusOne() {
        City city = exampleCity();

        Set<ChunkPos> chunks = city.startAreaChunks();

        assertEquals(9, chunks.size());
        ChunkPos center = new ChunkPos(city.center());
        assertTrue(chunks.contains(center));
        assertTrue(chunks.contains(new ChunkPos(center.x - 1, center.z - 1)));
        assertTrue(chunks.contains(new ChunkPos(center.x + 1, center.z + 1)));
    }

    @Test
    void roundTripsThroughNbt() {
        City original = exampleCity();

        CompoundTag tag = original.save(new CompoundTag());
        City loaded = City.load(tag, null);

        assertEquals(original.id(), loaded.id());
        assertEquals(original.owner(), loaded.owner());
        assertEquals(original.name(), loaded.name());
        assertEquals(original.center(), loaded.center());
        assertEquals(original.treasuryBalance(), loaded.treasuryBalance());
        assertEquals(original.startAreaRadiusChunks(), loaded.startAreaRadiusChunks());
        assertEquals(original.foundedAt(), loaded.foundedAt());
        assertEquals(original.totalIncome(), loaded.totalIncome());
        assertEquals(original.totalExpenses(), loaded.totalExpenses());
    }

    @Test
    void recordIncomeIncreasesBalanceAndTotalIncome() {
        City city = exampleCity();

        city.recordIncome(100L);

        assertEquals(600L, city.treasuryBalance());
        assertEquals(600L, city.totalIncome());
        assertEquals(0L, city.totalExpenses());
    }

    @Test
    void recordExpenseDecreasesBalanceAndIncreasesTotalExpenses() {
        City city = exampleCity();

        city.recordExpense(200L);

        assertEquals(300L, city.treasuryBalance());
        assertEquals(500L, city.totalIncome());
        assertEquals(200L, city.totalExpenses());
    }

    @Test
    void multipleTransactionsAccumulateCorrectly() {
        City city = exampleCity();

        city.recordIncome(300L);
        city.recordExpense(100L);
        city.recordExpense(50L);

        assertEquals(650L, city.treasuryBalance());
        assertEquals(800L, city.totalIncome());
        assertEquals(150L, city.totalExpenses());
    }
}
