package com.urbanexpansion.citizens;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistente Liste aller Bürger-Geldbörsen. Zugriff ausschliesslich über
 * {@link CitizenEconomyManager}.
 */
public final class CitizenSavedData extends SavedData {

    private static final String KEY_CITIZENS = "citizens";

    private final Map<CitizenId, Citizen> citizens = new LinkedHashMap<>();

    public static CitizenSavedData create() {
        return new CitizenSavedData();
    }

    public static CitizenSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CitizenSavedData data = create();
        ListTag list = tag.getList(KEY_CITIZENS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Citizen citizen = Citizen.load(list.getCompound(i), registries);
            data.citizens.put(citizen.id(), citizen);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Citizen citizen : citizens.values()) {
            list.add(citizen.save(new CompoundTag()));
        }
        tag.put(KEY_CITIZENS, list);
        return tag;
    }

    Map<CitizenId, Citizen> citizens() {
        return citizens;
    }
}
