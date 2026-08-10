package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Die Geländefarbe eines Chunks (aus dem tatsächlichen Oberflächenblock am Chunk-Mittelpunkt
 * abgeleitet, siehe {@code com.urbanexpansion.ui.PlotsCommand}), für den Minimap-Hintergrund der
 * Grundstückskarte im {@link com.urbanexpansion.ui.WindowPlotsPage}. Position relativ zum
 * Rathaus-**Chunk** (nicht Plot — Terrain wird chunk-genau abgetastet, feiner als das
 * Plot-Overlay), analog zu {@link PlotInfo}. {@code color} ist ein gepacktes 0xRRGGBB-Int.
 */
public record TerrainTileInfo(int dx, int dz, int color) {

    public static final StreamCodec<ByteBuf, TerrainTileInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerrainTileInfo::dx,
            ByteBufCodecs.VAR_INT, TerrainTileInfo::dz,
            ByteBufCodecs.INT, TerrainTileInfo::color,
            TerrainTileInfo::new
    );
}
