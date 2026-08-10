package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotsPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotsPayload original = new PlotsPayload(
                "Springfield",
                List.of(new PlotInfo(0, 0, false, 0L), new PlotInfo(1, 0, true, 125L)),
                List.of(new PurchasablePlotInfo(2, 0, 150L), new PurchasablePlotInfo(0, -1, 200L)),
                List.of(new TerrainTileInfo(0, 0, 0x8FBF7F), new TerrainTileInfo(1, 0, 0x6B8E4E)),
                3
        );
        ByteBuf buffer = Unpooled.buffer();

        PlotsPayload.STREAM_CODEC.encode(buffer, original);
        PlotsPayload decoded = PlotsPayload.STREAM_CODEC.decode(buffer);

        assertEquals(original.cityName(), decoded.cityName());
        assertEquals(original.ownedPlots(), decoded.ownedPlots());
        assertEquals(original.purchasablePlots(), decoded.purchasablePlots());
        assertEquals(original.terrainTiles(), decoded.terrainTiles());
        assertEquals(original.plotSizeChunks(), decoded.plotSizeChunks());
    }
}
