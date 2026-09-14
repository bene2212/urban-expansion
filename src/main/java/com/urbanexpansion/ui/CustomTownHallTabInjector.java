package com.urbanexpansion.ui;

import com.ldtteam.blockui.BOScreen;
import com.minecolonies.core.client.gui.townhall.AbstractWindowTownHall;
import com.minecolonies.core.client.gui.townhall.WindowMainPage;
import com.urbanexpansion.network.RequestPlotsPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Klinkt die beiden eigenen Lesezeichen (Dashboard, Grundstücke — siehe {@link CustomTownHallTabs})
 * in JEDE Seite des MineColonies-Rathausfensters ein (nicht nur die "Actions"-Startseite), damit
 * beide sich wie echte, gleichwertige Rathaus-Seiten anfühlen statt wie ein Button, der ein
 * separates Menü öffnet — direkte Reaktion auf Nutzer-Feedback nach der ersten Umsetzung.
 *
 * <p>Geprüft gegen {@link AbstractWindowTownHall} (die gemeinsame Basisklasse aller 7 Tabs), nicht
 * nur {@code WindowMainPage}, damit die Leisten auf jeder Seite erscheinen. {@link WindowDashboardPage}/
 * {@link WindowPlotsPage} selbst sind bewusst KEINE {@link AbstractWindowTownHall} (siehe deren
 * Klassendoku), tauchen also hier nicht auf — fügen das jeweils fehlende Lesezeichen der ANDEREN
 * eigenen Seite stattdessen selbst hinzu (siehe {@link CustomTownHallTabs}).</p>
 */
public final class CustomTownHallTabInjector {

    private CustomTownHallTabInjector() {
    }

    /** Opens the city book when entering the town hall from the world. Navigation back to
     * MineColonies actions inside an already-open menu remains available. The vanilla window
     * stays as a fallback until the server returns the city snapshot. */
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getCurrentScreen() == null
                && event.getNewScreen() instanceof BOScreen screen
                && screen.getWindow() instanceof WindowMainPage) {
            PacketDistributor.sendToServer(RequestPlotsPayload.INSTANCE);
        }
    }

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof BOScreen boScreen) || !(boScreen.getWindow() instanceof AbstractWindowTownHall)) {
            return;
        }

        CustomTownHallTabs.addDashboardBookmark(boScreen.getWindow());
        CustomTownHallTabs.addPlotsBookmark(boScreen.getWindow());
    }
}
