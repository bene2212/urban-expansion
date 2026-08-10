package com.urbanexpansion.land;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/**
 * Eine Stadtparzelle (3×3 Chunks): die primäre Kauf- und Verwaltungseinheit für Grundstücke.
 * Enthält bewusst noch keine {@code zone}/{@code infrastructure}/{@code developmentState}-Felder
 * — diese gehören zu späteren, noch nicht beauftragten Systemen (Zonen, Bebauungsstufen) und
 * werden ergänzt, sobald diese Systeme existieren.
 */
public final class Plot {

    private final PlotId id;
    private final PlotStatus status;
    private final long purchasePrice;
    private final long landValue;
    private final long claimedAt;

    public Plot(PlotId id, PlotStatus status, long purchasePrice, long landValue, long claimedAt) {
        this.id = id;
        this.status = status;
        this.purchasePrice = purchasePrice;
        this.landValue = landValue;
        this.claimedAt = claimedAt;
    }

    public PlotId id() {
        return id;
    }

    public PlotStatus status() {
        return status;
    }

    public long purchasePrice() {
        return purchasePrice;
    }

    public long landValue() {
        return landValue;
    }

    public long claimedAt() {
        return claimedAt;
    }

    private static final String KEY_ID = "id";
    private static final String KEY_STATUS = "status";
    private static final String KEY_PURCHASE_PRICE = "purchasePrice";
    private static final String KEY_LAND_VALUE = "landValue";
    private static final String KEY_CLAIMED_AT = "claimedAt";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_ID, id.save(new CompoundTag()));
        tag.putString(KEY_STATUS, status.name());
        tag.putLong(KEY_PURCHASE_PRICE, purchasePrice);
        tag.putLong(KEY_LAND_VALUE, landValue);
        tag.putLong(KEY_CLAIMED_AT, claimedAt);
        return tag;
    }

    public static Plot load(CompoundTag tag, HolderLookup.Provider registries) {
        return new Plot(
                PlotId.load(tag.getCompound(KEY_ID)),
                PlotStatus.valueOf(tag.getString(KEY_STATUS)),
                tag.getLong(KEY_PURCHASE_PRICE),
                tag.getLong(KEY_LAND_VALUE),
                tag.getLong(KEY_CLAIMED_AT)
        );
    }
}
