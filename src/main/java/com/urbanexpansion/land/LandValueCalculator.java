package com.urbanexpansion.land;

import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.infrastructure.SupplyCalculator;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

/**
 * Berechnet den Land Value eines Chunks: Wasser, Wald, Geländehöhe, Entfernung zum Rathaus und
 * Straßenanschluss (siehe CLAUDE.md Phase 3). Weitere Faktoren (Industrie, Verschmutzung, Lärm,
 * Kriminalität, Parks, Bildung, ...) kommen erst mit den jeweiligen späteren Systemen dazu, die es
 * noch nicht gibt.
 *
 * <p>Straßenerkennung nutzt bewusst {@link SupplyCalculator} (das bereits für die Effizienz-
 * Versorgungslage existiert, siehe {@code InfrastructureManager}) statt einer eigenen zweiten
 * Implementierung — schließt damit den in CLAUDE.md gezeichneten Kreislauf "Straßen → ... → mehr
 * Steuern" auch für den Preis/die Grundsteuer, nicht nur für die Gebäude-Effizienz. Das ist die
 * einzige Stelle, an der das {@code land}-Modul auf {@code infrastructure} zugreift — bewusst nur
 * auf den abhängigkeitsfreien {@link SupplyCalculator} (keine {@code land}-Kenntnis dort), nicht
 * auf {@code InfrastructureManager} (das seinerseits von {@code land} abhängt) — sonst entstünde
 * eine gegenseitige Modul-Abhängigkeit.</p>
 *
 * <p>Bewusst in einen reinen Bewertungsteil ({@link #score}, ohne Weltzugriff, unabhängig
 * testbar) und einen Chunk-scannenden Teil ({@link #calculate}) getrennt.</p>
 */
public final class LandValueCalculator {

    /** Anzahl der abgetasteten Spalten je Achse (4x4 = 16 von 256 Spalten eines Chunks). */
    private static final int[] SAMPLE_OFFSETS = {2, 6, 10, 14};

    /** Vertikales Fenster oberhalb des Bodens, in dem nach Laub (Wald) gesucht wird. */
    private static final int FOREST_SCAN_HEIGHT = 10;

    private LandValueCalculator() {
    }

    /**
     * Punkte pro Land-Value-Faktor.
     */
    public record Score(int waterPoints, int forestPoints, int heightPoints, int distancePoints, int roadPoints) {
        public int total() {
            return waterPoints + forestPoints + heightPoints + distancePoints + roadPoints;
        }

        /** Faktorweise Summe zweier Scores — für {@link PlotManager#scoreOf}, das den Score über
         * alle Chunks eines Plots aufsummiert (analog zu {@link PlotManager#priceOf}, das denselben
         * Chunk-Satz zu einem einzelnen Münzpreis verdichtet). */
        public Score plus(Score other) {
            return new Score(
                    waterPoints + other.waterPoints, forestPoints + other.forestPoints, heightPoints + other.heightPoints,
                    distancePoints + other.distancePoints, roadPoints + other.roadPoints
            );
        }
    }

    /**
     * Reine Bewertungslogik ohne Weltzugriff und ohne Config-Zugriff (nimmt bereits aufgelöste
     * Gewichte statt des Config-Objekts entgegen, damit sie ohne geladene {@code ModConfigSpec}
     * testbar ist — {@code ModConfigSpec.ConfigValue#get()} wirft sonst, solange keine Config-Datei
     * geladen wurde, siehe {@link com.urbanexpansion.land.LandManager#evaluatePurchase} für das
     * gleiche Muster).
     *
     * @param waterFraction  Anteil (0.0–1.0) der abgetasteten Spalten mit Wasser
     * @param forestFraction Anteil (0.0–1.0) der abgetasteten Spalten mit Laub in der Nähe
     * @param groundHeight   durchschnittliche Geländehöhe (Y), ohne Wasser
     * @param distanceBlocks 2D-Entfernung der Chunk-Mitte zum Rathaus in Blöcken
     * @param hasRoad        ob der Chunk Zugang zu einer Straße hat (siehe {@link SupplyCalculator#hasRoad})
     */
    public static Score score(double waterFraction, double forestFraction, int groundHeight, double distanceBlocks, boolean hasRoad,
                               int waterWeight, int forestWeight, int heightWeight, int distanceWeight, int roadWeight,
                               int idealHeight, int heightTolerance, int maxDistanceChunks) {
        int waterPoints = Math.round((float) (waterFraction * waterWeight));
        int forestPoints = Math.round((float) (forestFraction * forestWeight));

        double heightCloseness = clamp01(1.0 - Math.abs(groundHeight - idealHeight) / (double) heightTolerance);
        int heightPoints = Math.round((float) (heightCloseness * heightWeight));

        double maxDistanceBlocks = maxDistanceChunks * 16.0;
        double distanceCloseness = clamp01(1.0 - distanceBlocks / maxDistanceBlocks);
        int distancePoints = Math.round((float) (distanceCloseness * distanceWeight));

        int roadPoints = hasRoad ? roadWeight : 0;

        return new Score(waterPoints, forestPoints, heightPoints, distancePoints, roadPoints);
    }

    /**
     * Tastet den gegebenen (bereits geladenen) Chunk in einem Stichprobenraster ab und bewertet
     * ihn über {@link #score}. {@code roadBlocks} vom Aufrufer aufgelöst statt hier selbst
     * ({@link SupplyCalculator#roadBlocks}) — diese Methode kann in Schleifen über viele Chunks
     * eines Plots/einer Stadt laufen, die Config-Auflösung soll dabei nur einmal passieren.
     */
    public static Score calculate(LevelChunk chunk, BlockPos cityCenter, Set<Block> roadBlocks, CommonConfig.LandValueConfig config) {
        ChunkPos pos = chunk.getPos();

        int waterSamples = 0;
        int forestSamples = 0;
        long heightSum = 0;
        int samples = 0;

        for (int localX : SAMPLE_OFFSETS) {
            for (int localZ : SAMPLE_OFFSETS) {
                int worldSurfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, localX, localZ) - 1;
                int oceanFloorY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, localX, localZ) - 1;

                if (worldSurfaceY > oceanFloorY) {
                    waterSamples++;
                }
                if (hasNearbyLeaves(chunk, pos.getBlockX(localX), oceanFloorY, pos.getBlockZ(localZ))) {
                    forestSamples++;
                }

                heightSum += oceanFloorY;
                samples++;
            }
        }

        double waterFraction = (double) waterSamples / samples;
        double forestFraction = (double) forestSamples / samples;
        int groundHeight = (int) Math.round(heightSum / (double) samples);

        double distanceBlocks = Math.sqrt(
                Math.pow(pos.getMiddleBlockX() - cityCenter.getX(), 2) + Math.pow(pos.getMiddleBlockZ() - cityCenter.getZ(), 2)
        );
        boolean hasRoad = SupplyCalculator.hasRoad(chunk, roadBlocks);

        return score(waterFraction, forestFraction, groundHeight, distanceBlocks, hasRoad,
                config.waterWeight.get(), config.forestWeight.get(), config.heightWeight.get(), config.distanceWeight.get(), config.roadWeight.get(),
                config.idealHeight.get(), config.heightTolerance.get(), config.maxDistanceChunks.get());
    }

    private static boolean hasNearbyLeaves(LevelChunk chunk, int worldX, int groundY, int worldZ) {
        for (int y = groundY; y <= groundY + FOREST_SCAN_HEIGHT; y++) {
            if (chunk.getBlockState(new BlockPos(worldX, y, worldZ)).is(BlockTags.LEAVES)) {
                return true;
            }
        }
        return false;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
