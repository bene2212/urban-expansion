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
        return new City(id, UUID.randomUUID(), "Beispielstadt", new BlockPos(100, 64, 100), 500L, 15, 15, 3, 12345L, 500L, 0L);
    }

    @Test
    void startAreaChunksCoversA15x15AreaByDefault() {
        City city = exampleCity();

        Set<ChunkPos> chunks = city.startAreaChunks();

        assertEquals(225, chunks.size());
        ChunkPos center = new ChunkPos(city.center());
        assertTrue(chunks.contains(center));
        assertTrue(chunks.contains(new ChunkPos(center.x - 7, center.z - 7)));
        assertTrue(chunks.contains(new ChunkPos(center.x + 7, center.z + 7)));
        assertTrue(!chunks.contains(new ChunkPos(center.x + 8, center.z)));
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
        assertEquals(original.startingAreaWidthChunks(), loaded.startingAreaWidthChunks());
        assertEquals(original.startingAreaHeightChunks(), loaded.startingAreaHeightChunks());
        assertEquals(original.plotSizeChunks(), loaded.plotSizeChunks());
        assertEquals(original.foundedAt(), loaded.foundedAt());
        assertEquals(original.totalIncome(), loaded.totalIncome());
        assertEquals(original.totalExpenses(), loaded.totalExpenses());
    }

    @Test
    void updatedMineColoniesNameRoundTripsThroughNbt() {
        City city = exampleCity();
        city.setName("Neuer Koloniename");

        City loaded = City.load(city.save(new CompoundTag()), null);

        assertEquals("Neuer Koloniename", loaded.name());
    }

    @Test
    void loadFallsBackToLegacyRadiusWhenNewFieldsAreMissing() {
        CompoundTag tag = new CompoundTag();
        tag.put("id", new CityId(Level.OVERWORLD, 1).save(new CompoundTag()));
        tag.putUUID("owner", UUID.randomUUID());
        tag.putString("name", "Alte Stadt");
        tag.putLong("center", new BlockPos(0, 64, 0).asLong());
        tag.putLong("treasury", 500L);
        tag.putInt("startAreaRadiusChunks", 2);
        tag.putLong("foundedAt", 1L);
        tag.putLong("totalIncome", 500L);
        tag.putLong("totalExpenses", 0L);

        City loaded = City.load(tag, null);

        assertEquals(5, loaded.startingAreaWidthChunks());
        assertEquals(5, loaded.startingAreaHeightChunks());
        assertEquals(1, loaded.plotSizeChunks());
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
