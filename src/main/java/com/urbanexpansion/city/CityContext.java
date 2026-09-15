package com.urbanexpansion.city;

import com.minecolonies.api.colony.IColony;

import java.util.Objects;

/**
 * Serverautoritiver, kurzlebiger Kontext aus einer Urban-Expansion-Stadt und ihrer zugehörigen
 * MineColonies-Kolonie.
 *
 * <p>Der Kontext ist kein persistentes View-Model und kopiert keine MineColonies-Daten. Er stellt
 * lediglich sicher, dass gemeinsame Verwaltungsoberflächen und Aktionen dieselbe geprüfte
 * Zuordnung verwenden.</p>
 */
public record CityContext(City city, IColony colony) {

    public CityContext {
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(colony, "colony");

        CityId colonyCityId = new CityId(colony.getDimension(), colony.getID());
        if (!city.id().equals(colonyCityId)) {
            throw new IllegalArgumentException("Stadt und MineColonies-Kolonie gehören nicht zusammen");
        }
    }

    /**
     * Die gemeinsame Identität beider zugeordneten Objekte.
     */
    public CityId cityId() {
        return city.id();
    }
}
