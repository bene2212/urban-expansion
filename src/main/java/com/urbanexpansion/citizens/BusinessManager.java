package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Fassade für den Zugriff auf {@link Business}-Daten. Fachmodule sollen ausschliesslich über
 * diese Klasse mit Unternehmen arbeiten, statt selbst mit {@link BusinessSavedData} zu hantieren.
 */
public final class BusinessManager {

    private static final String DATA_ID = "urbanexpansion_businesses";
    private static final SavedData.Factory<BusinessSavedData> FACTORY =
            new SavedData.Factory<>(BusinessSavedData::create, BusinessSavedData::load);

    private BusinessManager() {
    }

    public static Optional<Business> businessOf(MinecraftServer server, BusinessId id) {
        return Optional.ofNullable(data(server).businesses().get(id));
    }

    public static Set<Business> businessesOf(MinecraftServer server, CityId cityId) {
        Set<Business> result = new LinkedHashSet<>();
        for (Business business : data(server).businesses().values()) {
            if (business.id().cityId().equals(cityId)) {
                result.add(business);
            }
        }
        return result;
    }

    /**
     * Legt ein Unternehmen mit Gewinn 0 an, falls noch keines für dieses Gebäude existiert
     * (idempotent).
     */
    public static Business getOrCreate(MinecraftServer server, BusinessId id) {
        Business existing = data(server).businesses().get(id);
        if (existing != null) {
            return existing;
        }

        Business business = new Business(id, 0L, 0L, 0L);
        data(server).businesses().put(id, business);
        data(server).setDirty();
        return business;
    }

    static void markDirty(MinecraftServer server) {
        data(server).setDirty();
    }

    private static BusinessSavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
