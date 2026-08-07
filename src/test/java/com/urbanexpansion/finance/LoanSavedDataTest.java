package com.urbanexpansion.finance;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoanSavedDataTest {

    @Test
    void roundTripsMultipleLoansAcrossDimensions() {
        LoanSavedData original = LoanSavedData.create();

        CityId cityOne = new CityId(Level.OVERWORLD, 1);
        CityId cityTwo = new CityId(Level.NETHER, 2);
        Loan loanOne = new Loan(cityOne, 500L, 400L, 1L);
        Loan loanTwo = new Loan(cityTwo, 1000L, 1000L, 2L);
        original.loans().put(loanOne.cityId(), loanOne);
        original.loans().put(loanTwo.cityId(), loanTwo);

        CompoundTag tag = original.save(new CompoundTag(), null);
        LoanSavedData loaded = LoanSavedData.load(tag, null);

        assertEquals(2, loaded.loans().size());
        assertTrue(loaded.loans().containsKey(cityOne));
        assertEquals(400L, loaded.loans().get(cityOne).outstandingBalance());
        assertEquals(1000L, loaded.loans().get(cityTwo).outstandingBalance());
    }
}
