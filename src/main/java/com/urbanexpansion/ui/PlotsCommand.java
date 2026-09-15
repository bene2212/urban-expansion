package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityContext;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.infrastructure.SupplyCalculator;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.land.LandValueCalculator;
import com.urbanexpansion.land.Plot;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotManager;
import com.urbanexpansion.network.LandValueBreakdown;
import com.urbanexpansion.network.PlotFeatures;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PlotLocationInfo;
import com.urbanexpansion.network.PlotsFooterInfo;
import com.urbanexpansion.network.PlotsMapData;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.PurchasablePlotInfo;
import com.urbanexpansion.network.TerrainImageData;
import com.urbanexpansion.network.UnavailablePlotInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@code /urbanexpansion city plots} — sammelt einen Snapshot der Grundstückskarte (besessene/
 * kaufbare/nicht verfügbare Plots + Geländefarben als Minimap-Hintergrund) und sendet ihn als
 * {@link PlotsPayload} an den ausführenden Spieler, der daraufhin den {@link WindowPlotsPage}
 * öffnet. Bleibt bewusst dünn wie {@code DashboardCommand}: sammelt nur Daten, keine eigene
 * fachliche Logik (die steckt in {@link PlotManager}).
 *
 * <p>{@link #buildSnapshotFor} ist paketsichtbar, damit {@link ServerPlotsRequestHandler} (das
 * "Grundstücke"-Lesezeichen im Rathausfenster), {@link ServerLandPurchaseHandler} und
 * {@link ServerPlotSaleHandler} exakt denselben Snapshot-Code nutzen statt ihn zu duplizieren.</p>
 */
public final class PlotsCommand {

    /**
     * Anzahl abgetasteter Terrain-Zellen je Chunk-Achse für die Kartenansicht — reine Bildqualität,
     * kein Balance-Wert, daher nicht konfigurierbar. Die Geländefarben werden als EIN kompaktes
     * Byte-Array ({@link com.urbanexpansion.network.TerrainImageData}) übertragen und clientseitig
     * zu EINER Textur zusammengesetzt (statt früher tausender einzelner Netzwerk-Records + BlockUI-
     * Panes) — das erlaubt eine deutlich feinere Abtastung bei GERINGEREM statt höherem Aufwand
     * (kein geteilter Konstantenzwang mehr mit dem Client: {@code TerrainImageData} trägt
     * {@code samplesPerChunk} selbst mit, {@code WindowPlotsPage} liest es aus dem Payload statt
     * einen eigenen, identischen Wert hart zu hinterlegen).
     */
    private static final int PREFERRED_SAMPLES_PER_CHUNK_AXIS = 16;

    /** Obergrenze für das Bildraster vor der RGB-Kodierung. Sie hält die Terraindaten bei großen
     * Städten unter rund 5,4 MiB und damit sicher unter der Netzwerkgrenze von TerrainImageData.
     * Kleine und mittlere Städte erhalten trotzdem die volle 16×16-Abtastung je Chunk. */
    private static final int MAX_TERRAIN_PIXELS = 1_800_000;

    /** Anteil von {@code waterWeight}/{@code forestWeight}, ab dem ein Plot als "Wasserlage"
     * bzw. "bewaldet" gilt (Besonderheiten-Anzeige im Grundstückdetails-Panel). */
    private static final double FEATURE_FRACTION_THRESHOLD = 0.4;

    /** Lokale Blockoffsets für die Geländehöhen-Abtastung des Mittel-Chunks (Grundstücksakte,
     * "Gelände: leicht hügelig" — siehe {@link #heightRangeOf}) — bewusst grob (3×3 statt der
     * feineren {@code TerrainImageData}-Abtastung), da nur eine grobe Text-Einstufung nötig ist,
     * keine Pixelgenauigkeit. */
    private static final int[] HEIGHT_SAMPLE_OFFSETS = {2, 8, 14};

    private PlotsCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("plots").executes(PlotsCommand::open))));
    }

    private static int open(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        Optional<IColony> colony = MineColoniesCityContextResolver.INSTANCE.ownedColonyOf(player);
        if (colony.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        Optional<PlotsPayload> payload = buildSnapshotFor(source.getServer(), colony.get());
        if (payload.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.economy.treasury.cityNotFound"));
            return 0;
        }

        PacketDistributor.sendToPlayer(player, payload.get());
        return 1;
    }

    /**
     * Baut den Grundstückskarten-Snapshot für die Stadt hinter {@code colony}, sofern eine
     * existiert.
     */
    static Optional<PlotsPayload> buildSnapshotFor(MinecraftServer server, IColony colony) {
        return MineColoniesCityContextResolver.INSTANCE.contextFor(server, colony)
                .map(context -> buildSnapshotFor(server, context));
    }

    /**
     * Baut den Grundstückskarten-Snapshot aus einem bereits geprüften gemeinsamen Kontext.
     */
    static PlotsPayload buildSnapshotFor(MinecraftServer server, CityContext context) {
        return buildPayload(server, context.cityId(), context.city(), context.colony());
    }

    private static PlotsPayload buildPayload(MinecraftServer server, CityId cityId, City city, IColony colony) {
        int plotSize = city.plotSizeChunks();
        ChunkPos townHallChunk = new ChunkPos(city.center());
        ServerLevel level = server.getLevel(cityId.dimension());
        Set<Block> roadBlocks = SupplyCalculator.roadBlocks();

        Set<PlotId> ownedPlotIds = new LinkedHashSet<>();
        for (Plot plot : PlotManager.plotsOf(server, cityId)) {
            ownedPlotIds.add(plot.id());
        }

        List<PlotInfo> ownedPlots = new ArrayList<>();
        for (Plot plot : PlotManager.plotsOf(server, cityId)) {
            long sellPrice = PlotManager.refundOf(server, plot.id());
            boolean sellable = PlotManager.evaluateSale(city, colony, plot, ownedPlotIds)
                    == PlotManager.SaleResult.SUCCESS;
            PlotFeatures features = computeFeatures(server, level, plot.id(), city.center(), townHallChunk, plotSize, roadBlocks);
            ownedPlots.add(new PlotInfo(plot.id().plotDx(), plot.id().plotDz(), sellable, sellPrice, features));
        }

        int townHallLevel = PlotManager.townHallLevelOf(colony);
        int maxPlots = PlotManager.effectiveMaxPlots(
                CommonConfig.LAND.maxPlotsPerCity.get(), townHallLevel, CommonConfig.LAND.plotsPerTownHallLevel.get());
        boolean limitReached = ownedPlotIds.size() >= maxPlots;
        Set<PlotId> adjacentCandidates = PlotManager.adjacentCandidates(ownedPlotIds);

        List<PurchasablePlotInfo> purchasablePlots = new ArrayList<>();
        List<UnavailablePlotInfo> unavailablePlots = new ArrayList<>();
        for (PlotId candidate : adjacentCandidates) {
            if (isOccupiedByOtherCity(server, cityId, candidate, townHallChunk, plotSize)) {
                unavailablePlots.add(new UnavailablePlotInfo(candidate.plotDx(), candidate.plotDz()));
            } else if (limitReached) {
                unavailablePlots.add(new UnavailablePlotInfo(candidate.plotDx(), candidate.plotDz()));
            } else {
                long price = PlotManager.priceOf(server, candidate, city.center(), plotSize);
                PlotFeatures features = computeFeatures(server, level, candidate, city.center(), townHallChunk, plotSize, roadBlocks);
                purchasablePlots.add(new PurchasablePlotInfo(candidate.plotDx(), candidate.plotDz(), price, features));
            }
        }

        TerrainImageData terrainImage = buildTerrainImage(level, cityId, city.center(), townHallChunk, plotSize, ownedPlotIds, adjacentCandidates);

        int citizenCount = colony.getCitizenManager().getCurrentCitizenCount();
        PlotsFooterInfo footer = new PlotsFooterInfo(citizenCount, maxPlots, city.treasuryBalance(), townHallLevel);
        PlotsMapData mapData = new PlotsMapData(unavailablePlots, terrainImage, plotSize);

        return new PlotsPayload(city.name(), footer, ownedPlots, purchasablePlots, mapData);
    }

    /**
     * Ob mindestens ein Chunk von {@code plotId} bereits einer ANDEREN Stadt gehört —
     * {@code plotId} trägt zwar {@code cityId} als Teil seiner eigenen Identität, das verhindert
     * aber keine physische Chunk-Überlappung mit einer fremden Stadt (deren Plots unter eigenen,
     * unabhängigen relativen Koordinaten laufen). Gleicher Check wie {@link PlotManager#purchase}
     * ihn beim tatsächlichen Kauf durchführt, hier bereits für die Kartenanzeige ("Nicht
     * verfügbar"), damit ein fremd besetztes Feld nicht fälschlich als kaufbar erscheint.
     */
    private static boolean isOccupiedByOtherCity(MinecraftServer server, CityId cityId, PlotId plotId,
                                                  ChunkPos townHallChunk, int plotSizeChunks) {
        for (ChunkKey chunk : PlotManager.chunksOf(plotId, townHallChunk, plotSizeChunks)) {
            Optional<CityId> owner = LandManager.ownerOf(server, chunk);
            if (owner.isPresent() && !owner.get().equals(cityId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Merkmale eines Plots für das Grundstückdetails-Panel: Biom, Nähe zum Rathaus, Straßen-,
     * Wasser- und Waldzugang. Aus Kostengründen (dieselbe Berechnung läuft für jeden sichtbaren
     * Plot bei jedem Kartenaufbau) wird für diese groben Merkmals-Badges nur der Mittel-Chunk des
     * Plots abgetastet statt aller {@code plotSizeChunks × plotSizeChunks} Chunks — ausreichend
     * genau für eine Ja/Nein-Anzeige. Die Preis-Aufschlüsselung ({@link PlotFeatures#breakdown()})
     * nutzt dagegen bewusst {@link PlotManager#scoreOf}, das wie der exakte Kaufpreis
     * ({@link PlotManager#priceOf}) alle Chunks summiert — sonst würden die angezeigten Punkte
     * nicht zum angezeigten Gesamtpreis passen.
     */
    private static PlotFeatures computeFeatures(MinecraftServer server, ServerLevel level, PlotId plotId, BlockPos cityCenter,
                                                 ChunkPos townHallChunk, int plotSizeChunks, Set<Block> roadBlocks) {
        ChunkPos origin = PlotManager.originChunkOf(plotId, townHallChunk, plotSizeChunks);
        ChunkPos centerChunkPos = new ChunkPos(origin.x + plotSizeChunks / 2, origin.z + plotSizeChunks / 2);
        LevelChunk centerChunk = level.getChunk(centerChunkPos.x, centerChunkPos.z);

        int surfaceY = centerChunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1;
        BlockPos samplePos = new BlockPos(centerChunkPos.getMiddleBlockX(), surfaceY, centerChunkPos.getMiddleBlockZ());

        Holder<Biome> biome = level.getBiome(samplePos);
        String biomeId = biome.unwrapKey().map(key -> key.location().toString()).orElse("minecraft:plains");

        LandValueCalculator.Score score = LandValueCalculator.calculate(centerChunk, cityCenter, roadBlocks, CommonConfig.LAND_VALUE);
        boolean waterNearby = score.waterPoints() > CommonConfig.LAND_VALUE.waterWeight.get() * FEATURE_FRACTION_THRESHOLD;
        boolean forested = score.forestPoints() > CommonConfig.LAND_VALUE.forestWeight.get() * FEATURE_FRACTION_THRESHOLD;
        // Eigener hasRoad()-Aufruf statt score.roadPoints() > 0: bei roadWeight=0 (Straßeneinfluss auf
        // den PREIS deaktiviert, siehe config-Kommentar) wäre roadPoints() immer 0, obwohl eine Straße
        // da sein kann — die reine Info-Anzeige "Straßenanschluss" soll davon unabhängig korrekt bleiben.
        boolean roadAccess = SupplyCalculator.hasRoad(centerChunk, roadBlocks);

        double distanceBlocks = Math.sqrt(
                Math.pow(samplePos.getX() - cityCenter.getX(), 2) + Math.pow(samplePos.getZ() - cityCenter.getZ(), 2)
        );

        LandValueCalculator.Score plotScore = PlotManager.scoreOf(server, plotId, cityCenter, plotSizeChunks);
        LandValueBreakdown breakdown = new LandValueBreakdown(
                plotScore.waterPoints(), plotScore.forestPoints(), plotScore.heightPoints(), plotScore.distancePoints(), plotScore.roadPoints());

        PlotLocationInfo location = new PlotLocationInfo((int) Math.round(distanceBlocks), heightRangeOf(centerChunk));

        return new PlotFeatures(biomeId, roadAccess, waterNearby, forested, breakdown, location);
    }

    /**
     * Höhendifferenz (max - min) der abgetasteten Geländehöhen des Chunks, in Blöcken — reale,
     * aus der Welt gelesene Grundlage für den "Gelände"-Text der Grundstücksakte (Nutzer-Vorgabe:
     * "Keine Fake-Werte", client bündelt den rohen Wert erst zu einem Text, siehe
     * {@code WindowPlotsPage#terrainLabel}).
     */
    private static int heightRangeOf(LevelChunk chunk) {
        int minHeight = Integer.MAX_VALUE;
        int maxHeight = Integer.MIN_VALUE;
        for (int localX : HEIGHT_SAMPLE_OFFSETS) {
            for (int localZ : HEIGHT_SAMPLE_OFFSETS) {
                int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, localX, localZ) - 1;
                minHeight = Math.min(minHeight, surfaceY);
                maxHeight = Math.max(maxHeight, surfaceY);
            }
        }
        return maxHeight - minHeight;
    }

    /**
     * Geländefarben für die Kartenansicht, in der Bounding Box über {@code ownedPlotIds ∪
     * candidatePlotIds} plus einen kleinen Rand für optische Luft — wächst also automatisch mit der
     * Stadt, statt einen festen Radius zu nutzen. Nutzt {@link PlotManager#originChunkOf} für die
     * Umrechnung Plot-&gt;Chunk (bereits vorhanden, testet bereits korrekt), statt die
     * Koordinatenmathematik hier zu duplizieren.
     *
     * <p>Tastet adaptiv bis zu {@link #PREFERRED_SAMPLES_PER_CHUNK_AXIS}² Punkte je Chunk ab
     * (statt nur den Mittelpunkt)
     * und wendet dieselbe Relief-Schattierung an, die Vanilla-Kartenitems nutzen: eine Zelle wird
     * heller gezeichnet, wenn ihr westlicher Nachbar niedriger liegt, dunkler, wenn er höher liegt
     * (siehe {@link #shadeForHeightDelta}) — ohne das sähe die Karte trotz feinerer Auflösung
     * weiterhin flach/einfarbig statt nach einer "echten" Minimap aus. Ergebnis ist EIN kompaktes
     * RGB-Byte-Array ({@link com.urbanexpansion.network.TerrainImageData}) statt eines Records je
     * Abtastpunkt — der Client baut daraus einmalig eine Textur (siehe dortige Klassendoku).</p>
     */
    private static TerrainImageData buildTerrainImage(ServerLevel level, CityId cityId, BlockPos cityCenter, ChunkPos townHallChunk,
                                                        int plotSize, Set<PlotId> ownedPlotIds, Set<PlotId> candidatePlotIds) {
        Set<PlotId> allPlots = new LinkedHashSet<>(ownedPlotIds);
        allPlots.addAll(candidatePlotIds);
        if (allPlots.isEmpty()) {
            return new TerrainImageData(0, 0, 0, 0, PREFERRED_SAMPLES_PER_CHUNK_AXIS, new byte[0]);
        }

        int minPlotDx = Integer.MAX_VALUE;
        int maxPlotDx = Integer.MIN_VALUE;
        int minPlotDz = Integer.MAX_VALUE;
        int maxPlotDz = Integer.MIN_VALUE;
        for (PlotId plotId : allPlots) {
            minPlotDx = Math.min(minPlotDx, plotId.plotDx());
            maxPlotDx = Math.max(maxPlotDx, plotId.plotDx());
            minPlotDz = Math.min(minPlotDz, plotId.plotDz());
            maxPlotDz = Math.max(maxPlotDz, plotId.plotDz());
        }

        ChunkPos minOrigin = PlotManager.originChunkOf(new PlotId(cityId, minPlotDx, minPlotDz), townHallChunk, plotSize);
        ChunkPos maxOrigin = PlotManager.originChunkOf(new PlotId(cityId, maxPlotDx, maxPlotDz), townHallChunk, plotSize);

        // Symmetrischer Rand (config: land.mapViewRadiusChunks) — mit echtem Pan/Zoom (siehe
        // WindowPlotsPage, ZoomDragView) muss die Karte nicht mehr künstlich breiter als hoch
        // abgetastet werden, der Spieler kann in jede Richtung schwenken.
        int margin = CommonConfig.LAND.mapViewRadiusChunks.get();
        int minChunkX = minOrigin.x - margin;
        int maxChunkX = maxOrigin.x + plotSize - 1 + margin;
        int minChunkZ = minOrigin.z - margin;
        int maxChunkZ = maxOrigin.z + plotSize - 1 + margin;

        int chunkSpanX = maxChunkX - minChunkX + 1;
        int chunkSpanZ = maxChunkZ - minChunkZ + 1;
        int samplesPerChunk = samplesPerChunkFor(chunkSpanX, chunkSpanZ);
        int gridWidth = chunkSpanX * samplesPerChunk;
        int gridHeight = chunkSpanZ * samplesPerChunk;
        int[][] heights = new int[gridWidth][gridHeight];
        int[][] rawColors = new int[gridWidth][gridHeight];

        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                LevelChunk chunk = level.getChunk(x, z);
                ChunkPos pos = chunk.getPos();
                for (int ix = 0; ix < samplesPerChunk; ix++) {
                    for (int iz = 0; iz < samplesPerChunk; iz++) {
                        int localX = sampleOffset(ix, samplesPerChunk);
                        int localZ = sampleOffset(iz, samplesPerChunk);
                        int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, localX, localZ) - 1;
                        BlockPos samplePos = new BlockPos(pos.getBlockX(localX), surfaceY, pos.getBlockZ(localZ));
                        BlockState surfaceBlock = chunk.getBlockState(samplePos);
                        MapColor mapColor = surfaceBlock.getMapColor(level, samplePos);

                        int gx = (x - minChunkX) * samplesPerChunk + ix;
                        int gz = (z - minChunkZ) * samplesPerChunk + iz;
                        heights[gx][gz] = surfaceY;
                        rawColors[gx][gz] = mapColor.col;
                    }
                }
            }
        }

        // Reihenweise (Zeile gz, Spalte gx), je 3 Byte R/G/B — muss exakt zu WindowPlotsPage#buildTerrainTexture
        // passen, das dieselbe Reihenfolge beim Aufbau der NativeImage erwartet.
        byte[] rgb = new byte[gridWidth * gridHeight * 3];
        for (int gz = 0; gz < gridHeight; gz++) {
            for (int gx = 0; gx < gridWidth; gx++) {
                int westHeight = gx > 0 ? heights[gx - 1][gz] : heights[gx][gz];
                int shaded = shadeForHeightDelta(rawColors[gx][gz], heights[gx][gz], westHeight);
                int i = (gz * gridWidth + gx) * 3;
                rgb[i] = (byte) ((shaded >> 16) & 0xFF);
                rgb[i + 1] = (byte) ((shaded >> 8) & 0xFF);
                rgb[i + 2] = (byte) (shaded & 0xFF);
            }
        }

        int originChunkDx = minChunkX - townHallChunk.x;
        int originChunkDz = minChunkZ - townHallChunk.z;
        return new TerrainImageData(originChunkDx, originChunkDz, chunkSpanX, chunkSpanZ, samplesPerChunk, rgb);
    }

    /** Wählt die höchste Detailstufe, die für den aktuellen Kartenausschnitt noch sicher bleibt.
     * Die Halbierung hält die Abstände gleichmäßig und verhindert, dass eine große Stadt den
     * Server mit einer unverhältnismäßig großen Kartenantwort belastet. */
    private static int samplesPerChunkFor(int chunkSpanX, int chunkSpanZ) {
        int samples = PREFERRED_SAMPLES_PER_CHUNK_AXIS;
        while ((long) chunkSpanX * chunkSpanZ * samples * samples > MAX_TERRAIN_PIXELS && samples > 1) {
            samples /= 2;
        }
        return samples;
    }

    /** Mittelpunkt einer gleichmäßig verteilten Abtastzelle innerhalb eines 16×16-Block-Chunks.
     * Funktioniert für 16, 8, 4, 2 und 1 Samples ohne eine zweite, fehleranfällige Offset-Tabelle. */
    private static int sampleOffset(int sampleIndex, int samplesPerChunk) {
        return Math.min(15, (sampleIndex * 16 + 8) / samplesPerChunk);
    }

    /**
     * Vanilla-Kartenitem-Schattierung: heller, wenn die Zelle über ihrem westlichen Nachbarn liegt,
     * dunkler, wenn darunter, sonst mittel — dieselben drei Helligkeitsstufen wie
     * {@code net.minecraft.world.level.saveddata.maps.MapItemSavedData} (180/220/255 von 255), rein
     * nachgebaut (kein Zugriff auf dessen privates Innenleben nötig), damit die Minimap wie eine
     * "echte" Minimap mit Relief wirkt statt flach eingefärbt.
     */
    private static int shadeForHeightDelta(int rgb, int height, int westHeight) {
        double factor;
        if (height > westHeight) {
            factor = 255.0 / 255.0;
        } else if (height < westHeight) {
            factor = 180.0 / 255.0;
        } else {
            factor = 220.0 / 255.0;
        }
        int red = clampChannel((int) Math.round(((rgb >> 16) & 0xFF) * factor));
        int green = clampChannel((int) Math.round(((rgb >> 8) & 0xFF) * factor));
        int blue = clampChannel((int) Math.round((rgb & 0xFF) * factor));
        return (red << 16) | (green << 8) | blue;
    }

    private static int clampChannel(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
