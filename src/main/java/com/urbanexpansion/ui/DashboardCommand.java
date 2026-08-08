package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.citizens.Business;
import com.urbanexpansion.citizens.BusinessManager;
import com.urbanexpansion.finance.Loan;
import com.urbanexpansion.finance.LoanManager;
import com.urbanexpansion.land.LandPlot;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.network.BudgetInfo;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.StatsInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code /urbanexpansion city dashboard} — sammelt einen Snapshot der eigenen Stadt aus allen
 * bisherigen Fachmodulen (city, land, finance, citizens) und sendet ihn als {@link DashboardPayload}
 * an den ausführenden Spieler, der daraufhin den {@link CityDashboardScreen} öffnet. Bleibt bewusst
 * dünn wie {@code LandCommand}: sammelt nur Daten, keine eigene fachliche Logik.
 */
public final class DashboardCommand {

    private DashboardCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("dashboard").executes(DashboardCommand::open))));
    }

    private static int open(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        Optional<City> city = CityManager.byId(source.getServer(), cityId);
        if (city.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.economy.treasury.cityNotFound"));
            return 0;
        }

        DashboardPayload payload = buildPayload(source, cityId, city.get(), colony);
        PacketDistributor.sendToPlayer(player, payload);
        return 1;
    }

    private static DashboardPayload buildPayload(CommandSourceStack source, CityId cityId, City city, IColony colony) {
        long loanOutstanding = LoanManager.activeLoanOf(source.getServer(), cityId)
                .map(Loan::outstandingBalance)
                .orElse(0L);
        BudgetInfo budget = new BudgetInfo(city.treasuryBalance(), city.totalIncome(), city.totalExpenses(), loanOutstanding);

        int citizenCount = colony.getCitizenManager().getCurrentCitizenCount();
        long employedCount = colony.getCitizenManager().getCitizens().stream()
                .filter(citizen -> citizen.getJob() != null)
                .count();

        int businessCount = 0;
        long totalBusinessProfit = 0;
        for (Business business : BusinessManager.businessesOf(source.getServer(), cityId)) {
            businessCount++;
            totalBusinessProfit += business.balance();
        }
        StatsInfo stats = new StatsInfo(citizenCount, (int) employedCount, businessCount, totalBusinessProfit);

        ChunkPos townHallChunk = new ChunkPos(city.center());
        List<PlotInfo> plots = new ArrayList<>();
        for (LandPlot plot : LandManager.plotsOf(source.getServer(), cityId)) {
            ChunkPos pos = plot.chunk().pos();
            plots.add(new PlotInfo(pos.x - townHallChunk.x, pos.z - townHallChunk.z));
        }

        return new DashboardPayload(city.name(), budget, stats, plots);
    }
}
