package com.urbanexpansion.finance;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoanTest {

    @Test
    void roundTripsThroughNbt() {
        Loan original = new Loan(new CityId(Level.OVERWORLD, 1), 500L, 420L, 12345L);

        Loan loaded = Loan.load(original.save(new CompoundTag()), null);

        assertEquals(original.cityId(), loaded.cityId());
        assertEquals(original.principal(), loaded.principal());
        assertEquals(original.outstandingBalance(), loaded.outstandingBalance());
        assertEquals(original.takenAt(), loaded.takenAt());
    }

    @Test
    void outstandingBalanceIsMutable() {
        Loan loan = new Loan(new CityId(Level.OVERWORLD, 1), 500L, 500L, 1L);

        loan.setOutstandingBalance(300L);

        assertEquals(500L, loan.principal());
        assertEquals(300L, loan.outstandingBalance());
    }
}
