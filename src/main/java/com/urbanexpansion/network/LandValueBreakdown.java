package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Aufschlüsselung des Land-Value-Scores eines Plots nach Faktor (siehe
 * {@code com.urbanexpansion.land.LandValueCalculator.Score}) — für die Preis-Transparenz im
 * Grundstückdetails-Panel ({@link com.urbanexpansion.ui.WindowPlotsPage}): der Spieler soll sehen
 * KÖNNEN, warum ein Plot teurer/billiger ist als ein anderes ("Entscheidungen statt Fleißarbeit",
 * CLAUDE.md), statt nur eine nackte Preiszahl zu bekommen.
 *
 * <p>Server-seitig über ALLE Chunks eines Plots aufsummiert ({@code PlotManager#scoreOf}), damit
 * die hier gezeigten Punkte tatsächlich zum angezeigten Gesamtpreis passen — anders als
 * {@link PlotFeatures}' waterNearby/forested/roadAccess-Flags, die als grobe Badge-Anzeige bewusst
 * nur den Mittel-Chunk des Plots auswerten (siehe dortige Klassendoku).</p>
 *
 * <p>Bewusst nur die rohen Punkte, kein fertig ausgerechneter Münzbetrag je Faktor: die Umrechnung
 * (Punkte × {@code config: landValue.coinsPerLandValuePoint}) passiert ausschliesslich serverseitig
 * (siehe {@code LandManager#priceOf}) — der Client soll niemals selbst mit einem client-seitig
 * gelesenen {@code COMMON}-Config-Wert nachrechnen, der bei einem Mehrspieler-Server vom
 * tatsächlichen Server-Wert abweichen könnte.</p>
 */
public record LandValueBreakdown(int waterPoints, int forestPoints, int heightPoints, int distancePoints, int roadPoints) {

    public static final StreamCodec<ByteBuf, LandValueBreakdown> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LandValueBreakdown::waterPoints,
            ByteBufCodecs.VAR_INT, LandValueBreakdown::forestPoints,
            ByteBufCodecs.VAR_INT, LandValueBreakdown::heightPoints,
            ByteBufCodecs.VAR_INT, LandValueBreakdown::distancePoints,
            ByteBufCodecs.VAR_INT, LandValueBreakdown::roadPoints,
            LandValueBreakdown::new
    );

    public int total() {
        return waterPoints + forestPoints + heightPoints + distancePoints + roadPoints;
    }
}
