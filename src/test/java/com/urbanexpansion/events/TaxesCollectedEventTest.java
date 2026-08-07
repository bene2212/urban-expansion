package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaxesCollectedEventTest {

    @Test
    void carriesTheThreeTaxAmountsAndTheirSum() {
        CityId cityId = new CityId(Level.OVERWORLD, 1);

        TaxesCollectedEvent event = new TaxesCollectedEvent(cityId, 50L, 20L, 45L);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(cityId, event.city());
        assertEquals(50L, event.propertyTax());
        assertEquals(20L, event.incomeTax());
        assertEquals(45L, event.businessTax());
        assertEquals(115L, event.total());
    }
}
