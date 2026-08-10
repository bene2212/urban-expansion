package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.land.Plot;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotStatus;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlotClaimedEventTest {

    @Test
    void carriesTheClaimedPlot() {
        Plot plot = new Plot(new PlotId(new CityId(Level.OVERWORLD, 1), 1, 0), PlotStatus.OWNED, 250L, 40L, 1L);

        PlotClaimedEvent event = new PlotClaimedEvent(plot);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(plot, event.plot());
    }
}
