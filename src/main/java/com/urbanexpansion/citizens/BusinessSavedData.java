package com.urbanexpansion.citizens;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistente Liste aller Unternehmen. Zugriff ausschliesslich über {@link BusinessManager}.
 */
public final class BusinessSavedData extends SavedData {

    private static final String KEY_BUSINESSES = "businesses";

    private final Map<BusinessId, Business> businesses = new LinkedHashMap<>();

    public static BusinessSavedData create() {
        return new BusinessSavedData();
    }

    public static BusinessSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        BusinessSavedData data = create();
        ListTag list = tag.getList(KEY_BUSINESSES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Business business = Business.load(list.getCompound(i), registries);
            data.businesses.put(business.id(), business);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Business business : businesses.values()) {
            list.add(business.save(new CompoundTag()));
        }
        tag.put(KEY_BUSINESSES, list);
        return tag;
    }

    Map<BusinessId, Business> businesses() {
        return businesses;
    }
}
