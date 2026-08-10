package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TerrainTileInfoTest {

    @Test
    void roundTripsThroughStreamCodec() {
        TerrainTileInfo original = new TerrainTileInfo(-4, 3, 0x8FBF7F);
        ByteBuf buffer = Unpooled.buffer();

        TerrainTileInfo.STREAM_CODEC.encode(buffer, original);
        TerrainTileInfo decoded = TerrainTileInfo.STREAM_CODEC.decode(buffer);

        assertEquals(original, decoded);
    }
}
