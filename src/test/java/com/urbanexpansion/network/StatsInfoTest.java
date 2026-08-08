package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatsInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        StatsInfo original = new StatsInfo(12, 8, 4, 900L);
        ByteBuf buffer = Unpooled.buffer();

        StatsInfo.STREAM_CODEC.encode(buffer, original);
        StatsInfo decoded = StatsInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
