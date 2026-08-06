package com.urbanexpansion.events;

import com.urbanexpansion.land.LandPlot;

/**
 * Wird gepostet, nachdem ein Spieler aktiv ein Grundstück gekauft hat (siehe
 * {@code com.urbanexpansion.land.LandCommand}). Wird bewusst nicht für das kostenlose Startgebiet
 * bei Stadtgründung gepostet, das bereits durch {@link CityFoundedEvent} repräsentiert ist.
 */
public final class LandClaimedEvent extends UrbanExpansionEvent {

    private final LandPlot plot;

    public LandClaimedEvent(LandPlot plot) {
        this.plot = plot;
    }

    public LandPlot plot() {
        return plot;
    }
}
