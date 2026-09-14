package com.urbanexpansion.events;

import com.urbanexpansion.land.Plot;

/**
 * Wird gepostet, nachdem ein Spieler aktiv einen Plot gekauft hat (siehe
 * {@code com.urbanexpansion.land.PlotManager#purchase}). Wird bewusst nicht für die kostenlosen
 * Start-Plots bei Stadtgründung gepostet, das bereits durch {@link CityFoundedEvent} repräsentiert
 * ist.
 */
public final class PlotClaimedEvent extends UrbanExpansionEvent {

    private final Plot plot;

    public PlotClaimedEvent(Plot plot) {
        this.plot = plot;
    }

    public Plot plot() {
        return plot;
    }
}
