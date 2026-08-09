package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequestLandPurchasePayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        RequestLandPurchasePayload original = new RequestLandPurchasePayload(-3, 4);
        ByteBuf buffer = Unpooled.buffer();

        RequestLandPurchasePayload.STREAM_CODEC.encode(buffer, original);
        RequestLandPurchasePayload decoded = RequestLandPurchasePayload.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
