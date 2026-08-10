package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        DashboardPayload original = new DashboardPayload(
                "Springfield",
                new BudgetInfo(1000L, 5000L, 3000L, 250L),
                new StatsInfo(12, 8, 4, 900L)
        );
        ByteBuf buffer = Unpooled.buffer();

        DashboardPayload.STREAM_CODEC.encode(buffer, original);
        DashboardPayload decoded = DashboardPayload.STREAM_CODEC.decode(buffer);

        assertEquals(original.cityName(), decoded.cityName());
        assertEquals(original.budget(), decoded.budget());
        assertEquals(original.stats(), decoded.stats());
    }
}
