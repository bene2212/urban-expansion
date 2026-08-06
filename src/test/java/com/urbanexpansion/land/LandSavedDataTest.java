package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandSavedDataTest {

    @Test
    void roundTripsMultiplePlotsAcrossDimensions() {
        LandSavedData original = LandSavedData.create();

        CityId cityOne = new CityId(Level.OVERWORLD, 1);
        CityId cityTwo = new CityId(Level.NETHER, 2);
        LandPlot plotOne = new LandPlot(new ChunkKey(Level.OVERWORLD, new ChunkPos(0, 0)), cityOne, 1L);
        LandPlot plotTwo = new LandPlot(new ChunkKey(Level.NETHER, new ChunkPos(5, 5)), cityTwo, 2L);
        original.plots().put(plotOne.chunk(), plotOne);
        original.plots().put(plotTwo.chunk(), plotTwo);

        CompoundTag tag = original.save(new CompoundTag(), null);
        LandSavedData loaded = LandSavedData.load(tag, null);

        assertEquals(2, loaded.plots().size());
        assertTrue(loaded.plots().containsKey(plotOne.chunk()));
        assertEquals(cityTwo, loaded.plots().get(plotTwo.chunk()).owner());
    }
}
