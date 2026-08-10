package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestPlotSalePayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        RequestPlotSalePayload original = new RequestPlotSalePayload(-2, 5);
        ByteBuf buffer = Unpooled.buffer();

        RequestPlotSalePayload.STREAM_CODEC.encode(buffer, original);
        RequestPlotSalePayload decoded = RequestPlotSalePayload.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
