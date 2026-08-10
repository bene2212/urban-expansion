package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.land.Plot;
import com.urbanexpansion.land.PlotId;
import com.urbanexpansion.land.PlotManager;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.PurchasablePlotInfo;
import com.urbanexpansion.network.TerrainTileInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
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
 * kaufbare Plots + Geländefarben als Minimap-Hintergrund) und sendet ihn als {@link PlotsPayload}
 * an den ausführenden Spieler, der daraufhin den {@link WindowPlotsPage} öffnet. Bleibt bewusst
 * dünn wie {@code DashboardCommand}: sammelt nur Daten, keine eigene fachliche Logik (die steckt in
 * {@link PlotManager}).
 *
 * <p>{@link #buildSnapshotFor} ist paketsichtbar, damit {@link ServerPlotsRequestHandler} (das
 * "Grundstücke"-Lesezeichen im Rathausfenster), {@link ServerLandPurchaseHandler} und
 * {@code ServerPlotSaleHandler} exakt denselben Snapshot-Code nutzen statt ihn zu duplizieren.</p>
 */
public final class PlotsCommand {

    /**
     * Zusätzlicher Rand (in Chunks) über die kaufbaren Plots hinaus, den der Geländehintergrund
     * abdeckt — rein optische Luft um die Karte, kein Balance-Wert, daher nicht konfigurierbar.
     */
    private static final int TERRAIN_MARGIN_CHUNKS_FACTOR = 1;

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
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        Optional<PlotsPayload> payload = buildSnapshotFor(source.getServer(), colony);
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
        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(buildPayload(server, cityId, city.get()));
    }

    private static PlotsPayload buildPayload(MinecraftServer server, CityId cityId, City city) {
        int plotSize = city.plotSizeChunks();

        Set<PlotId> ownedPlotIds = new LinkedHashSet<>();
        List<PlotInfo> ownedPlots = new ArrayList<>();
        for (Plot plot : PlotManager.plotsOf(server, cityId)) {
            ownedPlotIds.add(plot.id());
            long sellPrice = PlotManager.refundOf(server, plot.id());
            boolean sellable = PlotManager.evaluateSale(plot.status()) == PlotManager.SaleResult.SUCCESS;
            ownedPlots.add(new PlotInfo(plot.id().plotDx(), plot.id().plotDz(), sellable, sellPrice));
        }

        List<PurchasablePlotInfo> purchasablePlots = new ArrayList<>();
        Set<PlotId> candidateIds = new LinkedHashSet<>();
        if (ownedPlotIds.size() < CommonConfig.LAND.maxPlotsPerCity.get()) {
            for (PlotId candidate : PlotManager.adjacentCandidates(ownedPlotIds)) {
                if (PlotManager.statusOf(server, candidate).isEmpty()) {
                    candidateIds.add(candidate);
                    long price = PlotManager.priceOf(server, candidate, city.center(), plotSize);
                    purchasablePlots.add(new PurchasablePlotInfo(candidate.plotDx(), candidate.plotDz(), price));
                }
            }
        }

        List<TerrainTileInfo> terrainTiles = terrainTilesCovering(server, cityId, city.center(), plotSize, ownedPlotIds, candidateIds);

        return new PlotsPayload(city.name(), ownedPlots, purchasablePlots, terrainTiles, plotSize);
    }

    /**
     * Geländefarbe (Oberflächenblock am Chunk-Mittelpunkt, wie ein Vanilla-Kartenitem sie einfärben
     * würde) für jeden Chunk in der Bounding Box über {@code ownedPlotIds ∪ candidateIds}, plus
     * einen kleinen Rand für optische Luft — wächst also automatisch mit der Stadt, statt einen
     * festen Radius zu nutzen. Nutzt {@link PlotManager#originChunkOf} für die Umrechnung
     * Plot-&gt;Chunk (bereits vorhanden, testet bereits korrekt), statt die Koordinatenmathematik
     * hier zu duplizieren.
     */
    private static List<TerrainTileInfo> terrainTilesCovering(MinecraftServer server, CityId cityId, BlockPos cityCenter,
                                                                int plotSize, Set<PlotId> ownedPlotIds, Set<PlotId> candidateIds) {
        Set<PlotId> allPlots = new LinkedHashSet<>(ownedPlotIds);
        allPlots.addAll(candidateIds);
        if (allPlots.isEmpty()) {
            return List.of();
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

        ChunkPos townHallChunk = new ChunkPos(cityCenter);
        ChunkPos minOrigin = PlotManager.originChunkOf(new PlotId(cityId, minPlotDx, minPlotDz), townHallChunk, plotSize);
        ChunkPos maxOrigin = PlotManager.originChunkOf(new PlotId(cityId, maxPlotDx, maxPlotDz), townHallChunk, plotSize);

        int margin = plotSize * TERRAIN_MARGIN_CHUNKS_FACTOR;
        int minChunkX = minOrigin.x - margin;
        int maxChunkX = maxOrigin.x + plotSize - 1 + margin;
        int minChunkZ = minOrigin.z - margin;
        int maxChunkZ = maxOrigin.z + plotSize - 1 + margin;

        ServerLevel level = server.getLevel(cityId.dimension());
        List<TerrainTileInfo> tiles = new ArrayList<>();
        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                LevelChunk chunk = level.getChunk(x, z);
                ChunkPos pos = chunk.getPos();
                int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1;
                BlockPos samplePos = new BlockPos(pos.getMiddleBlockX(), surfaceY, pos.getMiddleBlockZ());
                BlockState surfaceBlock = chunk.getBlockState(samplePos);
                MapColor mapColor = surfaceBlock.getMapColor(level, samplePos);
                tiles.add(new TerrainTileInfo(x - townHallChunk.x, z - townHallChunk.z, mapColor.col));
            }
        }
        return tiles;
    }
}
