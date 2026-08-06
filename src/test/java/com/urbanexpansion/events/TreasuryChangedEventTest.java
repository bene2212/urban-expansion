package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreasuryChangedEventTest {

    @Test
    void carriesCityDeltaAndNewBalance() {
        CityId cityId = new CityId(Level.OVERWORLD, 1);

        TreasuryChangedEvent event = new TreasuryChangedEvent(cityId, -250L, 750L);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(cityId, event.city());
        assertEquals(-250L, event.delta());
        assertEquals(750L, event.newBalance());
    }
}
