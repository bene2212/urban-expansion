package com.urbanexpansion.finance;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistente Liste aller aktiven Kredite. Zugriff ausschliesslich über {@link LoanManager}.
 */
public final class LoanSavedData extends SavedData {

    private static final String KEY_LOANS = "loans";

    private final Map<CityId, Loan> loans = new LinkedHashMap<>();

    public static LoanSavedData create() {
        return new LoanSavedData();
    }

    public static LoanSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        LoanSavedData data = create();
        ListTag list = tag.getList(KEY_LOANS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Loan loan = Loan.load(list.getCompound(i), registries);
            data.loans.put(loan.cityId(), loan);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Loan loan : loans.values()) {
            list.add(loan.save(new CompoundTag()));
        }
        tag.put(KEY_LOANS, list);
        return tag;
    }

    Map<CityId, Loan> loans() {
        return loans;
    }
}
