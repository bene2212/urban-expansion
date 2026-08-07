package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;

/**
 * Wird gepostet, nachdem eine Stadt einen Kredit aufgenommen hat (siehe
 * {@code com.urbanexpansion.finance.LoanManager}).
 */
public final class LoanTakenEvent extends UrbanExpansionEvent {

    private final CityId city;
    private final long amount;

    public LoanTakenEvent(CityId city, long amount) {
        this.city = city;
        this.amount = amount;
    }

    public CityId city() {
        return city;
    }

    public long amount() {
        return amount;
    }
}
