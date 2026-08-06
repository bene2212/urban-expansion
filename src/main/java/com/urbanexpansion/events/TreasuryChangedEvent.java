package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;

/**
 * Wird gepostet, nachdem sich die Stadtkasse einer Stadt geändert hat (siehe
 * {@code com.urbanexpansion.economy.EconomyManager}). Ein Event für beide Richtungen: {@code delta}
 * ist positiv bei einer Einnahme, negativ bei einer Ausgabe.
 */
public final class TreasuryChangedEvent extends UrbanExpansionEvent {

    private final CityId city;
    private final long delta;
    private final long newBalance;

    public TreasuryChangedEvent(CityId city, long delta, long newBalance) {
        this.city = city;
        this.delta = delta;
        this.newBalance = newBalance;
    }

    public CityId city() {
        return city;
    }

    public long delta() {
        return delta;
    }

    public long newBalance() {
        return newBalance;
    }
}
