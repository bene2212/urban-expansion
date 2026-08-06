package com.urbanexpansion.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Eine Stadt: 1:1 mit einer MineColonies-Kolonie verknüpft (siehe {@link CityId}).
 *
 * <p>Die Stadtkasse ({@link #treasuryBalance}) lebt bewusst hier statt in einer eigenen
 * Wirtschafts-Datenstruktur (1 Stadt = 1 Kasse, gleicher Lebenszyklus). Die Regeln, wer Geld
 * bewegen darf, gehören ins {@code economy}-Modul ({@code EconomyManager}); diese Klasse bietet
 * dafür nur die rohen, unvalidierten Mutatoren {@link #recordIncome} und {@link #recordExpense}.</p>
 */
public final class City {

    private final CityId id;
    private final UUID owner;
    private final BlockPos center;
    private final long foundedAt;

    /**
     * Anzahl Chunks um {@link #center}, die bei Gründung kostenlos gehören (Radius 1 = 3×3).
     * Wird bei Gründung aus der Konfiguration übernommen und danach nicht mehr verändert, damit
     * spätere Config-Änderungen bereits gegründete Städte nicht nachträglich verkleinern.
     */
    private final int startAreaRadiusChunks;

    private String name;
    private long treasuryBalance;
    private long totalIncome;
    private long totalExpenses;

    public City(CityId id, UUID owner, String name, BlockPos center, long treasuryBalance, int startAreaRadiusChunks,
                long foundedAt, long totalIncome, long totalExpenses) {
        this.id = id;
        this.owner = owner;
        this.name = name;
        this.center = center;
        this.treasuryBalance = treasuryBalance;
        this.startAreaRadiusChunks = startAreaRadiusChunks;
        this.foundedAt = foundedAt;
        this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses;
    }

    public CityId id() {
        return id;
    }

    public UUID owner() {
        return owner;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BlockPos center() {
        return center;
    }

    public long treasuryBalance() {
        return treasuryBalance;
    }

    public long totalIncome() {
        return totalIncome;
    }

    public long totalExpenses() {
        return totalExpenses;
    }

    /**
     * Bucht eine Einnahme: erhöht Kasse und {@link #totalIncome}. Keine Validierung — ob eine
     * Buchung überhaupt zulässig ist, entscheidet der aufrufende Service (z. B.
     * {@code EconomyManager}).
     */
    public void recordIncome(long amount) {
        treasuryBalance += amount;
        totalIncome += amount;
    }

    /**
     * Bucht eine Ausgabe: verringert Kasse, erhöht {@link #totalExpenses}. Keine Validierung (z. B.
     * ob genug Guthaben vorhanden ist) — das prüft der aufrufende Service vorher.
     */
    public void recordExpense(long amount) {
        treasuryBalance -= amount;
        totalExpenses += amount;
    }

    public int startAreaRadiusChunks() {
        return startAreaRadiusChunks;
    }

    public long foundedAt() {
        return foundedAt;
    }

    /**
     * Das kostenlose Startgebiet als Menge von Chunks: ein Quadrat aus
     * {@code (2 * startAreaRadiusChunks + 1)}² Chunks um {@link #center}.
     */
    public Set<ChunkPos> startAreaChunks() {
        ChunkPos centerChunk = new ChunkPos(center);
        Set<ChunkPos> chunks = new HashSet<>();
        for (int dx = -startAreaRadiusChunks; dx <= startAreaRadiusChunks; dx++) {
            for (int dz = -startAreaRadiusChunks; dz <= startAreaRadiusChunks; dz++) {
                chunks.add(new ChunkPos(centerChunk.x + dx, centerChunk.z + dz));
            }
        }
        return chunks;
    }

    private static final String KEY_ID = "id";
    private static final String KEY_OWNER = "owner";
    private static final String KEY_NAME = "name";
    private static final String KEY_CENTER = "center";
    private static final String KEY_TREASURY = "treasury";
    private static final String KEY_START_AREA_RADIUS = "startAreaRadiusChunks";
    private static final String KEY_FOUNDED_AT = "foundedAt";
    private static final String KEY_TOTAL_INCOME = "totalIncome";
    private static final String KEY_TOTAL_EXPENSES = "totalExpenses";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_ID, id.save(new CompoundTag()));
        tag.putUUID(KEY_OWNER, owner);
        tag.putString(KEY_NAME, name);
        tag.putLong(KEY_CENTER, center.asLong());
        tag.putLong(KEY_TREASURY, treasuryBalance);
        tag.putInt(KEY_START_AREA_RADIUS, startAreaRadiusChunks);
        tag.putLong(KEY_FOUNDED_AT, foundedAt);
        tag.putLong(KEY_TOTAL_INCOME, totalIncome);
        tag.putLong(KEY_TOTAL_EXPENSES, totalExpenses);
        return tag;
    }

    public static City load(CompoundTag tag, HolderLookup.Provider registries) {
        CityId id = CityId.load(tag.getCompound(KEY_ID));
        return new City(
                id,
                tag.getUUID(KEY_OWNER),
                tag.getString(KEY_NAME),
                BlockPos.of(tag.getLong(KEY_CENTER)),
                tag.getLong(KEY_TREASURY),
                tag.getInt(KEY_START_AREA_RADIUS),
                tag.getLong(KEY_FOUNDED_AT),
                tag.getLong(KEY_TOTAL_INCOME),
                tag.getLong(KEY_TOTAL_EXPENSES)
        );
    }
}
