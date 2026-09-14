package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotsFooterInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotsFooterInfo original = new PlotsFooterInfo(152, 36, 4860L, 5);
        ByteBuf buffer = Unpooled.buffer();

        PlotsFooterInfo.STREAM_CODEC.encode(buffer, original);
        PlotsFooterInfo decoded = PlotsFooterInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
