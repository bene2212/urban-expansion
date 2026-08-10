package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Leerer Marker-Payload: der Client fragt damit einen frischen {@link PlotsPayload}-Snapshot an,
 * z. B. beim Klick auf das "Grundstücke"-Lesezeichen im Rathausfenster
 * ({@code com.urbanexpansion.ui.TownHallPlotsTabInjector}) statt über den Chat-Befehl. Analog zu
 * {@link RequestDashboardPayload}.
 */
public record RequestPlotsPayload() implements CustomPacketPayload {

    public static final RequestPlotsPayload INSTANCE = new RequestPlotsPayload();

    public static final CustomPacketPayload.Type<RequestPlotsPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "request_plots"));

    public static final StreamCodec<ByteBuf, RequestPlotsPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<RequestPlotsPayload> type() {
        return TYPE;
    }
}
