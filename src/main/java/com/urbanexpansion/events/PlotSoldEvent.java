package com.urbanexpansion.events;

import com.urbanexpansion.land.Plot;

/**
 * Wird gepostet, nachdem ein Spieler aktiv einen zuvor gekauften Plot verkauft hat (siehe
 * {@code com.urbanexpansion.land.PlotManager#sell}). Start-Plots ({@code PlotStatus.STARTING_CITY})
 * sind nicht verkäuflich, lösen dieses Event also nie aus. {@code refund} ist die tatsächlich
 * gezahlte Rückerstattung ({@code config: land.sellRefundShare} des ursprünglichen Kaufpreises).
 */
public final class PlotSoldEvent extends UrbanExpansionEvent {

    private final Plot plot;
    private final long refund;

    public PlotSoldEvent(Plot plot, long refund) {
        this.plot = plot;
        this.refund = refund;
    }

    public Plot plot() {
        return plot;
    }

    public long refund() {
        return refund;
    }
}
