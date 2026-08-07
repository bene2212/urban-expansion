package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoanTakenEventTest {

    @Test
    void carriesCityAndAmount() {
        CityId cityId = new CityId(Level.OVERWORLD, 1);

        LoanTakenEvent event = new LoanTakenEvent(cityId, 500L);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(cityId, event.city());
        assertEquals(500L, event.amount());
    }
}
