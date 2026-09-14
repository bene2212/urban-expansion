package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotLocationInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotLocationInfo original = new PlotLocationInfo(128, 6);
        ByteBuf buffer = Unpooled.buffer();

        PlotLocationInfo.STREAM_CODEC.encode(buffer, original);
        PlotLocationInfo decoded = PlotLocationInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
