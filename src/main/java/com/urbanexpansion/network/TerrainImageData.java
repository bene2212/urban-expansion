package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Arrays;
import java.util.Objects;

/**
 * Geländefarben der Grundstückskarte im {@link com.urbanexpansion.ui.WindowPlotsPage} als EIN
 * kompaktes, reihenweises RGB-Byte-Array (3 Byte/Pixel, kein Alphakanal nötig — Terrain ist immer
 * blickdicht) statt einzelner Netzwerk-Records je Abtastpunkt (frühere {@code TerrainTileInfo}
 * -Liste) — der Client baut daraus EINMALIG eine Textur ({@code WindowPlotsPage#renderTerrain}),
 * statt tausender einzelner {@code Gradient}-Panes (BlockUI hat keinen Batch-Renderer, jede Pane
 * ist ein eigener Draw-Call). Das erlaubt eine deutlich feinere Abtastung ({@code samplesPerChunk})
 * bei GERINGEREM statt höherem Aufwand.
 *
 * <p>{@code originChunkDx}/{@code originChunkDz} ist der Chunk-Versatz der Abtastregion zum
 * Rathaus-Chunk (direkt in Chunks, deckt sich mit {@code PlotManager#originChunkOf}s eigener
 * Chunk-Rechnung — anders als die frühere Sub-Zellen-Koordinate von {@code TerrainTileInfo}).
 * {@code rgb} hat genau {@code chunkSpanX*samplesPerChunk * chunkSpanZ*samplesPerChunk * 3} Bytes,
 * Zeile für Zeile (Reihe {@code gz}, Spalte {@code gx}, dann R,G,B).</p>
 */
public record TerrainImageData(int originChunkDx, int originChunkDz, int chunkSpanX, int chunkSpanZ,
                                int samplesPerChunk, byte[] rgb) {

    /** Großzügige Obergrenze für {@code rgb} (~8 MB) — realistische Obergrenze liegt bei
     * {@code config: land.mapViewRadiusChunks}, Stadtgröße und Abtastdichte weit darunter (siehe
     * Klassendoku-Rechnung in PlotsCommand), dies ist nur ein Schutz gegen fehlerhafte Werte. */
    private static final int MAX_RGB_BYTES = 8_000_000;

    public static final StreamCodec<ByteBuf, TerrainImageData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TerrainImageData::originChunkDx,
            ByteBufCodecs.VAR_INT, TerrainImageData::originChunkDz,
            ByteBufCodecs.VAR_INT, TerrainImageData::chunkSpanX,
            ByteBufCodecs.VAR_INT, TerrainImageData::chunkSpanZ,
            ByteBufCodecs.VAR_INT, TerrainImageData::samplesPerChunk,
            ByteBufCodecs.byteArray(MAX_RGB_BYTES), TerrainImageData::rgb,
            TerrainImageData::new
    );

    /** Bildbreite/-höhe in Pixeln (Textur-Auflösung, unabhängig von der client-seitigen
     * Darstellungsgröße je Chunk — siehe Klassendoku). */
    public int pixelWidth() {
        return chunkSpanX * samplesPerChunk;
    }

    public int pixelHeight() {
        return chunkSpanZ * samplesPerChunk;
    }

    /** Records vergleichen Array-Komponenten standardmäßig per REFERENZ (nicht Inhalt) — ohne
     * diesen Override wäre {@code original.equals(decoded)} nach einem STREAM_CODEC-Roundtrip
     * IMMER {@code false}, obwohl {@code rgb} inhaltlich identisch ist (decode erzeugt ein neues
     * Array). {@link Arrays#equals(byte[], byte[])} vergleicht dagegen inhaltlich. */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof TerrainImageData other)) {
            return false;
        }
        return originChunkDx == other.originChunkDx && originChunkDz == other.originChunkDz
                && chunkSpanX == other.chunkSpanX && chunkSpanZ == other.chunkSpanZ
                && samplesPerChunk == other.samplesPerChunk && Arrays.equals(rgb, other.rgb);
    }

    @Override
    public int hashCode() {
        return Objects.hash(originChunkDx, originChunkDz, chunkSpanX, chunkSpanZ, samplesPerChunk, Arrays.hashCode(rgb));
    }
}
