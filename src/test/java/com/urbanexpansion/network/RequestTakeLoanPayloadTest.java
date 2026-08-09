package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestTakeLoanPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        RequestTakeLoanPayload original = new RequestTakeLoanPayload(1500L);
        ByteBuf buffer = Unpooled.buffer();

        RequestTakeLoanPayload.STREAM_CODEC.encode(buffer, original);
        RequestTakeLoanPayload decoded = RequestTakeLoanPayload.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
