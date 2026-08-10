package com.urbanexpansion.land;

import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.economy.EconomyManager;
import com.urbanexpansion.events.PlotClaimedEvent;
import com.urbanexpansion.events.PlotSoldEvent;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Fassade für den Zugriff auf {@link Plot}-Daten (Stadtparzellen). Der Plot ist die primäre,
 * spielerseitige Kauf-/Verwaltungseinheit für Grundstücke (siehe CLAUDE.md Grundstückssystem);
 * intern koordiniert diese Klasse lediglich das bestehende, chunk-granulare {@link LandManager}
 * (bzw. {@link MineColoniesClaimSync}) für jeden der {@code plotSizeChunks × plotSizeChunks}
 * Chunks eines Plots — Chunks bleiben reine "technische Weltstruktur" (siehe Plan), Preis-,
 * Limit- und Angrenzungsprüfungen laufen ausschliesslich auf Plot-Ebene.
 */
public final class PlotManager {

    private static final String DATA_ID = "urbanexpansion_plots";
    private static final SavedData.Factory<PlotSavedData> FACTORY =
            new SavedData.Factory<>(PlotSavedData::create, PlotSavedData::load);

    private PlotManager() {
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

    /**
     * Ergebnis eines Verkaufsversuchs, analog zu {@link PurchaseResult}.
     */
    public enum SaleResult {
        SUCCESS,
        NOT_OWNED,
        CANNOT_SELL_STARTING_PLOT,
        CITY_NOT_FOUND
    }

    public static Optional<PlotStatus> statusOf(MinecraftServer server, PlotId plotId) {
        Plot plot = data(server).plots().get(plotId);
        return plot == null ? Optional.empty() : Optional.of(plot.status());
    }

    public static Set<Plot> plotsOf(MinecraftServer server, CityId city) {
        Set<Plot> result = new LinkedHashSet<>();
        for (Plot plot : data(server).plots().values()) {
            if (plot.id().cityId().equals(city)) {
                result.add(plot);
            }
        }
        return result;
    }

    /**
     * Entfernt alle Plots einer Stadt aus der Buchführung (analog {@link LandManager#releaseAll},
     * das für die zugrundeliegenden Chunks separat aufgerufen wird).
     */
    public static void releaseAll(MinecraftServer server, CityId city) {
        boolean changed = data(server).plots().values().removeIf(plot -> plot.id().cityId().equals(city));
        if (changed) {
            data(server).setDirty();
        }
    }

    // ---------------------------------------------------------------------------------------
    // Koordinatenumrechnung Plot <-> Chunk, relativ zum Rathaus-Chunk der Stadt (Rathaus-Plot =
    // PlotId(cityId, 0, 0)). Siehe Plan: chunkOriginX = townHallChunkX + plotDx*plotSizeChunks -
    // plotSizeChunks/2 (für plotSizeChunks=3 exakt die Vorgabe minX=townHallChunkX-7/maxX=+7 bei
    // 5 Plots Gründungsbreite).
    // ---------------------------------------------------------------------------------------

    /** Der nordwestliche (kleinste x/z) Chunk der {@code plotSizeChunks × plotSizeChunks}-Gruppe eines Plots. */
    public static ChunkPos originChunkOf(PlotId plotId, ChunkPos townHallChunk, int plotSizeChunks) {
        int half = plotSizeChunks / 2;
        int originX = townHallChunk.x + plotId.plotDx() * plotSizeChunks - half;
        int originZ = townHallChunk.z + plotId.plotDz() * plotSizeChunks - half;
        return new ChunkPos(originX, originZ);
    }

    /** Alle Chunks, die zu einem Plot gehören. */
    public static Set<ChunkKey> chunksOf(PlotId plotId, ChunkPos townHallChunk, int plotSizeChunks) {
        ResourceKey<Level> dimension = plotId.cityId().dimension();
        ChunkPos origin = originChunkOf(plotId, townHallChunk, plotSizeChunks);
        Set<ChunkKey> chunks = new LinkedHashSet<>();
        for (int dx = 0; dx < plotSizeChunks; dx++) {
            for (int dz = 0; dz < plotSizeChunks; dz++) {
                chunks.add(new ChunkKey(dimension, new ChunkPos(origin.x + dx, origin.z + dz)));
            }
        }
        return chunks;
    }

    /** Der Plot, der {@code chunk} enthält. */
    public static PlotId plotContaining(CityId cityId, ChunkPos chunk, ChunkPos townHallChunk, int plotSizeChunks) {
        int half = plotSizeChunks / 2;
        int plotDx = Math.floorDiv((chunk.x - townHallChunk.x) + half, plotSizeChunks);
        int plotDz = Math.floorDiv((chunk.z - townHallChunk.z) + half, plotSizeChunks);
        return new PlotId(cityId, plotDx, plotDz);
    }

    // ---------------------------------------------------------------------------------------
    // Kauf-/Angrenzungslogik, analog zu LandManager, nur auf PlotId statt ChunkKey.
    // ---------------------------------------------------------------------------------------

    /**
     * Ob {@code plot} direkt (nord/süd/ost/west) an einen der {@code ownedPlots} angrenzt. Pure
     * Funktion (keine Server-Abhängigkeit), damit sie ohne laufenden Server testbar ist.
     */
    public static boolean isAdjacent(PlotId plot, Set<PlotId> ownedPlots) {
        return ownedPlots.contains(new PlotId(plot.cityId(), plot.plotDx() + 1, plot.plotDz()))
                || ownedPlots.contains(new PlotId(plot.cityId(), plot.plotDx() - 1, plot.plotDz()))
                || ownedPlots.contains(new PlotId(plot.cityId(), plot.plotDx(), plot.plotDz() + 1))
                || ownedPlots.contains(new PlotId(plot.cityId(), plot.plotDx(), plot.plotDz() - 1));
    }

    /**
     * Alle Plots, die direkt an mindestens einen der {@code ownedPlots} angrenzen, ohne selbst
     * darin enthalten zu sein. Pure Funktion — der Aufrufer filtert das Ergebnis gegen
     * {@link #statusOf} und das Plotlimit, z. B. um Kaufoptionen für die Grundstückskarte
     * zusammenzustellen.
     */
    public static Set<PlotId> adjacentCandidates(Set<PlotId> ownedPlots) {
        Set<PlotId> candidates = new LinkedHashSet<>();
        for (PlotId owned : ownedPlots) {
            for (PlotId neighbor : new PlotId[]{
                    new PlotId(owned.cityId(), owned.plotDx() + 1, owned.plotDz()),
                    new PlotId(owned.cityId(), owned.plotDx() - 1, owned.plotDz()),
                    new PlotId(owned.cityId(), owned.plotDx(), owned.plotDz() + 1),
                    new PlotId(owned.cityId(), owned.plotDx(), owned.plotDz() - 1)
            }) {
                if (!ownedPlots.contains(neighbor)) {
                    candidates.add(neighbor);
                }
            }
        }
        return candidates;
    }

    /**
     * Reine Entscheidungslogik für einen Kaufversuch, ohne jede Seiteneffekte oder Server-
     * Abhängigkeit — daher unabhängig testbar. {@link #purchase(MinecraftServer, CityId, PlotId)}
     * sammelt die Eingaben aus dem echten Zustand und führt bei {@link PurchaseResult#SUCCESS} die
     * eigentliche Buchung durch.
     */
    public static PurchaseResult evaluatePurchase(PlotId plot, Set<PlotId> ownedPlots, boolean alreadyOwned,
                                                   int maxPlotsPerCity, long treasuryBalance, long price) {
        if (alreadyOwned) {
            return PurchaseResult.ALREADY_OWNED;
        }
        if (!isAdjacent(plot, ownedPlots)) {
            return PurchaseResult.NOT_ADJACENT;
        }
        if (ownedPlots.size() >= maxPlotsPerCity) {
            return PurchaseResult.LIMIT_REACHED;
        }
        if (treasuryBalance < price) {
            return PurchaseResult.INSUFFICIENT_FUNDS;
        }
        return PurchaseResult.SUCCESS;
    }

    /**
     * Einfache Preisberechnung (siehe Vorgabe #6): Summe der bestehenden, chunk-genauen
     * {@link LandManager#priceOf} über alle Chunks des Plots. Spätere Erweiterungen (Distanz zum
     * Stadtzentrum, Terrain, wirtschaftliches Potenzial über den reinen Chunk-Land-Value hinaus)
     * gehören zu einem späteren, noch nicht beauftragten System.
     */
    public static long priceOf(MinecraftServer server, PlotId plotId, BlockPos cityCenter, int plotSizeChunks) {
        ChunkPos townHallChunk = new ChunkPos(cityCenter);
        long total = 0;
        for (ChunkKey chunk : chunksOf(plotId, townHallChunk, plotSizeChunks)) {
            total += LandManager.priceOf(server, chunk, cityCenter);
        }
        return total;
    }

    /**
     * Legt alle Plots des kostenlosen Gründungsgebiets ({@code city.startingAreaWidthChunks() ×
     * startingAreaHeightChunks()}, unterteilt in {@code plotSizeChunks × plotSizeChunks}-Gruppen)
     * als {@link PlotStatus#STARTING_CITY} an und beansprucht für jeden ihrer Chunks das
     * bestehende {@link LandManager#grantFree}/{@link MineColoniesClaimSync#claim} — identisches
     * Verhalten zu dem, was {@code ColonyLifecycleListener#reconcileStartArea} zuvor direkt selbst
     * tat, jetzt zusätzlich mit Plot-Buchführung. {@code city} muss bereits über
     * {@link CityManager#found} gegründet worden sein.
     */
    public static Set<Plot> grantStartingArea(MinecraftServer server, ServerLevel level, City city) {
        ChunkPos townHallChunk = new ChunkPos(city.center());
        int plotSize = city.plotSizeChunks();

        Set<Plot> granted = new LinkedHashSet<>();
        for (PlotId plotId : startingAreaPlotIds(city.id(), city.startingAreaWidthChunks(), city.startingAreaHeightChunks(), plotSize)) {
            long landValue = 0;
            for (ChunkKey chunk : chunksOf(plotId, townHallChunk, plotSize)) {
                LandManager.grantFree(server, city.id(), chunk);
                MineColoniesClaimSync.claim(level, chunk.pos(), city.id().colonyId());
                landValue += LandValueCalculator.calculate(
                        level.getChunk(chunk.pos().x, chunk.pos().z), city.center(), CommonConfig.LAND_VALUE
                ).total();
            }

            Plot plot = new Plot(plotId, PlotStatus.STARTING_CITY, 0L, landValue, System.currentTimeMillis());
            data(server).plots().put(plotId, plot);
            granted.add(plot);
        }
        data(server).setDirty();
        return granted;
    }

    /**
     * Alle Plot-Koordinaten des Gründungsgebiets ({@code startingAreaWidthChunks ×
     * startingAreaHeightChunks}, unterteilt in {@code plotSizeChunks}-Gruppen) — reine
     * Gitter-Berechnung ohne Server-Abhängigkeit, daher unabhängig testbar (siehe
     * {@link #grantStartingArea}, das diese Menge nutzt, um die tatsächlichen Chunks zu
     * beanspruchen).
     */
    public static Set<PlotId> startingAreaPlotIds(CityId cityId, int startingAreaWidthChunks, int startingAreaHeightChunks, int plotSizeChunks) {
        int plotsWide = Math.max(1, startingAreaWidthChunks / plotSizeChunks);
        int plotsHigh = Math.max(1, startingAreaHeightChunks / plotSizeChunks);
        int halfWide = plotsWide / 2;
        int halfHigh = plotsHigh / 2;

        Set<PlotId> ids = new LinkedHashSet<>();
        for (int plotDx = -halfWide; plotDx <= halfWide; plotDx++) {
            for (int plotDz = -halfHigh; plotDz <= halfHigh; plotDz++) {
                ids.add(new PlotId(cityId, plotDx, plotDz));
            }
        }
        return ids;
    }

    /**
     * Kauft einen Plot für {@code cityId}: prüft Besitz (sowohl auf Plot-Ebene für {@code cityId}
     * selbst, als auch je Chunk gegen {@link LandManager#ownerOf}, da {@link PlotId} die Stadt
     * bereits Teil ihrer Identität ist und ein plot-lokaler Besitzcheck allein einen von einer
     * ANDEREN Stadt bereits beanspruchten, physisch überlappenden Chunk nicht erkennen würde),
     * Angrenzung, Plotlimit und Guthaben. Bucht den Preis (siehe {@link #priceOf}) über
     * {@link EconomyManager#withdraw} von der Stadtkasse ab, beansprucht anschliessend alle
     * {@code plotSizeChunks × plotSizeChunks} Chunks des Plots über {@link LandManager#claimChunk}
     * und postet ein einzelnes {@link PlotClaimedEvent} (statt eines Events je Chunk).
     */
    public static PurchaseResult purchase(MinecraftServer server, CityId cityId, PlotId plotId) {
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return PurchaseResult.CITY_NOT_FOUND;
        }

        Set<PlotId> ownedPlots = new LinkedHashSet<>();
        for (Plot plot : plotsOf(server, cityId)) {
            ownedPlots.add(plot.id());
        }

        int plotSize = city.get().plotSizeChunks();
        ChunkPos townHallChunk = new ChunkPos(city.get().center());
        Set<ChunkKey> chunks = chunksOf(plotId, townHallChunk, plotSize);

        boolean alreadyOwned = statusOf(server, plotId).isPresent();
        if (!alreadyOwned) {
            for (ChunkKey chunk : chunks) {
                if (LandManager.ownerOf(server, chunk).isPresent()) {
                    alreadyOwned = true;
                    break;
                }
            }
        }

        long price = priceOf(server, plotId, city.get().center(), plotSize);
        PurchaseResult result = evaluatePurchase(
                plotId, ownedPlots, alreadyOwned,
                CommonConfig.LAND.maxPlotsPerCity.get(), city.get().treasuryBalance(), price
        );
        if (result != PurchaseResult.SUCCESS) {
            return result;
        }

        if (EconomyManager.withdraw(server, cityId, price) != EconomyManager.TransactionResult.SUCCESS) {
            return PurchaseResult.INSUFFICIENT_FUNDS;
        }

        long landValue = 0;
        for (ChunkKey chunk : chunks) {
            LandManager.claimChunk(server, cityId, chunk);
            ServerLevel level = server.getLevel(chunk.dimension());
            landValue += LandValueCalculator.calculate(
                    level.getChunk(chunk.pos().x, chunk.pos().z), city.get().center(), CommonConfig.LAND_VALUE
            ).total();
        }

        Plot plot = new Plot(plotId, PlotStatus.OWNED, price, landValue, System.currentTimeMillis());
        data(server).plots().put(plotId, plot);
        data(server).setDirty();

        NeoForge.EVENT_BUS.post(new PlotClaimedEvent(plot));

        return PurchaseResult.SUCCESS;
    }

    /**
     * Reine Entscheidungslogik für einen Verkaufsversuch, ohne jede Seiteneffekte oder Server-
     * Abhängigkeit — daher unabhängig testbar, analog zu {@link #evaluatePurchase}. Nur
     * {@link PlotStatus#OWNED} (gekaufte, nicht kostenlose Start-) Plots dürfen verkauft werden,
     * damit ein Verkauf niemals das Gründungsgebiet einer Stadt auflösen kann.
     */
    public static SaleResult evaluateSale(PlotStatus status) {
        if (status == null) {
            return SaleResult.NOT_OWNED;
        }
        if (status == PlotStatus.STARTING_CITY) {
            return SaleResult.CANNOT_SELL_STARTING_PLOT;
        }
        return SaleResult.SUCCESS;
    }

    /**
     * Aktuell zu erwartende Rückerstattung beim Verkauf des Plots ({@code config:
     * land.sellRefundShare} des ursprünglichen Kaufpreises), oder 0 falls der Plot nicht existiert
     * oder nicht verkäuflich ist. Für die Preisanzeige VOR dem eigentlichen Verkauf gedacht (siehe
     * {@code LandCommand#sell}, {@code ui.ServerPlotSaleHandler}), analog zu {@link #priceOf} für
     * Käufe. Wird intern auch von {@link #sell} genutzt, damit die Formel an einer Stelle steht.
     */
    public static long refundOf(MinecraftServer server, PlotId plotId) {
        Plot plot = data(server).plots().get(plotId);
        if (plot == null || evaluateSale(plot.status()) != SaleResult.SUCCESS) {
            return 0L;
        }
        return Math.round(plot.purchasePrice() * CommonConfig.LAND.sellRefundShare.get());
    }

    /**
     * Verkauft einen zuvor gekauften Plot: gibt bei Erfolg alle {@code plotSizeChunks ×
     * plotSizeChunks} Chunks über {@link LandManager#releaseChunk} frei, entfernt den {@link Plot}-
     * Datensatz, zahlt eine Rückerstattung ({@code config: land.sellRefundShare} des ursprünglichen
     * Kaufpreises) über {@link EconomyManager#deposit} und postet ein einzelnes
     * {@link PlotSoldEvent}. Prüft absichtlich KEINE Konnektivität (ob der Verkauf die restliche
     * Stadt in unzusammenhängende Teile zerlegen würde) — bewusste Vereinfachung für diesen
     * Durchgang.
     */
    public static SaleResult sell(MinecraftServer server, CityId cityId, PlotId plotId) {
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return SaleResult.CITY_NOT_FOUND;
        }

        Plot plot = data(server).plots().get(plotId);
        SaleResult result = evaluateSale(plot == null ? null : plot.status());
        if (result != SaleResult.SUCCESS) {
            return result;
        }

        long refund = refundOf(server, plotId);

        ChunkPos townHallChunk = new ChunkPos(city.get().center());
        for (ChunkKey chunk : chunksOf(plotId, townHallChunk, city.get().plotSizeChunks())) {
            LandManager.releaseChunk(server, chunk);
        }

        data(server).plots().remove(plotId);
        data(server).setDirty();

        EconomyManager.deposit(server, cityId, refund);

        NeoForge.EVENT_BUS.post(new PlotSoldEvent(plot, refund));

        return SaleResult.SUCCESS;
    }

    private static PlotSavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
