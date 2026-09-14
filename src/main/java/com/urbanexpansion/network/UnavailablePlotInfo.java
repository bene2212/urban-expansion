package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein Plot im Kartenausschnitt der Grundstückskarte ({@link com.urbanexpansion.ui.WindowPlotsPage}),
 * der weder besessen noch für die eigene Stadt kaufbar ist — entweder weil er einer anderen Stadt
 * gehört, oder weil das Plotlimit erreicht ist (siehe {@code com.urbanexpansion.ui.PlotsCommand}).
 * Rein informativ, kein Klick-Handler. Position relativ zum Rathaus-Plot der Stadt (Plot-
 * Rastereinheiten, nicht Chunks), analog zu {@link PlotInfo}.
 */
public record UnavailablePlotInfo(int plotDx, int plotDz) {

    public static final StreamCodec<ByteBuf, UnavailablePlotInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, UnavailablePlotInfo::plotDx,
            ByteBufCodecs.VAR_INT, UnavailablePlotInfo::plotDz,
            UnavailablePlotInfo::new
    );
}
