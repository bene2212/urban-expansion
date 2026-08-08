package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot einer Stadt für das Rathaus-Dashboard ({@link com.urbanexpansion.ui.CityDashboardScreen}).
 * Wird einmalig serverseitig aus allen bisherigen Modulen zusammengestellt (siehe
 * {@code com.urbanexpansion.ui.DashboardCommand}) und an den anfragenden Spieler gesendet — kein
 * Live-Request-Response-Zyklus, ein Snapshot reicht für eine Verwaltungsübersicht.
 */
public record DashboardPayload(String cityName, BudgetInfo budget, StatsInfo stats, List<PlotInfo> plots)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DashboardPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "dashboard"));

    private static final StreamCodec<ByteBuf, List<PlotInfo>> PLOT_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, PlotInfo, List<PlotInfo>>collection(ArrayList::new, PlotInfo.STREAM_CODEC);

    public static final StreamCodec<ByteBuf, DashboardPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DashboardPayload::cityName,
            BudgetInfo.STREAM_CODEC, DashboardPayload::budget,
            StatsInfo.STREAM_CODEC, DashboardPayload::stats,
            PLOT_LIST_CODEC, DashboardPayload::plots,
            DashboardPayload::new
    );

    @Override
    public CustomPacketPayload.Type<DashboardPayload> type() {
        return TYPE;
    }
}
