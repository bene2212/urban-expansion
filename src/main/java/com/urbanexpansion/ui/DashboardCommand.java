package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityContext;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.citizens.Business;
import com.urbanexpansion.citizens.BusinessManager;
import com.urbanexpansion.finance.Loan;
import com.urbanexpansion.finance.LoanManager;
import com.urbanexpansion.network.BudgetInfo;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.StatsInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Optional;

/**
 * {@code /urbanexpansion city dashboard} — sammelt einen Snapshot der eigenen Stadt aus Kasse,
 * Kredit und Bürger-/Unternehmensstatistiken und sendet ihn als {@link DashboardPayload} an den
 * ausführenden Spieler, der daraufhin den {@link WindowDashboardPage} öffnet. Bleibt bewusst dünn
 * wie {@code LandCommand}: sammelt nur Daten, keine eigene fachliche Logik. Die Grundstückskarte
 * lebt seit der Einführung eines eigenen "Grundstücke"-Reiters nicht mehr hier, sondern in
 * {@link PlotsCommand}.
 *
 * <p>{@link #buildSnapshotFor} ist paketsichtbar, damit {@link ServerDashboardRequestHandler} (der
 * Dashboard-Button im Rathausfenster) exakt denselben Snapshot-Code nutzt statt ihn zu duplizieren.</p>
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
        Optional<IColony> colony = MineColoniesCityContextResolver.INSTANCE.ownedColonyOf(player);
        if (colony.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        Optional<DashboardPayload> payload = buildSnapshotFor(source.getServer(), colony.get());
        if (payload.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.economy.treasury.cityNotFound"));
            return 0;
        }

        PacketDistributor.sendToPlayer(player, payload.get());
        return 1;
    }

    /**
     * Baut den Dashboard-Snapshot für die Stadt hinter {@code colony}, sofern eine existiert.
     */
    static Optional<DashboardPayload> buildSnapshotFor(MinecraftServer server, IColony colony) {
        return MineColoniesCityContextResolver.INSTANCE.contextFor(server, colony)
                .map(context -> buildSnapshotFor(server, context));
    }

    /**
     * Baut den Dashboard-Snapshot aus einem bereits serverseitig geprüften gemeinsamen Kontext.
     */
    static DashboardPayload buildSnapshotFor(MinecraftServer server, CityContext context) {
        return buildPayload(server, context.cityId(), context.city(), context.colony());
    }

    private static DashboardPayload buildPayload(MinecraftServer server, CityId cityId, City city, IColony colony) {
        long loanOutstanding = LoanManager.activeLoanOf(server, cityId)
                .map(Loan::outstandingBalance)
                .orElse(0L);
        BudgetInfo budget = new BudgetInfo(city.treasuryBalance(), city.totalIncome(), city.totalExpenses(), loanOutstanding);

        int citizenCount = colony.getCitizenManager().getCurrentCitizenCount();
        long employedCount = colony.getCitizenManager().getCitizens().stream()
                .filter(citizen -> citizen.getJob() != null)
                .count();

        int businessCount = 0;
        long totalBusinessProfit = 0;
        for (Business business : BusinessManager.businessesOf(server, cityId)) {
            businessCount++;
            totalBusinessProfit += business.balance();
        }
        StatsInfo stats = new StatsInfo(citizenCount, (int) employedCount, businessCount, totalBusinessProfit);

        return new DashboardPayload(city.name(), budget, stats);
    }
}
