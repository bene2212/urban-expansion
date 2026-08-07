package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoanRepaidEventTest {

    @Test
    void carriesCityAmountAndRemainingBalance() {
        CityId cityId = new CityId(Level.OVERWORLD, 1);

        LoanRepaidEvent event = new LoanRepaidEvent(cityId, 200L, 300L);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(cityId, event.city());
        assertEquals(200L, event.amount());
        assertEquals(300L, event.remainingBalance());
    }
}
