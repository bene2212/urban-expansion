package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;

/**
 * Eindeutiger Bezeichner einer Stadtparzelle (Plot): {@code plotDx}/{@code plotDz} sind
 * Plot-Rasterkoordinaten relativ zum Rathaus-Plot der Stadt (Rathaus-Plot = {@code (0, 0)}),
 * nicht absolute Welt-Chunk-Koordinaten — dasselbe Relativ-Prinzip, das die
 * Dashboard-Netzwerk-Payloads (z. B. {@code com.urbanexpansion.network.PlotInfo}) bereits nutzen.
 * Siehe {@link PlotManager} für die Umrechnung zwischen Plot- und Chunk-Koordinaten.
 */
public record PlotId(CityId cityId, int plotDx, int plotDz) {

    private static final String KEY_CITY_ID = "cityId";
    private static final String KEY_PLOT_DX = "plotDx";
    private static final String KEY_PLOT_DZ = "plotDz";

    /**
     * Prüft explizit, ob dieser relative Plotbezeichner zum erwarteten Stadtkontext gehört.
     */
    public boolean belongsTo(CityId expectedCityId) {
        return cityId.equals(expectedCityId);
    }

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_CITY_ID, cityId.save(new CompoundTag()));
        tag.putInt(KEY_PLOT_DX, plotDx);
        tag.putInt(KEY_PLOT_DZ, plotDz);
        return tag;
    }

    public static PlotId load(CompoundTag tag) {
        return new PlotId(CityId.load(tag.getCompound(KEY_CITY_ID)), tag.getInt(KEY_PLOT_DX), tag.getInt(KEY_PLOT_DZ));
    }
}
