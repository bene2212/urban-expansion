package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Statistik-Sektion des {@link DashboardPayload} (Bevölkerung und Unternehmen der Stadt).
 */
public record StatsInfo(int citizenCount, int employedCount, int businessCount, long totalBusinessProfit) {

    public static final StreamCodec<ByteBuf, StatsInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StatsInfo::citizenCount,
            ByteBufCodecs.VAR_INT, StatsInfo::employedCount,
            ByteBufCodecs.VAR_INT, StatsInfo::businessCount,
            ByteBufCodecs.VAR_LONG, StatsInfo::totalBusinessProfit,
            StatsInfo::new
    );
}
