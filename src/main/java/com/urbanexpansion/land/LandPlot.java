package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/**
 * Ein Grundstück: ein Chunk, der einer {@link com.urbanexpansion.city.City} gehört.
 */
public final class LandPlot {

    private final ChunkKey chunk;
    private final CityId owner;
    private final long claimedAt;

    public LandPlot(ChunkKey chunk, CityId owner, long claimedAt) {
        this.chunk = chunk;
        this.owner = owner;
        this.claimedAt = claimedAt;
    }

    public ChunkKey chunk() {
        return chunk;
    }

    public CityId owner() {
        return owner;
    }

    public long claimedAt() {
        return claimedAt;
    }

    private static final String KEY_CHUNK = "chunk";
    private static final String KEY_OWNER = "owner";
    private static final String KEY_CLAIMED_AT = "claimedAt";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_CHUNK, chunk.save(new CompoundTag()));
        tag.put(KEY_OWNER, owner.save(new CompoundTag()));
        tag.putLong(KEY_CLAIMED_AT, claimedAt);
        return tag;
    }

    public static LandPlot load(CompoundTag tag, HolderLookup.Provider registries) {
        return new LandPlot(
                ChunkKey.load(tag.getCompound(KEY_CHUNK)),
                CityId.load(tag.getCompound(KEY_OWNER)),
                tag.getLong(KEY_CLAIMED_AT)
        );
    }
}
