package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TerrainImageDataTest {

    @Test
    void roundTripsThroughStreamCodec() {
        TerrainImageData original = new TerrainImageData(-5, -3, 4, 3, 2, new byte[]{
                10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120,
                (byte) 200, (byte) 210, (byte) 220, 0, 0, 0, 1, 2, 3, 4, 5, 6
        });
        ByteBuf buffer = Unpooled.buffer();

        TerrainImageData.STREAM_CODEC.encode(buffer, original);
        TerrainImageData decoded = TerrainImageData.STREAM_CODEC.decode(buffer);

        assertEquals(original.originChunkDx(), decoded.originChunkDx());
        assertEquals(original.originChunkDz(), decoded.originChunkDz());
        assertEquals(original.chunkSpanX(), decoded.chunkSpanX());
        assertEquals(original.chunkSpanZ(), decoded.chunkSpanZ());
        assertEquals(original.samplesPerChunk(), decoded.samplesPerChunk());
        assertArrayEquals(original.rgb(), decoded.rgb());
    }

    @Test
    void pixelDimensionsMultiplyChunkSpanBySamplesPerChunk() {
        TerrainImageData data = new TerrainImageData(0, 0, 5, 4, 8, new byte[0]);

        assertEquals(40, data.pixelWidth());
        assertEquals(32, data.pixelHeight());
    }
}
