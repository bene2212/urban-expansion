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
 */
public final class ClientPlotsResponseHandler {

    private ClientPlotsResponseHandler() {
    }

    public static void handle(PlotsPayload payload, IPayloadContext context) {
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
