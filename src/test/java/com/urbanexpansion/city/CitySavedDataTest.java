package com.urbanexpansion.city;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CitySavedDataTest {

    @Test
    void roundTripsMultipleCitiesAcrossDimensions() {
        CitySavedData original = CitySavedData.create();

        City overworldCity = new City(new CityId(Level.OVERWORLD, 1), UUID.randomUUID(), "Erste Stadt", new BlockPos(0, 64, 0), 500L, 15, 15, 3, 1L, 500L, 0L);
        City netherCity = new City(new CityId(Level.NETHER, 1), UUID.randomUUID(), "Zweite Stadt", new BlockPos(10, 64, -10), 750L, 15, 15, 3, 2L, 750L, 0L);
        original.cities().put(overworldCity.id(), overworldCity);
        original.cities().put(netherCity.id(), netherCity);

        CompoundTag tag = original.save(new CompoundTag(), null);
        CitySavedData loaded = CitySavedData.load(tag, null);

        assertEquals(2, loaded.cities().size());
        assertTrue(loaded.cities().containsKey(overworldCity.id()));
        assertEquals("Erste Stadt", loaded.cities().get(overworldCity.id()).name());
        assertEquals(750L, loaded.cities().get(netherCity.id()).treasuryBalance());
    }
}
