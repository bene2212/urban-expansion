package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;

/**
 * Eindeutiger Bezeichner eines Bürgers: die MineColonies-Bürger-ID ist nur pro Kolonie eindeutig
 * (analog zu Chunk-Positionen, siehe {@code com.urbanexpansion.land.ChunkKey}), daher wird sie
 * hier mit der {@link CityId} der Kolonie kombiniert.
 */
public record CitizenId(CityId cityId, int citizenId) {

    private static final String KEY_CITY_ID = "cityId";
    private static final String KEY_CITIZEN_ID = "citizenId";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_CITY_ID, cityId.save(new CompoundTag()));
        tag.putInt(KEY_CITIZEN_ID, citizenId);
        return tag;
    }

    public static CitizenId load(CompoundTag tag) {
        return new CitizenId(CityId.load(tag.getCompound(KEY_CITY_ID)), tag.getInt(KEY_CITIZEN_ID));
    }
}
