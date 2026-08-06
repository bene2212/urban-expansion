package com.urbanexpansion.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CommonConfigTest {

    @Test
    void specBuildsSuccessfully() {
        assertNotNull(CommonConfig.SPEC);
    }

    @Test
    void debugLoggingDefaultsToFalse() {
        // .get()/.getAsBoolean() would throw before the spec is loaded from a file,
        // so the default is checked directly via getDefault().
        assertFalse(CommonConfig.GENERAL.debugLogging.getDefault());
    }

    @Test
    void cityDefaultsMatchStartAreaOf3x3Chunks() {
        assertEquals(500L, CommonConfig.CITY.startingCapital.getDefault());
        assertEquals(1, CommonConfig.CITY.startAreaRadiusChunks.getDefault());
    }

    @Test
    void landDefaultsArePositive() {
        assertEquals(250L, CommonConfig.LAND.chunkPrice.getDefault());
        assertEquals(64, CommonConfig.LAND.maxChunksPerCity.getDefault());
    }
}
