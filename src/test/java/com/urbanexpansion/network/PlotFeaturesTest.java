package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotFeaturesTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotFeatures original = new PlotFeatures("minecraft:sunflower_plains", false, true, false,
                new LandValueBreakdown(8, 0, 12, 35, 20), new PlotLocationInfo(64, 3));
        ByteBuf buffer = Unpooled.buffer();

        PlotFeatures.STREAM_CODEC.encode(buffer, original);
        PlotFeatures decoded = PlotFeatures.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
