package com.urbanexpansion.ui;

import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Image;
import com.ldtteam.blockui.views.View;
import com.urbanexpansion.network.RequestDashboardPayload;
import com.urbanexpansion.network.RequestPlotsPayload;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fügt eines der beiden eigenen Lesezeichen (Dashboard/Grundstücke) am rechten Buchrand des
 * Rathausfensters hinzu — die 7 MineColonies-Tabs füllen die linke Seite bereits vollständig
 * (Nutzer-Feedback), rechts (x=449-524) ist Platz frei. Genutzt von zwei Stellen:
 *
 * <ol>
 *     <li>Den {@code ScreenEvent}-Injectoren ({@link TownHallDashboardTabInjector}/
 *     {@link TownHallPlotsTabInjector}), die beide Lesezeichen auf jede der 7 MineColonies-Seiten
 *     einhängen.</li>
 *     <li>{@link WindowDashboardPage}/{@link WindowPlotsPage} selbst, die sich damit gegenseitig
 *     verlinken — beide sind bewusst KEINE {@code AbstractWindowTownHall} (siehe deren
 *     Klassendoku), bekommen die injizierten Lesezeichen also nicht automatisch und müssen das
 *     Lesezeichen der jeweils ANDEREN eigenen Seite selbst hinzufügen, damit man zwischen beiden
 *     wechseln kann, ohne über eine MineColonies-Seite umzuwegen.</li>
 * </ol>
 */
final class CustomTownHallTabs {

    private static final ResourceLocation RIBBON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecolonies", "textures/gui/bookmark_short_ribbon_06.png");
    private static final ResourceLocation DASHBOARD_ICON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecolonies", "textures/gui/red_wax_stats.png");
    private static final ResourceLocation PLOTS_ICON_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecolonies", "textures/gui/red_wax_work_orders.png");

    // Rechter Buchrand liegt bei x=449 (Buchbild "pos 75 0 size 374 243", 75+374=449); der Bereich
    // x=449-524 ist in windowtownhall.xml komplett frei. Slot 0 (Dashboard) spiegelt das linke
    // Muster auf Höhe des "Actions"-Tabs; Slot 1 (Grundstücke) liegt exakt eine Zeile darunter,
    // dasselbe 24px-Rastermaß, das die 7 linken Lesezeichen bereits nutzen (73/97/121/...).
    private static final int RIBBON_X = 449;
    private static final int BASE_RIBBON_Y = 71;
    private static final int SLOT_HEIGHT = 24;
    private static final int RIBBON_WIDTH = 31;
    private static final int RIBBON_HEIGHT = 14;

    private static final int ICON_OFFSET_X = 6;
    private static final int ICON_OFFSET_Y = -2;
    private static final int ICON_SIZE = 17;

    static final int SLOT_DASHBOARD = 0;
    static final int SLOT_PLOTS = 1;

    private CustomTownHallTabs() {
    }

    static void addDashboardBookmark(View target) {
        addBookmark(target, SLOT_DASHBOARD, DASHBOARD_ICON_TEXTURE,
                Component.translatable("urbanexpansion.ui.dashboard.button"),
                () -> PacketDistributor.sendToServer(RequestDashboardPayload.INSTANCE));
    }

    static void addPlotsBookmark(View target) {
        addBookmark(target, SLOT_PLOTS, PLOTS_ICON_TEXTURE,
                Component.translatable("urbanexpansion.ui.plots.button"),
                () -> PacketDistributor.sendToServer(RequestPlotsPayload.INSTANCE));
    }

    private static void addBookmark(View target, int slot, ResourceLocation iconTexture, MutableComponent tooltip, Runnable onClick) {
        int ribbonY = BASE_RIBBON_Y + slot * SLOT_HEIGHT;

        Image ribbon = new Image();
        ribbon.setPosition(RIBBON_X, ribbonY);
        ribbon.setSize(RIBBON_WIDTH, RIBBON_HEIGHT);
        ribbon.setImage(RIBBON_TEXTURE, false);
        target.addChild(ribbon);

        ButtonImage tabButton = new ButtonImage();
        tabButton.setPosition(RIBBON_X + ICON_OFFSET_X, ribbonY + ICON_OFFSET_Y);
        tabButton.setSize(ICON_SIZE, ICON_SIZE);
        tabButton.setTextures(new WidgetSprites(iconTexture, iconTexture, iconTexture, iconTexture));
        tabButton.setHandler(ignored -> onClick.run());
        target.addChild(tabButton);
        // Tooltip muss NACH addChild gebaut werden: PaneBuilders.singleLineTooltip liest
        // pane.getWindow(), das erst durch addChild (View#postAddChild) gesetzt wird - vorher
        // crasht es mit "Hover pane does not have parent window specified" (live verifiziert).
        PaneBuilders.singleLineTooltip(tooltip, tabButton);
    }
}
