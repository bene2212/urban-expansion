package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotsMapDataTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotsMapData original = new PlotsMapData(
                List.of(new UnavailablePlotInfo(1, -1), new UnavailablePlotInfo(2, 0)),
                new TerrainImageData(-2, -1, 1, 1, 2, new byte[]{(byte) 0x8F, (byte) 0xBF, (byte) 0x7F, 10, 20, 30, 40, 50, 60, 70, 80, 90}),
                3
        );
        ByteBuf buffer = Unpooled.buffer();

        PlotsMapData.STREAM_CODEC.encode(buffer, original);
        PlotsMapData decoded = PlotsMapData.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
