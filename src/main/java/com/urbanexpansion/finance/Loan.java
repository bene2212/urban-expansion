package com.urbanexpansion.finance;

import com.urbanexpansion.city.CityId;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/**
 * Ein Kredit einer Stadt bei der Bank. Eine Stadt hat höchstens einen aktiven Kredit gleichzeitig
 * (siehe {@link LoanManager}).
 */
public final class Loan {

    private final CityId cityId;
    private final long principal;
    private final long takenAt;

    private long outstandingBalance;

    public Loan(CityId cityId, long principal, long outstandingBalance, long takenAt) {
        this.cityId = cityId;
        this.principal = principal;
        this.outstandingBalance = outstandingBalance;
        this.takenAt = takenAt;
    }

    public CityId cityId() {
        return cityId;
    }

    public long principal() {
        return principal;
    }

    public long outstandingBalance() {
        return outstandingBalance;
    }

    public void setOutstandingBalance(long outstandingBalance) {
        this.outstandingBalance = outstandingBalance;
    }

    public long takenAt() {
        return takenAt;
    }

    private static final String KEY_CITY_ID = "cityId";
    private static final String KEY_PRINCIPAL = "principal";
    private static final String KEY_OUTSTANDING_BALANCE = "outstandingBalance";
    private static final String KEY_TAKEN_AT = "takenAt";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_CITY_ID, cityId.save(new CompoundTag()));
        tag.putLong(KEY_PRINCIPAL, principal);
        tag.putLong(KEY_OUTSTANDING_BALANCE, outstandingBalance);
        tag.putLong(KEY_TAKEN_AT, takenAt);
        return tag;
    }

    public static Loan load(CompoundTag tag, HolderLookup.Provider registries) {
        return new Loan(
                CityId.load(tag.getCompound(KEY_CITY_ID)),
                tag.getLong(KEY_PRINCIPAL),
                tag.getLong(KEY_OUTSTANDING_BALANCE),
                tag.getLong(KEY_TAKEN_AT)
        );
    }
}
