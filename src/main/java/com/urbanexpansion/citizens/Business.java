package com.urbanexpansion.citizens;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/**
 * Ein Unternehmen: ein MineColonies-Arbeitsgebäude mit eigenen Einnahmen und Gewinn (Phase 10).
 * "Insolvenz" und "Expansion" sind laut CLAUDE.md spätere Erweiterungen.
 */
public final class Business {

    private final BusinessId id;
    private long balance;
    private long totalRevenue;
    private long totalWagesPaid;

    public Business(BusinessId id, long balance, long totalRevenue, long totalWagesPaid) {
        this.id = id;
        this.balance = balance;
        this.totalRevenue = totalRevenue;
        this.totalWagesPaid = totalWagesPaid;
    }

    public BusinessId id() {
        return id;
    }

    /**
     * Aktueller Gewinn (akkumulierte Einnahmen abzüglich an Mitarbeiter gezahlter Löhne).
     */
    public long balance() {
        return balance;
    }

    public long totalRevenue() {
        return totalRevenue;
    }

    public long totalWagesPaid() {
        return totalWagesPaid;
    }

    /**
     * Bucht Einnahmen: erhöht Gewinn und {@link #totalRevenue}. Keine Validierung — die
     * Business-Regeln (z. B. wie viel Einnahmen ein Gebäude generiert) gehören in
     * {@code BusinessCycleManager}, exakt das Muster von {@code City#recordIncome} (Phase 4).
     */
    public void recordRevenue(long amount) {
        balance += amount;
        totalRevenue += amount;
    }

    /**
     * Zahlt einen Teil des Gewinns als Lohn an Mitarbeiter aus: verringert Gewinn, erhöht
     * {@link #totalWagesPaid}. Keine Validierung.
     */
    public void payWages(long amount) {
        balance -= amount;
        totalWagesPaid += amount;
    }

    private static final String KEY_ID = "id";
    private static final String KEY_BALANCE = "balance";
    private static final String KEY_TOTAL_REVENUE = "totalRevenue";
    private static final String KEY_TOTAL_WAGES_PAID = "totalWagesPaid";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_ID, id.save(new CompoundTag()));
        tag.putLong(KEY_BALANCE, balance);
        tag.putLong(KEY_TOTAL_REVENUE, totalRevenue);
        tag.putLong(KEY_TOTAL_WAGES_PAID, totalWagesPaid);
        return tag;
    }

    public static Business load(CompoundTag tag, HolderLookup.Provider registries) {
        return new Business(
                BusinessId.load(tag.getCompound(KEY_ID)),
                tag.getLong(KEY_BALANCE),
                tag.getLong(KEY_TOTAL_REVENUE),
                tag.getLong(KEY_TOTAL_WAGES_PAID)
        );
    }
}
