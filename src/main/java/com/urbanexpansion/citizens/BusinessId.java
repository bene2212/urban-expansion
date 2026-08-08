package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * Eindeutiger Bezeichner eines Unternehmens: ein MineColonies-Arbeitsgebäude, identifiziert über
 * seine Position — Gebäude sind in MineColonies bereits eindeutig darüber indiziert
 * ({@code Map<BlockPos, IBuilding>}), das wird hier direkt als natürlicher Schlüssel übernommen.
 */
public record BusinessId(CityId cityId, BlockPos position) {

    private static final String KEY_CITY_ID = "cityId";
    private static final String KEY_POSITION = "position";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_CITY_ID, cityId.save(new CompoundTag()));
        tag.putLong(KEY_POSITION, position.asLong());
        return tag;
    }

    public static BusinessId load(CompoundTag tag) {
        return new BusinessId(CityId.load(tag.getCompound(KEY_CITY_ID)), BlockPos.of(tag.getLong(KEY_POSITION)));
    }
}
