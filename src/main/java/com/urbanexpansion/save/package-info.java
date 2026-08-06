/**
 * Speichersystem von Urban Expansion.
 *
 * <p>Fachmodule persistieren ihre Daten als eigene {@link net.minecraft.world.level.saveddata.SavedData}
 * -Implementierung und greifen darauf ausschliesslich über {@link com.urbanexpansion.save.SavedDataAccess}
 * zu, z. B.:</p>
 *
 * <pre>{@code
 * SavedData.Factory<CityData> factory = new SavedData.Factory<>(CityData::new, CityData::load, null);
 * CityData data = SavedDataAccess.get(SavedDataAccess.globalLevel(server), factory, "urbanexpansion_cities");
 * }</pre>
 */
package com.urbanexpansion.save;
