package com.urbanexpansion.land;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.mojang.logging.LogUtils;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.economy.EconomyManager;
import com.urbanexpansion.events.PlotClaimedEvent;
import com.urbanexpansion.events.PlotSoldEvent;
import com.urbanexpansion.infrastructure.SupplyCalculator;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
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

    private static final Logger LOGGER = LogUtils.getLogger();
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
        CLAIM_FAILED,
        CITY_NOT_FOUND
    }

    /**
     * Ergebnis eines Verkaufsversuchs, analog zu {@link PurchaseResult}.
     */
    public enum SaleResult {
        SUCCESS,
        NOT_OWNED,
        CANNOT_SELL_STARTING_PLOT,
        WOULD_DISCONNECT_CITY,
        PROTECTED_BUILDING,
        PROTECTED_WORK_ORDER,
        RELEASE_FAILED,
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

    /** Nur die {@link PlotId}s von {@link #plotsOf(MinecraftServer, CityId)} — für Angrenzungs-/
     * Konnektivitätsprüfungen (siehe {@link #purchase}, {@link #sell}), die keine vollen
     * {@link Plot}-Datensätze brauchen. */
    private static Set<PlotId> ownedPlotIdsOf(MinecraftServer server, CityId city) {
        Set<PlotId> ids = new LinkedHashSet<>();
        for (Plot plot : plotsOf(server, city)) {
            ids.add(plot.id());
        }
        return ids;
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
     * Reine Berechnung des tatsächlichen Plotlimits: {@code baseMaxPlots} (Rathaus-Level 1) plus
     * {@code bonusPlotsPerLevel} je Rathaus-Level oberhalb von Level 1 — CLAUDE.md: "Optional kann
     * [die maximale Plotzahl] zusätzlich vom Rathaus-Level abhängen." {@code bonusPlotsPerLevel=0}
     * (Default deaktiviert, siehe {@code config: land.plotsPerTownHallLevel}) reduziert das auf das
     * bisherige, reine Fixlimit.
     */
    public static int effectiveMaxPlots(int baseMaxPlots, int townHallLevel, int bonusPlotsPerLevel) {
        int bonusLevels = Math.max(0, townHallLevel - 1);
        return baseMaxPlots + bonusLevels * bonusPlotsPerLevel;
    }

    /**
     * Rathaus-Level von {@code colony}, oder 1 falls (noch) kein Rathaus existiert — sicherer
     * Fallback, der {@link #effectiveMaxPlots} auf das reine Basislimit reduziert, statt
     * abzustürzen (ein Rathaus sollte zwar immer existieren, sobald überhaupt eine {@link City}
     * gefunden wurde, aber MineColonies liefert hier technisch trotzdem {@code null} zurück,
     * solange das Rathaus-Gebäude z. B. gerade neu geladen wird).
     */
    public static int townHallLevelOf(IColony colony) {
        IBuilding townHall = colony.getServerBuildingManager().getTownHall();
        return townHall == null ? 1 : townHall.getBuildingLevel();
    }

    /**
     * Reine Entscheidungslogik für einen Kaufversuch, ohne jede Seiteneffekte oder Server-
     * Abhängigkeit — daher unabhängig testbar. {@link #purchase(MinecraftServer, CityId, PlotId)}
     * sammelt die Eingaben aus dem echten Zustand (inkl. {@link #effectiveMaxPlots}) und führt bei
     * {@link PurchaseResult#SUCCESS} die eigentliche Buchung durch.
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
     * {@link LandManager#priceOf} über alle Chunks des Plots. Spätere Erweiterungen (wirtschaftliches
     * Potenzial über den reinen Chunk-Land-Value hinaus) gehören zu einem späteren, noch nicht
     * beauftragten System.
     */
    public static long priceOf(MinecraftServer server, PlotId plotId, BlockPos cityCenter, int plotSizeChunks) {
        ChunkPos townHallChunk = new ChunkPos(cityCenter);
        Set<Block> roadBlocks = SupplyCalculator.roadBlocks();
        long total = 0;
        for (ChunkKey chunk : chunksOf(plotId, townHallChunk, plotSizeChunks)) {
            total += LandManager.priceOf(server, chunk, cityCenter, roadBlocks);
        }
        return total;
    }

    /** Land-Value-Score eines einzelnen Chunks (siehe {@link LandValueCalculator}) — gemeinsam
     * genutzt von {@link #grantStartingArea}, {@link #purchase}, {@link #refreshLandValues} (über
     * {@link #landValueOfChunk}, nur die Summe) und {@link #scoreOf} (volle Faktor-Aufschlüsselung). */
    private static LandValueCalculator.Score scoreOfChunk(ServerLevel level, ChunkKey chunk, BlockPos cityCenter, Set<Block> roadBlocks) {
        return LandValueCalculator.calculate(
                level.getChunk(chunk.pos().x, chunk.pos().z), cityCenter, roadBlocks, CommonConfig.LAND_VALUE
        );
    }

    private static long landValueOfChunk(ServerLevel level, ChunkKey chunk, BlockPos cityCenter, Set<Block> roadBlocks) {
        return scoreOfChunk(level, chunk, cityCenter, roadBlocks).total();
    }

    /** Summe von {@link #landValueOfChunk} über alle Chunks eines Plots — der Wert, der als
     * {@link Plot#landValue()} gespeichert wird. */
    private static long landValueOfPlot(ServerLevel level, PlotId plotId, ChunkPos townHallChunk, int plotSizeChunks, BlockPos cityCenter, Set<Block> roadBlocks) {
        long total = 0;
        for (ChunkKey chunk : chunksOf(plotId, townHallChunk, plotSizeChunks)) {
            total += landValueOfChunk(level, chunk, cityCenter, roadBlocks);
        }
        return total;
    }

    /**
     * Land-Value-Score eines Plots, faktorweise über ALLE seine Chunks aufsummiert (siehe
     * {@link LandValueCalculator.Score#plus}) — für die Preis-Aufschlüsselung im
     * Grundstückdetails-Panel ({@code com.urbanexpansion.network.LandValueBreakdown}), analog zu
     * {@link #priceOf}, das denselben Chunk-Satz zu einem einzelnen Münzpreis verdichtet. Absichtlich
     * NICHT nur den Mittel-Chunk auswerten (wie {@code com.urbanexpansion.ui.PlotsCommand#computeFeatures}
     * es für die günstigeren Merkmals-Badges tut) — die hier gezeigten Punkte müssen exakt zum
     * angezeigten Gesamtpreis passen, sonst wirkt die Aufschlüsselung falsch/misstrauisch.
     */
    public static LandValueCalculator.Score scoreOf(MinecraftServer server, PlotId plotId, BlockPos cityCenter, int plotSizeChunks) {
        ChunkPos townHallChunk = new ChunkPos(cityCenter);
        ServerLevel level = server.getLevel(plotId.cityId().dimension());
        Set<Block> roadBlocks = SupplyCalculator.roadBlocks();

        LandValueCalculator.Score total = new LandValueCalculator.Score(0, 0, 0, 0, 0);
        for (ChunkKey chunk : chunksOf(plotId, townHallChunk, plotSizeChunks)) {
            total = total.plus(scoreOfChunk(level, chunk, cityCenter, roadBlocks));
        }
        return total;
    }

    /**
     * Berechnet {@link Plot#landValue()} für jeden Plot von {@code city} anhand des AKTUELLEN
     * Geländes neu und ersetzt den gespeicherten Datensatz. Ohne diese Auffrischung würde der bei
     * Kauf/Gründung einmalig berechnete Wert dauerhaft veralten, obwohl Land Value laut CLAUDE.md
     * von vielen sich über die Zeit ändernden Faktoren abhängt (Straßen, Bebauung, Umgebung, ...).
     * {@link com.urbanexpansion.economy.TaxManager} und {@link com.urbanexpansion.citizens.HappinessManager}
     * lesen seitdem diesen gespeicherten Wert statt bei jedem eigenen Intervall selbst über alle
     * Chunks der Stadt neu zu scannen — {@code LandValueRefreshManager} ruft diese Methode
     * periodisch (eigenes, deutlich selteneres Intervall, siehe {@code config: landValue.refreshIntervalTicks})
     * für jede Stadt auf.
     */
    public static void refreshLandValues(MinecraftServer server, City city) {
        ChunkPos townHallChunk = new ChunkPos(city.center());
        int plotSize = city.plotSizeChunks();
        ServerLevel level = server.getLevel(city.id().dimension());
        Set<Block> roadBlocks = SupplyCalculator.roadBlocks();

        boolean changed = false;
        for (Plot plot : plotsOf(server, city.id())) {
            long landValue = landValueOfPlot(level, plot.id(), townHallChunk, plotSize, city.center(), roadBlocks);
            Plot updated = new Plot(plot.id(), plot.status(), plot.purchasePrice(), landValue, plot.claimedAt());
            data(server).plots().put(plot.id(), updated);
            changed = true;
        }
        if (changed) {
            data(server).setDirty();
        }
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
        Set<Block> roadBlocks = SupplyCalculator.roadBlocks();

        Set<Plot> granted = new LinkedHashSet<>();
        for (PlotId plotId : startingAreaPlotIds(city.id(), city.startingAreaWidthChunks(), city.startingAreaHeightChunks(), plotSize)) {
            long landValue = 0;
            for (ChunkKey chunk : chunksOf(plotId, townHallChunk, plotSize)) {
                LandManager.grantFree(server, city.id(), chunk);
                MineColoniesClaimSync.claim(level, chunk.pos(), city.id().colonyId());
                landValue += landValueOfChunk(level, chunk, city.center(), roadBlocks);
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
     * Angrenzung, Plotlimit (siehe {@link #effectiveMaxPlots}, berücksichtigt den Rathaus-Level)
     * und Guthaben. Bucht den Preis (siehe {@link #priceOf}) über
     * {@link EconomyManager#withdraw} von der Stadtkasse ab, beansprucht anschliessend alle
     * {@code plotSizeChunks × plotSizeChunks} Chunks des Plots über {@link LandManager#claimChunk}
     * und postet ein einzelnes {@link PlotClaimedEvent} (statt eines Events je Chunk).
     * Sämtliche Welt-/Land-Value-Abfragen erfolgen vor der Abbuchung. Schlägt danach ein
     * MineColonies-Claim fehl, werden bereits gesetzte Chunks rückwärts freigegeben und der volle
     * Preis erstattet.
     *
     * @throws IllegalArgumentException wenn {@code plotId} eine andere Stadt als {@code cityId}
     *                                  referenziert
     */
    public static PurchaseResult purchase(MinecraftServer server, CityId cityId, PlotId plotId) {
        requireSameCity(cityId, plotId);
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return PurchaseResult.CITY_NOT_FOUND;
        }

        Set<PlotId> ownedPlots = ownedPlotIdsOf(server, cityId);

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

        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByDimension(cityId.colonyId(), cityId.dimension());
        int townHallLevel = colony == null ? 1 : townHallLevelOf(colony);
        int maxPlots = effectiveMaxPlots(
                CommonConfig.LAND.maxPlotsPerCity.get(), townHallLevel, CommonConfig.LAND.plotsPerTownHallLevel.get());

        ServerLevel level = server.getLevel(cityId.dimension());
        if (level == null || colony == null) {
            return PurchaseResult.CLAIM_FAILED;
        }
        for (ChunkKey chunk : chunks) {
            if (MineColoniesClaimSync.isClaimed(level, chunk.pos())) {
                return PurchaseResult.CLAIM_FAILED;
            }
        }

        long price = priceOf(server, plotId, city.get().center(), plotSize);
        PurchaseResult result = evaluatePurchase(plotId, ownedPlots, alreadyOwned, maxPlots, city.get().treasuryBalance(), price);
        if (result != PurchaseResult.SUCCESS) {
            return result;
        }

        Set<Block> roadBlocks = SupplyCalculator.roadBlocks();
        long landValue = landValueOfPlot(level, plotId, townHallChunk, plotSize, city.get().center(), roadBlocks);

        if (EconomyManager.withdraw(server, cityId, price) != EconomyManager.TransactionResult.SUCCESS) {
            return PurchaseResult.INSUFFICIENT_FUNDS;
        }

        List<ChunkKey> claimedChunks = new ArrayList<>();
        try {
            for (ChunkKey chunk : chunks) {
                if (LandManager.claimChunk(server, cityId, chunk).isEmpty()) {
                    rollbackPurchase(server, cityId, claimedChunks, price);
                    return PurchaseResult.CLAIM_FAILED;
                }
                claimedChunks.add(chunk);
            }
        } catch (RuntimeException exception) {
            LOGGER.error("Grundstückskauf {} für Stadt {} beim Claim fehlgeschlagen; Änderungen werden kompensiert.",
                    plotId, cityId, exception);
            rollbackPurchase(server, cityId, claimedChunks, price);
            return PurchaseResult.CLAIM_FAILED;
        }

        Plot plot = new Plot(plotId, PlotStatus.OWNED, price, landValue, System.currentTimeMillis());
        data(server).plots().put(plotId, plot);
        data(server).setDirty();

        NeoForge.EVENT_BUS.post(new PlotClaimedEvent(plot));

        return PurchaseResult.SUCCESS;
    }

    private static void rollbackPurchase(MinecraftServer server, CityId cityId, List<ChunkKey> claimedChunks, long price) {
        for (int index = claimedChunks.size() - 1; index >= 0; index--) {
            ChunkKey chunk = claimedChunks.get(index);
            try {
                LandManager.releaseChunk(server, chunk);
            } catch (RuntimeException exception) {
                LOGGER.error("Konnte Chunk {} beim Rollback des Grundstückskaufs für Stadt {} nicht freigeben.",
                        chunk, cityId, exception);
            }
        }

        if (EconomyManager.deposit(server, cityId, price) != EconomyManager.TransactionResult.SUCCESS) {
            LOGGER.error("Konnte {} Coins beim Rollback des Grundstückskaufs für Stadt {} nicht erstatten.",
                    price, cityId);
        }
    }

    /**
     * Reine Entscheidungslogik für einen Verkaufsversuch, ohne jede Seiteneffekte oder Server-
     * Abhängigkeit — daher unabhängig testbar, analog zu {@link #evaluatePurchase}. Nur
     * {@link PlotStatus#OWNED} (gekaufte, nicht kostenlose Start-) Plots dürfen verkauft werden,
     * damit ein Verkauf niemals das Gründungsgebiet einer Stadt auflösen kann. Zusätzlich darf ein
     * Verkauf die verbleibenden Plots nicht vom Rathaus-Plot trennen (siehe
     * {@link #wouldDisconnectCity}) — CLAUDE.md verlangt, dass alle Plots einer Stadt orthogonal
     * zusammenhängen; das wurde bislang nur beim Kauf erzwungen ({@link #isAdjacent} gegen den
     * Bestand), nicht beim Verkauf.
     */
    public static SaleResult evaluateSale(PlotId plotId, PlotStatus status, Set<PlotId> ownedPlots) {
        if (status == null) {
            return SaleResult.NOT_OWNED;
        }
        if (status == PlotStatus.STARTING_CITY) {
            return SaleResult.CANNOT_SELL_STARTING_PLOT;
        }
        if (wouldDisconnectCity(plotId, ownedPlots)) {
            return SaleResult.WOULD_DISCONNECT_CITY;
        }
        return SaleResult.SUCCESS;
    }

    /**
     * Ergänzt die reine Verkaufslogik um die autoritative MineColonies-Strukturprüfung.
     */
    public static SaleResult evaluateSale(City city, IColony colony, Plot plot, Set<PlotId> ownedPlots) {
        SaleResult basicResult = evaluateSale(plot.id(), plot.status(), ownedPlots);
        if (basicResult != SaleResult.SUCCESS) {
            return basicResult;
        }

        Set<ChunkKey> chunks = chunksOf(plot.id(), new ChunkPos(city.center()), city.plotSizeChunks());
        return switch (PlotStructureGuard.protectionOf(colony, chunks)) {
            case NONE -> SaleResult.SUCCESS;
            case BUILDING -> SaleResult.PROTECTED_BUILDING;
            case WORK_ORDER -> SaleResult.PROTECTED_WORK_ORDER;
        };
    }

    /**
     * Ob das Entfernen von {@code plotId} aus {@code ownedPlots} die verbleibenden Plots vom
     * Rathaus-Plot ({@code PlotId(cityId, 0, 0)}, immer {@link PlotStatus#STARTING_CITY} und damit
     * laut {@link #evaluateSale} nie selbst verkäuflich — ein sicherer, permanenter Wurzelpunkt)
     * trennen würde. Reine Flood-Fill-Erreichbarkeitsprüfung über die verbleibende Plot-Menge,
     * ohne Server-Abhängigkeit, daher unabhängig testbar.
     */
    public static boolean wouldDisconnectCity(PlotId plotId, Set<PlotId> ownedPlots) {
        Set<PlotId> remaining = new LinkedHashSet<>(ownedPlots);
        remaining.remove(plotId);
        if (remaining.isEmpty()) {
            return false;
        }

        PlotId townHallPlot = new PlotId(plotId.cityId(), 0, 0);
        if (!remaining.contains(townHallPlot)) {
            // Sollte praktisch nie eintreten (Rathaus-Plot ist STARTING_CITY, nie verkäuflich) —
            // ohne Rathaus-Plot als Wurzel lässt sich Konnektivität nicht sinnvoll prüfen.
            return false;
        }

        Set<PlotId> visited = new LinkedHashSet<>();
        Deque<PlotId> queue = new ArrayDeque<>();
        queue.add(townHallPlot);
        visited.add(townHallPlot);
        while (!queue.isEmpty()) {
            PlotId current = queue.poll();
            for (PlotId neighbor : new PlotId[]{
                    new PlotId(current.cityId(), current.plotDx() + 1, current.plotDz()),
                    new PlotId(current.cityId(), current.plotDx() - 1, current.plotDz()),
                    new PlotId(current.cityId(), current.plotDx(), current.plotDz() + 1),
                    new PlotId(current.cityId(), current.plotDx(), current.plotDz() - 1)
            }) {
                if (remaining.contains(neighbor) && visited.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return visited.size() != remaining.size();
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
        if (plot == null) {
            return 0L;
        }
        Set<PlotId> ownedPlots = ownedPlotIdsOf(server, plotId.cityId());
        if (evaluateSale(plotId, plot.status(), ownedPlots) != SaleResult.SUCCESS) {
            return 0L;
        }
        return Math.round(plot.purchasePrice() * CommonConfig.LAND.sellRefundShare.get());
    }

    /**
     * Verkauft einen zuvor gekauften Plot: gibt bei Erfolg alle {@code plotSizeChunks ×
     * plotSizeChunks} Chunks über {@link LandManager#releaseChunk} frei, entfernt den {@link Plot}-
     * Datensatz, zahlt eine Rückerstattung ({@code config: land.sellRefundShare} des ursprünglichen
     * Kaufpreises) über {@link EconomyManager#deposit} und postet ein einzelnes
     * {@link PlotSoldEvent}. {@link #evaluateSale} lehnt Verkäufe ab, die die restliche Stadt vom
     * Rathaus-Plot trennen würden (siehe {@link #wouldDisconnectCity}). MineColonies-Gebäude und
     * Work Orders, deren reale Bounds den Plot schneiden, sperren den Verkauf ebenfalls.
     *
     * @throws IllegalArgumentException wenn {@code plotId} eine andere Stadt als {@code cityId}
     *                                  referenziert
     */
    public static SaleResult sell(MinecraftServer server, CityId cityId, PlotId plotId) {
        requireSameCity(cityId, plotId);
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return SaleResult.CITY_NOT_FOUND;
        }

        Plot plot = data(server).plots().get(plotId);
        Set<PlotId> ownedPlots = ownedPlotIdsOf(server, cityId);
        SaleResult result = evaluateSale(plotId, plot == null ? null : plot.status(), ownedPlots);
        if (result != SaleResult.SUCCESS) {
            return result;
        }

        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager()
                .getColonyByDimension(cityId.colonyId(), cityId.dimension());
        if (colony == null) {
            return SaleResult.CITY_NOT_FOUND;
        }
        result = evaluateSale(city.get(), colony, plot, ownedPlots);
        if (result != SaleResult.SUCCESS) {
            return result;
        }

        long refund = refundOf(server, plotId);

        ChunkPos townHallChunk = new ChunkPos(city.get().center());
        Set<ChunkKey> plotChunks = chunksOf(plotId, townHallChunk, city.get().plotSizeChunks());
        ServerLevel level = server.getLevel(cityId.dimension());
        if (level == null || plotChunks.stream().anyMatch(chunk ->
                !LandManager.ownerOf(server, chunk).map(cityId::equals).orElse(false)
                        || MineColoniesClaimSync.owningColony(level, chunk.pos()) != cityId.colonyId())) {
            return SaleResult.RELEASE_FAILED;
        }

        List<ChunkKey> releasedChunks = new ArrayList<>();
        try {
            for (ChunkKey chunk : plotChunks) {
                LandManager.releaseChunk(server, chunk);
                releasedChunks.add(chunk);
            }
        } catch (RuntimeException exception) {
            LOGGER.error("Grundstücksverkauf {} für Stadt {} bei der Freigabe fehlgeschlagen; Änderungen werden kompensiert.",
                    plotId, cityId, exception);
            rollbackSale(server, cityId, releasedChunks);
            return SaleResult.RELEASE_FAILED;
        }

        data(server).plots().remove(plotId);
        data(server).setDirty();

        EconomyManager.deposit(server, cityId, refund);

        NeoForge.EVENT_BUS.post(new PlotSoldEvent(plot, refund));

        return SaleResult.SUCCESS;
    }

    private static void rollbackSale(MinecraftServer server, CityId cityId, List<ChunkKey> releasedChunks) {
        for (ChunkKey chunk : releasedChunks) {
            try {
                if (LandManager.claimChunk(server, cityId, chunk).isEmpty()) {
                    LOGGER.error("Konnte Chunk {} beim Rollback des Grundstücksverkaufs für Stadt {} nicht erneut beanspruchen.",
                            chunk, cityId);
                }
            } catch (RuntimeException exception) {
                LOGGER.error("Konnte Chunk {} beim Rollback des Grundstücksverkaufs für Stadt {} nicht erneut beanspruchen.",
                        chunk, cityId, exception);
            }
        }
    }

    /**
     * Schützt die öffentliche Mutations-API vor versehentlich gemischten Stadt- und Plot-IDs.
     * Netzwerkhandler konstruieren die Plot-ID bereits aus dem serverseitigen {@code CityContext};
     * weitere API-Nutzer erhalten bei einem Programmierfehler einen frühen, eindeutigen Fehler,
     * bevor Kasse, Plot- oder Chunkdaten verändert werden.
     */
    private static void requireSameCity(CityId cityId, PlotId plotId) {
        if (!plotId.cityId().equals(cityId)) {
            throw new IllegalArgumentException("Plot gehört nicht zur angegebenen Stadt");
        }
    }

    private static PlotSavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
