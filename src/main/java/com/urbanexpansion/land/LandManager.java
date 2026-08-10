package com.urbanexpansion.land;

import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.economy.EconomyManager;
import com.urbanexpansion.events.LandClaimedEvent;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;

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

    /**
     * Ergebnis eines Kaufversuchs. Fehlerfälle sind reguläre Werte statt Exceptions, damit
     * aufrufende Befehle passende Rückmeldungen zeigen können, statt hart abzubrechen.
     */
    public enum PurchaseResult {
        SUCCESS,
        ALREADY_OWNED,
        NOT_ADJACENT,
        LIMIT_REACHED,
        INSUFFICIENT_FUNDS,
        CITY_NOT_FOUND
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
     * Ob {@code chunk} direkt (nord/süd/ost/west) an einen der {@code ownedChunks} angrenzt. Pure
     * Funktion (keine Server-Abhängigkeit), damit sie ohne laufenden Server testbar ist.
     */
    public static boolean isAdjacent(ChunkKey chunk, Set<ChunkKey> ownedChunks) {
        ChunkPos pos = chunk.pos();
        return ownedChunks.contains(new ChunkKey(chunk.dimension(), new ChunkPos(pos.x + 1, pos.z)))
                || ownedChunks.contains(new ChunkKey(chunk.dimension(), new ChunkPos(pos.x - 1, pos.z)))
                || ownedChunks.contains(new ChunkKey(chunk.dimension(), new ChunkPos(pos.x, pos.z + 1)))
                || ownedChunks.contains(new ChunkKey(chunk.dimension(), new ChunkPos(pos.x, pos.z - 1)));
    }

    /**
     * Alle Chunks, die direkt an mindestens einen der {@code ownedChunks} angrenzen, ohne selbst
     * darin enthalten zu sein. Pure Funktion (keine Server-Abhängigkeit, kein Wissen darüber, ob
     * ein Kandidat schon jemand anderem gehört) — der Aufrufer filtert das Ergebnis gegen
     * {@link #ownerOf} und das Chunklimit, z. B. um Kaufoptionen für die Grundstückskarte
     * zusammenzustellen.
     */
    public static Set<ChunkKey> adjacentCandidates(Set<ChunkKey> ownedChunks) {
        Set<ChunkKey> candidates = new LinkedHashSet<>();
        for (ChunkKey owned : ownedChunks) {
            ChunkPos pos = owned.pos();
            for (ChunkPos neighborPos : new ChunkPos[]{
                    new ChunkPos(pos.x + 1, pos.z), new ChunkPos(pos.x - 1, pos.z),
                    new ChunkPos(pos.x, pos.z + 1), new ChunkPos(pos.x, pos.z - 1)
            }) {
                ChunkKey neighbor = new ChunkKey(owned.dimension(), neighborPos);
                if (!ownedChunks.contains(neighbor)) {
                    candidates.add(neighbor);
                }
            }
        }
        return candidates;
    }

    /**
     * Reine Entscheidungslogik für einen Kaufversuch, ohne jede Seiteneffekte oder Server-
     * Abhängigkeit — daher unabhängig testbar. {@link #purchase(MinecraftServer, CityId, ChunkKey)}
     * sammelt die Eingaben aus dem echten Zustand und führt bei {@link PurchaseResult#SUCCESS} die
     * eigentliche Buchung durch.
     */
    public static PurchaseResult evaluatePurchase(ChunkKey chunk, Set<ChunkKey> ownedChunks, boolean alreadyOwnedByAnyone,
                                                   int maxChunksPerCity, long treasuryBalance, long price) {
        if (alreadyOwnedByAnyone) {
            return PurchaseResult.ALREADY_OWNED;
        }
        if (!isAdjacent(chunk, ownedChunks)) {
            return PurchaseResult.NOT_ADJACENT;
        }
        if (ownedChunks.size() >= maxChunksPerCity) {
            return PurchaseResult.LIMIT_REACHED;
        }
        if (treasuryBalance < price) {
            return PurchaseResult.INSUFFICIENT_FUNDS;
        }
        return PurchaseResult.SUCCESS;
    }

    /**
     * Kauft einen Chunk für {@code city}: prüft Besitz, Angrenzung, Chunklimit und Guthaben,
     * bucht den nach Land Value berechneten Preis (siehe {@link #priceOf}) über
     * {@link EconomyManager#withdraw} von der Stadtkasse ab, trägt das Grundstück ein und
     * synchronisiert bei Erfolg die MineColonies-Chunk-Claim-Capability
     * ({@link MineColoniesClaimSync}) sowie das Posten von {@link LandClaimedEvent} — analog dazu,
     * wie {@code LoanManager}/{@code TaxManager} ihre Nebenwirkungen ebenfalls selbst übernehmen,
     * statt sie dem Aufrufer zu überlassen. Dadurch nutzen sowohl der Chat-Befehl
     * ({@code LandCommand}) als auch der Kartenklick ({@code ServerLandPurchaseHandler}) exakt
     * denselben, vollständigen Kaufvorgang.
     */
    public static PurchaseResult purchase(MinecraftServer server, CityId cityId, ChunkKey chunk) {
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return PurchaseResult.CITY_NOT_FOUND;
        }

        Set<ChunkKey> ownedChunks = new LinkedHashSet<>();
        for (LandPlot plot : plotsOf(server, cityId)) {
            ownedChunks.add(plot.chunk());
        }

        long price = priceOf(server, chunk, city.get().center());
        PurchaseResult result = evaluatePurchase(
                chunk, ownedChunks, ownerOf(server, chunk).isPresent(),
                CommonConfig.LAND.maxChunksPerCity.get(), city.get().treasuryBalance(), price
        );
        if (result != PurchaseResult.SUCCESS) {
            return result;
        }

        if (EconomyManager.withdraw(server, cityId, price) != EconomyManager.TransactionResult.SUCCESS) {
            return PurchaseResult.INSUFFICIENT_FUNDS;
        }
        LandPlot plot = claimChunk(server, cityId, chunk);
        NeoForge.EVENT_BUS.post(new LandClaimedEvent(plot));

        return PurchaseResult.SUCCESS;
    }

    /**
     * Trägt einen Chunk als Grundstück von {@code city} ein und synchronisiert die MineColonies-
     * Chunk-Claim-Capability — ohne Preis-/Limit-/Guthabenprüfung und ohne ein Event zu posten. Das
     * Posten eines passenden Events bleibt Sache des Aufrufers: {@link #purchase} postet nach
     * einem einzelnen Chunk-Kauf ein {@link LandClaimedEvent}, während
     * {@code PlotManager#purchase} diese Methode neunmal (einmal je Chunk eines 3×3-Plots) aufruft
     * und anschliessend ein einzelnes, plot-granulares {@code PlotClaimedEvent} postet, statt neun
     * einzelner {@link LandClaimedEvent}s.
     */
    public static LandPlot claimChunk(MinecraftServer server, CityId cityId, ChunkKey chunk) {
        LandPlot plot = record(server, cityId, chunk);
        MineColoniesClaimSync.claim(server.getLevel(chunk.dimension()), chunk.pos(), cityId.colonyId());
        return plot;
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
     * vor dem Kauf angezeigt werden kann.
     */
    public static long priceOf(MinecraftServer server, ChunkKey chunk, BlockPos cityCenter) {
        ServerLevel level = server.getLevel(chunk.dimension());
        LevelChunk levelChunk = level.getChunk(chunk.pos().x, chunk.pos().z);
        int landValue = LandValueCalculator.calculate(levelChunk, cityCenter, CommonConfig.LAND_VALUE).total();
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
