package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Leerer Marker-Payload: der Client fragt damit einen frischen {@link DashboardPayload}-Snapshot
 * an, z. B. beim Klick auf den Dashboard-Button im Rathausfenster
 * ({@code com.urbanexpansion.ui.TownHallDashboardButtonInjector}) statt über den Chat-Befehl.
 */
public record RequestDashboardPayload() implements CustomPacketPayload {

    public static final RequestDashboardPayload INSTANCE = new RequestDashboardPayload();

    public static final CustomPacketPayload.Type<RequestDashboardPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "request_dashboard"));

    public static final StreamCodec<ByteBuf, RequestDashboardPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<RequestDashboardPayload> type() {
        return TYPE;
    }
}
