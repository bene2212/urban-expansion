package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.citizens.Business;
import com.urbanexpansion.citizens.BusinessManager;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.finance.Loan;
import com.urbanexpansion.finance.LoanManager;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandPlot;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.network.BudgetInfo;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PurchasableChunkInfo;
import com.urbanexpansion.network.StatsInfo;
import com.urbanexpansion.network.TerrainTileInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@code /urbanexpansion city dashboard} — sammelt einen Snapshot der eigenen Stadt aus allen
 * bisherigen Fachmodulen (city, land, finance, citizens) und sendet ihn als {@link DashboardPayload}
 * an den ausführenden Spieler, der daraufhin den {@link WindowDashboardPage} öffnet. Bleibt bewusst
 * dünn wie {@code LandCommand}: sammelt nur Daten, keine eigene fachliche Logik.
 *
 * <p>{@link #buildSnapshotFor} ist paketsichtbar, damit {@link ServerDashboardRequestHandler} (der
 * Dashboard-Button im Rathausfenster) exakt denselben Snapshot-Code nutzt statt ihn zu duplizieren.</p>
 */
public final class DashboardCommand {

    /**
     * Radius (in Chunks) um das Rathaus, für den Geländefarben für die Kartenhintergrund-Kacheln
     * berechnet werden. Bewusst kleiner gehalten als der sichtbare Kartenbereich könnte fassen
     * (siehe {@code WindowDashboardPage}) — jede zusätzliche Chunk-Reihe kostet einen weiteren
     * {@code ServerLevel#getChunk}-Aufruf pro Dashboard-Öffnung/-Aktion, nicht nur einmalig.
     */
    private static final int TERRAIN_RADIUS_CHUNKS = 5;

    private DashboardCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("dashboard").executes(DashboardCommand::open))));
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

        Optional<DashboardPayload> payload = buildSnapshotFor(source.getServer(), colony);
        if (payload.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.economy.treasury.cityNotFound"));
            return 0;
        }

        PacketDistributor.sendToPlayer(player, payload.get());
        return 1;
    }

    /**
     * Baut den Dashboard-Snapshot für die Stadt hinter {@code colony}, sofern eine existiert.
     */
    static Optional<DashboardPayload> buildSnapshotFor(MinecraftServer server, IColony colony) {
        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(buildPayload(server, cityId, city.get(), colony));
    }

    private static DashboardPayload buildPayload(MinecraftServer server, CityId cityId, City city, IColony colony) {
        long loanOutstanding = LoanManager.activeLoanOf(server, cityId)
                .map(Loan::outstandingBalance)
                .orElse(0L);
        BudgetInfo budget = new BudgetInfo(city.treasuryBalance(), city.totalIncome(), city.totalExpenses(), loanOutstanding);

        int citizenCount = colony.getCitizenManager().getCurrentCitizenCount();
        long employedCount = colony.getCitizenManager().getCitizens().stream()
                .filter(citizen -> citizen.getJob() != null)
                .count();

        int businessCount = 0;
        long totalBusinessProfit = 0;
        for (Business business : BusinessManager.businessesOf(server, cityId)) {
            businessCount++;
            totalBusinessProfit += business.balance();
        }
        StatsInfo stats = new StatsInfo(citizenCount, (int) employedCount, businessCount, totalBusinessProfit);

        ChunkPos townHallChunk = new ChunkPos(city.center());
        Set<ChunkKey> ownedChunks = new LinkedHashSet<>();
        List<PlotInfo> plots = new ArrayList<>();
        for (LandPlot plot : LandManager.plotsOf(server, cityId)) {
            ownedChunks.add(plot.chunk());
            ChunkPos pos = plot.chunk().pos();
            plots.add(new PlotInfo(pos.x - townHallChunk.x, pos.z - townHallChunk.z));
        }

        List<PurchasableChunkInfo> purchasableChunks = new ArrayList<>();
        if (ownedChunks.size() < CommonConfig.LAND.maxChunksPerCity.get()) {
            for (ChunkKey candidate : LandManager.adjacentCandidates(ownedChunks)) {
                if (LandManager.ownerOf(server, candidate).isEmpty()) {
                    long price = LandManager.priceOf(server, candidate, city.center());
                    ChunkPos pos = candidate.pos();
                    purchasableChunks.add(new PurchasableChunkInfo(pos.x - townHallChunk.x, pos.z - townHallChunk.z, price));
                }
            }
        }

        List<TerrainTileInfo> terrainTiles = terrainTilesAround(server, colony.getDimension(), townHallChunk);

        return new DashboardPayload(city.name(), budget, stats, plots, purchasableChunks, terrainTiles);
    }

    /**
     * Geländefarbe (Oberflächenblock am Chunk-Mittelpunkt, wie ein Vanilla-Kartenitem sie einfärben
     * würde) für jeden Chunk in einem quadratischen Radius um das Rathaus — Hintergrund der
     * Grundstückskarte, damit man sieht, was man kauft, statt einer leeren Fläche. Nicht von
     * {@code getMapDataList()} abhängig (das liefert nur vom Spieler ins Rathaus gelegte, bereits
     * erkundete Vanilla-Kartenitems, für eine frische Stadt also immer leer).
     */
    private static List<TerrainTileInfo> terrainTilesAround(MinecraftServer server, ResourceKey<Level> dimension, ChunkPos townHallChunk) {
        ServerLevel level = server.getLevel(dimension);
        List<TerrainTileInfo> tiles = new ArrayList<>();
        for (int dx = -TERRAIN_RADIUS_CHUNKS; dx <= TERRAIN_RADIUS_CHUNKS; dx++) {
            for (int dz = -TERRAIN_RADIUS_CHUNKS; dz <= TERRAIN_RADIUS_CHUNKS; dz++) {
                LevelChunk chunk = level.getChunk(townHallChunk.x + dx, townHallChunk.z + dz);
                ChunkPos pos = chunk.getPos();
                int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1;
                BlockPos samplePos = new BlockPos(pos.getMiddleBlockX(), surfaceY, pos.getMiddleBlockZ());
                BlockState surfaceBlock = chunk.getBlockState(samplePos);
                MapColor mapColor = surfaceBlock.getMapColor(level, samplePos);
                tiles.add(new TerrainTileInfo(dx, dz, mapColor.col));
            }
        }
        return tiles;
    }
}
