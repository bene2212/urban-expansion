package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Klick auf eine kaufbare Kachel der Grundstückskarte im {@link com.urbanexpansion.ui.WindowDashboardPage}:
 * Plot-Position relativ zum Rathaus-Plot (Plot-Rastereinheiten, nicht Chunks — analog
 * {@link PlotInfo}/{@link PurchasablePlotInfo}). Der Server antwortet unabhängig vom Ergebnis mit
 * einem frischen {@link DashboardPayload}, damit die Karte sich sofort aktualisiert.
 */
public record RequestLandPurchasePayload(int plotDx, int plotDz) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestLandPurchasePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "request_land_purchase"));

    public static final StreamCodec<ByteBuf, RequestLandPurchasePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RequestLandPurchasePayload::plotDx,
            ByteBufCodecs.VAR_INT, RequestLandPurchasePayload::plotDz,
            RequestLandPurchasePayload::new
    );

    @Override
    public CustomPacketPayload.Type<RequestLandPurchasePayload> type() {
        return TYPE;
    }
}
