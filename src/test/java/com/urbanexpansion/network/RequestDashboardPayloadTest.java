package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestDashboardPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        ByteBuf buffer = Unpooled.buffer();

        RequestDashboardPayload.STREAM_CODEC.encode(buffer, RequestDashboardPayload.INSTANCE);
        RequestDashboardPayload decoded = RequestDashboardPayload.STREAM_CODEC.decode(buffer);

        assertEquals(RequestDashboardPayload.INSTANCE, decoded);
    }
}
