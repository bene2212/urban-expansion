package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BusinessTest {

    private static Business exampleBusiness() {
        BusinessId id = new BusinessId(new CityId(Level.OVERWORLD, 1), new BlockPos(10, 70, -5));
        return new Business(id, 100L, 200L, 100L);
    }

    @Test
    void roundTripsThroughNbt() {
        Business original = exampleBusiness();

        Business loaded = Business.load(original.save(new CompoundTag()), null);

        assertEquals(original.id(), loaded.id());
        assertEquals(original.balance(), loaded.balance());
        assertEquals(original.totalRevenue(), loaded.totalRevenue());
        assertEquals(original.totalWagesPaid(), loaded.totalWagesPaid());
    }

    @Test
    void recordRevenueIncreasesBalanceAndTotalRevenue() {
        Business business = exampleBusiness();

        business.recordRevenue(50L);

        assertEquals(150L, business.balance());
        assertEquals(250L, business.totalRevenue());
        assertEquals(100L, business.totalWagesPaid());
    }

    @Test
    void payWagesDecreasesBalanceAndIncreasesTotalWagesPaid() {
        Business business = exampleBusiness();

        business.payWages(30L);

        assertEquals(70L, business.balance());
        assertEquals(200L, business.totalRevenue());
        assertEquals(130L, business.totalWagesPaid());
    }
}
