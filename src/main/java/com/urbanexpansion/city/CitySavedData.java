package com.urbanexpansion.city;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistente Liste aller Städte. Zugriff ausschliesslich über {@link CityManager}, das die
 * korrekte {@link com.urbanexpansion.save.SavedDataAccess}-Anbindung kapselt.
 */
public final class CitySavedData extends SavedData {

    private static final String KEY_CITIES = "cities";

    private final Map<CityId, City> cities = new LinkedHashMap<>();

    public static CitySavedData create() {
        return new CitySavedData();
    }

    public static CitySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CitySavedData data = create();
        ListTag list = tag.getList(KEY_CITIES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            City city = City.load(list.getCompound(i), registries);
            data.cities.put(city.id(), city);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (City city : cities.values()) {
            list.add(city.save(new CompoundTag()));
        }
        tag.put(KEY_CITIES, list);
        return tag;
    }

    Map<CityId, City> cities() {
        return cities;
    }
}
