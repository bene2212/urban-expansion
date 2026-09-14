package com.urbanexpansion.infrastructure;

import com.urbanexpansion.config.CommonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.Set;

/**
 * Erkennt Straßen und Wasser in einem (bereits geladenen) Chunk anhand des tatsächlichen Terrains
 * — Urban Expansion führt bewusst keine eigenen Kabel-/Rohr-Blöcke ein (siehe CLAUDE.md).
 *
 * <p>Anders als {@link com.urbanexpansion.land.LandValueCalculator} (statistischer Punktwert aus
 * einer Stichprobe) wird hier der volle 16×16-Chunk gescannt: "hat dieser Chunk eine Straße" ist
 * ein binäres Gameplay-Gate, bei dem eine Stichprobe einen schmalen, echten Weg leicht verfehlen
 * könnte. Ein voller Scan ist für eine Bedarfsabfrage (kein Tick-Hook) günstig genug.</p>
 */
public final class SupplyCalculator {

    private SupplyCalculator() {
    }

    /**
     * Die konfigurierten Straßen-Blöcke, aufgelöst zu {@link Block}-Instanzen — hier statt in
     * {@link InfrastructureManager} angesiedelt (obwohl von dort ursprünglich hierher verschoben),
     * weil diese Klasse bewusst KEINE Abhängigkeit zum {@code land}-Modul hat: sowohl
     * {@code InfrastructureManager} (das bereits von {@code land} abhängt) als auch
     * {@code land.PlotManager} (Land-Value-Straßenfaktor, siehe {@link com.urbanexpansion.land.LandValueCalculator})
     * nutzen diese Methode — eine gegenseitige Modul-Abhängigkeit {@code land} ↔ {@code infrastructure}
     * würde entstehen, läge sie stattdessen in {@code InfrastructureManager}.
     */
    public static Set<Block> roadBlocks() {
        Set<Block> blocks = new HashSet<>();
        for (String id : CommonConfig.INFRASTRUCTURE.roadBlocks.get()) {
            blocks.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
        }
        return blocks;
    }

    /**
     * Ob der Chunk irgendwo an der Oberfläche einen der {@code roadBlocks} enthält.
     */
    public static boolean hasRoad(LevelChunk chunk, Set<Block> roadBlocks) {
        if (roadBlocks.isEmpty()) {
            return false;
        }
        ChunkPos pos = chunk.getPos();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, localX, localZ) - 1;
                BlockPos surfacePos = new BlockPos(pos.getBlockX(localX), surfaceY, pos.getBlockZ(localZ));
                if (roadBlocks.contains(chunk.getBlockState(surfacePos).getBlock())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Ob der Chunk irgendwo Wasser an der Oberfläche hat. Gleiche Höhenvergleichs-Logik wie in
     * {@link com.urbanexpansion.land.LandValueCalculator}: {@code WORLD_SURFACE} zählt die
     * Wasseroberfläche mit, {@code OCEAN_FLOOR} ignoriert Wasser — ein Unterschied bedeutet Wasser.
     */
    public static boolean hasWater(LevelChunk chunk) {
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int worldSurfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, localX, localZ);
                int oceanFloorY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, localX, localZ);
                if (worldSurfaceY > oceanFloorY) {
                    return true;
                }
            }
        }
        return false;
    }
}
