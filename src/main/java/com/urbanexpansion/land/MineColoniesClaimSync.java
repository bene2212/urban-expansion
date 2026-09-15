package com.urbanexpansion.land;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.claim.ChunkClaimData;
import com.minecolonies.api.colony.claim.IChunkClaimData;
import com.minecolonies.core.colony.Colony;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Einziger Ort, an dem Urban Expansion mit der MineColonies-Chunk-Claim-Capability
 * ({@link IChunkClaimData}) spricht. MineColonies' eigene {@code Colony#isCoordInColony(...)} —
 * die tatsächliche Freigabe-Prüfung für das Platzieren von MineColonies-Gebäuden — liest exakt
 * diese Daten. Indem wir sie hier setzen, ersetzt unser Grundstückssystem den eingebauten
 * MineColonies-Radius, ohne Reflection oder sonstige Interna zu benötigen.
 *
 * <p>Bewusst als einzige Klasse mit MineColonies-Chunk-Claim-Wissen gehalten: ändert sich diese
 * MineColonies-API, betrifft das nur diese eine Stelle.</p>
 */
public final class MineColoniesClaimSync {

    private static final Logger LOGGER = LogUtils.getLogger();

    private MineColoniesClaimSync() {
    }

    /**
     * Ordnet den gegebenen Chunk in MineColonies der Kolonie mit {@code colonyId} zu.
     *
     * @return {@code true}, wenn der Claim gesetzt oder bereits derselben Kolonie zugeordnet war
     */
    public static boolean claim(ServerLevel level, ChunkPos pos, int colonyId) {
        IColonyManager colonyManager = IMinecoloniesAPI.getInstance().getColonyManager();
        IColony colony = colonyManager.getColonyByDimension(colonyId, level.dimension());
        if (!(colony instanceof Colony colonyImpl)) {
            LOGGER.warn("Konnte Chunk {} nicht Kolonie {} zuordnen: Kolonie nicht gefunden.", pos, colonyId);
            return false;
        }

        LevelChunk chunk = level.getChunk(pos.x, pos.z);
        IChunkClaimData claimData = colonyManager.getClaimData(level.dimension(), pos);
        if (claimData != null && claimData.getOwningColony() != 0 && claimData.getOwningColony() != colonyId) {
            LOGGER.warn("Konnte Chunk {} nicht Kolonie {} zuordnen: bereits von Kolonie {} beansprucht.",
                    pos, colonyId, claimData.getOwningColony());
            return false;
        }
        if (claimData == null) {
            ChunkClaimData freshClaimData = new ChunkClaimData();
            colonyManager.addNewChunk(colonyImpl, pos, freshClaimData);
            claimData = freshClaimData;
        }
        claimData.setOwningColony(colonyId, chunk);
        return true;
    }

    /**
     * Entfernt jede Kolonie-Zuordnung des gegebenen Chunks in MineColonies.
     */
    public static void unclaim(ServerLevel level, ChunkPos pos) {
        IChunkClaimData claimData = IMinecoloniesAPI.getInstance().getColonyManager().getClaimData(level.dimension(), pos);
        if (claimData == null) {
            return;
        }
        claimData.reset(level.getChunk(pos.x, pos.z));
    }

    /** Ob MineColonies den Chunk bereits irgendeiner Kolonie zuordnet. */
    public static boolean isClaimed(ServerLevel level, ChunkPos pos) {
        return owningColony(level, pos) != 0;
    }

    /** Die autoritative MineColonies-Colony-ID des Chunks oder {@code 0} bei keinem Claim. */
    public static int owningColony(ServerLevel level, ChunkPos pos) {
        IChunkClaimData claimData = IMinecoloniesAPI.getInstance().getColonyManager()
                .getClaimData(level.dimension(), pos);
        return claimData == null ? 0 : claimData.getOwningColony();
    }

    /**
     * Alle Chunks, die MineColonies aktuell der gegebenen Kolonie als Besitzer zuordnet — inklusive
     * dessen, was MineColonies selbst automatisch bei Koloniegründung beansprucht hat (Server-Config
     * {@code initialColonySize}). Wird genutzt, um diesen automatischen Claim direkt nach Gründung
     * gezielt auf unser eigenes Startgebiet zurückzuführen, ohne die Größe dieses Radius selbst
     * kennen oder erraten zu müssen.
     */
    public static Set<ChunkPos> chunksClaimedBy(ServerLevel level, int colonyId) {
        Set<ChunkPos> result = new HashSet<>();
        Map<ChunkPos, IChunkClaimData> claimData = IMinecoloniesAPI.getInstance().getColonyManager().getClaimData(level.dimension());
        for (Map.Entry<ChunkPos, IChunkClaimData> entry : claimData.entrySet()) {
            if (entry.getValue() != null && entry.getValue().getOwningColony() == colonyId) {
                result.add(entry.getKey());
            }
        }
        return result;
    }
}
