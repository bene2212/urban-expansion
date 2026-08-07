package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;

/**
 * Wird gepostet, nachdem für eine Stadt Steuern eingezogen wurden (siehe
 * {@code com.urbanexpansion.economy.TaxManager}), zusätzlich zum allgemeinen
 * {@link TreasuryChangedEvent}. Hält die drei Steuerarten separat, damit spätere Statistiken
 * (Phase 11) sie unterscheiden können statt nur die Gesamtsumme zu sehen.
 */
public final class TaxesCollectedEvent extends UrbanExpansionEvent {

    private final CityId city;
    private final long propertyTax;
    private final long incomeTax;
    private final long businessTax;

    public TaxesCollectedEvent(CityId city, long propertyTax, long incomeTax, long businessTax) {
        this.city = city;
        this.propertyTax = propertyTax;
        this.incomeTax = incomeTax;
        this.businessTax = businessTax;
    }

    public CityId city() {
        return city;
    }

    public long propertyTax() {
        return propertyTax;
    }

    public long incomeTax() {
        return incomeTax;
    }

    public long businessTax() {
        return businessTax;
    }

    public long total() {
        return propertyTax + incomeTax + businessTax;
    }
}
