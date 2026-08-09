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
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.finance.Loan;
import com.urbanexpansion.finance.LoanManager;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandPlot;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.network.BudgetInfo;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PurchasableChunkInfo;
import com.urbanexpansion.network.StatsInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@code /urbanexpansion city dashboard} — sammelt einen Snapshot der eigenen Stadt aus allen
 * bisherigen Fachmodulen (city, land, finance, citizens) und sendet ihn als {@link DashboardPayload}
 * an den ausführenden Spieler, der daraufhin den {@link WindowDashboardPage} öffnet. Bleibt bewusst
 * dünn wie {@code LandCommand}: sammelt nur Daten, keine eigene fachliche Logik.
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
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        Optional<DashboardPayload> payload = buildSnapshotFor(source.getServer(), colony);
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
        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(buildPayload(server, cityId, city.get(), colony));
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

        ChunkPos townHallChunk = new ChunkPos(city.center());
        Set<ChunkKey> ownedChunks = new LinkedHashSet<>();
        List<PlotInfo> plots = new ArrayList<>();
        for (LandPlot plot : LandManager.plotsOf(server, cityId)) {
            ownedChunks.add(plot.chunk());
            ChunkPos pos = plot.chunk().pos();
            plots.add(new PlotInfo(pos.x - townHallChunk.x, pos.z - townHallChunk.z));
        }

        List<PurchasableChunkInfo> purchasableChunks = new ArrayList<>();
        if (ownedChunks.size() < CommonConfig.LAND.maxChunksPerCity.get()) {
            for (ChunkKey candidate : LandManager.adjacentCandidates(ownedChunks)) {
                if (LandManager.ownerOf(server, candidate).isEmpty()) {
                    long price = LandManager.priceOf(server, candidate, city.center());
                    ChunkPos pos = candidate.pos();
                    purchasableChunks.add(new PurchasableChunkInfo(pos.x - townHallChunk.x, pos.z - townHallChunk.z, price));
                }
            }
        }

        return new DashboardPayload(city.name(), budget, stats, plots, purchasableChunks);
    }
}
