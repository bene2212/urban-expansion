package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        DashboardPayload original = new DashboardPayload(
                "Springfield",
                new BudgetInfo(1000L, 5000L, 3000L, 250L),
                new StatsInfo(12, 8, 4, 900L),
                List.of(new PlotInfo(0, 0), new PlotInfo(1, 0), new PlotInfo(-1, 2)),
                List.of(new PurchasableChunkInfo(2, 0, 150L), new PurchasableChunkInfo(0, -1, 200L)),
                List.of(new TerrainTileInfo(0, 0, 0x7CBD6B), new TerrainTileInfo(1, 0, 0x3F76E4))
        );
        ByteBuf buffer = Unpooled.buffer();

        DashboardPayload.STREAM_CODEC.encode(buffer, original);
        DashboardPayload decoded = DashboardPayload.STREAM_CODEC.decode(buffer);

        assertEquals(original.cityName(), decoded.cityName());
        assertEquals(original.budget(), decoded.budget());
        assertEquals(original.stats(), decoded.stats());
        assertEquals(original.plots(), decoded.plots());
        assertEquals(original.purchasableChunks(), decoded.purchasableChunks());
        assertEquals(original.terrainTiles(), decoded.terrainTiles());
    }
}
