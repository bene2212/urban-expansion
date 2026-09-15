package com.urbanexpansion.city;

import com.minecolonies.api.colony.IColony;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CityContextTest {

    @Test
    void acceptsMatchingCityAndColonyIdentity() {
        City city = city(7);

        CityContext context = new CityContext(city, colony(7));

        assertEquals(city.id(), context.cityId());
    }

    @Test
    void rejectsMismatchedCityAndColonyIdentity() {
        City city = city(7);

        assertThrows(IllegalArgumentException.class, () -> new CityContext(city, colony(8)));
    }

    private static City city(int colonyId) {
        return new City(
                new CityId(Level.OVERWORLD, colonyId), UUID.randomUUID(), "Teststadt",
                BlockPos.ZERO, 0L, 9, 9, 3, 0L, 0L, 0L
        );
    }

    private static IColony colony(int colonyId) {
        return (IColony) Proxy.newProxyInstance(
                CityContextTest.class.getClassLoader(),
                new Class<?>[]{IColony.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getDimension" -> Level.OVERWORLD;
                    case "getID" -> colonyId;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
