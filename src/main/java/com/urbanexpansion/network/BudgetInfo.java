package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Budget-Sektion des {@link DashboardPayload} (Stadtkasse, Ein-/Ausgaben, offene Kreditsumme).
 */
public record BudgetInfo(long treasuryBalance, long totalIncome, long totalExpenses, long loanOutstanding) {

    public static final StreamCodec<ByteBuf, BudgetInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, BudgetInfo::treasuryBalance,
            ByteBufCodecs.VAR_LONG, BudgetInfo::totalIncome,
            ByteBufCodecs.VAR_LONG, BudgetInfo::totalExpenses,
            ByteBufCodecs.VAR_LONG, BudgetInfo::loanOutstanding,
            BudgetInfo::new
    );
}
