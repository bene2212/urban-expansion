package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Klick auf eine besessene, verkäufliche Kachel der Grundstückskarte im
 * {@link com.urbanexpansion.ui.WindowPlotsPage}: Plot-Position relativ zum Rathaus-Plot, analog zu
 * {@link RequestLandPurchasePayload}. Der Server antwortet unabhängig vom Ergebnis mit einem
 * frischen {@link PlotsPayload}, damit die Karte sich sofort aktualisiert.
 */
public record RequestPlotSalePayload(int plotDx, int plotDz) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestPlotSalePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "request_plot_sale"));

    public static final StreamCodec<ByteBuf, RequestPlotSalePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RequestPlotSalePayload::plotDx,
            ByteBufCodecs.VAR_INT, RequestPlotSalePayload::plotDz,
            RequestPlotSalePayload::new
    );

    @Override
    public CustomPacketPayload.Type<RequestPlotSalePayload> type() {
        return TYPE;
    }
}
