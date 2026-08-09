package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Klick auf "Kredit zurückzahlen" im Budget-Bereich des {@link com.urbanexpansion.ui.WindowDashboardPage}.
 * Der Server antwortet unabhängig vom Ergebnis mit einem frischen {@link DashboardPayload}.
 */
public record RequestRepayLoanPayload(long amount) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestRepayLoanPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "request_repay_loan"));

    public static final StreamCodec<ByteBuf, RequestRepayLoanPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, RequestRepayLoanPayload::amount,
            RequestRepayLoanPayload::new
    );

    @Override
    public CustomPacketPayload.Type<RequestRepayLoanPayload> type() {
        return TYPE;
    }
}
