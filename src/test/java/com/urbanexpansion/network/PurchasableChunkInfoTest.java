package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PurchasableChunkInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PurchasableChunkInfo original = new PurchasableChunkInfo(-2, 3, 425L);
        ByteBuf buffer = Unpooled.buffer();

        PurchasableChunkInfo.STREAM_CODEC.encode(buffer, original);
        PurchasableChunkInfo decoded = PurchasableChunkInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
