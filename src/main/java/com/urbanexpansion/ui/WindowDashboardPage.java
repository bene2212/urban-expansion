package com.urbanexpansion.ui;

import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Gradient;
import com.ldtteam.blockui.controls.Text;
import com.ldtteam.blockui.controls.TextField;
import com.ldtteam.blockui.controls.TextFieldVanilla;
import com.ldtteam.blockui.views.View;
import com.minecolonies.api.colony.buildings.workerbuildings.ITownHallView;
import com.minecolonies.core.client.gui.AbstractBuildingWindow;
import com.minecolonies.core.client.gui.map.MinecraftMap;
import com.minecolonies.core.client.gui.townhall.WindowAlliancePage;
import com.minecolonies.core.client.gui.townhall.WindowCitizenPage;
import com.minecolonies.core.client.gui.townhall.WindowInfoPage;
import com.minecolonies.core.client.gui.townhall.WindowMainPage;
import com.minecolonies.core.client.gui.townhall.WindowPermissionsPage;
import com.minecolonies.core.client.gui.townhall.WindowSettings;
import com.minecolonies.core.client.gui.townhall.WindowStatsPage;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingTownHall;
import com.urbanexpansion.UrbanExpansionMod;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PurchasableChunkInfo;
import com.urbanexpansion.network.RequestLandPurchasePayload;
import com.urbanexpansion.network.RequestRepayLoanPayload;
import com.urbanexpansion.network.RequestTakeLoanPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.minecolonies.api.util.constant.WindowConstants.*;

/**
 * Die Rathaus-"Seite" für das Dashboard (Phase 11, Nachbesserung): bindet über
 * {@code assets/urbanexpansion/gui/dashboard.xml} dasselbe gemeinsame Buch-/Lesezeichen-Layout ein
 * wie MineColonies' eigene Rathausseiten ({@code minecolonies:gui/townhall/windowtownhall.xml}),
 * damit sich das Dashboard wie eine echte Seite desselben Buchs anfühlt statt wie ein separates
 * Popup-Menü.
 *
 * <p>Erbt bewusst NICHT von {@code AbstractWindowTownHall} (dessen Konstruktor feste Panes wie
 * {@code actions0}/{@code actions1} erwartet, die für eine neue Tab-ID nicht existieren), sondern
 * direkt von {@link AbstractBuildingWindow} — derselben Ebene, von der {@code AbstractWindowTownHall}
 * selbst erbt. {@link #shouldRenderDefaultSidebar()} wird wie dort auf {@code false} gesetzt, damit
 * nicht zusätzlich die generische, modul-basierte Tab-Leiste normaler Arbeitsgebäude gerendert
 * wird.</p>
 *
 * <p>Da das gemeinsame Layout die 7 bestehenden Lesezeichen-Buttons (Actions/Info/.../Settings)
 * mit einbindet, aber NICHT deren Klick-Verhalten (das steckt in
 * {@code AbstractWindowTownHall}s Konstruktor, den diese Klasse bewusst nicht erbt), registriert
 * dieser Konstruktor dieselben 7 Buttons selbst — sonst wären sie von unserer Seite aus tote
 * Deko und der Spieler könnte nicht mehr zurück zu den MineColonies-Tabs navigieren.</p>
 */
public class WindowDashboardPage extends AbstractBuildingWindow<BuildingTownHall.View> {

    private static final int CHART_MAX_HEIGHT = 60;
    private static final int MAP_CELL_SIZE = 8;
    private static final int MAP_CELL_GAP = 1;

    public WindowDashboardPage(BuildingTownHall.View townHall, DashboardPayload payload) {
        super(townHall, ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "gui/dashboard.xml"));

        registerButton(BUTTON_ACTIONS, () -> new WindowMainPage(townHall).open());
        registerButton(BUTTON_INFOPAGE, () -> new WindowInfoPage(townHall).open());
        registerButton(BUTTON_PERMISSIONS, () -> new WindowPermissionsPage(townHall).open());
        registerButton(BUTTON_CITIZENS, () -> new WindowCitizenPage(townHall).open());
        registerButton(BUTTON_STATS, () -> new WindowStatsPage(townHall).open());
        registerButton(BUTTON_SETTINGS, () -> new WindowSettings(townHall).open());
        registerButton(BUTTON_ALLIANCE, () -> new WindowAlliancePage(townHall).open());

        findPaneOfTypeByID("dashboardTitle", Text.class)
                .setText(Component.translatable("urbanexpansion.ui.dashboard.title", payload.cityName()));

        findPaneOfTypeByID("treasury", Text.class)
                .setText(Component.translatable("urbanexpansion.ui.dashboard.budget.treasury", payload.budget().treasuryBalance()));
        findPaneOfTypeByID("income", Text.class)
                .setText(Component.translatable("urbanexpansion.ui.dashboard.budget.income", payload.budget().totalIncome()));
        findPaneOfTypeByID("expenses", Text.class)
                .setText(Component.translatable("urbanexpansion.ui.dashboard.budget.expenses", payload.budget().totalExpenses()));
        findPaneOfTypeByID("loan", Text.class)
                .setText(Component.translatable("urbanexpansion.ui.dashboard.budget.loan", payload.budget().loanOutstanding()));

        findPaneOfTypeByID("dashboardCitizens", Text.class).setText(Component.translatable(
                "urbanexpansion.ui.dashboard.stats.citizens", payload.stats().citizenCount(), payload.stats().employedCount()));
        findPaneOfTypeByID("businesses", Text.class).setText(Component.translatable(
                "urbanexpansion.ui.dashboard.stats.businesses", payload.stats().businessCount(), payload.stats().totalBusinessProfit()));

        renderChart(findPaneOfTypeByID("chartArea", View.class), payload);
        renderMap(findPaneOfTypeByID("mapArea", View.class), payload, townHall);
        wireLoanControls();
    }

    /**
     * Verdrahtet "Kredit aufnehmen"/"Kredit zurückzahlen" mit dem Betragsfeld daneben — direkte
     * Umsetzung des Design-Reviews: Kreditaktionen sollen aus dem Dashboard heraus möglich sein,
     * nicht nur über {@code /urbanexpansion city loan take|repay}.
     */
    private void wireLoanControls() {
        TextFieldVanilla amountField = findPaneOfTypeByID("loanAmount", TextFieldVanilla.class);
        amountField.setFilter(new DigitsOnlyFilter());

        findPaneOfTypeByID("takeLoanButton", ButtonImage.class).setHandler(ignored ->
                PacketDistributor.sendToServer(new RequestTakeLoanPayload(parseAmount(amountField.getText()))));
        findPaneOfTypeByID("repayLoanButton", ButtonImage.class).setHandler(ignored ->
                PacketDistributor.sendToServer(new RequestRepayLoanPayload(parseAmount(amountField.getText()))));
    }

    private static long parseAmount(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    @Override
    protected boolean shouldRenderDefaultSidebar() {
        return false;
    }

    private void renderChart(View chartArea, DashboardPayload payload) {
        long income = Math.max(payload.budget().totalIncome(), 0);
        long expenses = Math.max(payload.budget().totalExpenses(), 0);
        long max = Math.max(Math.max(income, expenses), 1);

        int incomeHeight = (int) (income * (long) CHART_MAX_HEIGHT / max);
        int expenseHeight = (int) (expenses * (long) CHART_MAX_HEIGHT / max);

        addSolidRect(chartArea, 0, CHART_MAX_HEIGHT - incomeHeight, 30, incomeHeight, 60, 160, 60, 255);
        addSolidRect(chartArea, 40, CHART_MAX_HEIGHT - expenseHeight, 30, expenseHeight, 160, 60, 60, 255);
    }

    /**
     * Zeichnet echtes Gelände als Hintergrund (siehe {@link #renderTerrain}), darüber gekaufte
     * Grundstücke als flache Farbflächen (rein informativ) und angrenzende, kaufbare Chunks als
     * echte Buttons mit Preis-Tooltip — Design-Prinzip: interaktive Elemente sollen auch wie
     * Buttons aussehen, statische Flächen nicht. Ein Klick sendet {@link RequestLandPurchasePayload};
     * die Antwort öffnet über {@link ClientDashboardResponseHandler} ohnehin ein frisches
     * {@link WindowDashboardPage}, die Karte aktualisiert sich also von selbst.
     */
    private void renderMap(View mapArea, DashboardPayload payload, BuildingTownHall.View townHall) {
        renderTerrain(mapArea, townHall);

        int centerX = mapArea.getWidth() / 2;
        int centerY = mapArea.getHeight() / 2;
        int step = MAP_CELL_SIZE + MAP_CELL_GAP;

        for (PlotInfo plot : payload.plots()) {
            int cellX = centerX + plot.dx() * step - MAP_CELL_SIZE / 2;
            int cellY = centerY + plot.dz() * step - MAP_CELL_SIZE / 2;
            boolean isTownHall = plot.dx() == 0 && plot.dz() == 0;
            if (isTownHall) {
                addSolidRect(mapArea, cellX, cellY, MAP_CELL_SIZE, MAP_CELL_SIZE, 220, 180, 30, 255);
            } else {
                addSolidRect(mapArea, cellX, cellY, MAP_CELL_SIZE, MAP_CELL_SIZE, 70, 130, 210, 255);
            }
        }

        for (PurchasableChunkInfo candidate : payload.purchasableChunks()) {
            int cellX = centerX + candidate.dx() * step - MAP_CELL_SIZE / 2;
            int cellY = centerY + candidate.dz() * step - MAP_CELL_SIZE / 2;

            ButtonImage buyButton = new ButtonImage();
            buyButton.setPosition(cellX, cellY);
            buyButton.setSize(MAP_CELL_SIZE, MAP_CELL_SIZE);
            buyButton.setHandler(ignored -> PacketDistributor.sendToServer(
                    new RequestLandPurchasePayload(candidate.dx(), candidate.dz())));
            mapArea.addChild(buyButton);
            // Tooltip muss NACH addChild gebaut werden, siehe TownHallDashboardTabInjector.
            PaneBuilders.singleLineTooltip(
                    Component.translatable("urbanexpansion.ui.dashboard.map.buy", candidate.price()), buyButton);
        }
    }

    /**
     * Legt echtes Gelände als Hintergrund der Grundstückskarte, damit man sieht, was man kauft —
     * Nutzer-Feedback nach der ersten Umsetzung. Nutzt {@link ITownHallView#getMapDataList()}, das
     * Rathaus hält bereits echte, vom Spiel selbst befüllte Kartenkacheln synchron (dieselben Daten,
     * die MineColonies' eigene {@code WindowColonyMap} anzeigt) — kein eigenes Gelände-Sampling
     * nötig. Wählt die feinste (kleinste) Kachel, die die Rathausposition abdeckt, und skaliert sie
     * so, dass 1 Chunk exakt einer Rasterzelle entspricht (siehe {@link #MAP_CELL_SIZE}). Falls noch
     * keine Kartendaten vorliegen (frisch gegründete Stadt), wird einfach nichts gezeichnet.
     */
    private void renderTerrain(View mapArea, BuildingTownHall.View townHall) {
        BlockPos townHallPos = townHall.getID();
        ITownHallView.MapEntry best = null;
        int bestScale = Integer.MAX_VALUE;

        for (ITownHallView.MapEntry entry : townHall.getMapDataList()) {
            MapItemSavedData mapData = entry.mapData();
            int scale = 1 << mapData.scale;
            int halfCoverage = MinecraftMap.MAP_CENTER * scale;
            boolean covers = Math.abs(townHallPos.getX() - mapData.centerX) <= halfCoverage
                    && Math.abs(townHallPos.getZ() - mapData.centerZ) <= halfCoverage;
            if (covers && scale < bestScale) {
                best = entry;
                bestScale = scale;
            }
        }

        if (best == null) {
            return;
        }

        MapItemSavedData mapData = best.mapData();
        double pixelsPerBlock = (double) (MAP_CELL_SIZE + MAP_CELL_GAP) / 16.0;
        int displaySize = (int) Math.round(MinecraftMap.MAP_SIZE * bestScale * pixelsPerBlock);

        double screenCenterX = mapArea.getWidth() / 2.0 + (mapData.centerX - townHallPos.getX()) * pixelsPerBlock;
        double screenCenterY = mapArea.getHeight() / 2.0 + (mapData.centerZ - townHallPos.getZ()) * pixelsPerBlock;

        MinecraftMap terrain = new MinecraftMap();
        terrain.setPosition((int) Math.round(screenCenterX - displaySize / 2.0), (int) Math.round(screenCenterY - displaySize / 2.0));
        terrain.setSize(displaySize, displaySize);
        terrain.setMapData(best.mapId(), mapData);
        mapArea.addChild(terrain);
    }

    private void addSolidRect(View parent, int x, int y, int width, int height, int red, int green, int blue, int alpha) {
        Gradient rect = new Gradient();
        rect.setPosition(x, y);
        rect.setSize(width, height);
        rect.setGradientStart(red, green, blue, alpha);
        rect.setGradientEnd(red, green, blue, alpha);
        parent.addChild(rect);
    }

    /**
     * Lässt im Betragsfeld nur Ziffern zu — Muster laut BlockUI selbst so vorgesehen (siehe
     * Doc-Kommentar über {@code TextFieldVanilla}s eigenem {@code FilterVanilla}).
     */
    private static final class DigitsOnlyFilter implements TextField.Filter {
        @Override
        public String filter(String s) {
            StringBuilder sb = new StringBuilder(s.length());
            for (char c : s.toCharArray()) {
                if (isAllowedCharacter(c)) {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        @Override
        public boolean isAllowedCharacter(char c) {
            return Character.isDigit(c);
        }
    }
}
