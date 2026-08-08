package com.urbanexpansion.infrastructure;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.util.constant.HappinessConstants;
import com.urbanexpansion.city.City;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.land.ChunkKey;
import net.minecraft.server.MinecraftServer;

import java.util.List;

/**
 * Berechnet die Effizienz eines Gebäudes (0–100 %) aus Versorgungslage und Zufriedenheit
 * (Phase 8). "Gebäude funktionieren immer, fehlende Infrastruktur reduziert nur die Effizienz"
 * (CLAUDE.md) — es gibt daher bewusst keinen Weg, unter 0 zu fallen oder Gebäude abzuschalten.
 *
 * <p>Ein eigenes Zufriedenheitssystem existiert in Urban Expansion noch nicht; bis dahin dient die
 * MineColonies-Bürger-Happiness als Bemessungsgrundlage, wie schon Bürgeranzahl/Gebäude-Level für
 * Steuern in Phase 5.</p>
 */
public final class EfficiencyCalculator {

    private EfficiencyCalculator() {
    }

    /**
     * Reine Berechnung ohne Welt-/MineColonies-/Config-Zugriff (nimmt bereits aufgelöste
     * Abzugswerte statt des Config-Objekts entgegen, damit sie ohne geladene {@code ModConfigSpec}
     * testbar ist — siehe {@link com.urbanexpansion.land.LandValueCalculator#score} für das
     * gleiche Muster), daher unabhängig testbar. Additives Punktabzug-Modell, passend zu
     * CLAUDE.mds Beispiel-Arithmetik (100 % → kein Strom → 75 % → keine Straße → 55 %).
     *
     * @param happinessFraction Zufriedenheit, bereits auf 0.0–1.0 normalisiert
     */
    public static int calculate(InfrastructureManager.SupplyStatus supply, double happinessFraction,
                                 int roadPenalty, int waterPenalty, int powerPenalty, int maxHappinessPenalty) {
        int efficiency = 100;
        if (!supply.road()) {
            efficiency -= roadPenalty;
        }
        if (!supply.water()) {
            efficiency -= waterPenalty;
        }
        if (!supply.power()) {
            efficiency -= powerPenalty;
        }
        efficiency -= Math.round((float) ((1.0 - happinessFraction) * maxHappinessPenalty));

        return Math.max(0, Math.min(100, efficiency));
    }

    /**
     * Durchschnittliche Zufriedenheit der Bürger einer Kolonie, normalisiert auf 0.0–1.0. 1.0,
     * wenn die Kolonie keine Bürger hat (kein Grund, das als "unzufrieden" zu werten).
     */
    public static double averageHappinessOf(IColony colony) {
        List<ICitizenData> citizens = colony.getCitizenManager().getCitizens();
        if (citizens.isEmpty()) {
            return 1.0;
        }

        double total = 0;
        for (ICitizenData citizen : citizens) {
            total += citizen.getCitizenHappinessHandler().getHappiness(colony, citizen);
        }
        return (total / citizens.size()) / HappinessConstants.MAX_HAPPINESS;
    }

    /**
     * Effizienz, die ein Gebäude an der Stelle von {@code chunk} hätte.
     */
    public static int efficiencyOf(MinecraftServer server, City city, ChunkKey chunk) {
        InfrastructureManager.SupplyStatus supply = InfrastructureManager.statusOf(server, city, chunk);

        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByDimension(city.id().colonyId(), city.id().dimension());
        double happinessFraction = colony == null ? 1.0 : averageHappinessOf(colony);

        return calculate(supply, happinessFraction,
                CommonConfig.EFFICIENCY.roadPenalty.get(), CommonConfig.EFFICIENCY.waterPenalty.get(),
                CommonConfig.EFFICIENCY.powerPenalty.get(), CommonConfig.EFFICIENCY.maxHappinessPenalty.get());
    }
}
