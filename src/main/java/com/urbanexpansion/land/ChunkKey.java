package com.urbanexpansion.land;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Eindeutiger Bezeichner eines Chunks über Dimensionsgrenzen hinweg: eine {@link ChunkPos} allein
 * ist nur innerhalb einer Dimension eindeutig (analog zu {@link com.urbanexpansion.city.CityId}).
 */
public record ChunkKey(ResourceKey<Level> dimension, ChunkPos pos) {

    private static final String KEY_DIMENSION = "dimension";
    private static final String KEY_POS = "pos";

    public CompoundTag save(CompoundTag tag) {
        tag.putString(KEY_DIMENSION, dimension.location().toString());
        tag.putLong(KEY_POS, pos.toLong());
        return tag;
    }

    public static ChunkKey load(CompoundTag tag) {
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString(KEY_DIMENSION)));
        return new ChunkKey(dimension, new ChunkPos(tag.getLong(KEY_POS)));
    }
}
