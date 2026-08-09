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
 * Snapshot einer Stadt für das Rathaus-Dashboard ({@link com.urbanexpansion.ui.WindowDashboardPage}).
 * Wird serverseitig aus allen bisherigen Modulen zusammengestellt (siehe
 * {@code com.urbanexpansion.ui.DashboardCommand}) und an den anfragenden Spieler gesendet —
 * entweder einmalig (Rathaus öffnen) oder als Refresh nach einer Aktion (Grundstückskauf,
 * Kredit), damit die Anzeige nach jeder Änderung aktuell bleibt.
 *
 * <p>6 Felder = das Maximum, das {@link StreamCodec#composite} direkt unterstützt (T1..T6) — ein
 * weiteres Feld bräuchte ein verschachteltes Sub-Record statt eines flachen Felds.</p>
 */
public record DashboardPayload(String cityName, BudgetInfo budget, StatsInfo stats, List<PlotInfo> plots,
                                List<PurchasableChunkInfo> purchasableChunks, List<TerrainTileInfo> terrainTiles)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DashboardPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "dashboard"));

    private static final StreamCodec<ByteBuf, List<PlotInfo>> PLOT_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, PlotInfo, List<PlotInfo>>collection(ArrayList::new, PlotInfo.STREAM_CODEC);

    private static final StreamCodec<ByteBuf, List<PurchasableChunkInfo>> PURCHASABLE_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, PurchasableChunkInfo, List<PurchasableChunkInfo>>collection(ArrayList::new, PurchasableChunkInfo.STREAM_CODEC);

    private static final StreamCodec<ByteBuf, List<TerrainTileInfo>> TERRAIN_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, TerrainTileInfo, List<TerrainTileInfo>>collection(ArrayList::new, TerrainTileInfo.STREAM_CODEC);

    public static final StreamCodec<ByteBuf, DashboardPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DashboardPayload::cityName,
            BudgetInfo.STREAM_CODEC, DashboardPayload::budget,
            StatsInfo.STREAM_CODEC, DashboardPayload::stats,
            PLOT_LIST_CODEC, DashboardPayload::plots,
            PURCHASABLE_LIST_CODEC, DashboardPayload::purchasableChunks,
            TERRAIN_LIST_CODEC, DashboardPayload::terrainTiles,
            DashboardPayload::new
    );

    @Override
    public CustomPacketPayload.Type<DashboardPayload> type() {
        return TYPE;
    }
}
