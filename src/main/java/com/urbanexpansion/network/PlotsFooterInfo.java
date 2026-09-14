package com.urbanexpansion.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Stadt-Fußzeile der Grundstückskarte im {@link com.urbanexpansion.ui.WindowPlotsPage}
 * ("Bürger: X", "Grundstücke: Y / maxPlots" — Y ergibt sich clientseitig aus
 * {@code PlotsPayload#ownedPlots()}{@code .size()}, braucht daher kein eigenes Feld).
 * {@code citizenCount} stammt aus derselben Quelle wie {@link StatsInfo#citizenCount()}
 * ({@code IColony#getCitizenManager()}), {@code maxPlots} ist das um den Rathaus-Level-Bonus
 * erweiterte Limit ({@code com.urbanexpansion.land.PlotManager#effectiveMaxPlots}, Basis
 * {@code config: land.maxPlotsPerCity}). {@code treasuryBalance} ist dieselbe Stadtkasse, die auch
 * {@link BudgetInfo#treasuryBalance()} im Rathaus-Dashboard zeigt ({@code City#treasuryBalance()})
 * — Grundstückskäufe zahlt die Stadtkasse, nicht der einzelne Spieler (siehe
 * {@code PlotManager#purchase}); die Grundstücksakte im Detail-Panel zeigt sie deshalb ausdrücklich
 * als "Stadtkasse", nicht als persönliches Spielerguthaben. {@code townHallLevel} ist derselbe
 * Wert, den {@code PlotManager#townHallLevelOf} für {@code maxPlots} bereits berechnet — für die
 * "Rathaus-Level N"-Unterzeile des neuen Buchvorlagen-Layouts (Nutzer-Vorgabe: neues GUI-Bild).
 */
public record PlotsFooterInfo(int citizenCount, int maxPlots, long treasuryBalance, int townHallLevel) {

    public static final StreamCodec<ByteBuf, PlotsFooterInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlotsFooterInfo::citizenCount,
            ByteBufCodecs.VAR_INT, PlotsFooterInfo::maxPlots,
            ByteBufCodecs.VAR_LONG, PlotsFooterInfo::treasuryBalance,
            ByteBufCodecs.VAR_INT, PlotsFooterInfo::townHallLevel,
            PlotsFooterInfo::new
    );
}
