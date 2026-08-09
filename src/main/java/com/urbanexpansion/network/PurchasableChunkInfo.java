package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein an den Stadtbesitz angrenzender, noch nicht gekaufter Chunk mitsamt Kaufpreis — die
 * Kaufoptionen, die die interaktive Grundstückskarte im {@link com.urbanexpansion.ui.WindowDashboardPage}
 * als klickbare Kacheln anzeigt. Position relativ zum Rathaus-Chunk, analog zu {@link PlotInfo}.
 */
public record PurchasableChunkInfo(int dx, int dz, long price) {

    public static final StreamCodec<ByteBuf, PurchasableChunkInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PurchasableChunkInfo::dx,
            ByteBufCodecs.VAR_INT, PurchasableChunkInfo::dz,
            ByteBufCodecs.VAR_LONG, PurchasableChunkInfo::price,
            PurchasableChunkInfo::new
    );
}
