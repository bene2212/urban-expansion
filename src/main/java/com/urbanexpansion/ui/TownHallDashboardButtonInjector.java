package com.urbanexpansion.ui;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.controls.ButtonImage;
import com.minecolonies.core.client.gui.townhall.WindowMainPage;
import com.urbanexpansion.network.RequestDashboardPayload;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Klinkt einen Dashboard-Button in die "Actions"-Seite ({@link WindowMainPage}) des
 * MineColonies-Rathausfensters ein, damit das Rathaus selbst zum Einstiegspunkt für
 * {@link CityDashboardScreen} wird, nicht nur der Chat-Befehl.
 *
 * <p>Rein client-seitig — referenziert {@link BOScreen}/{@link WindowMainPage}/{@code Screen}
 * direkt und wird deshalb ausschliesslich aus der client-only
 * {@code com.urbanexpansion.UrbanExpansionModClient} registriert, nie aus gemeinsamem Code (siehe
 * {@code com.urbanexpansion.network.NetworkHandler} für die gleiche Dist-Falle bei
 * Methodenreferenzen).</p>
 *
 * <p>MineColonies' Rathausfenster ist keine modul-basierte Fensterarchitektur wie normale
 * Arbeitsgebäude, sondern eine feste Java-Klasse pro Seite, die komplett eigenes BlockUI-Rendering
 * betreibt ({@link BOScreen} ruft nie die vanilla Widget-Liste auf) — ein normaler
 * {@code ScreenEvent.Init.Post#addListener(vanillaButton)} würde daher nie gezeichnet. Stattdessen
 * wird der Button direkt in den BlockUI-Fensterbaum gehängt ({@code BOWindow#addChild}).</p>
 */
public final class TownHallDashboardButtonInjector {

    private static final int BUTTON_X = 446;
    private static final int BUTTON_Y = 216;
    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 18;

    private TownHallDashboardButtonInjector() {
    }

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof BOScreen boScreen) || !(boScreen.getWindow() instanceof WindowMainPage)) {
            return;
        }

        ButtonImage button = new ButtonImage();
        button.setText(Component.translatable("urbanexpansion.ui.dashboard.button"));
        button.setPosition(BUTTON_X, BUTTON_Y);
        button.setSize(BUTTON_WIDTH, BUTTON_HEIGHT);
        button.setHandler(ignored -> PacketDistributor.sendToServer(RequestDashboardPayload.INSTANCE));

        boScreen.getWindow().addChild(button);
    }
}
