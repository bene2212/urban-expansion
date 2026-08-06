package com.urbanexpansion.city;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Eindeutiger Bezeichner einer Stadt: die MineColonies-Kolonie-ID ist nur pro Dimension eindeutig
 * (siehe {@code IColonyManager#getColonyByDimension(int, ResourceKey)}), daher wird sie hier mit
 * der Dimension kombiniert.
 */
public record CityId(ResourceKey<Level> dimension, int colonyId) {

    private static final String KEY_DIMENSION = "dimension";
    private static final String KEY_COLONY_ID = "colonyId";

    public CompoundTag save(CompoundTag tag) {
        tag.putString(KEY_DIMENSION, dimension.location().toString());
        tag.putInt(KEY_COLONY_ID, colonyId);
        return tag;
    }

    public static CityId load(CompoundTag tag) {
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString(KEY_DIMENSION)));
        return new CityId(dimension, tag.getInt(KEY_COLONY_ID));
    }
}
