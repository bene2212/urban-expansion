package com.urbanexpansion.ui;

import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.PlotInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Rathaus-Verwaltungszentrum (Phase 11): zeigt einen serverseitig gesammelten {@link DashboardPayload}
 * -Snapshot in vier Bereichen an (Budget, Statistiken, ein Einnahmen/Ausgaben-Diagramm,
 * Grundstückskarte). Rein anzeigend, keine Interaktion ausser dem Schliessen-Button — Aktionen
 * (Grundstück kaufen, Kredit aufnehmen, ...) laufen weiterhin über die bestehenden Befehle.
 */
public final class CityDashboardScreen extends Screen {

    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int LABEL_COLOR = 0xFFCCCCCC;
    private static final int INCOME_COLOR = 0xFF3A9D3A;
    private static final int EXPENSE_COLOR = 0xFF9D3A3A;
    private static final int TOWN_HALL_COLOR = 0xFFE0B020;
    private static final int PLOT_COLOR = 0xFF4A90D9;

    private static final int CHART_MAX_HEIGHT = 60;
    private static final int MAP_CELL_SIZE = 6;
    private static final int MAP_CELL_GAP = 1;

    private final DashboardPayload payload;

    public CityDashboardScreen(DashboardPayload payload) {
        super(Component.translatable("urbanexpansion.ui.dashboard.title", payload.cityName()));
        this.payload = payload;
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 - 50, this.height - 28, 100, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 12, TEXT_COLOR);

        int leftX = 20;
        int rightX = this.width / 2 + 20;
        int y = renderBudgetSection(guiGraphics, leftX, 34);
        renderChartSection(guiGraphics, leftX, y + 12);

        y = renderStatsSection(guiGraphics, rightX, 34);
        renderMapSection(guiGraphics, rightX, y + 12);
    }

    private int renderBudgetSection(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.drawString(this.font, Component.translatable("urbanexpansion.ui.dashboard.budget"), x, y, TEXT_COLOR);
        y += 12;
        guiGraphics.drawString(this.font, Component.translatable(
                "urbanexpansion.ui.dashboard.budget.treasury", payload.budget().treasuryBalance()), x, y, LABEL_COLOR);
        y += 11;
        guiGraphics.drawString(this.font, Component.translatable(
                "urbanexpansion.ui.dashboard.budget.income", payload.budget().totalIncome()), x, y, LABEL_COLOR);
        y += 11;
        guiGraphics.drawString(this.font, Component.translatable(
                "urbanexpansion.ui.dashboard.budget.expenses", payload.budget().totalExpenses()), x, y, LABEL_COLOR);
        y += 11;
        guiGraphics.drawString(this.font, Component.translatable(
                "urbanexpansion.ui.dashboard.budget.loan", payload.budget().loanOutstanding()), x, y, LABEL_COLOR);
        return y + 11;
    }

    private int renderStatsSection(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.drawString(this.font, Component.translatable("urbanexpansion.ui.dashboard.stats"), x, y, TEXT_COLOR);
        y += 12;
        guiGraphics.drawString(this.font, Component.translatable(
                "urbanexpansion.ui.dashboard.stats.citizens",
                payload.stats().citizenCount(), payload.stats().employedCount()), x, y, LABEL_COLOR);
        y += 11;
        guiGraphics.drawString(this.font, Component.translatable(
                "urbanexpansion.ui.dashboard.stats.businesses",
                payload.stats().businessCount(), payload.stats().totalBusinessProfit()), x, y, LABEL_COLOR);
        return y + 11;
    }

    private void renderChartSection(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.drawString(this.font, Component.translatable("urbanexpansion.ui.dashboard.chart"), x, y, TEXT_COLOR);
        int chartTop = y + 14;
        int chartBottom = chartTop + CHART_MAX_HEIGHT;

        long income = Math.max(payload.budget().totalIncome(), 0);
        long expenses = Math.max(payload.budget().totalExpenses(), 0);
        long max = Math.max(Math.max(income, expenses), 1);

        int incomeHeight = (int) (income * (long) CHART_MAX_HEIGHT / max);
        int expenseHeight = (int) (expenses * (long) CHART_MAX_HEIGHT / max);

        guiGraphics.fill(x, chartBottom - incomeHeight, x + 30, chartBottom, INCOME_COLOR);
        guiGraphics.fill(x + 40, chartBottom - expenseHeight, x + 70, chartBottom, EXPENSE_COLOR);
    }

    private void renderMapSection(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.drawString(this.font, Component.translatable("urbanexpansion.ui.dashboard.map"), x, y, TEXT_COLOR);
        int centerX = x + 60;
        int centerY = y + 60;
        int step = MAP_CELL_SIZE + MAP_CELL_GAP;

        for (PlotInfo plot : payload.plots()) {
            int cellX = centerX + plot.dx() * step - MAP_CELL_SIZE / 2;
            int cellY = centerY + plot.dz() * step - MAP_CELL_SIZE / 2;
            int color = plot.dx() == 0 && plot.dz() == 0 ? TOWN_HALL_COLOR : PLOT_COLOR;
            guiGraphics.fill(cellX, cellY, cellX + MAP_CELL_SIZE, cellY + MAP_CELL_SIZE, color);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
