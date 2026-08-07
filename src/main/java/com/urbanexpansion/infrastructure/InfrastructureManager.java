package com.urbanexpansion.infrastructure;

import com.urbanexpansion.city.City;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.land.LandPlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Queue;
import java.util.Set;

/**
 * Fassade für die Versorgungslage einer Stadt (Straße, Wasser, Strom, Phase 7). Liefert
 * ausschliesslich die Erkennung — die Auswirkung auf die Effizienz von Gebäuden ist Phase 8.
 */
public final class InfrastructureManager {

    private InfrastructureManager() {
    }

    /**
     * Versorgungslage eines einzelnen Chunks.
     */
    public record SupplyStatus(boolean road, boolean water, boolean power) {
    }

    /**
     * Welche der Stadt gehörenden Chunks eine Straße haben.
     */
    public static Set<ChunkKey> roadChunksOf(MinecraftServer server, City city) {
        Set<Block> roadBlocks = resolveRoadBlocks();
        ServerLevel level = server.getLevel(city.id().dimension());

        Set<ChunkKey> result = new HashSet<>();
        for (LandPlot plot : LandManager.plotsOf(server, city.id())) {
            LevelChunk chunk = level.getChunk(plot.chunk().pos().x, plot.chunk().pos().z);
            if (SupplyCalculator.hasRoad(chunk, roadBlocks)) {
                result.add(plot.chunk());
            }
        }
        return result;
    }

    /**
     * Alle Chunks, die über ein zusammenhängendes Straßennetz besessener Chunks mit {@code start}
     * (üblicherweise der Rathaus-Chunk) verbunden sind. {@code start} selbst ist immer Teil des
     * Ergebnisses, auch ohne eigene Straße (das Rathaus ist die Versorgungsquelle). Reine Funktion
     * ohne Weltzugriff, daher unabhängig testbar.
     */
    public static Set<ChunkKey> connectedChunks(ChunkKey start, Set<ChunkKey> ownedChunks, Set<ChunkKey> roadChunks) {
        Set<ChunkKey> visited = new LinkedHashSet<>();
        visited.add(start);

        Queue<ChunkKey> queue = new ArrayDeque<>();
        queue.add(start);

        while (!queue.isEmpty()) {
            ChunkKey current = queue.poll();
            for (ChunkKey neighbour : neighboursOf(current)) {
                if (visited.contains(neighbour) || !ownedChunks.contains(neighbour) || !roadChunks.contains(neighbour)) {
                    continue;
                }
                visited.add(neighbour);
                queue.add(neighbour);
            }
        }
        return visited;
    }

    /**
     * Versorgungslage eines einzelnen Chunks einer Stadt.
     */
    public static SupplyStatus statusOf(MinecraftServer server, City city, ChunkKey chunk) {
        Set<Block> roadBlocks = resolveRoadBlocks();
        ServerLevel level = server.getLevel(chunk.dimension());
        LevelChunk levelChunk = level.getChunk(chunk.pos().x, chunk.pos().z);

        boolean road = SupplyCalculator.hasRoad(levelChunk, roadBlocks);
        boolean water = SupplyCalculator.hasWater(levelChunk);

        Set<ChunkKey> ownedChunks = new HashSet<>();
        for (LandPlot plot : LandManager.plotsOf(server, city.id())) {
            ownedChunks.add(plot.chunk());
        }
        ChunkKey townHallChunk = new ChunkKey(city.id().dimension(), new ChunkPos(city.center()));
        Set<ChunkKey> roadChunks = roadChunksOf(server, city);
        boolean power = connectedChunks(townHallChunk, ownedChunks, roadChunks).contains(chunk);

        return new SupplyStatus(road, water, power);
    }

    private static Set<ChunkKey> neighboursOf(ChunkKey chunk) {
        ChunkPos pos = chunk.pos();
        return Set.of(
                new ChunkKey(chunk.dimension(), new ChunkPos(pos.x + 1, pos.z)),
                new ChunkKey(chunk.dimension(), new ChunkPos(pos.x - 1, pos.z)),
                new ChunkKey(chunk.dimension(), new ChunkPos(pos.x, pos.z + 1)),
                new ChunkKey(chunk.dimension(), new ChunkPos(pos.x, pos.z - 1))
        );
    }

    private static Set<Block> resolveRoadBlocks() {
        Set<Block> blocks = new HashSet<>();
        for (String id : CommonConfig.INFRASTRUCTURE.roadBlocks.get()) {
            blocks.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
        }
        return blocks;
    }
}
