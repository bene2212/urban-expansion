package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BudgetInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        BudgetInfo original = new BudgetInfo(1000L, 5000L, 3000L, 250L);
        ByteBuf buffer = Unpooled.buffer();

        BudgetInfo.STREAM_CODEC.encode(buffer, original);
        BudgetInfo decoded = BudgetInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
