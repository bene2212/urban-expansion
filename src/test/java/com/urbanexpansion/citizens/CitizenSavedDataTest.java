package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CitizenSavedDataTest {

    @Test
    void roundTripsMultipleCitizensAcrossCities() {
        CitizenSavedData original = CitizenSavedData.create();

        CityId cityOne = new CityId(Level.OVERWORLD, 1);
        CityId cityTwo = new CityId(Level.NETHER, 2);
        Citizen citizenOne = new Citizen(new CitizenId(cityOne, 1), "Erster Bürger", 50L, 50L, 0L);
        Citizen citizenTwo = new Citizen(new CitizenId(cityTwo, 3), "Zweiter Bürger", 75L, 100L, 25L);
        original.citizens().put(citizenOne.id(), citizenOne);
        original.citizens().put(citizenTwo.id(), citizenTwo);

        CompoundTag tag = original.save(new CompoundTag(), null);
        CitizenSavedData loaded = CitizenSavedData.load(tag, null);

        assertEquals(2, loaded.citizens().size());
        assertTrue(loaded.citizens().containsKey(citizenOne.id()));
        assertEquals("Erster Bürger", loaded.citizens().get(citizenOne.id()).name());
        assertEquals(75L, loaded.citizens().get(citizenTwo.id()).balance());
    }
}
