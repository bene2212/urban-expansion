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
 * Snapshot der Grundstückskarte einer Stadt für den "Grundstücke"-Reiter im Rathaus
 * ({@link com.urbanexpansion.ui.WindowPlotsPage}). Wird serverseitig aus {@code PlotManager}
 * zusammengestellt (siehe {@code com.urbanexpansion.ui.PlotsCommand}) und an den anfragenden
 * Spieler gesendet — entweder einmalig (Reiter öffnen) oder als Refresh nach einer Aktion (Kauf,
 * Verkauf), damit die Karte nach jeder Änderung aktuell bleibt. {@code plotSizeChunks} wird
 * mitgeschickt, damit der Client Terrain-Kachel- und Plot-Overlay-Raster pixelgenau ausrichten
 * kann, ohne die Server-Config zu kennen.
 */
public record PlotsPayload(String cityName, List<PlotInfo> ownedPlots, List<PurchasablePlotInfo> purchasablePlots,
                            List<TerrainTileInfo> terrainTiles, int plotSizeChunks)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PlotsPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "plots"));

    private static final StreamCodec<ByteBuf, List<PlotInfo>> PLOT_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, PlotInfo, List<PlotInfo>>collection(ArrayList::new, PlotInfo.STREAM_CODEC);

    private static final StreamCodec<ByteBuf, List<PurchasablePlotInfo>> PURCHASABLE_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, PurchasablePlotInfo, List<PurchasablePlotInfo>>collection(ArrayList::new, PurchasablePlotInfo.STREAM_CODEC);

    private static final StreamCodec<ByteBuf, List<TerrainTileInfo>> TERRAIN_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, TerrainTileInfo, List<TerrainTileInfo>>collection(ArrayList::new, TerrainTileInfo.STREAM_CODEC);

    public static final StreamCodec<ByteBuf, PlotsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PlotsPayload::cityName,
            PLOT_LIST_CODEC, PlotsPayload::ownedPlots,
            PURCHASABLE_LIST_CODEC, PlotsPayload::purchasablePlots,
            TERRAIN_LIST_CODEC, PlotsPayload::terrainTiles,
            ByteBufCodecs.VAR_INT, PlotsPayload::plotSizeChunks,
            PlotsPayload::new
    );

    @Override
    public CustomPacketPayload.Type<PlotsPayload> type() {
        return TYPE;
    }
}
