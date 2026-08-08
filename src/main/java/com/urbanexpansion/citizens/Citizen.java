package com.urbanexpansion.citizens;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/**
 * Die Geldbörse eines Bürgers: Geld (= Vermögen, es gibt aktuell keine anderen Vermögenswerte),
 * Einkommen, Ausgaben (Phase 9). "Sparen" und "Konsum" sind laut CLAUDE.md spätere Erweiterungen.
 */
public final class Citizen {

    private final CitizenId id;
    private final String name;
    private long balance;
    private long totalIncome;
    private long totalExpenses;

    public Citizen(CitizenId id, String name, long balance, long totalIncome, long totalExpenses) {
        this.id = id;
        this.name = name;
        this.balance = balance;
        this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses;
    }

    public CitizenId id() {
        return id;
    }

    public String name() {
        return name;
    }

    public long balance() {
        return balance;
    }

    public long totalIncome() {
        return totalIncome;
    }

    public long totalExpenses() {
        return totalExpenses;
    }

    /**
     * Bucht eine Einnahme: erhöht Guthaben und {@link #totalIncome}. Keine Validierung — die
     * Business-Regeln (z. B. wer wann Lohn bekommt) gehören in {@code WageManager}, exakt das
     * Muster von {@code City#recordIncome} (Phase 4).
     */
    public void recordIncome(long amount) {
        balance += amount;
        totalIncome += amount;
    }

    /**
     * Bucht eine Ausgabe: verringert Guthaben, erhöht {@link #totalExpenses}. Keine Validierung.
     */
    public void recordExpense(long amount) {
        balance -= amount;
        totalExpenses += amount;
    }

    private static final String KEY_ID = "id";
    private static final String KEY_NAME = "name";
    private static final String KEY_BALANCE = "balance";
    private static final String KEY_TOTAL_INCOME = "totalIncome";
    private static final String KEY_TOTAL_EXPENSES = "totalExpenses";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_ID, id.save(new CompoundTag()));
        tag.putString(KEY_NAME, name);
        tag.putLong(KEY_BALANCE, balance);
        tag.putLong(KEY_TOTAL_INCOME, totalIncome);
        tag.putLong(KEY_TOTAL_EXPENSES, totalExpenses);
        return tag;
    }

    public static Citizen load(CompoundTag tag, HolderLookup.Provider registries) {
        return new Citizen(
                CitizenId.load(tag.getCompound(KEY_ID)),
                tag.getString(KEY_NAME),
                tag.getLong(KEY_BALANCE),
                tag.getLong(KEY_TOTAL_INCOME),
                tag.getLong(KEY_TOTAL_EXPENSES)
        );
    }
}
