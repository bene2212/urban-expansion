package com.urbanexpansion.ui;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Image;
import com.minecolonies.core.client.gui.townhall.AbstractWindowTownHall;
import com.urbanexpansion.network.RequestDashboardPayload;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Klinkt eine 8. Lesezeichen-Leiste in JEDE Seite des MineColonies-Rathausfensters ein (nicht nur
 * die "Actions"-Startseite), damit das Dashboard sich wie eine echte, gleichwertige Rathaus-Seite
 * anfühlt statt wie ein Button, der ein separates Menü öffnet — direkte Reaktion auf Nutzer-
 * Feedback nach der ersten Umsetzung.
 *
 * <p>Geprüft gegen {@link AbstractWindowTownHall} (die gemeinsame Basisklasse aller 7 Tabs), nicht
 * nur {@code WindowMainPage}, damit die Leiste auf jeder Seite erscheint. {@link WindowDashboardPage}
 * selbst ist bewusst KEINE {@link AbstractWindowTownHall} (siehe deren Klassendoku), taucht also
 * hier nicht auf — funktional unkritisch, da {@link WindowDashboardPage} die 7 normalen Tabs selbst
 * registriert und der Spieler von dort aus jederzeit zurück navigieren kann.</p>
 *
 * <p>MineColonies hat für die 7 bestehenden Tabs nur 6 einzigartige Lesezeichen-Grafiken (Settings
 * nutzt bereits {@code bookmark_short_ribbon_06.png} doppelt) — es gibt keine "freie" 8. Grafik.
 * Statt ein neues Textur-Asset zu entwerfen, wird dieselbe Grafik ein drittes Mal wiederverwendet;
 * ebenso das existierende Stats-Icon für den Klick-Button. Rein visuell leicht austauschbar, siehe
 * {@link #RIBBON_TEXTURE}/{@link #ICON_TEXTURE}.</p>
 */
public final class TownHallDashboardTabInjector {

    private static final ResourceLocation RIBBON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecolonies", "textures/gui/bookmark_short_ribbon_06.png");
    private static final ResourceLocation ICON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecolonies", "textures/gui/red_wax_stats.png");

    // Die 7 bestehenden Tabs haengen links vom Buch (Buchbild "pos 75 0 size 374 243", Tabs bei
    // x=56/62 - links ausserhalb bzw. leicht ueberlappend mit dem Buchrand). Auf der linken Seite
    // ist nach 7 Tabs bei 24px Abstand kein Platz mehr fuer einen 8. (Nutzer-Feedback: Leiste
    // stattdessen an den rechten Buchrand). Rechter Buchrand liegt bei x=449 (75+374); der Bereich
    // x=449-524 ist in windowtownhall.xml komplett frei. Position spiegelt das linke Muster
    // (Ribbon aussen, Icon 6px weiter innen/2px tiefer) auf derselben Hoehe wie der "Actions"-Tab.
    private static final int RIBBON_X = 449;
    private static final int RIBBON_Y = 71;
    private static final int RIBBON_WIDTH = 31;
    private static final int RIBBON_HEIGHT = 14;

    private static final int ICON_X = 455;
    private static final int ICON_Y = 69;
    private static final int ICON_SIZE = 17;

    private TownHallDashboardTabInjector() {
    }

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof BOScreen boScreen) || !(boScreen.getWindow() instanceof AbstractWindowTownHall)) {
            return;
        }

        Image ribbon = new Image();
        ribbon.setPosition(RIBBON_X, RIBBON_Y);
        ribbon.setSize(RIBBON_WIDTH, RIBBON_HEIGHT);
        ribbon.setImage(RIBBON_TEXTURE, false);
        boScreen.getWindow().addChild(ribbon);

        ButtonImage tabButton = new ButtonImage();
        tabButton.setPosition(ICON_X, ICON_Y);
        tabButton.setSize(ICON_SIZE, ICON_SIZE);
        tabButton.setTextures(new WidgetSprites(ICON_TEXTURE, ICON_TEXTURE, ICON_TEXTURE, ICON_TEXTURE));
        tabButton.setHandler(ignored -> PacketDistributor.sendToServer(RequestDashboardPayload.INSTANCE));
        boScreen.getWindow().addChild(tabButton);
        // Tooltip muss NACH addChild gebaut werden: PaneBuilders.singleLineTooltip liest
        // pane.getWindow(), das erst durch addChild (View#postAddChild) gesetzt wird - vorher
        // crasht es mit "Hover pane does not have parent window specified" (live verifiziert).
        PaneBuilders.singleLineTooltip(Component.translatable("urbanexpansion.ui.dashboard.button"), tabButton);
    }
}
