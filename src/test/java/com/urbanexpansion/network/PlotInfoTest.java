package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotInfo original = new PlotInfo(-3, 7, true, 125L);
        ByteBuf buffer = Unpooled.buffer();

        PlotInfo.STREAM_CODEC.encode(buffer, original);
        PlotInfo decoded = PlotInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
