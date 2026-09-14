package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein an den Stadtbesitz angrenzender, noch nicht gekaufter Plot mitsamt Kaufpreis — die
 * Kaufoptionen, die die interaktive Grundstückskarte im {@link com.urbanexpansion.ui.WindowPlotsPage}
 * als klickbare Kacheln anzeigt. Position relativ zum Rathaus-Plot (Plot-Rastereinheiten, nicht
 * Chunks — siehe {@code com.urbanexpansion.land.PlotManager}), analog zu {@link PlotInfo}.
 * {@code features} versorgt das Grundstückdetails-Panel mit Biom/Besonderheiten, sobald dieser Plot
 * ausgewählt wird.
 */
public record PurchasablePlotInfo(int plotDx, int plotDz, long price, PlotFeatures features) {

    public static final StreamCodec<ByteBuf, PurchasablePlotInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PurchasablePlotInfo::plotDx,
            ByteBufCodecs.VAR_INT, PurchasablePlotInfo::plotDz,
            ByteBufCodecs.VAR_LONG, PurchasablePlotInfo::price,
            PlotFeatures.STREAM_CODEC, PurchasablePlotInfo::features,
            PurchasablePlotInfo::new
    );
}
