package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlotsPayloadTest {

    @Test
    void roundTripsThroughStreamCodec() {
        PlotFeatures features = new PlotFeatures("minecraft:plains", true, false, false,
                new LandValueBreakdown(8, 0, 12, 35, 20), new PlotLocationInfo(48, 5));
        PlotsPayload original = new PlotsPayload(
                "Springfield",
                new PlotsFooterInfo(42, 30, 4860L, 5),
                List.of(new PlotInfo(0, 0, false, 0L, features), new PlotInfo(1, 0, true, 125L, features)),
                List.of(new PurchasablePlotInfo(2, 0, 150L, features), new PurchasablePlotInfo(0, -1, 200L, features)),
                new PlotsMapData(
                        List.of(new UnavailablePlotInfo(3, 0)),
                        new TerrainImageData(-2, -1, 2, 1, 1, new byte[]{
                                (byte) 0x8F, (byte) 0xBF, (byte) 0x7F, (byte) 0x6B, (byte) 0x8E, (byte) 0x4E
                        }),
                        3
                )
        );
        ByteBuf buffer = Unpooled.buffer();

        PlotsPayload.STREAM_CODEC.encode(buffer, original);
        PlotsPayload decoded = PlotsPayload.STREAM_CODEC.decode(buffer);

        assertEquals(original.cityName(), decoded.cityName());
        assertEquals(original.footer(), decoded.footer());
        assertEquals(original.ownedPlots(), decoded.ownedPlots());
        assertEquals(original.purchasablePlots(), decoded.purchasablePlots());
        assertEquals(original.mapData(), decoded.mapData());
    }
}
