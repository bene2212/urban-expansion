package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LandValueBreakdownTest {

    @Test
    void roundTripsThroughStreamCodec() {
        LandValueBreakdown original = new LandValueBreakdown(8, 0, 12, 35, 20);
        ByteBuf buffer = Unpooled.buffer();

        LandValueBreakdown.STREAM_CODEC.encode(buffer, original);
        LandValueBreakdown decoded = LandValueBreakdown.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }

    @Test
    void totalSumsAllFactors() {
        LandValueBreakdown breakdown = new LandValueBreakdown(8, 0, 12, 35, 20);

        assertEquals(75, breakdown.total());
    }
}
