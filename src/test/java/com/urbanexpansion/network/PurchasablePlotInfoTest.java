package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PurchasablePlotInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PurchasablePlotInfo original = new PurchasablePlotInfo(-2, 3, 425L,
                new PlotFeatures("minecraft:forest", true, false, true, new LandValueBreakdown(5, 15, 3, 10, 0),
                        new PlotLocationInfo(96, 4)));
        ByteBuf buffer = Unpooled.buffer();

        PurchasablePlotInfo.STREAM_CODEC.encode(buffer, original);
        PurchasablePlotInfo decoded = PurchasablePlotInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
