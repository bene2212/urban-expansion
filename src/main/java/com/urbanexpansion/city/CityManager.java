package com.urbanexpansion.city;

import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Fassade für den Zugriff auf {@link City}-Daten. Fachmodule (und die MineColonies-Anbindung in
 * {@link ColonyLifecycleListener}) sollen ausschliesslich über diese Klasse mit Städten arbeiten,
 * statt selbst mit {@link CitySavedData} zu hantieren.
 */
public final class CityManager {

    private static final String DATA_ID = "urbanexpansion_cities";
    private static final SavedData.Factory<CitySavedData> FACTORY =
            new SavedData.Factory<>(CitySavedData::create, CitySavedData::load);

    private CityManager() {
    }

    /**
     * Gründet eine neue Stadt für die gegebene Kolonie mit dem konfigurierten Startkapital und
     * Startgebiet, persistiert sie sofort und gibt sie zurück.
     */
    public static City found(MinecraftServer server, CityId id, UUID owner, String name, BlockPos center) {
        long startingCapital = CommonConfig.CITY.startingCapital.get();
        City city = new City(
                id,
                owner,
                name,
                center,
                startingCapital,
                CommonConfig.CITY.startingAreaWidthChunks.get(),
                CommonConfig.CITY.startingAreaHeightChunks.get(),
                CommonConfig.CITY.plotSizeChunks.get(),
                System.currentTimeMillis(),
                startingCapital,
                0L
        );
        data(server).cities().put(id, city);
        data(server).setDirty();
        return city;
    }

    public static Optional<City> byId(MinecraftServer server, CityId id) {
        return Optional.ofNullable(data(server).cities().get(id));
    }

    /**
     * Aktualisiert den lediglich für Anzeige und Persistenz gehaltenen Stadtnamen aus
     * MineColonies. MineColonies bleibt dabei die autoritative Quelle; unveränderte Namen lösen
     * keinen unnötigen SavedData-Schreibvorgang aus.
     */
    public static void updateName(MinecraftServer server, CityId id, String name) {
        City city = data(server).cities().get(id);
        if (city != null && !Objects.equals(city.name(), name)) {
            city.setName(name);
            data(server).setDirty();
        }
    }

    /**
     * Alle Städte auf dem Server, über alle Dimensionen hinweg. Genutzt z. B. von {@code
     * TaxManager}, um periodisch jede Stadt zu besteuern.
     */
    public static Collection<City> allCities(MinecraftServer server) {
        return data(server).cities().values();
    }

    public static void remove(MinecraftServer server, CityId id) {
        if (data(server).cities().remove(id) != null) {
            data(server).setDirty();
        }
    }

    /**
     * Muss aufgerufen werden, nachdem ein über {@link #byId(MinecraftServer, CityId)} geholter
     * {@link City} mutiert wurde (z. B. Stadtkasse verändert), damit die Änderung gespeichert wird.
     */
    public static void markDirty(MinecraftServer server) {
        data(server).setDirty();
    }

    private static CitySavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
