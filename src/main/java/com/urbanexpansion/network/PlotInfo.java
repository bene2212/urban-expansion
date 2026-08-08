package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Position eines Grundstücks relativ zum Rathaus-Chunk der Stadt, für die Grundstückskarte im
 * {@link com.urbanexpansion.ui.CityDashboardScreen}.
 */
public record PlotInfo(int dx, int dz) {

    public static final StreamCodec<ByteBuf, PlotInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlotInfo::dx,
            ByteBufCodecs.VAR_INT, PlotInfo::dz,
            PlotInfo::new
    );
}
