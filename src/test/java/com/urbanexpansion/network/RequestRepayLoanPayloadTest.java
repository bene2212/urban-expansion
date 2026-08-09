package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestRepayLoanPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        RequestRepayLoanPayload original = new RequestRepayLoanPayload(750L);
        ByteBuf buffer = Unpooled.buffer();

        RequestRepayLoanPayload.STREAM_CODEC.encode(buffer, original);
        RequestRepayLoanPayload decoded = RequestRepayLoanPayload.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
