package com.urbanexpansion.land;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistente Liste aller Grundstücke (Chunks) aller Städte. Zugriff ausschliesslich über
 * {@link LandManager}.
 */
public final class LandSavedData extends SavedData {

    private static final String KEY_PLOTS = "plots";

    private final Map<ChunkKey, LandPlot> plots = new LinkedHashMap<>();

    public static LandSavedData create() {
        return new LandSavedData();
    }

    public static LandSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        LandSavedData data = create();
        ListTag list = tag.getList(KEY_PLOTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            LandPlot plot = LandPlot.load(list.getCompound(i), registries);
            data.plots.put(plot.chunk(), plot);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (LandPlot plot : plots.values()) {
            list.add(plot.save(new CompoundTag()));
        }
        tag.put(KEY_PLOTS, list);
        return tag;
    }

    Map<ChunkKey, LandPlot> plots() {
        return plots;
    }
}
