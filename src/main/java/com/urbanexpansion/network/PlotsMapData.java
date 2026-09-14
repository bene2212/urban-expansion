package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Kartenausschnitt-Rohdaten der Grundstückskarte im {@link com.urbanexpansion.ui.WindowPlotsPage}:
 * Terrain-Hintergrund ({@link TerrainImageData}), nicht verfügbare Plots ({@link UnavailablePlotInfo})
 * sowie die Plotgröße zur pixelgenauen Ausrichtung beider Raster. Eigenständiger Typ statt flacher
 * Felder in {@link PlotsPayload}, da {@code StreamCodec.composite} auf sechs Komponenten begrenzt
 * ist (siehe {@code net.minecraft.network.codec.StreamCodec}) — gleiches Kompositions-Muster wie
 * {@code DashboardPayload}s {@link BudgetInfo}/{@link StatsInfo}.
 */
public record PlotsMapData(List<UnavailablePlotInfo> unavailablePlots, TerrainImageData terrainImage, int plotSizeChunks) {

    private static final StreamCodec<ByteBuf, List<UnavailablePlotInfo>> UNAVAILABLE_LIST_CODEC =
            ByteBufCodecs.<ByteBuf, UnavailablePlotInfo, List<UnavailablePlotInfo>>collection(ArrayList::new, UnavailablePlotInfo.STREAM_CODEC);

    public static final StreamCodec<ByteBuf, PlotsMapData> STREAM_CODEC = StreamCodec.composite(
            UNAVAILABLE_LIST_CODEC, PlotsMapData::unavailablePlots,
            TerrainImageData.STREAM_CODEC, PlotsMapData::terrainImage,
            ByteBufCodecs.VAR_INT, PlotsMapData::plotSizeChunks,
            PlotsMapData::new
    );
}
