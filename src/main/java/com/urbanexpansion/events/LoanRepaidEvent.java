package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;

/**
 * Wird gepostet, nachdem eine Stadt eine Rückzahlung auf ihren Kredit geleistet hat (siehe
 * {@code com.urbanexpansion.finance.LoanManager}). {@code remainingBalance} ist 0, wenn der Kredit
 * damit vollständig getilgt wurde.
 */
public final class LoanRepaidEvent extends UrbanExpansionEvent {

    private final CityId city;
    private final long amount;
    private final long remainingBalance;

    public LoanRepaidEvent(CityId city, long amount, long remainingBalance) {
        this.city = city;
        this.amount = amount;
        this.remainingBalance = remainingBalance;
    }

    public CityId city() {
        return city;
    }

    public long amount() {
        return amount;
    }

    public long remainingBalance() {
        return remainingBalance;
    }
}
