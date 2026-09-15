package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Fassade für den Zugriff auf {@link LandPlot}-Daten (Grundstücke). Fachmodule sollen
 * ausschliesslich über diese Klasse mit Grundstücken arbeiten, statt selbst mit
 * {@link LandSavedData} zu hantieren.
 */
public final class LandManager {

    private static final String DATA_ID = "urbanexpansion_land";
    private static final SavedData.Factory<LandSavedData> FACTORY =
            new SavedData.Factory<>(LandSavedData::create, LandSavedData::load);

    private LandManager() {
    }

    public static Optional<CityId> ownerOf(MinecraftServer server, ChunkKey chunk) {
        LandPlot plot = data(server).plots().get(chunk);
        return plot == null ? Optional.empty() : Optional.of(plot.owner());
    }

    public static Set<LandPlot> plotsOf(MinecraftServer server, CityId city) {
        Set<LandPlot> result = new LinkedHashSet<>();
        for (LandPlot plot : data(server).plots().values()) {
            if (plot.owner().equals(city)) {
                result.add(plot);
            }
        }
        return result;
    }

    /**
     * Entfernt alle Grundstücke einer Stadt aus der Buchführung (nicht aus MineColonies selbst —
     * die Kolonie samt ihrer Chunk-Claims wird von MineColonies bereits selbst aufgeräumt, wenn
     * dieser Aufruf durch eine Kolonie-Löschung ausgelöst wird).
     */
    public static void releaseAll(MinecraftServer server, CityId city) {
        boolean changed = data(server).plots().values().removeIf(plot -> plot.owner().equals(city));
        if (changed) {
            data(server).setDirty();
        }
    }

    /**
     * Trägt einen Chunk als Grundstück von {@code city} ein und synchronisiert die MineColonies-
     * Chunk-Claim-Capability — ohne Preis-/Limit-/Guthabenprüfung und ohne ein Event zu posten. Das
     * Posten eines passenden Events bleibt Sache des Aufrufers: {@code PlotManager#purchase} ruft
     * diese Methode neunmal auf (einmal je Chunk eines 3×3-Plots) und postet anschliessend ein
     * einzelnes, plot-granulares {@code PlotClaimedEvent}, statt neun einzelner Chunk-Events.
     * Gibt {@link Optional#empty()} zurück, wenn Dimension oder MineColonies-Claim nicht sicher
     * verfügbar sind; in diesem Fall wird kein eigener Chunkdatensatz geschrieben.
     */
    public static Optional<LandPlot> claimChunk(MinecraftServer server, CityId cityId, ChunkKey chunk) {
        ServerLevel level = server.getLevel(chunk.dimension());
        if (level == null || !MineColoniesClaimSync.claim(level, chunk.pos(), cityId.colonyId())) {
            return Optional.empty();
        }
        return Optional.of(record(server, cityId, chunk));
    }

    /**
     * Kehrt {@link #claimChunk} um: entfernt den Chunk aus der Grundstücksbuchführung und hebt die
     * MineColonies-Chunk-Claim-Capability wieder auf. Ohne Rückerstattung/Event — das ist Sache des
     * Aufrufers (siehe {@code PlotManager#sell}, das diese Methode je Chunk eines verkauften Plots
     * aufruft und anschliessend eine einzelne Rückerstattung bucht und ein
     * {@code PlotSoldEvent} postet).
     */
    public static void releaseChunk(MinecraftServer server, ChunkKey chunk) {
        if (data(server).plots().remove(chunk) != null) {
            data(server).setDirty();
        }
        MineColoniesClaimSync.unclaim(server.getLevel(chunk.dimension()), chunk.pos());
    }

    /**
     * Berechnet den aktuellen Kaufpreis eines Chunks anhand seines Land Value (siehe
     * {@link LandValueCalculator}), relativ zu {@code cityCenter} (üblicherweise
     * {@code City#center()}). Funktioniert auch für noch nicht gekaufte Chunks, damit der Preis
     * vor dem Kauf angezeigt werden kann. {@code roadBlocks} vom Aufrufer aufgelöst (siehe
     * {@link LandValueCalculator#calculate}), damit es bei Aufrufen über mehrere Chunks (siehe
     * {@code PlotManager#priceOf}) nicht je Chunk neu aus der Config aufgelöst werden muss.
     */
    public static long priceOf(MinecraftServer server, ChunkKey chunk, BlockPos cityCenter, Set<Block> roadBlocks) {
        ServerLevel level = server.getLevel(chunk.dimension());
        LevelChunk levelChunk = level.getChunk(chunk.pos().x, chunk.pos().z);
        int landValue = LandValueCalculator.calculate(levelChunk, cityCenter, roadBlocks, CommonConfig.LAND_VALUE).total();
        long price = landValue * CommonConfig.LAND_VALUE.coinsPerLandValuePoint.get();
        return Math.max(price, CommonConfig.LAND_VALUE.minPrice.get());
    }

    /**
     * Trägt einen Chunk kostenlos als Grundstück von {@code city} ein, ohne Angrenzungs-/Limit-/
     * Guthabenprüfung. Ausschliesslich für das kostenlose Startgebiet bei Stadtgründung gedacht
     * (siehe {@code ColonyLifecycleListener}).
     */
    public static LandPlot grantFree(MinecraftServer server, CityId cityId, ChunkKey chunk) {
        return record(server, cityId, chunk);
    }

    private static LandPlot record(MinecraftServer server, CityId cityId, ChunkKey chunk) {
        LandPlot plot = new LandPlot(chunk, cityId, System.currentTimeMillis());
        data(server).plots().put(chunk, plot);
        data(server).setDirty();
        return plot;
    }

    private static LandSavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
