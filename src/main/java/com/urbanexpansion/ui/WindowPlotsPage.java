package com.urbanexpansion.ui;

import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Gradient;
import com.ldtteam.blockui.controls.Text;
import com.ldtteam.blockui.views.View;
import com.minecolonies.core.client.gui.AbstractBuildingWindow;
import com.minecolonies.core.client.gui.townhall.WindowAlliancePage;
import com.minecolonies.core.client.gui.townhall.WindowCitizenPage;
import com.minecolonies.core.client.gui.townhall.WindowInfoPage;
import com.minecolonies.core.client.gui.townhall.WindowMainPage;
import com.minecolonies.core.client.gui.townhall.WindowPermissionsPage;
import com.minecolonies.core.client.gui.townhall.WindowSettings;
import com.minecolonies.core.client.gui.townhall.WindowStatsPage;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingTownHall;
import com.urbanexpansion.UrbanExpansionMod;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.PurchasablePlotInfo;
import com.urbanexpansion.network.RequestLandPurchasePayload;
import com.urbanexpansion.network.RequestPlotSalePayload;
import com.urbanexpansion.network.TerrainTileInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Supplier;

import static com.minecolonies.api.util.constant.WindowConstants.*;

/**
 * Die Rathaus-"Seite" für die Grundstücksverwaltung: eigener Reiter statt eines Miniatur-Abschnitts
 * im Dashboard (Nutzer-Feedback — Kauf UND Verkauf sollen genug Platz für eine "richtige" Minimap
 * bekommen). Bindet wie {@link WindowDashboardPage} dasselbe gemeinsame Buch-/Lesezeichen-Layout
 * über {@code assets/urbanexpansion/gui/plots.xml} ein; erbt aus denselben Gründen NICHT von
 * {@code AbstractWindowTownHall}, sondern direkt von {@link AbstractBuildingWindow} (siehe
 * {@link WindowDashboardPage}s Klassendoku für die Details) und registriert dieselben 7
 * MineColonies-Navigations-Buttons plus das Dashboard-Lesezeichen (siehe
 * {@link CustomTownHallTabs#addDashboardBookmark}), damit man zwischen beiden eigenen Reitern
 * wechseln kann.
 *
 * <p>Die Karte zeichnet echtes Gelände als durchgehenden, blickdichten Hintergrund (chunk-genau,
 * {@link #renderTerrain}) und darüber ein halbtransparentes Plot-Overlay (gröber, {@code
 * plotSizeChunks} Chunks je Zelle, {@link #renderPlots}) — bewusst NICHT blickdicht, damit das
 * Gelände durchscheint ("Minimap"-Charakter statt reinem Rasterbild, direkte Nutzer-Vorgabe).</p>
 */
public class WindowPlotsPage extends AbstractBuildingWindow<BuildingTownHall.View> {

    /** Kantenlänge einer Terrain-Kachel (1 Chunk) in Pixeln — klein gehalten, damit auch eine an
     * das Plotlimit gewachsene Stadt noch auf die Karte passt. */
    private static final int CHUNK_CELL_SIZE = 5;

    /** Sichtbarer Rand zwischen benachbarten Plot-Overlay-Kacheln, damit das Plot-Raster trotz
     * Transparenz erkennbar bleibt. */
    private static final int PLOT_OVERLAY_GAP = 1;

    public WindowPlotsPage(BuildingTownHall.View townHall, PlotsPayload payload) {
        super(townHall, ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "gui/plots.xml"));

        registerButton(BUTTON_ACTIONS, () -> new WindowMainPage(townHall).open());
        registerButton(BUTTON_INFOPAGE, () -> new WindowInfoPage(townHall).open());
        registerButton(BUTTON_PERMISSIONS, () -> new WindowPermissionsPage(townHall).open());
        registerButton(BUTTON_CITIZENS, () -> new WindowCitizenPage(townHall).open());
        registerButton(BUTTON_STATS, () -> new WindowStatsPage(townHall).open());
        registerButton(BUTTON_SETTINGS, () -> new WindowSettings(townHall).open());
        registerButton(BUTTON_ALLIANCE, () -> new WindowAlliancePage(townHall).open());
        CustomTownHallTabs.addDashboardBookmark(this);

        findPaneOfTypeByID("plotsTitle", Text.class)
                .setText(Component.translatable("urbanexpansion.ui.plots.title", payload.cityName()));

        View mapArea = findPaneOfTypeByID("mapArea", View.class);
        renderTerrain(mapArea, payload);
        renderPlots(mapArea, payload);
    }

    @Override
    protected boolean shouldRenderDefaultSidebar() {
        return false;
    }

    /**
     * Blickdichter Geländehintergrund, eine Kachel je Chunk — Farbe wie ein Vanilla-Kartenitem sie
     * einfärben würde (siehe {@code PlotsCommand#terrainTilesCovering}). Ohne Lücke zwischen
     * Kacheln, damit ein durchgehendes Bild statt eines Rasters entsteht.
     */
    private void renderTerrain(View mapArea, PlotsPayload payload) {
        int centerX = mapArea.getWidth() / 2;
        int centerY = mapArea.getHeight() / 2;

        for (TerrainTileInfo tile : payload.terrainTiles()) {
            int cellX = centerX + tile.dx() * CHUNK_CELL_SIZE - CHUNK_CELL_SIZE / 2;
            int cellY = centerY + tile.dz() * CHUNK_CELL_SIZE - CHUNK_CELL_SIZE / 2;
            int red = (tile.color() >> 16) & 0xFF;
            int green = (tile.color() >> 8) & 0xFF;
            int blue = tile.color() & 0xFF;
            addSolidRect(mapArea, cellX, cellY, CHUNK_CELL_SIZE, CHUNK_CELL_SIZE, red, green, blue, 255);
        }
    }

    /**
     * Halbtransparentes Plot-Overlay über dem Gelände: Rathaus-Plot golden, übrige Start-Plots
     * dunkler (nicht verkäuflich, kein Klick), gekaufte Plots blau mit Verkaufen-Klick/-Tooltip,
     * kaufbare Plots grün mit Kaufen-Klick/-Tooltip — dieselbe Fläche wie {@link #renderTerrain},
     * nur in Plot- statt Chunk-Rasterzellen (Größe {@code payload.plotSizeChunks()} × {@link
     * #CHUNK_CELL_SIZE}, damit beide Raster exakt aufeinander ausgerichtet sind).
     */
    private void renderPlots(View mapArea, PlotsPayload payload) {
        int centerX = mapArea.getWidth() / 2;
        int centerY = mapArea.getHeight() / 2;
        int plotStep = payload.plotSizeChunks() * CHUNK_CELL_SIZE;
        int overlaySize = Math.max(1, plotStep - PLOT_OVERLAY_GAP);

        for (PlotInfo plot : payload.ownedPlots()) {
            int cellX = centerX + plot.dx() * plotStep - overlaySize / 2;
            int cellY = centerY + plot.dz() * plotStep - overlaySize / 2;
            boolean isTownHall = plot.dx() == 0 && plot.dz() == 0;

            if (isTownHall) {
                addSolidRect(mapArea, cellX, cellY, overlaySize, overlaySize, 220, 180, 30, 170);
            } else if (plot.sellable()) {
                addSolidRect(mapArea, cellX, cellY, overlaySize, overlaySize, 70, 130, 210, 140);
                addInvisibleButton(mapArea, cellX, cellY, overlaySize,
                        () -> new RequestPlotSalePayload(plot.dx(), plot.dz()),
                        Component.translatable("urbanexpansion.ui.plots.map.sell", plot.sellPrice()));
            } else {
                addSolidRect(mapArea, cellX, cellY, overlaySize, overlaySize, 150, 110, 40, 130);
            }
        }

        for (PurchasablePlotInfo candidate : payload.purchasablePlots()) {
            int cellX = centerX + candidate.plotDx() * plotStep - overlaySize / 2;
            int cellY = centerY + candidate.plotDz() * plotStep - overlaySize / 2;

            addSolidRect(mapArea, cellX, cellY, overlaySize, overlaySize, 60, 160, 60, 140);
            addInvisibleButton(mapArea, cellX, cellY, overlaySize,
                    () -> new RequestLandPurchasePayload(candidate.plotDx(), candidate.plotDz()),
                    Component.translatable("urbanexpansion.ui.plots.map.buy", candidate.price()));
        }
    }

    /**
     * Unsichtbarer Klick-Bereich über einer bereits gezeichneten Farbfläche (siehe
     * {@link #addSolidRect}) — {@link ButtonImage} ohne Textur rendert nichts Sichtbares, dient
     * hier nur dem Klick-Handling/Tooltip, die Farbe kommt aus dem darunterliegenden {@link Gradient}.
     */
    private void addInvisibleButton(View parent, int x, int y, int size,
                                     Supplier<CustomPacketPayload> payloadSupplier,
                                     MutableComponent tooltip) {
        ButtonImage button = new ButtonImage();
        button.setPosition(x, y);
        button.setSize(size, size);
        button.setHandler(ignored -> PacketDistributor.sendToServer(payloadSupplier.get()));
        parent.addChild(button);
        // Tooltip muss NACH addChild gebaut werden, siehe CustomTownHallTabs.
        PaneBuilders.singleLineTooltip(tooltip, button);
    }

    private void addSolidRect(View parent, int x, int y, int width, int height, int red, int green, int blue, int alpha) {
        Gradient rect = new Gradient();
        rect.setPosition(x, y);
        rect.setSize(width, height);
        rect.setGradientStart(red, green, blue, alpha);
        rect.setGradientEnd(red, green, blue, alpha);
        parent.addChild(rect);
    }
}
