package com.urbanexpansion.events;

import com.urbanexpansion.city.City;

/**
 * Wird gepostet, nachdem eine neue Stadt gegründet wurde (siehe
 * {@code com.urbanexpansion.city.ColonyLifecycleListener}). Andere Module können darauf reagieren,
 * ohne das {@code city}-Modul direkt zu referenzieren.
 */
public final class CityFoundedEvent extends UrbanExpansionEvent {

    private final City city;

    public CityFoundedEvent(City city) {
        this.city = city;
    }

    public City city() {
        return city;
    }
}
