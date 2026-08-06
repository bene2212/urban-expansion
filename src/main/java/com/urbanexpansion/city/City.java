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
 * <p>Enthält ausschliesslich die in Phase 1 ("Stadtgründung") vorgesehenen Daten. Steuern,
 * Einnahmen/Ausgaben und Grundstückskauf kommen erst in späteren Phasen hinzu.</p>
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

    public City(CityId id, UUID owner, String name, BlockPos center, long treasuryBalance, int startAreaRadiusChunks, long foundedAt) {
        this.id = id;
        this.owner = owner;
        this.name = name;
        this.center = center;
        this.treasuryBalance = treasuryBalance;
        this.startAreaRadiusChunks = startAreaRadiusChunks;
        this.foundedAt = foundedAt;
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

    public void setTreasuryBalance(long treasuryBalance) {
        this.treasuryBalance = treasuryBalance;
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

    public CompoundTag save(CompoundTag tag) {
        tag.put(KEY_ID, id.save(new CompoundTag()));
        tag.putUUID(KEY_OWNER, owner);
        tag.putString(KEY_NAME, name);
        tag.putLong(KEY_CENTER, center.asLong());
        tag.putLong(KEY_TREASURY, treasuryBalance);
        tag.putInt(KEY_START_AREA_RADIUS, startAreaRadiusChunks);
        tag.putLong(KEY_FOUNDED_AT, foundedAt);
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
                tag.getLong(KEY_FOUNDED_AT)
        );
    }
}
