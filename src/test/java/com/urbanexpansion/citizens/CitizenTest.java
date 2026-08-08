package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CitizenTest {

    private static Citizen exampleCitizen() {
        CitizenId id = new CitizenId(new CityId(Level.OVERWORLD, 1), 7);
        return new Citizen(id, "Beispielbürger", 50L, 50L, 0L);
    }

    @Test
    void roundTripsThroughNbt() {
        Citizen original = exampleCitizen();

        Citizen loaded = Citizen.load(original.save(new CompoundTag()), null);

        assertEquals(original.id(), loaded.id());
        assertEquals(original.name(), loaded.name());
        assertEquals(original.balance(), loaded.balance());
        assertEquals(original.totalIncome(), loaded.totalIncome());
        assertEquals(original.totalExpenses(), loaded.totalExpenses());
    }

    @Test
    void recordIncomeIncreasesBalanceAndTotalIncome() {
        Citizen citizen = exampleCitizen();

        citizen.recordIncome(10L);

        assertEquals(60L, citizen.balance());
        assertEquals(60L, citizen.totalIncome());
        assertEquals(0L, citizen.totalExpenses());
    }

    @Test
    void recordExpenseDecreasesBalanceAndIncreasesTotalExpenses() {
        Citizen citizen = exampleCitizen();

        citizen.recordExpense(20L);

        assertEquals(30L, citizen.balance());
        assertEquals(50L, citizen.totalIncome());
        assertEquals(20L, citizen.totalExpenses());
    }
}
