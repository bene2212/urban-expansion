package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein besessener Plot, relativ zum Rathaus-Plot der Stadt (Plot-Rastereinheiten, nicht Chunks),
 * für die Grundstückskarte im {@link com.urbanexpansion.ui.WindowPlotsPage}. {@code sellable}/
 * {@code sellPrice} sagen dem Client, ob ein Klick dieses Plot verkauft und für wie viel — Start-
 * Plots (kostenloses Gründungsgebiet) sind nicht verkäuflich, siehe
 * {@code com.urbanexpansion.land.PlotManager#evaluateSale}. {@code features} versorgt das
 * Grundstückdetails-Panel mit Biom/Besonderheiten, sobald dieser Plot ausgewählt wird.
 */
public record PlotInfo(int dx, int dz, boolean sellable, long sellPrice, PlotFeatures features) {

    public static final StreamCodec<ByteBuf, PlotInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlotInfo::dx,
            ByteBufCodecs.VAR_INT, PlotInfo::dz,
            ByteBufCodecs.BOOL, PlotInfo::sellable,
            ByteBufCodecs.VAR_LONG, PlotInfo::sellPrice,
            PlotFeatures.STREAM_CODEC, PlotInfo::features,
            PlotInfo::new
    );
}
