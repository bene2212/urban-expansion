package com.urbanexpansion.save;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

/**
 * Zugriffspunkt für persistente Urban-Expansion-Daten.
 *
 * <p>Kapselt den Umgang mit Minecrafts {@link SavedData}-API, damit Fachmodule (z. B. Stadt- oder
 * Grundstücksdaten) nicht jeweils eigenes Boilerplate für {@link DimensionDataStorage} benötigen.</p>
 *
 * <p>Städte, Grundstücke und Wirtschaftsdaten sind nicht an eine einzelne Dimension gebunden.
 * Deshalb werden modweite Daten grundsätzlich im {@link #globalLevel(MinecraftServer) globalen
 * Level} (Overworld) abgelegt, unabhängig davon, in welcher Dimension gerade gespielt wird.</p>
 */
public final class SavedDataAccess {

    private SavedDataAccess() {
    }

    /**
     * Lädt einen {@link SavedData}-Datensatz aus dem angegebenen Level oder erzeugt ihn, falls er
     * noch nicht existiert.
     *
     * @param level   das Level, dessen {@link DimensionDataStorage} verwendet wird
     * @param factory Factory zum Erzeugen/Laden des Datensatzes
     * @param id      eindeutiger Bezeichner der Daten (wird als Dateiname verwendet)
     */
    public static <T extends SavedData> T get(ServerLevel level, SavedData.Factory<T> factory, String id) {
        return level.getDataStorage().computeIfAbsent(factory, id);
    }

    /**
     * Liefert das Level, in dem modweite (nicht dimensionsgebundene) Urban-Expansion-Daten wie
     * Städte oder Grundstücke abgelegt werden.
     */
    public static ServerLevel globalLevel(MinecraftServer server) {
        return server.overworld();
    }
}
