package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Klick auf "Kredit aufnehmen" im Budget-Bereich des {@link com.urbanexpansion.ui.WindowDashboardPage}.
 * Der Server antwortet unabhängig vom Ergebnis mit einem frischen {@link DashboardPayload}.
 */
public record RequestTakeLoanPayload(long amount) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestTakeLoanPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "request_take_loan"));

    public static final StreamCodec<ByteBuf, RequestTakeLoanPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, RequestTakeLoanPayload::amount,
            RequestTakeLoanPayload::new
    );

    @Override
    public CustomPacketPayload.Type<RequestTakeLoanPayload> type() {
        return TYPE;
    }
}
