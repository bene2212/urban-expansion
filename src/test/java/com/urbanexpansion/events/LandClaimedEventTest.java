package com.urbanexpansion.events;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandPlot;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandClaimedEventTest {

    @Test
    void carriesTheClaimedPlot() {
        LandPlot plot = new LandPlot(new ChunkKey(Level.OVERWORLD, new ChunkPos(1, 1)), new CityId(Level.OVERWORLD, 1), 1L);

        LandClaimedEvent event = new LandClaimedEvent(plot);

        assertTrue(event instanceof UrbanExpansionEvent);
        assertEquals(plot, event.plot());
    }
}
