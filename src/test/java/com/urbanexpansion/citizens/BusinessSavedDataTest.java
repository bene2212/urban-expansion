package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BusinessSavedDataTest {

    @Test
    void roundTripsMultipleBusinessesAcrossCities() {
        BusinessSavedData original = BusinessSavedData.create();

        CityId cityOne = new CityId(Level.OVERWORLD, 1);
        CityId cityTwo = new CityId(Level.NETHER, 2);
        Business businessOne = new Business(new BusinessId(cityOne, new BlockPos(1, 70, 1)), 100L, 200L, 100L);
        Business businessTwo = new Business(new BusinessId(cityTwo, new BlockPos(2, 70, 2)), 50L, 60L, 10L);
        original.businesses().put(businessOne.id(), businessOne);
        original.businesses().put(businessTwo.id(), businessTwo);

        CompoundTag tag = original.save(new CompoundTag(), null);
        BusinessSavedData loaded = BusinessSavedData.load(tag, null);

        assertEquals(2, loaded.businesses().size());
        assertTrue(loaded.businesses().containsKey(businessOne.id()));
        assertEquals(50L, loaded.businesses().get(businessTwo.id()).balance());
    }
}
