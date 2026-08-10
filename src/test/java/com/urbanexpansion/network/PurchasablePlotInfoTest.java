package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PurchasablePlotInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PurchasablePlotInfo original = new PurchasablePlotInfo(-2, 3, 425L);
        ByteBuf buffer = Unpooled.buffer();

        PurchasablePlotInfo.STREAM_CODEC.encode(buffer, original);
        PurchasablePlotInfo decoded = PurchasablePlotInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
