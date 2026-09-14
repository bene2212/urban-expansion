package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingTownHall;
import com.urbanexpansion.network.PlotsPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-seitiger Empfänger von {@link PlotsPayload}: öffnet damit {@link WindowPlotsPage}. Löst
 * das dafür nötige {@code BuildingTownHall.View} unabhängig vom gerade offenen Fenster über
 * {@link IColonyManager} auf, analog zu {@link ClientDashboardResponseHandler}.
 *
 * <p>{@code IPayloadHandler#handle} läuft laut NeoForge NICHT garantiert auf dem Haupt-/Render-Thread,
 * sondern typischerweise auf dem Netzwerk-Thread — deshalb wird der komplette Fensteraufbau über
 * {@link IPayloadContext#enqueueWork(Runnable)} auf den Haupt-Thread verlegt. Das war vorher kein
 * sichtbares Problem, solange {@link WindowPlotsPage} nur reine BlockUI-Pane-Objekte anlegte (kein
 * GL-Aufruf). Seit {@code WindowPlotsPage#renderTerrain} dort direkt eine {@code DynamicTexture}
 * erzeugt/registriert (ein ECHTER GL-Aufruf), führte ein Aufruf vom Netzwerk-Thread aus zu
 * verfälschten/falsch positionierten Kartentexturen (GL ist Thread-gebunden) — sichtbar u. a. als
 * Versatz zwischen Terrain-Textur und Chunk-/Plot-Raster, obwohl beide dieselbe Koordinatenformel
 * verwenden.</p>
 */
public final class ClientPlotsResponseHandler {

    private ClientPlotsResponseHandler() {
    }

    public static void handle(PlotsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> open(payload));
    }

    private static void open(PlotsPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(mc.level, mc.player);
        if (colony == null) {
            return;
        }

        IBuildingView buildingView = IColonyManager.getInstance().getBuildingView(colony.getDimension(), colony.getCenter());
        if (!(buildingView instanceof BuildingTownHall.View townHallView)) {
            return;
        }

        new WindowPlotsPage(townHallView, payload).open();
    }
}
