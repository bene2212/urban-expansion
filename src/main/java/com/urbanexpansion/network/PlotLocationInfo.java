package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Lage-Rohdaten eines Plots für die Grundstücksakte im {@link com.urbanexpansion.ui.WindowPlotsPage}
 * ("Grundstück #24"-Detailseite) — beide Werte sind echte, aus der Welt berechnete Zahlen (kein
 * Fantasiewert): {@code distanceToCenterBlocks} ersetzt die frühere reine {@code nearCenter}-
 * Ja/Nein-Flagge aus {@link PlotFeatures} durch die tatsächliche 2D-Entfernung (Plot-Mittelpunkt zum
 * Rathaus, in Blöcken); {@code heightRangeBlocks} ist die Höhendifferenz (max - min) der abgetasteten
 * Geländehöhen im Mittel-Chunk des Plots — der Client bündelt daraus einen "Gelände"-Text
 * (flach/leicht hügelig/hügelig/bergig, siehe {@code WindowPlotsPage#terrainLabel}). Die
 * Schwellenwerte dafür sind reine Darstellungslogik und leben client-seitig, analog dazu, wie
 * {@code biomeId} roh übertragen und erst beim Rendern übersetzt wird.
 */
public record PlotLocationInfo(int distanceToCenterBlocks, int heightRangeBlocks) {

    public static final StreamCodec<ByteBuf, PlotLocationInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlotLocationInfo::distanceToCenterBlocks,
            ByteBufCodecs.VAR_INT, PlotLocationInfo::heightRangeBlocks,
            PlotLocationInfo::new
    );
}
