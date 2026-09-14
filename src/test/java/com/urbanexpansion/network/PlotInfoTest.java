package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotInfo original = new PlotInfo(-3, 7, true, 125L,
                new PlotFeatures("minecraft:plains", false, true, false, new LandValueBreakdown(8, 0, 12, 35, 20),
                        new PlotLocationInfo(40, 2)));
        ByteBuf buffer = Unpooled.buffer();

        PlotInfo.STREAM_CODEC.encode(buffer, original);
        PlotInfo decoded = PlotInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
