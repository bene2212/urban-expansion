package com.urbanexpansion.events;

import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityFoundedEventTest {

    @Test
    void carriesTheFoundedCity() {
        City city = new City(new CityId(Level.OVERWORLD, 1), UUID.randomUUID(), "Beispielstadt", new BlockPos(0, 64, 0), 500L, 15, 15, 3, 1L, 500L, 0L);

        CityFoundedEvent event = new CityFoundedEvent(city);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(city, event.city());
    }
}
