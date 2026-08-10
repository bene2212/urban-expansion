package com.urbanexpansion.land;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistente Liste aller Stadtparzellen (Plots) aller Städte. Zugriff ausschliesslich über
 * {@link PlotManager}.
 */
public final class PlotSavedData extends SavedData {

    private static final String KEY_PLOTS = "plots";

    private final Map<PlotId, Plot> plots = new LinkedHashMap<>();

    public static PlotSavedData create() {
        return new PlotSavedData();
    }

    public static PlotSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PlotSavedData data = create();
        ListTag list = tag.getList(KEY_PLOTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Plot plot = Plot.load(list.getCompound(i), registries);
            data.plots.put(plot.id(), plot);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Plot plot : plots.values()) {
            list.add(plot.save(new CompoundTag()));
        }
        tag.put(KEY_PLOTS, list);
        return tag;
    }

    Map<PlotId, Plot> plots() {
        return plots;
    }
}
