package com.urbanexpansion.land;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.workorders.IServerWorkOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Tuple;
import net.minecraft.world.phys.AABB;

import java.util.Set;

/**
 * Prüft MineColonies-Strukturen gegen die horizontale Fläche eines Plots, ohne deren Daten zu
 * kopieren. Grundstücke gelten über die gesamte Welthöhe; deshalb genügt eine X/Z-Überlappung.
 */
public final class PlotStructureGuard {

    public enum Protection {
        NONE,
        BUILDING,
        WORK_ORDER
    }

    private PlotStructureGuard() {
    }

    public static Protection protectionOf(IColony colony, Set<ChunkKey> plotChunks) {
        PlotBounds plotBounds = PlotBounds.of(plotChunks);

        for (IBuilding building : colony.getServerBuildingManager().getBuildings().values()) {
            if (building == null) {
                continue;
            }
            Tuple<BlockPos, BlockPos> corners = building.getCorners();
            if (corners != null && corners.getA() != null && corners.getB() != null
                    && plotBounds.intersects(corners.getA(), corners.getB())) {
                return Protection.BUILDING;
            }
            if (plotBounds.contains(building.getPosition())) {
                return Protection.BUILDING;
            }
        }

        for (IServerWorkOrder workOrder : colony.getWorkManager().getWorkOrders().values()) {
            if (workOrder == null) {
                continue;
            }
            AABB bounds = workOrder.getBoundingBox();
            if (bounds != null && plotBounds.intersects(bounds)) {
                return Protection.WORK_ORDER;
            }
        }
        return Protection.NONE;
    }

    record PlotBounds(int minX, int minZ, int maxX, int maxZ) {

        static PlotBounds of(Set<ChunkKey> chunks) {
            if (chunks.isEmpty()) {
                throw new IllegalArgumentException("Plot muss mindestens einen Chunk enthalten");
            }
            int minChunkX = chunks.stream().mapToInt(chunk -> chunk.pos().x).min().orElseThrow();
            int minChunkZ = chunks.stream().mapToInt(chunk -> chunk.pos().z).min().orElseThrow();
            int maxChunkX = chunks.stream().mapToInt(chunk -> chunk.pos().x).max().orElseThrow();
            int maxChunkZ = chunks.stream().mapToInt(chunk -> chunk.pos().z).max().orElseThrow();
            return new PlotBounds(minChunkX << 4, minChunkZ << 4, (maxChunkX << 4) + 15, (maxChunkZ << 4) + 15);
        }

        boolean contains(BlockPos position) {
            return position.getX() >= minX && position.getX() <= maxX
                    && position.getZ() >= minZ && position.getZ() <= maxZ;
        }

        boolean intersects(BlockPos first, BlockPos second) {
            int structureMinX = Math.min(first.getX(), second.getX());
            int structureMaxX = Math.max(first.getX(), second.getX());
            int structureMinZ = Math.min(first.getZ(), second.getZ());
            int structureMaxZ = Math.max(first.getZ(), second.getZ());
            return structureMaxX >= minX && structureMinX <= maxX
                    && structureMaxZ >= minZ && structureMinZ <= maxZ;
        }

        boolean intersects(AABB bounds) {
            return bounds.maxX > minX && bounds.minX < maxX + 1.0
                    && bounds.maxZ > minZ && bounds.minZ < maxZ + 1.0;
        }
    }
}
