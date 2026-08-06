package com.urbanexpansion.events;

import net.neoforged.bus.api.Event;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UrbanExpansionEventTest {

    @Test
    void modReadyEventIsAnUrbanExpansionEvent() {
        ModReadyEvent event = new ModReadyEvent();

        assertTrue(event instanceof UrbanExpansionEvent);
        assertTrue(event instanceof Event);
    }
}
