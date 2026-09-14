package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Merkmale eines einzelnen Plots für das Grundstückdetails-Panel im {@link com.urbanexpansion.ui.WindowPlotsPage}
 * ("Biom"/"Besonderheiten"-Abschnitt) — sowohl {@link PlotInfo} als auch {@link PurchasablePlotInfo}
 * tragen ein Exemplar, damit die Detailanzeige für eigene wie kaufbare Plots gleich funktioniert.
 * {@code biomeId} ist die rohe Registry-ID (z. B. {@code "minecraft:plains"}); die Übersetzung zu
 * einem Anzeigenamen passiert client-seitig über den vanilla-üblichen {@code biome.<namespace>.<path>}
 * Übersetzungsschlüssel, analog dazu wie {@link TerrainImageData} roh übertragen und erst beim
 * Rendern interpretiert wird. {@code roadAccess}/{@code waterNearby}/{@code forested} werten bewusst
 * nur den Mittel-Chunk des Plots aus (grobe, günstige Badge-Anzeige) — {@code breakdown} dagegen ist
 * über ALLE Chunks des Plots aufsummiert und passt damit exakt zum angezeigten Gesamtpreis (siehe
 * {@link LandValueBreakdown}). {@code location} bündelt die beiden Lage-Rohwerte für die
 * Grundstücksakte (siehe {@link PlotLocationInfo}) — ersetzt die frühere reine {@code nearCenter}-
 * Ja/Nein-Flagge durch die tatsächliche Entfernung in Blöcken (Nutzer-Vorgabe: "Keine Fake-Werte und
 * keine hardcodierten Zahlen" — eine echte Zahl ist aussagekräftiger als ein Schwellenwert-Bit und
 * war ohnehin schon serverseitig berechnet, siehe {@code PlotsCommand#computeFeatures}).
 * {@code STREAM_CODEC} bleibt damit bei 6 Komponenten ({@code StreamCodec.composite}-Obergrenze).
 */
public record PlotFeatures(String biomeId, boolean roadAccess, boolean waterNearby, boolean forested,
                            LandValueBreakdown breakdown, PlotLocationInfo location) {

    public static final StreamCodec<ByteBuf, PlotFeatures> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PlotFeatures::biomeId,
            ByteBufCodecs.BOOL, PlotFeatures::roadAccess,
            ByteBufCodecs.BOOL, PlotFeatures::waterNearby,
            ByteBufCodecs.BOOL, PlotFeatures::forested,
            LandValueBreakdown.STREAM_CODEC, PlotFeatures::breakdown,
            PlotLocationInfo.STREAM_CODEC, PlotFeatures::location,
            PlotFeatures::new
    );
}
