package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnavailablePlotInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        UnavailablePlotInfo original = new UnavailablePlotInfo(-4, 2);
        ByteBuf buffer = Unpooled.buffer();

        UnavailablePlotInfo.STREAM_CODEC.encode(buffer, original);
        UnavailablePlotInfo decoded = UnavailablePlotInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
