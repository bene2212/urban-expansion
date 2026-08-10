package com.urbanexpansion.city;

import com.urbanexpansion.config.CommonConfig;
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
     * Größe des kostenlosen Gründungsgebiets (Breite/Höhe in Chunks, z. B. 15x15) und die
     * Kantenlänge einer Stadtparzelle (Plot, z. B. 3 Chunks) — siehe {@code
     * com.urbanexpansion.land.PlotManager}. Werden bei Gründung aus der Konfiguration
     * übernommen und danach nicht mehr verändert, damit spätere Config-Änderungen bereits
     * gegründete Städte nicht nachträglich verkleinern oder ihr Plot-Raster verschieben.
     */
    private final int startingAreaWidthChunks;
    private final int startingAreaHeightChunks;
    private final int plotSizeChunks;

    private String name;
    private long treasuryBalance;
    private long totalIncome;
    private long totalExpenses;

    public City(CityId id, UUID owner, String name, BlockPos center, long treasuryBalance,
                int startingAreaWidthChunks, int startingAreaHeightChunks, int plotSizeChunks,
                long foundedAt, long totalIncome, long totalExpenses) {
        this.id = id;
        this.owner = owner;
        this.name = name;
        this.center = center;
        this.treasuryBalance = treasuryBalance;
        this.startingAreaWidthChunks = startingAreaWidthChunks;
        this.startingAreaHeightChunks = startingAreaHeightChunks;
        this.plotSizeChunks = plotSizeChunks;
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

    public int startingAreaWidthChunks() {
        return startingAreaWidthChunks;
    }

    public int startingAreaHeightChunks() {
        return startingAreaHeightChunks;
    }

    /**
     * Kantenlänge (in Chunks) einer Stadtparzelle dieser Stadt — der zur Gründungszeit
     * eingefrorene Snapshot von {@code config: city.plotSizeChunks}, siehe
     * {@code com.urbanexpansion.land.PlotManager} für die Chunk↔Plot-Umrechnung, die darauf
     * aufbaut.
     */
    public int plotSizeChunks() {
        return plotSizeChunks;
    }

    public long foundedAt() {
        return foundedAt;
    }

    /**
     * Das kostenlose Gründungsgebiet als Menge von Chunks: ein Rechteck aus
     * {@link #startingAreaWidthChunks} × {@link #startingAreaHeightChunks} Chunks um
     * {@link #center}, das Rathaus-Chunk liegt mittig (bei ungerader Breite/Höhe exakt mittig).
     */
    public Set<ChunkPos> startAreaChunks() {
        ChunkPos centerChunk = new ChunkPos(center);
        int halfWidth = startingAreaWidthChunks / 2;
        int halfHeight = startingAreaHeightChunks / 2;
        Set<ChunkPos> chunks = new HashSet<>();
        for (int dx = -halfWidth; dx <= halfWidth; dx++) {
            for (int dz = -halfHeight; dz <= halfHeight; dz++) {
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
    private static final String KEY_STARTING_AREA_WIDTH = "startingAreaWidthChunks";
    private static final String KEY_STARTING_AREA_HEIGHT = "startingAreaHeightChunks";
    private static final String KEY_PLOT_SIZE = "plotSizeChunks";
    private static final String KEY_FOUNDED_AT = "foundedAt";
    private static final String KEY_TOTAL_INCOME = "totalIncome";
    private static final String KEY_TOTAL_EXPENSES = "totalExpenses";

    /** NBT-Schlüssel des alten, radiusbasierten Startgebiets (vor der 15x15/Plot-Umstellung). */
    private static final String KEY_LEGACY_START_AREA_RADIUS = "startAreaRadiusChunks";

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_ID, id.save(new CompoundTag()));
        tag.putUUID(KEY_OWNER, owner);
        tag.putString(KEY_NAME, name);
        tag.putLong(KEY_CENTER, center.asLong());
        tag.putLong(KEY_TREASURY, treasuryBalance);
        tag.putInt(KEY_STARTING_AREA_WIDTH, startingAreaWidthChunks);
        tag.putInt(KEY_STARTING_AREA_HEIGHT, startingAreaHeightChunks);
        tag.putInt(KEY_PLOT_SIZE, plotSizeChunks);
        tag.putLong(KEY_FOUNDED_AT, foundedAt);
        tag.putLong(KEY_TOTAL_INCOME, totalIncome);
        tag.putLong(KEY_TOTAL_EXPENSES, totalExpenses);
        return tag;
    }

    /**
     * Lädt eine Stadt aus NBT. Städte, die vor der 15x15/Plot-Umstellung gegründet wurden, haben
     * nur das alte {@link #KEY_LEGACY_START_AREA_RADIUS}-Feld — daraus wird ein äquivalentes
     * Breite/Höhe-Gebiet abgeleitet (Plotgröße 1, d. h. jeder Chunk bleibt sein eigener Plot),
     * damit solche Städte weiterhin ladbar bleiben, ohne rückwirkend Chunks zu verlieren. Eine
     * automatische Umgruppierung bereits einzeln gekaufter Chunks in ein sauberes 3x3-Plot-Raster
     * erfolgt bewusst nicht (siehe README) — für volle Konsistenz mit dem neuen System wird eine
     * neu gegründete Stadt empfohlen.
     */
    public static City load(CompoundTag tag, HolderLookup.Provider registries) {
        CityId id = CityId.load(tag.getCompound(KEY_ID));

        int width;
        int height;
        int plotSize;
        if (tag.contains(KEY_STARTING_AREA_WIDTH)) {
            width = tag.getInt(KEY_STARTING_AREA_WIDTH);
            height = tag.getInt(KEY_STARTING_AREA_HEIGHT);
            plotSize = tag.getInt(KEY_PLOT_SIZE);
        } else if (tag.contains(KEY_LEGACY_START_AREA_RADIUS)) {
            int legacyRadius = tag.getInt(KEY_LEGACY_START_AREA_RADIUS);
            width = 2 * legacyRadius + 1;
            height = width;
            plotSize = 1;
        } else {
            width = CommonConfig.CITY.startingAreaWidthChunks.getDefault();
            height = CommonConfig.CITY.startingAreaHeightChunks.getDefault();
            plotSize = CommonConfig.CITY.plotSizeChunks.getDefault();
        }

        return new City(
                id,
                tag.getUUID(KEY_OWNER),
                tag.getString(KEY_NAME),
                BlockPos.of(tag.getLong(KEY_CENTER)),
                tag.getLong(KEY_TREASURY),
                width, height, plotSize,
                tag.getLong(KEY_FOUNDED_AT),
                tag.getLong(KEY_TOTAL_INCOME),
                tag.getLong(KEY_TOTAL_EXPENSES)
        );
    }
}
