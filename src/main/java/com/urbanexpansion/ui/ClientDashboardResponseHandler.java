package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingTownHall;
import com.urbanexpansion.network.DashboardPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-seitiger Empfänger von {@link DashboardPayload}: öffnet damit {@link WindowDashboardPage}.
 * Löst das dafür nötige {@code BuildingTownHall.View} unabhängig vom gerade offenen Fenster über
 * {@link IColonyManager} auf (analog zu {@code BlockHutTownHall#useItemOn}), da MineColonies'
 * Fensterklassen ihre {@code buildingView} nur {@code protected} halten und von außerhalb ihrer
 * eigenen Klassenhierarchie nicht zugänglich machen.
 *
 * <p>{@code IPayloadHandler#handle} läuft laut NeoForge nicht garantiert auf dem Haupt-/Render-Thread
 * — der Fensteraufbau wird deshalb über {@link IPayloadContext#enqueueWork(Runnable)} dorthin
 * verlegt (siehe ausführliche Begründung in {@link ClientPlotsResponseHandler}).</p>
 */
public final class ClientDashboardResponseHandler {

    private ClientDashboardResponseHandler() {
    }

    public static void handle(DashboardPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> open(payload));
    }

    private static void open(DashboardPayload payload) {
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

        new WindowDashboardPage(townHallView, payload).open();
    }
}
